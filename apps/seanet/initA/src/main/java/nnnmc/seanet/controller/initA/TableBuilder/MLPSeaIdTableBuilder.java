package nnnmc.seanet.controller.initA.TableBuilder;

import nnnmc.seanet.common.constants.CommonConstants;
import org.onosproject.core.ApplicationId;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionBranch;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDrop;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDup;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetGlbMetadataOffset;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

/**
 * 完成ID解析表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class MLPSeaIdTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(MLPSeaIdTableBuilder.class);

    public MLPSeaIdTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new ALG1TableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildMLPSeaIdTable(deviceId, appId);
            //添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState(){
            //若无下一条表项，本状态结束，不再转入其他状态
            if(!hasNextFlowRule()){
                this.end();
            }
            return this;
        }


    }
    //Entry状态
    private class InsblockState extends TableState{

        public InsblockState(){
            //生成流表构造函数
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDefaultInstructionBlock(deviceId, appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInstructionBlock(deviceId, appId);
            FlowRuleBuilder entryElseInsblock = (deviceId, appId) -> buildElseEntryInstructionBlock(deviceId, appId);
            //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entryInsblock);
            addFlowRuleBuilder(entryElseInsblock);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState(){
            //若无下一条表项，本状态结束，转入TableModState
            if(!hasNextFlowRule()){
                this.end();
            }
            return new TableModState();
        }

    }

    private FlowRule buildMLPSeaIdTable(DeviceId deviceId, ApplicationId appId){
        log.debug("buildIdResolutionTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, HASH_OFFSET_IN_PACKETMETADATA, 20*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,MLPSEAID_TABLE_SIZE,MLPSEAID_TABLE_FLOWMETADATA_LEN,"MLPSeaIdTable",buildDefaultInstructionBlock(deviceId,appId).id().value()),deviceId);//添加默认指令块


        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(MLPSEAID_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId, ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //iraType
        OFMatch20 iraType = new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, IRA_TYPE_LENGTH_IN_PACKETMETADATA);
        OFMatch20 pktOffset = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
        OFMatch20 auxOffset = new OFMatch20(FieldId.PACKET_METADATA, AUXID_OFFSET_IN_PACKETMETADATA, 1*8);
        //iratype=1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(10, iraType, IRA_MULTIPATH));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetGlbMetadataOffset(0));
        // pktNum += 1
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
                OFCalcType.OFPCT_ADD,
                new OFMatch20(FieldId.GLOBAL_METADATA1, SEAID_FLOW_META_PKT_NUM_OFFSET, MULTIPATH_PKT_NUM_LEN), 1
        ));
        // if pktNum == sampleInterval(now fix 16)
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(
                2,
                new OFMatch20(FieldId.GLOBAL_METADATA1, SEAID_FLOW_META_PKT_NUM_OFFSET, MULTIPATH_PKT_NUM_LEN),
                MULTIPATH_PKT_SAMPLE_INTERVAL
        ));
        // set pktNum = 0
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.GLOBAL_METADATA1, SEAID_FLOW_META_PKT_NUM_OFFSET, MULTIPATH_PKT_NUM_LEN),
                "0"
        ));
        // set ipNum(pktMeta), pktNum(pktMeta) = 0
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, IP_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_IP_NUM_LEN),
                "0"
        ));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, PKT_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_PKT_NUM_LEN),
                "0"
        ));
        // if pktNum == 0
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(
                3,
                new OFMatch20(FieldId.GLOBAL_METADATA1, SEAID_FLOW_META_PKT_NUM_OFFSET, MULTIPATH_PKT_NUM_LEN),
                1
        ));
        instructionBlockModTreatment.addInstruction(new OFInstructionDup(ALG1_TABLE_ID));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(ALG1_TABLE_ID));
        //drop
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);
        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        // multipath
        // pktNum += 1
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
                OFCalcType.OFPCT_ADD,
                new OFMatch20(FieldId.FLOW_METADATA, SEAID_FLOW_META_PKT_NUM_OFFSET, MULTIPATH_PKT_NUM_LEN), 1
        ));
        // if pktNum == wpNum
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(
                2,
                new OFMatch20(FieldId.FLOW_METADATA, SEAID_FLOW_META_PKT_NUM_OFFSET, MULTIPATH_PKT_NUM_LEN),
                new OFMatch20(FieldId.FLOW_METADATA, SEAID_FLOW_META_WP_NUM_OFFSET, MULTIPATH_WP_NUM_LEN)
        ));
        // set pktNum = 0
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.FLOW_METADATA, SEAID_FLOW_META_PKT_NUM_OFFSET, MULTIPATH_PKT_NUM_LEN),
                "0"
        ));
        // set ipNum to pktMeta
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, IP_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_IP_NUM_LEN),
                new OFMatch20(FieldId.FLOW_METADATA, SEAID_FLOW_META_IP_NUM_OFFSET, MULTIPATH_IP_NUM_LEN)
        ));
        // set gIndex to pktMeta
        for (int i = 0; i < 8; i++) {
            instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                    new OFMatch20(FieldId.PACKET_METADATA, GLOBAL_INDEX_OFFSET_IN_PACKETMETADATA + i * MULTIPATH_GLOBAL_INDEX_SINGLE_LEN, MULTIPATH_GLOBAL_INDEX_SINGLE_LEN),
                    new OFMatch20(FieldId.FLOW_METADATA, SEAID_FLOW_META_IP_GLOBAL_INDEX_OFFSET + i * MULTIPATH_GLOBAL_INDEX_SINGLE_LEN, MULTIPATH_GLOBAL_INDEX_SINGLE_LEN)
            ));
        }
        // set pktNum to pktMeta
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, PKT_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_PKT_NUM_LEN),
                new OFMatch20(FieldId.FLOW_METADATA, SEAID_FLOW_META_PKT_NUM_OFFSET, MULTIPATH_PKT_NUM_LEN)
        ));
        // set cwsList to pktMeta
        for (int i = 0; i < 12; i++) {
            instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                    new OFMatch20(FieldId.PACKET_METADATA, CWS_LIST_OFFSET_IN_PACKETMETADATA + i * MULTIPATH_CWS_LIST_SINGLE_LEN, MULTIPATH_CWS_LIST_SINGLE_LEN),
                    new OFMatch20(FieldId.FLOW_METADATA, SEAID_FLOW_META_CWS_LIST_OFFSET + i * MULTIPATH_CWS_LIST_SINGLE_LEN, MULTIPATH_CWS_LIST_SINGLE_LEN)
            ));
        }
        // goto ALG1
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(ALG1_TABLE_ID));


        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.MLPSEAID_INSBLOCK)
                .build();

        return flowRule;
    }

    private FlowRule buildElseEntryInstructionBlock(DeviceId deviceId, ApplicationId appId) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        // set ipNum(pktMeta) = 0
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, IP_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_IP_NUM_LEN), "0"
        ));
        // set pktNum(pktMeta) = 0
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.PACKET_METADATA, PKT_NUM_OFFSET_IN_PACKETMETADATA, MULTIPATH_PKT_NUM_LEN), "0"
        ));
        // goto ALG1
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(ALG1_TABLE_ID));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.MLPSEAID_ELSE_INSBLOCK)
                .build();

        return flowRule;
    }

}
