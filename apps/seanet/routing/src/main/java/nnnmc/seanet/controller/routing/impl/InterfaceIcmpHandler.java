package nnnmc.seanet.controller.routing.impl;

import static org.onlab.packet.ICMP6.NEIGHBOR_ADVERTISEMENT;
import static org.onlab.packet.ICMP6.NEIGHBOR_SOLICITATION;

import java.nio.ByteBuffer;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageActions;
import org.onosproject.net.neighbour.NeighbourMessageContext;
import org.onosproject.net.neighbour.NeighbourMessageHandler;
import org.onosproject.net.host.HostService;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;

public class InterfaceIcmpHandler implements PacketProcessor {
	private final Logger log = LoggerFactory.getLogger(getClass());

	private final InterfaceService interfaceService;
	private final PacketService packetService;
	private final HostService hostService;
	private final NeighbourMessageHandler neighbourMessageHandler;
	private NeighbourMessageActions actions;

	public InterfaceIcmpHandler(InterfaceService interfaceService, PacketService packetService,HostService hostService,NeighbourMessageHandler neighbourMessageHandler) {
		this.interfaceService = interfaceService;
		this.packetService = packetService;
		this.hostService=hostService;
		this.neighbourMessageHandler=neighbourMessageHandler;
		actions = new DefaultNeighbourMessageActions(packetService);
	}

	@Override
	public void process(PacketContext context) {
		if (context.isHandled()) {
			return;
		}

		InboundPacket pkt = context.inPacket();
		Ethernet ether = pkt.parsed();
        ConnectPoint ingressPort=pkt.receivedFrom();
        
		if (ether == null) {
		    log.warn("{} ether is null!",ingressPort);
			return;
		}
		short vlanId = ether.getVlanID();
		
		log.debug("-------------------icmp handle : pktin ingressPort = ---------------"+ingressPort+"; vlanId = "+vlanId);
//		Interface ingressInterface=interfaceService.getInterfacesByPort(ingressPort).stream().findFirst().orElse(null);
		
		Interface ingressInterface = interfaceService.getInterfacesByPort(ingressPort).stream()
                .filter(intf -> (intf.connectPoint().deviceId().equals(ingressPort.deviceId()) && (intf.vlan().id() == vlanId)))
                .findFirst().orElse(null);
		
        if(ingressInterface==null){
        	log.warn("{} ingressInterface is null!",ingressPort);
        	return;
        } 
        
		IPacket ip = ether.getPayload();
		
		if (ether.getEtherType() == Ethernet.TYPE_IPV4) {
			IPv4 ipv4Packet = (IPv4) ip;
			if ((ipv4Packet.getProtocol() == IPv4.PROTOCOL_ICMP)
					&& (((ICMP) ipv4Packet.getPayload()).getIcmpType() == ICMP.TYPE_ECHO_REQUEST)) {
				IpAddress dstIpAddress = Ip4Address.valueOf(ipv4Packet.getDestinationAddress());
				
	            interfaceService.getInterfacesByIp(dstIpAddress)
                .stream()
                .filter(intf -> intf.connectPoint().deviceId().equals(pkt.receivedFrom().deviceId()))
                .forEach(intf -> {
                		sendIcmpResponse(ether, ingressInterface);
                		context.block();
                	});
			}
		} else if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
			IPv6 ipv6 = (IPv6) ip;
			if (ipv6.getNextHeader() == IPv6.PROTOCOL_ICMP6) {
				ICMP6 icmpv6 = (ICMP6) ipv6.getPayload();
				if (icmpv6.getIcmpType() == ICMP6.ECHO_REQUEST) {
					IpAddress dstIpAddress = Ip6Address.valueOf(ipv6.getDestinationAddress());
					
					
		            interfaceService.getInterfacesByIp(dstIpAddress)
	                .stream()
	                .filter(intf -> intf.connectPoint().deviceId().equals(pkt.receivedFrom().deviceId()))
	                .forEach(intf -> {
	                	sendIcmpv6Response(ether, ingressInterface);
	                	context.block();
	                	
	                });
				}else if (icmpv6.getIcmpType() == NEIGHBOR_SOLICITATION ||
                		icmpv6.getIcmpType() == NEIGHBOR_ADVERTISEMENT) {
                    // handle ICMPv6 solicitations and advertisements (NDP)
                	
                	log.debug("-------------------handle ICMPv6 solicitations and advertisements (NDP) : pktin ingressPort = ---------------"+pkt.receivedFrom());
                	
                    NeighbourMessageContext neighbourMessageContext =
                            DefaultNeighbourMessageContext.createContext(ether, pkt.receivedFrom(), actions);
                    
		            interfaceService.getInterfacesByIp(neighbourMessageContext.target())
	                .stream()
	                .filter(intf -> intf.connectPoint().deviceId().equals(pkt.receivedFrom().deviceId()))
	                .forEach(intf -> {
	                	if(neighbourMessageHandler!=null) {
	                		neighbourMessageHandler.handleMessage(neighbourMessageContext, hostService);
		                	//context.block();
	                	}
	                });
		            
                }
			}
		}
	
	}
	
	
	private void sendIcmpv6Response(Ethernet icmpRequest, Interface egressInterface) {
		Ethernet icmpReplyEth = ICMP6.buildIcmp6Reply(icmpRequest);

		TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
		builder.setOutput(egressInterface.connectPoint().port());

		packetService.emit(new DefaultOutboundPacket(egressInterface.connectPoint().deviceId(), builder.build(),
				ByteBuffer.wrap(icmpReplyEth.serialize())));
	}

	private void sendIcmpResponse(Ethernet icmpRequest, Interface egressInterface) {
		Ethernet icmpReplyEth = ICMP.buildIcmpReply(icmpRequest);

		TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
		builder.setOutput(egressInterface.connectPoint().port());

		packetService.emit(new DefaultOutboundPacket(egressInterface.connectPoint().deviceId(), builder.build(),
				ByteBuffer.wrap(icmpReplyEth.serialize())));
	}

}