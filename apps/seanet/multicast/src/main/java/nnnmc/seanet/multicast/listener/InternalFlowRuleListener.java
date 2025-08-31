package nnnmc.seanet.multicast.listener;

import nnnmc.seanet.multicast.constant.MulticastAlarmType;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.AppContextUtil;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InternalFlowRuleListener implements FlowRuleListener {
    private final Logger log = LoggerFactory.getLogger(getClass());

    protected MulticastService multicastService;

    private InternalFlowRuleListener() {
    }

    public InternalFlowRuleListener(MulticastService multicastService) {
        this.multicastService = multicastService;
    }

    @Override
    public void event(FlowRuleEvent event) {
        FlowRule rule = event.subject();
        DeviceId deviceId = rule.deviceId();
        if (!AppContextUtil.isCurrentApp(rule.appId())
                || !ClusterHelper.checkPofAndMaster(deviceId)) {
            return;
        }

        if (event.type().equals(FlowRuleEvent.Type.RULE_FAILED)) {
            // alarm
            String deviceDesc = multicastService.getDeviceDesc(deviceId);
            multicastService.sendAlarm(MulticastAlarmType.FLOWRULE_ERROR,
                    AlarmInfo.AlarmLevel.CRITICAL, "deviceId=" + deviceDesc + ",failed table=" + rule.table() + ",failed rule=" + rule);
            log.error("rule Failed! {}, table:{}, rule:{}", deviceId, rule.table(), rule);
        } else if (event.type().equals(FlowRuleEvent.Type.RULE_ADDED)) {
            log.info("rule Added! {}, table:{}, rule:{}", deviceId, rule.table(), rule.id().toString());
            log.trace("{}", rule);
        } else if (event.type().equals(FlowRuleEvent.Type.RULE_REMOVED)) {
            log.info("rule Removed! {}, table:{}, rule:{}", deviceId, rule.table(), rule.id().toString());
            log.trace("{}", rule);
        } else {
            log.debug("rule event:{} {}, table:{}, rule:{}", event.type(), deviceId, rule.table(), rule.id().toString());
            log.trace("{}", rule);
        }
    }
}
