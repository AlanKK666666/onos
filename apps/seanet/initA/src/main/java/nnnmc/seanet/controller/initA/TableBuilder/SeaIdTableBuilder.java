package nnnmc.seanet.controller.initA.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import nnnmc.seanet.common.constants.CommonConstants;
/**
 * 完成ID解析表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class SeaIdTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(SeaIdTableBuilder.class);

    public SeaIdTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new IpChangeTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildSeaIdTable(deviceId, appId);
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
            //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entryInsblock);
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

    private FlowRule buildSeaIdTable(DeviceId deviceId, ApplicationId appId){
        log.debug("buildIdResolutionTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, IRA_TYPE_LENGTH_IN_PACKETMETADATA);
        selector.addOFMatch20(FieldId.PACKET, 0, 20*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,SEAID_TABLE_SIZE,SEAID_TABLE_FLOWMETADATA_LEN,"SeaIdTable",buildDefaultInstructionBlock(deviceId,appId).id().value()),deviceId);//添加默认指令块


        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(SEAID_TABLE_ID)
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
        //iratype=0/2 pktin
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, iraType, IRA_ZERO));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        //iratype=1 :src_flag set 1,extaddr set next ip. offset to idp , goto inttable
        OFMatch20 srcFlag = new OFMatch20(FieldId.PACKET_METADATA, SRCFLAG_OFFSET_IN_PACKETMETADATA, 1);
        OFMatch20 extAddr = new OFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, 16*8);
        OFMatch20 nextIp = new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16*8);
        OFMatch20 ofMatch20_idp_offset = new OFMatch20(FieldId.PACKET_METADATA, IDP_OFFSET_IN_PACKETMETADATA, 8);
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(5, iraType, IRA_MULTIPATH));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(srcFlag, "01"));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(nextIp, extAddr));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_idp_offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(INT_TABLE_ID));
        //iratype=2 : pktin
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(4, iraType, IRA_STEALTH));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, pktOffset, auxOffset));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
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
        OFMatch20 actionOffset = new OFMatch20(FieldId.FLOW_METADATA, 0, 1*8);
        OFMatch20 ofMatch20_idp_offset = new OFMatch20(FieldId.PACKET_METADATA, IDP_OFFSET_IN_PACKETMETADATA, 8);

        //包偏移到idp头
        //偏移置回IDP头
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_idp_offset));
        //跳转到action offset开始执行
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, actionOffset));
        //multicast
        OFMatch20 multicastOfMatchNum = new OFMatch20(FieldId.FLOW_METADATA, 1 * 8, 1 * 8);
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, multicastOfMatchNum));
        for (int i = SEAID_TABLE_FLOWMETADATA_LEN - 2; i >= 2; i-=2) {
            instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(30, 0, new OFMatch20(FieldId.FLOW_METADATA, i * 8, 2 * 8), OFInstructionGotoDirectTable.GotoType.GOTOM));
        }
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        // multipath
        //stealth
        // 加上偏移
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(
                new OFMatch20(FieldId.FLOW_METADATA,2*8,2*8),
                new OFMatch20(FieldId.FLOW_METADATA,4*8,2*8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
                OFCalcType.OFPCT_ADD,
                new OFMatch20(FieldId.FLOW_METADATA,2*8,2*8),
                new OFMatch20(FieldId.PACKET_METADATA,SEQUENCENUMIP_OFFSET_IN_PACKETMETADATA,SEQUENCENUMIP_LEN_IN_PACKETMETADATA)));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(30,0,new OFMatch20(FieldId.FLOW_METADATA,2*8,2*8)));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.SEAID_INSBLOCK)
                .build();

        return flowRule;
    }
}
