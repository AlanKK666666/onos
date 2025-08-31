package nnnmc.seanet.controller.multipath.beans;

import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Optional;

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
public class PktLossStatsTest {
    @Test
    public void test_PktLossStats(){
        PktLossStats pktLossStats = new PktLossStats();
        Assert.assertNull(pktLossStats.getLostPkt());
        Assert.assertEquals(Double.valueOf(0),pktLossStats.getPktLossRate());
        Assert.assertNull(pktLossStats.getPktTotal());
        Assert.assertNull(pktLossStats.getTimeStamp());
        long totalPkt = 100;
        long samplelostPkt = 20;
        long timeStamp = 300;
        boolean reset = true;
        pktLossStats.updateLossPkt(totalPkt,samplelostPkt,timeStamp, reset);
        long timeStamp1 = 301;
        pktLossStats.updateLossPkt(totalPkt,samplelostPkt,timeStamp1, false);
        System.out.println(pktLossStats.getLostPkt());
        System.out.println(pktLossStats.getPktLossRate());
        System.out.println(pktLossStats.getPktTotal());
        System.out.println(pktLossStats.getTimeStamp());
//        Assert.assertEquals(,pktLossStats.getLostPkt());
    }
}
