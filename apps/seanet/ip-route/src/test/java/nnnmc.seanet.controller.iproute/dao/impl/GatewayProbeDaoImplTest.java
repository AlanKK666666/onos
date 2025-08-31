package nnnmc.seanet.controller.iproute.dao.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.controller.iproute.bean.GatewayProbe;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Date;
import java.util.Map;

import static org.easymock.EasyMock.expect;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class GatewayProbeDaoImplTest {
    private Logger logger;
    private GatewayProbeDaoImpl gatewayProbeDao;
    @Mock(type = MockType.NICE)
    private IDatabase mockDatabase;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(GatewayProbeDaoImplTest.class);
        gatewayProbeDao = new GatewayProbeDaoImpl();
        gatewayProbeDao.iDatabase = mockDatabase;
    }

    @Test
    public void testGet() {
        IpAddress ipAddress = IpAddress.valueOf("192.168.9.12");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        GatewayProbe mockGatewayProbe = new GatewayProbe();
        mockGatewayProbe.setDeviceId(deviceId);
        mockGatewayProbe.setProbeTime(new Date());
        mockGatewayProbe.setState(1);
        mockGatewayProbe.setIpAddress(ipAddress);

        ArrayList<Map<String, Object>> maps = Lists.newArrayList(mockGatewayProbe.toMap());
        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(maps);
        EasyMock.replay(mockDatabase);

        GatewayProbe gatewayProbe = gatewayProbeDao.get(deviceId, ipAddress);
        assertNotNull(gatewayProbe);
    }

    @Test
    public void testUpdate() {
        IpAddress ipAddress = IpAddress.valueOf("192.168.9.12");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        GatewayProbe mockGatewayProbe = new GatewayProbe();
        mockGatewayProbe.setDeviceId(deviceId);
        mockGatewayProbe.setProbeTime(new Date());
        mockGatewayProbe.setState(1);
        mockGatewayProbe.setIpAddress(ipAddress);

        expect(mockDatabase.update(EasyMock.anyObject(String.class), EasyMock.anyObject(), EasyMock.anyObject())).andReturn(1L);
        EasyMock.replay(mockDatabase);

        long update = gatewayProbeDao.update(mockGatewayProbe);
        assertTrue(update > 0);
    }

    @Test
    public void testAdd() {
        IpAddress ipAddress = IpAddress.valueOf("192.168.9.12");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        GatewayProbe mockGatewayProbe = new GatewayProbe();
        mockGatewayProbe.setDeviceId(deviceId);
        mockGatewayProbe.setProbeTime(new Date());
        mockGatewayProbe.setState(1);
        mockGatewayProbe.setIpAddress(ipAddress);

        expect(mockDatabase.insert(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(true);
        EasyMock.replay(mockDatabase);

        boolean added = gatewayProbeDao.add(mockGatewayProbe);
        assertTrue(added);
    }

    @Test
    public void testActivate() {
        IpAddress ipAddress = IpAddress.valueOf("192.168.9.12");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        GatewayProbe mockGatewayProbe = new GatewayProbe();
        mockGatewayProbe.setDeviceId(deviceId);
        mockGatewayProbe.setProbeTime(new Date());
        mockGatewayProbe.setState(1);
        mockGatewayProbe.setIpAddress(ipAddress);

//        expect(mockDatabase.createIndex(EasyMock.anyObject(String.class), EasyMock.anyObject()))
//        EasyMock.replay(mockDatabase);

//        gatewayProbeDao.activate(new ComponentContextAdapter());
    }
}
