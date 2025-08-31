package nnnmc.p4.controller.routing;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Sets;

import nnnmc.p4.controller.api.FibService;
import nnnmc.p4.controller.api.RibEntry;
import nnnmc.p4.controller.api.RibEvent;
import nnnmc.p4.controller.api.RibListener;
import nnnmc.p4.controller.api.RibService;
import nnnmc.p4.controller.api.StartMonitoringIpTimerTask;
import nnnmc.p4.controller.routing.impl.InterfaceIcmpHandler;
import nnnmc.p4.controller.routing.impl.InterfaceNeighbourHandler;
import nnnmc.p4.controller.routing.impl.ReactiveRouting;
import org.onosproject.net.edge.EdgePortService;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.HostEvent;
import org.onosproject.net.host.HostListener;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageHandler;
import org.onosproject.net.neighbour.NeighbourResolutionService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.PortNumber;
import org.onosproject.net.config.NetworkConfigRegistry;
import org.onosproject.net.config.NetworkConfigService;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onlab.packet.ndp.NeighborAdvertisement;
import org.onlab.packet.ndp.NeighborDiscoveryOptions;
import org.onlab.packet.ndp.RouterAdvertisement;
import org.onlab.util.Tools;
import org.onlab.packet.ndp.NeighborSolicitation;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collection;
import java.util.Dictionary;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TimerTask;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static nnnmc.p4.controller.routing.OsgiPropertyConstants.*;
import static org.onlab.util.Tools.groupedThreads;
import static com.google.common.base.Strings.isNullOrEmpty;

import nnnmc.p4.controller.util.CheckDevice;

@Component(immediate = true, 
property = { 
	executionInterval + ":Integer=" + EXECUTION_INTERVAL_DEFAULT_VALUE,
	RESPOND_RS + ":Boolean=" + RESPOND_RS_DAFAULT,
})
public class App {
	private final Logger log = LoggerFactory.getLogger(getClass());
    
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;
	
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
	
	@Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
	
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected EdgePortService edgeService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NeighbourResolutionService neighbourService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigService netcfgService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigRegistry netcfgRegistry;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FibService fibService;
    
    // private static final Set<Integer> TABLE_ID_SET = Sets.newHashSet(0, 4, 6, 11, 60, 61);
    
    private NodeId local;
	protected ApplicationId appId;
	private ExecutorService executor;
	private ScheduledExecutorService scheduledExecutor;
	private ScheduledExecutorService sendRAExecutor;
	
	protected int executionInterval = EXECUTION_INTERVAL_DEFAULT_VALUE;
	
	/** If false, respond router solicitation is disabled. */
	protected boolean respondRs = RESPOND_RS_DAFAULT;
	
	public static final int RA_OPTIONS_BUFFER_SIZE = 500;
	
	public static final long SEND_RA_INTERVAL = 10*60*1000L;
	
	//rib entry
    private CopyOnWriteArraySet<DeviceId> processedDeviceIdSet = new CopyOnWriteArraySet<DeviceId>();
    public synchronized void alreadyProcessedSetAdd(DeviceId deviceId) {
    	processedDeviceIdSet.add(deviceId);
    }
    
    public synchronized void setDefaultStatusByDeviceId(DeviceId deviceId) {
    	if(!processedDeviceIdSet.isEmpty() && processedDeviceIdSet.contains(deviceId)) {
    		processedDeviceIdSet.remove(deviceId);
    	}
    }
    
	public synchronized boolean getProcessStatusByDeviceId(DeviceId deviceId) {
		boolean processed = false;
    	if(!processedDeviceIdSet.isEmpty() && processedDeviceIdSet.contains(deviceId)) {
    		processed = true;
    	}
    	return processed;
    }
	
	private InternalDeviceListener deviceListener = new InternalDeviceListener();
	private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
	private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();

    private InternalHostListener hostListener = new InternalHostListener();
    private InternalRibListener ribListener = new InternalRibListener();
	private InternalPacketProcessor processor = new InternalPacketProcessor();
	private PacketProcessor rsProcessor = new InternalRsPacketProcessor();


	
	private class InternalPacketProcessor implements PacketProcessor {
        @Override
        public void process(PacketContext context) {  
        	InboundPacket pkt = context.inPacket();
        	
        	//只处理本业务对应的流表packetIn上来的包
        	Optional<TableId> tableIdOptional = pkt.table();
			if (tableIdOptional.isPresent()) {
				TableId tableId = tableIdOptional.get();
				if (tableId instanceof IndexTableId) {
					IndexTableId indextableId = (IndexTableId) tableId;
					int tid = indextableId.id().intValue();
					// log.info("--------------------packetIn process: packet from table={}.", tid);
					// if (!TABLE_ID_SET.contains(tid)) {
					// 	log.debug("packetIn process: packet from table={}, no need to handle.", tid);
					// 	return;
					// }
				}
			}
        	
    		Ethernet ether = pkt.parsed();
    		ConnectPoint ingressPort=pkt.receivedFrom();
            short vlanId = ether.getVlanID();
            
            DeviceId deviceId = ingressPort.deviceId();
			if(!CheckDevice.checkP4(deviceId)){
				return;
			}
        	
 
    		log.info("+++++++++ pktin ingressPort = +++++++++"+pkt.receivedFrom()+"----ether ethType= "+ether.getEtherType()+"----ether sourceMAC= "
    		+ether.getSourceMAC().toString()+"----ether destinationMAC= "+ether.getDestinationMAC().toString()+"----"+ether.toString());
        	
            IPacket ip=ether.getPayload();
    		Interface ingressInterface=null;
    		
    		IpAddress srcIpAddress = null;
    		IPv4 ipv4Packet = null;
    		IPv6 ipv6Packet = null;
	
			if (ether.getEtherType() == Ethernet.TYPE_IPV4) {
				
            	ipv4Packet = (IPv4) ip;
                srcIpAddress = Ip4Address.valueOf(ipv4Packet.getSourceAddress());
    		}else if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
				
            	ipv6Packet = (IPv6) ip;
                srcIpAddress = Ip6Address.valueOf(ipv6Packet.getSourceAddress());
            }else{
				
            	context.block();
            	return;
            }
			
    		
            // if(ingressPort.toString().contains("ANY")) {
            // 	//AE TO FE
            // 	ingressInterface=interfaceService.getInterfacesByIp(srcIpAddress).stream().findFirst().orElse(null);
            // }else {
            	ingressInterface=interfaceService.getInterfacesByPort(ingressPort).stream().findFirst().orElse(null);
            // }
            
            if(ingressInterface==null){
            	log.error("{} ingressInterface is null!",ingressPort);
            	return;
            }
            
			//交换机pkin上来的包都是不带vlan的，pkout或者下发表项时按照intf的vlan取值，包vlan和接口vlan的校验在table0中做，控制器不再校验
            if(vlanId != ingressInterface.vlan().id()) {
            	log.error("{} vlanId does not match {}!",vlanId,ingressInterface.vlan().id());
            	return;
            }

            //判断是icmp包再执行icmpHandler
            if (ipv4Packet != null) {
            	if(ipv4Packet.getProtocol()==IPv4.PROTOCOL_ICMP) {			
            		interfaceIcmpHandler.process(context);
            	}
    		}else if (ipv6Packet != null) {
    			if(ipv6Packet.getNextHeader()==IPv6.PROTOCOL_ICMP6) {				
    				interfaceIcmpHandler.process(context);
    			}
            }
            reactiveRouting.process(context);            
        }
    }
	
	
	private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        executionInterval = Tools.getIntegerProperty(properties, "executionInterval",EXECUTION_INTERVAL_DEFAULT_VALUE);
		
		String respondRsString = Tools.get(properties, RESPOND_RS);
        respondRs = isNullOrEmpty(respondRsString) || Boolean.parseBoolean(respondRsString.trim());
    }
	
	
    @Modified
    public void modified(ComponentContext context) {
    	readComponentConfiguration(context);
    }

    
    private NeighbourMessageHandler interfaceNeighbourHandler;
    private PacketProcessor reactiveRouting; 
    private PacketProcessor interfaceIcmpHandler;
    private StartMonitoringIpTimerTask startMonitoringIpTimerTask;
	
	private void installRouteTable(Host host) {
		DeviceId deviceId = host.location().deviceId();
		int priority = 0;

		Set<IpAddress> ipAddresses = host.ipAddresses();
		for (IpAddress ip : ipAddresses) {
			//同一个ip地址的主机更改mac则需要删除之前的该ip对应的转发表项
			fibService.withdrawByIpPrefix(deviceId, ip.toIpPrefix(),true);
			
			//rib:如果新加入的主机的Ip地址在路由表的下一条中，则重新下发对应的转发表项
			Collection<RibEntry> ribEntries = ribService.getRouteTableList(deviceId);
			for(RibEntry ribEntry : ribEntries) {
				if(ribEntry.nextHop() != null) {
					if(ip.equals(ribEntry.nextHop())) {
						//这里包括nexthop为ipv6的本地链路地址的情况
						priority = FibService.PRIORITY_OFFSET+ribEntry.prefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
						
						//匹配默认路由对应的表项进行转发的数据包
						if((ribEntry.prefix().isIp4()&&ribEntry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV4)) || 
		            			(ribEntry.prefix().isIp6()&&ribEntry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV6))){
		            		
		            		Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(ribEntry.deviceId());
		            		for(Interface intf : intfs) {
		            			fibService.submit(intf.connectPoint(),ribEntry.prefix(), host.location(), host.mac(),priority,false);
		            		}
		            		
		            	}else {
		            		fibService.submit(new ConnectPoint(deviceId, PortNumber.ANY),ribEntry.prefix(), host.location(), host.mac(),priority,false);
					
		            	}
						
					}
				}
			}
			
			//host:只下发与该台p4交换机上host.location()所在的intf在同一子网的或者是链路地址的主机路由
			Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
			for (Interface intf : intfs) {
				if(host.location().equals(intf.connectPoint())) {
					List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
					if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
						//应避免情况：其他主机配置本台p4交换机接口intf上的Ip地址，然后触发转发表项 
						if (intfIpAddresses.stream().anyMatch(ia -> ia.subnetAddress().contains(ip) && (!ia.ipAddress().equals(ip))) || ip.isLinkLocal()) {
							priority = FibService.PRIORITY_OFFSET + ip.toIpPrefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
							//ae发的包特殊处理：当收到vlan/qinq的包调用submit函数，下发转发表项时，同时下发不带vlan的对应表项
							fibService.submit(new ConnectPoint(deviceId, PortNumber.ANY), ip.toIpPrefix(), host.location(), host.mac(), priority, true);
						}
					}
				}
			}

		}
	}
	
        
    private void uninstallRouteTable(Host host){ 
    	
    	try {
        	Set<IpAddress> ipAddresses = host.ipAddresses();
        	for(IpAddress ip : ipAddresses) {
        		//包括ipv6的本地链路地址
        		fibService.withdrawByIpPrefix(host.location().deviceId(), ip.toIpPrefix(), false);
			}
    		
    	}catch(Exception e) {
    		log.error(e.getMessage(),e);
    	}
    	
    }

    
     private void installRouteTable(RibEntry entry){
    	
    	int priority = FibService.PRIORITY_OFFSET+entry.prefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
    	Interface egressInterface=null;
    	
    	if(entry.nextHop() == null) {
    		egressInterface=interfaceService.getInterfaces()
            		.stream()
            		.filter(intf -> intf.connectPoint().deviceId().equals(entry.deviceId())&&(intf.ipAddressesList()
                            .stream()
                            .anyMatch(intfIp -> intfIp.subnetAddress().contains(entry.prefix()))))
                    .findFirst().orElse(null);
    		
    		if(egressInterface == null) {
    			log.error("installRouteTable: egressInterface == null!!!!");
    			return;
    		}
    		
            fibService.submit(new ConnectPoint(entry.deviceId(),PortNumber.ANY),entry.prefix(), egressInterface.connectPoint(), null,priority,false);

    	}else{
		
			//other sw
    		Host otherSW=hostService.getHostsByIp(entry.nextHop()).stream().findFirst().orElse(null);
    		//默认每隔300s 轮询一次，发送arp或ndp请求
			TimerTask startMonitoringIpTask = startMonitoringIpTimerTask.new Task(entry.deviceId(),entry.nextHop());
			scheduledExecutor.scheduleAtFixedRate(startMonitoringIpTask, 0, executionInterval, TimeUnit.SECONDS);
			
			//drop
        	fibService.submit(new ConnectPoint(entry.deviceId(),PortNumber.ANY),entry.prefix(), null, null,priority,false);
        	
    		if ((otherSW!=null) && (otherSW.mac()!=null)) {
    
            	if((entry.prefix().isIp4()&&entry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV4)) || 
            			(entry.prefix().isIp6()&&entry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV6))){
            		
            		Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(entry.deviceId());
            		for(Interface intf : intfs) {
            			fibService.submit(intf.connectPoint(),entry.prefix(),otherSW.location(), otherSW.mac(),priority,false);
            		}
            	}else {
            		fibService.submit(new ConnectPoint(entry.deviceId(),PortNumber.ANY), entry.prefix(),otherSW.location(), otherSW.mac(),priority,false);
                	
            	}
            	
            }
    	}
    	
    }
    
    private void uninstallRouteTable(RibEntry entry){
    	if(entry != null) {
    		fibService.withdrawByIpPrefix(entry.deviceId(), entry.prefix(),false);
    	}
    }

    
    private void installRouteTable(DeviceId deviceId){
    	ribService.getRouteTableList(deviceId).stream().forEach(entry -> installRouteTable(entry));
    }
    
    
    private void installRouteTable(Interface intf){
    	DeviceId deviceId = intf.connectPoint().deviceId();
    	
    	if((intf != null) && (!intf.ipAddressesList().isEmpty())) {
			
            neighbourService.registerNeighbourHandler(intf, interfaceNeighbourHandler, appId);
            
            //self
            installRouteTable(deviceId);
        }
    }
    
    
    private void uninstallRouteTable(Interface intf){
    	DeviceId deviceId = intf.connectPoint().deviceId();
    	
    	if((intf != null) && (!intf.ipAddressesList().isEmpty())) {
    		neighbourService.unregisterNeighbourHandler(intf, interfaceNeighbourHandler, appId);
            
        	for(InterfaceIpAddress addr:intf.ipAddressesList()) {
        		IpAddress ip = addr.ipAddress();
        		
        		//删除lpm表中的表项
        		for(RibEntry entry : ribService.getRouteTableList(deviceId)) {
        			if(deviceId.equals(entry.deviceId())&&((entry.prefix().contains(ip)) || (entry.nextHop()!=null && entry.nextHop().equals(ip)))) {
        				uninstallRouteTable(entry);
        			}
        		}
        		
        	}

			//根据与intf连接的host删除host表中的表项
			Set<Host> hosts = hostService.getConnectedHosts(intf.connectPoint());
			
			for(Host host : hosts){
				
    			if(host.vlan().id().shortValue() !=intf.vlan().id().shortValue()) {
    				log.info("host.vlan().id():{} != intf.vlan().id().shortValue():{}",host.vlan().id().shortValue(),intf.vlan().id().shortValue());
    				return;
    			}
    			
    			if(host.ipAddresses().isEmpty()) {
    				log.info("host.ipAddresses().isEmpty().");
    				return;
    			}
    			
    			for(IpAddress hostIpAddress : host.ipAddresses()) {
    				int priority=FibService.PRIORITY_OFFSET+hostIpAddress.toIpPrefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
    				// submit(new ConnectPoint(deviceId,PortNumber.ANY), hostIpAddress.toIpPrefix(), host.location(), host.mac(),priority);
                	// log.info("@@@@@@@@@@@@@@@@@@ hostIpAddress:{}@@@@@@@@@@@@@@",hostIpAddress.toIpPrefix().toString());
					fibService.withdrawByIpPrefix(deviceId, hostIpAddress.toIpPrefix(),true);
    			}
			}
    	}
    }
        

    
    @Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.p4Routing");
		local = clusterService.getLocalNode().id();
		
		componentConfigService.registerProperties(getClass());
		modified(context);
		
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/p4/p4Routing", "build-%d", log));
		scheduledExecutor = Executors.newScheduledThreadPool(1);
				
		deviceService.addListener(deviceListener);
		deviceFlowTableService.addListener(deviceFlowTableListener);
	
		ribService.addListener(ribListener);
		
		interfaceNeighbourHandler=new InterfaceNeighbourHandler(interfaceService,fibService);
		startMonitoringIpTimerTask=new StartMonitoringIpTimerTask(interfaceService,packetService);
		reactiveRouting=new ReactiveRouting(interfaceService,hostService,fibService);
		interfaceIcmpHandler=new InterfaceIcmpHandler(interfaceService,packetService,hostService,interfaceNeighbourHandler);
		
        interfaceService.addListener(interfaceListener);
		
        interfaceService.getInterfaces().forEach(        		
                intf -> {  
					if(CheckDevice.checkP4(intf.connectPoint().deviceId())){
						log.info("--------------- interfaceService p4");
						neighbourService.registerNeighbourHandler(intf, interfaceNeighbourHandler, appId);
					}	        	
                	                	
                }
        );

		//higher than NeighbourResolutionManager
        packetService.addProcessor(processor, PacketProcessor.director(100));
        
		packetService.addProcessor(rsProcessor, PacketProcessor.director(100));
		
        hostService.addListener(hostListener);

        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();            
            NodeId master = mastershipService.getMasterFor(deviceId);
            if(CheckDevice.checkP4(deviceId)){
				if (Objects.equals(local, master)) {
            	setDefaultStatusByDeviceId(deviceId);
            	
				//rib 下发从控制台配置的路由表项
				installRouteTable(deviceId);

				//interface
				Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
				for (Interface intf : intfs) {
					installRouteTable(intf); 
				}
				
				//host
				for(Host host : hostService.getHosts()) {
					if(host.location().deviceId().equals(deviceId)) {
						installRouteTable(host);
					}
				}

				alreadyProcessedSetAdd(deviceId);
            }

			}
            
            
        }  

		// sendRAExecutor = Executors.newSingleThreadScheduledExecutor(groupedThreads("onos/p4/p4RoutingApp", "%d", log));
		// sendRAExecutor.scheduleAtFixedRate(() -> sendRA(), 30*1000L, SEND_RA_INTERVAL, TimeUnit.MILLISECONDS);

		log.debug("activate");
	}
	

	@Deactivate
	public void deactivate(ComponentContext context) { 
		
		// sendRAExecutor.shutdownNow();
		
		hostService.removeListener(hostListener);
		
		packetService.removeProcessor(rsProcessor);
		packetService.removeProcessor(processor);
        
        interfaceService.removeListener(interfaceListener);
        ribService.removeListener(ribListener);
     
        deviceFlowTableService.removeListener(deviceFlowTableListener);
        deviceService.removeListener(deviceListener);
        neighbourService.unregisterNeighbourHandlers(appId);
        
        componentConfigService.unregisterProperties(getClass(), false);

        executor.shutdown();
        scheduledExecutor.shutdown();
		
		log.debug("deactivate");
	}
	
	// private void sendRA() {
	// 	log.info("routing APP sendRA");
	// 	try {
	// 		for (Device device : deviceService.getAvailableDevices()) {
	// 			DeviceId deviceId = device.id();            
	// 			NodeId master = mastershipService.getMasterFor(deviceId);
				
	// 			log.debug("routing APP : deviceId={}, local={}, master={}",deviceId, local, master);
	// 			if (Objects.equals(local, master)) {
	// 				Set<Interface> intfSets = interfaceService.getInterfaces();
	// 				for(Interface intf : intfSets) {
	// 					for(InterfaceIpAddress interfaceIpAddress : intf.ipAddressesList()) {
	// 						if(interfaceIpAddress.ipAddress().isIp6()) {
	// 							ConnectPoint connectPoint = intf.connectPoint();
	// 							log.debug("send ra connectPoint={}", connectPoint);
								
	// 							RouterAdvertisement ra = new RouterAdvertisement();
	// 							ra.setCurrentHopLimit((byte) 64);
	// 							ra.setMFlag((byte) 0x01);
	// 							ra.setOFlag((byte) 0x01);
	// 							ra.setRouterLifetime((short) 1800);
	// 							ra.setReachableTime(0);
	// 							ra.setRetransmitTimer(0);
	
								
	// 							// Option : Source link-layer address.
	// 							byte[] optionBuffer = new byte[RA_OPTIONS_BUFFER_SIZE];
	// 							ByteBuffer option = ByteBuffer.wrap(optionBuffer);
	// 							MacAddress macAddress = intf.mac();
	// 							option.put(macAddress.toBytes());
	// 							ra.addOption(NeighborDiscoveryOptions.TYPE_SOURCE_LL_ADDRESS,
	// 									Arrays.copyOfRange(option.array(), 0, option.position()));
					
	// 							// Option : MTU.
	// 							option.rewind();
	// 							option.putShort((short) 0);
	// 							option.putInt(1500);
	// 							ra.addOption(NeighborDiscoveryOptions.TYPE_MTU,
	// 									Arrays.copyOfRange(option.array(), 0, option.position()));
					
	// 							// Option : Prefix information.
	// 							option.rewind();
	// 							List<InterfaceIpAddress> ipList = intf.ipAddressesList();
	// 							for(InterfaceIpAddress item : ipList) {
	// 								if(item.ipAddress().isIp6()) {
	// 									option.put((byte) item.subnetAddress().prefixLength());
	// 									option.put((byte) 0xc0);
	// 									option.putInt(0xffffffff);
	// 									option.putInt(0xffffffff);
	// 									option.putInt(0x00000000);
	// 									option.put(IpAddress.makeMaskedAddress(item.ipAddress(),
	// 									item.subnetAddress().prefixLength()).toOctets());
	// 									ra.addOption(NeighborDiscoveryOptions.TYPE_PREFIX_INFORMATION,
	// 									Arrays.copyOfRange(option.array(), 0, option.position()));
	// 									break;
	// 								}
	// 							}
					
	// 							ICMP6 icmpv6 = new ICMP6();
	// 							icmpv6.setIcmpType(ICMP6.ROUTER_ADVERTISEMENT);
	// 							icmpv6.setIcmpCode((byte) 0);
	// 							icmpv6.setPayload(ra);
					
	// 							IPv6 ipv6 = new IPv6();
	// 							ipv6.setDestinationAddress(Ip6Address.valueOf("ff02::1").toOctets());
	// 							ipv6.setSourceAddress(IPv6.getLinkLocalAddress(macAddress.toBytes()));
	// 							ipv6.setNextHeader(IPv6.PROTOCOL_ICMP6);
	// 							ipv6.setHopLimit((byte) 0xff);
	// 							ipv6.setTrafficClass((byte) 0x00);
	// 							ipv6.setPayload(icmpv6);
					
	// 							// Ethernet header filling.
	// 							Ethernet ethernet = new Ethernet();
	// 							ethernet.setDestinationMACAddress(MacAddress.valueOf("33:33:00:00:00:01"));
	// 							ethernet.setSourceMACAddress(macAddress.toBytes());
	// 							ethernet.setEtherType(Ethernet.TYPE_IPV6);
	// 							ethernet.setVlanID(intf.vlan().toShort());
	// 							ethernet.setPayload(ipv6);
	// 							ethernet.setPad(false);
					
	// 							// Flush out PACKET_OUT.
	// 							ByteBuffer stream = ByteBuffer.wrap(ethernet.serialize());
	// 							TrafficTreatment treatment = DefaultTrafficTreatment.builder().setOutput(connectPoint.port()).build();
	// 							OutboundPacket packet = new DefaultOutboundPacket(connectPoint.deviceId(), treatment, stream);
	// 							packetService.emit(packet);
	// 							log.debug("Transmitted Router Advertisement on {}", connectPoint);
	// 						}
	// 					}
	// 				}
	// 			}
	// 		}
	// 	} catch (Exception e) {
	// 		log.error("routing APP error");
	// 		log.error(e.getMessage(), e);
	// 	}
		
	// }
    
    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
        	DeviceId deviceId = event.subject().id();
			if(!CheckDevice.checkP4(deviceId)){
				return;
			}
        	log.debug("routing DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
        	
            switch (event.type()) {
	        case DEVICE_AVAILABILITY_CHANGED:
	       {
	    	   executor.execute(() -> {
	    		   if(!deviceService.isAvailable(deviceId)) {
		    		   setDefaultStatusByDeviceId(deviceId);
		    	   }
	       		});
	    	   
	           break;
	        }
            default:
               break;
            }
        }
    }
    
    
	private class InternalDeviceFlowTableListener implements DeviceFlowTableListener {
        @Override
        public void event(DeviceFlowTableEvent event) {
			 executor.execute(() -> {
				 processDeviceFlowTableEvent(event);
			 }); 
        }
    } 
    
    private void processDeviceFlowTableEvent(DeviceFlowTableEvent event) {
    	DeviceId deviceId = event.subject();
		if(!CheckDevice.checkP4(deviceId)){
				return;
		}
    	NodeId master = mastershipService.getMasterFor(deviceId);
    	log.info("routing DeviceFlowTableEvent : event={},  event.type()={}, local={}, master={}.",event.subject(),event.type(),local,master);

    	switch (event.type()) {
        case ACTIVED:
        {
        	
        	if(CheckDevice.checkP4(deviceId)) {
        		 if (Objects.equals(local, master)) { 
        			 setDefaultStatusByDeviceId(deviceId);   
					//  log.info("--------------- device active:installRouteTable");
					 installRouteTable(deviceId);
                 }
        	}
        }
            break;
        
        default:
            break;
        }
    }
    
    
    private class InternalInterfaceListener implements InterfaceListener {
        @Override
        public void event(InterfaceEvent event) {
        	executor.execute(() -> {
        		processInterfaceEvent(event);
       		});
        }
    }
    
    
    private void processInterfaceEvent(InterfaceEvent event) {
    	//proactiveRouting();
    	DeviceId deviceId = event.subject().connectPoint().deviceId();
		log.info("-------------- processInterfaceEvent:{}",deviceId.toString());
		if(!CheckDevice.checkP4(deviceId)){
				return;
		}
    	
    	switch (event.type()) {
        case INTERFACE_ADDED:
        {
			
        	NodeId master = mastershipService.getMasterFor(deviceId);
	        if (Objects.equals(local, master)) {
	        	installRouteTable(event.subject());
	        }
        }             
            break;
        case INTERFACE_UPDATED:
        {
        	NodeId master = mastershipService.getMasterFor(event.prevSubject().connectPoint().deviceId());
	        if (Objects.equals(local, master)) {
	        	uninstallRouteTable(event.prevSubject());
	        }
        }
        
        {
        	NodeId master = mastershipService.getMasterFor(deviceId);
	        if (Objects.equals(local, master)) {
	        	installRouteTable(event.subject());
	        }
        }
            break;
        case INTERFACE_REMOVED:
        {
        	NodeId master = mastershipService.getMasterFor(deviceId);
	        if (Objects.equals(local, master)) {
	        	uninstallRouteTable(event.subject());
	        }
        }
            break;
            
        default:
            break;
        }
    }
    
    
    private class InternalHostListener implements  HostListener {    	
    	@Override
		public void event(HostEvent event) {
        	executor.execute(() -> {
        		processHostEvent(event);
       		});
		}
    }
    
    private void processHostEvent(HostEvent event) {
		DeviceId deviceId = event.subject().location().deviceId();
    	if(!CheckDevice.checkP4(deviceId)){
				return;
		}
		switch (event.type()) {
        case HOST_ADDED:
        {
        	NodeId master = mastershipService.getMasterFor(deviceId);
	        if (Objects.equals(local, master)) {
	        	//Modify the host's macAddress: type is HOST_ADDED.
	        	installRouteTable(event.subject());
	        }
        }
            break;
            
        case HOST_REMOVED:
        {
        	NodeId master = mastershipService.getMasterFor(deviceId);
	        if (Objects.equals(local, master)) {
	        	uninstallRouteTable(event.subject());
	        }
        }
            break;
            
        case HOST_UPDATED:
        	//Modify the host's ipAddress: type is HOST_UPDATED.
        	//为了支持多个IP地址，不能删除与之前IP对应的表项；此事件host的mac不会改变，所以本地链路地址不会发生改变
        {
        	NodeId master = mastershipService.getMasterFor(deviceId);
	        if (Objects.equals(local, master)) {
	        	installRouteTable(event.subject());
	        }
        }
        
        {
        	DeviceId preDeviceId = event.prevSubject().location().deviceId();
        	NodeId master = mastershipService.getMasterFor(preDeviceId);
	        if (Objects.equals(local, master)) {
	        	for(IpAddress ip: event.prevSubject().ipAddresses()) {
	        		//host相关表项更新先按新的下发，再删除新的主机中不包括的旧地址
	        		if(!event.subject().ipAddresses().contains(ip)) {
	        			fibService.withdrawByIpPrefix(event.prevSubject().location().deviceId(), ip.toIpPrefix(),true);
	        		}
	        	}
	        }
        }
            break;
            
        case HOST_MOVED:
        {
        	DeviceId preDeviceId = event.prevSubject().location().deviceId();
        	NodeId master = mastershipService.getMasterFor(preDeviceId);
	        if (Objects.equals(local, master)) {
	        	uninstallRouteTable(event.prevSubject());
	        }
        }
        
        {
        	NodeId master = mastershipService.getMasterFor(deviceId);
	        if (Objects.equals(local, master)) {
	        	installRouteTable(event.subject());
	        }
        }
            break;
            
        default:
            break;
        }
    }
    
    
    private class InternalRibListener implements RibListener {
    	
		@Override
		public void event(RibEvent event) {
			executor.execute(() -> {
				processRibEvent(event);
			});
		}
    }
    
    private void processRibEvent(RibEvent event) {
		DeviceId deviceId = event.subject().deviceId();
    	if(!CheckDevice.checkP4(deviceId)){
				return;
		}

		switch (event.type()){
		case ROUTE_ADDED:
		{				
			NodeId master = mastershipService.getMasterFor(deviceId);
			
	        if (Objects.equals(local, master)) {
	        	installRouteTable(event.subject());
	        }
	      
		}
			break;
		case ROUTE_UPDATED:
		{
	        NodeId master = mastershipService.getMasterFor(event.prevSubject().deviceId());
	        if (Objects.equals(local, master)) {
	        	uninstallRouteTable(event.prevSubject());
	        }
		}
		
		{							
	        NodeId master = mastershipService.getMasterFor(deviceId);
	        if (Objects.equals(local, master)) {
	        	installRouteTable(event.subject());
	        }				
		}
			break;
		case ROUTE_REMOVED:
		{	
	        NodeId master = mastershipService.getMasterFor(deviceId);
	       
	        if (Objects.equals(local, master)) {
	        	uninstallRouteTable(event.subject());
	        }
	      
		}
			break;									
		default:
			break;
		}
		
    }
    
	
	private class InternalRsPacketProcessor implements PacketProcessor {

        @Override
        public void process(PacketContext context) {
			if(respondRs) {
				processPacket(context);
			}
		}

		private void processPacket(PacketContext context) {
			try {
				InboundPacket pkt = context.inPacket();

				ConnectPoint ingressPort=pkt.receivedFrom();
				
				DeviceId deviceId = ingressPort.deviceId();
				if(!CheckDevice.checkP4(deviceId)){
					return;
				}

				//table-id过滤
				Optional<TableId> tableIdOptional = pkt.table();
				if (tableIdOptional.isPresent()) {
					TableId tableId = tableIdOptional.get();
					if (tableId instanceof IndexTableId) {
						IndexTableId indextableId = (IndexTableId) tableId;
						int tid = indextableId.id().intValue();
	
						// if (TABLE_ID_SET.contains(tid)) {
							Ethernet rsvEther = pkt.parsed();
							if(rsvEther.getEtherType() == Ethernet.TYPE_IPV6) {
								IPacket ip = rsvEther.getPayload();
								IPv6 rsvIpv6 = (IPv6) ip;
								if (rsvIpv6.getNextHeader() == IPv6.PROTOCOL_ICMP6) {
									ICMP6 rsvIcmpv6 = (ICMP6) rsvIpv6.getPayload();
									switch(rsvIcmpv6.getIcmpType()) {
									case ICMP6.ROUTER_SOLICITATION:
										processIcmpv6Rs(pkt, rsvEther, rsvIpv6);
										break;
									case ICMP6.NEIGHBOR_SOLICITATION:
										processIcmpv6Ns(pkt, rsvEther, rsvIpv6);
										break;
									default:
										break;
									}
								}
							}
						// } else {
						// 	log.debug("packetIn process: packet from table={}, no need to handle.", tid);
						// }
					}
	
				}
			} catch (Exception e) {
				log.error(e.getMessage());
			}
		}

		private void processIcmpv6Rs(InboundPacket pkt, Ethernet rsvEther, IPv6 rsvIpv6) {
			ConnectPoint connectPoint = pkt.receivedFrom();
			//处理ICMPv6 ROUTER_SOLICITATION，回应单播RA
			log.debug("-------------------handle ICMPv6 router solicitations(NDP) : pktin ingressPort = ---------------{}", pkt.receivedFrom());
			// Router Advertisement header filling. Please refer RFC-2461.
			RouterAdvertisement ra = new RouterAdvertisement();
			ra.setCurrentHopLimit((byte) 64);
			ra.setMFlag((byte) 0x01);
			ra.setOFlag((byte) 0x01);
			ra.setRouterLifetime((short) 1800);
			ra.setReachableTime(0);
			ra.setRetransmitTimer(0);

			Optional<Interface> interfaceOptional = interfaceService.getInterfacesByPort(connectPoint).stream().findFirst();
			if(!interfaceOptional.isPresent()) {
				log.error("Unable to retrieve point {} interface config. Terminating RA transmission.", connectPoint);
				return;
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
			for(InterfaceIpAddress item : ipList) {
				if(item.ipAddress().isIp6()) {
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
			ipv6.setDestinationAddress(rsvIpv6.getSourceAddress());
			ipv6.setSourceAddress(IPv6.getLinkLocalAddress(macAddress.toBytes()));
			ipv6.setNextHeader(IPv6.PROTOCOL_ICMP6);
			ipv6.setHopLimit((byte) 0xff);
			ipv6.setTrafficClass((byte) 0x00);
			ipv6.setPayload(icmpv6);

			// Ethernet header filling.
			Ethernet ethernet = new Ethernet();
			ethernet.setDestinationMACAddress(rsvEther.getSourceMACAddress());
			ethernet.setSourceMACAddress(macAddress.toBytes());
			ethernet.setEtherType(Ethernet.TYPE_IPV6);
			ethernet.setVlanID(rsvEther.getVlanID());
			ethernet.setPayload(ipv6);
			ethernet.setPad(false);

			// Flush out PACKET_OUT.
			ByteBuffer stream = ByteBuffer.wrap(ethernet.serialize());
			TrafficTreatment treatment = DefaultTrafficTreatment.builder().setOutput(connectPoint.port()).build();
			OutboundPacket packet = new DefaultOutboundPacket(connectPoint.deviceId(), treatment, stream);
			packetService.emit(packet);
			log.debug("Transmitted Unsolicited Router Advertisement on {}", connectPoint);
		}

		private void processIcmpv6Ns(InboundPacket pkt, Ethernet rsvEther, IPv6 rsvIpv6) {
			log.debug("-------------------handle ICMPv6 router NEIGHBOR_SOLICITATION : pktin ingressPort = ---------------{}", pkt.receivedFrom());
			
			ConnectPoint connectPoint = pkt.receivedFrom();
			Optional<Interface> interfaceOptional = interfaceService.getInterfacesByPort(connectPoint).stream().findFirst();
			if(!interfaceOptional.isPresent()) {
				log.error("Unable to retrieve point {} interface config. Terminating RA transmission.", connectPoint);
				return;
			}
			MacAddress macAddress = interfaceOptional.get().mac();
			byte[] localIpAdressBytes = IPv6.getLinkLocalAddress(macAddress.toBytes());
			IpAddress localIPAdress = IpAddress.valueOf(IpAddress.Version.INET6, localIpAdressBytes);
			ICMP6 rsvIcmpv6 = (ICMP6) rsvIpv6.getPayload();
			NeighborSolicitation nsol = (NeighborSolicitation) rsvIcmpv6.getPayload();
            IpAddress target = Ip6Address.valueOf(nsol.getTargetAddress());
			IpAddress dstIp = Ip6Address.valueOf(rsvIpv6.getDestinationAddress());
			log.debug("processIcmpv6Ns, localIPAdress={}, target={}, dstIp={}", localIPAdress, target, dstIp);
			if(localIPAdress.equals(target) && localIPAdress.equals(dstIp)) {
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
				ipv6.setDestinationAddress(rsvIpv6.getSourceAddress());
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

				// IpAddress resIpv6SrcIp = Ip6Address.valueOf(rsvIpv6.getSourceAddress());
				// Ethernet nsEth = NeighborSolicitation.buildNdpSolicit(resIpv6SrcIp.getIp6Address(), 
				// 	localIPAdress.getIp6Address(), resIpv6SrcIp.getIp6Address(), macAddress, rsvEther.getSourceMAC(), VlanId.vlanId(rsvEther.getVlanID()));
				// ByteBuffer nsStream = ByteBuffer.wrap(nsEth.serialize());
				// TrafficTreatment nsTreatment = DefaultTrafficTreatment.builder().setOutput(connectPoint.port()).build();
				// OutboundPacket nsPacket = new DefaultOutboundPacket(connectPoint.deviceId(), nsTreatment, nsStream);
				// packetService.emit(nsPacket);
				log.debug("Transmitted NeighborAdvertisement on {}", connectPoint);
			}
		}
	}

}