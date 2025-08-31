package nnnmc.seanet.controller.initA.TableBuilder;

import nnnmc.seanet.controller.initA.MetricsCollector;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class TableBuilder {
    private static final Logger log = LoggerFactory.getLogger(TableBuilder.class);
    protected TableState state;

    public abstract TableBuilder getNextTable();

    public TableBuilder(){};
    TableBuilder(TableState state){ setState(state); };

    protected void setState(TableState state){ this.state = state; };

    // 提供一个公共方法，返回当前构建器的下一条候选 FlowRule（用于 IIF 等外部模块按需取一条规则）
    public FlowRule nextRule(DeviceId deviceId, ApplicationId appId) {
        if (state == null) { return null; }
        return state.nextFlowRule(deviceId, appId);
    }

    public boolean sendNextFlowRule(DeviceId deviceId, FlowRuleService flowRuleService, ApplicationId appId){
        log.info("[initA] sendNextFlowRule {} begin, builder={}",deviceId, this.getClass().getSimpleName());
        FlowRule nextRule = state.nextFlowRule(deviceId, appId);
        if(nextRule != null){
            log.info("[initA] sendNextFlowRule {} apply table :{}  rule :{}",deviceId,nextRule.table(),nextRule);
            MetricsCollector.markAttempt(deviceId);
            if (this instanceof MultiNodePreCheckTableBuilder) {
                flowRuleService.applyFLowRuleWithoutDBCheck(nextRule);
            } else {
                flowRuleService.applyFlowRules(nextRule);
            }
            return true;
        }
        state.end();
        TableState nextState = state.getNextState();
        if(nextState != null){
            setState(nextState);
            nextRule = nextState.nextFlowRule(deviceId, appId);
            if(nextRule != null){
                log.info("[initA] sendNextFlowRule {} apply",deviceId);
                MetricsCollector.markAttempt(deviceId);
                if (this instanceof MultiNodePreCheckTableBuilder) {
                    flowRuleService.applyFLowRuleWithoutDBCheck(nextRule);
                } else {
                    flowRuleService.applyFlowRules(nextRule);
                }
                return true;
            }
        }
        return false;
    };

    public boolean checkCurrFlowRule(FlowRule flowRule){
        if(state == null){ return false; }
        return state.checkCurrentFlowRule(flowRule);
    }
}
