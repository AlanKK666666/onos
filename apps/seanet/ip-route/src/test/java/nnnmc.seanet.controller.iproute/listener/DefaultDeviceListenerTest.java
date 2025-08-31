package nnnmc.seanet.controller.iproute.listener;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.bean.AppAlarmType;
import nnnmc.seanet.controller.iproute.service.IpRouteAppService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.easymock.EasyMock.expectLastCall;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class DefaultDeviceListenerTest extends IpRouteBaseTest {
    private Logger logger;

    @Mock
    protected DeviceService deviceService;
    @Mock
    protected RouteService routeService;
    @Mock
    protected SystemService systemService;
    @Mock
    protected MastershipService mastershipService;
    @Mock
    protected IpRouteAppService ipRouteAppService;

    private DefaultDeviceListener defaultDeviceListener;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(DefaultDeviceListenerTest.class);
        defaultDeviceListener = new DefaultDeviceListener();
        defaultDeviceListener.deviceService = deviceService;
        defaultDeviceListener.routeService = routeService;
        defaultDeviceListener.systemService = systemService;
        defaultDeviceListener.mastershipService = mastershipService;
    }

    @Test
    public void testEvent() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Device device = mockDevice(deviceId, Device.NodeType.LITTLE_NODE);

        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = (Runnable) EasyMock.getCurrentArguments()[0];
            runnable.run();
            return null;
        }).anyTimes();
        systemService.sendAlarm(EasyMock.anyObject(AppAlarmType.class),EasyMock.anyString());
        expectLastCall().once();

        EasyMock.replay(systemService);

        defaultDeviceListener.event(new DeviceEvent(DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED, device));
    }
}
