package nnnmc.seanet.controller.iproute.service.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.bean.StoreType;
import nnnmc.seanet.controller.iproute.dao.DeviceRibDao;
import nnnmc.seanet.controller.iproute.service.RouteService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static org.easymock.EasyMock.expectLastCall;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class RibServiceTest extends IpRouteBaseTest {
    private Logger logger;
    @Mock
    private RouteService routeService;
    @Mock
    private DeviceRibDao deviceRibDAO;
    @Mock
    private InterfaceService interfaceService;

    private RibServiceImpl ribService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(RibServiceTest.class);
        ribService = new RibServiceImpl();
        ribService.routeService = routeService;
        ribService.deviceRibDAO = deviceRibDAO;
        ribService.interfaceService = interfaceService;
    }

    @Test
    public void testAdd() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        EasyMock.expect(deviceRibDAO.add(EasyMock.anyObject(RibEntry.class))).andReturn(StoreType.INSERT).anyTimes();
        EasyMock.replay(deviceRibDAO);
        ribService.add(new RibEntry(deviceId, ipPrefix1, ipAddress1));
    }

    @Test
    public void testAddWithCheck() {
        Interface intf = mockInterface();
        Set<Interface> intfs = new HashSet<>();
        intfs.add(intf);
        EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject(DeviceId.class))).andReturn(intfs).anyTimes();
        EasyMock.replay(interfaceService);
        ribService.addWithCheck("pof:0000000000000001", "2001:2002:200:beef::/64", "2001:a002:200:beef::1");
    }

    @Test
    public void testDel() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        RibEntry ribEntry = mockRibEntry(deviceId, ipPrefix1, ipAddress1);
        ribService.del(ribEntry);
    }

    @Test
    public void testLongestPrefixMatch() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        ArrayList<RibEntry> ribEntries = Lists.newArrayList(mockRibEntry(deviceId, ipPrefix1, ipAddress1));
        EasyMock.expect(deviceRibDAO.getRibList(EasyMock.anyObject(DeviceId.class))).andReturn(ribEntries).anyTimes();
        EasyMock.replay(deviceRibDAO);
        ribService.longestPrefixMatch(deviceId, ipAddress1);
    }

    @Test
    public void testAddDelDirectRouteAdd() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Interface intf = mockInterface();
        ribService.addDelDirectRoute(deviceId, intf, true);
    }

    @Test
    public void testAddDelDirectRouteDel() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Interface intf = mockInterface();
        ribService.addDelDirectRoute(deviceId, intf, false);
    }

    @Test
    public void testFind() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        RibEntry ribEntry = mockRibEntry(deviceId, ipPrefix1, ipAddress1);
        ribService.find(ribEntry);
    }

    @Test
    public void testClear() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");
        IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");
        ArrayList<RibEntry> ribEntries = Lists.newArrayList(mockRibEntry(deviceId, ipPrefix1, ipAddress1));
        deviceRibDAO.delete(EasyMock.anyObject());
        expectLastCall().anyTimes();
        EasyMock.expect(deviceRibDAO.getRibList(EasyMock.anyObject(DeviceId.class))).andReturn(ribEntries).anyTimes();
        EasyMock.replay(deviceRibDAO);

        ribService.clear();
    }
}
