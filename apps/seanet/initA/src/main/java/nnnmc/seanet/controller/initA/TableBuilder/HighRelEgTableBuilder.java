package nnnmc.seanet.controller.initA.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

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
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;
import java.util.Objects;

/**
 * 完成高可靠发送端表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class HighRelEgTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(HighRelEgTableBuilder.class);

    public HighRelEgTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new LocalEthTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildHeighRelEgTable(deviceId, HIGH_REL_EG_TABLE_ID, appId);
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
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDeafultInsBlockForHeighRelEg(deviceId, appId);
            FlowRuleBuilder sendInsblock = (deviceId, appId) -> insBlockBuildForHrlSend(deviceId, appId);
            //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(sendInsblock);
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

    private FlowRule buildHeighRelEgTable(DeviceId deviceId, int tableId, ApplicationId appId){
        log.debug("buildOFIBTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, 32*5 + 32 + 32, 16*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, 32*5 + 32 + 32 + 128, 16*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,HIGH_REL_EG_TABLE_SIZE,HIGH_REL_EG_TABLE_FLOWMETADATA_LEN,"highRelEgTable",buildDeafultInsBlockForHeighRelEg(deviceId,appId).id().value()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildDeafultInsBlockForHeighRelEg(DeviceId deviceId, ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        // 移动到rsip的位置；
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,Common.IDP_OFFSET_IN_PACKETMETADATA,8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA, Common.SEATL_OFFSET_IN_PACKETMETADATA, 8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA, Common.RSIP_OFFSET_IN_PACKETMETADATA, 8)));
        //退回到rst的位置
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(1, 1));
        // rst置位为1
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 0, 1), "01"));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 1*8+16*8, 4*8),"00000000"));//rpn置位为0

        OFMatch20 ofMatch20_out_port = new OFMatch20(FieldId.PACKET_METADATA, Common.OUTPORT, (1*8));
        //根据概率packetin
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,RANDOM_OFFSET_IN_PACKETMETADATA, RANDOM_LEN_IN_PACKETMETADATA), "64", true));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(5, new OFMatch20(FieldId.PACKET_METADATA,RANDOM_OFFSET_IN_PACKETMETADATA, RANDOM_LEN_IN_PACKETMETADATA), 0));

        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, ofMatch20_out_port));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA, Common.IP_OFFSET_IN_PACKETMETADATA, 8)));//跳回ip层头
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 24*8, 16*8), new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA,16*8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());

        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, ofMatch20_out_port));


        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;


    }

    private FlowRule insBlockBuildForHrlSend(DeviceId deviceId, ApplicationId appId) {

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment insBlockMod;

        insBlockMod = new InstructionBlockModTreatment();

        // 移动到rsip的位置；
        insBlockMod.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,Common.IDP_OFFSET_IN_PACKETMETADATA,8)));
        insBlockMod.addInstruction(new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA, Common.SEATL_OFFSET_IN_PACKETMETADATA, 8)));
        insBlockMod.addInstruction(new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA, Common.RSIP_OFFSET_IN_PACKETMETADATA, 8)));
        //退回到rst的位置
        insBlockMod.addInstruction(new OFInstructionMovePacketOffset(1, 1));

        //判断是否为重传包，重传包将计数区+1
        insBlockMod.addInstruction(new OFInstructionBranch(2, new OFMatch20(FieldId.PACKET, 1, 1), 1));
        insBlockMod.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.FLOW_METADATA, 4*8, 4*8), 1));

        // rst置位为0
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 0, 1), "00"));
        // set rpn to the packet
        insBlockMod.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, 1*8+16*8, 4*8), 0, MetadataType.FLOW_METADATA));
        // rpn of flow_metadata += 1
        insBlockMod.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.FLOW_METADATA, 0, 4*8), 1));
        // send, this flag is 0
        insBlockMod.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, Common.RFLAG_TABLE_FLAG_OFFSET, 1), "00"));
        // copy to HE
        insBlockMod.addInstruction(new OFInstructionOutput(OutPutType.OUTM, HE_SHM));
        insBlockMod.addInstruction(new OFInstructionOutput(OutPutType.OUTP, new OFMatch20(FieldId.PACKET_METADATA, Common.OUTPORT, 8)));

        trafficTreatmentBuilder.extension(insBlockMod, deviceId);
        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.HIGH_REL_ENG_INSBLOCK)
                .build();

        return flowRule;
    }

}
