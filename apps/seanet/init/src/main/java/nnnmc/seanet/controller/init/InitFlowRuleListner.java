package nnnmc.seanet.controller.init;

import nnnmc.seanet.controller.init.TableBuilder.Common;
import nnnmc.seanet.controller.init.TableBuilder.MultiNodePreCheckTableBuilder;
import nnnmc.seanet.controller.init.TableBuilder.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * 监听FlowRule事件，下发成功时继续该设备流表初始化流程，失败告警
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class InitFlowRuleListner implements FlowRuleListener {
    private static final Logger log = LoggerFactory.getLogger(InitFlowRuleListner.class);
    private static FlowRuleSender flowRuleSender;
//    private static TaskExecuteService taskExecuteService;
    //temp
    private ApplicationId appId;
    InitFlowRuleListner(FlowRuleSender flowRuleSender, ApplicationId appId){
        InitFlowRuleListner.flowRuleSender = flowRuleSender;
        this.appId = appId;
//        InitFlowRuleListner.taskExecuteService = taskExecuteService;

    }

    @Override
    public boolean isRelevant(FlowRuleEvent event) {
        return event.type() == FlowRuleEvent.Type.RULE_ADDED ||
                event.type() == FlowRuleEvent.Type.RULE_FAILED;
    }

    @Override
    public void event(FlowRuleEvent event) {
        FlowRule flowRule = event.subject();
        DeviceId deviceId = flowRule.deviceId();
        log.info("init deviceId={}, event.type()={}, rule.type()={}, flowId={}.",deviceId,event.type(),
                flowRule.type(), flowRule.id());
        
        if(!flowRuleSender.checkLastSentFlowRule(deviceId, flowRule)){
            return;
        }
        log.info("add to task.");
        flowRuleSender.taskExecuteService.schedule(()->processFlowRuleEvent(event, deviceId, flowRule));
    }


    private void processFlowRuleEvent(FlowRuleEvent event, DeviceId deviceId, FlowRule flowRule) {
        switch (event.type()) {
            case RULE_ADDED:
            {
                        FlowEntry rule = (FlowEntry)flowRule;        
                        flowRuleSender.removeTimer(deviceId);
                        flowRuleSender.sendFlowRules(deviceId, appId);
                    
            }
            break;
            case RULE_FAILED:
            {
                FlowEntry rule = (FlowEntry)flowRule;
                TableBuilder currentBuilder = flowRuleSender.getCurrentBuilder(deviceId);
                log.debug("!!!!!!!!!!!!!!!!!!!!!!!!errtype {},    errcode {}",rule.errType(),rule.errCode());
                if(rule.errType() == Common.FLOWRULE_FAILED_TYPE_TABLE && rule.errCode() == Common.FLOW_TABLE_FAILED_CODE){
                    /**
                     * 对于已存在table，继续初始化流程
                     */
                    log.debug("init RULE_ADD_REQUESTED InternalFlowRuleListener deviceId={}, rule.type()={}.",deviceId,rule.type());
                    flowRuleSender.removeTimer(deviceId);
                    flowRuleSender.sendFlowRules(deviceId, appId);

                }else if (Objects.nonNull(currentBuilder) && (currentBuilder instanceof MultiNodePreCheckTableBuilder)) {
                    log.info("start init process after precheck for device :{}", deviceId);
                    flowRuleSender.removeTimer(deviceId);
                    flowRuleSender.sendFlowRules(deviceId, appId);
                } else {
                    flowRuleSender.removeTimer(deviceId);
                    flowRuleSender.sendAlarm(deviceId,rule);
                }
            }
            break;
            default:
                break;
        }
    }

}
