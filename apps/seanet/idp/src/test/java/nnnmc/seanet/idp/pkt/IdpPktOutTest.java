package nnnmc.seanet.idp.pkt;

import nnnmc.seanet.idp.api.IdpFlowService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.packet.*;

import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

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
public class IdpPktOutTest {
    @Mock(type = MockType.NICE)
    PacketService packetService;
    @Mock(type = MockType.NICE)
    IdpFlowService idpFlowService;

    class PacketInPacketContext extends  DefaultPacketContext{
        public PacketInPacketContext(long time, InboundPacket inPkt,
                                     OutboundPacket outPkt, boolean block) {
            super(time, inPkt, outPkt, block);
        }

        @Override
        public void send() {

        }
    }
    @Test
    public void test_pktOut(){
        String deviceStr = "pof:00000000000003e9";
        DeviceId deviceId = DeviceId.deviceId(deviceStr);
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        final Ethernet eth = new Ethernet()
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST);
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(
                        new ConnectPoint(deviceId, PortNumber.portNumber(1L)),
                        eth,
                        byteBuffer,
                        null,
                        Optional.of(IndexTableId.of(35)),
                        null
                );
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        null,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketInPacketContext(123L, inPacket, outPacket, true);
//        IdpPktOut.pktOut(packetService, context1, ipAddress);
    }

    @Test
    public void test_pkt(){
        String seaId = "testseaId";
        IdpPktOut idpPktOut = new IdpPktOut(packetService,idpFlowService);
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        Set<IpAddress> set = new HashSet<>();
        set.add(ipAddress);
        idpPktOut.accept(seaId, set);
    }
}
