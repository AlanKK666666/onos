package nnnmc.seanet.controller.routing.impl;

import java.util.Set;

import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageContext;
import org.onosproject.net.neighbour.NeighbourMessageHandler;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.PortNumber;
import org.onosproject.net.host.HostService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.controller.api.FibService;



public class InterfaceNeighbourHandler implements NeighbourMessageHandler{
	private final Logger log = LoggerFactory.getLogger(getClass());

    private final InterfaceService interfaceService;
    private final FibService fibService;

	public InterfaceNeighbourHandler(InterfaceService interfaceService,FibService fibService){
		this.interfaceService=interfaceService;
		this.fibService=fibService;
	}
	
	private boolean getHostFromHostService(HostService hostService,MacAddress mac) {
		boolean getHost = false;
		Set<Host> hosts = hostService.getHostsByMac(mac);
		
		if((hosts != null) && (!hosts.isEmpty())) {
			getHost = true;
		}
		
		return getHost;
	}
	
    @Override
    public void handleMessage(NeighbourMessageContext context, HostService hostService) {
    	IpAddress srcIpAddress = context.sender();
        IpAddress dstIpAddress = context.target();
        MacAddress srcMac = context.srcMac();

        ConnectPoint ingressPort=context.inPort();
        DeviceId ingressDevice=ingressPort.deviceId();

        int priority=FibService.FIBTABLE_BASEENTRY_PRIORITY+srcIpAddress.toIpPrefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
        
        log.info("----- ARP/NDP pktIn ----- "+" srcIpAddress = "+srcIpAddress.toString()+" dstIpAddress"+dstIpAddress.toString()+" srcMac = "+srcMac.toStringNoColon()+" ingressPort = "+ingressPort+" priority = "+priority);
        
        switch (context.type()) {
        case REQUEST:
            // Reply to requests that target our configured interface IP address on this port. Drop all other requests.
            interfaceService.getInterfacesByPort(ingressPort)
                    .stream()
                    .filter(intf -> intf.ipAddressesList()
                            .stream()
                            .anyMatch(ia -> ia.ipAddress().equals(dstIpAddress) && (!ia.ipAddress().equals(srcIpAddress)) &&
                                    (ia.subnetAddress().contains(srcIpAddress) || srcIpAddress.isLinkLocal())))
                    .forEach(intf -> {
                    	context.reply(intf.mac());	
                    	
                    	if(!getHostFromHostService(hostService, srcMac)) {
                    		// ARP/NDP packetIn : Receive an ARP or NDP request, and deliver an entry with the destination IP being the source IP
                    		fibService.submit(new ConnectPoint(ingressDevice,PortNumber.ANY), srcIpAddress.toIpPrefix(), intf, srcMac,priority,true);
                        	
                    	}

                    });

            break;
            
        case REPLY:       	
        	interfaceService.getInterfacesByPort(ingressPort)
                    .stream()
                    .filter(intf -> intf.ipAddressesList()
                            .stream()
                            .anyMatch(iip -> iip.ipAddress().equals(dstIpAddress) && (!iip.ipAddress().equals(srcIpAddress)) &&
                    		         iip.subnetAddress().contains(srcIpAddress)))
                    .forEach(intf -> {
                    	
                    	if(!getHostFromHostService(hostService,srcMac)) {
                    		// ARP/NDP packetIn : Receive an ARP or NDP reply, and deliver an entry with the destination IP being the source IP
                        	fibService.submit(new ConnectPoint(ingressDevice,PortNumber.ANY), srcIpAddress.toIpPrefix(), intf, srcMac,priority,true);
                    	}
                     });
        	
        	context.drop();
            break;
            
        default:
            break;
        }
        
    }

}
