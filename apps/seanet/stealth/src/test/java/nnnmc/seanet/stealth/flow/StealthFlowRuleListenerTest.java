package nnnmc.seanet.stealth.flow;

import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;

import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class StealthFlowRuleListenerTest {

    @Mock(type = MockType.NICE)
    ApplicationId appId;

    @Before
    public void setUp() {
        EasyMock.expect(appId.id()).andAnswer(
                () ->{return (short)668;}
        ).anyTimes();


        EasyMock.verify();
        EasyMock.replay(appId);
    }


    @Test
    public void test_event(){
        StealthFlowRuleListener stealthFlowRuleListener = new StealthFlowRuleListener(appId);
        int probNumerator = 200;
        int probDenominator = 255;
        int nextNodeNum = 100;
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        int priority = 4000;
        FlowRule flowRule= new DefaultFlowRule(deviceId);
        FlowRuleEvent event = new FlowRuleEvent(FlowRuleEvent.Type.RULE_ADDED,flowRule);
        stealthFlowRuleListener.event(event);
    }
}
