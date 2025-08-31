package nnnmc.seanet.stealth.resolve;

import nnnmc.seanet.stealth.alarm.StealthAlarmType;
import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.consts.StealthPropertyConst;
import nnnmc.seanet.stealth.flow.StealthFlowCacheCheck;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;

import static nnnmc.seanet.stealth.resolve.StealthResolveMsgHelper.ResolveEnhance1TypeQuery;
import static nnnmc.seanet.stealth.resolve.StealthResolveMsgHelper.ResolveTypeQuery;

/**
 *
 *  定时解析和处理流表超时
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthRateQueryTask implements  Runnable {


    public final Logger log = LoggerFactory.getLogger(getClass());

    private static StealthRateQueryTask instance;

    private  final TaskExecuteService taskExecuteService;
    private final ApplicationAlarmService applicationAlarmService;
    private final SocketService socketService;
    private final StealthConfigService stealthConfigService;
    private final ApplicationId appId;
    private final FlowRuleService flowRuleService;
    private static boolean stop = false;

    private StealthRateQueryTask(
            TaskExecuteService taskExecuteService,
            ApplicationAlarmService applicationAlarmService,
            SocketService socketService,
            StealthConfigService stealthConfigService,
            ApplicationId appId,
            FlowRuleService flowRuleService
    ){
        this.taskExecuteService =taskExecuteService;
        this.applicationAlarmService =applicationAlarmService;
        this.socketService =socketService;
        this.stealthConfigService =stealthConfigService;
        this.appId =appId;
        this.flowRuleService =flowRuleService;
    }

    public synchronized static StealthRateQueryTask getInstance(
            TaskExecuteService taskExecuteService,
            ApplicationAlarmService applicationAlarmService,
            SocketService socketService,
            StealthConfigService stealthConfigService,
            ApplicationId appId,
            FlowRuleService flowRuleService
    ) {
        if (instance == null){
            instance = new StealthRateQueryTask(
                    taskExecuteService,
                    applicationAlarmService,
                    socketService,
                    stealthConfigService,
                    appId,
                    flowRuleService
            );
        }
        return instance;
    }

    private int failCount =0;
    public void stop(){
        stop = true;
    }


    @Override
    public void run() {
        // 处理流表
        // fixme 这里地方的时间现在平台没有用
        StealthFlowCacheCheck.checkFlowTimeOut(flowRuleService,applicationAlarmService,appId);
        // 处理解析
        Set<Integer> removeReqSet = new HashSet<>();
        // 处理超时
        for (int reqId : StealthResolveListener.REQ_CACHES.keySet()){
            if (StealthResolveListener.REQ_CACHES.get(reqId).timeOut()>stealthConfigService.getSeaepTryIntv()){

                removeReqSet.add(reqId);
                log.warn("task:{} context:{} time out", reqId, StealthResolveListener.REQ_CACHES.get(reqId));
            }
            if (
                    StealthResolveListener.REQ_CACHES.get(reqId).getQueryType()==ResolveTypeQuery ||
                    StealthResolveListener.REQ_CACHES.get(reqId).getQueryType()==ResolveEnhance1TypeQuery
            ){
                failCount++;
            }
        }
        if (failCount>=stealthConfigService.getSeaepTryMax()){
            String alarmContent = "ip: "+ stealthConfigService.getSeaepNa() + " "+
                    "port: "+ stealthConfigService.getSeaepPort() + " "+
                    "localPort: " + StealthPropertyConst.SOCKET_PORT + " ";
            log.warn("query fail count:{} send alarm info:{}.", failCount,alarmContent);
            failCount=0;
            applicationAlarmService.sendAlarm(
                    new AlarmInfo(
                            StealthAlarmType.CvtrsGNRSQueryNoResp,
                            AlarmInfo.AlarmLevel.CRITICAL,
                            alarmContent
                    ));
        }
        removeReqSet.forEach(StealthResolveListener.REQ_CACHES::remove);
        if (!stop){
            Set<String> keys = stealthConfigService.getSeaIds();
            log.info("stealth time query keys:{}",keys);
            for (String key: keys){
                new StealthResolveTask(
                    taskExecuteService,
                    applicationAlarmService,
                    socketService,
                    stealthConfigService,
                    new StealthResolveContext(
                        stealthConfigService.getSeaepLevel() == 1 ?ResolveEnhance1TypeQuery : ResolveTypeQuery,
                        key
                    )
                ).run();
                log.info("stealth time query keys:{} done.",keys);
            }
        }
    }
}
