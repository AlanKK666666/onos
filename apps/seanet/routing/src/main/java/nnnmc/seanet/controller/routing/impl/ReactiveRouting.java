package nnnmc.seanet.controller.routing.impl;

import java.util.Set;

import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.PortNumber;

import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.controller.api.FibService;


public class ReactiveRouting implements PacketProcessor {
	private final Logger log = LoggerFactory.getLogger(getClass());
	
	private final InterfaceService interfaceService;
	private final HostService hostService;
	private final FibService fibService;

	public ReactiveRouting(InterfaceService interfaceService,HostService hostService,FibService fibService){
		this.interfaceService=interfaceService;
		this.hostService=hostService;
		this.fibService=fibService;
	}
	
	
    @Override
    public void process(PacketContext context) {
        if (context.isHandled()) {
            return;
        }
        
        InboundPacket pkt = context.inPacket();
        Ethernet ether = pkt.parsed();
        ConnectPoint ingressPort=pkt.receivedFrom();
        DeviceId ingressDeviceId=ingressPort.deviceId();

        if (ether == null) {
            return;
        }     

        IPacket ip=ether.getPayload();
        IpAddress srcIpAddress = null;
        IpAddress dstIpAddress=null;
        int priority=0;

    	if (ether.getEtherType() == Ethernet.TYPE_IPV4) {
        	IPv4 ipv4Packet = (IPv4) ip;
            dstIpAddress = Ip4Address.valueOf(ipv4Packet.getDestinationAddress());  
            srcIpAddress = Ip4Address.valueOf(ipv4Packet.getSourceAddress());
		}else if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
        	IPv6 ipv6Packet = (IPv6) ip;
            dstIpAddress = Ip6Address.valueOf(ipv6Packet.getDestinationAddress());
            srcIpAddress = Ip4Address.valueOf(ipv6Packet.getSourceAddress());
        }else {
        	//drop none ip
        	context.block();
        	return;
        }

        //handle forward 
        {
        	Interface egressInterface = null;
        	Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(ingressDeviceId);

        	for(Interface intf: intfs) {
        		for(InterfaceIpAddress intfIp : intf.ipAddressesList()) {
        			//加最长前缀匹配排序，选前缀最长的TODO
        			if(intfIp.subnetAddress().contains(dstIpAddress)) {
        				egressInterface = intf;
        			}
        		}
        	}
        
            if(egressInterface!=null){

        		//避免其他主机配置seanet交换机接口intf上的Ip地址，然后触发转发表项
        		Interface nextHopInterfaceOfPofDevice = interfaceService.getInterfacesByIp(dstIpAddress).stream().findFirst().orElse(null);
        		log.debug("---handle forward---"+"ingressDevice = "+ingressDeviceId+" dstIpAddress = "+dstIpAddress+" srcIpAddress = "+srcIpAddress+" egressInterface = "+egressInterface+" nextHopInterfaceOfPofDevice = "+nextHopInterfaceOfPofDevice+"\n");

            		//other SW not POF
            		Host host=hostService.getHostsByIp(dstIpAddress).stream().findFirst().orElse(null);
            		if (host==null || host.mac() ==null) {
            			hostService.startMonitoringIp(dstIpAddress);
                    } else {
                    	priority=FibService.FIBTABLE_BASEENTRY_PRIORITY+dstIpAddress.toIpPrefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
                		fibService.submit(new ConnectPoint(ingressDeviceId,PortNumber.ANY), dstIpAddress.toIpPrefix(), egressInterface, host.mac(),priority,true);
                    }        		
            	
            }
        }     
         
    }

}
