package nnnmc.seanet.controller.iproute.dao.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.controller.iproute.bean.InterfaceId;
import nnnmc.seanet.controller.iproute.bean.IpRoute;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.db.IDatabase;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.HostId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.easymock.EasyMock.expect;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class DeviceRouteTableDaoImplTest {
    private Logger logger;
    private DeviceRouteTableDaoImpl deviceRouteTableDao;
    @Mock(type = MockType.NICE)
    private IDatabase mockDatabase;
    @Mock(type = MockType.NICE)
    private FlowTableIndexService mockFlowTableIndexService;


    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(DeviceRibDaoImplTest.class);
        deviceRouteTableDao = new DeviceRouteTableDaoImpl();
        deviceRouteTableDao.flowTableIndexService = mockFlowTableIndexService;
        deviceRouteTableDao.iDatabase = mockDatabase;
    }

    @Test
    public void testGetNeighbourIndex1() {
        Integer index = deviceRouteTableDao.getNeighbourIndex(new IpRoute());
        assertEquals(null, index);
    }

    @Test
    public void testGetNeighbourIndex2() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        Interface intf = new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, false);

        IpRoute mockIpRoute = new IpRoute();
        mockIpRoute.setDeviceId(deviceId);
        mockIpRoute.setNeighborIndex(1);
        mockIpRoute.setDstPrefix(IpPrefix.IPV4_MULTICAST_PREFIX);
        mockIpRoute.setHostIpAddr(IpAddress.valueOf("192.168.9.12"));
        mockIpRoute.setEgressPortId(InterfaceId.interfaceId(intf));
        mockIpRoute.setNextHopHostId(HostId.NONE);


        ArrayList<Map<String, Object>> maps = Lists.newArrayList(mockIpRoute.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(deviceId);
        ipRoute.setNextHopHostId(HostId.NONE);
        long total = deviceRouteTableDao.getNeighbourIndex(ipRoute);
        // Modify the expected value based on your actual logic
        assertEquals(1, total);
    }

    @Test
    public void testGetByIndex() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        Interface intf = new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, false);

        IpRoute mockIpRoute = new IpRoute();
        mockIpRoute.setDeviceId(deviceId);
        mockIpRoute.setNeighborIndex(1);
        mockIpRoute.setDstPrefix(IpPrefix.IPV4_MULTICAST_PREFIX);
        mockIpRoute.setHostIpAddr(IpAddress.valueOf("192.168.9.12"));
        mockIpRoute.setEgressPortId(InterfaceId.interfaceId(intf));
        mockIpRoute.setNextHopHostId(HostId.NONE);


        ArrayList<Map<String, Object>> maps = Lists.newArrayList(mockIpRoute.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(deviceId);
        ipRoute.setNextHopHostId(HostId.NONE);
        List<IpRoute> routeList = deviceRouteTableDao.getByIndex(deviceId, 1L);
        // Modify the expected value based on your actual logic
        assertTrue(routeList.size()>0);
    }

    @Test
    @Ignore("mockFlowTableIndexService allow error")
    public void testNewNeighbourIndex() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Long mockIndex = 1L;
        expect(mockFlowTableIndexService.getNextAvaliableIndex(EasyMock.anyObject(DeviceId.class), EasyMock.anyObject()))
                .andReturn(mockIndex).anyTimes();
        EasyMock.replay(mockFlowTableIndexService);

        Integer index = deviceRouteTableDao.newNeighbourIndex(deviceId, 57);
        assertEquals(mockIndex.intValue(), index.intValue());
    }

    @Test
    public void testGetByHost() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        Interface intf = new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, false);

        IpRoute mockIpRoute = new IpRoute();
        mockIpRoute.setDeviceId(deviceId);
        mockIpRoute.setNeighborIndex(1);
        mockIpRoute.setEgressPortId(InterfaceId.interfaceId(intf));
        mockIpRoute.setDstPrefix(IpPrefix.IPV4_MULTICAST_PREFIX);
        mockIpRoute.setHostIpAddr(IpAddress.valueOf("192.168.9.12"));
        mockIpRoute.setNextHopHostId(HostId.NONE);

        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(Lists.newArrayList(mockIpRoute.toMap()));
        EasyMock.replay(mockDatabase);

        IpRoute ipRoute = deviceRouteTableDao.getByHost(deviceId, IpAddress.valueOf("192.168.9.12"));
        assertNotNull(ipRoute);
    }

    @Test
    public void testGetByHostId() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        Interface intf = new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, false);

        IpRoute mockIpRoute = new IpRoute();
        mockIpRoute.setDeviceId(deviceId);
        mockIpRoute.setNeighborIndex(1);
        mockIpRoute.setEgressPortId(InterfaceId.interfaceId(intf));
        mockIpRoute.setDstPrefix(IpPrefix.IPV4_MULTICAST_PREFIX);
        mockIpRoute.setHostIpAddr(IpAddress.valueOf("192.168.9.12"));
        mockIpRoute.setNextHopHostId(HostId.NONE);

        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(Lists.newArrayList(mockIpRoute.toMap()));
        EasyMock.replay(mockDatabase);

        IpRoute ipRoute = deviceRouteTableDao.getByHostId(deviceId, HostId.NONE);
        assertNotNull(ipRoute);
    }

    @Test
    public void testDeleteByDeviceId() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        expect(mockDatabase.delete(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(1L);
        EasyMock.replay(mockDatabase);

        long delete = deviceRouteTableDao.deleteByDeviceId(deviceId);
        assertTrue(delete > 0);
    }

    @Test
    public void testDelete() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        IpRoute mockIpRoute = new IpRoute();
        mockIpRoute.setDeviceId(deviceId);
        mockIpRoute.setNeighborIndex(1);
        mockIpRoute.setDstPrefix(IpPrefix.IPV4_MULTICAST_PREFIX);
        mockIpRoute.setHostIpAddr(IpAddress.valueOf("192.168.9.12"));
        mockIpRoute.setNextHopHostId(HostId.NONE);

        expect(mockDatabase.delete(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(1L);
        EasyMock.replay(mockDatabase);

        long delete = deviceRouteTableDao.delete(mockIpRoute);
        assertTrue(delete > 0);
    }


    @Test
    public void testAddNeighbourIndex() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        expect(mockDatabase.insert(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(true);
        EasyMock.replay(mockDatabase);

        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        Interface intf = new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, false);

        IpRoute mockIpRoute = new IpRoute();
        mockIpRoute.setDeviceId(deviceId);
        mockIpRoute.setNeighborIndex(1);
        mockIpRoute.setEgressPortId(InterfaceId.interfaceId(intf));
        mockIpRoute.setDstPrefix(IpPrefix.IPV4_MULTICAST_PREFIX);
        mockIpRoute.setHostIpAddr(IpAddress.valueOf("192.168.9.12"));
        mockIpRoute.setNextHopHostId(HostId.NONE);
        deviceRouteTableDao.addNeighbourIndex(mockIpRoute);
    }
}
