package nnnmc.seanet.idp.pkt;

import nnnmc.seanet.idp.api.IdpConfigService;
import nnnmc.seanet.idp.api.IdpFlowService;
import nnnmc.seanet.idp.config.IdpConfigServiceImpl;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.MacAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.FlowRuleService;

import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.packet.*;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;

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
public class IdpPacketProcessorTest {


    @Mock(type = MockType.NICE)
    ApplicationId applicationId;

    @Mock(type = MockType.NICE)
    FlowRuleService flowRuleService;

    @Mock(type = MockType.NICE)
    ApplicationAlarmService applicationAlarmService;

    @Mock(type = MockType.NICE)
    SocketService socketService;

    @Mock(type = MockType.NICE)
    PacketService packetService;

    @Mock(type = MockType.NICE)
    TaskExecuteService taskExecuteService;

    @Mock(type = MockType.NICE)
    IdpFlowService idpFlowService;


    String deviceStr = "pof:00000000000003e9";
    DeviceId deviceId = DeviceId.deviceId(deviceStr);
    IdpConfigService idpConfigService = IdpConfigServiceImpl.getInstance();

    IdpPacketProcessor processor = new IdpPacketProcessor(
            applicationAlarmService,
            idpConfigService,
            socketService,
            packetService,
            taskExecuteService,
            idpFlowService
    );

    @Test
    public void test_getOrSetPaket(){
        String seaId = "12345";
        ConcurrentLinkedQueue<PacketContext> result = IdpPacketProcessor.getOrSetPaket(seaId, null);
        assertNull(result);
    }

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
    public void test_process(){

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

        processor.process(context1);
    }
}
