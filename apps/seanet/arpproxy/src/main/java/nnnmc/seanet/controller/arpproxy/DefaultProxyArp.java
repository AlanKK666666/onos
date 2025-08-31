/*
 * Copyright 2016-present Open Networking Laboratory
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nnnmc.seanet.controller.arpproxy;

import org.osgi.service.component.annotations.Activate;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageActions;
import org.onosproject.net.neighbour.NeighbourMessageContext;
import org.onosproject.net.neighbour.NeighbourResolutionService;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.host.HostService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import static nnnmc.seanet.controller.arpproxy.OsgiPropertyConstants.*;
import static org.onlab.packet.Ethernet.TYPE_ARP;
import static org.onlab.packet.Ethernet.TYPE_IPV6;
import static org.onlab.packet.ICMP6.NEIGHBOR_ADVERTISEMENT;
import static org.onlab.packet.ICMP6.NEIGHBOR_SOLICITATION;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ethernet;
import org.onosproject.cfg.ComponentConfigService;
import java.util.Dictionary;
import java.util.Properties;
import static com.google.common.base.Strings.isNullOrEmpty;
import static org.onlab.util.Tools.get;

import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Modified;

/**
 * Implements proxy ARP and NDP functionality by considering the entire network
 * as a single L2 broadcast domain.
 * <p>
 * This application maintains a DefaultNeighbourMessageHandler on all edge ports
 * in the network, and the handler implements the desired proxying functionality.
 * </p>
 */
@Component(
	immediate = true, 
//	enabled = true,
	property = {
			PROXY_ARP_ENABLED + ":Boolean=" + PROXY_ARP_ENABLED_DEFAULT,
	}
)

public class DefaultProxyArp {

    private static final String APP_NAME = "org.onosproject.arpproxy";

    private final Logger log = LoggerFactory.getLogger(getClass());
    
    protected boolean enabled = PROXY_ARP_ENABLED_DEFAULT;
    

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NeighbourResolutionService neighbourResolutionService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;    
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService cfgService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    
    private ApplicationId appId;

    private DefaultNeighbourMessageHandler defaultHandler; 
    
    private NeighbourMessageActions actions;
    
    private InternalPacketProcessor packetProcessor=new InternalPacketProcessor();
    
    //注册服务
    //启动
    @Activate
    protected void activate(ComponentContext context) { 
    	appId = coreService.registerApplication(APP_NAME); //根据APP名字注册APP 
    	cfgService.registerProperties(getClass());
    	modified(context);
    	
    	actions = new DefaultNeighbourMessageActions(packetService);
        defaultHandler = new DefaultNeighbourMessageHandler(interfaceService); //实例一个对象
        
        packetService.addProcessor(packetProcessor, PacketProcessor.director(100));
        
        log.info(APP_NAME+"activate");
    }
    
    //关闭
    @Deactivate
    protected void deactivate(ComponentContext context) {
    	packetService.removeProcessor(packetProcessor);
        cfgService.unregisterProperties(getClass(), false);

        log.info(APP_NAME+"deactivate");
    }
    
    @Modified
    public void modified(ComponentContext context) {
    	 Dictionary<?, ?> properties = context != null ? context.getProperties() : new Properties();
         boolean newEnabled;
         String s = get(properties, PROXY_ARP_ENABLED);

         // if PROXY_ARP_ENABLED is null, use the default enabled; otherwise get itself.
         newEnabled = isNullOrEmpty(s) ? enabled : Boolean.parseBoolean(s.trim());
         if (newEnabled != enabled) {
        	 enabled = newEnabled;
         }
         log.info("Settings: enabled={}",enabled);
    }

    

    private void handlePacket(PacketContext context) {
        InboundPacket pkt = context.inPacket();
        Ethernet ethPkt = pkt.parsed();

        NeighbourMessageContext msgContext =
                DefaultNeighbourMessageContext.createContext(ethPkt, pkt.receivedFrom(), actions);

        if (msgContext == null) {
            return;
        }

        
        defaultHandler.handleMessage(msgContext, hostService);
        

    }
    
    private class InternalPacketProcessor implements PacketProcessor {
        @Override
        public void process(PacketContext context) {  
        	if (context.isHandled()) {
                return;
            }

            InboundPacket pkt = context.inPacket();
            Ethernet ethPkt = pkt.parsed();
            if (ethPkt == null) {
                return;
            }

            if (ethPkt.getEtherType() == TYPE_ARP) {
                // handle ARP packets
                handlePacket(context);
            } else if (ethPkt.getEtherType() == TYPE_IPV6) {
                IPv6 ipv6 = (IPv6) ethPkt.getPayload();
                if (ipv6.getNextHeader() == IPv6.PROTOCOL_ICMP6) {
                    ICMP6 icmp6 = (ICMP6) ipv6.getPayload();
                    if (icmp6.getIcmpType() == NEIGHBOR_SOLICITATION ||
                            icmp6.getIcmpType() == NEIGHBOR_ADVERTISEMENT) {
                        // handle ICMPv6 solicitations and advertisements (NDP)
                        handlePacket(context);
                    }
                }
            }
        	        
        }
    }
}
