package nnnmc.seanet.controller.iproute.service.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.util.AppContextUtil;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class PingServiceTest extends IpRouteBaseTest {
    private Logger logger;
    @Mock
    private HostService hostService;
    @Mock
    private InterfaceService interfaceService;
    @Mock
    private RibService ribService;
    @Mock
    private DeviceService deviceService;
    @Mock
    private MastershipService mastershipService;
    @Mock
    private PacketService packetService;

    private PingServiceImpl pingService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PingServiceTest.class);

        pingService = new PingServiceImpl();
        pingService.hostService = hostService;
        pingService.interfaceService = interfaceService;
        pingService.ribService = ribService;
        pingService.deviceService = deviceService;
        pingService.mastershipService = mastershipService;
        pingService.packetService = packetService;
    }

    @Test
    public void pingInternalLittleNode() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress hostIpAddress = IpAddress.valueOf("2001:a002:200:beef::3");

        Interface intf = mockInterface();
        Set<Interface> intfs = new HashSet<>();
        intfs.add(intf);

        Host host = EasyMock.createMock(Host.class);
        EasyMock.expect(host.mac()).andReturn(null).anyTimes();
        Set<Host> hosts = Collections.singleton(host);

        Device device = mockDevice(deviceId, Device.NodeType.LITTLE_NODE);

        EasyMock.expect(interfaceService.getInterfacesByDeviceId(deviceId)).andReturn(intfs).once();
        EasyMock.expect(hostService.getHostsByIp(hostIpAddress)).andReturn(hosts).once();
        // none next hop
        EasyMock.expect(ribService.longestPrefixMatch(deviceId, hostIpAddress)).andReturn(Optional.empty()).once();
        EasyMock.expect(deviceService.getDevice(deviceId)).andReturn(device).once();

        EasyMock.replay(hostService, interfaceService, ribService, deviceService);

        pingService.pingInternal(deviceId, hostIpAddress, true);
    }

    @Test
    public void pingInternalEdgeNodeIcmp() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress hostIpAddress = IpAddress.valueOf("2001:a002:200:beef::3");

        Interface intf = mockInterface();
        Set<Interface> intfs = new HashSet<>();
        intfs.add(intf);

        Host host = mockHost(deviceId, hostIpAddress);

        Set<Host> hosts = Collections.singleton(host);

        Device device = mockDevice(deviceId, Device.NodeType.BIG_NODE);

        EasyMock.expect(interfaceService.getInterfacesByDeviceId(deviceId)).andReturn(intfs).once();
        EasyMock.expect(hostService.getHostsByIp(EasyMock.anyObject(IpAddress.class))).andReturn(hosts).anyTimes();
        EasyMock.expect(deviceService.getDevice(deviceId)).andReturn(device).once();
        // matched next hop
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.valueOf("2001:a002:200:beef::/64"), IpAddress.valueOf("2001:a002:200:beef::5"));
        EasyMock.expect(ribService.longestPrefixMatch(EasyMock.anyObject(DeviceId.class), EasyMock.anyObject(IpAddress.class))).andReturn(Optional.of(ribEntry)).anyTimes();

        EasyMock.replay(hostService, interfaceService, ribService, deviceService);
        pingService.pingInternal(deviceId, hostIpAddress,true);
    }

    @Test
    public void pingInternalEdgeNodeArp() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress hostIpAddress = IpAddress.valueOf("2001:a002:200:beef::3");

        Interface intf = mockInterface();
        Set<Interface> intfs = new HashSet<>();
        intfs.add(intf);

        Set<Host> hosts = Collections.emptySet();

        Device device = mockDevice(deviceId, Device.NodeType.BIG_NODE);

        EasyMock.expect(interfaceService.getInterfacesByDeviceId(deviceId)).andReturn(intfs).once();
        // next hop not learned
        EasyMock.expect(hostService.getHostsByIp(EasyMock.anyObject(IpAddress.class))).andReturn(hosts).anyTimes();
        EasyMock.expect(deviceService.getDevice(deviceId)).andReturn(device).once();
        // matched next hop
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.valueOf("2001:a002:200:beef::/64"), IpAddress.valueOf("2001:a002:200:beef::5"));
        EasyMock.expect(ribService.longestPrefixMatch(EasyMock.anyObject(DeviceId.class), EasyMock.anyObject(IpAddress.class))).andReturn(Optional.of(ribEntry)).anyTimes();

        EasyMock.replay(hostService, interfaceService, ribService, deviceService);
        pingService.pingInternal(deviceId, hostIpAddress,true);
    }


    @Test
    public void pingAllRequest() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress hostIpAddress = IpAddress.valueOf("2001:a002:200:beef::3");

        Interface intf = mockInterface();
        Set<Interface> intfs = new HashSet<>();
        intfs.add(intf);

        Set<Host> hosts = Collections.emptySet();

        Device device = mockDevice(deviceId, Device.NodeType.BIG_NODE);

        EasyMock.expect(interfaceService.getInterfacesByDeviceId(deviceId)).andReturn(intfs).once();
        // next hop not learned
        EasyMock.expect(hostService.getHostsByIp(EasyMock.anyObject(IpAddress.class))).andReturn(hosts).anyTimes();
        EasyMock.expect(deviceService.getDevice(deviceId)).andReturn(device).once();
        // matched next hop
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.valueOf("2001:a002:200:beef::/64"), IpAddress.valueOf("2001:a002:200:beef::5"));

        EasyMock.expect(deviceService.getAvailableDevices()).andReturn(Lists.newArrayList(device)).anyTimes();
        EasyMock.expect(ribService.longestPrefixMatch(EasyMock.anyObject(DeviceId.class), EasyMock.anyObject(IpAddress.class))).andReturn(Optional.of(ribEntry)).anyTimes();

        EasyMock.replay(hostService, interfaceService, ribService, deviceService);

        AppContextUtil.setAppId(new DefaultApplicationId(1,"ipRoute"),new NodeId("1"));
        pingService.pingAllRequest(true);
    }

    @Test
    public void pingAllResponse() {
        pingService.pingAllResponse();
    }

}
