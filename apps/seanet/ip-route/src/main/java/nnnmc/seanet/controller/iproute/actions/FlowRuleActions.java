package nnnmc.seanet.controller.iproute.actions;

import nnnmc.seanet.common.bean.FlowRuleIdentity;
import org.onosproject.net.flow.FlowRule;

import java.util.List;

/**
 * @author puhaiyang
 * @since 2023/12/05 13:45
 * FlowRuleActions
 */
public interface FlowRuleActions {
    /**
     * Applies the specified flow rules onto their respective devices. These
     * flow rules will be retained by the system and re-applied anytime the
     * device reconnects to the controller.
     *
     * @param flowRules one or more flow rules
     */
    void applyFlowRules(FlowRule... flowRules);

    /**
     * Removes the specified flow rules from their respective devices. If the
     * device is not presently connected to the controller, these flow will
     * be removed once the device reconnects.
     *
     * @param flowRules one or more flow rules
     */
    void removeFlowRules(FlowRule... flowRules);

    /**
     * Removes the specified flow rules if the flow rule exist.
     *
     * @param flowRules one or more flow rules
     */
    void removeFlowRulesIfExist(FlowRule... flowRules);

    /**
     * 对未下发过的表项进行下发
     *
     * @param flowRuleList flowRuleList
     */
    void applyFlowRuleIfNecessary(List<FlowRule> flowRuleList);

    /**
     * indicate this flowRule send success
     *
     * @param flowRuleIdentity flowRuleIdentity
     */
    void sendSuccess(FlowRuleIdentity flowRuleIdentity);

    /**
     * indicate this flowRule send fail
     *
     * @param flowRuleIdentity flowRuleIdentity
     */
    void sendFail(FlowRuleIdentity flowRuleIdentity);

    /**
     * applyFlowRuleWithoutDBCheck
     *
     * @param flowRule flowRules
     */
    void applyFlowRuleWithoutDBCheck(FlowRule... flowRule);
}
