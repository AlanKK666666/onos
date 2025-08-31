package nnnmc.seanet.idp.resolve;

import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;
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
public class IdpResolveContextTest {
    String seaId = "seaId";
    @Test
    public void test_getset(){
        IdpResolveContext context = new IdpResolveContext(seaId, null);
        String result = context.getSeaId();
        assertEquals(seaId, result);
        assertTrue(context.getReqId()!=0);
        assertTrue(context.getTimeOut()>=0);
    }


    @Test
    public void test_accept(){
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        Set<IpAddress> set = new HashSet<>();
        set.add(ipAddress);
        IdpResolveContext context = new IdpResolveContext(seaId, (String mySeaId, Set<IpAddress> sets)->{
            assertEquals(seaId, mySeaId);
        });
        context.accept(set);
    }

    @Test
    public void test_getReqId(){
        String seaId = "59acc53a05802a08ff27bad92f830efc0aaca5cc";
        IdpResolveContext idpResolveContext = new IdpResolveContext(seaId, null);
        Assert.assertTrue(idpResolveContext.getReqId()!=0);
        Assert.assertEquals(seaId, idpResolveContext.getSeaId());
    }
}
