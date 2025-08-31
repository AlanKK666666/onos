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
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import nnnmc.seanet.common.constants.CommonConstants;

public class IPv6NeighTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(IPv6NeighTableBuilder.class);

    public IPv6NeighTableBuilder(){ setState(new InsblockState()); }

    @Override
    public TableBuilder getNextTable() { return new IPv4NeighTableBuilder(); }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildIPV6NeighTable(deviceId, IPV6_NEIGH_TABLE_ID,appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }
    private class InsblockState extends TableState{
        public InsblockState(){ addFlowRuleBuilder((deviceId, appId) -> buildDeafultInsBlockForIPv6Neigh(deviceId,appId)); addFlowRuleBuilder((deviceId, appId) ->  buildForwardInstructionBlockForIPv6(deviceId, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private FlowRule buildIPV6NeighTable(DeviceId deviceId, int tableId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LINEAR_TABLE,IPV6_NEIGH_TABLE_SIZE,IPV6_NEIGH_TABLE_FLOWMETADATA_LEN,"ipv6NeighTable",buildDeafultInsBlockForIPv6Neigh(deviceId,appId).id().value()),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }
    private FlowRule buildDeafultInsBlockForIPv6Neigh(DeviceId deviceId,ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        OFMatch20 ofMatch20_rflag = new OFMatch20(FieldId.PACKET_METADATA, RFLAG_OFFSET_IN_PACKETMETADATA,1);
        ins.addInstruction(new OFInstructionBranch(3,ofMatch20_rflag, 1));
        ins.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA, Common.IP_OFFSET_IN_PACKETMETADATA,(1*8))));
        ins.addInstruction(new OFInstructionGotoTable(HIGH_REL_EG_TABLE_ID));
        ins.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0));
        instructionBlockBuilder.extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }

    private FlowRule buildForwardInstructionBlockForIPv6(DeviceId deviceId, ApplicationId appId) {
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        OFMatch20 ofMatch20_default_route = new OFMatch20(FieldId.FLOW_METADATA, (21 * 8), (1 * 8));
        ins.addInstruction(new OFInstructionBranch(3, ofMatch20_default_route, 1));
        OFMatch20 ofMatch20_inport = new OFMatch20(FieldId.INPORT, (0 * 8), (2 * 8));
        OFMatch20 ofMatch20_outport = new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8));
        ins.addInstruction(new OFInstructionBranch(2, ofMatch20_inport, ofMatch20_outport));
        ins.addInstruction(new OFInstructionDrop());
        OFMatch20 ofMatch20_egress_vlan_flag = new OFMatch20(FieldId.FLOW_METADATA, (22 * 8), (1 * 8));
        ins.addInstruction(new OFInstructionBranch(20, ofMatch20_egress_vlan_flag, 1));
        OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.PACKET_METADATA, (4*8 + 3), (1));
        ins.addInstruction(new OFInstructionBranch(9, ofMatch20_vlan, 1));
        ins.addInstruction(new OFInstructionSetPacketOffset(0));
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));
        OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (4 * 8 + 21 * 8), (1 * 8));
        ins.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
        ins.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
        ins.addInstruction(new OFInstructionDrop());
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (12 * 8), (4 * 8)), (13 * 8), MetadataType.FLOW_METADATA));
        ins.addInstruction(new OFInstructionRelativeJump(0, 10));
        ins.addInstruction(new OFInstructionSetPacketOffset(0));
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));
        ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (short) (0 * 8 + 21 * 8), (short) (1 * 8));
        ins.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
        ins.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
        ins.addInstruction(new OFInstructionDrop());
        OFMatch20 ofMatch20_vlan2 = new OFMatch20(FieldId.FLOW_METADATA, (13 * 8), (4 * 8));
        ins.addInstruction(new OFInstructionAddField((12 * 8), ofMatch20_vlan2));
        ins.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA,Common.IDP_OFFSET_IN_PACKETMETADATA,8), 4));
        ins.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA,8), 4));
        ins.addInstruction(new OFInstructionRelativeJump(0, 18));
        OFMatch20 ofMatch20_vlan3 = new OFMatch20(FieldId.PACKET_METADATA, (4*8 + 3), (1));
        ins.addInstruction(new OFInstructionBranch(11, ofMatch20_vlan3, 1));
        ins.addInstruction(new OFInstructionSetPacketOffset(0));
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));
        ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (4 * 8 + 21 * 8), (1 * 8));
        ins.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
        ins.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
        ins.addInstruction(new OFInstructionDrop());
        ins.addInstruction(new OFInstructionDeleteField((12 * 8), (4 * 8)));
        ins.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, new OFMatch20(FieldId.PACKET_METADATA,Common.IDP_OFFSET_IN_PACKETMETADATA,8), 4));
        ins.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA,8), 4));
        ins.addInstruction(new OFInstructionRelativeJump(0, 7));
        ins.addInstruction(new OFInstructionSetPacketOffset(0));
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0 * 8), (6 * 8)), (0 * 8), MetadataType.FLOW_METADATA));
        ins.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6 * 8), (6 * 8)), (6 * 8), MetadataType.FLOW_METADATA));
        ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (0 * 8 + 21 * 8), (1 * 8));
        ins.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
        ins.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
        ins.addInstruction(new OFInstructionDrop());
        OFMatch20 ofMatch20_rflag = new OFMatch20(FieldId.PACKET_METADATA,Common.RFLAG_OFFSET_IN_PACKETMETADATA,1);
        ins.addInstruction(new OFInstructionBranch(4,ofMatch20_rflag, 1));
        ins.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,Common.OUTPORT,(1 * 8)),new OFMatch20(FieldId.FLOW_METADATA,(20 * 8), (1 * 8))));
        ins.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,Common.IP_OFFSET_IN_PACKETMETADATA,(1*8))));
        ins.addInstruction(new OFInstructionGotoTable(HIGH_REL_EG_TABLE_ID));
        ins.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8))));
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(ins, deviceId);
        return new PofFlowRuleBuilder().forDevice(deviceId).withTreatment(tt.build()).withCookie(CommonConstants.IPV6_NEIGH_INSBLOCK).build();
    }
}
