package nnnmc.seanet.controller.iproute.service.impl;

import nnnmc.seanet.controller.iproute.service.BasicTableService;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.ChassisId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DefaultAnnotations;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.provider.ProviderId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Set;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.eq;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class IpRouteAppServiceTest {
    private Logger logger;
    private IpRouteAppServiceImpl ipRouteAppService;

    @Mock
    private RouteService routeService;

    @Mock
    private MastershipService mastershipService;

    @Mock
    private BasicTableService basicTableService;

    @Mock
    private InterfaceService interfaceService;

    @Mock
    private HostService hostService;

    @Mock
    private RibService ribService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(IpRouteAppServiceTest.class);
        ipRouteAppService = new IpRouteAppServiceImpl();
        ipRouteAppService.routeService = routeService;
        ipRouteAppService.mastershipService = mastershipService;
        ipRouteAppService.basicTableService = basicTableService;
        ipRouteAppService.interfaceService = interfaceService;
        ipRouteAppService.hostService = hostService;
        ipRouteAppService.ribService = ribService;
    }

    @Test
    public void testInitDevice() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        DefaultDevice device = new DefaultDevice(new ProviderId("of", "foo"), deviceId, Device.Type.SWITCH,
                "test", "1.0", "1.0",
                "abacab", new ChassisId("c"),
                DefaultAnnotations.EMPTY);
        expect(mastershipService.isLocalMaster(anyObject(DeviceId.class))).andReturn(true).anyTimes();

        Set<Interface> interfaces = Collections.singleton(createMock(Interface.class));
        expect(interfaceService.getInterfacesByDeviceId(anyObject(DeviceId.class))).andReturn(interfaces).anyTimes();

//        routeService.installInstructionsIfNecessary(anyObject(DeviceId.class));
//        expectLastCall().once();
        routeService.installRouteTable(anyObject(DeviceId.class));
        expectLastCall().once();
        basicTableService.installUninstallTable(anyObject(DeviceId.class), anyObject(Interface.class), eq(true));
        expectLastCall().once();
        ribService.addDelDirectRoute(anyObject(DeviceId.class), anyObject(Interface.class), eq(true));
        expectLastCall().once();

        replay(routeService, mastershipService, basicTableService, interfaceService, hostService, ribService);

        ipRouteAppService.initDevice(device);
    }
}
