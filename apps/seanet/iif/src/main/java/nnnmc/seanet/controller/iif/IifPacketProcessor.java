package nnnmc.seanet.controller.iif;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Deque;

/** IIF 模式：遇到触发包 -> 立即按固定序列下发一条规则；不等待确认/不重试 */
class IifPacketProcessor implements PacketProcessor {
    private static final Logger log = LoggerFactory.getLogger(IifPacketProcessor.class);
    private final FlowRuleService flowRuleService;
    private final IifSequenceFactory sequence;
    private final ApplicationId appId;

    IifPacketProcessor(FlowRuleService flowRuleService, IifSequenceFactory sequence, ApplicationId appId) {
        this.flowRuleService = flowRuleService;
        this.sequence = sequence;
        this.appId = appId;
    }

    @Override
    public void process(PacketContext context) {
        if (context == null || context.inPacket() == null) return;
        DeviceId deviceId = context.inPacket().receivedFrom().deviceId();
        MetricsIif.markAttempt(deviceId);

        try {
            FlowRule rule = sequence.next(deviceId, appId);
            if (rule != null) {
                flowRuleService.applyFlowRules(rule); // 不校验、不等待
                log.info("[iif] installed one rule on trigger: dev={}, table={}", deviceId, rule.table());
            }
        } catch (Exception e) {
            log.warn("[iif] failed to build/apply rule: {}", e.getMessage());
        }
    }
}
