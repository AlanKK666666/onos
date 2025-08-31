package nnnmc.seanet.overlay;

import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.entity.OverlayLink;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import nnnmc.seanet.overlay.flowrulesender.FlowRuleBuilder;
import nnnmc.seanet.overlay.flowrulesender.OverlayRuleSender;
import nnnmc.seanet.overlay.service.OverlayMongoService;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.net.Device;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.mastership.MastershipService;


import java.util.*;
import java.util.concurrent.TimeUnit;

import static nnnmc.seanet.overlay.Constants.*;

/**
 * Overlay应用Util
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/1/9
 * @since SeaCentralCtl 1.4.0
 **/
public class OverlayUtil {
    private static final Logger log = LoggerFactory.getLogger(OverlayUtil.class);

    private static OverlayUtil INSTANCE;
    private OverlayMongoService overlayMongoService;
    private InterfaceService interfaceService;
    private DeviceService deviceService;
    private TaskExecuteService taskExecuteService;
    private ApplicationAlarmService alarmService;
    private MastershipService mastershipService;
    private ApplicationId appId;
    public static void init(OverlayMongoService overlayMongoService, InterfaceService interfaceService, DeviceService deviceService, TaskExecuteService taskExecuteService, ApplicationAlarmService alarmService, MastershipService mastershipService, ApplicationId appId){
        OverlayUtil.INSTANCE = new OverlayUtil(overlayMongoService, interfaceService, deviceService, taskExecuteService, alarmService, mastershipService, appId);
    }
    public static OverlayUtil getInstance(){
        return INSTANCE;
    }
    private OverlayUtil(OverlayMongoService overlayMongoService, InterfaceService interfaceService, DeviceService deviceService, TaskExecuteService taskExecuteService, ApplicationAlarmService alarmService, MastershipService mastershipService, ApplicationId appId){
        this.deviceService = deviceService;
        this.interfaceService = interfaceService;
        this.overlayMongoService = overlayMongoService;
        this.taskExecuteService = taskExecuteService;
        this.alarmService = alarmService;
        this.mastershipService = mastershipService;
        this.appId = appId;
    }

    /**
     * 设置flowRule下发超时定时器，超时默认30s
     * 超时报警并继续执行任务
     * @param deviceId 设备id
     */
    public void sendTimeoutAlarm(DeviceId deviceId, FlowRule flowRule){
        String content = deviceId.toString()+"overlay timeout! "+flowRule.toString()+" failed!";
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.OVERLAY_FLOWTABLE_TIMOUT,AppAlarmType.OVERLAY_FLOWTABLE_TIMOUT.getAlarmLevel(),content);
        alarmService.sendAlarm(alarmInfo);
        log.warn(content);
    }

    /**
     * 向网管发送设备flowRule下发失败警告
     *
     * @param deviceId 设备id
     * @param rule 失败的flowRule
     */
    public void sendFailedAlarm(DeviceId deviceId, FlowRule rule){
        String content = deviceId.toString()+"overlay FlowRule failed! FlowRule: "+ rule.toString();
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.OVERLAY_FLOWTABLE_FAILED,AppAlarmType.OVERLAY_FLOWTABLE_FAILED.getAlarmLevel(),content);
        alarmService.sendAlarm(alarmInfo);
        log.warn(content);
    }

    /**
     * 向网管发送设备flowRule下发失败警告
     *
     * @param content 告警信息
     */
    public void sendDBUpdateFailedAlarm(String content){
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.OVERLAY_FLOWTABLE_FAILED,AppAlarmType.OVERLAY_FLOWTABLE_FAILED.getAlarmLevel(),content);
        alarmService.sendAlarm(alarmInfo);
        log.warn(content);
    }

    /**
     * 向网管发送设备flowRule下发失败警告
     *
     * @param deviceId 设备id
     * @param link 错误的link
     */
    public  void sendLinkErrAlarm(DeviceId deviceId, OverlayLink link){
        String content = deviceId.toString()+"link configure error! target device has a link ip that’s not in its interfaces! link: "+ link.toString();
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.OVERLAY_FLOWTABLE_FAILED,AppAlarmType.OVERLAY_FLOWTABLE_FAILED.getAlarmLevel(),content);
        alarmService.sendAlarm(alarmInfo);
        log.warn(content);
    }

    /**
     * 向网管发送设备flowRule下发失败警告
     *
     * @param deviceId 设备id
     */
    public  void sendDeviceTypeErrAlarm(DeviceId deviceId){
        String content = deviceId.toString()+"device type configure error! This node is not configured as little node but the deviceId has been used as ipAdress in some routes or links! May left outdated flowrules in devices that use these routes. Reboot these devices to remove these rules.";
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.OVERLAY_FLOWTABLE_FAILED,AppAlarmType.OVERLAY_FLOWTABLE_FAILED.getAlarmLevel(),content);
        alarmService.sendAlarm(alarmInfo);
        log.warn(content);
    }

    /**
     * 向网管发送设备异常下线警告
     *
     * @param deviceId 设备id
     */
    public  void sendNodeOfflineAlarm(DeviceId deviceId){
        Set<Integer> topoList = overlayMongoService.getTopoIdsByDeviceId(deviceId);
        String content = deviceId.toString()+"overlay overlay node down! affecting topos : "+topoList.toString();
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.OVERLAY_NODE_DOWN,AppAlarmType.OVERLAY_NODE_DOWN.getAlarmLevel(),content);
        alarmService.sendAlarm(alarmInfo);
        log.warn(content);
    }
    /**
     * 向网管发送配置错误警告
     *
     * @param errCfg 错误配置
     */
    public  void sendConfigErrAlarm(String errCfg){
        String content = errCfg+" config error. wrong format or doesn't exist";
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.CONFIG_INCONSISTENT,AppAlarmType.CONFIG_INCONSISTENT.getAlarmLevel(),content);
        alarmService.sendAlarm(alarmInfo);
        log.warn(content);
    }
    /**
     * 获取index和使用次数，新申请index使用次数为0
     * @param deviceId
     * @param tableId
     * @param ip
     * @return int[2]数组。int[0]为index,int[1]为使用次数,
     */
    public int[] getOverlayIndex(DeviceId deviceId, int tableId, OverlayIp ip){

        int[] oFibIndex = overlayMongoService.getOverlayFlowIndex(deviceId, tableId, ip);
        if(0 > oFibIndex[0]) {
            oFibIndex[0] = (int)overlayMongoService.getNextAvaliableIndex(deviceId,tableId);
            oFibIndex[1] = 0;
            overlayMongoService.addOverlayFlowIndex(deviceId, tableId, ip, oFibIndex[0]);
        }

        log.info("device {} ,overlayIp {}, table {} ,ofib1index {}, used time={}", deviceId.toString(),ip.toString(),tableId,oFibIndex[0], oFibIndex[1]);
        return oFibIndex;
    }

    /**
     * 获取OverlayIp实际指向的ip，若获取到多个则取第一个
     * 若非Ipv6Id也非ipv6，或无法找到ipv6Id对应的地址则返回null
     * 若ipv6Id对应设备不存在，则返回null
     * @param overlayIp overlayIp
     * @return Ip6Address/null
     */
    //TODO 不在里头告警，改成返回不同错误情况
    public Ip6Address getIpByOverlayIp(OverlayIp overlayIp){
        DeviceId deviceId = OverlayIp.getDeviceIdFromIpv6Id(overlayIp);
        if(deviceId == null){
            return overlayIp.toIpv6();
        }
        /**
         * overlayId配置的路由当id对应device不在该控制器上或不是小节点时不下发
         */
        if(null == deviceService.getDevice(deviceId)){
            log.info("{} corresponding device not found", overlayIp);
            return null;
        }
        if(!DeviceUtil.isLittleNode(deviceService.getDevice(deviceId))){
            log.info("{} corresponding device is not configured as little node", overlayIp);
            sendDeviceTypeErrAlarm(deviceId);
            return null;
        }
        Optional<Interface> intfaceOp = interfaceService.getInterfacesByDeviceId(deviceId).stream().findFirst();
        if(intfaceOp.isEmpty()){
            log.info("{} corresponding interface not found", overlayIp);
            return null;
        }
        InterfaceIpAddress interfaceIp = intfaceOp.get().ipAddressesList().stream().filter(intfIp -> intfIp.ipAddress().isIp6()).findFirst().orElse(null);
        if(interfaceIp == null){
            log.info("{} corresponding interface has no wanted Ip", overlayIp);
            return null;
        }
        log.info("overlayIp {} mapped to ip {}", overlayIp.toString(),interfaceIp.ipAddress().getIp6Address().toString());
        return interfaceIp.ipAddress().getIp6Address();
    }

    /**
     * 根据link和下一跳ip获取源ip，当没有link或源ip为ipv6ID且无法转换成ip时返回null
     * @param link
     * @param deviceId
     * @param nextHopIp
     * @return
     */
    public Ip6Address getSrcIpByNextHopIp(OverlayLink link, DeviceId deviceId, OverlayIp nextHopIp) {
        if (Objects.isNull(link)) {
            return null;
        }
        OverlayIp src = Objects.equals(nextHopIp, link.getDeviceNa1()) ? link.getDeviceNA2() : link.getDeviceNa1();
        return getIpByOverlayIp(src);
    }

    public int getIpISP(Ip6Address ip, DeviceId deviceId){
        if(ip == null){
            return SRCv6_DEFAULT_INDEX;
        }
        Interface anInterface = interfaceService.getInterfacesByIp(ip).
                stream().
                filter(intf -> intf.connectPoint().deviceId().equals(deviceId)).
                findFirst().orElse(null);
        if(anInterface == null){
            return -1;
        }
        Integer isp = anInterface.ispType();
        if(isp == null){
            return SRCv6_DEFAULT_INDEX;
        }else{
            return isp.intValue();
        }
    }

    /**
     * 根据路由获取源ip对应的运营商index
     * 小节点取源时，有intf直接返回intf的isp，无intf时返回-1获取失败
     * @param topoId 路由所在拓扑
     * @param deviceId 路由所在设备
     * @param nextHopOverlayIp 路由指向的下一跳overlayIP
     * @return 源ip对应的运营商index，应大于等于0；当找不到srcIp时返回默认index；返回为-1时配置错误
     */
    public int getSrcIndex(int topoId, DeviceId deviceId, OverlayIp nextHopOverlayIp){
        Ip6Address srcIp = null;
        OverlayLink link = overlayMongoService.Link2NextHop(topoId,deviceId,nextHopOverlayIp);
        if(link != null){
            OverlayIp src = Objects.equals(nextHopOverlayIp, link.getDeviceNa1()) ? link.getDeviceNA2() : link.getDeviceNa1();
            srcIp = getIpByOverlayIp(src);
        }
        int srcIndex = getIpISP(srcIp, deviceId);
        if(srcIndex < 0){
            log.error("link configure error! target device has a link ip that’s not in its interfaces! link: {}", link.toString());
            sendLinkErrAlarm(deviceId,link);
            return -1;
        }
        return srcIndex;
    }

    public void updateIndexUsedTimes(DeviceId deviceId, int TableId, OverlayIp overlayIp, int index, int usedTimes){
        log.info("update index. device {}, table {}, ip {}, index {}, usedtimes {}", deviceId, TableId, overlayIp, index, usedTimes);
        overlayMongoService.updateIndexUsedTimes(deviceId,TableId,overlayIp,index,usedTimes);
    }
    public void delOverlayFlowIndex(DeviceId deviceId, int TableId, OverlayIp overlayIp, int index){
        overlayMongoService.delOverlayFlowIndex(deviceId,TableId,overlayIp,index);
    }
    /**
     * 将一条路由转换成ofib1、2、3的表项，需要时申请新的index并记录每个index的使用次数
     * 若路由中overlauIp涉及ipv6Id，当ipv6Id无法转化成ipv6时跳过表项
     *
     * @param deviceId 设备id
     * @param route 路由
     * @param add 添加或删除操作
     * @return ofib1、2、3的表项列表.为空时转换失败，跳过该route
     */
    public List<FlowRule> getRulesFromRoute(DeviceId deviceId, OverlayRoute route, boolean add){
        List<FlowRule> res = new ArrayList<>();
        OverlayIp dstOverlayIp = route.getDstOverlayNa();
        OverlayIp nextHopOverlayIp = route.getNextHopNa();
        Ip6Address nextHopIp = getIpByOverlayIp(nextHopOverlayIp);
        Ip6Address dstIp = getIpByOverlayIp(dstOverlayIp);
        int topoId = route.getTopoId();
        int srcIndex = getSrcIndex(topoId, deviceId, nextHopOverlayIp);
        if(srcIndex < 0 && add){//添加时配置错误不下表项，删除时配置错误继续删除，srcindex不影响表项删除
            return res;
        }

        if(dstIp == null || nextHopIp == null) {
            log.info("Overlay route is missing IP, not applying, deviceId={}, topoId={}, dstIp={}, nextHopIp={}", deviceId, topoId, route.getDstOverlayNa(), route.getNextHopNa());
            return res;
        }
        log.info("OverlayFlowEntry, deviceId={}, topoId={}, dstIp={}, nextHopIp={}, srcindex={}, add={}", deviceId, topoId, route.getDstOverlayNa(), route.getNextHopNa(), srcIndex, add);

        /**
         获取index及index使用次数
         */
        int[] oFibIndex = getOverlayIndex(deviceId, oFibTableId, dstOverlayIp);
        int[] oFib3Index = getOverlayIndex(deviceId, oFib3TableId, nextHopOverlayIp);
        //log.info("ofib1index {}, used time={}, ofib3index={}, usedtime={}", oFibIndex[0], oFibIndex[1], oFib3Index[0], oFib3Index[1]);

        /**
         * 将路由转化为表项，当dstIp的index使用次数大于1时不下ofib1表项，当nexthop的index使用次数大于1时不下发ofib3表项
         * 更新使用次数
         */
        if(add){
            if(0 >= oFib3Index[1]){
                res.add(FlowRuleBuilder.buildOverlayStep3FlowEntry(deviceId, nextHopIp, oFib3Index[0]));
            }
            updateIndexUsedTimes(deviceId, oFib3TableId, route.getNextHopNa(), oFib3Index[0], oFib3Index[1]+1);

            if(0 >= oFibIndex[1]){
                res.add(FlowRuleBuilder.buildOverlayStep1FlowEntry(deviceId, dstIp, oFibIndex[0]));
            }
            updateIndexUsedTimes(deviceId, oFibTableId, route.getDstOverlayNa(), oFibIndex[0], oFibIndex[1]+1);
            res.add(FlowRuleBuilder.buildOverlayStep2FlowEntry(deviceId, topoId, oFibIndex[0], oFib3Index[0], srcIndex));
        }else{
            // if(oFibIndex[1] == 0 || oFib3Index[1] == 0){//该路由没有下发过则不进行删除
            //     return res;
            // }
            if(1 == oFibIndex[1]){
                res.add(FlowRuleBuilder.buildOverlayStep1FlowEntry(deviceId, dstIp, oFibIndex[0]));
                delOverlayFlowIndex(deviceId,oFibTableId,route.getDstOverlayNa(),oFibIndex[0]);
            }else{
                
                updateIndexUsedTimes(deviceId, oFibTableId, route.getDstOverlayNa(), oFibIndex[0], oFibIndex[1]-1);
            }
            res.add(FlowRuleBuilder.buildOverlayStep2FlowEntry(deviceId, topoId, oFibIndex[0], oFib3Index[0],srcIndex));
            if(1 == oFib3Index[1]){
                res.add(FlowRuleBuilder.buildOverlayStep3FlowEntry(deviceId, nextHopIp, oFib3Index[0]));
                delOverlayFlowIndex(deviceId,oFib3TableId,route.getNextHopNa(), oFib3Index[0]);
            }else{
                updateIndexUsedTimes(deviceId, oFib3TableId, route.getNextHopNa(), oFib3Index[0], oFib3Index[1]-1);
            }
        }
        return res;
    }
    /**
     * 将一条路由转换成ofib1、2、3的表项，需要时申请新的index并记录每个index的使用次数
     * 若路由中overlauIp涉及ipv6Id，当ipv6Id无法转化成ipv6,也无指定使用的ip时跳过表项
     *
     * @param deviceId 设备id
     * @param route 路由
     * @param add 添加或删除操作
     * @param ipv6Id 指定的ipv6Id/为null时不指定
     * @param assignedIp 指定Ipv6Id使用的ip地址/为null时不指定
     * @return ofib1、2、3的表项列表.为空时转换失败，跳过该route
     */
    public List<FlowRule> getRulesFromRoute(DeviceId deviceId, OverlayRoute route, boolean add, OverlayIp ipv6Id, Ip6Address assignedIp){
        log.info("OverlayFlowEntry, deviceId={}, dstIp={}, nextHopIp={}, add={}", deviceId, route.getDstOverlayNa(), route.getNextHopNa(), add);
        List<FlowRule> res = new ArrayList<>();
        OverlayIp dstOverlayIp = route.getDstOverlayNa();
        OverlayIp nextHopOverlayIp = route.getNextHopNa();
        Ip6Address nextHopIp = null;
        Ip6Address dstIp = null;
        /**
         * 目的na或下一跳na等于指定ipv6Id则是用指定ip地址，否则getIpByOverlayIp
         */
        if(ipv6Id != null && assignedIp != null){
            if(dstOverlayIp.equals(ipv6Id)){
                dstIp = assignedIp;
            }
            if(nextHopOverlayIp.equals(ipv6Id)){
                nextHopIp = assignedIp;
            }
        }else{
            log.error("illegal use of method,ipv6Id and assignedIp cant be null");
            return res;
        }
        if(nextHopIp == null){
            nextHopIp = getIpByOverlayIp(nextHopOverlayIp);
        }
        if(dstIp == null){
            dstIp = getIpByOverlayIp(dstOverlayIp);
        }

        int topoId = route.getTopoId();
        int srcIndex = getSrcIndex(topoId, deviceId, nextHopOverlayIp);
        if(srcIndex < 0 && add){//添加时配置错误不下表项，删除时配置错误继续删除，srcindex不影响表项删除
            return res;
        }

        if(dstIp == null || nextHopIp == null) {
            log.info("Overlay route is missing IP, not applying, deviceId={}, topoId={}, dstIp={}, nextHopIp={}", deviceId, topoId, route.getDstOverlayNa(), route.getNextHopNa());
            return res;
        }
        log.info("OverlayFlowEntry, deviceId={}, topoId={}, dstIp={}, nextHopIp={}, srcindex={}, add={}", deviceId, topoId, route.getDstOverlayNa(), route.getNextHopNa(), srcIndex, add);

        /**
         获取index及index使用次数
         */
        int[] oFibIndex = getOverlayIndex(deviceId, oFibTableId, dstOverlayIp);
        int[] oFib3Index = getOverlayIndex(deviceId, oFib3TableId, nextHopOverlayIp);
        //log.info("ofib1index {}, used time={}, ofib3index={}, usedtime={}", oFibIndex[0], oFibIndex[1], oFib3Index[0], oFib3Index[1]);

        /**
         * 将路由转化为表项，当dstIp的index使用次数大于1时不下ofib1表项，当nexthop的index使用次数大于1时不下发ofib3表项
         * 更新使用次数
         */
        if(add){
            if(0 >= oFib3Index[1]){
                res.add(FlowRuleBuilder.buildOverlayStep3FlowEntry(deviceId, nextHopIp, oFib3Index[0]));
            }
            updateIndexUsedTimes(deviceId, oFib3TableId, route.getNextHopNa(), oFib3Index[0], oFib3Index[1]+1);

            if(0 >= oFibIndex[1]){
                res.add(FlowRuleBuilder.buildOverlayStep1FlowEntry(deviceId, dstIp, oFibIndex[0]));
            }
            updateIndexUsedTimes(deviceId, oFibTableId, route.getDstOverlayNa(), oFibIndex[0], oFibIndex[1]+1);
            res.add(FlowRuleBuilder.buildOverlayStep2FlowEntry(deviceId, topoId, oFibIndex[0], oFib3Index[0], srcIndex));
        }else{
            // if(oFibIndex[1] == 0 || oFib3Index[1] == 0){//该路由没有下发过则不进行删除
            //     return res;
            // }
            if(1 == oFibIndex[1]){
                res.add(FlowRuleBuilder.buildOverlayStep1FlowEntry(deviceId, dstIp, oFibIndex[0]));
                delOverlayFlowIndex(deviceId,oFibTableId,route.getDstOverlayNa(),oFibIndex[0]);
            }else{
                
                updateIndexUsedTimes(deviceId, oFibTableId, route.getDstOverlayNa(), oFibIndex[0], oFibIndex[1]-1);
            }
            res.add(FlowRuleBuilder.buildOverlayStep2FlowEntry(deviceId, topoId, oFibIndex[0], oFib3Index[0], srcIndex));
            if(1 == oFib3Index[1]){
                res.add(FlowRuleBuilder.buildOverlayStep3FlowEntry(deviceId, nextHopIp, oFib3Index[0]));
                delOverlayFlowIndex(deviceId,oFib3TableId,route.getNextHopNa(), oFib3Index[0]);
            }else{
                updateIndexUsedTimes(deviceId, oFib3TableId, route.getNextHopNa(), oFib3Index[0], oFib3Index[1]-1);
            }
        }
        return res;
    }
    public OverlayMongoService getOverlayMongoService(){
        return overlayMongoService;
    }
    public ApplicationId getAppId(){
        return appId;
    }
    public InterfaceService getInterfaceService(){
        return interfaceService;
    }

    /**
     * 判断设备是否tableready，是否在线，以及是否是以本机为master
     * @param deviceId
     * @return
     */
    public boolean isDeviceReady(DeviceId deviceId){
        if(!mastershipService.isLocalMaster(deviceId)){
            return false;
        }
        Device device = deviceService.getDevice(deviceId);
        if(device == null || (!device.isTableReady()) || (!deviceService.isAvailable(deviceId))){
            return false;
        }
        return true;
    }

    public boolean isDeviceId(String deviceId){
        return DeviceUtil.isDeviceIdValid(deviceId);
    }
    public boolean isTopoIdValid(int topoId){
        if(0>topoId || MAX_TOPOLOGY_NUM<=topoId){
            return false;
        }
        return true;
    }

    public boolean isNetconfDevice(DeviceId deviceId){
        return DeviceUtil.isNetconf(deviceId);
    }
    public boolean isMaster(DeviceId deviceId){
        return mastershipService.isLocalMaster(deviceId);
    }
}
