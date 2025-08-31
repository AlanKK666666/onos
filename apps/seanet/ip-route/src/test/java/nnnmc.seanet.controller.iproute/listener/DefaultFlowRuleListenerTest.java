package nnnmc.seanet.controller.iproute.listener;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.actions.FlowRuleActions;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.onosproject.net.flow.FlowRuleEvent.Type.RULE_REMOVED;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class DefaultFlowRuleListenerTest extends IpRouteBaseTest {
    private Logger logger;

    @Mock
    protected FlowRuleService flowRuleService;
    @Mock
    protected SystemService systemService;
    @Mock
    protected FlowRuleActions flowRuleActions;
    @Mock
    protected RouteService routeService;
    @Mock
    protected HostAdminService hostAdminService;
    @Mock
    protected DeviceService deviceService;

    private DefaultFlowRuleListener defaultFlowRuleListener;


    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(DefaultFlowRuleListenerTest.class);
        defaultFlowRuleListener = new DefaultFlowRuleListener();
        defaultFlowRuleListener.flowRuleService = flowRuleService;
        defaultFlowRuleListener.systemService = systemService;
        defaultFlowRuleListener.flowRuleActions = flowRuleActions;
        defaultFlowRuleListener.routeService = routeService;
        defaultFlowRuleListener.hostAdminService = hostAdminService;
        defaultFlowRuleListener.deviceService = deviceService;
    }

    @Test
    public void testEvent() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        FlowRule flowRule = new PofFlowRuleBuilder()
                .withCookie(1)
                .forDevice(deviceId)
                .forTable(1)
                .makePermanent()
                .build();

        EasyMock.expect(systemService.schedule(EasyMock.anyObject())).andAnswer(() -> {
            Runnable runnable = (Runnable) EasyMock.getCurrentArguments()[0];
            runnable.run();
            return null;
        }).anyTimes();
        EasyMock.replay(systemService);

        defaultFlowRuleListener.event(new FlowRuleEvent(RULE_REMOVED, flowRule));
    }
}
