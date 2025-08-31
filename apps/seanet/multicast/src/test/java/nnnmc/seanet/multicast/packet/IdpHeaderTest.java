package nnnmc.seanet.multicast.packet;

import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class IdpHeaderTest {
    Ip6Address testIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId seaId2 = SeaId.valueOf("223409d02a2b58fc29243b865c661c42ea7dae8e");

    @Test
    public void test_IdpHeader() {
        IdpHeader idpHeader1 = IdpHeader.buildIdpHeader((byte) 1, seaId, testIp);
        IdpHeader idpHeader2 = IdpHeader.buildIdpHeader((byte) 2, seaId, testIp);
        assertFalse(idpHeader1.equals(idpHeader2));

        assertNotEquals(idpHeader1.hashCode(), idpHeader2.hashCode());

        assertNotNull(idpHeader1.toString());

        assertEquals(idpHeader1.getNextHeader(), IdpHeader.NLT_IDPV6);

        idpHeader1.setNextHeader((byte) 0x2);
        assertEquals(idpHeader1.getNextHeader(), 0x2);

        idpHeader1.setTlt((byte) 0x3);
        assertEquals(idpHeader1.getTlt(), 0x3);

        idpHeader1.setHeaderLen((byte) 50);
        assertEquals(idpHeader1.getHeaderLen(), 50);

        idpHeader1.setDstSeaIdType((byte) IdpHeader.D_SEAID_TYPE);
        assertEquals(idpHeader1.getDstSeaIdType(), IdpHeader.D_SEAID_TYPE);

        idpHeader1.setSrcSeaIdType((byte) IdpHeader.S_SEAID_TYPE);
        assertEquals(idpHeader1.getSrcSeaIdType(), IdpHeader.S_SEAID_TYPE);

        idpHeader1.setSeaIdLen(SeaId.SeaIdLength.TWENTY_BYTE);
        assertEquals(idpHeader1.getSeaIdLen(), SeaId.SeaIdLength.TWENTY_BYTE.getLen());

        idpHeader1.setSrvType((byte) MulticastConstant.MULTICAST_TOPO_DEFAULT);
        assertEquals(idpHeader1.getSrvType(), MulticastConstant.MULTICAST_TOPO_DEFAULT);

        byte[] pref = new byte[IdpHeader.PREF_LEN];
        pref[0] = 0x1;

        idpHeader1.setReserved((byte) 1);
        assertEquals(idpHeader1.getReserved(), 1);

        idpHeader1.setDstSeaId(seaId2);
        assertTrue(idpHeader1.getDstSeaId().equals(seaId2));

        idpHeader1.setSrcSeaId(seaId);
        assertTrue(idpHeader1.getSrcSeaId().equals(seaId));

    }
}