package nnnmc.seanet.controller.initA;

import nnnmc.seanet.controller.initA.TableBuilder.Common;
import nnnmc.seanet.controller.initA.TableBuilder.MultiNodePreCheckTableBuilder;
import nnnmc.seanet.controller.initA.TableBuilder.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public class InitFlowRuleListner implements FlowRuleListener {
    private static final Logger log = LoggerFactory.getLogger(InitFlowRuleListner.class);
    private static FlowRuleSender flowRuleSender;
    private ApplicationId appId;

    InitFlowRuleListner(FlowRuleSender flowRuleSender, ApplicationId appId){
        InitFlowRuleListner.flowRuleSender = flowRuleSender;
        this.appId = appId;
    }

    @Override
    public boolean isRelevant(FlowRuleEvent event) {
        return event.type() == FlowRuleEvent.Type.RULE_ADDED || event.type() == FlowRuleEvent.Type.RULE_FAILED;
    }

    @Override
    public void event(FlowRuleEvent event) {
        FlowRule flowRule = event.subject();
        DeviceId deviceId = flowRule.deviceId();
        log.info("[initA] deviceId={}, event.type()={}, rule.type()={}, flowId={}", deviceId, event.type(), flowRule.type(), flowRule.id());

        if(!flowRuleSender.checkLastSentFlowRule(deviceId, flowRule)){
            return;
        }
        // mark attempt once per relevant rule
        MetricsCollector.markAttempt(deviceId);
        flowRuleSender.taskExecuteService.schedule(() -> processFlowRuleEvent(event, deviceId, flowRule));
    }

    private void processFlowRuleEvent(FlowRuleEvent event, DeviceId deviceId, FlowRule flowRule) {
        switch (event.type()) {
            case RULE_ADDED: {
                MetricsCollector.markSuccess(deviceId);
                flowRuleSender.removeTimer(deviceId);
                flowRuleSender.sendFlowRules(deviceId, appId);
            } break;
            case RULE_FAILED: {
                FlowEntry rule = (FlowEntry)flowRule;
                TableBuilder currentBuilder = flowRuleSender.getCurrentBuilder(deviceId);
                log.debug("[initA] errtype {}, errcode {}", rule.errType(), rule.errCode());
                if(rule.errType() == Common.FLOWRULE_FAILED_TYPE_TABLE && rule.errCode() == Common.FLOW_TABLE_FAILED_CODE){
                    log.debug("[initA] table exists, continue. deviceId={}, rule.type()={}", deviceId, rule.type());
                    flowRuleSender.removeTimer(deviceId);
                    flowRuleSender.sendFlowRules(deviceId, appId);
                } else if (Objects.nonNull(currentBuilder) && (currentBuilder instanceof MultiNodePreCheckTableBuilder)) {
                    log.info("[initA] start init process after precheck for device :{}", deviceId);
                    flowRuleSender.removeTimer(deviceId);
                    flowRuleSender.sendFlowRules(deviceId, appId);
                } else {
                    flowRuleSender.removeTimer(deviceId);
                    flowRuleSender.sendAlarm(deviceId,rule);
                }
            } break;
            default: break;
        }
    }
}
