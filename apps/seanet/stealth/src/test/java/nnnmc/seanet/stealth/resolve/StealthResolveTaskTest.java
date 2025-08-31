package nnnmc.seanet.stealth.resolve;

import nnnmc.seanet.stealth.api.StealthConfigService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;

import java.util.HashSet;
import java.util.Set;

import static nnnmc.seanet.stealth.consts.StealthPropertyConst.*;
import static nnnmc.seanet.stealth.consts.StealthPropertyConst.SRC_INDEX_DEFAULT;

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
public class StealthResolveTaskTest {

    @Mock(type = MockType.NICE)
    TaskExecuteService taskExecuteService;
    @Mock(type = MockType.NICE)
    ApplicationAlarmService applicationAlarmService;
    @Mock(type = MockType.NICE)
    SocketService socketService;
    @Mock(type = MockType.NICE)
    StealthConfigService stealthConfigService;
    @Mock(type = MockType.NICE)
    StealthResolveContext stealthResolveContext;



    @Before
    public void setUp(){
        EasyMock.expect(stealthConfigService.getSeaIds()).andAnswer(() -> {
            Set<String> seaIds = new HashSet<>();
            seaIds.add("59acc53a05802a08ff27bad92f830efc0aaca5ca");
            return seaIds;
        }).anyTimes();
        EasyMock.expect(stealthConfigService.getSeaepTryMax()).andAnswer(() -> {

            return 4;
        }).anyTimes();
        EasyMock.expect(stealthConfigService.getSeaepTryIntv()).andAnswer(() -> {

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
        EasyMock.expect(stealthResolveContext.getReqId()).andAnswer(()->{return StealthResolveMsgHelper.newReqId();}).anyTimes();
        EasyMock.verify();
        EasyMock.replay(stealthConfigService,stealthResolveContext);
    }



    @Test
    public void test_run(){
        StealthResolveTask stealthResolveTask = new StealthResolveTask(
                taskExecuteService,
                applicationAlarmService,
                socketService,
                stealthConfigService,
                stealthResolveContext
        );

        stealthResolveTask.run();

    }
}
