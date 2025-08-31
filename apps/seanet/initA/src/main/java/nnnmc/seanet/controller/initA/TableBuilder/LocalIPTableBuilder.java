package nnnmc.seanet.controller.initA.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

public class LocalIPTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(LocalIPTableBuilder.class);

    public LocalIPTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() { return new DispatchTableBuilder(); }

    private class InsblockState extends TableState{
        public InsblockState(){
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInstructionBlock(deviceId, appId);
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDefaultInstructionBlock(deviceId, appId);
            addFlowRuleBuilder(entryInsblock);
            addFlowRuleBuilder(defaultInsblock);
            initIterator();
        }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private class TableModState extends TableState{
        public TableModState(){
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildTable(deviceId, appId);
            addFlowRuleBuilder(tableModBuilder);
            initIterator();
        }
        public TableState getNextState(){ this.end(); return new EntryState(); }
    }

    private class EntryState extends TableState{
        public EntryState(){ initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }

    private FlowRule buildTable(DeviceId deviceId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, 8*8, 16*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, 7*32, 32);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,LOCALIP_TABLE_SIZE,DEFAULT_FLOWMETADATA_LEN,"LocalIPTable",buildDefaultInstructionBlock(deviceId,appId).id().value()),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(LOCALIP_TABLE_ID).withSelector(ts.build()).withTreatment(tt.build()).build();
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {
        InstructionBlockModTreatment b = new InstructionBlockModTreatment();
        OFMatch20 tableId = new OFMatch20(FieldId.FLOW_METADATA, 0, 8);
        OFMatch20 ofMatch20_ip_offset = new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA, 8);
        OFMatch20 local = new OFMatch20(FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1);
        b.addInstruction(new OFInstructionBranch(3, new OFMatch20(FieldId.PACKET, 12*8, 2*8), VLAN));
        b.addInstruction(new OFInstructionSetField(local, "01"));
        b.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_ip_offset));
        b.addInstruction(new OFInstructionGotoTable(tableId));

        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(b,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).withCookie(CommonConstants.LOCAL_IP_INSBLOCK).build();
    }

    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId,ApplicationId appId) {
        InstructionBlockModTreatment b = new InstructionBlockModTreatment();
        b.addInstruction(new OFInstructionDrop());
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(b,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).build();
    }
}
