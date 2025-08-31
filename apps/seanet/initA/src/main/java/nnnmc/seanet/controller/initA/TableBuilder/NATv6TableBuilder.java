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

public class NATv6TableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(NATv6TableBuilder.class);

    public NATv6TableBuilder(){ setState(new InsblockState()); }

    @Override
    public TableBuilder getNextTable() { return new ExtAddrTableBuilder(); }

    private class InsblockState extends TableState{
        public InsblockState(){
            addFlowRuleBuilder((deviceId, appId) -> buildGotoHostInsBlock(deviceId,appId));
            addFlowRuleBuilder((deviceId, appId) -> buildEntryInsBlock(deviceId,appId));
            initIterator();
        }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildNATV6Table(deviceId,NATV6_TABLE_ID,appId)); initIterator(); }
        public TableState getNextState(){ this.end(); return new EntryState(); }
    }

    private class EntryState extends TableState{
        public EntryState(){
            addFlowRuleBuilder((deviceId, appId) -> buildGateWayOutEntry(deviceId,appId));
            addFlowRuleBuilder((deviceId, appId) -> buildXeToXeEntry(deviceId,appId));
            addFlowRuleBuilder((deviceId, appId) -> buildXeToNMRSEntry(deviceId,appId));
            addFlowRuleBuilder((deviceId, appId) -> buildXeEntry(deviceId,appId));
            initIterator();
        }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }

    private FlowRule buildNATV6Table(DeviceId deviceId, int tableId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 8*8, 16*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1);
        selector.addOFMatch20(FieldId.PACKET, 42*8, 2*8);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,NATV6_TABLE_SIZE,NATV6_TABLE_FLOWMETADATA_LEN,"NATV6Table",buildDeafultInsBlockForNATV6(deviceId,appId).id().value()),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }

    private FlowRule buildDeafultInsBlockForNATV6(DeviceId deviceId,ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        ins.addInstruction(new OFInstructionOutput(OutPutType.OUTP,DEFAULT_KNI0_BIG_NODE));
        instructionBlockBuilder.extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }

    private FlowRule buildGotoHostInsBlock(DeviceId deviceId,ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        ins.addInstruction(new OFInstructionGotoTable(IPV6_HOST_TABLE_ID));
        instructionBlockBuilder.extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }

    private FlowRule buildEntryInsBlock(DeviceId deviceId,ApplicationId appId) {
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        OFMatch20 actionOffset = new OFMatch20(FieldId.FLOW_METADATA, 0, 1*8);
        ins.addInstruction(new OFInstructionRelativeJump(0, actionOffset));
        ins.addInstruction(new OFInstructionGotoTable(IPV6_HOST_TABLE_ID));
        ins.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.OUTPORT,0,8),0));
        ins.addInstruction(new OFInstructionOutput(OutPutType.OUTP,XE_PORT));
        ins.addInstruction(new OFInstructionDrop());
        ins.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, 0));
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).withCookie(CommonConstants.NATV6_INSBLOCK).build();
    }

    private FlowRule buildGateWayOutEntry(DeviceId deviceId, ApplicationId appId){
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), GATEWAY_PORT_STRING, "FFFF");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (8 * 8), (16 * 8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (42 * 8), (2 * 8), "0000", "0000");
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        FlowModTreatment fmt = new FlowModTreatment(CommonConstants.NATV6_INSBLOCK);
        fmt.setFlowmetadaLen(1);
        fmt.putBytes2FlowMetadata(0, new byte[]{(byte) (1 & 0xFF)});
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(fmt,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(NATV6_TABLE_ID).withTreatment(tt.build()).withSelector(ts.build()).withPriority(BASE_PRIORITY).makePermanent().build();
    }

    private FlowRule buildXeToXeEntry(DeviceId deviceId, ApplicationId appId){
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), "0000", "0000");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (8 * 8), (16 * 8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (42 * 8), (2 * 8), XE_TO_XE_PORT, "FFFF");
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        FlowModTreatment fmt = new FlowModTreatment(CommonConstants.NATV6_INSBLOCK);
        fmt.setFlowmetadaLen(1);
        fmt.putBytes2FlowMetadata(0, new byte[]{(byte) (2 & 0xFF)});
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(fmt,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(NATV6_TABLE_ID).withTreatment(tt.build()).withSelector(ts.build()).withPriority(BASE_PRIORITY-1000).makePermanent().build();
    }

    private FlowRule buildXeToNMRSEntry(DeviceId deviceId, ApplicationId appId){
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), "0000", "0000");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (8 * 8), (16 * 8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (42 * 8), (2 * 8), XE_TO_NMRS_PORT, "FFFF");
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        FlowModTreatment fmt = new FlowModTreatment(CommonConstants.NATV6_INSBLOCK);
        fmt.setFlowmetadaLen(1);
        fmt.putBytes2FlowMetadata(0, new byte[]{(byte) (2 & 0xFF)});
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(fmt,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(NATV6_TABLE_ID).withTreatment(tt.build()).withSelector(ts.build()).withPriority(BASE_PRIORITY-1000).makePermanent().build();
    }

    private FlowRule buildXeEntry(DeviceId deviceId, ApplicationId appId){
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), XE_STR, "FFFF");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (8 * 8), (16 * 8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (42 * 8), (2 * 8), "0000", "0000");
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        FlowModTreatment fmt = new FlowModTreatment(CommonConstants.NATV6_INSBLOCK);
        fmt.setFlowmetadaLen(1);
        fmt.putBytes2FlowMetadata(0, new byte[]{(byte) (5 & 0xFF)});
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(fmt,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(NATV6_TABLE_ID).withTreatment(tt.build()).withSelector(ts.build()).withPriority(BASE_PRIORITY).makePermanent().build();
    }
}
