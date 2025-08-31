package nnnmc.seanet.highrel.listener;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.highrel.bean.HighRelAlarmType;
import nnnmc.seanet.highrel.util.HighRelCommon;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.floodlightpof.protocol.OFFlowFailed;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author fany
 * @since 2023/11/24
 **/
public class HighRelFlowRuleListener implements FlowRuleListener {
    private static final Logger log = LoggerFactory.getLogger(HighRelFlowRuleListener.class);

    private final ApplicationAlarmService appAlarmService;

    public HighRelFlowRuleListener(ApplicationAlarmService appAlarmService) {
        this.appAlarmService = appAlarmService;
    }

    @Override
    public void event(FlowRuleEvent event) {
        processFlowRuleEvent(event);
    }

    private void processFlowRuleEvent(FlowRuleEvent event) {
        FlowRule flowRule = event.subject();
        DeviceId deviceId = flowRule.deviceId();
        TableId tableId = event.subject().table();
        if(CheckDevice.checkPof(deviceId)){
            log.debug("flow rule event, deviceId={}, event.type()={}, rule.type()={}.", deviceId, event.type(), flowRule.type());
            switch (event.type()) {
                case RULE_FAILED: {
                    FlowEntry rule = (FlowEntry) flowRule;
                    if (tableId instanceof IndexTableId && ((IndexTableId) tableId).id() == HighRelCommon.HRL_RECEIVE_TABLE_ID ||
                            tableId instanceof IndexTableId && ((IndexTableId) tableId).id() == HighRelCommon.HRL_SEND_TABLE_ID) {
                        log.info("err type {}, err code {}", rule.errType(), rule.errCode());

                        if (rule.errCode() == OFFlowFailed.FlowModFailedCode.TABLE_FULL.ordinal()) {
                            log.error("table full, deviceId = {}, tableId = {}, cookies = {}", deviceId, ((IndexTableId) tableId).id(), rule.id().value());
                            String content = String.format("HighRel table full, deviceId = %s, tableId = %s, cookies = %s", deviceId, ((IndexTableId) tableId).id(), rule.id().value());
                            appAlarmService.sendAlarm(new AlarmInfo(HighRelAlarmType.HIGH_REL_TABLE_FULL, AlarmInfo.AlarmLevel.CRITICAL, content));
                        } else {
                            log.error("rule failed, deviceId = {}, tableId = {}, cookies = {}", deviceId, ((IndexTableId) tableId).id(), rule.id().value());
                            String content = String.format("HighRel rule failed, deviceId = %s, tableId = %s, cookies = %s", deviceId, ((IndexTableId) tableId).id(), rule.id().value());
                            appAlarmService.sendAlarm(new AlarmInfo(HighRelAlarmType.HIGH_REL_ENTRY_FAILED, AlarmInfo.AlarmLevel.CRITICAL, content));
                        }
                    }
                    break;
                }
                case RULE_REMOVED: {
                    FlowEntry rule = (FlowEntry) flowRule;
                    if (tableId instanceof IndexTableId && ((IndexTableId) tableId).id() == HighRelCommon.HRL_RECEIVE_TABLE_ID ||
                            tableId instanceof IndexTableId && ((IndexTableId) tableId).id() == HighRelCommon.HRL_SEND_TABLE_ID) {
                        log.info("flow removed, deviceId = {}, tableId = {}, cookies = {}", deviceId, ((IndexTableId) tableId).id(), rule.id().value());
                    }
                    break;
                }
                default:
                    break;
            }
        }
    }

}
