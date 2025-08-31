package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.packet.PPPoES;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastFlowService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.MsgUtil;
import nnnmc.seanet.common.util.IpNetUtil;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Optional;


public class MulticastPacketProcessor implements PacketProcessor {
    private static final Logger log = LoggerFactory.getLogger(MulticastPacketProcessor.class);

    private MulticastService multicastService;
    private SeaepService seaepService;

    private MulticastPacketProcessor() {
    }

    public MulticastPacketProcessor(MulticastService multicastService, SeaepService seaepService) {
        this.multicastService = multicastService;
        this.seaepService = seaepService;
    }

    @Override
    public void process(PacketContext context) {
        if (context.isHandled()) {
            // 已经被处理过，就不再进行处理了
            log.trace("this packet isHandled");
            return;
        }
        InboundPacket pkt = context.inPacket();
        Optional<TableId> tableIdOptional = pkt.table();
        if (tableIdOptional.isEmpty()) {
            return;
        }
        Optional<IPv6> iPv6 = getIpV6(pkt, tableIdOptional.get());
        if (iPv6.isPresent()) {
            log.info(" ******************** device-id: {} ******************** ", context.inPacket().receivedFrom().deviceId());
            boolean processed = processPkt(pkt, iPv6.get());
            if (processed) {
                context.block();
            }
        }
    }

    private boolean processPkt(InboundPacket pkt, IPv6 iPv6) {
        try {
            MsgContext context = getMsgContext(pkt, iPv6);

            return process(context);
        } catch (Exception e) {
            log.error("[processPkt][err] e:{}, error at:{}", e, e.getStackTrace()[0]);
            return false;
        }
        // log.info(" ******************** end ******************** ");
    }

    private static MsgContext getMsgContext(InboundPacket pkt, IPv6 iPv6) throws DeserializationException {
        ConnectPoint ingressPort = pkt.receivedFrom();
        // 获取出deviceId
        DeviceId ingressDeviceId = ingressPort.deviceId();
        PortNumber port = ingressPort.port();

        // idp
        byte[] idpData = iPv6.getPayload().serialize();

        MulticastCtlMsg ctlMsg = MulticastCtlMsg.deserializer().deserialize(idpData, 0, idpData.length);
        if (Objects.isNull(ctlMsg) || Objects.isNull(ctlMsg.getMsgType()) || Objects.isNull(ctlMsg.getIdpHeader())) {
            log.warn("{} deserialize ctlMsg failed.", ingressDeviceId);
            return null;
        }
        ctlMsg.setDstIp(Ip6Address.valueOf(iPv6.getDestinationAddress()));
        ctlMsg.setSrcIp(Ip6Address.valueOf(iPv6.getSourceAddress()));

        MulticastNode receiveFrom = MulticastNode.getMulticastNode(port, iPv6);
        if (receiveFrom.isPort() && ctlMsg.getMsgType().isJoin()) {
            ctlMsg.setMsgType(MulticastCtlMsgType.REQUEST);
        }
        return MsgContext.createContext(ingressDeviceId, receiveFrom, ctlMsg);
    }

    private boolean process(MsgContext context) {
        if (context == null) {
            return false;
        }
        MulticastCtlMsgType msgType = context.getMsg().getMsgType();
        Optional<MulticastCtlMsgProcessor> processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msgType);
        if (processor.isEmpty()) {
            log.warn("cannot find any processor for {}", msgType);
            return false;
        }

        try {
            if (needProcessAsync(msgType)) {
                multicastService.asyncRun(() -> processor.get().process(context));
            } else {
                processor.get().process(context);
            }
        } catch (Exception e) {
            log.error("[processPkt][err] e:{}, error at:{}", e, e.getStackTrace()[0]);
        }
        return true;
    }

    private boolean needProcessAsync(MulticastCtlMsgType msgType) {
        if (Objects.isNull(msgType)) {
            return false;
        }
        switch (msgType) {
            case HEARTBEAT:
            case BANDWIDTH_QUERY:
            case BANDWIDTH_QUERY_ACK:
                return true;
            default:
                return false;
        }
    }

    private IPacket getEthPayload(Ethernet ether) {
        IPacket payload = ether.getPayload();
        if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
            return payload;
        }
        PPPoES pppoes = null;
        if (IpNetUtil.isPppoePacket(ether)) {
            byte[] pppoesData = payload.serialize();
            if (Objects.isNull(pppoesData) || pppoesData.length == 0) {
                log.warn("payload data is empty, ethType:{}", ether.getEtherType());
                return payload;
            }
            try {
                pppoes = PPPoES.deserializer().deserialize(pppoesData, 0, pppoesData.length);
            } catch (DeserializationException e) {
                log.error("deserialize pppoes error. {}", e.getMessage());
            }
        }
        if (Objects.isNull(pppoes) || Objects.isNull(pppoes.getPayload())) {
            return payload;
        }
        return pppoes.getPayload();
    }

    private Optional<IPv6> getIpV6(InboundPacket pkt, TableId tableId) {
        ConnectPoint ingressPort = pkt.receivedFrom();
        PortNumber port = ingressPort.port();
        boolean tableMatched = isTableMatched(port, tableId);
        if (!tableMatched) {
            log.debug("packetIn from table{}, ignore", tableId);
            return Optional.empty();
        }
        Ethernet ether = pkt.parsed();
        if (Objects.isNull(ether)) {
            // 没有数据包，则不进行处理
            log.error("ether payload invalid");
            return Optional.empty();
        }
        // 属于ipv6 或 pppoes 0x8864
        boolean isIpv6 = MsgUtil.isIpv6(ether.getEtherType());
        if (!isIpv6) {
            log.trace("etherType invalid:{}", ether.getEtherType());
            return Optional.empty();
        }
        IPacket ip = getEthPayload(ether);
        if (Objects.isNull(ip) || !(ip instanceof IPv6) || Objects.isNull(ip.getPayload())) {
            log.warn("ip payload invalid");
            return Optional.empty();
        }
        IPv6 ipv6 = (IPv6) ip;

        boolean idp = MsgUtil.isScmp(ipv6);
        if (!idp) {
            log.debug("ipv6 nextHeader:{}", ipv6.getNextHeader());
            return Optional.empty();
        }

        DeviceId deviceId = pkt.receivedFrom().deviceId();
        Ip6Address dstIp = Ip6Address.valueOf(ipv6.getDestinationAddress());
        boolean isLocalIp = multicastService.isLocalIp(deviceId, dstIp);
        if (!isLocalIp) {
            log.warn("this pkt dstIp invalid, deviceId:{} dstIp:{}", deviceId, dstIp);
            return Optional.empty();
        }
        return Optional.of(ipv6);
    }

    private static boolean isTableMatched(PortNumber port, TableId tableId) {
        if (tableId instanceof IndexTableId) {
            int table = ((IndexTableId) tableId).id();
            // 网关的包从45表PKTIN 正常的包是从0表PKTIN
            return table == MulticastFlowService.OFIB_STEP1_TABLE_ID || table == MulticastFlowService.TABLE_0;
        }
        return false;
    }
}
