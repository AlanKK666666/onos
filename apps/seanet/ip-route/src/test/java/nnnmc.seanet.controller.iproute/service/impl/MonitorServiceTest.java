package nnnmc.seanet.controller.iproute.service.impl;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import nnnmc.seanet.common.util.ReflectionUtils;
import nnnmc.seanet.controller.iproute.bean.GatewayProbe;
import nnnmc.seanet.controller.iproute.bean.SystemEnv;
import nnnmc.seanet.controller.iproute.dao.GatewayProbeDao;
import nnnmc.seanet.controller.iproute.dao.SystemEnvDao;
import nnnmc.seanet.controller.iproute.service.PacketSendService;
import nnnmc.seanet.controller.iproute.service.PingService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.apache.commons.lang3.tuple.Pair;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import static org.easymock.EasyMock.expectLastCall;
import static org.junit.Assert.assertEquals;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class MonitorServiceTest {
    private Logger logger;


    @Mock
    private PacketSendService packetSendService;

    @Mock
    private PingService pingService;

    @Mock
    private SystemService systemService;

    @Mock
    private GatewayProbeDao gatewayProbeDao;

    @Mock
    private SystemEnvDao systemEnvDao;

    @Mock
    private RouteService routeService;

    private MonitorServiceImpl monitorService;

    private Cache<Pair<DeviceId, IpAddress>, Date> deviceGatewayCache;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(MonitorServiceTest.class);
        monitorService = new MonitorServiceImpl();
        monitorService.packetSendService = packetSendService;
        monitorService.pingService = pingService;
        monitorService.systemService = systemService;
        monitorService.gatewayProbeDao = gatewayProbeDao;
        monitorService.systemEnvDao = systemEnvDao;
        monitorService.routeService = routeService;

//        deviceGatewayCache = Caffeine.newBuilder()
//                .maximumSize(1_0000)
//                .expireAfterWrite(Duration.ofSeconds(3600))
//                .build();
//        ReflectionUtils.setFieldValue(monitorService, "deviceGatewayCache", deviceGatewayCache);
    }

    @Test
    public void gatewayReachableProbe() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress ipAddress = IpAddress.valueOf("192.168.0.1");

        Set<IpAddress> ipAddressList = new HashSet<>();
        ipAddressList.add(ipAddress);

        GatewayProbe gatewayProbe = new GatewayProbe(deviceId, ipAddress);
        gatewayProbe.setState(1);

        EasyMock.expect(gatewayProbeDao.get(deviceId, ipAddress)).andReturn(gatewayProbe);
        EasyMock.expect(gatewayProbeDao.update(EasyMock.anyObject())).andReturn(1L);
        packetSendService.sendArpNdp(deviceId, ipAddressList);
        expectLastCall().once();

        EasyMock.replay(gatewayProbeDao, packetSendService);

//        monitorService.gatewayReachableProbe(deviceId, ipAddressList, new HashSet<>());

//        EasyMock.verify(gatewayProbeDao, packetSendService);
    }

    @Test
    public void systemEnvReachableProbe() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress ipAddress = IpAddress.valueOf("192.168.0.1");

        EasyMock.expect(pingService.pingWithReachableProbe(deviceId, ipAddress)).andReturn(true);

        EasyMock.replay(pingService);

        monitorService.systemEnvReachableProbe(deviceId, ipAddress);

        EasyMock.verify(pingService);
    }

    @Test
    public void addSystemEnv() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress ipAddress = IpAddress.valueOf("192.168.0.1");

        SystemEnv systemEnv = new SystemEnv(deviceId, 0, ipAddress);

        systemEnvDao.add(systemEnv);
        expectLastCall().once();


        monitorService.addSystemEnv(deviceId, ipAddress);
    }

    @Test
    public void delSystemEnv() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress ipAddress = IpAddress.valueOf("192.168.0.1");

        SystemEnv systemEnv = new SystemEnv(deviceId, 0, ipAddress);


        systemEnvDao.del(systemEnv);
        expectLastCall().once();


        monitorService.delSystemEnv(deviceId, ipAddress);

    }

    @Test
    public void listSystemEnv() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");

        EasyMock.expect(systemEnvDao.list(EasyMock.anyObject())).andReturn(Collections.emptyList());

        EasyMock.replay(systemEnvDao);

        assertEquals(Collections.emptyList(), monitorService.listSystemEnv(deviceId));

    }
}
