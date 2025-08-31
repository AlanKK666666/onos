package nnnmc.seanet.controller.multipath.beans;

import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;

import java.util.ArrayList;
import java.util.List;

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
public class RelayNextHopTest {
    @Test
    public void test_RelayNextHop(){
        RelayNextHop relayNextHop = new RelayNextHop();

        Assert.assertNull(relayNextHop.getExtAddr());
        Assert.assertNull(relayNextHop.getNextHop());
        Assert.assertNull(relayNextHop.getAuxSeaId());
        Assert.assertEquals(0,relayNextHop.getEmi());
        Assert.assertEquals(0,relayNextHop.getmIra());
    }
    @Test
    public void test_RelayNextHop1(){
        Ip6Address extAddr = Ip6Address.valueOf("240e:39a:e22:5551:6fd2:a66e:78ed:92a3");
        SeaId auxSeaId = SeaId.valueOf("d6fcbe8495089d7525882f7a84b12e80e1ab8c46");
        int mIra = 1;
        int emi = 2;
        RelayNextHop relayNextHop = new RelayNextHop(extAddr, auxSeaId, mIra, emi);

        Assert.assertEquals(extAddr, relayNextHop.getExtAddr());
        Assert.assertNull(relayNextHop.getNextHop());
        Assert.assertEquals(auxSeaId,relayNextHop.getAuxSeaId());
        Assert.assertEquals(emi,relayNextHop.getEmi());
        Assert.assertEquals(mIra,relayNextHop.getmIra());

        Ip6Address nextAddr = Ip6Address.valueOf("240e:39a:e22:5551:1fe:cf5c:25ef:5a30");
        List<List<Ip6Address>> next = new ArrayList<>();
        List<Ip6Address> list = new ArrayList<>();
        list.add(nextAddr);
        next.add(list);
        relayNextHop.setNextHop(next);
        Assert.assertNotNull(relayNextHop.getNextHop());
    }
}
