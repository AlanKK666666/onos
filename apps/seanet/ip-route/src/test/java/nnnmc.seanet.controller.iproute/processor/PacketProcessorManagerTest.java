package nnnmc.seanet.controller.iproute.processor;

import com.google.common.collect.Sets;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.adapter.ComponentContextAdapter;
import nnnmc.seanet.controller.iproute.adapter.PacketContextAdapter;
import nnnmc.seanet.controller.iproute.service.MonitorService;
import nnnmc.seanet.controller.iproute.service.PingService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.DefaultInboundPacket;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.DefaultPacketContext;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;

/**
 * @author puhaiyang
 * @since 2024/8/7 16:26
 */
@RunWith(EasyMockRunner.class)
public class PacketProcessorManagerTest extends IpRouteBaseTest {
    private Logger logger;
    private PacketProcessorManager packetProcessorManager;

    @Mock(type = MockType.NICE)
    protected PacketService packetService;
    @Mock(type = MockType.NICE)
    protected InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    protected HostService hostService;
    @Mock(type = MockType.NICE)
    protected RouteService routeService;
    @Mock(type = MockType.NICE)
    protected PingService pingService;
    @Mock(type = MockType.NICE)
    protected SystemService systemService;
    @Mock(type = MockType.NICE)
    protected MonitorService monitorService;
    @Mock(type = MockType.NICE)
    protected DeviceService deviceService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(PacketProcessorManagerTest.class);
        packetProcessorManager = new PacketProcessorManager();
        packetProcessorManager.packetService = packetService;
        packetProcessorManager.interfaceService = interfaceService;
        packetProcessorManager.hostService = hostService;
        packetProcessorManager.routeService = routeService;
        packetProcessorManager.pingService = pingService;
        packetProcessorManager.systemService = systemService;
        packetProcessorManager.monitorService = monitorService;
        packetProcessorManager.deviceService = deviceService;
        packetProcessorManager.packetProcessors = new ArrayList<>();
    }

    @Test
    public void activateTest() {
        packetProcessorManager.activate(new ComponentContextAdapter());
    }

    @Test
    public void deactivateTest() {
        packetProcessorManager.deactivate(new ComponentContextAdapter());
    }

    @Test
    public void processTest() {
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
        packetProcessorManager.process(pktInPacketContext);
    }

    @Test
    public void processTest2() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        Interface anInterface = mockInterface();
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
                new PacketContextAdapter(123L, inPacket, outPacket, false);
        HashSet<Interface> intfs = Sets.newHashSet(anInterface);
        EasyMock.expect(interfaceService.getInterfacesByPort(EasyMock.anyObject(ConnectPoint.class))).andReturn(intfs).anyTimes();
        EasyMock.replay(interfaceService);

        PktInPacketContext pktInPacketContext = PktInPacketContext.from(context1);
        packetProcessorManager.process(pktInPacketContext);
    }
}
