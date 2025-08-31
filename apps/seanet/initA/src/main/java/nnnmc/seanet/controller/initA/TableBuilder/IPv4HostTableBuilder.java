package nnnmc.seanet.controller.initA.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

import org.onosproject.floodlightpof.protocol.OFMatch20Selector;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.PofFlowRuleBuilder;

public class IPv4HostTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(IPv4HostTableBuilder.class);
    @Override
    public TableBuilder getNextTable() { return new IPv6HostTableBuilder(); }
    public IPv4HostTableBuilder(){ setState(new TableModState()); }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildIPv4HostTable(deviceId, IPV4_HOST_TABLE_ID, appId)); addFlowRuleBuilder((deviceId, appId) -> buildIPv4HostTable(deviceId, IPV4_HOST_PREFIX_TABLE_ID, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }

    private FlowRule buildIPv4HostTable(DeviceId deviceId, int tableId, ApplicationId appId){
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 2*8, 2*8);
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder();
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(tableId).withSelector(ts.build()).withTreatment(tt.build()).build();
    }
}
