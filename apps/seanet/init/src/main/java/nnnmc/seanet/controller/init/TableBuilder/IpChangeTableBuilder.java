package nnnmc.seanet.controller.init.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.init.TableBuilder.Common.*;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import nnnmc.seanet.common.constants.CommonConstants;

/**
 * 完成组播2表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class IpChangeTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(IpChangeTableBuilder.class);

    public IpChangeTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new MLPSeaIdTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildIpChangeTableBuilderTable(deviceId, appId);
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
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDefaultInstructionBlock(deviceId,appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInstructionBlock(deviceId,appId);
            // //添加流表构造函数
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

    private FlowRule buildIpChangeTableBuilderTable(DeviceId deviceId,  ApplicationId appId) {
        log.debug("buildHighRelDistTable {} begin",deviceId);
        OFMatch20Selector selector = new OFMatch20Selector();

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TableModTreatment TableTreatment = new TableModTreatment(OFTableType.OF_LINEAR_TABLE, IP_CHANGE_TABLE_SIZE, IP_CHANGE_TABLE_FLOWMETADATA_LEN, "IpChangeTable", buildDefaultInstructionBlock(deviceId,appId).id().value());
        enableBytesCount(TableTreatment);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(TableTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(IP_CHANGE_TABLE_ID)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        OFMatch20 iraType = new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, IRA_TYPE_LENGTH_IN_PACKETMETADATA);
        OFMatch20 extAddr = new OFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, 16*8);
        OFMatch20 extAddrPkt = new OFMatch20(FieldId.PACKET, 0, 16*8);
        OFMatch20 ipFlowMeta = new OFMatch20(FieldId.FLOW_METADATA, 0, 16*8);
        OFMatch20 srcIndexFlowMeta = new OFMatch20(FieldId.FLOW_METADATA, 16*8+4, 4);
        OFMatch20 srcIndexPktMeta = new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA);
        OFMatch20 idpOffset = new OFMatch20(FieldId.PACKET_METADATA,IDP_OFFSET_IN_PACKETMETADATA,8);
        OFMatch20 SSeaIdType = new OFMatch20(FieldId.PACKET,SIDTYPE_OFFSET_IN_IDP,4);


        //iratype=3
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(8, iraType, IRA_MULTICAST));
        // offset前移到extaddr，若S.SEAIDtype=0 move 12byte + SEAID LENGTH,否则move 12byte + SEAID LENGTH*2
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, SSeaIdType, 0));
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,2));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,ID_LEN_IN_IDP));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,ID_LEN_IN_IDP));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,4+DSTID_OFFSET_IN_IDP/8));
        //修改包内extaddr
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(extAddrPkt, ipFlowMeta));
        //回到idp_offset
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(idpOffset));


        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(extAddr, ipFlowMeta));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(srcIndexPktMeta, srcIndexFlowMeta));

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));

        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .withCookie(CommonConstants.IP_CHANGE_INSBLOCK)
                .build();

        return flowRule;

    }
    private void enableBytesCount(ExtensionTreatment extensionTreatment) {
        if (extensionTreatment instanceof FlowModTreatment) {
            FlowModTreatment treatment = ((FlowModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.FlowModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.FlowModFlags.SEND_FLOW_REM)
                    .disableFlag(OFModFlags.FlowModFlags.NO_BYT_COUNTS);
            return;
        }
        if (extensionTreatment instanceof TableModTreatment) {
            TableModTreatment treatment = ((TableModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.TableModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.TableModFlags.NO_BYT_COUNTS);
        }
    }
}
