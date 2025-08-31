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

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;
/**
 * 完成NATv4表初始化
 */
public class NATv4TableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(NATv4TableBuilder.class);

    public NATv4TableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new NATv6TableBuilder();
    }

    private class InsblockState extends TableState{
        public InsblockState(){
            addFlowRuleBuilder((deviceId, appId) -> buildDeafultInsBlockForNATV4(deviceId,appId));
            addFlowRuleBuilder((deviceId, appId) -> buildGotoHostInsBlock(deviceId,appId));
            initIterator();
        }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildNATV4Table(deviceId,NATV4_TABLE_ID,appId)); initIterator(); }
        public TableState getNextState(){ this.end(); return new EntryState(); }
    }

    private class EntryState extends TableState{
        public EntryState(){ addFlowRuleBuilder((deviceId, appId) -> buildGateWayOutEntry(deviceId,appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }

    private FlowRule buildNATV4Table(DeviceId deviceId, int tableId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 12*8, 4*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1);
        selector.addOFMatch20(FieldId.PACKET, 22*8, 2*8);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,NATV4_TABLE_SIZE,NATV4_TABLE_FLOWMETADATA_LEN,"NATV4Table",buildDeafultInsBlockForNATV4(deviceId,appId).id().value()),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }

    private FlowRule buildDeafultInsBlockForNATV4(DeviceId deviceId, ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        ins.addInstruction(new OFInstructionOutput(OutPutType.OUTP,DEFAULT_KNI0_BIG_NODE));
        instructionBlockBuilder.extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }

    private FlowRule buildGotoHostInsBlock(DeviceId deviceId,ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        ins.addInstruction(new OFInstructionGotoTable(IPV4_HOST_TABLE_ID));
        instructionBlockBuilder.extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }

    private FlowRule buildGateWayOutEntry(DeviceId deviceId, ApplicationId appId){
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), GATEWAY_PORT_STRING, "FFFF");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (12 * 8), (4 * 8), "00000000", "00000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (22 * 8), (2 * 8), "0000", "0000");
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        FlowModTreatment fmt = new FlowModTreatment(buildGotoHostInsBlock(deviceId,appId).id().value());
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(fmt,deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(NATV4_TABLE_ID).withTreatment(tt.build()).withSelector(ts.build()).withPriority(BASE_PRIORITY).makePermanent().build();
    }
}
