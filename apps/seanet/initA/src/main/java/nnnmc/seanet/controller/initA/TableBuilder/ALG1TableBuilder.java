package nnnmc.seanet.controller.initA.TableBuilder;

import nnnmc.seanet.common.constants.CommonConstants;
import org.onosproject.core.ApplicationId;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionBranch;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionConditionJmp;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDrop;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoDirectTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionRelativeJump;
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

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

/**
 * @author fany
 * @since 2024/06/13
 **/
public class ALG1TableBuilder extends TableBuilder {
    public static final Logger log = LoggerFactory.getLogger(ALG1TableBuilder.class);

    public ALG1TableBuilder() {
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new ALG2TableBuilder();
    }

    // TableMode状态
    private class TableModState extends TableState {
        public TableModState(){
            // 生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildALG1Table(deviceId, appId);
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
        public TableState getNextState() {
            // 若无下一条表项，本状态结束，转入TableModState
            if(!hasNextFlowRule()){
                this.end();
            }
            return new ALG1TableBuilder.TableModState();
        }
    }

    private FlowRule buildALG1Table(DeviceId deviceId, ApplicationId appId){
        log.debug("build alg1 Table {} begin", deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, IRA_TYPE_LENGTH_IN_PACKETMETADATA);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder()
                .extension(new TableModTreatment(OFTableType.OF_EM_TABLE, ALG1_TABLE_SIZE, ALG1_TABLE_FLOWMETADATA_LEN,"ALG1Table",
                        buildDefaultInstructionBlock(deviceId,appId).id().value()),deviceId); // 添加默认指令块

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(ALG1_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId, ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        OFMatch20 iraType = new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, IRA_TYPE_LENGTH_IN_PACKETMETADATA);
        // IrA_Type = 0/2

        // IrA_Type = 1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, iraType, IRA_MULTIPATH));
        // multipath default
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));

        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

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
        // 跳转到action offset开始执行
        // instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, actionOffset));

        // UIrA += 1
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
                OFInstructionCalculateField.OFCalcType.OFPCT_ADD,
                new OFMatch20(FieldId.PACKET, UIrA_OFFSET_IN_IDP, UIrA_LEN_IN_IDP), 1
        ));
        // 比较 UIrA 与 MIrA
        instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_FIELD, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,
                new OFMatch20(FieldId.PACKET, UIrA_OFFSET_IN_IDP, UIrA_LEN_IN_IDP), new OFMatch20(FieldId.PACKET_METADATA, MIrA_OFFSET_IN_PACKETMETADATA, MIrA_LEN_IN_PACKETMETADATA), 2, 2, 1));
        // if UIrA > MIrA, goto OFIB1
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));
        // 比较 UIrA 与 AuNum
        instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_FIELD, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,
                new OFMatch20(FieldId.PACKET, UIrA_OFFSET_IN_IDP, UIrA_LEN_IN_IDP), new OFMatch20(FieldId.PACKET, PACKET_AU_NUM_OFFSET, PACKET_AU_NUM_LEN), 2, 2, 1));
        // if UIrA > AuNum, goto OFIB1
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));
        // if UIrA == 1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(30, new OFMatch20(FieldId.PACKET, UIrA_OFFSET_IN_IDP, UIrA_LEN_IN_IDP), 1));
        // if ipNum == 0
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, new OFMatch20(FieldId.PACKET_METADATA, IP_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_IP_NUM_LEN), 0));
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
                OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT,
                new OFMatch20(FieldId.PACKET, UIrA_OFFSET_IN_IDP, UIrA_LEN_IN_IDP), 1
        ));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));
        // if MIrA == 1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(17, new OFMatch20(FieldId.PACKET_METADATA, MIrA_OFFSET_IN_PACKETMETADATA, MIrA_LEN_IN_PACKETMETADATA), 1));
        // WRR
        for (int i = 0; i < 8; i++) {
            // 比较 pktNum 与 cwsList[i]
            instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_FIELD, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,
                    new OFMatch20(FieldId.PACKET_METADATA, PKT_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_PKT_NUM_LEN),
                    new OFMatch20(FieldId.PACKET_METADATA, CWS_LIST_OFFSET_IN_PACKETMETADATA + i * MULTIPATH_CWS_LIST_SINGLE_LEN, MULTIPATH_CWS_LIST_SINGLE_LEN),
                    1, 2, 2));
            instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(ALG2_TABLE_ID, 0,
                    new OFMatch20(FieldId.FLOW_METADATA, ALG1_FLOW_META_PATH_LIST_OFFSET + i * ALG1_FLOW_META_PATH_LIST_SINGLE_LEN, ALG1_FLOW_META_PATH_LIST_SINGLE_LEN)));
        }
        // if MIrA == 2
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(9, new OFMatch20(FieldId.PACKET_METADATA, MIrA_OFFSET_IN_PACKETMETADATA, MIrA_LEN_IN_PACKETMETADATA), 2));
        // WRR
        for (int i = 8; i < 12; i++) {
            // 比较 pktNum 与 cwsList[i]
            instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_FIELD, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,
                    new OFMatch20(FieldId.PACKET_METADATA, PKT_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_PKT_NUM_LEN),
                    new OFMatch20(FieldId.PACKET_METADATA, CWS_LIST_OFFSET_IN_PACKETMETADATA + i * MULTIPATH_CWS_LIST_SINGLE_LEN, MULTIPATH_CWS_LIST_SINGLE_LEN),
                    1, 2, 2));
            instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(ALG2_TABLE_ID, 0,
                    new OFMatch20(FieldId.FLOW_METADATA, ALG1_FLOW_META_PATH_LIST_OFFSET + i * ALG1_FLOW_META_PATH_LIST_SINGLE_LEN, ALG1_FLOW_META_PATH_LIST_SINGLE_LEN)));
        }
        // other relay node
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(ALG2_TABLE_ID, 0, 12));

        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);
        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.ALG1_INSBLOCK)
                .build();
        return flowRule;
    }

}
