package nnnmc.seanet.topology;

import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import static org.onlab.util.Tools.groupedThreads;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Dictionary;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;

import nnnmc.seanet.controller.api.DynamicRoutingEvent;
import nnnmc.seanet.controller.api.DynamicRoutingListener;
import nnnmc.seanet.controller.api.DynamicRoutingPacket;
import nnnmc.seanet.controller.api.DynamicRoutingService;
import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibEvent;
import nnnmc.seanet.controller.api.RibListener;
import nnnmc.seanet.controller.api.RibService;

import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.onlab.packet.ChassisId;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.util.Tools;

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
import org.onosproject.net.AnnotationKeys;
import org.onosproject.isis.controller.IsisMessage;
import org.onosproject.isis.io.isispacket.IsisMessageReader;
import org.onosproject.isis.io.isispacket.pdu.L1L2HelloPdu;
import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DefaultAnnotations;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Link;
import org.onosproject.net.MastershipRole;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DefaultDeviceDescription;
import org.onosproject.net.device.DefaultPortDescription;
import org.onosproject.net.device.DeviceDescription;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceProvider;
import org.onosproject.net.device.DeviceProviderRegistry;
import org.onosproject.net.device.DeviceProviderService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.device.PortDescription;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.link.DefaultLinkDescription;
import org.onosproject.net.link.LinkDescription;
import org.onosproject.net.link.LinkProvider;
import org.onosproject.net.link.LinkProviderRegistry;
import org.onosproject.net.link.LinkProviderService;
import org.onosproject.net.link.LinkService;
import org.onosproject.net.provider.AbstractProvider;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.ospf.controller.OspfLsa;
import org.onosproject.ospf.controller.OspfLsaType;
import org.onosproject.ospf.controller.OspfMessage;
import org.onosproject.ospf.protocol.lsa.LsaHeader;
import org.onosproject.ospf.protocol.lsa.subtypes.OspfLsaLink;
import org.onosproject.ospf.protocol.lsa.types.RouterLsa;
import org.onosproject.ospf.protocol.ospfpacket.OspfMessageReader;
import org.onosproject.ospf.protocol.ospfpacket.types.DdPacket;
import org.onosproject.ospf.protocol.ospfpacket.types.HelloPacket;
import org.onosproject.ospf.protocol.ospfpacket.types.LsAcknowledge;
import org.onosproject.ospf.protocol.ospfpacket.types.LsRequest;
import org.onosproject.ospf.protocol.ospfpacket.types.LsUpdate;
import org.onosproject.ospf.protocol.util.OspfParameters;


@Component(immediate = true, 
enabled = true,
property = {
        "num:Integer=1000",
    })
public class TopologyApp extends AbstractProvider implements DeviceProvider, LinkProvider {
	private final Logger log = LoggerFactory.getLogger(getClass());
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DynamicRoutingService dynamicRoutingService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceProviderRegistry deviceProviderRegistry;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected LinkProviderRegistry linkProviderRegistry;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected LinkService linkService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;
    
    private ApplicationId appId;
    private DynamicRoutingListener dynamicRoutingListener = new InternalDynamicRoutingListener();
    private InternalRibListener ribListener = new InternalRibListener();
    private LinkProviderService linkProviderService;
    private DeviceProviderService deviceProviderService;
    private Map<DeviceId, ExternalRouter> externalRouterMap = Maps.newConcurrentMap();
    private final DeviceListener deviceListener = new InternalDeviceListener();
    private NodeId local;

    private ScheduledExecutorService buildTopologyExecutor;
    private Set<IpAddress> drDeviceSet = Sets.newConcurrentHashSet();
    private Set<LinkObject> drLinkSet = Sets.newConcurrentHashSet();
    private Ospfv2Process ospfv2Process = new Ospfv2Process();
    private IsisProcess isisProcess = new IsisProcess();
    private Ospfv3Process ospfv3Process = new Ospfv3Process();
    
    private Set<IpAddress> ospfv3DeviceSet = Sets.newConcurrentHashSet();
    private Set<LinkObject> ospfv3LinkSet = Sets.newConcurrentHashSet();
    
    private Set<String> isisDeviceSet = Sets.newConcurrentHashSet();
    private Set<LinkObject> isisLinkSet = Sets.newConcurrentHashSet();
    
    private ExecutorService executor;
    
    int num=1000;
    
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        num=Tools.getIntegerProperty(properties, "num", 1000);
        log.info("num = "+num);
    }
    
	public TopologyApp() {
		super(new ProviderId(Const.DEVICE_SCHEME, "org.onosproject.provider.seanet.topology"));
	}
    
    @Modified
    public void modified(ComponentContext context) {
    	readComponentConfiguration(context);
    }    	
    
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.topology");
		modified(context);
		
        deviceProviderService = deviceProviderRegistry.register(this);
        linkProviderService = linkProviderRegistry.register(this);
		
        dynamicRoutingService.addListener(dynamicRoutingListener);
		ribService.addListener(ribListener);
		deviceService.addListener(deviceListener);
		
		local = clusterService.getLocalNode().id();
		
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/topology", "build-%d", log));
		buildTopologyExecutor = newSingleThreadScheduledExecutor(groupedThreads("onos/seanet/topologyApp", "%d", log));
		buildTopologyExecutor.scheduleAtFixedRate(() -> buildTopology(), 30*1000L, 60*1000L, TimeUnit.MILLISECONDS);
		
		executor.execute(() -> {
			topologyInitialization();
		});
		
		//dynamicRoutingTest();
		
		log.info("activate");
	}
	
	@Deactivate
	public void deactivate(ComponentContext context) {	
		buildTopologyExecutor.shutdownNow();
		executor.shutdownNow();
		
		componentConfigService.unregisterProperties(getClass(), false);
		
		deviceService.removeListener(deviceListener);
		ribService.removeListener(ribListener);
		dynamicRoutingService.removeListener(dynamicRoutingListener);
		
        deviceProviderRegistry.unregister(this);
        deviceProviderService = null;
        linkProviderRegistry.unregister(this);
        linkProviderService = null;
        
		log.info("deactivate");
	}

	private class InternalDynamicRoutingListener implements DynamicRoutingListener {
		@Override
		public void event(DynamicRoutingEvent event) {
			switch(event.type()) {
				case PACKET_SENT:
					executor.execute(() -> {
						log.info("TopologyApp PACKET_SENT");
//						processPacketsToOrFromVMs(event.subject().getConnectPoint(), event.subject().getPacketBytes());
						processPacketsToOrFromVMs(event);
					});
					break;
				case PACKET_RECEIVED:
					executor.execute(() -> {
						log.info("TopologyApp PACKET_RECEIVED");
						processPacketsToOrFromVMs(event);	
					});
					break;
				default:
					break;
			}
		}
	} 
	
	private class InternalRibListener implements RibListener {
		@Override
		public void event(RibEvent event) {
			log.info("topologyApp InternalRibListener event, event={}", event);
			switch (event.type()){
				case ROUTE_ADDED:
					executor.execute(() -> {
						processRouteAdded(event.subject());	
					});
					break;
				case ROUTE_UPDATED:
					break;
				case ROUTE_REMOVED:
					executor.execute(() -> {
						processRouteRemoved(event.subject());	
					});
					break;
				case ALTERNATIVE_ROUTES_CHANGED:
					break;
				default:
					break;
			}
		}
	}
	
	private class InternalDeviceListener implements DeviceListener {
		@Override
		public void event(DeviceEvent event) {
			Device device = event.subject();
			String deviceId = device.id().toString();
//			log.info("topologyApp InternalDeviceListener, event={}", event);
			switch (event.type()) {
				case DEVICE_ADDED:
					executor.execute(() -> {
						log.info("topologyApp InternalDeviceListener, device added, {}", device);
						processDeviceAdded(device, deviceId);	
					});
					break;
				case DEVICE_AVAILABILITY_CHANGED:
					executor.execute(() -> {
						log.info("topologyApp DEVICE_AVAILABILITY_CHANGED, device added, {}", device);
						if(deviceService.isAvailable(device.id())) {
							processDeviceAdded(device, deviceId);	
						}
					});
					break;
				default:
					break;
			}
		}
	}
	
	private void processDeviceAdded(Device device, String deviceId) {
		try {
			if(deviceId.startsWith(Const.DEVICE_SCHEME)) {
		        deviceProviderService.portStatusChanged(device.id(), DefaultPortDescription.builder()
		                .withPortNumber(PortNumber.P0).isEnabled(true).build());
		        
				ExternalRouter externalRouter = externalRouterMap.get(device.id());
				if(externalRouter == null) {
					log.error("topologyApp InternalDeviceListener, can not get ExternalRouter from externalRouterMap. device={}, externalRouterMap={}", device, externalRouterMap);
				} else {
					ribService.getRouteTableList().stream()
					.filter(ribEntry -> externalRouter.checkContainsIpAddress(ribEntry.nextHop()))
					.forEach(ribEntry -> addLinkByRibEntry(ribEntry));
				}
			}
			if(deviceId.startsWith("pof")) {
				//该设备的路由
				ribService.getRouteTableList(device.id()).stream()
				.forEach(ribEntry -> addLinkByRibEntry(ribEntry));
				
				//连接至该设备的路由
				Stream<Interface> interfaceStream = interfaceService.getInterfaces()
														.stream()
														.filter(intf -> intf.connectPoint().deviceId().equals(device.id()));
				
				ribService.getRouteTableList().stream()
				.filter(ribEntry -> interfaceStream.anyMatch(intf -> intf.ipAddressesList().stream()
						.anyMatch(addr -> addr.ipAddress().equals(ribEntry.nextHop()))))
				.forEach(ribEntry -> addLinkByRibEntry(ribEntry));
			}
		} catch (Exception e) {
			log.error("processDeviceAdded error={}", e.toString());
		}
	}
	
//	private class InternalMastershipListener implements MastershipListener {
//		@Override
//		public void event(MastershipEvent event) {
//			DeviceId deviceId = event.subject();
//			switch (event.type()) {
//				case MASTER_CHANGED:
//					if(deviceId.toString().startsWith("pof")) {
//						NodeId master = mastershipService.getMasterFor(deviceId);
//						if (Objects.equals(local, master)) { 
//							ribService.getRouteTableList().stream()
//						}
//					}
//					break;
//				default:
//					break;
//			}
//		}
//	}
	
	private synchronized void processRouteAdded(RibEntry ribEntry) {
		log.info("processRouteAdded, ribEntry={}", ribEntry);
		try {
			if(ribEntry.source() == RibEntry.Source.STATIC) {
				if(ribEntry.nextHop() == null) {
					return;
				}
				addRouteByRibEntry(ribEntry);
				addLinkByRibEntry(ribEntry);
			}
		} catch (Exception e) {
			log.error("processRouteAdded error={}", e.toString());
		}
	}

	private synchronized void processRouteRemoved(RibEntry ribEntry) {
		log.info("processRouteRemoved, ribEntry={}", ribEntry);
		try {
			if(ribEntry.source() == RibEntry.Source.STATIC) {
				if(ribEntry.nextHop() == null) {
					return;
				}
				delLinkByRibEntry(ribEntry);
				delRouteByRibEntry(ribEntry);
			}
		} catch (Exception e) {
			log.error("processRouteRemoved error={}", e.toString());
		}
	}
	
	private void topologyInitialization() {
		try {
			Collection<RibEntry> ribs = ribService.getRouteTableList();
			for(RibEntry rib : ribs) {
				processRouteAdded(rib);	
			}
		} catch (Exception e) {
			log.error("TopologyApp activate topologyInitialization error, {}", e.toString());
		}
	}
	
	private void addLinkByRibEntry(RibEntry ribEntry) {
		log.info("addLinkByRibEntry, ribEntry={}", ribEntry);
		ConnectPoint src = getSrcConnectPoint(ribEntry);
		ConnectPoint dst = getDstConnectPoint(ribEntry);
		log.info("addLinkByRibEntry, src={}, dst={}", src, dst);
		if(src == null) {
			log.info("addLinkByRibEntry, can not find src ConnectPoint, do nothing!");
			return;
		}
		if(!deviceService.isAvailable(src.deviceId())) {
			log.info("addLinkByRibEntry, src is not available, do nothing!");
			return;
		}
		if(dst == null) {
			log.info("addLinkByRibEntry, can not find dst ConnectPoint, do nothing!");
			return;
		}
		if(!deviceService.isAvailable(dst.deviceId())) {
			log.info("addLinkByRibEntry, dst is not available, do nothing!");
			return;
		}
		if(src.equals(dst)) {
			log.info("addLinkByRibEntry, src equals dst, do nothing!");
			return;
		}
		addLink(src, dst);
		addLink(dst, src);
	}
	
	private void delLinkByRibEntry(RibEntry ribEntry) {
		ConnectPoint src = getSrcConnectPoint(ribEntry);
		ConnectPoint dst = getDstConnectPoint(ribEntry);
		if(src == null) {
			log.info("delLinkByRibEntry, can not find src ConnectPoint, do nothing!");
			return;
		}
		if(dst == null) {
			log.info("delLinkByRibEntry, can not find dst ConnectPoint, do nothing!");
			return;
		}
		if(src.equals(dst)) {
			log.info("delLinkByRibEntry, src equals dst, do nothing!");
			return;
		}
		//查询是否仍有具备相同链路的RibEntry存在，若存在则不删除该链路
		for(RibEntry ribCompare : ribService.getRouteTableList()) {
			if(!ribCompare.equals(ribEntry)) {
				ConnectPoint srcCompare = getSrcConnectPoint(ribCompare);
				ConnectPoint dstCompare = getDstConnectPoint(ribCompare);
				if(srcCompare != null && dstCompare != null) {
					if((src.equals(srcCompare) && dst.equals(dstCompare))
							|| (src.equals(dstCompare) && dst.equals(srcCompare))) {
						log.info("delLinkByRibEntry, the route with the same link exists, do nothing. ribEntry={}, ribCompare={}", ribEntry, ribCompare);
						return;
					}
				}
			}
		}
		
		delLink(src, dst);
		delLink(dst, src);
	}
	
	private ExternalRouter getExternalRouterByRibEntry(RibEntry ribEntry) {
		for(ExternalRouter externalRouter : externalRouterMap.values()) {
			if(externalRouter.checkContainsIpAddress(ribEntry.nextHop())) {
				return externalRouter;
			}
		}
		
		//查询是否有相同源ConnectPoint的RibEntry，有则视为同一设备
		ConnectPoint src = getSrcConnectPoint(ribEntry);
		RibEntry matchRibEntry = null;
		if(src != null) {
			for(RibEntry ribCompare : ribService.getRouteTableList()) {
				if(!ribCompare.equals(ribEntry)) {
					ConnectPoint srcCompare = getSrcConnectPoint(ribCompare);
					if(srcCompare != null && src.equals(srcCompare)) {
						matchRibEntry = ribCompare;
						break;
					}
				}
			}
			log.info("getExternalRouterByRibEntry, ribEntry={}, get matchRibEntry={}", ribEntry, matchRibEntry);
			if(matchRibEntry != null) {
				for(ExternalRouter externalRouter : externalRouterMap.values()) {
					if(externalRouter.checkContainsIpAddress(matchRibEntry.nextHop())) {
						externalRouter.addIpAddress(ribEntry.nextHop());
						return externalRouter;
					}
				}
			}
		}
		
		return null;
	}
	
	private ConnectPoint getSrcConnectPoint(RibEntry ribEntry) {
		if(ribEntry.nextHop() == null) {
			return null;
		}
		
		try {
			Interface matchInterface = interfaceService.getInterfaces().stream()
					.filter(intf -> intf.connectPoint().deviceId().equals(ribEntry.deviceId()) && (intf.ipAddressesList()
							.stream().anyMatch(intfIp -> intfIp.subnetAddress().contains(ribEntry.nextHop()))))
					.findFirst().orElse(null);
			if(matchInterface != null) {
				return matchInterface.connectPoint();
			}
		} catch (Exception e) {
			log.error("getSrcConnectPoint error, {}", e.toString());
			return null;
		}
		return null;
	}
	
	private ConnectPoint getSrcConnectPointByLinkObjectForOSPFv2(LinkObject linkObject) {
		//TODO 增加对比deviceId，需要从kvm-conf拿router-id和pof的device对应关系
		try {
			Interface matchInterface = interfaceService.getInterfaces().stream()
					.filter(intf -> (intf.ipAddressesList()
							.stream().anyMatch(intfIp -> intfIp.ipAddress().equals(linkObject.getSrcIp()))))
					.findFirst().orElse(null);
			if(matchInterface != null) {
				return matchInterface.connectPoint();
			} else {
				return new ConnectPoint(new ExternalRouter(linkObject.getSrcRouter().toString()).getDeviceId(), PortNumber.portNumber(linkObject.getSrcIp().getIp4Address().toInt()));
			}
		} catch (Exception e) {
			log.error("getSrcConnectPoint error, {}", e.toString());
			return null;
		}
	}
	
	private ConnectPoint getDstConnectPointByLinkObjectForOSPFv2(LinkObject linkObject) {
		//TODO 增加对比deviceId，需要从kvm-conf拿router-id和pof的device对应关系
		try {
			Interface matchInterface = interfaceService.getInterfaces().stream()
					.filter(intf -> (intf.ipAddressesList()
							.stream().anyMatch(intfIp -> intfIp.ipAddress().equals(linkObject.getDstIp()))))
					.findFirst().orElse(null);
			if(matchInterface != null) {
				return matchInterface.connectPoint();
			} else {
				return new ConnectPoint(new ExternalRouter(linkObject.getDstRouter().toString()).getDeviceId(), PortNumber.portNumber(linkObject.getDstIp().getIp4Address().toInt()));
			}
		} catch (Exception e) {
			log.error("getSrcConnectPoint error, {}", e.toString());
			return null;
		}
	}
	
	private ConnectPoint getDstConnectPoint(RibEntry ribEntry) {
		if(ribEntry.nextHop() == null) {
			return null;
		}
		
		try {
			Interface matchInterface = interfaceService.getInterfacesByIp(ribEntry.nextHop())
					.stream()
//					.filter(intf -> !intf.connectPoint().deviceId().equals(ribEntry.deviceId()))
					.findFirst().orElse(null);
			if(matchInterface != null) {
				return matchInterface.connectPoint();
			}
			ExternalRouter externalRouter = getExternalRouterByRibEntry(ribEntry);
			if(externalRouter != null) {
				return externalRouter.getConnectPoint();
			}
		} catch (Exception e) {
			log.error("getDstConnectPoint error, {}", e.toString());
			return null;
		}
		return null;	
	}
	
	//暂不用，目前主动添加的pofswitch会影响实际上线的pofswitch
	private void addPofRoute(DeviceId deviceId) {
		try {
			DefaultAnnotations.Builder newBuilder = DefaultAnnotations.builder();
			DeviceDescription description = new DefaultDeviceDescription(
					new URI(deviceId.toString()), Device.Type.SWITCH, Const.UNKNOWN, Const.UNKNOWN, 
					Const.UNKNOWN, Const.UNKNOWN, new ChassisId(), newBuilder.build());
			deviceProviderService.deviceConnected(deviceId, description);
		} catch (URISyntaxException e) {
			log.error(e.toString());
		}
	}
	
	private void addRouteByRibEntry(RibEntry ribEntry) {
		Interface matchInterface = interfaceService.getInterfacesByIp(ribEntry.nextHop())
				.stream()
//				.filter(intf -> !intf.connectPoint().deviceId().equals(ribEntry.deviceId()))
				.findFirst().orElse(null);
		if(matchInterface != null) {
			log.info("addRouteByRibEntry, next hop is a pof switch, do nothing");
			return;
		}
		
		if(getExternalRouterByRibEntry(ribEntry) == null) {
			ExternalRouter externalRouter = new ExternalRouter(ribEntry.nextHop().toString());
			externalRouter.addIpAddress(ribEntry.nextHop());
			externalRouter.setReachable(true);
			externalRouterMap.put(externalRouter.getDeviceId(), externalRouter);
			addRoute(externalRouter);
			log.info("addRouteByRibEntry, next hop is null, create new route, externalRouter={}", externalRouter);
		} else {
			log.info("addRouteByRibEntry, next hop is an exited ext router, do nothing");
		}
	}
	
	private void delRouteByRibEntry(RibEntry ribEntry) {
		Interface matchInterface = interfaceService.getInterfacesByIp(ribEntry.nextHop())
				.stream()
//				.filter(intf -> !intf.connectPoint().deviceId().equals(ribEntry.deviceId()))
				.findFirst().orElse(null);
		if(matchInterface != null) {
			log.info("delRouteByRibEntry, next hop is a pof switch, do nothing");
			return;
		}
		
		ExternalRouter existedRouter = null;
		for(ExternalRouter externalRouter : externalRouterMap.values()) {
			if(externalRouter.checkContainsIpAddress(ribEntry.nextHop())) {
				existedRouter = externalRouter;
				break;
			}
		}
		
		if(existedRouter != null) {
			existedRouter.delIpAddress(ribEntry.nextHop());
			if(existedRouter.getIpAddressSetSize() == 0) {
				delRoute(existedRouter);
				externalRouterMap.remove(existedRouter.getDeviceId());
			}
		} else {
			log.info("delRouteByRibEntry, next hop is null now, do nothing");
		}
	}
	
	private void addRoute(ExternalRouter outerRouterObject) {
		log.info("addRoute, outerRouterObject={}", outerRouterObject);
		
		if(deviceService.getDevice(outerRouterObject.getDeviceId()) == null) {
			try {
//				DefaultAnnotations.Builder newBuilder = DefaultAnnotations.builder();
//				newBuilder.set(AnnotationKeys.TYPE, Const.DEVICE_SCHEME);
//				newBuilder.set("id", outerRouterObject.getRouterId());
				DeviceDescription description = new DefaultDeviceDescription(
						outerRouterObject.getUri(), Device.Type.ROUTER, Const.UNKNOWN, Const.UNKNOWN, 
						Const.UNKNOWN, Const.UNKNOWN, new ChassisId());
				deviceProviderService.deviceConnected(outerRouterObject.getDeviceId(), description);
			} catch (Exception e) {
				log.error(e.toString());
			}
		}
	}
	
	private void delRoute(ExternalRouter outerRouterObject) {
		log.info("delRoute, outerRouterObject={}", outerRouterObject);
		if(deviceService.getDevice(outerRouterObject.getDeviceId()) != null) {
			try {
				deviceProviderService.deviceDisconnected(outerRouterObject.getDeviceId());
			} catch (Exception e) {
				log.error(e.toString());
			}
		}
	}
	
	private void addLink(ConnectPoint src, ConnectPoint dst) {
		log.info("addLink, src={}, dst={}", src, dst);
		LinkDescription linkDes = new DefaultLinkDescription(src, dst, Link.Type.EDGE, false);
        if (linkService.getLink(linkDes.src(), linkDes.dst()) != null || linkProviderService == null) {
            return;
        }
        
        if(src.deviceId().toString().startsWith(Const.DEVICE_SCHEME)) {
        	if(checkIfNeedUpdatePort(src)) {
        		 deviceProviderService.portStatusChanged(linkDes.src().deviceId(), DefaultPortDescription.builder()
                         .withPortNumber(linkDes.src().port()).isEnabled(true).build());
        	}
        }
        if(dst.deviceId().toString().startsWith(Const.DEVICE_SCHEME)) {
        	if(checkIfNeedUpdatePort(dst)) {
                deviceProviderService.portStatusChanged(linkDes.dst().deviceId(), DefaultPortDescription.builder()
                        .withPortNumber(linkDes.dst().port()).isEnabled(true).build());
        	}
        }
		linkProviderService.linkDetected(linkDes);
	}
	
	private boolean checkIfNeedUpdatePort(ConnectPoint connectPoint) {
		if(deviceService.getPort(connectPoint) == null) {
			return true;
		}
		return false;
	}
	
	private void delLink(ConnectPoint src, ConnectPoint dst) {
		log.info("delLink, src={}, dst={}", src, dst);
		LinkDescription linkDes = new DefaultLinkDescription(src, dst, Link.Type.EDGE, false);
        if (linkService.getLink(linkDes.src(), linkDes.dst()) == null || linkProviderService == null) {
            return;
        }
        linkProviderService.linkVanished(linkDes);
	}
	
	//解析路由协议内容
	private void processPacketsToOrFromVMs(DynamicRoutingEvent event) {
		log.info("processPacketsToAndFromVMs, event={}", event);
		ConnectPoint connectPoint = event.subject().getConnectPoint();
		byte[] packetBytes = event.subject().getPacketBytes();
		try {
			Ethernet ethernet = Ethernet.deserializer().deserialize(packetBytes, 0, packetBytes.length);
			log.info("TopologyApp ethernet.getEtherType()={}", ethernet.getEtherType());
			//TODO 区分isis的802.3包
			String dstMac = ethernet.getDestinationMAC().toString();
			if("01:80:c2:00:00:14".equals(dstMac.toLowerCase()) 
					|| "01:80:c2:00:00:15".equals(dstMac.toLowerCase())
					|| "09:00:2b:00:00:05".equals(dstMac.toLowerCase())) {
				byte[] isisPacketBytes = Arrays.copyOfRange(ethernet.getPayload().serialize(), 3, ethernet.getPayload().serialize().length);
				isisProcess.processISISPacket(event, connectPoint, isisPacketBytes);
				return;
			}
			
			if(ethernet.getEtherType() == Ethernet.TYPE_IPV4) {
				IPv4 ipv4 = (IPv4) ethernet.getPayload();
				if(ipv4.getProtocol() == 0x59) {
					log.info("recieve ospfv2 packet");
					ospfv2Process.processOspfPacket(connectPoint, ipv4.getPayload().serialize());
				}
				return;
			}
			
			if(ethernet.getEtherType() == Ethernet.TYPE_IPV6) {
				IPv6 ipv6 = (IPv6) ethernet.getPayload();
				log.info("TopologyApp ipv6.getNextHeader()={}", ipv6.getNextHeader());
				if(ipv6.getNextHeader() == 0x59) {
					ospfv3Process.processOspfv3Packet(event, connectPoint, ipv6.getPayload().serialize());
				}
				return;
			}
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}

	@Override
	public void triggerProbe(DeviceId deviceId) {
		
	}

	@Override
	public void roleChanged(DeviceId deviceId, MastershipRole newRole) {
		
	}

	@Override
	public boolean isReachable(DeviceId deviceId) {
		//TODO 应为GUI主动调用，此处可考虑采用主动arp查询是否外部设备在线
		ExternalRouter externalRouter = externalRouterMap.get(deviceId);
		if(externalRouter != null) {
			return externalRouter.isReachable();
		}
		return false;
	}

	@Override
	public void changePortState(DeviceId deviceId, PortNumber portNumber, boolean enable) {
		
	}
	
	private void buildTopology() {
		log.info("buildTopology");
		try {
			ospfv2Process.setRouterAndLinkFromOspfv2(drDeviceSet, drLinkSet);
			ospfv3Process.setRouterAndLinkFromOspfv3(ospfv3DeviceSet, ospfv3LinkSet);
			isisProcess.setRouterAndLinkFromISIS(isisDeviceSet, isisLinkSet);
			addDeviceAndLink();
		} catch (Exception e) {
			log.error("buildTopology,{}", e.toString());
		}
	}
	
	private void addDeviceAndLink() {
		log.info("addDeviceAndLink, drDeviceSet={}, drLinkSet={}", drDeviceSet, drLinkSet);
		for(IpAddress routerId : drDeviceSet) {
			if(ospfv2Process.checkIfExtOSPFv2Device(routerId.toString())) {
				ExternalRouter externalRouter = new ExternalRouter(routerId.toString());
				if(externalRouterMap.get(externalRouter.getDeviceId()) == null) {
					externalRouter.setReachable(true);
					externalRouterMap.put(externalRouter.getDeviceId(), externalRouter);
					addRoute(externalRouter);
				}
			}
		}
		try {
			Thread.sleep(4000L);
		} catch (InterruptedException e) {
			log.error("addDeviceAndLink,{}", e.toString());
		}
		for(LinkObject linkObject : drLinkSet) {
			ConnectPoint src = getSrcConnectPointByLinkObjectForOSPFv2(linkObject);
			ConnectPoint dst = getDstConnectPointByLinkObjectForOSPFv2(linkObject);
			addLink(src, dst);
		}
		
		log.info("addDeviceAndLink, ospfv3DeviceSet={}, ospfv3LinkSet={}", ospfv3DeviceSet, ospfv3LinkSet);
		for(IpAddress routerId : ospfv3DeviceSet) {
			if(ospfv3Process.checkIfExtOSPFv3Device(routerId.toString())) {
				ExternalRouter externalRouter = new ExternalRouter(routerId.toString());
				if(externalRouterMap.get(externalRouter.getDeviceId()) == null) {
					externalRouter.setReachable(true);
					externalRouterMap.put(externalRouter.getDeviceId(), externalRouter);
					addRoute(externalRouter);
				}
			}
		}
		try {
			Thread.sleep(4000L);
		} catch (InterruptedException e) {
			log.error("addDeviceAndLink,{}", e.toString());
		}
		for(LinkObject linkObject : ospfv3LinkSet) {
			ConnectPoint src = ospfv3Process.getSrcConnectPointByLinkObject(linkObject);
			ConnectPoint dst = ospfv3Process.getDstConnectPointByLinkObject(linkObject);
			addLink(src, dst);
		}
		
		log.info("addDeviceAndLink, isisDeviceSet={}, isisLinkSet={}", isisDeviceSet, isisLinkSet);
		for(String systemId : isisDeviceSet) {
			if(isisProcess.checkIfExtISISDevice(systemId)) {
				ExternalRouter externalRouter = new ExternalRouter(systemId);
				if(externalRouterMap.get(externalRouter.getDeviceId()) == null) {
					externalRouter.setReachable(true);
					externalRouterMap.put(externalRouter.getDeviceId(), externalRouter);
					addRoute(externalRouter);
				}
			}
		}
		try {
			Thread.sleep(4000L);
		} catch (InterruptedException e) {
			log.error("addDeviceAndLink,{}", e.toString());
		}
		for(LinkObject linkObject : isisLinkSet) {
			ConnectPoint src = isisProcess.getConnectPoint(linkObject, true);
			ConnectPoint dst = isisProcess.getConnectPoint(linkObject, false);
			addLink(src, dst);
		}
	}
	
	private void dynamicRoutingTest() {
		log.info("dynamicRoutingTest");
		BufferedInputStream input = null;
		try {
			input = new BufferedInputStream(this.getClass().getClassLoader().getResourceAsStream("20201223-isis-ipv4-p2p.pcap"),32*1024*1024);
			byte[] fileId = new byte[24];
			if (input.read(fileId) < 24) {
				log.error("bad format!");
				return;
			}
			boolean completed = false;
			int num = 1;
			do {
				byte[] packetHeadBuf = new byte[16];
				if (input.read(packetHeadBuf) < 16) {
					completed = true;
					break;
				}
				int packetLength = getInt(packetHeadBuf, 12);
				log.info("dynamicRoutingTest, num={},packetLength={}", num, packetLength);
				num++;
				byte[] packetByte = new byte[packetLength];
				if (input.read(packetByte) < packetLength) {
					completed = true;
					break;
				}
				ConnectPoint connectPoint = new ConnectPoint(DeviceId.deviceId("test:01"), PortNumber.P0);
				DynamicRoutingPacket dynamicRoutingPacket = new DynamicRoutingPacket(connectPoint, packetByte);
				DynamicRoutingEvent dynamicRoutingEvent = new DynamicRoutingEvent(DynamicRoutingEvent.Type.PACKET_SENT, dynamicRoutingPacket);
				processPacketsToOrFromVMs(dynamicRoutingEvent);
			} while(!completed);
		} catch (Exception e) {
			e.printStackTrace();
			log.error("dynamicRoutingTest," + e.toString());
		} finally {
			if (input != null) {
				try {
					input.close();
				} catch (IOException e) {
					e.printStackTrace();
					log.error("dynamicRoutingTest," + e.toString());
				}
			}
		}
		
		log.info("dynamicRoutingTest, lsaMap={}", ospfv2Process.getLsaMap());
		log.info("dynamicRoutingTest, isisProcess.getisisL1Db()={}", isisProcess.getisisL1Db());
		log.info("dynamicRoutingTest, isisProcess.getisisL2Db()={}", isisProcess.getisisL2Db());
		log.info("dynamicRoutingTest, ospfv3Process.getOspfv3LsaMap={}", ospfv3Process.getOspfv3LsaMap());
	}
	
    public static int getInt(byte[] value,int offset){
		return (int)(((value[offset+1]&0x0FF)<<8)+(value[offset+0]&0x0FF));
    }
}