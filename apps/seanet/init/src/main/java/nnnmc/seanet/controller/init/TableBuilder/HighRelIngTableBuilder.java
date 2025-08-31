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
import org.onosproject.floodlightpof.protocol.OFGlobal;
import nnnmc.seanet.common.constants.CommonConstants;

/**
 * 完成高可靠接收端表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class HighRelIngTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(HighRelIngTableBuilder.class);
    private static final int BRANCH_NUMBER = 0X7FFFFFFF;

    public HighRelIngTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new DispatchTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildHighRelIngTable(deviceId, HIGH_REL_ING_TABLE_ID, appId);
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
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDefaultInstructionBlockForHighRelIngTable(deviceId, appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> insBlockBuildForHrlReceive(deviceId, appId);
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

    private FlowRule buildHighRelIngTable(DeviceId deviceId, int tableId, ApplicationId appId) {
        log.debug("buildHighRelDistTable {} begin",deviceId);
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, 32*5 + 32 + 32  , 16*8);
        selector.addOFMatch20(FieldId.PACKET, 24*8  , 16*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TableModTreatment receiveTreatment = new TableModTreatment(OFTableType.OF_EM_TABLE, HIGH_REL_ING_TABLE_SIZE, HIGH_REL_ING_TABLE_FLOWMETADATA_LEN, "highRelIngTable", buildDefaultInstructionBlockForHighRelIngTable(deviceId,appId).id().value());
        enableBytesCount(receiveTreatment);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(receiveTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildDefaultInstructionBlockForHighRelIngTable(DeviceId deviceId, ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,RANDOM_OFFSET_IN_PACKETMETADATA, RANDOM_LEN_IN_PACKETMETADATA), "64", true));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, new OFMatch20(FieldId.PACKET_METADATA,RANDOM_OFFSET_IN_PACKETMETADATA, RANDOM_LEN_IN_PACKETMETADATA), 0));
        instructionBlockModTreatment.addInstruction(new OFInstructionDup(DISPATCH_TABLE_ID));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(DISPATCH_TABLE_ID));

        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    /**
     * 创建高可靠接收端指令块
     *
     * @param deviceId 设备ID
     */
    //TODO修改指令块
    private FlowRule insBlockBuildForHrlReceive(DeviceId deviceId, ApplicationId appId) {
        log.info("ins Block Build For Hrl Receive start");

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment insBlockMod;

        insBlockMod = new InstructionBlockModTreatment();

        // 移动到rsip的位置；
        insBlockMod.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,Common.IDP_OFFSET_IN_PACKETMETADATA,8)));
        insBlockMod.addInstruction(new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA, Common.SEATL_OFFSET_IN_PACKETMETADATA, 8)));
        insBlockMod.addInstruction(new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA, Common.RSIP_OFFSET_IN_PACKETMETADATA, 8)));
        //退回到rst的位置
        insBlockMod.addInstruction(new OFInstructionMovePacketOffset(1, 1));

        // receive, this flag is 1
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, Common.RFLAG_TABLE_FLAG_OFFSET, 1), "01"));

        // if rst == 1
        insBlockMod.addInstruction(new OFInstructionBranch(7, new OFMatch20(FieldId.PACKET, 0, 1), 1));
        insBlockMod.addInstruction(new OFInstructionOutput(OutPutType.OUTM, HE_SHM));
        // set rpn of flowMetaData = rpn of packet + 1
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8), new OFMatch20(FieldId.PACKET, 1*8+16*8, 4*8)));
        insBlockMod.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8), 1));
        // set RPara = 0;
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 0, 8), "00"));
        insBlockMod.addInstruction(new OFInstructionSetPacketOffset(0));//跳回以太层头
        insBlockMod.addInstruction(new OFInstructionGotoTable(Common.DISPATCH_TABLE_ID));

        // rst != 1
//            rpn == flow_metadata,flow_metadata=rpn+1,goto ira;
//            rpn>flow_metadata
//              flow_metadata值写入packet_metadata,将RPara的4bits置位为0,复制到he
//              0x7FFFFFFF>=rpn-flow_metadata,flow_metadata=rpn+1,goto ira;否则goto ira;
//            rpn<flow_metadata：
//              flow_metadata值写入packet_metadata,将RPara的4bits置位为0,复制到he
//               0x7FFFFFFF<flow_metadata-rpn,flow_metadata=rpn+1,goto ira;否则goto ira;

        // 判断 rpn(of flow_metadata) 与 rpn(of packet)
        // offsetValueType: the type of jump offset. Value 0 means immediate value and value 1 means packet/metadata field.
        insBlockMod.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_FIELD, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,
                new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8), new OFMatch20(FieldId.PACKET, 1*8+16*8, 4*8), 4, 1, 14));

        // rpn(of packet) == rpn(of flow_metadata)
        // rpn of flow_metadata += 1
        insBlockMod.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8), 1));
        insBlockMod.addInstruction(new OFInstructionSetPacketOffset(0));//跳回以太层头
        insBlockMod.addInstruction(new OFInstructionGotoTable(Common.DISPATCH_TABLE_ID));

        // flow_metadata < rpn(of packet)
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, Common.RPN_OFFSET, 4*8),
                new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8)));
        insBlockMod.addInstruction(new OFInstructionOutput(OutPutType.OUTM, HE_SHM));
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 0, 8), "00"));

        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.FLOW_METADATA, 4*8, 4*8),
                new OFMatch20(FieldId.PACKET, 1*8+16*8, 4*8)));
        insBlockMod.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, new OFMatch20(FieldId.FLOW_METADATA, 4*8, 4*8), new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8)));

        insBlockMod.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_VALUE, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,new OFMatch20(FieldId.FLOW_METADATA, 4*8, 4*8),
                BRANCH_NUMBER,1,1,3));

        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8),
                new OFMatch20(FieldId.PACKET, 1*8+16*8, 4*8)));
        // and rpn of flow_metadata += 1
        insBlockMod.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8), 1));
        insBlockMod.addInstruction(new OFInstructionSetPacketOffset(0));//跳回以太层头
        insBlockMod.addInstruction(new OFInstructionGotoTable(Common.DISPATCH_TABLE_ID));


        //flow_metadata > rpn(of packet)
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, Common.RPN_OFFSET, 4*8),
                new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8)));
        insBlockMod.addInstruction(new OFInstructionOutput(OutPutType.OUTM, HE_SHM));
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 0, 8), "00"));

        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.FLOW_METADATA, 32, 32),
                new OFMatch20(FieldId.FLOW_METADATA, 0, 32)));
        insBlockMod.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, new OFMatch20(FieldId.FLOW_METADATA, 32, 32), new OFMatch20(FieldId.PACKET, 1*8+16*8, 32)));

        insBlockMod.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_VALUE, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,new OFMatch20(FieldId.FLOW_METADATA, 32, 32),
                BRANCH_NUMBER,3,1,1));
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.FLOW_METADATA, 0, 32),
                new OFMatch20(FieldId.PACKET, 1*8+16*8, 32)));
        // and rpn of flow_metadata += 1
        insBlockMod.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.FLOW_METADATA, 0, 32), 1));
        insBlockMod.addInstruction(new OFInstructionSetPacketOffset(0));//跳回以太层头
        insBlockMod.addInstruction(new OFInstructionGotoTable(Common.DISPATCH_TABLE_ID));


        trafficTreatmentBuilder.extension(insBlockMod, deviceId);
        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.HIGH_REL_ING_INSBLOCK)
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
