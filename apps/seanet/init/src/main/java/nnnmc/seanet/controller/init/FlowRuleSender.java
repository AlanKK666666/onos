package nnnmc.seanet.controller.init;

import com.google.common.collect.Maps;
import nnnmc.seanet.controller.init.TableBuilder.LocalIPTableBuilder;
import nnnmc.seanet.controller.init.TableBuilder.MultiNodePreCheckTableBuilder;
import nnnmc.seanet.controller.init.TableBuilder.TableBuilder;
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
/**
 * 实现表项下发、超时告警功能
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class FlowRuleSender {
    private static final Logger log = LoggerFactory.getLogger(FlowRuleSender.class);
    public enum InitProgress{
        //下发完成
        DONE,
        //下发中
        PENDDING;
    }
    private static int INIT_TIMEOUT = 30; //触发告警超时时间,秒
    private static FlowRuleService flowRuleService;
    public static DeviceService deviceService;

    private static ApplicationAlarmService alarmService;
    public static TaskExecuteService taskExecuteService;
    private Map<DeviceId, TableBuilder> tableBuilderMap =  Maps.newConcurrentMap();//记录设备当前流表初始化进程
    private Map<DeviceId, TimerTask> timerMap =  Maps.newConcurrentMap();//保存各设备超时告警定时器

    /**
     * 构造方法
     * @param flowRuleService
     * @param deviceService
     * @param alarmService
     * @param taskExecuteService
     */
    public FlowRuleSender(FlowRuleService flowRuleService, DeviceService deviceService, ApplicationAlarmService alarmService, TaskExecuteService taskExecuteService) {
        FlowRuleSender.flowRuleService = flowRuleService;
        FlowRuleSender.deviceService = deviceService;
        FlowRuleSender.alarmService = alarmService;
        FlowRuleSender.taskExecuteService = taskExecuteService;
    }


    /**
     * 给设备发送flow rule
     *
     * @param deviceId 设备id
     * @param appId 应用id
     * @return 该设备的初始化状态
     */
    public InitProgress sendFlowRules(DeviceId deviceId, ApplicationId appId){
        return sendFlowRules(deviceId, appId, false);
    }

    /**
     * 给设备发送flow rule，发送之前判断是否需要检查交换机是否是初始状态
     *
     * @param deviceId 设备id
     * @param appId 应用id
     * @param withPreCheck  是否需要预先检查交换机状态，true-需要；false-不需要
     * @return 该设备的初始化状态
     */
    public InitProgress sendFlowRules(DeviceId deviceId, ApplicationId appId, boolean withPreCheck){
        TableBuilder tableBuilder = tableBuilderMap.get(deviceId);
        if(tableBuilder != null){
            /**
             * 设备在流表初始化过程中，继续之前的下表流程,下发下一条flowrule并开启定时告警，若表下发完成则进入下一张表，无下一张表时初始化完成
             */
            if(!tableBuilder.sendNextFlowRule(deviceId, flowRuleService, appId)){
                TableBuilder nextTable = tableBuilder.getNextTable();
                if (nextTable != null){
                    log.info("nextTable {}.", nextTable.getClass().getSimpleName());
                    tableBuilderMap.put(deviceId,nextTable);
                    nextTable.sendNextFlowRule(deviceId, flowRuleService, appId);
                    setAlarm(deviceId,nextTable);
                    return InitProgress.PENDDING;
                }else{
                    deviceService.setDeviceTableReady(deviceId, true);
                    tableBuilderMap.remove(deviceId);
                    log.info("device {} done!!!.finished with builder: {}",deviceId, tableBuilder.getClass().getSimpleName());
                    return InitProgress.DONE;
                }
            }
            setAlarm(deviceId,tableBuilder);
            return InitProgress.PENDDING;
        }else{
            /**
             * 设备开始流表初始化
             */
            //开始新的下表流程
            if (withPreCheck) {
                tableBuilder = new MultiNodePreCheckTableBuilder(flowRuleService);
            } else {
                tableBuilder = new LocalIPTableBuilder();
            }
            tableBuilderMap.put(deviceId, tableBuilder);
            log.info("Table init for device {} start!!!.",deviceId);
            tableBuilder.sendNextFlowRule(deviceId, flowRuleService, appId);
            setAlarm(deviceId,tableBuilder);
            return InitProgress.PENDDING;
        }
    }
    /**
     * 检查flowRule是否是该设备上一条下发的flowRule
     *
     * @param deviceId 设备id
     * @param flowRule  流规则
     * @return 检查结果
     */
    public boolean checkLastSentFlowRule(DeviceId deviceId, FlowRule flowRule){
        TableBuilder tableBuilder = tableBuilderMap.get(deviceId);
        if(tableBuilder == null){
            return false;
        }
        return tableBuilder.checkCurrFlowRule(flowRule);
    }

    /**
     * 设置flowRule下发超时定时器，超时默认30s
     *
     * @param deviceId 设备id
     * @param tableBuilder 下发flowrule的tableBuilder
     */
    public void setAlarm(DeviceId deviceId, TableBuilder tableBuilder){
        // String title = "InitTimeout";
        String content = deviceId.toString()+"init timeout! Table "+tableBuilder.getClass().toString()+" failed!";
        AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.INIT_FLOWRULE_TIMEOUT, AppAlarmType.INIT_FLOWRULE_TIMEOUT.getAlarmLevel(), content);
        TimerTask timoutTask = taskExecuteService.schedule(()->{log.warn(content);alarmService.sendAlarm(alarmInfo);}
        , INIT_TIMEOUT, TimeUnit.SECONDS);
        addTimer(deviceId,timoutTask);
        log.info("alarm set");
    }

    /**
     * 向网管发送设备flowRule下发失败警告
     *
     * @param deviceId 设备id
     * @param rule 失败的flowRule
     */
    public void sendAlarm(DeviceId deviceId, FlowRule rule){
        // String title = "InitTimeout";
         String content = deviceId.toString()+"init FlowRule failed! FlowRule: "+ rule.toString();
         AlarmInfo alarmInfo = new AlarmInfo(AppAlarmType.INIT_FLOWRULE_FAILED, AppAlarmType.INIT_FLOWRULE_FAILED.getAlarmLevel(), content);
        alarmService.sendAlarm(alarmInfo);

         log.warn(content);
    }

    /**
     * 取消某个设备的超时告警定时器,收到flow_added事件时触发
     *
     * @param deviceId
     */
    public void removeTimer(DeviceId deviceId){
        TimerTask timer = timerMap.get(deviceId);
        if(timer != null){
            timer.cancel();
        }
        timerMap.remove(deviceId);
    }

    private void addTimer(DeviceId deviceId, TimerTask task){
        timerMap.put(deviceId,task);
    }

    /**
     * 清理flowRuleSender中未关闭的timer，应用下线时调用
     */
    public void destory(){
        timerMap.forEach((deviceId, timer) -> timer.cancel());
    }

    /**
     * 初始化/重置某个设备的流表下发流程
     *
     * @param deviceId
     */
    public void initTableBuildProcess(DeviceId deviceId){
        //还原tableReady为false
        deviceService.setDeviceTableReady(deviceId, false);
        removeTimer(deviceId);
        tableBuilderMap.remove(deviceId);
    }

    /**
     * 获取设备当前的builder
     *
     * @param deviceId  设备ID
     * @return  当前的BUILDER
     */
    public TableBuilder getCurrentBuilder(DeviceId deviceId) {
        return tableBuilderMap.get(deviceId);
    }
}
