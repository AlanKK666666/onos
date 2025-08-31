package nnnmc.seanet.resolving.processor;

import nnnmc.seanet.resolving.bean.ResolvingRes;
import nnnmc.seanet.resolving.processor.strategy.ResProcessContext;
import nnnmc.seanet.resolving.util.AppConfig;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.UDP;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * @author puhaiyang
 * @since 2022/12/5 13:47
 * 用于处理解析系统系统的数据包
 */
public class ResolvingProcessor implements PacketProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private static final int UDP_TABLE_ID_DEFAULT = 11;


    @Override
    public void process(PacketContext context) {
        if (context.isHandled()) {
            //已经被处理过，就不再进行处理了
            return;
        }
        InboundPacket pkt = context.inPacket();
        Optional<TableId> tableIdOptional = pkt.table();
        if (tableIdOptional.isPresent() && canProcess(pkt, tableIdOptional.get())) {
            processPkt(pkt);
        }
    }

    private void processPkt(InboundPacket pkt) {
        try {
            ConnectPoint ingressPort = pkt.receivedFrom();
            //获取出deviceId
            DeviceId ingressDeviceId = ingressPort.deviceId();
            //二层
            Ethernet ether = pkt.parsed();
            //三层
            IPacket ip = ether.getPayload();
            //UDP
            UDP udpPayload = (UDP) ip.getPayload();

            log.debug("debug [processPkt] srcPort:{} dstPort:{} udp:{}", udpPayload.getSourcePort(), udpPayload.getDestinationPort(), udpPayload.getPayload().serialize());

            byte[] udpPayloadData = udpPayload.getPayload().serialize();
            ResolvingRes resolvingRes = ResolvingRes.deserializer().deserialize(udpPayloadData, 0, udpPayloadData.length);
            //进行处理
            ResProcessContext resProcessContext = new ResProcessContext();
            resProcessContext.process(ingressDeviceId, resolvingRes);
        } catch (Exception e) {
            log.error("[processPkt][err] e:", e);
        }
    }

    /**
     * 是否能进行处理<br>
     * 判断逻辑：属于udp表，并且源与目标端口匹配
     *
     * @param pkt     pkt
     * @param tableId tableId
     */
    private static boolean canProcess(InboundPacket pkt, TableId tableId) {
        //表从udp表进行发送的
        boolean talbeMatched = tableId instanceof IndexTableId && ((IndexTableId) tableId).id() == UDP_TABLE_ID_DEFAULT;
        if (!talbeMatched) {
            return false;
        }
        Ethernet ether = pkt.parsed();
        if (ether == null) {
            //没有数据包，则不进行处理
            return false;
        }
        //属于ipv6
        boolean isIpv6 = ether.getEtherType() == Ethernet.TYPE_IPV6;
        if (!isIpv6) {
            return false;
        }
        //端口匹配
        UDP udpPayload = (UDP) (ether.getPayload()).getPayload();
        return AppConfig.resolvingServerPort == udpPayload.getSourcePort() && AppConfig.resolvingClientPort == udpPayload.getDestinationPort();
    }
}
