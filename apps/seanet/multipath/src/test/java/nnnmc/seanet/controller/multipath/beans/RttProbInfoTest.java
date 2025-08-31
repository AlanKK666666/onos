package nnnmc.seanet.controller.multipath.beans;

import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;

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
public class RttProbInfoTest {
    @Test
    public void test_RttProbInfo(){
        RttProbInfo rttProbInfo = new RttProbInfo();
        Assert.assertEquals(0,rttProbInfo.getRelayNetHopSet().size());
        Assert.assertTrue(rttProbInfo.isEmpty());
        Assert.assertNull(rttProbInfo.getRelaySrc(new RelayNextHop()));

        Ip6Address srcAddr = Ip6Address.valueOf("240e:39a:e23:3b1:a03a:112f:e182:5040");
        Ip6Address extAddr = Ip6Address.valueOf("240e:39a:e22:5551:6fd2:a66e:78ed:92a3");
        SeaId auxSeaId = SeaId.valueOf("d6fcbe8495089d7525882f7a84b12e80e1ab8c46");
        int mIra = 1;
        int emi = 2;
        RelayNextHop relayNextHop = new RelayNextHop(extAddr, auxSeaId, mIra, emi);
        rttProbInfo.addRelayNextHop(relayNextHop, srcAddr);
        Assert.assertFalse(rttProbInfo.isEmpty());
        Assert.assertNotNull(rttProbInfo.getRelayNetHopSet());

    }

}
