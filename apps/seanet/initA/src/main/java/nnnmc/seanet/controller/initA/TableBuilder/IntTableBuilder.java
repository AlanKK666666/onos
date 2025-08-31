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
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;

import nnnmc.seanet.common.constants.CommonConstants;

public class IntTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(IntTableBuilder.class);

    public IntTableBuilder(){ setState(new InsblockState()); }

    @Override
    public TableBuilder getNextTable() { return new SRCv6TableBuilder(); }

    private class InsblockState extends TableState{
        public InsblockState(){ addFlowRuleBuilder((deviceId, appId) -> buildDefaultInInstructionBlock(deviceId,appId)); addFlowRuleBuilder((deviceId, appId) -> buildEntryInstructionBlock(deviceId,appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildINTTable(deviceId, INT_TABLE_ID, appId)); initIterator(); }
        public TableState getNextState(){ this.end(); return new EntryState(); }
    }
    private class EntryState extends TableState{
        public EntryState(){ addFlowRuleBuilder((deviceId, appId) -> buildTableEntry(deviceId, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }

    private FlowRule buildINTTable(DeviceId deviceId, int tableId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 51*8, 1);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,INT_TABLE_SIZE,DEFAULT_FLOWMETADATA_LEN,"intTable",buildDefaultInInstructionBlock(deviceId,appId).id().value()),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }

    private FlowRule buildTableEntry(DeviceId deviceId, ApplicationId appId) {
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("INT",FieldId.PACKET,51*8, 1,"01","01");
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        FlowModTreatment fmt = new FlowModTreatment(CommonConstants.INT_INSBLOCK);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(fmt,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(INT_TABLE_ID).withTreatment(tt.build()).withSelector(ts.build()).withPriority(INT_BASE_PRIORITY).makePermanent().build();
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        ins.addInstruction(new OFInstructionMovePacketOffset(0,IPV6_OFFSET));
        OFMatch20 ofMatch20_extened = new OFMatch20(FieldId.PACKET, (11*8)+4, 4);
        ins.addInstruction(new OFInstructionBranch(3,ofMatch20_extened, 0));
        ins.addInstruction(new OFInstructionMovePacketOffset(0,(52)));
        ins.addInstruction(new OFInstructionRelativeJump(0, 2));
        ins.addInstruction(new OFInstructionMovePacketOffset(0,(84)));
        ins.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_FIELD, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,
                new OFMatch20(FieldId.PACKET,8,(1*8)), 22, 1, 9, 9));
        ins.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET,8,(1*8)),1));
        OFMatch20 ofMatch20_insmap = new OFMatch20(FieldId.PACKET, (2*8), 1);
        ins.addInstruction(new OFInstructionBranch(7,ofMatch20_insmap, 1));
        ins.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA),new OFMatch20(FieldId.PACKET,8,(1*8))));
        ins.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT,new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA),1));
        ins.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA),new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA)));
        ins.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA),4));
        ins.addInstruction(new OFInstructionMovePacketOffset(0,new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA)));
        String dpid = deviceId.toString().split(":")[1];
        ins.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET,0,(2*8)),dpid.substring(12)));
        ins.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,IP_OFFSET_IN_PACKETMETADATA,(1*8))));
        ins.addInstruction(new OFInstructionGotoTable(SRCV6_TABLE_ID));
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(ins,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).withCookie(CommonConstants.INT_INSBLOCK).build();
    }

    private FlowRule buildDefaultInInstructionBlock(DeviceId deviceId, ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        ins.addInstruction(new OFInstructionGotoTable(SRCV6_TABLE_ID));
        instructionBlockBuilder.extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }
}
