package nnnmc.seanet.multicast.seaep;

import junit.framework.TestCase;
import nnnmc.seanet.multicast.bean.SeaId;
import org.junit.Test;
import org.onlab.packet.Ip6Address;

public class SeaepMsgTest extends TestCase {
    SeaId seaId1 = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId seaId2 = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8f");
    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");

    @Test
    public void testSeaepMsg() {
        SeaepMsg seaepMsg = SeaepMsg.createMsg(SeaepMsgType.SEAEP_EHN_QRY_REQ,seaId1,edgeIp,(byte) 255);
        assertNotNull(seaepMsg);
        assertEquals(SeaepMsgType.SEAEP_EHN_QRY_REQ,seaepMsg.getType());
        assertEquals(edgeIp,seaepMsg.getNa());
        assertEquals((byte) 255,seaepMsg.getTTL());
        seaepMsg.genBuffer();
        assertNotNull(seaepMsg.getmsgBuf());
        seaepMsg.setType(SeaepMsgType.SEAEP_EHN_REG_REQ);
        assertEquals(SeaepMsgType.SEAEP_EHN_REG_REQ,seaepMsg.getType());
        seaepMsg.setSeaId(seaId2);
        assertTrue(seaepMsg.getSeaId().equals(seaId2));
        seaepMsg.setNa(littleNodeIp);
        assertEquals(littleNodeIp,seaepMsg.getNa());
        seaepMsg.setTTL((byte) 253);
        assertEquals((byte) 253,seaepMsg.getTTL());

        //TODO
        seaepMsg.serialize();
        SeaepMsg.deserializer();
    }
}