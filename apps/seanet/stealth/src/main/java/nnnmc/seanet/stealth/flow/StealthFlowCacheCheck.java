package nnnmc.seanet.stealth.flow;

import nnnmc.seanet.stealth.alarm.StealthAlarmType;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.pof.FlowRuleType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthFlowCacheCheck {

    private static final Logger log = LoggerFactory.getLogger(StealthFlowCacheCheck.class);
    private static final int FLOW_APPLY_TIME_OUT = 10;

    public static void  checkFlowTimeOut(
            FlowRuleService flowRuleService,
            ApplicationAlarmService applicationAlarmService,
            ApplicationId appId
    ){
        log.debug("check flow apply.");
        Iterable<FlowEntry> flowEntries = flowRuleService.getFlowEntriesById(appId);
        for (FlowEntry flowEntry:flowEntries){
            if (
                    flowEntry.type() == FlowRuleType.FLOW_MOD &&
                    flowEntry.state() == FlowEntry.FlowEntryState.PENDING_ADD &&
                    flowEntry.life() > FLOW_APPLY_TIME_OUT
            ){
                applicationAlarmService.sendAlarm(
                        new AlarmInfo(
                                StealthAlarmType.CvtrsFlowRuleFailed,
                                AlarmInfo.AlarmLevel.CRITICAL,
                                "flowRule:{}"+flowEntry));
                log.warn("FlowRule id:{}  device:{} table:{} apply time out.",
                        flowEntry.id(), flowEntry.deviceId(),flowEntry.table());
            }
        }
    }
}
