package nnnmc.seanet.idp.cache;

import nnnmc.seanet.idp.api.IdpFlowService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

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
public class IdpResolveCacheCallBackTest {

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IdpFlowService idpFlowService;


    @Test
    public void test_accept() {
        String seaId = "testSeaId";
        Set<IpAddress> ipAddressSet = new HashSet<>();
        ipAddressSet.add(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"));

        IdpResolveCacheCallBack idpResolveCacheCallBack = new IdpResolveCacheCallBack(idpFlowService);
        idpResolveCacheCallBack.accept(seaId, ipAddressSet);
        IdpResolveResultObject idpResolveResultObject = IdpResolveCacheRefreshTask.RESOLVE_RESULT_SET.get(seaId);
        IpAddress ipAddress = idpResolveResultObject.getIpAddress();
        assertTrue(ipAddressSet.contains(ipAddress));

    }


    @Test
    public void test_accept1() {
        String seaId = "testSeaId";
        Set<IpAddress> ipAddressSet = new HashSet<>();
        ipAddressSet.add(IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236"));

        IdpResolveCacheCallBack idpResolveCacheCallBack = new IdpResolveCacheCallBack(idpFlowService);
        idpResolveCacheCallBack.accept(seaId, ipAddressSet);
        IdpResolveResultObject idpResolveResultObject = IdpResolveCacheRefreshTask.RESOLVE_RESULT_SET.get(seaId);
        assertNotNull(idpResolveResultObject);

    }
}
