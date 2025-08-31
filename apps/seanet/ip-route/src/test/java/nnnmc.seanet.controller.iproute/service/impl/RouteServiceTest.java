package nnnmc.seanet.controller.iproute.service.impl;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.actions.IpRouteActions;
import nnnmc.seanet.controller.iproute.bean.IpRoute;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.dao.DeviceRibDao;
import nnnmc.seanet.controller.iproute.dao.DeviceRouteTableDao;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class RouteServiceTest extends IpRouteBaseTest {
    private Logger logger;

    @Mock
    private HostService hostService;

    @Mock
    private InterfaceService interfaceService;

    @Mock
    private DeviceRibDao deviceRibDAO;

    @Mock
    private DeviceRouteTableDao deviceRouteTableDAO;

    @Mock
    private IpRouteActions ipRouteActions;

    @Mock
    private FlowRuleService flowRuleService;

    @Mock
    private DeviceService deviceService;

    private RouteServiceImpl routeService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(RouteServiceTest.class);
        routeService = new RouteServiceImpl();
        routeService.hostService = hostService;
        routeService.interfaceService = interfaceService;
        routeService.deviceRibDAO = deviceRibDAO;
        routeService.deviceRouteTableDAO = deviceRouteTableDAO;
        routeService.ipRouteActions = ipRouteActions;
        routeService.flowRuleService = flowRuleService;
        routeService.deviceService = deviceService;
    }

    @Test
    public void testInstallRouteTableByRibEntry() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        Host host = mockHost(deviceId, ipAddress1);
        RibEntry ribEntry = mockRibEntry(deviceId, ipPrefix1, ipAddress1);
        ArrayList<Host> hosts = Lists.newArrayList(host);
        HashSet<Host> hostSet = Sets.newHashSet(host);
        EasyMock.expect(hostService.getHostsByIp(EasyMock.anyObject(IpAddress.class))).andReturn(hostSet).anyTimes();
        EasyMock.expect(hostService.getHosts()).andReturn(hosts).once();
        Set<Interface> interfaceSet = new HashSet<Interface>();
        IpAddress ipAddress = IpAddress.valueOf("2001:1001:200:beef::2");
        interfaceSet.add(mockInterface(deviceId, ipAddress, ipPrefix1));
        EasyMock.expect(interfaceService.getInterfacesByPort(EasyMock.anyObject(ConnectPoint.class))).andReturn(interfaceSet).anyTimes();
        EasyMock.replay(hostService, interfaceService);

        routeService.installRouteTable(ribEntry);
    }

    @Test
    public void testInstallRouteTableByDeviceId() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        Host host = mockHost(deviceId, ipAddress1);
        ArrayList<Host> hosts = Lists.newArrayList(host);
        Set<Host> hostSet = Sets.newHashSet(host);
        EasyMock.expect(hostService.getHosts()).andReturn(hosts).once();
        EasyMock.expect(hostService.getConnectedHosts(EasyMock.anyObject(DeviceId.class))).andReturn(hostSet).anyTimes();
        EasyMock.expect(interfaceService.getInterfacesByPort(EasyMock.anyObject(ConnectPoint.class))).andReturn(new HashSet<>()).anyTimes();
        EasyMock.expect(deviceRibDAO.getRibList(EasyMock.anyObject(DeviceId.class))).andReturn(Lists.newArrayList()).anyTimes();
        EasyMock.replay(hostService, interfaceService, deviceRibDAO);

        routeService.installRouteTable(deviceId);
    }

    @Test
    public void testInstallRouteTableByHost() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:a002:200:beef::1");
        Interface intf = mockInterface();
        HashSet<Interface> intfs = Sets.newHashSet(intf);
        Host host = mockHost(deviceId, ipAddress1);
        ArrayList<Host> hosts = Lists.newArrayList(host);
        EasyMock.expect(hostService.getHosts()).andReturn(hosts).once();
        EasyMock.expect(interfaceService.getInterfacesByPort(EasyMock.anyObject(ConnectPoint.class))).andReturn(intfs).anyTimes();
        EasyMock.expect(deviceRouteTableDAO.newNeighbourIndex(EasyMock.anyObject(DeviceId.class), EasyMock.anyInt())).andReturn(1).anyTimes();
        EasyMock.expect(deviceRouteTableDAO.getNeighbourIndex(EasyMock.anyObject(IpRoute.class))).andReturn(1).anyTimes();
        EasyMock.expect(deviceRibDAO.getRibList(EasyMock.anyObject(DeviceId.class))).andReturn(Lists.newArrayList()).anyTimes();
        EasyMock.replay(hostService, interfaceService, deviceRouteTableDAO, deviceRibDAO);

        routeService.installRouteTable(host);
    }

    @Test
    public void testUninstallRouteTableByRibEntry() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        RibEntry ribEntry = mockRibEntry(deviceId, ipPrefix1, ipAddress1);

        routeService.uninstallRouteTable(ribEntry);
    }

    @Test
    public void testUninstallRouteTableByHost() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        Host host = mockHost(deviceId, ipAddress1);

        routeService.uninstallRouteTable(host, deviceId);
    }

    @Test
    public void testRemoveHostByIntf() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        Host host = mockHost(deviceId, ipAddress1);
        HashSet<Host> hostSet = Sets.newHashSet(host);

        EasyMock.expect(hostService.getConnectedHosts(EasyMock.anyObject(ConnectPoint.class))).andReturn(hostSet).once();
        EasyMock.replay(hostService);

        Interface intf = mockInterface();

        routeService.removeHostByIntf(intf);
    }

    @Test
    public void testClearRouteInfo() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        routeService.clearRouteInfo(deviceId);
    }

    @Test
    public void testInstallUninstallDirectRouteTable() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");

        routeService.installUninstallDirectRouteTable(deviceId, ipPrefix1, true);
    }

    @Test
    public void testReInstallNeighborTableIfExist() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");

        routeService.reInstallNeighborTableIfExist(deviceId, ipAddress1);
    }

    @Test
    public void testGetHostId() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");

        FlowRule flowRule = new PofFlowRuleBuilder()
                .withCookie(1)
                .forDevice(deviceId)
                .forTable(1)
                .makePermanent()
                .build();

        routeService.getHostId(flowRule);
    }

}
