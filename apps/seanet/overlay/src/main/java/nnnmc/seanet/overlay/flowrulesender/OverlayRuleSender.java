package nnnmc.seanet.overlay.flowrulesender;

import nnnmc.seanet.overlay.Constants;
import nnnmc.seanet.overlay.OverlayCfgParser;
import nnnmc.seanet.overlay.OverlayUtil;
import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.entity.OverlayLink;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import nnnmc.seanet.overlay.entity.OverlayRule;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.apache.commons.collections.buffer.SynchronizedBuffer;
import org.onlab.packet.Ip6Address;
import org.onosproject.core.ApplicationId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

/**
 * 管理并执行FlowRule下发任务，实现overlay指令块及流表下发
 *
 * @author xiewei
 * @date 2023/11/23
 * @since SeaCentralCtl 1.4.0
 **/
public class OverlayRuleSender {
    private static final Logger log = LoggerFactory.getLogger(OverlayRuleSender.class);

    protected FlowRuleService flowRuleService;
    public TaskExecuteService taskExecuteService;
    private ConcurrentLinkedQueue<FlowRuleList> flowRuleDispatchQueue = new ConcurrentLinkedQueue<>();//流表下发任务队列，在节点上线、路由变化时添加
    private ConcurrentLinkedQueue<OverlayRule> flowRuleTimeoutQueue = new ConcurrentLinkedQueue<>();//流表下发任务队列，在节点上线、路由变化时添加
    private static final int INIT_TIMEOUT = Constants.FLOWRULE_TIMEOUT; //触发告警超时时间,秒
    private ScheduleTask dispatchTask;
    private ScheduleTask timeoutTask;
    protected  ApplicationId appId;

    private boolean isSending = false;

    public OverlayRuleSender(FlowRuleService flowRuleService,
                             TaskExecuteService taskExecuteService,
                             ApplicationId appId){
        this.flowRuleService = flowRuleService;
        this.taskExecuteService =taskExecuteService;
        this.appId = appId;

    }
    public void init(){
        dispatchTask = taskExecuteService.scheduleAtFixedRate(this::sendFlowRule,0,Constants.FLOWRULE_SEND_CYCLE,TimeUnit.MILLISECONDS);
        timeoutTask = taskExecuteService.scheduleAtFixedRate(this::checkPendingRulesTimeOut,0,Constants.FLOWRULE_TIMEOUT/2,TimeUnit.MILLISECONDS);
    }

    public void destroy(){
        //TODO 可能失败，改成阻塞的，入口关闭，保证任务执行完
        dispatchTask.cancel();
        timeoutTask.cancel();
    }
    public void checkPendingRulesTimeOut(){
        log.info("checking");
        synchronized(flowRuleTimeoutQueue){
            while(!flowRuleTimeoutQueue.isEmpty()){
                OverlayRule overlayRule = flowRuleTimeoutQueue.peek();
                if((overlayRule != null)&&overlayRule.getRespTimeLimit()<System.currentTimeMillis()){
                    flowRuleTimeoutQueue.poll();
                    if(OverlayUtil.getInstance().isMaster(overlayRule.getRule().deviceId())){
                        log.info("timeout limit{} time{}",flowRuleTimeoutQueue.peek().getRespTimeLimit(),System.currentTimeMillis());
                        OverlayUtil.getInstance().sendTimeoutAlarm(overlayRule.getRule().deviceId(),overlayRule.getRule());
                    }
                }else{
                    break;
                }
            }
        }
        log.info("end");
    }
    public void sendFlowRule(){
        if(!isSending){
            isSending = true;
            while(!flowRuleDispatchQueue.isEmpty()){
                log.info("start sending");
                FlowRuleList ruleList = flowRuleDispatchQueue.poll();
                boolean add = ruleList.isAdd();
                if(add){
                    for(FlowRule rule : ruleList.getRules()){
                        flowRuleTimeoutQueue.add(new OverlayRule(rule));//加入超时队列
                        try{
                           flowRuleService.applyFlowRules(rule); 
                        }catch(Exception e){
                            log.error("apply flowrul failed ", e);
                            OverlayUtil.getInstance().sendFailedAlarm(rule.deviceId(),rule);
                            continue;
                        }
                        
                    }
                }else{
                    for(FlowRule rule : ruleList.getRules()){
                        flowRuleTimeoutQueue.add(new OverlayRule(rule));//加入超时队列
                        try{
                            flowRuleService.removeFlowRules(rule);
                        }catch(Exception e){
                            log.error("remove flowrul failed ", e);
                            OverlayUtil.getInstance().sendFailedAlarm(rule.deviceId(),rule);
                            continue;
                        }
                    }
                }
                log.info("sending end");
            }
            isSending = false;
        }
    }

    public boolean ruleRespReceived(OverlayRule overlayRule){
        log.info("flowrule respond recieved. flow id {} , tableId {} , deviceId {}", overlayRule.getRule().id(), overlayRule.getRule().tableId(), overlayRule.getRule().deviceId());
        return flowRuleTimeoutQueue.remove(overlayRule);
    }

    /**
     *
     * @param flowRuleTasks
     * @return 0成功、-1数据库写失败，其余正整数为各任务自行约定
     */
    private int executeTask(FlowRuleTask... flowRuleTasks){
        return FlowRuleBuilder.generateRuleListAndChangeConfig(flowRuleDispatchQueue, flowRuleTasks);
    }

    /**
     * 初始化节点，下发指令块及和表项
     * @param deviceId 初始化设备
     */
    public void initDevice(DeviceId deviceId){
        LocalIpEntryTask localEntryTask = new LocalIpEntryTask(deviceId,true);
        DeviceRoutesTask task = new DeviceRoutesTask(deviceId, true);
        executeTask(localEntryTask,task);
    }
    public  boolean updateWithCfg(OverlayCfgParser parser){
        CfgUpdateTask cfgUpdate = new CfgUpdateTask(parser);
        int res = executeTask(cfgUpdate);
        return res == 0;
    }
    /**
     * 下发本地ip表项
     * @param deviceId 设备
     */
    public void addLocalIpEntry(DeviceId deviceId,Ip6Address ip){
        LocalIpEntryTask localEntryTask = new LocalIpEntryTask(deviceId, ip,true);
        executeTask(localEntryTask);
    }

    /**
     * 下发本地ip表项
     * @param deviceId 设备
     */
    public void updateRoute(DeviceId deviceId, OverlayIp overlayIp, Ip6Address oldIntfIp, Ip6Address newIntfIp, boolean littleNode){
        RouteUpdateTask routeUpdateTask = new RouteUpdateTask(deviceId, overlayIp, oldIntfIp, newIntfIp, littleNode);
        executeTask(routeUpdateTask);
    }

    /**
     * 删除本地ip表项
     * @param deviceId 设备
     */
    public void delLocalIpEntry(DeviceId deviceId,Ip6Address ip){
        LocalIpEntryTask localEntryTask = new LocalIpEntryTask(deviceId, ip,false);
        executeTask(localEntryTask);
    }
    /**
     *添加单条路由表项
     * @param deviceId
     * @param route
     */
    public int sendRoute(DeviceId deviceId, OverlayRoute route){
        return executeTask(new SingleRouteTask(deviceId,route,true));
    }

    /**
     * 删除单条路由表项
     * @param deviceId
     * @param route
     */
    public int delRoute(DeviceId deviceId, OverlayRoute route){
        return executeTask(new SingleRouteTask(deviceId,route,false));
    }

    /**
     * 删除拓扑所有路由表项
     * @param topoId
     */
    public int delRoute(int topoId){
        return executeTask(new TopoRouteTask(topoId));
    }

    /**
     * 接收到数据库路由变化，下发表项但不修改数据库
     * @param deviceId
     * @param route
     * @param add
     * @return
     */
    public int onDBRouteChange(DeviceId deviceId, OverlayRoute route, boolean add){
        return executeTask(new DBEventTask(deviceId,route,add));
    }
}
