package nnnmc.seanet.multicast.bean;

import nnnmc.seanet.multicast.tool.TestHelper;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(EasyMockRunner.class)
public class BandwidthStatsTest{
    @Test
    public void test_BandwidthStats() {
        int totalUpBandwidth = TestHelper.DEFAULT_BANDWIDTH;
        int totalDownBandwidth = TestHelper.DEFAULT_BANDWIDTH;

        BandwidthStats bandwidthStats = new BandwidthStats(totalUpBandwidth, totalDownBandwidth, 100, 100, 0);
        bandwidthStats.updateBytes(totalUpBandwidth, totalDownBandwidth, 101, 101);
        int calculedBandwidthMax = (int) (((101 - 100) * 8 * 1000) / (1 * 1024));
        int tolerance = 100;
        int calculedBandwidthMin = (int) (((101 - 100) * 8 * 1000) / (tolerance * 1024));
        assertTrue(bandwidthStats.getUsedUpBandwidth() <= calculedBandwidthMax || bandwidthStats.getUsedUpBandwidth() >= calculedBandwidthMin);

        BandwidthStats bandwidthStats2 = new BandwidthStats(totalUpBandwidth, totalDownBandwidth, 200, 0, 0);
        int toSendBytes = 4 * AppConfig.getBitrateKbps() / 8;
        bandwidthStats2.updateBytes(totalUpBandwidth, totalDownBandwidth, 200, 2000, toSendBytes);
        calculedBandwidthMax = (int) (((2000 + toSendBytes - 100) * 8 * 1000) / (1 * 1024));
        calculedBandwidthMin = (int) (((2000 + toSendBytes - 100) * 8 * 1000) / (tolerance * 1024));
        assertTrue(bandwidthStats2.getUsedUpBandwidth() <= calculedBandwidthMax || bandwidthStats2.getUsedUpBandwidth() >= calculedBandwidthMin);

        // test BandwidthStats()
        try {
            Class<?> newClass = Class.forName("nnnmc.seanet.multicast.bean.BandwidthStats");

            Constructor<?> constructor = newClass.getDeclaredConstructor();

            constructor.setAccessible(true);

            BandwidthStats bandwidthStats1 = (BandwidthStats) constructor.newInstance();

            assertEquals(bandwidthStats1.getUsedUpBandwidth(),0);
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            e.printStackTrace();
        }
    }

}