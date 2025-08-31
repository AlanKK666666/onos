package nnnmc.seanet.controller.iproute.processor.arpndp;

import com.google.common.collect.Sets;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.actions.ArpNdpActions;
import nnnmc.seanet.controller.iproute.adapter.PacketContextAdapter;
import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.ndp.NeighborSolicitation;
import org.onlab.packet.ndp.RouterSolicitation;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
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
import java.util.HashSet;


/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class ArpNdpPacketProcessorTest extends IpRouteBaseTest {
    private Logger logger;

    @Mock(type = MockType.NICE)
    protected InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    protected PacketService packetService;
    @Mock(type = MockType.NICE)
    protected HostService hostService;
    @Mock(type = MockType.NICE)
    protected RouteService routeService;
    @Mock(type = MockType.NICE)
    protected SystemService systemService;
    @Mock(type = MockType.NICE)
    protected ArpNdpActions arpNdpActions;

    private ArpNdpAppPacketProcessor arpNdpAppPacketProcessor;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(ArpNdpPacketProcessorTest.class);
        arpNdpAppPacketProcessor = new ArpNdpAppPacketProcessor();
        arpNdpAppPacketProcessor.interfaceService = interfaceService;
        arpNdpAppPacketProcessor.packetService = packetService;
        arpNdpAppPacketProcessor.hostService = hostService;
        arpNdpAppPacketProcessor.routeService = routeService;
        arpNdpAppPacketProcessor.systemService = systemService;
        arpNdpAppPacketProcessor.arpNdpActions = arpNdpActions;
    }

    @Test
    public void testCanProcess() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        final Ethernet eth = new Ethernet()
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST);
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer);
        final TrafficTreatment treatment = new MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        PktInPacketContext pktInPacketContext = PktInPacketContext.from(context1);

        arpNdpAppPacketProcessor.canProcess(pktInPacketContext);
    }

    @Test
    public void testDoProcessArp() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        MacAddress ARP_SOURCEMAC = MacAddress.valueOf("00:00:00:00:00:01");
        IpAddress ARP_SRC = Ip4Address.valueOf("0.0.0.0");
        byte[] ZERO_MAC_ADDRESS = MacAddress.ZERO.toBytes();


        ARP arp = new ARP();
        arp.setHardwareType(ARP.HW_TYPE_ETHERNET)
                .setHardwareAddressLength((byte) Ethernet.DATALAYER_ADDRESS_LENGTH)
                .setProtocolType(ARP.PROTO_TYPE_IP)
                .setProtocolAddressLength((byte) IpAddress.INET_BYTE_LENGTH)
                .setOpCode(ARP.OP_REQUEST);

        arp.setSenderHardwareAddress(ARP_SOURCEMAC.toBytes())
                .setSenderProtocolAddress(ARP_SRC.toOctets())
                .setTargetHardwareAddress(ZERO_MAC_ADDRESS)
                .setTargetProtocolAddress(IpAddress.valueOf("192.168.9.91").toOctets());

        final Ethernet eth = (Ethernet) new Ethernet()
                .setEtherType(Ethernet.TYPE_ARP)
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST)
                .setPayload(arp);
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer);
        final TrafficTreatment treatment = new MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        Interface intf = mockInterface();
        PktInPacketContext pktInPacketContext = PktInPacketContext.from(context1);
        pktInPacketContext.setIngressInterface(intf);

        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject(IpAddress.class))).andReturn(new HashSet<>()).anyTimes();
        EasyMock.replay(interfaceService);

        arpNdpAppPacketProcessor.doProcess(pktInPacketContext);
    }

    @Test
    public void testDoProcessNdpNs() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress targetIpAddress = IpAddress.valueOf("2001:a002:200:beef::2");
        IpAddress srcIpAddress = IpAddress.valueOf("2001:a002:200:beef::3");

        ICMP6 icmpv6Request = new ICMP6();
        icmpv6Request.setIcmpType(ICMP6.NEIGHBOR_SOLICITATION);
        icmpv6Request.setIcmpCode((byte) 0);

        NeighborSolicitation ns = new NeighborSolicitation();
        ns.setTargetAddress(targetIpAddress.toOctets());
        icmpv6Request.setPayload(ns);

        IPv6 ipv6Request = new IPv6();
        ipv6Request.setDestinationAddress(targetIpAddress.toOctets());
        ipv6Request.setSourceAddress(srcIpAddress.toOctets());
        ipv6Request.setHopLimit((byte) 128);
        ipv6Request.setNextHeader(IPv6.PROTOCOL_ICMP6);
        ipv6Request.setPayload(icmpv6Request);


        final Ethernet eth = (Ethernet) new Ethernet()
                .setEtherType(Ethernet.TYPE_IPV6)
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST)
                .setPayload(ipv6Request);
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer);
        final TrafficTreatment treatment = new MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        Interface intf = mockInterface();
        PktInPacketContext pktInPacketContext = PktInPacketContext.from(context1);
        pktInPacketContext.setIngressInterface(intf);

        HashSet<Interface> intfs = Sets.newHashSet(intf);
        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject(IpAddress.class))).andReturn(Sets.newHashSet()).anyTimes();
        EasyMock.expect(interfaceService.getInterfacesByPort(EasyMock.anyObject(ConnectPoint.class))).andReturn(intfs).anyTimes();
        EasyMock.replay(interfaceService);

        arpNdpAppPacketProcessor.doProcess(pktInPacketContext);
    }

    @Test
    public void testDoProcessNdpRs() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IpAddress targetIpAddress = IpAddress.valueOf("2001:a002:200:beef::2");
        IpAddress srcIpAddress = IpAddress.valueOf("2001:a002:200:beef::3");

        ICMP6 icmpv6Request = new ICMP6();
        icmpv6Request.setIcmpType(ICMP6.ROUTER_SOLICITATION);
        icmpv6Request.setIcmpCode((byte) 0);

        RouterSolicitation rs = new RouterSolicitation();
        icmpv6Request.setPayload(rs);

        IPv6 ipv6Request = new IPv6();
        ipv6Request.setDestinationAddress(targetIpAddress.toOctets());
        ipv6Request.setSourceAddress(srcIpAddress.toOctets());
        ipv6Request.setHopLimit((byte) 128);
        ipv6Request.setNextHeader(IPv6.PROTOCOL_ICMP6);
        ipv6Request.setPayload(icmpv6Request);


        final Ethernet eth = (Ethernet) new Ethernet()
                .setEtherType(Ethernet.TYPE_IPV6)
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST)
                .setPayload(ipv6Request);
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer);
        final TrafficTreatment treatment = new MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        Interface intf = mockInterface();
        PktInPacketContext pktInPacketContext = PktInPacketContext.from(context1);
        pktInPacketContext.setIngressInterface(intf);

        HashSet<Interface> intfs = Sets.newHashSet(intf);
        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject(IpAddress.class))).andReturn(Sets.newHashSet()).anyTimes();
        EasyMock.expect(interfaceService.getInterfacesByPort(EasyMock.anyObject(ConnectPoint.class))).andReturn(intfs).anyTimes();
        EasyMock.replay(interfaceService);

        arpNdpAppPacketProcessor.doProcess(pktInPacketContext);
    }
}
