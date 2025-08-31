package nnnmc.seanet.controller.iproute.service.impl.probe;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import nnnmc.seanet.controller.iproute.service.impl.SystemServiceImpl;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.util.Tools;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostProviderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2024/8/7 16:51
 */
@RunWith(EasyMockRunner.class)
public class GatewayProbeProcessorTest extends IpRouteBaseTest {
    private Logger logger;
    private GatewayProbeProcessor gatewayProbeProcessor;

    @Mock(type = MockType.NICE)
    private HostAdminService hostAdminService;
    @Mock(type = MockType.NICE)
    private HostProviderService hostProviderService;
    @Mock(type = MockType.NICE)
    private SystemService systemService;
    @Mock(type = MockType.NICE)
    private RouteService routeService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(GatewayProbeProcessorTest.class);
        gatewayProbeProcessor = new GatewayProbeProcessor(hostAdminService, hostProviderService, systemService, routeService);
    }

    @Test
    public void processReachableTest() {
        gatewayProbeProcessor.processReachable(mockDeviceId(), IpAddress.valueOf("192.168.3.1"));
    }

    @Test
    public void processReachableTest2() {
        //向cache中添加时间
        gatewayProbeProcessor.processReachable(mockDeviceId(), IpAddress.valueOf("192.168.3.1"));
        //触发续期
        gatewayProbeProcessor.processReachable(mockDeviceId(), IpAddress.valueOf("192.168.3.1"));
    }

    @Test
    public void processReachableTest3() {
        //向cache中添加时间
        gatewayProbeProcessor.processReachable(mockDeviceId(), IpAddress.valueOf("192.168.3.1"));
        ConfigUtil.neighbourRenewalSeconds = 1;
        Tools.delay(2_000);
        //触发续期
        gatewayProbeProcessor.processReachable(mockDeviceId(), IpAddress.valueOf("192.168.3.1"));
    }


    @Test
    public void processUnReachableTest() {
        gatewayProbeProcessor.processUnReachable(mockDeviceId(), IpAddress.valueOf("192.168.3.1"));
    }
}
