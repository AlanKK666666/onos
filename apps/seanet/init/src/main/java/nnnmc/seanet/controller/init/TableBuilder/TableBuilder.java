package nnnmc.seanet.controller.init.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * 表初始化器抽象类，定义表初始化器的基本方法
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/

public abstract class TableBuilder {
    private static final Logger log = LoggerFactory.getLogger(TableBuilder.class);
    protected TableState state;//当前表的初始化状态

    /**
     * 获取下一张表的builder
     * @return
     */
    public abstract TableBuilder getNextTable();

    /**
     * 构造函数，构造一张表的builder
     */
    public TableBuilder(){};
    TableBuilder(TableState state){
        setState(state);
    };

    /**
     * 设置本张表builder的状态
     * @param state 表初始化状态
     */
    protected void setState(TableState state){
        this.state = state;
    };

    /**
     * 下发本张表下一条flowRule
     *
     * @param deviceId 设备id
     * @param flowRuleService 流表下发北向接口
     * @param appId 应用id
     * @return 有下一条flowrule并下发成功返回true，无下一条flowRule返回false
     */
    public boolean sendNextFlowRule(DeviceId deviceId, FlowRuleService flowRuleService, ApplicationId appId){
        log.info("sendNextFlowRule {} begin, builder={}",deviceId, this.getClass().getSimpleName());
        FlowRule nextRule = state.nextFlowRule(deviceId, appId);
        if(nextRule != null){
            log.info("sendNextFlowRule {} apply table :{}  rule :{}",deviceId,nextRule.table(),nextRule.toString());
            if (this instanceof MultiNodePreCheckTableBuilder) {
                flowRuleService.applyFLowRuleWithoutDBCheck(nextRule);
            } else {
                flowRuleService.applyFlowRules(nextRule);
            }
            return true;
        }
        state.end(); //无下一条表项时状态结束，进入下一个状态并下发flowrule
        TableState nextState = state.getNextState();
        if(nextState != null){
            setState(nextState);
            nextRule = nextState.nextFlowRule(deviceId, appId);
            if(nextRule != null){
                log.info("sendNextFlowRule {} apply",deviceId);
                if (this instanceof MultiNodePreCheckTableBuilder) {
                    flowRuleService.applyFLowRuleWithoutDBCheck(nextRule);
                } else {
                    flowRuleService.applyFlowRules(nextRule);
                }
                return true;
            }
        }
        return false;//下一个状态也无flowrule下发，认为该表下发结束
    };

    /**
     * 检查当前洗发flowRule与指定flowRule是否相等
     *
     * @param flowRule 指定flowRule
     * @return 相等返回true，否则false
     */
    public boolean checkCurrFlowRule(FlowRule flowRule){
        if(state == null){
            return false;
        }
        return state.checkCurrentFlowRule(flowRule);
    }

}
