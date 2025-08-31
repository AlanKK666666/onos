package nnnmc.seanet.idp.cache;

import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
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
public class IdpResolveResultObjectTest {

    @Test
    public void test_flush(){
        String seaId = "testSeaId";
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        IpAddress ipAddress1 = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8237");

        IdpResolveResultObject idpResolveResultObject = new IdpResolveResultObject(seaId, ipAddress);
        idpResolveResultObject.flush(ipAddress1);
        IpAddress ipAddress1Result = idpResolveResultObject.getIpAddress();
        assertEquals(ipAddress1, ipAddress1Result);
    }

    @Test
    public void test_getSeaId(){
        String seaId = "testSeaId";
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");

        IdpResolveResultObject idpResolveResultObject = new IdpResolveResultObject(seaId, ipAddress);
        String seaIdResult = idpResolveResultObject.getSeaId();
        assertEquals(seaId, seaIdResult);
    }


    @Test
    public void test_counter() {

        String seaId = "testSeaId";
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");

        IdpResolveResultObject idpResolveResultObject = new IdpResolveResultObject(seaId, ipAddress);
        idpResolveResultObject.hit();
        int counter = idpResolveResultObject.getCounter();
        assertTrue(counter>0);
        idpResolveResultObject.reSetCounter();
        counter = idpResolveResultObject.getCounter();
        assertEquals(0,counter);

    }

}
