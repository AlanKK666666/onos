package nnnmc.seanet.idp.resolve;

import nnnmc.seanet.idp.api.IdpConfigService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;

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
public class IdpResolveQueryTest {
    @Mock(type = MockType.NICE)
    TaskExecuteService taskExecuteService;
    @Mock(type = MockType.NICE)
    ApplicationAlarmService applicationAlarmService;
    @Mock(type = MockType.NICE)
    SocketService socketService;
    @Mock(type = MockType.NICE)
    IdpConfigService idpConfigServer;



    @Test
    public void test_run(){
        String seaId = "seaId";
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        Set<IpAddress> set = new HashSet<>();
        set.add(ipAddress);
        IdpResolveContext context = new IdpResolveContext(seaId, (String mySeaId, Set<IpAddress> sets)->{
            assertEquals(seaId, mySeaId);
        });


        IdpResolveQuery idpResolveQuery = new IdpResolveQuery(
                applicationAlarmService,
                taskExecuteService,
                socketService,
                idpConfigServer,
                context
        );
//        idpResolveQuery.run();
    }
}
