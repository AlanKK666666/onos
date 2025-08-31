package nnnmc.seanet.controller.iproute.processor.table;

import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.adapter.ComponentContextAdapter;
import nnnmc.seanet.controller.iproute.adapter.PacketContextAdapter;
import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.MacAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.DefaultInboundPacket;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.DefaultPacketContext;
import org.onosproject.net.packet.PacketService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Optional;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class LpmTableProcessorTest extends IpRouteBaseTest {
    private Logger logger;
    private LpmAppPacketProcessor lpmAppPacketProcessor;

    @Mock(type = MockType.NICE)
    private InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    private PacketService packetService;
    @Mock(type = MockType.NICE)
    private TaskExecuteService taskExecuteService;
    @Mock(type = MockType.NICE)
    private SystemService systemService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(LpmTableProcessorTest.class);
        lpmAppPacketProcessor = new LpmAppPacketProcessor();
        lpmAppPacketProcessor.interfaceService = interfaceService;
        lpmAppPacketProcessor.packetService = packetService;
        lpmAppPacketProcessor.taskExecuteService = taskExecuteService;
        lpmAppPacketProcessor.systemService = systemService;
    }

    @Test
    public void activateTest() {
        lpmAppPacketProcessor.activate(new ComponentContextAdapter());
    }

    @Test
    public void deactivateTest() {
        lpmAppPacketProcessor.activate(new ComponentContextAdapter());
        lpmAppPacketProcessor.deactivate(new ComponentContextAdapter());
    }

    @Test
    public void canProcessTest() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        final Ethernet eth = new Ethernet()
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST);
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());

        byte[] bytes = new byte[1];

        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer, Optional.of(0L), Optional.of(IndexTableId.of(1)), Optional.of(bytes));
        final TrafficTreatment treatment = new MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        PktInPacketContext pktInPacketContext = PktInPacketContext.from(context1);

        lpmAppPacketProcessor.activate(new ComponentContextAdapter());
        lpmAppPacketProcessor.canProcess(pktInPacketContext);
    }

    @Test
    public void doProcessTest() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        final Ethernet eth = new Ethernet()
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST);
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());

        byte[] bytes = new byte[1];

        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer, Optional.of(0L), Optional.of(IndexTableId.of(1)), Optional.of(bytes));
        final TrafficTreatment treatment = new MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        PktInPacketContext pktInPacketContext = PktInPacketContext.from(context1);

        lpmAppPacketProcessor.activate(new ComponentContextAdapter());
        lpmAppPacketProcessor.doProcess(pktInPacketContext);
    }
}
