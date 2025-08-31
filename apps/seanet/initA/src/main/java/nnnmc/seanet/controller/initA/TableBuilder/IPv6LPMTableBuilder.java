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

public class IPv6LPMTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(IPv6LPMTableBuilder.class);

    public IPv6LPMTableBuilder(){ setState(new InsblockState()); }

    @Override
    public TableBuilder getNextTable() { return new IPv6NeighTableBuilder(); }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildIPV6LPMTable(deviceId, IPV6_LPM_TABLE_ID, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }
    private class InsblockState extends TableState{
        public InsblockState(){ addFlowRuleBuilder((deviceId, appId) -> buildDeafultInsBlockForIPv6LPM(deviceId, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private FlowRule buildIPV6LPMTable(DeviceId deviceId, int tableId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 24*8, 4*8);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LPM_TABLE,IPV6_LPM_TABLE_SIZE,IPV6_LPM_TABLE_FLOWMETADATA_LEN,"ipv6LPMTable",buildDeafultInsBlockForIPv6LPM(deviceId,appId).id().value()),deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }
    private FlowRule buildDeafultInsBlockForIPv6LPM(DeviceId deviceId, ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        instructionBlockBuilder.extension(new org.onosproject.pof.InstructionBlockModTreatment().addInstruction(new org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn()), deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }
}
