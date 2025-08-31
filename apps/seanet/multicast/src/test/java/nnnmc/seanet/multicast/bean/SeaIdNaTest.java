package nnnmc.seanet.multicast.bean;

import org.junit.Test;
import org.onlab.packet.Ip6Address;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class SeaIdNaTest {

    @Test
    public void valueOf() {
        String seaIdStr = "00000000000000000001";
        String ipStr = "2001:db8:0:0:0:0:2:1";
        SeaIdNa seaIdNa = SeaIdNa.valueOf(SeaId.valueOf(seaIdStr), Ip6Address.valueOf(ipStr));

        assertEquals(Ip6Address.valueOf(ipStr), seaIdNa.getNa());
        assertEquals(SeaId.valueOf(seaIdStr), seaIdNa.getSeaId());
    }

    @Test
    public void hashCodeAndEquals() {
        Set<SeaIdNa> seaIdNas = new HashSet<>();

        String seaIdStr = "00000000000000000001";
        String ipStr = "2001:db8:0:0:0:0:2:1";
        SeaIdNa seaIdNa = SeaIdNa.valueOf(SeaId.valueOf(seaIdStr), Ip6Address.valueOf(ipStr));
        seaIdNas.add(seaIdNa);

        seaIdNa = SeaIdNa.valueOf(SeaId.valueOf(seaIdStr), Ip6Address.valueOf(ipStr));
        assertTrue(seaIdNas.contains(seaIdNa));
    }
}