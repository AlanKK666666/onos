package nnnmc.seanet.controller.init.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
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
 * 完成ipv6邻接表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class IPv6NeighTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(IPv6NeighTableBuilder.class);

    public IPv6NeighTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new IPv4NeighTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildIPV6NeighTable(deviceId, IPV6_NEIGH_TABLE_ID,appId);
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
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDeafultInsBlockForIPv6Neigh(deviceId,appId);
            FlowRuleBuilder forwardInsblock = (deviceId, appId) ->  buildForwardInstructionBlockForIPv6(deviceId, appId);
            // //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(forwardInsblock);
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

    private FlowRule buildIPV6NeighTable(DeviceId deviceId, int tableId, ApplicationId appId){
        log.debug("buildOFIBTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LINEAR_TABLE,IPV6_NEIGH_TABLE_SIZE,IPV6_NEIGH_TABLE_FLOWMETADATA_LEN,"ipv6NeighTable",buildDeafultInsBlockForIPv6Neigh(deviceId,appId).id().value()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
    private FlowRule buildDeafultInsBlockForIPv6Neigh(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
//        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        //高可靠的数据报文，发送至高可靠发送端表，否则直接转发
        OFMatch20 ofMatch20_rflag = new OFMatch20(FieldId.PACKET_METADATA, RFLAG_OFFSET_IN_PACKETMETADATA,1);
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,ofMatch20_rflag, 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA, Common.IP_OFFSET_IN_PACKETMETADATA,(1*8))));//跳回ip层头
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(HIGH_REL_EG_TABLE_ID));//goto 高可靠发送端表

        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildForwardInstructionBlockForIPv6(DeviceId deviceId, ApplicationId appId) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        OFMatch20 ofMatch20_default_route = new OFMatch20(FieldId.FLOW_METADATA, (21 * 8), (1 * 8));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_default_route, 1));
        OFMatch20 ofMatch20_inport = new OFMatch20(FieldId.INPORT, (0 * 8), (2 * 8));
        OFMatch20 ofMatch20_outport = new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8));
        //如果operand1 = operand2，执行接下来的指令。如果operand1 与operand2不相等，则跳过指定的指令数，skip_instruction_num为正往后跳，为负往前跳。
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_inport, ofMatch20_outport));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        //1为出口带vlan
        OFMatch20 ofMatch20_egress_vlan_flag = new OFMatch20(FieldId.FLOW_METADATA, (22 * 8), (1 * 8));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(20, ofMatch20_egress_vlan_flag, 1));

        //出口带vlan，添加或者修改vlan
        {
            //vlan
            {
//                OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0 * 8), (2 * 8));
//                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(9, ofMatch20_vlan, VLAN_OFFSET));
                OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.PACKET_METADATA, (4*8 + 3), (1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(9, ofMatch20_vlan, 1));
            }

            //set vlan
            {   //set packet offset
                instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

                // set dstMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));

                // set srcMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));

                // TTL-1
                OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (4 * 8 + 21 * 8), (1 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
                instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

                // set vlanID
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (12 * 8), (4 * 8)), (13 * 8), MetadataType.FLOW_METADATA));

                instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 10));
            }

            //insert vlan
            {
                //set packet offset
                instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

                // set dstMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));

                // set srcMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));
                // TTL-1
                OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (short) (0 * 8 + 21 * 8), (short) (1 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
                instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

                // insert vlanID
                OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.FLOW_METADATA, (13 * 8), (4 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionAddField((12 * 8), ofMatch20_vlan));
                //ip_offset和idp_offset都要+4
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA,Common.IDP_OFFSET_IN_PACKETMETADATA,8), 4));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA,8), 4));

            }
            instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 18));
        }
        //出口不带vlan，删除或者直接转发
        {
            //vlan
            {
//                OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0 * 8), (2 * 8));
//                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(11, ofMatch20_vlan, VLAN_OFFSET));
                OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.PACKET_METADATA, (4*8 + 3), (1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(11, ofMatch20_vlan, 1));
            }

            //delete vlan
            {
                //set packet offset
                instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

                // set dstMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));

                // set srcMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));

                // TTL-1
                OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (4 * 8 + 21 * 8), (1 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
                instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

                // delete vlanID
                instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12 * 8), (4 * 8)));
                //ip_offset和idp_offset都要-4
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, new OFMatch20(FieldId.PACKET_METADATA,Common.IDP_OFFSET_IN_PACKETMETADATA,8), 4));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA,8), 4));
                instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 7));

            }

            //continue
            {
                //set packet offset
                instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

                // set dstMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));

                // set srcMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));

                // TTL-1
                OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (0 * 8 + 21 * 8), (1 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
                instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
            }
        }

        //高可靠的数据报文，发送至高可靠发送端表，否则直接转发
        OFMatch20 ofMatch20_rflag = new OFMatch20(FieldId.PACKET_METADATA,Common.RFLAG_OFFSET_IN_PACKETMETADATA,1);
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(4,ofMatch20_rflag, 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,Common.OUTPORT,(1 * 8)),new OFMatch20(FieldId.FLOW_METADATA,(20 * 8), (1 * 8)))); //把outport写入packet_metadata
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,Common.IP_OFFSET_IN_PACKETMETADATA,(1*8))));//跳回ip层头
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(HIGH_REL_EG_TABLE_ID));//goto 高可靠发送端表

        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8))));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.IPV6_NEIGH_INSBLOCK)
                .build();
        return blockFlowRule;
    }

}

