package nnnmc.seanet.controller.iproute.processor.icmp;

import nnnmc.seanet.controller.iproute.bean.PingState;
import nnnmc.seanet.controller.iproute.bean.PingTask;
import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;
import nnnmc.seanet.controller.iproute.service.PingService;
import nnnmc.seanet.controller.iproute.util.IcmpUtil;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP;
import org.onlab.packet.IPv4;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @author puhaiyang
 * @since 2023/11/18 15:04
 * 处理PPPOE的icmp包-ipv4
 */
public class IcmpPppoeV4Handler implements IcmpHandler {
    protected Logger log = LoggerFactory.getLogger(getClass());

    private final InterfaceService interfaceService;
    private final PacketService packetService;
    private final PingService pingService;

    public IcmpPppoeV4Handler(InterfaceService interfaceService, PacketService packetService, PingService pingService) {
        this.interfaceService = interfaceService;
        this.packetService = packetService;
        this.pingService = pingService;
    }


    @Override
    public void handlePacket(PktInPacketContext context) {
        DeviceId deviceId = context.inPacket().receivedFrom().deviceId();
        Ethernet eth = context.inPacket().parsed();
        Interface ingressIntf = context.getIngressInterface();
        //get pppoe ipv4 packet
        IPv4 ipv4Packet = (IPv4) context.getPppoes().getPayload();

        if (ipv4Packet == null) {
            return;
        }
        if (ipv4Packet.getProtocol() == IPv4.PROTOCOL_ICMP) {
            ICMP icmpPacket = (ICMP) ipv4Packet.getPayload();
            log.debug("handlePacket,srcIp={},dstIp={},seqNum={},icmpType={}",
                    Ip4Address.valueOf(ipv4Packet.getSourceAddress()),
                    Ip4Address.valueOf(ipv4Packet.getDestinationAddress()),
                    IcmpUtil.extractICMPSequenceNumber(icmpPacket),
                    icmpPacket.getIcmpType()
            );
            if (icmpPacket.getIcmpType() == ICMP.TYPE_ECHO_REPLY) {
                //处理收到ipv4的reply消息
                handleIpv4Reply(deviceId, IpAddress.valueOf(ipv4Packet.getDestinationAddress()), IpAddress.valueOf(ipv4Packet.getSourceAddress()));
            } else if (icmpPacket.getIcmpType() == ICMP.TYPE_ECHO_REQUEST) {
                //处理ipv4的request消息
                handleIpv4Request(context, deviceId, ipv4Packet, eth, ingressIntf);
            }
        }
    }

    private void handleIpv4Request(PacketContext context, DeviceId deviceId, IPv4 ipv4Packet, Ethernet eth, Interface ingressInterface) {
        //dstIp
        IpAddress dstIpAddress = Ip4Address.valueOf(ipv4Packet.getDestinationAddress());
        //srcIp
        IpAddress srcIpAddress = Ip4Address.valueOf(ipv4Packet.getSourceAddress());

        PingTask task = new PingTask(srcIpAddress, dstIpAddress);
        pingService.updateTaskState(task, PingState.REQ_PKT_IN);

        AtomicBoolean hasSend = new AtomicBoolean(false);
        interfaceService.getInterfacesByIp(dstIpAddress)
                .stream()
                .filter(intf -> intf.connectPoint().deviceId().equals(deviceId))
                .forEach(intf -> {
                    hasSend.set(true);
                    sendIcmpResponse(eth, ingressInterface);
                    //上层流程终止
                    context.block();
                });
        if (!hasSend.get()) {
            //如未回成功，输出日志并告警
            log.error("srcIp={} ping dstIp={} fail,inPoint={}", srcIpAddress, dstIpAddress, ingressInterface.connectPoint().toString());
        }else {
            //icmp包回复成功，更新状态
            pingService.updateTaskState(task, PingState.REPLY_OUT);
        }
    }

    /**
     * ipv4的icmp回包
     *
     * @param icmpRequest     icmpRequest
     * @param egressInterface egressInterface
     */
    private void sendIcmpResponse(Ethernet icmpRequest, Interface egressInterface) {
        Ethernet icmpReplyEth = ICMP.buildIcmpReply(icmpRequest);

        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
        builder.setOutput(egressInterface.connectPoint().port());

        packetService.emit(new DefaultOutboundPacket(egressInterface.connectPoint().deviceId(), builder.build(),
                ByteBuffer.wrap(icmpReplyEth.serialize())));
    }


    private void handleIpv4Reply(DeviceId deviceId, IpAddress dstIp, IpAddress srcIp) {
        PingTask task = new PingTask(deviceId, dstIp, srcIp);
        pingService.updateTaskState(task, PingState.REPLY_PKT_IN);
    }
}
