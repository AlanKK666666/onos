package nnnmc.seanet.controller.iproute.dao.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.controller.iproute.actions.impl.PofIpRouteActionsTest;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.bean.StoreType;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.easymock.EasyMock.expect;
import static org.junit.Assert.assertEquals;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class DeviceRibDaoImplTest {
    private Logger logger;

    private DeviceRibDaoImpl deviceRibDao;
    @Mock(type = MockType.NICE)
    private IDatabase mockDatabase;


    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(DeviceRibDaoImplTest.class);
        deviceRibDao = new DeviceRibDaoImpl();
        deviceRibDao.iDatabase = mockDatabase;
    }

    @Test
    public void testGetGatewayTotal() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.IPV4_MULTICAST_PREFIX, IpAddress.valueOf("10.0.0.1"));

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(ribEntry.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        long total = deviceRibDao.getGatewayTotal(deviceId);
        // Modify the expected value based on your actual logic
        assertEquals(1, total);
    }

    @Test
    public void testGetGatewayList() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.IPV4_MULTICAST_PREFIX, IpAddress.valueOf("10.0.0.1"));

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(ribEntry.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        Set<IpAddress> gatewayList = deviceRibDao.getGatewayList(deviceId);
        // Modify the expected value based on your actual logic
        assertEquals(1, gatewayList.size());
    }

    @Test
    public void testGetGatewayListByPage() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.IPV4_MULTICAST_PREFIX, IpAddress.valueOf("10.0.0.1"));

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(ribEntry.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        Set<IpAddress> gatewayList = deviceRibDao.getGatewayListByPage(deviceId, 1, 100);
        // Modify the expected value based on your actual logic
        assertEquals(1, gatewayList.size());
    }

    @Test
    public void testGetRibList() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.IPV4_MULTICAST_PREFIX, IpAddress.valueOf("10.0.0.1"));

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(ribEntry.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        List<RibEntry> gatewayList = deviceRibDao.getRibList(deviceId);
        // Modify the expected value based on your actual logic
        assertEquals(1, gatewayList.size());
    }

    @Test
    public void testGetRibListByDeviceAndNextHop() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.IPV4_MULTICAST_PREFIX, IpAddress.valueOf("10.0.0.1"));

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(ribEntry.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        List<RibEntry> gatewayList = deviceRibDao.getRibListByDeviceAndNextHop(deviceId, IpAddress.valueOf("10.0.0.1"));
        // Modify the expected value based on your actual logic
        assertEquals(1, gatewayList.size());
    }

    @Test
    public void testFind() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.IPV4_MULTICAST_PREFIX, IpAddress.valueOf("10.0.0.1"));

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(ribEntry.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        RibEntry dbRibEntry = deviceRibDao.find(ribEntry);
        // Modify the expected value based on your actual logic
        assertEquals(IpAddress.valueOf("10.0.0.1"), dbRibEntry.nextHop());
    }

    @Test
    public void testAdd1() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.IPV4_MULTICAST_PREFIX, IpAddress.valueOf("10.0.0.1"));

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(ribEntry.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        StoreType storeType = deviceRibDao.add(ribEntry);
        // Modify the expected value based on your actual logic
        assertEquals(StoreType.UPDATED.getType(), storeType.getType());
    }

    @Test
    public void testAdd2() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, IpPrefix.IPV4_MULTICAST_PREFIX, IpAddress.valueOf("10.0.0.1"));

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(ribEntry.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(Lists.newArrayList());
        EasyMock.replay(mockDatabase);

        StoreType storeType = deviceRibDao.add(ribEntry);
        // Modify the expected value based on your actual logic
        assertEquals(StoreType.INSERT.getType(), storeType.getType());
    }
}
