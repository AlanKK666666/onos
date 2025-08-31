package nnnmc.seanet.stealth.resolve;


import nnnmc.seanet.stealth.api.StealthConfigService;

import nnnmc.seanet.stealth.consts.StealthPropertyConst;
import nnnmc.seanet.stealth.alarm.StealthAlarmType;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.alarm.IAlarmType;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.onosproject.net.socket.SocketService;

import java.util.concurrent.TimeUnit;


/**
 *
 * 定时处理解析任务
 *
 * @author liqiang
 * @date 2023/11/22
 *
 **/
public class StealthResolveTask implements Runnable {

    public final Logger log = LoggerFactory.getLogger(getClass());


    private final SocketService socketService;
    private final StealthConfigService stealthConfigService;
    private final ApplicationAlarmService applicationAlarmService;
    private final TaskExecuteService taskExecuteService;
    private int count = 0;


    private static boolean deactivate = false;

    private final StealthResolveContext stealthResolveContext;

    public static void setDeactivate(){
        deactivate = true;
    }

    public StealthResolveTask(
            TaskExecuteService taskExecuteService,
            ApplicationAlarmService applicationAlarmService,
            SocketService socketService,
            StealthConfigService stealthConfigService,
            StealthResolveContext stealthResolveContext
    ){
        this.applicationAlarmService = applicationAlarmService;
        this.stealthConfigService = stealthConfigService;
        this.socketService = socketService;
        this.taskExecuteService = taskExecuteService;
        this.stealthResolveContext = stealthResolveContext;
        log.info("new resolve task context:{} reqId:{}",stealthResolveContext, this.stealthResolveContext.getReqId());
    }


    @Override
    public void run() {
        log.info("run task context:{} count:{}", this.stealthResolveContext, this.count);
        this.count ++;
        if (count > stealthConfigService.getSeaepTryMax()){
            log.warn("resolve  context:{} localPort: {} reqAddr:{} port:{}  failed, send alarm",
                    this.stealthResolveContext,
                    StealthPropertyConst.SOCKET_PORT,
                    stealthConfigService.getSeaepNa(),
                    stealthConfigService.getSeaepPort()
                    );
            IAlarmType alarmType;
            byte queryType = this.stealthResolveContext.getQueryType();
            if (queryType == StealthResolveMsgHelper.ResolveTypeReg || queryType == StealthResolveMsgHelper.ResolveEnhance1TypeReg){
                alarmType = StealthAlarmType.CvtrsGNRSRegNoResp;
            }else if (queryType == StealthResolveMsgHelper.ResolveTypeUnReg || queryType == StealthResolveMsgHelper.ResolveEnhance1TypeUnReg){
                alarmType = StealthAlarmType.CvtrsGNRSUnRegNoResp;
            }else {
                alarmType = StealthAlarmType.CvtrsGNRSQueryNoResp;
            }
            // 发送告警
            applicationAlarmService.sendAlarm(
                new AlarmInfo(
                    alarmType,
                    AlarmInfo.AlarmLevel.CRITICAL,
                    "seaId: "+this.stealthResolveContext.getSeaId()+ " " +
                            "ip: "+ stealthConfigService.getSeaepNa() + " "+
                            "port: "+ stealthConfigService.getSeaepPort() + " "+
                            "localPort: " + StealthPropertyConst.SOCKET_PORT + " "+
                            "reqId: "+ this.stealthResolveContext.getReqId()
                ));
            // 移除任务
            StealthResolveListener.REQ_CACHES.remove(this.stealthResolveContext.getReqId());
            return;
        }
        StealthResolveListener.REQ_CACHES.putIfAbsent(
                this.stealthResolveContext.getReqId(),
                this.stealthResolveContext
        );
        // 如果下线就不需要重复发送了
        // 如果是查询就查询一次就可以了，后续还是定时任务再次触发，注册和注销需要多次
        // 如果修改查询的间隔很小的话这个地方又发送了新的查询了
        if (
                !deactivate &&
                this.stealthResolveContext.getQueryType() != StealthResolveMsgHelper.ResolveTypeQuery &&
                this.stealthResolveContext.getQueryType() != StealthResolveMsgHelper.ResolveEnhance1TypeQuery
        ){
            this.stealthResolveContext.setScheduleTask(
                taskExecuteService.schedule(
                        this,
                        stealthConfigService.getSeaepTryIntv(),
                        TimeUnit.MILLISECONDS)
            );

        }
        // 更新发送时间
        this.stealthResolveContext.updateTime();

        if (
                this.stealthResolveContext.getQueryType() == StealthResolveMsgHelper.ResolveTypeReg ||
                this.stealthResolveContext.getQueryType() == StealthResolveMsgHelper.ResolveEnhance1TypeReg
        ){
            StealthResolveServerHelper.sendRegReq(
                    StealthPropertyConst.SOCKET_PORT,
                    socketService,
                    this.stealthResolveContext.getSeaId(),
                    this.stealthResolveContext.getNa(),
                    IpAddress.valueOf(stealthConfigService.getSeaepNa()),
                    stealthConfigService.getSeaepPort(),
                    this.stealthResolveContext.getReqId(),
                    stealthConfigService.getSeaepTTL(),
                    stealthConfigService.getSeaepLevel()
            );
        }

        if (
                this.stealthResolveContext.getQueryType() == StealthResolveMsgHelper.ResolveTypeUnReg ||
                this.stealthResolveContext.getQueryType() == StealthResolveMsgHelper.ResolveEnhance1TypeUnReg
        ){
            StealthResolveServerHelper.sendUnRegReq(
                    StealthPropertyConst.SOCKET_PORT,
                    socketService,
                    this.stealthResolveContext.getSeaId(),
                    this.stealthResolveContext.getNa(),
                    IpAddress.valueOf(stealthConfigService.getSeaepNa()),
                    stealthConfigService.getSeaepPort(),
                    this.stealthResolveContext.getReqId(),
                    stealthConfigService.getSeaepLevel()
            );
        }
        if (
                this.stealthResolveContext.getQueryType() == StealthResolveMsgHelper.ResolveTypeQuery ||
                this.stealthResolveContext.getQueryType() == StealthResolveMsgHelper.ResolveEnhance1TypeQuery
        ){
            StealthResolveServerHelper.sendQueryReq(
                    StealthPropertyConst.SOCKET_PORT,
                    socketService,
                    this.stealthResolveContext.getSeaId(),
                    IpAddress.valueOf(stealthConfigService.getSeaepNa()),
                    stealthConfigService.getSeaepPort(),
                    this.stealthResolveContext.getReqId(),
                    stealthConfigService.getSeaepLevel()
            );
        }
    }
}

