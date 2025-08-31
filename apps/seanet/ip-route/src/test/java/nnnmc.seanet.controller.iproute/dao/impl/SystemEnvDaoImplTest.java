package nnnmc.seanet.controller.iproute.dao.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.controller.iproute.bean.SystemEnv;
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

import java.util.List;

import static org.easymock.EasyMock.expect;
import static org.junit.Assert.assertNotNull;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class SystemEnvDaoImplTest {
    private Logger logger;
    private SystemEnvDaoImpl systemEnvDao;
    @Mock(type = MockType.NICE)
    private IDatabase mockDatabase;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(SystemEnvDaoImplTest.class);
        systemEnvDao = new SystemEnvDaoImpl();
        systemEnvDao.iDatabase = mockDatabase;
    }

    @Test
    public void testAdd() {
        IpAddress ipAddress = IpAddress.valueOf("192.168.9.12");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        SystemEnv systemEnv = new SystemEnv(deviceId, 1, ipAddress);

        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(Lists.newArrayList());
        expect(mockDatabase.insert(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(true);
        EasyMock.replay(mockDatabase);

        systemEnvDao.add(systemEnv);
    }

    @Test
    public void testListByType() {
        IpAddress ipAddress = IpAddress.valueOf("192.168.9.12");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        SystemEnv systemEnv = new SystemEnv(deviceId, 1, ipAddress);

        expect(mockDatabase.query(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(Lists.newArrayList(systemEnv.toMap()));
        EasyMock.replay(mockDatabase);

        List<SystemEnv> systemEnvs = systemEnvDao.listByType(1);
        assertNotNull(systemEnvs);
    }

    @Test
    public void testDelete() {
        IpAddress ipAddress = IpAddress.valueOf("192.168.9.12");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        SystemEnv systemEnv = new SystemEnv(deviceId, 1, ipAddress);

        expect(mockDatabase.delete(EasyMock.anyObject(String.class), EasyMock.anyObject())).andReturn(1L);
        EasyMock.replay(mockDatabase);

        systemEnvDao.del(systemEnv);
    }
}
