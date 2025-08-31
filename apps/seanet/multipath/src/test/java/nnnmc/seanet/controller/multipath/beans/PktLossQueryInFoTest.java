package nnnmc.seanet.controller.multipath.beans;

import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;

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
public class PktLossQueryInFoTest {
    @Test
    public void test_(){
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Ip6Address dstIp = Ip6Address.valueOf("240e:39a:e22:5551:1117:fcec:670e:627b");
        Assert.assertTrue(new PktLossQueryInFo().isEmpty());
        PktLossQueryInFo pktLossQueryInFo = new PktLossQueryInFo(deviceId, dstIp);

        Assert.assertFalse(pktLossQueryInFo.isEmpty());
        Assert.assertTrue(pktLossQueryInFo.getQueryIps().contains(dstIp));
        Assert.assertTrue(pktLossQueryInFo.getSrcDevice().equals(deviceId));

        pktLossQueryInFo.delQueryIp(dstIp);
        pktLossQueryInFo.delQueryIp(dstIp);
        Assert.assertFalse(pktLossQueryInFo.getQueryIps().contains(dstIp));
        Ip6Address dstIp1 = Ip6Address.valueOf("240e:39a:e22:5551:6fd2:a66e:78ed:92a3");
        pktLossQueryInFo.addQueryIp(dstIp1);
        Assert.assertTrue(pktLossQueryInFo.getQueryIps().contains(dstIp1));
    }
}
