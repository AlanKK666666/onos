package nnnmc.seanet.controller.iproute;

import nnnmc.seanet.controller.iproute.adapter.ComponentContextAdapter;
import nnnmc.seanet.controller.iproute.service.BasicTableService;
import nnnmc.seanet.controller.iproute.service.IpRouteAppService;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.DefaultControllerNode;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;

import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/8/7 17:37
 * IpRouteAppTest
 */
@RunWith(EasyMockRunner.class)
public class IpRouteAppTest extends IpRouteBaseTest {
    private Logger logger;
    private IpRouteApp ipRouteApp;

    @Mock
    protected DeviceService deviceService;
    @Mock
    protected CoreService coreService;
    @Mock
    protected ClusterService clusterService;
    @Mock
    protected ComponentConfigService componentConfigService;
    @Mock
    protected RouteService routeService;
    @Mock
    protected MastershipService mastershipService;
    @Mock
    protected BasicTableService basicTableService;
    @Mock
    protected InterfaceService interfaceService;
    @Mock
    protected HostService hostService;
    @Mock
    protected RibService ribService;
    @Mock
    protected IpRouteAppService ipRouteAppService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(IpRouteAppTest.class);
        ipRouteApp = new IpRouteApp();
        ipRouteApp.deviceService = deviceService;
        ipRouteApp.coreService = coreService;
        ipRouteApp.clusterService = clusterService;
        ipRouteApp.componentConfigService = componentConfigService;
        ipRouteApp.routeService = routeService;
        ipRouteApp.mastershipService = mastershipService;
        ipRouteApp.basicTableService = basicTableService;
        ipRouteApp.interfaceService = interfaceService;
        ipRouteApp.hostService = hostService;
        ipRouteApp.ribService = ribService;
        ipRouteApp.ipRouteAppService = ipRouteAppService;
    }

    @Test
    public void activate1Test() {
        DefaultControllerNode node = new DefaultControllerNode(new NodeId("172.17.0.1"), "172.17.0.1");
        expect(clusterService.getLocalNode()).andReturn(node).anyTimes();
        expect(deviceService.getAvailableDevices()).andReturn(new ArrayList<>()).anyTimes();
        replay(clusterService, deviceService);
        ipRouteApp.activate(new ComponentContextAdapter());
    }

    @Test
    public void activate2Test() {
        DefaultControllerNode node = new DefaultControllerNode(new NodeId("172.17.0.1"), "172.17.0.1");
        expect(clusterService.getLocalNode()).andReturn(node).anyTimes();
        ArrayList<Device> devices = new ArrayList<>();
        devices.add(mockDevice());
        expect(deviceService.getAvailableDevices()).andReturn(devices).anyTimes();
        replay(clusterService, deviceService);
        ipRouteApp.activate(new ComponentContextAdapter());
    }

    @Test
    public void modifiedTest() {
        ipRouteApp.modified(new ComponentContextAdapter());
    }

    @Test
    public void deactivateTest() {
        ipRouteApp.deactivate(new ComponentContextAdapter());
    }
}
