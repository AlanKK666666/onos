package nnnmc.seanet.overlay;

import nnnmc.seanet.overlay.entity.OverlayRule;
import nnnmc.seanet.overlay.flowrulesender.OverlayRuleSender;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.task.TaskExecuteService;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2023/11/25
 * @since SeaCentralCtl 1.4.0
 **/
public class OverlayFlowRuleListener implements FlowRuleListener{
    private static final Logger log = LoggerFactory.getLogger(OverlayFlowRuleListener.class);
    public static final int FLOWRULE_FAILED_TYPE_TABLE = 1;
    public static final int FLOW_TABLE_FAILED_CODE = 1;
    private  OverlayRuleSender ruleSender;
    private ApplicationId appId;
    private TaskExecuteService taskExecuteService;
    public OverlayFlowRuleListener(OverlayRuleSender flowRuleSender, ApplicationId appId, TaskExecuteService taskExecuteService){
        this.ruleSender = flowRuleSender;
        this.appId = appId;
        this.taskExecuteService = taskExecuteService;
    }
    @Override
    public void event(FlowRuleEvent event) {
        FlowRule flowRule = event.subject();
        DeviceId deviceId = flowRule.deviceId();
        log.info("init deviceId={}, event.type()={}, rule.type()={}. tableId {}, cookies {}",deviceId,event.type(),flowRule.type());
        if(!(flowRule.tableId()==0) && (flowRule.tableId() < Constants.oFibTableId || flowRule.tableId() > Constants.oFib3TableId) ){
            return;
        }     
        log.info("add to task.");
        ruleSender.taskExecuteService.schedule(()->processFlowRuleEvent(event, deviceId, flowRule));
    }


    private void processFlowRuleEvent(FlowRuleEvent event, DeviceId deviceId, FlowRule flowRule) {
        switch (event.type()) {
            case RULE_ADDED:
            case RULE_REMOVED: 
            {          
                log.info("================rule table id: {}, rule.type()={}.",flowRule.table().toString(), flowRule.type());
                ruleSender.ruleRespReceived(new OverlayRule(flowRule));
            }
            break;
            case RULE_FAILED:
            {  
                log.error("================rule table id: {}, rule.type()={}.",flowRule.table().toString(), flowRule.type());
                if(ruleSender.ruleRespReceived(new OverlayRule(flowRule))){
                    OverlayUtil.getInstance().sendFailedAlarm(flowRule.deviceId(),flowRule);
                }
            }
            break;
            default:
                break;
        }
    }

}
