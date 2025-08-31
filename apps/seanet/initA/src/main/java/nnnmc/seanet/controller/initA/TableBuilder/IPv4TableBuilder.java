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
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import nnnmc.seanet.common.constants.CommonConstants;

public class IPv4TableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(IPv4TableBuilder.class);

    public IPv4TableBuilder(){ setState(new InsblockState()); }

    @Override
    public TableBuilder getNextTable() { return new NATv4TableBuilder(); }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildIpv4Table(deviceId, IPV4_TABLE_ID, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }
    private class InsblockState extends TableState{
        public InsblockState(){
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildTable4DefaultInstructionBlock(deviceId, appId);
            FlowRuleBuilder insblock = (deviceId, appId) -> buildTable4InstructionBlockForLocal(deviceId, appId);
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(insblock);
            initIterator();
        }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private FlowRule buildIpv4Table(DeviceId deviceId, int tableId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 16*8, 4*8);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,IPV4_TABLE_SIZE,DEFAULT_FLOWMETADATA_LEN,"Ipv4Table",buildTable4DefaultInstructionBlock(deviceId,appId).id().value()),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }

    private FlowRule buildTable4DefaultInstructionBlock(DeviceId deviceId, ApplicationId appId) {
        InstructionBlockModTreatment b = new InstructionBlockModTreatment();
        b.addInstruction(new OFInstructionGotoTable(NATV4_TABLE_ID));
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(b,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).build();
    }

    public FlowRule buildTable4InstructionBlockForLocal(DeviceId deviceId, ApplicationId appId) {
        InstructionBlockModTreatment b = new InstructionBlockModTreatment();
        b.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, Common.LOCAL_OFFSET_IN_PACKETMETADATA, 1) ,"01"));
        b.addInstruction(new OFInstructionBranch(2, new OFMatch20(FieldId.PACKET, (9 * 8), (1 * 8)), 0x01));
        b.addInstruction(new OFInstructionPacketIn());
        b.addInstruction(new OFInstructionGotoTable(Common.NATV4_TABLE_ID));
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(b, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).withCookie(CommonConstants.IPV4_INSBLOCK).build();
    }
}
