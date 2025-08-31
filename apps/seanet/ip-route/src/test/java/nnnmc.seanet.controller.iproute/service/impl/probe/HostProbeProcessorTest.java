package nnnmc.seanet.controller.iproute.service.impl.probe;

import com.google.common.collect.Sets;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.HostId;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostProviderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/8/7 16:51
 */
@RunWith(EasyMockRunner.class)
public class HostProbeProcessorTest extends IpRouteBaseTest {
    private Logger logger;
    private HostProbeProcessor hostProbeProcessor;
    @Mock
    private HostAdminService hostAdminService;
    @Mock
    private HostProviderService hostProviderService;
    @Mock
    private SystemService systemService;
    @Mock
    private RouteService routeService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(HostProbeProcessorTest.class);
        hostProbeProcessor = new HostProbeProcessor(hostAdminService, hostProviderService, systemService, routeService);
    }

    @Test
    public void processReachableTest() {
        hostProbeProcessor.processReachable(mockDeviceId(), IpAddress.valueOf("192.168.1.2"));
    }

    @Test
    public void processUnReachableTest() {
        expect(hostAdminService.getConnectedHosts(anyObject(DeviceId.class))).andReturn(new HashSet<>()).anyTimes();
        replay(hostAdminService);
        hostProbeProcessor.processUnReachable(mockDeviceId(), IpAddress.valueOf("192.168.1.2"));
    }

    @Test
    public void processUnReachableTest2() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress ipAddress = IpAddress.valueOf("192.168.1.2");
        Host host = mockHost(deviceId, ipAddress);
        HashSet<Host> hosts = Sets.newHashSet(host);
        expect(hostAdminService.getConnectedHosts(anyObject(DeviceId.class))).andReturn(hosts).anyTimes();
        hostAdminService.removeHost(host.id());
        expectLastCall();
        replay(hostAdminService);
        hostProbeProcessor.processUnReachable(mockDeviceId(), IpAddress.valueOf("192.168.1.2"));
    }

    @Test
    public void processUnReachableTest3() {
        DeviceId deviceId1 = DeviceId.deviceId("pof:000000000000000a");
        DeviceId deviceId2 = DeviceId.deviceId("pof:000000000000000b");
        IpAddress ipAddress = IpAddress.valueOf("192.168.1.2");
        Host host = mockHost2Locations(deviceId1,deviceId2, ipAddress);
        HashSet<Host> hosts = Sets.newHashSet(host);
        expect(hostAdminService.getConnectedHosts(anyObject(DeviceId.class))).andReturn(hosts).anyTimes();
        hostAdminService.removeHost(host.id());
        expectLastCall();
        replay(hostAdminService);
        hostProbeProcessor.processUnReachable(mockDeviceId(), IpAddress.valueOf("192.168.1.2"));
    }

    @Test
    public void processUnReachableTest4() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        IpAddress ipAddress1 = IpAddress.valueOf("192.168.1.2");
        IpAddress ipAddress2 = IpAddress.valueOf("192.168.1.3");
        Host host = mockHost(deviceId, ipAddress1,ipAddress2);
        HashSet<Host> hosts = Sets.newHashSet(host);
        expect(hostAdminService.getConnectedHosts(anyObject(DeviceId.class))).andReturn(hosts).anyTimes();
        hostAdminService.removeHost(host.id());
        expectLastCall();
        replay(hostAdminService);
        hostProbeProcessor.processUnReachable(mockDeviceId(), IpAddress.valueOf("192.168.1.2"));
    }
}
