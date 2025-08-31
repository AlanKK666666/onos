package nnnmc.seanet.stealth.flow;

import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;


import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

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
public class StealthFlowCacheCheckTest {

    @Mock(type = MockType.NICE)
    FlowRuleService flowRuleService;
    @Mock(type = MockType.NICE)
    ApplicationAlarmService applicationAlarmService;
    @Mock(type = MockType.NICE)
    ApplicationId appId;


    int probNumerator = 200;
    int probDenominator = 255;
    int nextNodeNum = 100;
    DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
    int priority = 4000;

    @Before
    public void setUp() {
        EasyMock.expect(appId.id()).andAnswer(
                () ->{return (short)668;}
        ).anyTimes();
         EasyMock.expect(flowRuleService.getFlowEntriesById(EasyMock.anyObject())).andAnswer(()->{
                 Set<FlowEntry> flowSet= new HashSet<>();
                 return flowSet;
        }).anyTimes();

        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andAnswer(
                ()->{ return null;}
        ).anyTimes();


        EasyMock.verify();
        EasyMock.replay(appId,flowRuleService);
    }



    @Test
    public void test_checkFlowTimeOut()  {
        StealthFlowCacheCheck.checkFlowTimeOut(
            flowRuleService,
            applicationAlarmService,
            appId
        );

    }
}
