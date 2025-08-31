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
 * 完成ipv4邻接表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class IPv4NeighTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(IPv4NeighTableBuilder.class);

    public IPv4NeighTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new HighRelEgTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildIPV4NeighTable(deviceId, IPV4_NEIGH_TABLE_ID, appId);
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
            // FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDeafultInsBlockForIPv4Neigh(deviceId, appId);
            // //添加流表构造函数
            // addFlowRuleBuilder(defaultInsblock);
            //初始化流表构造函数迭代器

            FlowRuleBuilder forwardInsblock = (deviceId, appId) ->  buildForwardInstructionBlockForIPv4(deviceId, appId);

            // //添加流表构造函数
            addFlowRuleBuilder(forwardInsblock);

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

    private FlowRule buildIPV4NeighTable(DeviceId deviceId, int tableId, ApplicationId appId){
        log.debug("buildOFIBTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LINEAR_TABLE,IPV4_NEIGH_TABLE_SIZE,IPV4_NEIGH_TABLE_FLOWMETADATA_LEN,"ipv4NeighTable",buildDeafultInsBlockForIPv4Neigh(deviceId,appId).id().value()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
    private FlowRule buildDeafultInsBlockForIPv4Neigh(DeviceId deviceId, ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildForwardInstructionBlockForIPv4(DeviceId deviceId, ApplicationId appId) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        OFMatch20 ofMatch20_default_route = new OFMatch20(FieldId.FLOW_METADATA, (21 * 8), (1 * 8));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_default_route, 1));

        OFMatch20 ofMatch20_inport = new OFMatch20(FieldId.INPORT, (0 * 8), (2 * 8));
        OFMatch20 ofMatch20_outport = new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8));

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_inport, ofMatch20_outport));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        //1为出口带vlan
        OFMatch20 ofMatch20_egress_vlan_flag = new OFMatch20(FieldId.FLOW_METADATA, (22 * 8), (1 * 8));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(20, ofMatch20_egress_vlan_flag, 1));

        //出口带vlan，增加或者修改vlan
        {
            //vlan
            {
                OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0 * 8), (2 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(10+2, ofMatch20_vlan, VLAN_OFFSET));
            }
            //set vlan
            {
                //set packet offset
                instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

                // set dstMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));

                // set srcMac
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));
                // TTL-1
                OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (22 * 8 + 4 * 8), (1 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
                instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateCheckSum(FieldId.PACKET, FieldId.PACKET, (24 * 8 + 4 * 8), (2 * 8), (14 * 8 + 4 * 8), (20 * 8)));

                // set vlanID??
                instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (12 * 8), (4 * 8)), (13 * 8), MetadataType.FLOW_METADATA));
                instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 9+2));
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
                OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (short) (0 * 8 + 22 * 8), (short) (1 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
                instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateCheckSum(FieldId.PACKET, FieldId.PACKET, (24 * 8), (2 * 8), (14 * 8), (20 * 8)));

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
                OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0 * 8), (2 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(10+2, ofMatch20_vlan, VLAN_OFFSET));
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
                OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (22 * 8 + 4 * 8), (1 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
                instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateCheckSum(FieldId.PACKET, FieldId.PACKET, (24 * 8 + 4 * 8), (2 * 8), (14 * 8 + 4 * 8), (20 * 8)));

                // delete vlanID
                instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12 * 8), (4 * 8)));
                //ip_offset和idp_offset都要-4
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, new OFMatch20(FieldId.PACKET_METADATA,Common.IDP_OFFSET_IN_PACKETMETADATA,8), 4));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA,8), 4));
                instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 8));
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
                OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (0 * 8 + 22 * 8), (1 * 8));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
                instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateCheckSum(FieldId.PACKET, FieldId.PACKET, (24 * 8), (2 * 8), (14 * 8), (20 * 8)));
            }

        }


        // output
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8))));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.IPV4_NEIGH_INSBLOCK)
                .build();

        return blockFlowRule;

    }

}