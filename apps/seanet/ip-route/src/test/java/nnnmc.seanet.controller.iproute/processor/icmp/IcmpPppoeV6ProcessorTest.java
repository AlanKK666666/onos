package nnnmc.seanet.controller.iproute.processor.icmp;

import com.google.common.collect.Sets;
import nnnmc.seanet.common.bean.PPPoES;
import nnnmc.seanet.controller.iproute.IpRouteBaseTest;
import nnnmc.seanet.controller.iproute.adapter.PacketContextAdapter;
import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;
import nnnmc.seanet.controller.iproute.service.PingService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Data;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP;
import org.onlab.packet.ICMP6;
import org.onlab.packet.ICMPEcho;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.TrafficTreatment;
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
public class IcmpPppoeV6ProcessorTest extends IpRouteBaseTest {
    private Logger logger;
    private IcmpPppoeV6Handler icmpPppoeV6Handler;
    @Mock(type = MockType.NICE)
    protected PacketService packetService;
    @Mock(type = MockType.NICE)
    protected InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    protected PingService pingService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(IcmpPppoeV6ProcessorTest.class);
        icmpPppoeV6Handler = new IcmpPppoeV6Handler(interfaceService, packetService, pingService);
    }

    @Test
    public void testHandlePacket1() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        IPv6 ipv6 = mockIpv6WithIcmpReply();
        final Ethernet eth = new Ethernet()
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST);
        eth.setPayload(ipv6);
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer);
        final TrafficTreatment treatment = new IpRouteBaseTest.MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        PktInPacketContext packetContext = PktInPacketContext.from(context1);
        PPPoES pppoes = new PPPoES(PPPoES.Protocol.Ipv6);
        pppoes.setPayload(ipv6);
        packetContext.setPppoes(pppoes);
        icmpPppoeV6Handler.handlePacket(packetContext);
    }

    @Test
    public void testHandlePacket2() {
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        final Ethernet eth = new Ethernet()
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST);
        eth.setPayload(mockIpv6WithIcmpReply());
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer);
        final TrafficTreatment treatment = new IpRouteBaseTest.MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        PktInPacketContext packetContext = PktInPacketContext.from(context1);
        PPPoES pppoes = new PPPoES(PPPoES.Protocol.Ipv6);
        pppoes.setPayload(mockIpv6WithIcmpReply());
        packetContext.setPppoes(pppoes);
        icmpPppoeV6Handler.handlePacket(packetContext);
    }

    private IPv6 mockIpv6WithIcmpReply() {
        ICMPEcho icmpEcho = new ICMPEcho();
        // 统一填写为0xffff
        icmpEcho.setIdentifier((short) 0xffff);
        icmpEcho.setSequenceNum(Integer.valueOf(1).shortValue());

        IPv6 ipv6 = new IPv6();
        ipv6.setDestinationAddress(IpAddress.valueOf("fec0::1").getIp6Address().toOctets());
        ipv6.setSourceAddress(IpAddress.valueOf("fec0::2").getIp6Address().toOctets());
        ipv6.setHopLimit((byte) 128);
        ipv6.setNextHeader(IPv6.PROTOCOL_ICMP6);

        ICMP6 icmpv6Request = new ICMP6();
        icmpv6Request.setIcmpType(ICMP6.ECHO_REPLY);
        icmpv6Request.setIcmpCode((byte) 0);
        //set icmpEcho
        ByteBuffer byteBuffer = ByteBuffer.wrap(new byte[56]);
        byteBuffer.put(icmpEcho.serialize());
        icmpv6Request.setPayload(new Data(byteBuffer.array()));

        ipv6.setPayload(icmpv6Request);
        return ipv6;
    }

    private IPv6 mockIpv6WithIcmp() {
        ICMPEcho icmpEcho = new ICMPEcho();
        // 统一填写为0xffff
        icmpEcho.setIdentifier((short) 0xffff);
        icmpEcho.setSequenceNum(Integer.valueOf(1).shortValue());

        IPv6 ipv6 = new IPv6();
        ipv6.setDestinationAddress(IpAddress.valueOf("fec0::1").getIp6Address().toOctets());
        ipv6.setSourceAddress(IpAddress.valueOf("fec0::2").getIp6Address().toOctets());
        ipv6.setHopLimit((byte) 128);
        ipv6.setNextHeader(IPv6.PROTOCOL_ICMP6);

        ICMP6 icmpv6Request = new ICMP6();
        icmpv6Request.setIcmpType(ICMP6.ECHO_REQUEST);
        icmpv6Request.setIcmpCode((byte) 0);
        //set icmpEcho
        ByteBuffer byteBuffer = ByteBuffer.wrap(new byte[56]);
        byteBuffer.put(icmpEcho.serialize());
        icmpv6Request.setPayload(new Data(byteBuffer.array()));

        ipv6.setPayload(icmpv6Request);
        return ipv6;
    }

    @Test
    public void testHandlePacket3() {
        //reply fail
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

        final Ethernet eth = new Ethernet()
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST);
        eth.setPayload(mockIpv6WithIcmp());
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer);
        final TrafficTreatment treatment = new IpRouteBaseTest.MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        Interface anInterface = mockInterface();
        PktInPacketContext packetContext = PktInPacketContext.from(context1);
        PPPoES pppoes = new PPPoES(PPPoES.Protocol.Ipv6);
        pppoes.setPayload(mockIpv6WithIcmp());
        packetContext.setPppoes(pppoes);
        packetContext.setIngressInterface(anInterface);

        HashSet<Interface> intfs = Sets.newHashSet(anInterface);
        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject(IpAddress.class))).andReturn(intfs).anyTimes();
        EasyMock.replay(interfaceService);

        icmpPppoeV6Handler.handlePacket(packetContext);
    }

    @Test
    public void testHandlePacket4() {
        //reply success
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");

        final Ethernet eth = new Ethernet()
                .setDestinationMACAddress(MacAddress.BROADCAST)
                .setSourceMACAddress(MacAddress.BROADCAST)
                .setEtherType(Ethernet.TYPE_IPV6);
        eth.setPayload(mockIpv6WithIcmpReply());
        Interface anInterface = mockInterface();
        final ByteBuffer byteBuffer = ByteBuffer.wrap(eth.serialize());
        final DefaultInboundPacket inPacket =
                new DefaultInboundPacket(connectPointNoOF(deviceId.toString(), 1),
                        eth,
                        byteBuffer);
        final TrafficTreatment treatment = new IpRouteBaseTest.MockTreatment();
        final DefaultOutboundPacket outPacket =
                new DefaultOutboundPacket(deviceId,
                        treatment,
                        byteBuffer);

        final DefaultPacketContext context1 =
                new PacketContextAdapter(123L, inPacket, outPacket, true);

        PktInPacketContext packetContext = PktInPacketContext.from(context1);
        packetContext.setIngressInterface(anInterface);
        PPPoES pppoes = new PPPoES(PPPoES.Protocol.Ipv6);
        pppoes.setPayload(mockIpv6WithIcmp());
        packetContext.setPppoes(pppoes);

        HashSet<Interface> intfs = Sets.newHashSet(anInterface);
        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject(IpAddress.class))).andReturn(intfs).anyTimes();
        EasyMock.replay(interfaceService);

        icmpPppoeV6Handler.handlePacket(packetContext);
    }
}
