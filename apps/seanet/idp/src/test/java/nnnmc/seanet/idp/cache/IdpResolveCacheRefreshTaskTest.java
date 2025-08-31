package nnnmc.seanet.idp.cache;

import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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
public class IdpResolveCacheRefreshTaskTest {

    @Test
    public void test_getOrSet(){

        String seaId = "testSeaId";
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");

        IdpResolveResultObject idpResolveResultObject = IdpResolveCacheRefreshTask.getOrSet(seaId, null);
        assertNull(idpResolveResultObject);
        IdpResolveCacheRefreshTask.getOrSet(seaId, ipAddress);
        IdpResolveResultObject tmp = IdpResolveCacheRefreshTask.getOrSet(seaId, null);
        assertEquals(ipAddress,tmp.getIpAddress());
        assertEquals(seaId,tmp.getSeaId());

    }



    @Test
    public void test_run(){

    }

}
