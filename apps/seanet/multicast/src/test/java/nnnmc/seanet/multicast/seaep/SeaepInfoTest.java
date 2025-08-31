package nnnmc.seanet.multicast.seaep;

import junit.framework.TestCase;
import org.junit.Test;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;

public class SeaepInfoTest extends TestCase {
    Ip6Address testIp1 = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address testIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    int testPort1 = 3;
    int testPort2 = 4;

    @Test
    public void testAPI() {
        SeaepInfo seaepInfo = new SeaepInfo(testIp1,testPort1);
        seaepInfo.setIp(testIp2);
        IpAddress retIp = seaepInfo.getIp();
        assertEquals(retIp,testIp2);
        seaepInfo.setPort(testPort2);
        int retPort = seaepInfo.getPort();
        assertEquals(retPort,testPort2);
    }
}