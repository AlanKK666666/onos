package nnnmc.seanet.multicast.packet;

import junit.framework.TestCase;
import org.junit.Test;
import org.onlab.packet.DeserializationException;

public class PPPoESTest extends TestCase {

    @Test
    public void testPPPoES(){
        try {
            byte[] pppoesPacket = {
                    // PPPoE Session header
                    0x11, //version,type
                    0x00, //code
                    0x00,0x08,// Session ID
                    0x00,0x0a,// payload length
                    (byte) 0xc0,0x21,// protocol(LCP)
                    0x09,//LCP code
                    (byte)0xf6,//LCP Identifier
                    0x00,0x08,//LCP length
                    (byte)0x97,(byte)0xc4,(byte)0xd7,(byte)0xbd,//LCP Magic number
            };
            PPPoES ppPoES = PPPoES.deserializer().deserialize(pppoesPacket,0,pppoesPacket.length);
            assertNotNull(ppPoES);
            assertEquals(0x1,ppPoES.getVersion());
            assertEquals(0x1,ppPoES.getType());
            assertEquals(0x00,ppPoES.getCode());
            assertEquals(0x0008,ppPoES.getSessionId());
            assertEquals(0x0a,ppPoES.getPayloadLength());
            assertEquals(PPPoES.Protocol.LCP.getValue(),ppPoES.getProtocol());

            ppPoES = new PPPoES(PPPoES.Protocol.Ipv6);
            ppPoES.setVersion((byte) 0x2);
            assertEquals((byte)0x2,ppPoES.getVersion());
            ppPoES.setType((byte) 0x2);
            assertEquals(0x2,ppPoES.getType());
            ppPoES.setCode((byte) 0x1);
            assertEquals(0x1,ppPoES.getCode());
            ppPoES.setSessionId((short) 34);
            assertEquals(34,ppPoES.getSessionId());
            ppPoES.setProtocol(PPPoES.ETH_TYPE_PPPOES);
            assertEquals(PPPoES.ETH_TYPE_PPPOES,ppPoES.getProtocol());
            ppPoES.setPayloadLength((short) (100 & 0xFFFF));
            assertEquals((short) (100 & 0xFFFF),ppPoES.getPayloadLength());
            byte[] ppPoESBytes = ppPoES.serialize();
            assertNotNull(ppPoESBytes);
            assertEquals(ppPoES.getPayloadLength() + PPPoES.HEADER_LENGTH,ppPoESBytes.length);

        } catch (DeserializationException | NullPointerException e) {
            throw new RuntimeException(e);
        }
    }

}