package nnnmc.seanet.controller.multipath.cache;

import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;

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
public class MultipathNetStatsCacheTest {
    @Test
    public void test_Rtt(){
        MultipathNetStatsCache multipathNetStatsCache = new MultipathNetStatsCache();
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Assert.assertNull(multipathNetStatsCache.getPathRtt(deviceId, new RelayNextHop()));

        RelayNextHop relayNextHop = new RelayNextHop();
        Ip6Address nextAddr = Ip6Address.valueOf("240e:39a:e22:5551:1fe:cf5c:25ef:5a30");
        List<List<Ip6Address>> next = new ArrayList<>();
        List<Ip6Address> list = new ArrayList<>();
        list.add(nextAddr);
        next.add(list);
        relayNextHop.setNextHop(next);
        Assert.assertTrue(multipathNetStatsCache.addPathRttMap(deviceId, relayNextHop));
        Assert.assertNotNull(multipathNetStatsCache.getPathRtt(deviceId, relayNextHop));


        Ip6Address srcAddr = Ip6Address.valueOf("240e:39a:e22:5551:6fd2:a66e:78ed:92a3");
        Ip6Address dstAddr = Ip6Address.valueOf("240e:39a:e22:5551:1117:fcec:670e:627b");
        multipathNetStatsCache.getPktLossStat(srcAddr,dstAddr);

    }
    @Test
    public void test_LossStat(){
        MultipathNetStatsCache multipathNetStatsCache = new MultipathNetStatsCache();
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        SeaId auxSeaId = SeaId.valueOf("d6fcbe8495089d7525882f7a84b12e80e1ab8c46");
        Ip6Address srcAddr = Ip6Address.valueOf("240e:39a:e22:5551:6fd2:a66e:78ed:92a3");
        Ip6Address dstAddr = Ip6Address.valueOf("240e:39a:e22:5551:1117:fcec:670e:627b");
        Assert.assertNull(multipathNetStatsCache.getPktLossStat(srcAddr,dstAddr));
        RelayNextHop relayNextHop = new RelayNextHop(dstAddr,auxSeaId,1,1);

        Ip6Address nextAddr = Ip6Address.valueOf("240e:39a:e22:5551:1fe:cf5c:25ef:5a30");
        List<List<Ip6Address>> next = new ArrayList<>();
        List<Ip6Address> list = new ArrayList<>();
        list.add(nextAddr);
        next.add(list);
        relayNextHop.setNextHop(next);

        multipathNetStatsCache.addPktLossRateMap(srcAddr,relayNextHop);
        Assert.assertNotNull(multipathNetStatsCache.getPktLossStat(srcAddr,nextAddr));


        Assert.assertNotNull(multipathNetStatsCache.getPathsMaxPktLossRate(srcAddr,relayNextHop));
        Assert.assertEquals(0,multipathNetStatsCache.getRttCollectiongPaths().size());
        Assert.assertEquals(0,multipathNetStatsCache.getRttCollectingPaths4Device(deviceId).size());
    }

}
