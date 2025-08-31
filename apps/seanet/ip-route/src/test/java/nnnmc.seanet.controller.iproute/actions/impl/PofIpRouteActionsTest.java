package nnnmc.seanet.controller.iproute.actions.impl;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.actions.FlowRuleActions;
import nnnmc.seanet.controller.iproute.bean.IpRoute;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpPrefix;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class PofIpRouteActionsTest extends IpRouteBaseTest {
    private Logger logger;

    private PofIpRouteActions ipRouteActions;

    @Mock(type = MockType.NICE)
    protected FlowRuleActions flowRuleActions;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PofIpRouteActionsTest.class);
        ipRouteActions = new PofIpRouteActions();
        ipRouteActions.pofFlowRuleActions = flowRuleActions;
    }

    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }

    @Test
    public void testApplyWithdrawNeighbor() {
        ipRouteActions.applyWithdrawNeighbor(mockDeviceId(), mockIpRoute());
    }

    @Test
    public void testApplyNeighbourFlowRule() {
        ipRouteActions.applyNeighbourFlowRule(mockIpRoute());
    }

    @Test
    public void testApplyWithdrawDirectRouteLpm1() {
        ipRouteActions.applyWithdrawDirectRouteLpm(mockDeviceId(), IpPrefix.IPV6_LINK_LOCAL_PREFIX, true);
    }

    @Test
    public void testApplyWithdrawDirectRouteLpm2() {
        ipRouteActions.applyWithdrawDirectRouteLpm(mockDeviceId(), IpPrefix.IPV6_LINK_LOCAL_PREFIX, false);
    }

    @Test
    public void testApplyWithdrawHost1() {
        ipRouteActions.applyWithdrawHost(mockDeviceId(), mockIpRoute());
    }

    @Test
    public void testApplyWithdrawHost2() {
        IpRoute ipRoute = mockIpRoute();
        ipRoute.setDstPrefix(IpPrefix.IPV6_MULTICAST_PREFIX);
        ipRouteActions.applyWithdrawHost(mockDeviceId(), ipRoute);
    }

    @Test
    public void testApplyWithdrawLpm1() {
        IpRoute ipRoute = mockIpRoute();
        ipRouteActions.applyWithdrawLpm(mockDeviceId(), ipRoute);
    }

    @Test
    public void testApplyWithdrawLpm2() {
        IpRoute ipRoute = mockIpRoute();
        ipRoute.setDstPrefix(IpPrefix.IPV6_MULTICAST_PREFIX);
        ipRouteActions.applyWithdrawLpm(mockDeviceId(), ipRoute);
    }

    @Test
    public void testApplyGotoNeighbourTableIndexFlowMod() {
        IpRoute ipRoute = mockIpRoute();
        ipRouteActions.applyGotoNeighbourTableIndexFlowMod(ipRoute);
    }

    @Test
    public void testApplyLpmDropFlowRule() {
        IpRoute ipRoute = mockIpRoute();
        ipRouteActions.applyLpmDropFlowRule(ipRoute);
    }

    @Test
    public void testApplyFlowRuleIfNecessary() {
        ipRouteActions.applyFlowRuleIfNecessary(List.of((mockFlowRule())));
    }
}
