package nnnmc.seanet.controller.initA.TableBuilder;

import nnnmc.seanet.common.constants.CommonConstants;
import org.onosproject.core.ApplicationId;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoDirectTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionRelativeJump;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetFieldFromMetadata;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionWriteMetadata;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMoveGlbMetadataOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetGlbMetadataOffset;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

/**
 * @author fany
 * @since 2024/06/13
 **/
public class ALG2TableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(ALG2TableBuilder.class);

    public ALG2TableBuilder() {
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new Ofib1TableBuilder();
    }

    // TableMode状态
    private class TableModState extends TableState {
        public TableModState(){
            // 生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildALG2Table(deviceId, appId);
            // 添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
            // 初始化流表构造函数迭代器
            initIterator();
        }

        @Override
        public TableState getNextState(){
            // 若无下一条表项，本状态结束，不再转入其他状态
            if(!hasNextFlowRule()){
                this.end();
            }
            return this;
        }
    }

    // Entry状态
    private class InsblockState extends TableState {
        public InsblockState(){
            // 生成流表构造函数
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDefaultInstructionBlock(deviceId, appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInstructionBlock(deviceId, appId);
            // 添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entryInsblock);
            // 初始化流表构造函数迭代器
            initIterator();
        }

        @Override
        public TableState getNextState(){
            // 若无下一条表项，本状态结束，转入TableModState
            if(!hasNextFlowRule()){
                this.end();
            }
            return new ALG2TableBuilder.TableModState();
        }
    }

    private FlowRule buildALG2Table(DeviceId deviceId, ApplicationId appId){
        log.debug("build alg2 Table {} begin", deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        TableModTreatment tableTreatment = new TableModTreatment(OFTableType.OF_LINEAR_TABLE, ALG2_TABLE_SIZE, ALG2_TABLE_FLOWMETADATA_LEN, "ALG2Table", buildDefaultInstructionBlock(deviceId,appId).id().value());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(tableTreatment, deviceId); // 添加默认指令块

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(ALG2_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();
        return flowRule;
    }

    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId, ApplicationId appId) {
        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, 0));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();
        return flowRule;
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId, ApplicationId appId) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        OFMatch20 actionOffset = new OFMatch20(FieldId.FLOW_METADATA, 0, 1*8);
        OFMatch20 UIrAPktOfMatch = new OFMatch20(FieldId.PACKET, UIrA_OFFSET_IN_IDP, UIrA_LEN_IN_IDP);
        OFMatch20 mIra = new OFMatch20(FieldId.PACKET_METADATA, MIrA_OFFSET_IN_PACKETMETADATA,MIrA_LEN_IN_PACKETMETADATA);
        // 跳转到action offset开始执行
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, actionOffset));
        // multipath
        // single relay node
        // set gIndex's ip to packet auxSeaId, set gIndex's ip to packet dstIp
        for (int i = 0; i < 8; i++) {
            instructionBlockModTreatment.addInstruction(new OFInstructionSetGlbMetadataOffset(
                    new OFMatch20(FieldId.PACKET_METADATA, GLOBAL_INDEX_OFFSET_IN_PACKETMETADATA + i*2*8, 2*8)));
            instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(
                    new OFMatch20(FieldId.PACKET, PACKET_AUXSEAID_OFFSET + 20*8 + 32, 16*8), 0, MetadataType.GLOBAL_METADATA1));   
            instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16 * 8),
                new OFMatch20(FieldId.GLOBAL_METADATA1, 0, 16 * 8)
            ));
            instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0,
                    new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA)));
        }
        // double relay node
        for (int i = 1; i < 6; i+=2) {
            instructionBlockModTreatment.addInstruction(new OFInstructionSetGlbMetadataOffset(
                    new OFMatch20(FieldId.PACKET_METADATA, GLOBAL_INDEX_OFFSET_IN_PACKETMETADATA + i*2*8, 2*8)));
            instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(
                    new OFMatch20(FieldId.PACKET, PACKET_AUXSEAID_OFFSET + 20*8 + 32, 16*8), 0, MetadataType.GLOBAL_METADATA1));
            instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16 * 8),
                new OFMatch20(FieldId.GLOBAL_METADATA1, 0, 16 * 8)
            ));


            instructionBlockModTreatment.addInstruction(new OFInstructionSetGlbMetadataOffset(
                    new OFMatch20(FieldId.PACKET_METADATA, GLOBAL_INDEX_OFFSET_IN_PACKETMETADATA + (i+1)*2*8, 2*8)));
            instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(
                    new OFMatch20(FieldId.PACKET, PACKET_AUXSEAID_OFFSET + 20*8 + 20*8 + 32, 16*8), 0, MetadataType.GLOBAL_METADATA1));

            instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0,
                    new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA)));
        }
        // other relay node
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16 * 8),
                new OFMatch20(FieldId.PACKET, PACKET_AUXSEAID_OFFSET + 2 * 20 * 8 + 32, 16 * 8)
        ));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0,
                new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA)));

        // underlay path
        //set uira=MIrA
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                UIrAPktOfMatch,
                mIra
        ));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);
        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.ALG2_INSBLOCK)
                .build();
        return flowRule;
    }

}
