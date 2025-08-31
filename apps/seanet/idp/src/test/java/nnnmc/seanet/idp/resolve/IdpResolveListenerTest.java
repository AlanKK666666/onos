package nnnmc.seanet.idp.resolve;

import nnnmc.seanet.idp.config.IdpConfigServiceImpl;
import nnnmc.seanet.idp.consts.PropertyConst;
import nnnmc.seanet.idp.utils.ByteUtil;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.task.TaskExecuteService;

import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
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
public class IdpResolveListenerTest {

    @Mock(type = MockType.NICE)
    TaskExecuteService taskExecuteService;


    @Test
    public void test_process(){
        IdpConfigServiceImpl idpConfigService =IdpConfigServiceImpl.getInstance();
        IdpResolveListener idpResolveListener = new IdpResolveListener(idpConfigService,taskExecuteService);
        InetAddress address = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236").toInetAddress();
        byte[] seaIdBytes = new byte[]{115, 116, 101, 97, 108, 116, 104, 83, 101, 97, 73, 100, 68, 101, 102, 97, 117, 108, 116, 0,};
        String seaId = new String(seaIdBytes);
        IpAddress ipAddress = IpAddress.valueOf(IpAddress.Version.INET6, new byte[]{-2, -63, 0, 49, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2});
        IdpResolveContext context = new IdpResolveContext(seaId, (String realSeaId, Set<IpAddress> ipSet)->{
            assertTrue(ipSet.contains(ipAddress));
        });
        int reqId = ByteUtil.hBytes2int(new byte[]{-39, -125, -3, -52});
        IdpResolveListener.QUERY_TASK.put(reqId, context);
        byte[] data = new byte[]{
                // type
                114,
                // status
                1,
                // queryType
                0,
                // format
                1,
                // more
                0,
                // requestId
                -39, -125, -3, -52,
                // timestramp
                -80, 77, 18, 102,
                // num
                0, 3,
                //eid na
                115, 116, 101, 97, 108, 116, 104, 83, 101, 97, 73, 100, 68, 101, 102, 97, 117, 108, 116, 0,
                -2, -63, 0, 49, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2,
                // eid na
                115, 116, 101, 97, 108, 116, 104, 83, 101, 97, 73, 100, 68, 101, 102, 97, 117, 108, 116, 0,
                -2, -63, 0, 17, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2,
                // eid na
                115, 116, 101, 97, 108, 116, 104, 83, 101, 97, 73, 100, 68, 101, 102, 97, 117, 108, 116, 0,
                -2, -63, 0, 33, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2};
        idpResolveListener.process(PropertyConst.IDP_SOCKET_PORT, address,idpConfigService.getSeaepPort(), ByteBuffer.wrap(data));
    }

}
