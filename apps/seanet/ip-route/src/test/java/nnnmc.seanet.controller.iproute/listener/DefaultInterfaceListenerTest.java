package nnnmc.seanet.controller.iproute.listener;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.service.BasicTableService;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * @author puhaiyang
 * @since 2024/1/24 14:51
 * DefaultInterfaceListenerTest
 */
@RunWith(EasyMockRunner.class)
public class DefaultInterfaceListenerTest extends IpRouteBaseTest {
    private Logger logger;

    @Mock(type = MockType.NICE)
    protected InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    protected RouteService routeService;
    @Mock(type = MockType.NICE)
    protected RibService ribService;
    @Mock(type = MockType.NICE)
    protected MastershipService mastershipService;
    @Mock(type = MockType.NICE)
    protected BasicTableService basicTableService;
    @Mock(type = MockType.NICE)
    protected SystemService systemService;
    @Mock(type = MockType.NICE)
    protected DeviceService deviceService;
    @Mock(type = MockType.NICE)
    protected ClusterService clusterService;

    private DefaultInterfaceListener defaultInterfaceListener;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(DefaultInterfaceListenerTest.class);
        defaultInterfaceListener = new DefaultInterfaceListener();
        defaultInterfaceListener.interfaceService = interfaceService;
        defaultInterfaceListener.routeService = routeService;
        defaultInterfaceListener.ribService = ribService;
        defaultInterfaceListener.mastershipService = mastershipService;
        defaultInterfaceListener.basicTableService = basicTableService;
        defaultInterfaceListener.systemService = systemService;
        defaultInterfaceListener.deviceService = deviceService;
        defaultInterfaceListener.clusterService = clusterService;
    }


    @Test
    public void testEvent() {
        Interface intf = mockInterface();
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Device device = mockDevice(deviceId, Device.NodeType.LITTLE_NODE, true);
        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = (Runnable) EasyMock.getCurrentArguments()[0];
            runnable.run();
            return null;
        }).anyTimes();
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject(DeviceId.class))).andReturn(device).anyTimes();
        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject(DeviceId.class))).andReturn(new NodeId("1")).anyTimes();
        EasyMock.expect(clusterService.isLocalLeader()).andReturn(true).anyTimes();
        EasyMock.replay(systemService, deviceService, mastershipService);

        defaultInterfaceListener.event(new InterfaceEvent(InterfaceEvent.Type.INTERFACE_ADDED, intf));
    }

    /**
     * vlanIfRemoved,使用interface-add修改接口的vlan
     */
    @Test
    public void testInterfaceUpdateEvent1() {
        Interface intf1 = mockInterfaceVlan101();
        Interface intf2 = mockInterfaceVlan103();
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Device device = mockDevice(deviceId, Device.NodeType.LITTLE_NODE, true);
        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = (Runnable) EasyMock.getCurrentArguments()[0];
            runnable.run();
            return null;
        }).anyTimes();
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject(DeviceId.class))).andReturn(device).anyTimes();
        EasyMock.expect(interfaceService.getInterfacesByPort(EasyMock.anyObject(ConnectPoint.class))).andReturn(new HashSet<>()).anyTimes();
        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject(DeviceId.class))).andReturn(new NodeId("1")).anyTimes();
        EasyMock.expect(mastershipService.isLocalMaster(EasyMock.anyObject(DeviceId.class))).andReturn(true).anyTimes();
        EasyMock.expect(clusterService.isLocalLeader()).andReturn(true).anyTimes();
        EasyMock.replay(systemService, deviceService, mastershipService, interfaceService);

        defaultInterfaceListener.event(new InterfaceEvent(InterfaceEvent.Type.INTERFACE_UPDATED, intf1, intf2));
    }

    private Interface mockInterfaceVlan101() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("2001:a002:200:beef::2"), IpPrefix.valueOf("2001:a002:200:beef::/64")));
        return new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 101),
                50000, 50000, 2, true);
    }

    private Interface mockInterfaceVlan103() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("2001:a002:200:beef::2"), IpPrefix.valueOf("2001:a002:200:beef::/64")));
        return new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 103),
                50000, 50000, 2, true);
    }
}
