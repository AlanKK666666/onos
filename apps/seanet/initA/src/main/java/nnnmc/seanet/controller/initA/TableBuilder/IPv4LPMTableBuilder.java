package nnnmc.seanet.controller.initA.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

import org.onosproject.floodlightpof.protocol.OFMatch20Selector;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;

public class IPv4LPMTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(IPv4LPMTableBuilder.class);

    public IPv4LPMTableBuilder(){ setState(new InsblockState()); }

    @Override
    public TableBuilder getNextTable() { return new IPv6NeighTableBuilder(); }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildIPV4LPMTable(deviceId, IPV4_LPM_TABLE_ID, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }
    private class InsblockState extends TableState{
        public InsblockState(){ addFlowRuleBuilder((deviceId, appId) -> buildDeafultInsBlockForIPv4LPM(deviceId, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private FlowRule buildIPV4LPMTable(DeviceId deviceId, int tableId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 16*8, 4*8);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LPM_TABLE,IPV4_LPM_TABLE_SIZE,IPV4_LPM_TABLE_FLOWMETADATA_LEN,"ipv4LPMTable",buildDeafultInsBlockForIPv4LPM(deviceId,appId).id().value()),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }
    private FlowRule buildDeafultInsBlockForIPv4LPM(DeviceId deviceId, ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        instructionBlockBuilder.extension(new org.onosproject.pof.InstructionBlockModTreatment().addInstruction(new org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn()), deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }
}
