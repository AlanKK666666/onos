package nnnmc.seanet.controller.iproute.processor.icmp;

import nnnmc.seanet.common.bean.PPPoES;
import nnnmc.seanet.common.util.IpNetUtil;
import nnnmc.seanet.controller.iproute.processor.IAppPacketProcessor;
import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;
import nnnmc.seanet.controller.iproute.service.PingService;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/11/13 21:35
 * IcmpPacketProcessor
 */
@Component(service = IAppPacketProcessor.class)
public class IcmpAppPacketProcessor implements IAppPacketProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private PacketService packetService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private HostService hostService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private PingService pingService;
    private final Map<Short, IcmpHandler> icmpHandlerMap = new HashMap<>();

    @Activate
    public void activate(ComponentContext context) {
        //注册handler
        icmpHandlerMap.put(Ethernet.TYPE_IPV4, new IcmpV4Handler(interfaceService, packetService, pingService));
        icmpHandlerMap.put(Ethernet.TYPE_IPV6, new IcmpV6Handler(interfaceService, packetService, pingService));
        //pppoe
        icmpHandlerMap.put(PPPoES.Protocol.Ipv4.getValue(), new IcmpPppoeV4Handler(interfaceService, packetService, pingService));
        icmpHandlerMap.put(PPPoES.Protocol.Ipv6.getValue(), new IcmpPppoeV6Handler(interfaceService, packetService, pingService));
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        icmpHandlerMap.remove(Ethernet.TYPE_IPV4);
        icmpHandlerMap.remove(Ethernet.TYPE_IPV6);
        //pppoe
        icmpHandlerMap.remove(PPPoES.Protocol.Ipv4.getValue());
        icmpHandlerMap.remove(PPPoES.Protocol.Ipv6.getValue());
    }

    @Override
    public boolean canProcess(PktInPacketContext context) {
        Ethernet eth = context.inPacket().parsed();
        if (IpNetUtil.isIcmpPacket(eth)) {
            return true;
        }
        if (context.getIngressInterface() == null) {
            ConnectPoint connectPoint = context.inPacket().receivedFrom();
            log.debug("ingressInterface is null.connectPoint={},packet={}", connectPoint, eth);
            return false;
        }

        if (IpNetUtil.isPppoePacket(eth)) {
            //解析并设置pppoeSession的包
            context.setPppoes(parsePppoesPacket(eth));
        }

        PPPoES pppoes = context.getPppoes();
        if (pppoes != null) {
            //pppoe的包
            if (pppoes.getProtocol() == PPPoES.Protocol.Ipv4.getValue()) {
                IPv4 ipv4Packet = (IPv4) pppoes.getPayload();
                return ipv4Packet.getProtocol() == IPv4.PROTOCOL_ICMP;
            } else if (pppoes.getProtocol() == PPPoES.Protocol.Ipv6.getValue()) {
                IPv6 ipv6Packet = (IPv6) pppoes.getPayload();
                return ipv6Packet.getNextHeader() == IPv6.PROTOCOL_ICMP6;
            }
        }
        return false;
    }

    /**
     * parsePppoesPacket
     *
     * @param eth eth
     * @return pppoe session packet
     */
    private PPPoES parsePppoesPacket(Ethernet eth) {
        try {
            IPacket payload = eth.getPayload();
            byte[] pppoesData = payload.serialize();
            return PPPoES.deserializer().deserialize(pppoesData, 0, pppoesData.length);
        } catch (DeserializationException e) {
            log.error("deserialize pppoes error. {}", e.getMessage());
        }
        return null;
    }

    @Override
    public void doProcess(PktInPacketContext context) {
        Ethernet eth = context.inPacket().parsed();
        log.debug("icmpPacketIn,eth={}", eth);
        //根据ethType执行不同的handler
        IcmpHandler icmpHandler = icmpHandlerMap.get(eth.getEtherType());
        if (icmpHandler != null) {
            icmpHandler.handlePacket(context);
        }
        if (icmpHandler == null && context.getPppoes() != null) {
            //pppoe icmp handler
            icmpHandler = icmpHandlerMap.get(context.getPppoes().getProtocol());
            if (icmpHandler != null) {
                icmpHandler.handlePacket(context);
            }
        }
    }
}
