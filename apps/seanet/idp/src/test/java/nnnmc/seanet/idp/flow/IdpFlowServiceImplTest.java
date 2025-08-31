package nnnmc.seanet.idp.flow;

import nnnmc.seanet.idp.config.IdpConfigServiceImpl;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/

@RunWith(EasyMockRunner.class)
public class IdpFlowServiceImplTest {

    @Mock(type = MockType.NICE)
    ApplicationId applicationId;
    @Mock(type = MockType.NICE)
    FlowRuleService flowRuleService;
    @Mock(type = MockType.NICE)
    ApplicationAlarmService applicationAlarmService;
    @Mock(type = MockType.NICE)
    InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    DeviceService deviceService;
    @Mock(type = MockType.NICE)
    MastershipService mastershipService;

    DeviceId deviceId = DeviceId.deviceId("pof:0000000000000002");
    String seaId = "seaId";
    IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
    NodeId nodeId = NodeId.nodeId("nodeId");



    @Before
    public void setUp() {
        EasyMock.expect(applicationId.id()).andAnswer(
                () ->{return (short)668;}
        ).anyTimes();

        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andAnswer(
                ()->{ return null;}
        ).anyTimes();

        EasyMock.expect(flowRuleService.getFlowEntriesById(EasyMock.anyObject())).andAnswer(() -> {
            List<FlowEntry> result = new ArrayList<>();
            FlowRule flowRule = IdpFlowRuleHelper.getTable25Entry(
                    applicationId,
                    deviceId,
                    seaId,
                    2000,
                    10000
            );
            FlowEntry flowEntry = new DefaultFlowEntry(flowRule);
            ((DefaultFlowEntry)flowEntry).setLife(100);
            ((DefaultFlowEntry)flowEntry).setState(FlowEntry.FlowEntryState.PENDING_ADD);
            result.add(flowEntry);
            return result;
        }).anyTimes();

        EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject())).andAnswer(
                ()->{
                    List<InterfaceIpAddress> ipAddresses = new ArrayList<>();
                    ipAddresses.add(new InterfaceIpAddress(ipAddress, IpPrefix.IPV6_LINK_LOCAL_PREFIX));
                    Set<Interface> result = new HashSet<>();
                    result.add(new Interface(
                            "name",
                            ConnectPoint.deviceConnectPoint("pof:0000000000000002/0"),
                            ipAddresses,
                            null,null
                    ));
                    return result;
                }
        );
        EasyMock.expect(deviceService.getAvailableDevices()).andAnswer(()->{
            Set<Device> deviceSet = new HashSet<>();
            deviceSet.add(new DefaultDevice(null, deviceId,null,null,null,null,null,null));
            return deviceSet;
        });
        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject())).andAnswer(()->nodeId);
        EasyMock.verify();
        EasyMock.replay(applicationId,flowRuleService,interfaceService, deviceService,mastershipService);
    }

}
