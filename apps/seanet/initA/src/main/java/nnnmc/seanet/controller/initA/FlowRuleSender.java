package nnnmc.seanet.controller.initA;

import com.google.common.collect.Maps;
import nnnmc.seanet.controller.initA.TableBuilder.LocalIPTableBuilder;
import nnnmc.seanet.controller.initA.TableBuilder.MultiNodePreCheckTableBuilder;
import nnnmc.seanet.controller.initA.TableBuilder.TableBuilder;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;

public class FlowRuleSender {
    private static final Logger log = LoggerFactory.getLogger(FlowRuleSender.class);
    public enum InitProgress { DONE, PENDDING }

    private static int INIT_TIMEOUT = 30;
    private static FlowRuleService flowRuleService;
    public static DeviceService deviceService;
    private static ApplicationAlarmService alarmService;
    public static TaskExecuteService taskExecuteService;
    private Map<DeviceId, TableBuilder> tableBuilderMap = Maps.newConcurrentMap();
    private Map<DeviceId, TimerTask> timerMap = Maps.newConcurrentMap();

    public FlowRuleSender(FlowRuleService flowRuleService, DeviceService deviceService, ApplicationAlarmService alarmService, TaskExecuteService taskExecuteService) {
        FlowRuleSender.flowRuleService = flowRuleService;
        FlowRuleSender.deviceService = deviceService;
        FlowRuleSender.alarmService = alarmService;
        FlowRuleSender.taskExecuteService = taskExecuteService;
    }

    public InitProgress sendFlowRules(DeviceId deviceId, ApplicationId appId) { return sendFlowRules(deviceId, appId, false); }

    public InitProgress sendFlowRules(DeviceId deviceId, ApplicationId appId, boolean withPreCheck){
        TableBuilder tableBuilder = tableBuilderMap.get(deviceId);
        if(tableBuilder != null){
            if(!tableBuilder.sendNextFlowRule(deviceId, flowRuleService, appId)){
                TableBuilder nextTable = tableBuilder.getNextTable();
                if (nextTable != null){
                    log.info("[initA] nextTable {}.", nextTable.getClass().getSimpleName());
                    tableBuilderMap.put(deviceId,nextTable);
                    nextTable.sendNextFlowRule(deviceId, flowRuleService, appId);
                    setAlarm(deviceId,nextTable);
                    return InitProgress.PENDDING;
                }else{
                    deviceService.setDeviceTableReady(deviceId, true);
                    tableBuilderMap.remove(deviceId);
                    log.info("[initA] device {} done, finished with builder: {}",deviceId, tableBuilder.getClass().getSimpleName());
                    MetricsCollector.done(deviceId);
                    return InitProgress.DONE;
                }
            }
            setAlarm(deviceId,tableBuilder);
            return InitProgress.PENDDING;
        }else{
            if (withPreCheck) {
                tableBuilder = new MultiNodePreCheckTableBuilder(flowRuleService);
            } else {
                tableBuilder = new LocalIPTableBuilder();
            }
            tableBuilderMap.put(deviceId, tableBuilder);
            log.info("[initA] Table init for device {} start",deviceId);
            MetricsCollector.startDevice(deviceId, withPreCheck ? "precheck" : "normal");
            tableBuilder.sendNextFlowRule(deviceId, flowRuleService, appId);
            setAlarm(deviceId,tableBuilder);
            return InitProgress.PENDDING;
        }
    }


    public boolean checkLastSentFlowRule(DeviceId deviceId, FlowRule flowRule){
        TableBuilder tableBuilder = tableBuilderMap.get(deviceId);
        if(tableBuilder == null){ return false; }
        return tableBuilder.checkCurrFlowRule(flowRule);
    }

    public void setAlarm(DeviceId deviceId, TableBuilder tableBuilder){
        String content = deviceId.toString()+" initA timeout! Table "+tableBuilder.getClass().toString()+" failed!";
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.INIT_FLOWRULE_TIMEOUT, AppAlarmType.INIT_FLOWRULE_TIMEOUT.getAlarmLevel(), content);
        TimerTask timoutTask = taskExecuteService.schedule(() -> { log.warn(content); alarmService.sendAlarm(alarmInfo); MetricsCollector.markTimeout(deviceId); }
        , INIT_TIMEOUT, TimeUnit.SECONDS);
        addTimer(deviceId,timoutTask);
        log.info("[initA] alarm set");
    }

    public void sendAlarm(DeviceId deviceId, FlowRule rule){
        String content = deviceId.toString()+" initA FlowRule failed! FlowRule: "+ rule;
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.INIT_FLOWRULE_FAILED, AppAlarmType.INIT_FLOWRULE_FAILED.getAlarmLevel(), content);
        alarmService.sendAlarm(alarmInfo);
        MetricsCollector.markFail(deviceId);
        log.warn(content);
    }

    public void removeTimer(DeviceId deviceId){
        TimerTask timer = timerMap.get(deviceId);
        if(timer != null){ timer.cancel(); }
        timerMap.remove(deviceId);
    }

    private void addTimer(DeviceId deviceId, TimerTask task){ timerMap.put(deviceId,task); }

    public void destory(){ timerMap.forEach((deviceId, timer) -> timer.cancel()); }

    public void initTableBuildProcess(DeviceId deviceId){
        deviceService.setDeviceTableReady(deviceId, false);
        removeTimer(deviceId);
        tableBuilderMap.remove(deviceId);
    }

    public TableBuilder getCurrentBuilder(DeviceId deviceId) { return tableBuilderMap.get(deviceId); }

}
