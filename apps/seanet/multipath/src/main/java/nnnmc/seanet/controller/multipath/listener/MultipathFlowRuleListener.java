package nnnmc.seanet.controller.multipath.listener;

import nnnmc.seanet.controller.multipath.beans.MultipathAlarmType;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.cache.MultipathCacheService;
import nnnmc.seanet.controller.multipath.service.MultipathNetStatsCollectingService;
import nnnmc.seanet.controller.multipath.util.MultipathCommonUtil;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.net.flow.*;
import org.onosproject.net.flow.criteria.Criterion;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.pof.FlowModTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Objects;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/12
 * @since SeaCentralCtl 1.4.0
 **/
public class MultipathFlowRuleListener implements FlowRuleListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathFlowRuleListener.class);

    private final MultipathCacheService cacheService;
    private final ApplicationAlarmService alarmService;

    private final MultipathNetStatsCollectingService netStatsCollectingService;

    public MultipathFlowRuleListener(MultipathCacheService cacheService, ApplicationAlarmService alarmService, MultipathNetStatsCollectingService netStatsCollectingService) {
        this.cacheService = cacheService;
        this.alarmService = alarmService;
        this.netStatsCollectingService = netStatsCollectingService;
    }

    @Override
    public void event(FlowRuleEvent event) {
        switch (event.type()) {
            case RULE_FAILED:
                processRuleFailed(event);
            case RULE_ADDED:
                cacheService.invalidTimeoutCache(event.subject());
            case RULE_UPDATED:
                processPktLossUpdateFlowMod(event);
            default:
                break;
        }
    }

    /**
     * 处理表项下发失败事件
     *
     * @param event 事件
     */
    private void processRuleFailed(FlowRuleEvent event) {
        FlowRule flowRule = event.subject();
        if (Objects.nonNull(flowRule) && cacheService.contains(flowRule)) {
            LOGGER.warn("multipath add flow entry failed, send alarm.");
            cacheService.invalidTimeoutCache(flowRule);
            AlarmInfo alarmInfo = new AlarmInfo(MultipathAlarmType.ADD_FLOW_ENTRY_FAILED, AlarmInfo.AlarmLevel.MAJOR,
                    String.format("device: %s add multipath entry failed. flowId=%s", flowRule.deviceId(), flowRule.id()));
            boolean ret = alarmService.sendAlarm(alarmInfo);
            if (!ret) {
                LOGGER.error("multipath send add flow entry failed alarm info. deviceId={}, flowId={}",
                        flowRule.deviceId(), flowRule.id());
            }
        }
    }

    private void processPktLossUpdateFlowMod(FlowRuleEvent event){
        FlowRule flowRule = event.subject();
        if(Objects.nonNull(flowRule) && flowRule.tableId() == MultipathConsts.HEIG_REL_EG_TABLEID){
            LOGGER.info("recieve high rel eg flow update");
            byte[] flowMetaData = parseFlowEntryMetadata(flowRule);
            if(flowMetaData.length<=0){
                return;
            }
            ByteBuffer bb = ByteBuffer.wrap(flowMetaData);
            byte[] temp = new byte[4];
            bb.get(temp);
            Long pktTotal = Long.parseLong(MultipathCommonUtil.toHexString(temp),16);
            bb.get(temp);
            Long pktLoss = Long.parseLong(MultipathCommonUtil.toHexString(temp),16);
            List<OFMatchX> matchList = parseMatchList(flowRule);
            if(matchList == null){
                return;
            }
            Ip6Address srcIp = Ip6Address.valueOf(matchList.get(0).getValue());
            Ip6Address dstIp = Ip6Address.valueOf(matchList.get(1).getValue());
            LOGGER.info("flowRule Update; srcIp {}, dstIp{}, pkttotal {}, pktloss {}",srcIp,dstIp,pktTotal,pktLoss);
            netStatsCollectingService.updatePktLossOnFlowModChange(srcIp,dstIp,pktTotal,pktLoss,System.currentTimeMillis());
        }


    }

    public  byte[] parseFlowEntryMetadata(FlowRule entry) {
        if (Objects.nonNull(entry)) {
            for (Instruction instruction : entry.treatment().allInstructions()) {
                if (instruction instanceof Instructions.ExtensionInstructionWrapper) {
                    ExtensionTreatment extensionTreatment = ((Instructions.ExtensionInstructionWrapper) instruction)
                            .extensionInstruction();
                    if (extensionTreatment instanceof FlowModTreatment) {
                        FlowModTreatment flowTreatment = (FlowModTreatment) extensionTreatment;
                        return flowTreatment.getFlowMetadata();
                    }
                }
            }
        }
        return ByteBuffer.allocate(0).array();
    }
    public List<OFMatchX> parseMatchList(FlowRule entry){
        if(Objects.nonNull(entry)){
            for(Instruction ins:((DefaultTrafficTreatment) entry.treatment()).allInstructions()) {
                if(ins instanceof Instructions.ExtensionInstructionWrapper) {
                    ExtensionCriterion extensionSelector=(ExtensionCriterion)((DefaultTrafficSelector)(entry.selector())).getCriterion(Criterion.Type.EXTENSION);
                    List<OFMatchX> matchList = ((org.onosproject.pof.OFMatchXSelector)extensionSelector.extensionSelector()).getMatchList();
                    return matchList;
                }
            }
        }
        return null;
    }

}
