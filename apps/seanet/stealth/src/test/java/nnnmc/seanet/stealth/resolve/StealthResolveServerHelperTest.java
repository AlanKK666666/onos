package nnnmc.seanet.stealth.resolve;

import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.net.socket.SocketService;

import java.nio.ByteBuffer;

import static nnnmc.seanet.stealth.consts.StealthPropertyConst.*;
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
public class StealthResolveServerHelperTest {
    private String STEALTH_SEA_ID_DEFAULT = "59acc53a05802a08ff27bad92f830efc0aaca5ca";
    @Mock(type = MockType.NICE)
    private SocketService socketService;


    public int localBindPort = SOCKET_PORT;


    IpAddress server = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
    int port = 10090;
    byte[] data = new byte[10];


    @Before
    public void setUp(){

        EasyMock.expect(socketService.send(
                localBindPort,
                server.toInetAddress(),
                port,
                ByteBuffer.wrap(data))).andAnswer(() -> { return true;}).anyTimes();
        EasyMock.verify();
        EasyMock.replay(socketService);
    }


    @Test
    public void test_sendQueryReq(){

        boolean result =  StealthResolveServerHelper.sendQueryReq(
        localBindPort,
        socketService,
        STEALTH_SEA_ID_DEFAULT,
        server,
        port,
        0
        );
        assertEquals(false,result);
    }


    @Test
    public void test_sendRegReq(){
        boolean result =  StealthResolveServerHelper.sendRegReq(
        localBindPort,
        socketService,
        STEALTH_SEA_ID_DEFAULT,
        IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"),
        server,
        port
        );
        assertEquals(false,result);
    }

    @Test
    public void test_sendUnRegReq(){
        boolean result =  StealthResolveServerHelper.sendUnRegReq(
        localBindPort,
        socketService,
        STEALTH_SEA_ID_DEFAULT,
        IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"),
        server,
        port,
        0
        );
        assertEquals(false,result);
    }



}
