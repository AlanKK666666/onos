package nnnmc.seanet.controller.iproute.processor.icmp;

import nnnmc.seanet.controller.iproute.bean.PingState;
import nnnmc.seanet.controller.iproute.bean.PingTask;
import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;
import nnnmc.seanet.controller.iproute.service.PingService;
import nnnmc.seanet.controller.iproute.util.IcmpUtil;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @author puhaiyang
 * @since 2023/11/18 15:04
 * 处理PPPOE的icmp包-ipv6
 */
public class IcmpPppoeV6Handler implements IcmpHandler {
    protected Logger log = LoggerFactory.getLogger(getClass());
    private final InterfaceService interfaceService;
    private final PacketService packetService;
    private final PingService pingService;

    public IcmpPppoeV6Handler(InterfaceService interfaceService, PacketService packetService, PingService pingService) {
        this.interfaceService = interfaceService;
        this.packetService = packetService;
        this.pingService = pingService;
    }

    @Override
    public void handlePacket(PktInPacketContext context) {
        DeviceId deviceId = context.inPacket().receivedFrom().deviceId();
        Ethernet eth = context.inPacket().parsed();
        Interface ingressInterface = context.getIngressInterface();

        IPv6 ipv6Packet = (IPv6) context.getPppoes().getPayload();
        if (ipv6Packet.getNextHeader() == IPv6.PROTOCOL_ICMP6) {
            ICMP6 icmp6Packet = (ICMP6) ipv6Packet.getPayload();
            log.debug("handlePacket,srcIp={},dstIp={},seqNum={},icmpType={}",
                    Ip6Address.valueOf(ipv6Packet.getSourceAddress()),
                    Ip6Address.valueOf(ipv6Packet.getDestinationAddress()),
                    IcmpUtil.extractICMPSequenceNumber(icmp6Packet),
                    icmp6Packet.getIcmpType()
            );
            if (icmp6Packet.getIcmpType() == ICMP6.ECHO_REPLY) {
                handleIpv6Reply(deviceId, IpAddress.valueOf(IpAddress.Version.INET6, ipv6Packet.getDestinationAddress()), IpAddress.valueOf(IpAddress.Version.INET6, ipv6Packet.getSourceAddress()));
            } else if (icmp6Packet.getIcmpType() == ICMP6.ECHO_REQUEST) {
                handleIcmpV6EchoRequest(deviceId, ipv6Packet, eth, ingressInterface);
            }
        }
    }

    private void handleIcmpV6EchoRequest(DeviceId deviceId, IPv6 ipv6Packet, Ethernet
            eth, Interface ingressInterface) {
        IpAddress srcIpAddress = Ip6Address.valueOf(ipv6Packet.getSourceAddress());
        IpAddress dstIpAddress = Ip6Address.valueOf(ipv6Packet.getDestinationAddress());

        PingTask task = new PingTask(srcIpAddress, dstIpAddress);
        pingService.updateTaskState(task, PingState.REQ_PKT_IN);

        AtomicBoolean sentFlag = new AtomicBoolean(false);

        interfaceService.getInterfacesByIp(dstIpAddress)
                .stream()
                .filter(intf -> intf.connectPoint().deviceId().equals(deviceId))
                .forEach(intf -> {
                    sendIcmpV6Response(eth, ingressInterface, ipv6Packet);
                    sentFlag.set(true);
                });
        if (!sentFlag.get()) {
            //如未回成功，输出日志
            log.error("deviceId={} ping dstIp={} fail,inPoint={}", deviceId, dstIpAddress, ingressInterface.connectPoint().toString());
        }else {
            //icmp包回复成功，更新状态
            pingService.updateTaskState(task, PingState.REPLY_OUT);
        }
    }


    /**
     * ipv6的icmp回包
     *
     * @param icmpRequest     icmpRequest
     * @param egressInterface egressInterface
     */
    private void sendIcmpV6Response(Ethernet icmpRequest, Interface egressInterface, IPv6 ipv6Packet) {
        Ethernet icmpReplyEth = buildPppoeIcmp6Reply(icmpRequest, ipv6Packet);

        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
        builder.setOutput(egressInterface.connectPoint().port());

        packetService.emit(new DefaultOutboundPacket(egressInterface.connectPoint().deviceId(), builder.build(),
                ByteBuffer.wrap(icmpReplyEth.serialize())));
    }

    private void handleIpv6Reply(DeviceId deviceId, IpAddress dstAddr, IpAddress srcAddr) {
        PingTask task = new PingTask(deviceId, dstAddr,
                srcAddr);
        pingService.updateTaskState(task, PingState.REPLY_PKT_IN);
    }


    /**
     * Builds an ICMPv6 reply using the supplied ICMPv6 request.<br>
     * <p>
     * different with @org.onlab.packet.ICMP6#buildIcmp6Reply,this method don`t set vlanId
     *
     * @param ethRequest the Ethernet packet containing the ICMPv6 ECHO request
     * @return the Ethernet packet containing the ICMPv6 ECHO reply(Without vlanId).
     */
    public static Ethernet buildPppoeIcmp6Reply(Ethernet ethRequest, IPv6 ipv6Request) {
        if (ipv6Request.getNextHeader() != IPv6.PROTOCOL_ICMP6) {
            return null;
        }

        Ethernet ethReply = new Ethernet();

        IPv6 ipv6Reply = new IPv6();

        byte[] destAddress = ipv6Request.getDestinationAddress();
        ipv6Reply.setDestinationAddress(ipv6Request.getSourceAddress());
        ipv6Reply.setSourceAddress(destAddress);
        ipv6Reply.setHopLimit((byte) 64);
        ipv6Reply.setTrafficClass(ipv6Request.getTrafficClass());
        ipv6Reply.setNextHeader(IPv6.PROTOCOL_ICMP6);

        ICMP6 icmpv6Reply = new ICMP6();
        icmpv6Reply.setPayload(ipv6Request.getPayload().getPayload());
        icmpv6Reply.setIcmpType(ICMP6.ECHO_REPLY);
        icmpv6Reply.setIcmpCode((byte) 0);
        ipv6Reply.setPayload(icmpv6Reply);

        ethReply.setEtherType(Ethernet.TYPE_IPV6);
        ethReply.setDestinationMACAddress(ethRequest.getSourceMACAddress());
        ethReply.setSourceMACAddress(ethRequest.getDestinationMACAddress());
        ethReply.setPayload(ipv6Reply);
        return ethReply;
    }
}
