package nnnmc.seanet.stealth.resolve;

import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthResolveService;
import nnnmc.seanet.stealth.consts.StealthPropertyConst;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;

import static nnnmc.seanet.stealth.consts.StealthPropertyConst.*;
import static nnnmc.seanet.stealth.consts.StealthPropertyConst.SRC_INDEX_DEFAULT;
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
public class StealthResolveListenerTest {

    @Mock(type = MockType.NICE)
    StealthConfigService stealthConfigService;
    @Mock(type = MockType.NICE)
    TaskExecuteService taskExecuteService;
    @Mock(type = MockType.NICE)
    StealthResolveService stealthResolveService;

    public static byte[] hexStringToByteArray(String s) {
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i+1), 16));
        }
        return data;
    }


    @Before
    public void setUp(){
        EasyMock.expect(stealthConfigService.getSeaepPort()).andAnswer(() -> {

            return 10090;
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(stealthConfigService);
    }


    @Test
    public void test_clean(){

        StealthResolveListener instance = StealthResolveListener.getInstance(
                stealthConfigService,
                taskExecuteService,
                stealthResolveService
        );
        instance.clean();
        assertEquals(0, StealthResolveListener.REQ_CACHES.size());
    }

    @Test
    public void test_handleProcess(){
        StealthResolveListener instance = StealthResolveListener.getInstance(
                stealthConfigService,
                taskExecuteService,
                stealthResolveService
        );

        String seaId = "ffffffff2400dd01103720220001004100000002";
        IpAddress ipAddress = IpAddress.valueOf(IpAddress.Version.INET6,hexStringToByteArray("200110010200beef0000000000000003"));

        String respData = "0e010001004308b7593ab947320001ffffffff2400dd01103720220001004100000002200110010200beef0000000000000003";

        hexStringToByteArray(respData);

        ByteBuffer buffer = ByteBuffer.wrap(hexStringToByteArray(respData));

        instance.process(StealthPropertyConst.SOCKET_PORT, null, StealthPropertyConst.STEALTH_SEA_EP_PORT_DEFAULT, buffer);


    }

}


