package nnnmc.seanet.controller.iproute.actions.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.common.bean.FlowRuleIdentity;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.IndexTableId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class PofFlowRuleActionsTest extends IpRouteBaseTest {
    private Logger logger;

    private PofFlowRuleActions flowRuleActions;

    @Mock(type = MockType.NICE)
    protected FlowRuleService flowRuleService;
    @Mock(type = MockType.NICE)
    protected SystemService systemService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PofFlowRuleActionsTest.class);
        flowRuleActions = new PofFlowRuleActions();
        flowRuleActions.flowRuleService = flowRuleService;
        flowRuleActions.systemService = systemService;
    }

    @Test
    public void emptyTest() {
        // Similar setup as the previous test, but testing another method
    }

    @Test
    public void testRemoveFlowRules() {
        flowRuleActions.removeFlowRules(mockFlowRule());
    }

    @Test
    public void testApplyFlowRules() {
        flowRuleActions.activate(null);
        flowRuleActions.applyFlowRules(mockFlowRule());
    }

    @Test
    public void testApplyFlowRuleIfNecessary() {
        flowRuleService.applyFlowRules(anyObject());
        expectLastCall().once();
        replay(flowRuleService);

        flowRuleActions.activate(null);
        FlowRule flowRule = mockFlowRule();
        ArrayList<FlowRule> flowRules = Lists.newArrayList(flowRule);
        flowRuleActions.applyFlowRuleIfNecessary(flowRules);
    }

    @Test
    public void testSendFail() {
        flowRuleActions.sendFail(new FlowRuleIdentity(IndexTableId.of(1), FlowId.valueOf(1), DeviceId.NONE));
    }

    @Test
    public void testSendSuccess() {
        flowRuleActions.sendSuccess(new FlowRuleIdentity(IndexTableId.of(1), FlowId.valueOf(1), DeviceId.NONE));
    }

}
