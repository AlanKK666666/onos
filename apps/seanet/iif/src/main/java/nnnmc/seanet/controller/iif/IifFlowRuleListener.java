package nnnmc.seanet.controller.iif;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 被动监听流表事件，仅用于 IIF 指标统计（成功/失败/就绪时间），不驱动逻辑。
 */
class IifFlowRuleListener implements FlowRuleListener {
    private static final Logger log = LoggerFactory.getLogger(IifFlowRuleListener.class);
    private final short appShortId;

    IifFlowRuleListener(ApplicationId appId) {
        this.appShortId = appId.id();
    }

    @Override
    public void event(FlowRuleEvent event) {
        FlowRule rule = event.subject();
        if (rule == null || rule.appId() != appShortId) {
            return; // 只统计 IIF 自己的规则
        }
        DeviceId deviceId = rule.deviceId();
        switch (event.type()) {
            case RULE_ADDED:
                MetricsIif.markSuccess(deviceId);
                // 首条成功视为设备就绪
                MetricsIif.done(deviceId);
                break;
            case RULE_ADD_FAILED:
            case RULE_REMOVE_FAILED:
                MetricsIif.markFail(deviceId);
                break;
            default:
                break;
        }
    }
}
