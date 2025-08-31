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
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import nnnmc.seanet.common.constants.CommonConstants;

public class LocalEthTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(LocalEthTableBuilder.class);

    public LocalEthTableBuilder(){ setState(new InsblockState()); }

    @Override
    public TableBuilder getNextTable() { return null; }

    private class InsblockState extends TableState{
        public InsblockState(){
            addFlowRuleBuilder((deviceId, appId) -> buildEntryInstructionBlock(deviceId, appId));
            addFlowRuleBuilder((deviceId, appId) -> buildDefaultInstructionBlock(deviceId, appId));
            initIterator();
        }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildTable(deviceId, appId)); initIterator(); }
        public TableState getNextState(){ this.end(); return new EntryState(); }
    }

    private class EntryState extends TableState{
        public EntryState(){ initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }

    private FlowRule buildTable(DeviceId deviceId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 0*8, 6*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, VLANFLAG_OFFSET_IN_PACKETMETADATA, 1);
        selector.addOFMatch20(FieldId.PACKET, VLAN_OFFSET, 12);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,LOCALETH_TABLE_SIZE,LOCALETH_TABLE_FLOWMETADATA_LEN,"LocalEthTable"),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(LOCALETH_TABLE_ID).withSelector(ts.build()).withTreatment(tt.build()).build();
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        OFMatch20 tableId = new OFMatch20(FieldId.FLOW_METADATA, 0, 8);
        OFMatch20 local = new OFMatch20(FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1);
        OFMatch20 ofMatch20_ip_offset = new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA, 8);
        ins.addInstruction(new OFInstructionSetField(local, "01"));
        ins.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_ip_offset));
        ins.addInstruction(new OFInstructionGotoTable(tableId));
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(ins,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).withCookie(CommonConstants.LOCAL_ETH_INSBLOCK).build();
    }

    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId,ApplicationId appId) {
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        ins.addInstruction(new OFInstructionDrop());
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(ins,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).build();
    }
}
