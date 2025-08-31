package nnnmc.seanet.controller.initA.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

import org.onosproject.pof.PofFlowRuleBuilder;

public class IPv4NeighTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(IPv4NeighTableBuilder.class);
    @Override
    public TableBuilder getNextTable() { return new IPv4HostTableBuilder(); }
    public IPv4NeighTableBuilder(){ setState(new InsState()); }

    private class InsState extends TableState{
        public InsState(){ addFlowRuleBuilder((deviceId, appId) -> buildInsBlockForIPv4Neigh(deviceId, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }
    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildIPv4NeighTable(deviceId, IPV4_NEIGH_TABLE_ID, appId)); addFlowRuleBuilder((deviceId, appId) -> buildIPv4NeighTable(deviceId, IPV4_NEIGH_PREFIX_TABLE_ID, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }

    private FlowRule buildInsBlockForIPv4Neigh(DeviceId deviceId, ApplicationId appId){
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }
    private FlowRule buildIPv4NeighTable(DeviceId deviceId, int tableId, ApplicationId appId){
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder();
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder();
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }
}
