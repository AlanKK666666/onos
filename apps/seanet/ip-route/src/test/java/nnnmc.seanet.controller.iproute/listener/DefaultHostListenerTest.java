package nnnmc.seanet.controller.iproute.listener;

import com.google.common.collect.ImmutableSet;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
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
import org.onosproject.net.DefaultHost;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.HostId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostEvent;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.onosproject.net.host.HostEvent.Type.HOST_ADDED;
import static org.onosproject.net.host.HostEvent.Type.HOST_MOVED;
import static org.onosproject.net.host.HostEvent.Type.HOST_REMOVED;
import static org.onosproject.net.host.HostEvent.Type.HOST_UPDATED;

/**
 * @author puhaiyang
 * @since 2024/1/22 15:42
 * DefaultHostListenerTest
 */
@RunWith(EasyMockRunner.class)
public class DefaultHostListenerTest extends IpRouteBaseTest {
    private Logger logger;

    @Mock(type = MockType.NICE)
    protected HostService hostService;
    @Mock(type = MockType.NICE)
    protected RouteService routeService;
    @Mock(type = MockType.NICE)
    protected MastershipService mastershipService;
    @Mock(type = MockType.NICE)
    protected HostAdminService hostAdminService;
    @Mock(type = MockType.NICE)
    protected SystemService systemService;
    @Mock(type = MockType.NICE)
    protected InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    protected DeviceService deviceService;
    @Mock(type = MockType.NICE)
    protected ClusterService clusterService;

    private DefaultHostListener defaultHostListener;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(DefaultHostListenerTest.class);
        defaultHostListener = new DefaultHostListener();
        defaultHostListener.hostService = hostService;
        defaultHostListener.routeService = routeService;
        defaultHostListener.mastershipService = mastershipService;
        defaultHostListener.hostAdminService = hostAdminService;
        defaultHostListener.systemService = systemService;
        defaultHostListener.interfaceService = interfaceService;
        defaultHostListener.deviceService = deviceService;
        defaultHostListener.clusterService = clusterService;
    }

    @Test
    public void testAlarmHostMacConflictIfNeed() {
        DefaultHostListener hostListener = EasyMock.createMock(DefaultHostListener.class);

        EasyMock.expect(hostAdminService.getHostsByMac(EasyMock.anyObject()))
                .andReturn(new HashSet<>())
                .anyTimes();

        MacAddress macAddress = MacAddress.valueOf("11:22:33:44:55:66");
        DefaultHost host = new DefaultHost(null, HostId.hostId("11:22:33:44:55:66/None"), macAddress,
                VlanId.NONE, ImmutableSet.of(), ImmutableSet.of(), true);

        // intf与host的mac相同，且intf的ip包含host的ip
        HashSet<Interface> interfaces = new HashSet<>();
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        DeviceId deviceId = DeviceId.deviceId("pof:1234567890123456");

        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("192.168.40.101"), IpPrefix.valueOf("192.168.40.0/24")));
        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("2001::1"), IpPrefix.valueOf("2001::1/96")));

        Interface intf = new Interface("veth0", new ConnectPoint(deviceId, PortNumber.portNumber(0)),
                interfaceIpAddresses, macAddress, VlanId.NONE);
        interfaces.add(intf);

        EasyMock.expect(interfaceService.getInterfaces())
                .andReturn(interfaces)
                .anyTimes();

        EasyMock.replay(hostAdminService, interfaceService);

        Set<Interface> interfaces1 = interfaceService.getInterfaces();
        logger.info(interfaces1.toString());

        hostListener.alarmHostMacConflictIfNeed(host);
    }

    @Test
    public void testFlowRemoved() {
        //2024/01/23 14:03:24 DEBUG org.onosproject.onos-core-net [FlowRuleManager$InternalFlowRuleProviderService.flowRemoved():736] T:518 Flow DefaultFlowEntry{rule=DefaultFlowEntry{id=2, deviceId=pof:000000000001b207, priority=3500, selector=[EXTENSION:pof:000000000001b207/OFMatchXSelector [matchList=[]]], treatment=DefaultTrafficTreatment{immediate=[EXTENSION:pof:000000000001b207/FlowRemovedTreatment [flowMetadata=[-72, 42, 114, -48, -36, -111, 0, 0, 21, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1], flowMetadataLen=21]], deferred=[], transition=None, meter=[], cleared=false, StatTrigger=null, metadata=null}, tableId=57, created=1705989804706}, state=REMOVED, life=0, liveType=UNKNOWN, packets=0, bytes=0, errCode=-1, errType=-1, lastSeen=1705989804706} removed

        byte[] metadata = {-72, 42, 114, -48, -36, -111, 0, 0, 21, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1};
        MacAddress macAddr = MacAddress.valueOf(Arrays.copyOfRange(metadata, 0, 6));
        short vlan = (short) ((metadata[16] & 0xff) | ((metadata[15] & 0xff) << 8));
        VlanId vlanId = VlanId.NONE;
        if (vlan != 0) {
            vlanId = VlanId.vlanId(vlan);
        }
        logger.info("getHostId, mac:{}, vlan:{}", macAddr.toString(), vlanId.toShort());
    }

    @Test
    public void testEventHostAdded() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        Host host = mockHost(deviceId, ipAddress1);

        Device device = mockDevice(deviceId, Device.NodeType.LITTLE_NODE, true);
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject(DeviceId.class))).andReturn(device).anyTimes();
        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = (Runnable) EasyMock.getCurrentArguments()[0];
            runnable.run();
            return null;
        }).anyTimes();
        EasyMock.replay(systemService, deviceService);

        HostEvent hostEvent = new HostEvent(HOST_ADDED, host);
        defaultHostListener.event(hostEvent);
    }

    @Test
    public void testEventHostRemoved() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        Host host = mockHost(deviceId, ipAddress1);

        Device device = mockDevice(deviceId, Device.NodeType.LITTLE_NODE, true);
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject(DeviceId.class))).andReturn(device).anyTimes();
        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = (Runnable) EasyMock.getCurrentArguments()[0];
            runnable.run();
            return null;
        }).anyTimes();
        EasyMock.replay(systemService, deviceService);

        HostEvent hostEvent = new HostEvent(HOST_REMOVED, host);
        defaultHostListener.event(hostEvent);
    }

    @Test
    public void testEventHostUpdated() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        Host host = mockHost(deviceId, ipAddress1);

        Device device = mockDevice(deviceId, Device.NodeType.LITTLE_NODE, true);
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject(DeviceId.class))).andReturn(device).anyTimes();
        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = (Runnable) EasyMock.getCurrentArguments()[0];
            runnable.run();
            return null;
        }).anyTimes();
        EasyMock.replay(systemService, deviceService);

        HostEvent hostEvent = new HostEvent(HOST_UPDATED, host, host);
        defaultHostListener.event(hostEvent);
    }

    @Test
    public void testEventHostMoved() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        Host host = mockHost(deviceId, ipAddress1);

        Device device = mockDevice(deviceId, Device.NodeType.LITTLE_NODE, true);
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject(DeviceId.class))).andReturn(device).anyTimes();
        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = (Runnable) EasyMock.getCurrentArguments()[0];
            runnable.run();
            return null;
        }).anyTimes();

        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject(DeviceId.class))).andReturn(new NodeId("1")).anyTimes();
        EasyMock.replay(systemService, deviceService, mastershipService);
        mockAppContextUtil();
        HostEvent hostEvent = new HostEvent(HOST_MOVED, host, host);
        defaultHostListener.event(hostEvent);
    }
}
