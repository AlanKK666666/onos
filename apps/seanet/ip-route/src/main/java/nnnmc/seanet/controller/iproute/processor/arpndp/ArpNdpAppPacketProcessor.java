package nnnmc.seanet.controller.iproute.processor.arpndp;

import nnnmc.seanet.common.util.IpNetUtil;
import nnnmc.seanet.controller.iproute.actions.ArpNdpActions;
import nnnmc.seanet.controller.iproute.processor.IAppPacketProcessor;
import nnnmc.seanet.controller.iproute.processor.PktInPacketContext;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.ndp.NeighborAdvertisement;
import org.onlab.packet.ndp.NeighborDiscoveryOptions;
import org.onlab.packet.ndp.NeighborSolicitation;
import org.onlab.packet.ndp.RouterAdvertisement;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageContext;
import org.onosproject.net.neighbour.NeighbourMessageHandler;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.onlab.packet.Ethernet.TYPE_IPV6;

/**
 * @author puhaiyang
 * @since 2023/11/13 21:35
 * ArpNdpPacketProcessor
 */
@Component(service = IAppPacketProcessor.class)
public class ArpNdpAppPacketProcessor implements IAppPacketProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;

    private NeighbourMessageHandler neighbourMessageHandler;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ArpNdpActions arpNdpActions;
    public final int RA_OPTIONS_BUFFER_SIZE = 500;


    @Activate
    public void activate(ComponentContext context) {
        neighbourMessageHandler = new InterfaceNeighbourHandler(interfaceService, routeService);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        neighbourMessageHandler = null;
    }

    @Override
    public boolean canProcess(PktInPacketContext context) {
        Ethernet eth = context.inPacket().parsed();

        if (context.getIngressInterface() == null) {
            ConnectPoint connectPoint = context.inPacket().receivedFrom();
            log.debug("ingressInterface is null.connectPoint={},packet={}", connectPoint, eth.toString());
            return false;
        }
        //ndp属于icmpV6的包
        if (IpNetUtil.isIcmpPacket(eth) && eth.getEtherType() == Ethernet.TYPE_IPV6) {
            IPv6 ipv6Packet = (IPv6) eth.getPayload();
            ICMP6 icmp6Packet = (ICMP6) ipv6Packet.getPayload();
            //处理ns,na,rs的包
            return icmp6Packet.getIcmpType() == ICMP6.NEIGHBOR_SOLICITATION
                    || icmp6Packet.getIcmpType() == ICMP6.NEIGHBOR_ADVERTISEMENT
                    || icmp6Packet.getIcmpType() == ICMP6.ROUTER_SOLICITATION;
        }
        //arp
        return eth.getEtherType() == Ethernet.TYPE_ARP;
    }

    @Override
    public void doProcess(PktInPacketContext context) {
        DeviceId deviceId = context.inPacket().receivedFrom().deviceId();
        Ethernet eth = context.inPacket().parsed();
        Interface ingressInterface = context.getIngressInterface();

        if (eth.getEtherType() == Ethernet.TYPE_ARP) {
            arpProcess(context, deviceId, eth, ingressInterface);

            ARP arp = (ARP) eth.getPayload();
            IpAddress sender = Ip4Address.valueOf(arp.getSenderProtocolAddress());
            systemService.updateGatewayState(deviceId, sender, 0);
        } else if (eth.getEtherType() == TYPE_IPV6) {
            ndpProcess(context, deviceId, eth, ingressInterface);

            IPv6 ipv6Packet = (IPv6) eth.getPayload();
            Ip6Address ip6Address = Ip6Address.valueOf(ipv6Packet.getSourceAddress());
            systemService.updateGatewayState(deviceId, ip6Address, 0);
        }
    }

    private void arpProcess(PacketContext context, DeviceId deviceId, Ethernet eth, Interface ingressInterface) {
        handleArpNdpRequest(context, deviceId, eth, ingressInterface);
    }

    private void ndpProcess(PacketContext context, DeviceId deviceId, Ethernet eth, Interface ingressInterface) {
        IPv6 ipv6Packet = (IPv6) eth.getPayload();
        ICMP6 icmp6Packet = (ICMP6) ipv6Packet.getPayload();
        if (icmp6Packet.getIcmpType() == ICMP6.NEIGHBOR_SOLICITATION || icmp6Packet.getIcmpType() == ICMP6.NEIGHBOR_ADVERTISEMENT) {
            handleArpNdpRequest(context, deviceId, eth, ingressInterface);
        } else if (icmp6Packet.getIcmpType() == ICMP6.ROUTER_SOLICITATION) {
            handleIcmpv6Rs(deviceId, ipv6Packet, icmp6Packet, eth, ingressInterface);
        }
        if (icmp6Packet.getIcmpType() == ICMP6.NEIGHBOR_SOLICITATION) {
            //TODO is this redundant code,arpNdpActions do same actions
            handleIcmpv6Ns(deviceId, ipv6Packet, icmp6Packet, eth, ingressInterface);
        }
    }

    private boolean handleIcmpv6Ns(DeviceId deviceId, IPv6 ipv6Packet, ICMP6 icmp6Packet, Ethernet rsvEther, Interface ingressInterface) {
        ConnectPoint connectPoint = ingressInterface.connectPoint();
        log.debug("-------------------handle ICMPv6 router NEIGHBOR_SOLICITATION : pktin ingressPort = ---------------{}", connectPoint);

        Optional<Interface> interfaceOptional = interfaceService.getInterfacesByPort(connectPoint).stream().findFirst();
        if (!interfaceOptional.isPresent()) {
            log.error("Unable to retrieve point {} interface config. Terminating RA transmission.", connectPoint);
            return false;
        }
        MacAddress macAddress = interfaceOptional.get().mac();
        byte[] localIpAdressBytes = IPv6.getLinkLocalAddress(macAddress.toBytes());
        IpAddress localIPAdress = IpAddress.valueOf(IpAddress.Version.INET6, localIpAdressBytes);

        byte[] localLinkMcastIPBytes = IpNetUtil.getMulticastIp(localIpAdressBytes);
        IpAddress localLinkMcastIP = IpAddress.valueOf(IpAddress.Version.INET6, localLinkMcastIPBytes);

        ICMP6 rsvIcmpv6 = (ICMP6) ipv6Packet.getPayload();
        NeighborSolicitation nsol = (NeighborSolicitation) rsvIcmpv6.getPayload();
        IpAddress target = Ip6Address.valueOf(nsol.getTargetAddress());
        IpAddress dstIp = Ip6Address.valueOf(ipv6Packet.getDestinationAddress());
        log.debug("processIcmpv6Ns, localIPAdress={}, target={}, dstIp={}", localIPAdress, target, dstIp);
        if (localIPAdress.equals(target) && (localIPAdress.equals(dstIp) || localLinkMcastIP.equals(dstIp))) {
            log.debug("reply this ns with na");
            // IpAddress localIpAdress = IpAddress.valueOf(IpAddress.Version.INET6, localIpAdressBytes);

            // Ethernet ethernet = NeighborAdvertisement.buildNdpAdv(localIpAdress.getIp6Address(), macAddress, rsvEther);
            Ethernet eth = new Ethernet();
            eth.setDestinationMACAddress(rsvEther.getSourceMAC());
            eth.setSourceMACAddress(macAddress);
            eth.setEtherType(Ethernet.TYPE_IPV6);
            eth.setVlanID(rsvEther.getVlanID());

            IPv6 ipv6 = new IPv6();
            ipv6.setSourceAddress(localIPAdress.getIp6Address().toOctets());
            ipv6.setDestinationAddress(ipv6Packet.getSourceAddress());
            ipv6.setHopLimit((byte) 0xff);
            ipv6.setNextHeader(IPv6.PROTOCOL_ICMP6);

            ICMP6 icmp6 = new ICMP6();
            icmp6.setIcmpType(ICMP6.NEIGHBOR_ADVERTISEMENT);
            icmp6.setIcmpCode((byte) 0x0);

            NeighborAdvertisement nadv = new NeighborAdvertisement();
            nadv.setTargetAddress(localIPAdress.getIp6Address().toOctets());
            nadv.setRouterFlag((byte) 0x1);
            nadv.setSolicitedFlag((byte) 0x1);
            nadv.setOverrideFlag((byte) 0x0);
            // nadv.addOption(NeighborDiscoveryOptions.TYPE_TARGET_LL_ADDRESS, macAddress.toBytes());

            icmp6.setPayload(nadv);
            ipv6.setPayload(icmp6);
            eth.setPayload(ipv6);

            // Flush out PACKET_OUT.
            ByteBuffer stream = ByteBuffer.wrap(eth.serialize());
            TrafficTreatment treatment = DefaultTrafficTreatment.builder().setOutput(connectPoint.port()).build();
            OutboundPacket packet = new DefaultOutboundPacket(connectPoint.deviceId(), treatment, stream);
            packetService.emit(packet);
            log.debug("Transmitted NeighborAdvertisement on {}", connectPoint);
        } else {
            log.debug("replyNa,failed,localIpAddr={}, target={}, dstIp={},localLinkMcastIP={}", localIPAdress, target, dstIp, localLinkMcastIP);
        }
        return false;
    }

    private boolean handleIcmpv6Rs(DeviceId deviceId, IPv6 ipv6Packet, ICMP6 icmp6Packet, Ethernet eth, Interface
            ingressInterface) {
        ConnectPoint connectPoint = ingressInterface.connectPoint();
        //处理ICMPv6 ROUTER_SOLICITATION，回应单播RA
        log.debug("-------------------handle ICMPv6 router solicitations(NDP) : pktin ingressPort = ---------------{}", connectPoint);
        // Router Advertisement header filling. Please refer RFC-2461.
        RouterAdvertisement ra = new RouterAdvertisement();
        ra.setCurrentHopLimit((byte) 64);
        ra.setMFlag((byte) 0x01);
        ra.setOFlag((byte) 0x01);
        ra.setRouterLifetime((short) 1800);
        ra.setReachableTime(0);
        ra.setRetransmitTimer(0);

        Optional<Interface> interfaceOptional = interfaceService.getInterfacesByPort(connectPoint).stream().findFirst();
        if (!interfaceOptional.isPresent()) {
            log.error("Unable to retrieve point {} interface config. Terminating RA transmission.", connectPoint);
            return false;
        }

        // Option : Source link-layer address.
        byte[] optionBuffer = new byte[RA_OPTIONS_BUFFER_SIZE];
        ByteBuffer option = ByteBuffer.wrap(optionBuffer);
        MacAddress macAddress = interfaceOptional.get().mac();
        option.put(macAddress.toBytes());
        ra.addOption(NeighborDiscoveryOptions.TYPE_SOURCE_LL_ADDRESS,
                Arrays.copyOfRange(option.array(), 0, option.position()));

        // Option : MTU.
        option.rewind();
        option.putShort((short) 0);
        option.putInt(1500);
        ra.addOption(NeighborDiscoveryOptions.TYPE_MTU,
                Arrays.copyOfRange(option.array(), 0, option.position()));

        // Option : Prefix information.
        option.rewind();
        List<InterfaceIpAddress> ipList = interfaceOptional.get().ipAddressesList();
        for (InterfaceIpAddress item : ipList) {
            if (item.ipAddress().isIp6()) {
                option.put((byte) item.subnetAddress().prefixLength());
                option.put((byte) 0xc0);
                option.putInt(0xffffffff);
                option.putInt(0xffffffff);
                option.putInt(0x00000000);
                option.put(IpAddress.makeMaskedAddress(item.ipAddress(),
                        item.subnetAddress().prefixLength()).toOctets());
                ra.addOption(NeighborDiscoveryOptions.TYPE_PREFIX_INFORMATION,
                        Arrays.copyOfRange(option.array(), 0, option.position()));
                break;
            }
        }

        ICMP6 icmpv6 = new ICMP6();
        icmpv6.setIcmpType(ICMP6.ROUTER_ADVERTISEMENT);
        icmpv6.setIcmpCode((byte) 0);
        icmpv6.setPayload(ra);

        IPv6 ipv6 = new IPv6();
        ipv6.setDestinationAddress(ipv6Packet.getSourceAddress());
        ipv6.setSourceAddress(IPv6.getLinkLocalAddress(macAddress.toBytes()));
        ipv6.setNextHeader(IPv6.PROTOCOL_ICMP6);
        ipv6.setHopLimit((byte) 0xff);
        ipv6.setTrafficClass((byte) 0x00);
        ipv6.setPayload(icmpv6);

        // Ethernet header filling.
        Ethernet ethernet = new Ethernet();
        ethernet.setDestinationMACAddress(eth.getSourceMACAddress());
        ethernet.setSourceMACAddress(macAddress.toBytes());
        ethernet.setEtherType(Ethernet.TYPE_IPV6);
        ethernet.setVlanID(eth.getVlanID());
        ethernet.setPayload(ipv6);
        ethernet.setPad(false);

        // Flush out PACKET_OUT.
        ByteBuffer stream = ByteBuffer.wrap(ethernet.serialize());
        TrafficTreatment treatment = DefaultTrafficTreatment.builder().setOutput(connectPoint.port()).build();
        OutboundPacket packet = new DefaultOutboundPacket(connectPoint.deviceId(), treatment, stream);
        packetService.emit(packet);
        log.debug("Transmitted Unsolicited Router Advertisement on {}", connectPoint);
        return false;
    }

    private void handleArpNdpRequest(PacketContext context, DeviceId deviceId, Ethernet ether, Interface ingressInterface) {
        ConnectPoint ingressPort = ingressInterface.connectPoint();
        // handle ICMPv6 solicitations and advertisements (NDP)
        NeighbourMessageContext neighbourMessageContext = DefaultNeighbourMessageContext.createContext(ether, ingressPort, arpNdpActions);
        if (neighbourMessageContext == null) {
            log.error("create neighbourMessageContext fail,ingressPort={}", ingressPort);
            return;
        }
        //处理ndp包
        interfaceService.getInterfacesByIp(neighbourMessageContext.target())
                .stream()
                .filter(intf -> intf.connectPoint().deviceId().equals(deviceId))
                .forEach(intf -> {
                    if (neighbourMessageHandler != null) {
                        neighbourMessageHandler.handleMessage(neighbourMessageContext, hostService);
                        log.debug("handleArpNdpRequest,did={} ether={}", deviceId, ether);
                        context.block();
                    }
                });
    }

}
