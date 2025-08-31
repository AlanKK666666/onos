package nnnmc.seanet.stealth.resolve;

import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthDaoService;
import nnnmc.seanet.stealth.api.StealthResolveService;
import nnnmc.seanet.stealth.config.StealthConfigObject;
import nnnmc.seanet.stealth.db.StealthDao;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import nnnmc.seanet.stealth.api.StealthFlowRuleService;


import static nnnmc.seanet.stealth.resolve.StealthResolveMsgHelper.*;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthResolveServiceImpl implements StealthResolveService {
    public final Logger log = LoggerFactory.getLogger(getClass());

    public static final Map<String,Set<IpAddress>> SEA_ID_IP_MAP = new ConcurrentHashMap<>();
    private final StealthConfigService stealthConfigService;
    private final DeviceService deviceService;
    private final StealthFlowRuleService stealthFlowRuleService;
    private final StealthDaoService stealthDaoService;
    private final TaskExecuteService taskExecuteService;
    private final ApplicationAlarmService applicationAlarmService;
    private final SocketService socketService;
    private final MastershipService mastershipService;



    public StealthResolveServiceImpl(StealthConfigService stealthConfigService,
                                     DeviceService deviceService,
                                     StealthFlowRuleService stealthFlowRuleService,
                                     StealthDaoService stealthDaoService,
                                     TaskExecuteService taskExecuteService,
                                     ApplicationAlarmService applicationAlarmService,
                                     SocketService socketService,
                                     MastershipService mastershipService
    ) {
        this.stealthConfigService = stealthConfigService;
        this.deviceService = deviceService;
        this.stealthFlowRuleService = stealthFlowRuleService;
        this.stealthDaoService = stealthDaoService;
        this.taskExecuteService = taskExecuteService;
        this.applicationAlarmService = applicationAlarmService;
        this.socketService = socketService;
        this.mastershipService = mastershipService;

    }

    private void checkIps(String seaId, Set<IpAddress> ips){
        // 区域会有一个是leader，中心也是leader
        //        if (!clusterService.isLocalLeader()){
        //            log.debug("this is not leader.");
        //            return;
        //        }
        log.info("start check ips seaId:{} ips:{}", seaId, ips);
        // 遍历所有设备，
        // 这里获取到的是所有配置的设备
        Set<DeviceId> deviceIdSet = stealthConfigService.getStealthConfDevices(seaId);
        log.info("seaId:{} devices:{}", seaId, deviceIdSet);
        Set<IpAddress> ipSetForCheck = new HashSet<>();
        for (DeviceId deviceId : deviceIdSet) {
            // 不管是不是master，都需要注销和注册
            //            if (!mastershipService.isLocalMaster(deviceId)){
            //                log.info("device:{} local is not master",deviceId);
            //                continue;
            //            }
            // 获取当前设备的所有ip
            // 这样是没有区分当前设备是否上线或者下线，
            Set<IpAddress> deviceIps = stealthConfigService.getDeviceIps(deviceId);
            if (deviceIps.isEmpty()){
                continue;
            }
            // 用于校验多余注册的ip
            ipSetForCheck.addAll(deviceIps);
            // 校验单签设备是否已经有注册ip
            Set<IpAddress> ipSetCopy = new HashSet<>(ips);
            // 已经注册的ip中没有包含当前设备的ip
            ipSetCopy.retainAll(deviceIps);
            if (ipSetCopy.isEmpty()){
                log.warn("query response ipSet not contains device:{} ips:{} so reReg.", deviceId, deviceIps);
                registerDevice(deviceId, seaId, null,0);
            }
            // 注销多注册的，
            // http://211.89.230.148:8183/bug-view-3899.html
            // 当平台任务调度卡住的时候，解析响应的多条数据的最后一条可能被优先调度就会出现
            // 拿到的ip不全，这个时候就会出现多注册的情况
            if (ipSetCopy.size()>1){
                log.info("device:{} has reg multiple ip:{}",deviceId,ipSetCopy);
                Optional<IpAddress> tmpIp = ipSetCopy.stream().findFirst();
                ipSetCopy.forEach(multiIp->{
                    if (tmpIp.isPresent() && !tmpIp.get().equals(multiIp)){
                        log.info("unReg device:{}  multiple ip:{}",deviceId,multiIp);
                        unRegSeaIdIp(seaId,multiIp);
                    }
                });
            }
        }

        // 校验不可用但是注册了的节点
        // 理论上是可以的，因为就算是区域也能拿到全部的ip地址
        // 暂时不考虑区域指考虑主备，这样的话拿到的ip是全的
        Set<IpAddress> ipCopy = new HashSet<>(ips);
        ipCopy.removeAll(ipSetForCheck);
        if (!ipCopy.isEmpty()){
            ipCopy.forEach(
                    (i)->{
                        log.warn("stealth has reg unknown ip:{} do unReg.",i);
                        unRegSeaIdIp(seaId, i);
                    }
            );
        }
    }



    private void handleQueryResp(StealthResolveContext context){
        log.info("handle query response context:{}", context);
        String seaId = context.getSeaId();
        Set<IpAddress> currentIps = context.getIps();
        if (currentIps == null){
            currentIps = new HashSet<>();
            log.warn("query response  ips is null.");
        }
        Set<IpAddress> oldIps = SEA_ID_IP_MAP.get(seaId);
        if (oldIps == null){
            oldIps = new HashSet<>();
        }
        StealthConfigObject configObject = stealthConfigService.getStealthConfigBySeaId(seaId);
        if (Objects.nonNull(configObject)) {
            // 校准seaId对应的ip的注册和注销
            checkIps(seaId, currentIps);
            // 更新24号表
            if (!currentIps.containsAll(oldIps) || !oldIps.containsAll(currentIps)){
                SEA_ID_IP_MAP.put(seaId, currentIps);
                stealthConfigService.flushSeaIdToIp(context.getSeaId(), currentIps);
                stealthFlowRuleService.nextNodeSetUpdate(configObject);
            }
        }
        // 更新数据库
        StealthDao  info =  new StealthDao(seaId, currentIps);
        stealthDaoService.update(info);
    }


    private void handleRegResp(StealthResolveContext context){
        log.info("handle reg response context:{}", context);
        String seaId = context.getSeaId();
        DeviceId deviceId = context.getDeviceId();
        if (deviceId==null){
            log.error("receive reg response bug devicesId is null.");
            return;
        }
        IpAddress ipAddress = context.getNa();
        log.info("register device:{} ip:{} seaId:{} ok.", deviceId, ipAddress, seaId);
    }

    private void handleUnRegResp(StealthResolveContext context){
        // 这里可能是历史注销
        log.info("handle unReg response context:{}", context);
        String seaId = context.getSeaId();
        DeviceId deviceId = context.getDeviceId();
        IpAddress ipAddress = context.getNa();
        stealthDaoService.delete(seaId,ipAddress);
        log.info("unRegister device:{} ip:{} seaId:{} ok.", deviceId, ipAddress, seaId);
    }


    public void registerDevice(DeviceId deviceId,String seaId, IpAddress regIp, int delay){
        log.info("register device:{}", deviceId);
        if (!mastershipService.isLocalMaster(deviceId)){
            log.warn("local is not device:{} master do not reg",deviceId);
            return;
        }
        if (!deviceService.isAvailable(deviceId)){
            log.error("register device:{}  but not available", deviceId);
            return;
        }
        if (!deviceService.getDevice(deviceId).isTableReady()){
            log.error("register device:{}  but not table ready", deviceId);
            return;
        }
        if(regIp == null){
            regIp = stealthConfigService.getDeviceIp(deviceId);
        }
        if(regIp == null){
            log.error("register device:{}  but not get ip", deviceId);
            return;
        }
        if (seaId==null){
            log.error("register device:{}  but seaId is null", deviceId);
            return;
        }
        // 请求注册等待回调来出来
        taskExecuteService.schedule(new StealthResolveTask(
                taskExecuteService,
                applicationAlarmService,
                socketService,
                stealthConfigService,
                new StealthResolveContext(
                        stealthConfigService.getSeaepLevel() == 1 ? ResolveEnhance1TypeReg : StealthResolveMsgHelper.ResolveTypeReg,
                        seaId, regIp, deviceId)
        ), delay, TimeUnit.MILLISECONDS);
    }

    private void  unRegSeaIdIp(String seaId, IpAddress ipAddress){
        log.info("unReg seaId:{} ip:{}", seaId, ipAddress);
        taskExecuteService.schedule(new StealthResolveTask(
                taskExecuteService,
                applicationAlarmService,
                socketService,
                stealthConfigService,
                new StealthResolveContext(
                        stealthConfigService.getSeaepLevel() == 1 ? ResolveEnhance1TypeUnReg : StealthResolveMsgHelper.ResolveTypeUnReg,
                        seaId, ipAddress,  null)
        ), 0, TimeUnit.MILLISECONDS);
    }


    @Override
    public void handleResp(StealthResolveContext context){
        byte queryType = context.getQueryType();
        if (queryType == ResolveTypeQuery || queryType == ResolveEnhance1TypeQuery){
            handleQueryResp(context);
            return;
        }
        if (queryType == ResolveTypeReg || queryType == ResolveEnhance1TypeReg){
            handleRegResp(context);
            return;
        }
        if (queryType == ResolveTypeUnReg || queryType == ResolveEnhance1TypeUnReg){
            handleUnRegResp(context);
            return;
        }
        log.error("unKnow resp type:{}", queryType);
    }
}
