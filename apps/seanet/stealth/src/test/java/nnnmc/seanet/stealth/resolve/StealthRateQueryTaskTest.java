package nnnmc.seanet.stealth.resolve;

import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.flow.StealthEntryHelper;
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
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static nnnmc.seanet.stealth.consts.StealthPropertyConst.*;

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
public class StealthRateQueryTaskTest {

    @Mock(type = MockType.NICE)
    TaskExecuteService taskExecuteService;
    @Mock(type = MockType.NICE)
    ApplicationAlarmService applicationAlarmService;
    @Mock(type = MockType.NICE)
    SocketService socketService;
    @Mock(type = MockType.NICE)
    StealthConfigService stealthConfigService;
    @Mock(type = MockType.NICE)
    ApplicationId appId;
    @Mock(type = MockType.NICE)
    FlowRuleService flowRuleService;



    int probNumerator = 200;
    int probDenominator = 255;
    int nextNodeNum = 100;
    DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
    int priority = 4000;


    @Before
    public void setUp() {
        EasyMock.expect(appId.id()).andAnswer(
                () -> { return (short) 668; }
        ).anyTimes();

        EasyMock.expect(stealthConfigService.getSeaIds()).andAnswer(() -> {
            Set<String> seaIds = new HashSet<>();
            seaIds.add("59acc53a05802a08ff27bad92f830efc0aaca5ca");
            return seaIds;
        }).anyTimes();
        EasyMock.expect(stealthConfigService.getSeaepTryMax()).andAnswer(() -> {

            return 4;
        }).anyTimes();
        EasyMock.expect(stealthConfigService.getSeaepLevel()).andAnswer(() -> {

            return 0;
        }).anyTimes();
        EasyMock.expect(stealthConfigService.getSeaepNa()).andAnswer(() -> {

            return "240e:39a:e20:1fb1:1752:570:902d:d1b2";
        }).anyTimes();
        EasyMock.expect(stealthConfigService.getSeaepPort()).andAnswer(() -> {

            return 10090;
        }).anyTimes();


        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andAnswer(
                ()->{ return null;}
        ).anyTimes();
        EasyMock.expect(flowRuleService.getFlowEntriesById(EasyMock.anyObject())).andAnswer(()->{
            Set<FlowEntry> flowSet= new HashSet<>();
            return flowSet;
        }).anyTimes();
        EasyMock.verify();
        EasyMock.replay(appId, flowRuleService, stealthConfigService);
    }


    @Test
    public void test_run(){
        StealthRateQueryTask instance = StealthRateQueryTask.getInstance(
                taskExecuteService,
                applicationAlarmService,
                socketService,
                stealthConfigService,
                appId,
                flowRuleService
        );
        instance.run();
    }

    @Test
    public void test_stop(){
        StealthRateQueryTask instance = StealthRateQueryTask.getInstance(
                taskExecuteService,
                applicationAlarmService,
                socketService,
                stealthConfigService,
                appId,
                flowRuleService
        );
        instance.stop();
    }

}
