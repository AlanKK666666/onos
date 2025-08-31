package nnnmc.seanet.overlay.flowrulesender;

import nnnmc.seanet.overlay.Overlay;
import nnnmc.seanet.overlay.OverlayUtil;
import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.entity.OverlayLink;
import nnnmc.seanet.overlay.entity.OverlayRoute;

import nnnmc.seanet.overlay.service.OverlayMongoService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.Interface;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.net.flow.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.common.constants.CommonConstants;


import org.onlab.packet.Ip6Address;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;

import static nnnmc.seanet.overlay.Constants.*;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2023/11/25
 * @since SeaCentralCtl 1.4.0
 **/
public class FlowRuleBuilder {
    private static final Logger log = LoggerFactory.getLogger(FlowRuleBuilder.class);
    private FlowRuleBuilder(){};


    /**
     * 构建ofib1表指令块
     * @param deviceId 目标设备
     * @return 指令块FlowRule
     */
    public static FlowRule buildOfib1EntryInsBlock(DeviceId deviceId){
        //TODO 指令块变更
        log.debug("buildForwardInstructionBlockForOverlayStep1, deviceId = {} start",deviceId);

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(new OFMatch20(FieldId.PACKET_METADATA, (INDEX_OFFSET_IN_PACKETMETADATA), (INDEX_LEN)), new OFMatch20(FieldId.FLOW_METADATA, 0, (INDEX_LEN))));
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA, (INDEX_OFFSET_IN_PACKETMETADATA), (INDEX_LEN)), new OFMatch20(FieldId.PACKET, 44*8, 6)));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(oFib2TableId, 0, new OFMatch20(FieldId.PACKET_METADATA, (INDEX_OFFSET_IN_PACKETMETADATA), (INDEX_LEN))));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .fromApp(OverlayUtil.getInstance().getAppId())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        log.debug("buildForwardInstructionBlockForOverlayStep1({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());

        return blockFlowRule;
    }
    /**
     * 构建ofib2表指令块
     * @param deviceId 目标设备
     * @return 指令块FlowRule
     */
    public static FlowRule buildOfib2EntryInsBlock(DeviceId deviceId){
        //TODO 指令块变更
        log.debug("buildForwardInstructionBlockForOverlayStep2, deviceId = {} start",deviceId);

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA),new OFMatch20(FieldId.FLOW_METADATA,SRCINDEX_OFFSET_FLOWMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA)));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(oFib3TableId, 0, new OFMatch20(FieldId.FLOW_METADATA, 0, (INDEX_LEN))));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .fromApp(OverlayUtil.getInstance().getAppId())
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        log.debug("buildForwardInstructionBlockForOverlayStep2({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());

        return blockFlowRule;
    }
    /**
     * 构建ofib2表指令块
     * @param deviceId 目标设备
     * @return 指令块FlowRule
     */
    public static FlowRule buildOfib3EntryInsBlock(DeviceId deviceId){
        //TODO 指令块变更
        log.debug("buildForwardInstructionBlockForOverlayStep3, deviceId = {} start",deviceId);

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (24*8), (16*8)),(0*8), MetadataType.FLOW_METADATA));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,28*8, 16*8),new OFMatch20(FieldId.PACKET,(24*8), (16*8))));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(srcTableId, 0, new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA)));

        //TODO TTL、ECMP

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .fromApp(OverlayUtil.getInstance().getAppId())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        log.debug("buildForwardInstructionBlockForOverlayStep3({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());

        return blockFlowRule;
    }

    /**
     * 构建ofib1表localIp表项指令块
     * @param deviceId 目标设备
     * @return 指令块FlowRule
     */
    public static FlowRule buildOfib1LocalIpEntryInsBlock(DeviceId deviceId){
        //TODO 指令块变更
        log.debug("buildForwardInstructionBlockForOverlayStep1, deviceId = {} start",deviceId);

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(new OFMatch20(FieldId.PACKET_METADATA, GATEWAY_FLAG_OFFSET_IN_PACKETMETADATA, 1),"01"));//gateway flag =1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET_METADATA, INT_FLAG_IN_PACKETMETADATA, (1)),1));//int_flag=1
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(intTableId));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(srcTableId, 0, new OFMatch20(FieldId.FLOW_METADATA, 16*8, (1*8))));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .fromApp(OverlayUtil.getInstance().getAppId())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        log.debug("buildForwardInstructionBlockForOverlayStep1({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());

        return blockFlowRule;
    }
    /**
     * 构建ofib1表localIp表项
     *
     * @param deviceId 设备id
     * @param localIp 目的地址
     * @return flowrule
     */
    public static FlowRule buildOverlayLocalIpFlowEntry(DeviceId deviceId, Ip6Address localIp) {
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET_METADATA, (EXT_ADDR_OFFSET_IN_PACKETMETADATA), (16*8), CommonUtil.bytesToHex(localIp.getIp6Address().toOctets()), "ffffffffffffffffffffffffffffffff");


        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.OFIB1_INSBLOCK);
        flowModTreatment.setFlowmetadaLen(5);
        flowModTreatment.putBytes2FlowMetadata(0, new byte[]{(byte) (CommonConstants.OFIB1_LOCAL_IP_INS_OFFSET & 0xFF)});


        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(OverlayUtil.getInstance().getAppId())
                .forDevice(deviceId)
                .forTable(oFibTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        return flowRule;
    }
    /**
     * 构建ofib1表表项
     *
     * @param deviceId 设备id
     * @param dstIp 目的地址
     * @return flowrule
     */
    public static FlowRule buildOverlayStep1FlowEntry(DeviceId deviceId, Ip6Address dstIp, int index) {
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET_METADATA, (EXT_ADDR_OFFSET_IN_PACKETMETADATA), (16*8), CommonUtil.bytesToHex(dstIp.getIp6Address().toOctets()), "ffffffffffffffffffffffffffffffff");


        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.OFIB1_INSBLOCK);
        flowModTreatment.setFlowmetadaLen(5);
        int flowMetaData = index * MAX_TOPOLOGY_NUM;

//		log.info("OverlayStep1 index({}) end, metadata={}",nodeFlowIndexMap.get(deviceId).get(oFibTableId).get(dstIp), flowMetaData);
        flowModTreatment.putBytes2FlowMetadata(0, new byte[]{(byte) (CommonConstants.OFIB1_NONLOCAL_IP_INS_OFFSET & 0xFF)});
        flowModTreatment.putBytes2FlowMetadata(1, CommonUtil.intToByteArray(flowMetaData));

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(OverlayUtil.getInstance().getAppId())
                .forDevice(deviceId)
                .forTable(oFibTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        return flowRule;
    }

    /**
     * 构造ofib2表项
     * @param deviceId
     * @param topoId
     * @param ofib1Index
     * @param ofib3Index
     * @return ofib2 flowrule
     */
    public static FlowRule buildOverlayStep2FlowEntry(DeviceId deviceId, int topoId, int ofib1Index, int ofib3Index, int srcIndex) {
        OFMatchXSelector selector = new OFMatchXSelector();


        int index = ofib1Index * MAX_TOPOLOGY_NUM + topoId;

//		log.info("OverlayStep2 index({})",index);


        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.OFIB2_INSBLOCK, index);
        flowModTreatment.setFlowmetadaLen(5);
        flowModTreatment.putBytes2FlowMetadata(0, CommonUtil.intToByteArray(ofib3Index));
        flowModTreatment.putBytes2FlowMetadata(4, new byte[]{(byte) (srcIndex & 0xFF)});

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .withCookie(index)
                .fromApp(OverlayUtil.getInstance().getAppId())
                .forDevice(deviceId)
                .forTable(oFib2TableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        return flowRule;
    }

    /**
     * 构造ofib3表项
     * @param deviceId
     * @param nextHopIp
     * @param ofib3Index
     * @return ofib3 flowrule
     */
    public static FlowRule buildOverlayStep3FlowEntry(DeviceId deviceId,Ip6Address nextHopIp, int ofib3Index) {
        OFMatchXSelector selector = new OFMatchXSelector();

        int index = ofib3Index;

        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.OFIB3_INSBLOCK, index);
        flowModTreatment.setFlowmetadaLen(16);
        flowModTreatment.putBytes2FlowMetadata(0, nextHopIp.getIp6Address().toOctets());

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(OverlayUtil.getInstance().getAppId())
                .withCookie(index)
                .forDevice(deviceId)
                .forTable(oFib3TableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        return flowRule;
    }

    /**
     * 检查是否存在配置冲突，生成表项下发任务需要下发的表项，改变数据库配置，并将生成表项放入表项下发列表
     * @param flowRuleDispatchQueue 表项下发列表
     * @param flowRuleTasks 表项下发任务
     * @return 0 成功，-1数据库写失败，其余为各类任务定义的配置冲突情况
     */
    public static synchronized int generateRuleListAndChangeConfig(ConcurrentLinkedQueue<FlowRuleList> flowRuleDispatchQueue, FlowRuleTask... flowRuleTasks){
        List<FlowRuleList> res = new ArrayList<>();
        for(FlowRuleTask flowRuleTask : flowRuleTasks){
            int checkRes = flowRuleTask.changeConfig();
            if(checkRes != 0){
                if(checkRes == -1){//数据库写失败，则放弃转化的流表，不进行下发
                    log.error("DB write failed! devivce: {} task: {}", flowRuleTask.deviceId,flowRuleTask.getClass());
                    res.clear();
                }
                return checkRes;
            }
            log.info("==============task generate. device: {} , task : {}",flowRuleTask.deviceId,flowRuleTask.getClass());
            res.addAll(flowRuleTask.generatRules());
        }
        flowRuleDispatchQueue.addAll(res);
        return 0;
    }
}
