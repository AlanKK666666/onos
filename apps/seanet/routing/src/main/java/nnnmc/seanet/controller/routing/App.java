package nnnmc.seanet.controller.routing;

import nnnmc.seanet.controller.api.*;
import nnnmc.seanet.controller.routing.util.AppContextUtil;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.*;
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

import nnnmc.seanet.controller.routing.impl.InterfaceIcmpHandler;
import nnnmc.seanet.controller.routing.impl.InterfaceNeighbourHandler;
import nnnmc.seanet.controller.routing.impl.ReactiveRouting;
import org.onosproject.net.edge.EdgePortService;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;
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
import org.onosproject.net.device.DeviceService;
import org.onlab.packet.ndp.NeighborAdvertisement;
import org.onlab.packet.ndp.NeighborDiscoveryOptions;
import org.onlab.packet.ndp.RouterAdvertisement;
import org.onlab.util.Tools;
import org.onlab.packet.ndp.NeighborSolicitation;

import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.StreamSupport;

import static nnnmc.seanet.controller.routing.OsgiPropertyConstants.*;
import static org.onlab.util.Tools.groupedThreads;
import static com.google.common.base.Strings.isNullOrEmpty;

import nnnmc.seanet.controller.util.CheckDevice;
import org.onosproject.net.host.HostAdminService;

import nnnmc.seanet.controller.api.DeviceStatusEvent;
import nnnmc.seanet.controller.api.DeviceStatusListener;
import nnnmc.seanet.controller.api.DeviceStatusService;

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

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected HostAdminService hostAdminService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceStatusService deviceStatusService;


	private static final Set<Integer> TABLE_ID_SET = Sets.newHashSet(0, 4, 6, 11, 60, 61);
	private static final Set<Integer> TABLE_ID_SET_P4 = Sets.newHashSet(0, 1, 2, 4, 6, 11, 40, 41, 60, 61);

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
		if(!processedDeviceIdSet.contains(deviceId)){
			processedDeviceIdSet.add(deviceId);
		}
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

	private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
	private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();

	private InternalHostListener hostListener = new InternalHostListener();
	private InternalRibListener ribListener = new InternalRibListener();
	private InternalPacketProcessor processor = new InternalPacketProcessor();
	private PacketProcessor rsProcessor = new InternalRsPacketProcessor();
	private InternalDeviceStatusListener internalDeviceStatusListener = new InternalDeviceStatusListener();

	private class InternalPacketProcessor implements PacketProcessor {
		@Override
		public void process(PacketContext context) {
			InboundPacket pkt = context.inPacket();

			Ethernet ether = pkt.parsed();
			ConnectPoint ingressPort=pkt.receivedFrom();
			short vlanId = ether.getVlanID();
			DeviceId deviceId = ingressPort.deviceId();

			//只处理本业务对应的流表packetIn上来的包
			Optional<TableId> tableIdOptional = pkt.table();
			if (tableIdOptional.isPresent()) {
				TableId tableId = tableIdOptional.get();
				if (tableId instanceof IndexTableId) {
					IndexTableId indextableId = (IndexTableId) tableId;
					int tid = indextableId.id().intValue();

					if(CheckDevice.checkPof(deviceId)){
						if (!TABLE_ID_SET.contains(tid)) {
							log.debug("packetIn process: packet from table={}, no need to handle.", tid);
							return;
						}
					}else if(CheckDevice.checkP4(deviceId)){
						if (!TABLE_ID_SET_P4.contains(tid)) {
							log.debug("packetIn process: packet from table={}, no need to handle.", tid);
							return;
						}
					}else{
						return;
					}
				}
			}

			if(CheckDevice.checkPof(deviceId)){
				boolean state = fibService.getFibInstructionBlocksStoredStateByDeviceId(deviceId);

				if(!state) {
					log.debug("InternalPacketProcessor : state={}.",state);
					return;
				}
			}

			log.debug("pktin ingressPort = +++++++++"+ingressPort+"----ether ethType= "+ether.getEtherType()+"----ether sourceMAC= "
					+ether.getSourceMAC().toString()+"----ether destinationMAC= "+ether.getDestinationMAC().toString()+"----"+ether.toString());

			IPacket ip=ether.getPayload();
			IpAddress srcIpAddress = null;
			IPv4 ipv4Packet = null;
			IPv6 ipv6Packet = null;

			if (ether.getEtherType() == Ethernet.TYPE_IPV4) {
				ipv4Packet = (IPv4) ip;
				srcIpAddress = Ip4Address.valueOf(ipv4Packet.getSourceAddress());
			}else if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
				ipv6Packet = (IPv6) ip;
				srcIpAddress = Ip6Address.valueOf(ipv6Packet.getSourceAddress());
			}else {
				context.block();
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
//			fibService.withdrawByIpPrefix(deviceId, ip.toIpPrefix(),true);

			Interface egressInterface = interfaceService.getInterfacesByPort(host.location()).stream()
					.filter(intf -> (intf.connectPoint().deviceId().equals(host.location().deviceId()) && intf.ipAddressesList().stream()
							.anyMatch(ia -> (ia.subnetAddress().contains(ip)))))
					.findFirst().orElse(null);

			//host ip不属于所连接口ip的子网内，不下发表项
			if(egressInterface == null) {
				continue;
			}

			//rib:如果新加入的主机的Ip地址在路由表的下一条中，则重新下发对应的转发表项
			Collection<RibEntry> ribEntries = ribService.getRouteTableList(deviceId);
			for(RibEntry ribEntry : ribEntries) {

				if(ribEntry.nextHop() != null) {
					if(ip.equals(ribEntry.nextHop())) {
						//这里包括nexthop为ipv6的本地链路地址的情况
						priority = FibService.PRIORITY_OFFSET+ribEntry.prefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;

						//p4不能覆盖同样cookie的表项，需要先删除再添加
						if(CheckDevice.checkP4(deviceId)){
							fibService.withdrawByIpPrefix(deviceId, ribEntry.prefix(),false);
						}

						//匹配默认路由对应的表项进行转发的数据包
						if((ribEntry.prefix().isIp4()&&ribEntry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV4)) ||
								(ribEntry.prefix().isIp6()&&ribEntry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV6))) {

							Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(ribEntry.deviceId());
							for (Interface intf : intfs) {

								fibService.submit(intf.connectPoint(), ribEntry.prefix(), egressInterface, host.mac(), priority, false);
							}

						}else{
							fibService.submit(new ConnectPoint(deviceId, PortNumber.ANY),ribEntry.prefix(), egressInterface, host.mac(),priority,false);
						}

					}
				}
			}

			//host:只下发与该台seanet交换机上host.location()所在的intf在同一子网的或者是链路地址的主机路由
			Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
			for (Interface intf : intfs) {
				if(host.location().equals(intf.connectPoint())) {
					List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
					if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
						//应避免情况：其他主机配置本台seanet交换机接口intf上的Ip地址，然后触发转发表项
						if (intfIpAddresses.stream().anyMatch(ia -> ia.subnetAddress().contains(ip) && (!ia.ipAddress().equals(ip))) || ip.isLinkLocal()) {
							priority = FibService.FIBTABLE_BASEENTRY_PRIORITY + ip.toIpPrefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
							//ae发的包特殊处理：当收到vlan/qinq的包调用submit函数，下发转发表项时，同时下发不带vlan的对应表项
							fibService.submit(new ConnectPoint(deviceId, PortNumber.ANY), ip.toIpPrefix(), egressInterface, host.mac(), priority,true);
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
				fibService.withdrawByIpPrefix(host.location().deviceId(), ip.toIpPrefix(),true);
			}

		}catch(Exception e) {
			log.error(e.getMessage(),e);
		}

	}

	/**
	 * 根据IP地址删除路由表
	 * @param deviceId		设备ID
	 * @param delIps		需要删除的IP列表
	 */
	private void uninstallRouteTable(DeviceId deviceId, Set<IpAddress> delIps) {
		for(IpAddress ip : delIps) {
			//包括ipv6的本地链路地址
			fibService.withdrawByIpPrefix(deviceId, ip.toIpPrefix(),true);
		}
	}

	/**
	 * installRouteTable
	 * @param entry entry
	 */
	private void installRouteTable(RibEntry entry) {
		log.debug("installRouteTable(entry), deiviceId:" + entry.deviceId() + " entry = " + entry.toString());

		int priority = FibService.PRIORITY_OFFSET + entry.prefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
		Interface egressInterface = null;

		if (entry.nextHop() == null) {
			egressInterface = interfaceService.getInterfaces()
					.stream()
					.filter(intf -> intf.connectPoint().deviceId().equals(entry.deviceId()) && (intf.ipAddressesList()
							.stream()
							.anyMatch(intfIp -> intfIp.subnetAddress().contains(entry.prefix()))))
					.findFirst().orElse(null);

			if (egressInterface == null) {
				log.error("installRouteTable: egressInterface == null!!!!");
				return;
			}

			fibService.submit(new ConnectPoint(entry.deviceId(), PortNumber.ANY), entry.prefix(), egressInterface, null, priority, false);

		} else {
			//other sw
			Host otherSW = hostService.getHostsByIp(entry.nextHop()).stream().filter(host -> host.location().deviceId().equals(entry.deviceId())).findFirst().orElse(null);

			//默认每隔300s 轮询一次，发送arp或ndp请求
			if (getProcessStatusByDeviceId(entry.deviceId())) {
//				log.info("------------------------ already exist -----------------------");
				startMonitoringIpTimerTask.execute(entry.deviceId(), entry.nextHop());
			} else {
				TimerTask startMonitoringIpTask = startMonitoringIpTimerTask.new Task(entry.deviceId(), entry.nextHop());
//				log.info("---------------------------startMonitoringIpTask, deiviceId:"+entry.deviceId()+" entry = "+entry.toString());
				scheduledExecutor.scheduleAtFixedRate(startMonitoringIpTask, 5, executionInterval, TimeUnit.SECONDS);
				alreadyProcessedSetAdd(entry.deviceId());
			}

			//drop
			fibService.submit(new ConnectPoint(entry.deviceId(), PortNumber.ANY), entry.prefix(), null, null, priority, false);

			if ((otherSW != null) && (otherSW.mac() != null)) {

				Interface egressintf = interfaceService.getInterfacesByPort(otherSW.location()).stream()
						.filter(intf -> (intf.connectPoint().deviceId().equals(otherSW.location().deviceId()) && intf.ipAddressesList().stream()
								.anyMatch(ia -> (ia.subnetAddress().contains(entry.nextHop())))))
						.findFirst().orElse(null);

				//p4不能覆盖同样cookie的表项，需要先删除再添加
				if (CheckDevice.checkP4(entry.deviceId())) {
					fibService.withdrawByIpPrefix(entry.deviceId(), entry.prefix(), false);
				}

				//除ae发来的包外，匹配默认路由对应的表项进行转发的数据包，其目的Mac必须是本机
				if ((entry.prefix().isIp4() && entry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV4)) ||
						(entry.prefix().isIp6() && entry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV6))) {

					Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(entry.deviceId());
					for (Interface intf : intfs) {
						fibService.submit(intf.connectPoint(), entry.prefix(), egressintf, otherSW.mac(), priority, false);
					}
				} else {
					fibService.submit(new ConnectPoint(entry.deviceId(), PortNumber.ANY), entry.prefix(), egressintf, otherSW.mac(), priority, false);

				}

			}
		}
	}

	private void uninstallRouteTable(RibEntry entry){
		if(entry != null) {
			fibService.withdrawByIpPrefix(entry.deviceId(), entry.prefix(),false);
		}
	}


	/**
	 * installRouteTable
	 *
	 * @param deviceId     deviceId
	 * @param sleepInstall 是否需要延迟几秒后再install
	 */
	private void installRouteTable(DeviceId deviceId, boolean sleepInstall) {
		if (sleepInstall) {
			log.info("sleep 5s.waiting for device ready.deviceId:{}", deviceId);
			Tools.delay(5000);
		}
		ribService.getRouteTableList(deviceId).stream().forEach(entry -> installRouteTable(entry));
	}

	private void installRouteTable(DeviceId deviceId){
		installRouteTable(deviceId,false);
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
			//删除lpm表中的表项
			for(InterfaceIpAddress addr:intf.ipAddressesList()) {
				IpAddress ip = addr.ipAddress();

				//self
				for(RibEntry entry : ribService.getRouteTableList(deviceId)) {
					if(deviceId.equals(entry.deviceId())&&((entry.prefix().contains(ip)) || (entry.nextHop()!=null && entry.nextHop().equals(ip)))) {
						uninstallRouteTable(entry);
					}
				}

			}

			//根据与intf连接的host删除host表中的表项
			Set<Host> hosts = hostService.getConnectedHosts(intf.connectPoint());
			for(Host host : hosts){
				if(host.vlan().id().shortValue() != intf.vlan().id().shortValue()) {
					log.info("host.vlan().id():{} != intf.vlan().id().shortValue():{}",host.vlan().id().shortValue(),intf.vlan().id().shortValue());
					return;
				}

				if(host.ipAddresses().isEmpty()) {
					log.info("host.ipAddresses().isEmpty().");
					return;
				}
				//将设备从store删除，引发host_remove事件，删除对应表项
				hostAdminService.removeHost(host.id());
			}
		}
	}



	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.routing");
		local = clusterService.getLocalNode().id();
		AppContextUtil.setAppId(appId, local);

		componentConfigService.registerProperties(getClass());
		modified(context);

		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/routing", "build-%d", log));
		scheduledExecutor = Executors.newScheduledThreadPool(1);

		deviceFlowTableService.addListener(deviceFlowTableListener);
		ribService.addListener(ribListener);

		interfaceNeighbourHandler=new InterfaceNeighbourHandler(interfaceService,fibService);
		startMonitoringIpTimerTask=new StartMonitoringIpTimerTask(interfaceService,packetService);
		reactiveRouting=new ReactiveRouting(interfaceService,hostService,fibService);
		interfaceIcmpHandler=new InterfaceIcmpHandler(interfaceService,packetService,hostService,interfaceNeighbourHandler);

		interfaceService.addListener(interfaceListener);
		interfaceService.getInterfaces().forEach(
				intf -> {
					neighbourService.registerNeighbourHandler(intf, interfaceNeighbourHandler, appId);

				}
		);

		//higher than NeighbourResolutionManager
		packetService.addProcessor(processor, PacketProcessor.director(100));

		packetService.addProcessor(rsProcessor, PacketProcessor.director(100));

		hostService.addListener(hostListener);
		deviceStatusService.addListener(internalDeviceStatusListener);

		initDevices();

		sendRAExecutor = Executors.newSingleThreadScheduledExecutor(groupedThreads("onos/seanet/routingApp", "%d", log));
		sendRAExecutor.scheduleAtFixedRate(() -> sendRA(), 30*1000L, SEND_RA_INTERVAL, TimeUnit.MILLISECONDS);

		log.debug("activate");
	}

	/**
	 * 设备初始化
	 */
	private void initDevices() {
		//设备与设备之间没有依赖，使用并行stream理论上可以提升性能
		StreamSupport
				.stream(deviceService.getAvailableDevices().spliterator(), true)
				.forEach(device -> {
					DeviceId deviceId = device.id();
					log.debug("routing APP : deviceId={}, allFibInstructionBlocksStored()={}.", deviceId, fibService.getFibInstructionBlocksStoredStateByDeviceId(deviceId));
					if (AppContextUtil.isSameNode(mastershipService.getMasterFor(deviceId))) {
						initDevice(deviceId);
					}
				});
	}

	private void initDevice(DeviceId deviceId) {
		setDefaultStatusByDeviceId(deviceId);
		if (CheckDevice.checkPof(deviceId)) {
			if (fibService.getFibInstructionBlocksStoredStateByDeviceId(deviceId)) {
				installAllRouteTable(deviceId);
			}
		} else if (CheckDevice.checkP4(deviceId)) {
			//rib 下发从控制台配置的路由表项
			installAllRouteTable(deviceId);
		}
	}

	/**
	 * installRouteTable<br><br>
	 * 1.rib<br>
	 * 2.interface<br>
	 * 3.host
	 *
	 * @param deviceId deviceId
	 */
	private void installAllRouteTable(DeviceId deviceId) {
		//rib 下发从控制台配置的路由表项
		installRouteTable(deviceId);
		//interface
		Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
		for (Interface intf : intfs) {
			installRouteTable(intf);
		}
		//host
		for (Host host : hostService.getHosts()) {
			if (host.location().deviceId().equals(deviceId)) {
				installRouteTable(host);
			}
		}
	}


	@Deactivate
	public void deactivate(ComponentContext context) {

		sendRAExecutor.shutdownNow();

		hostService.removeListener(hostListener);

		packetService.removeProcessor(rsProcessor);
		packetService.removeProcessor(processor);

		interfaceService.removeListener(interfaceListener);
		ribService.removeListener(ribListener);
		deviceFlowTableService.removeListener(deviceFlowTableListener);
		deviceStatusService.removeListener(internalDeviceStatusListener);
		neighbourService.unregisterNeighbourHandlers(appId);

		componentConfigService.unregisterProperties(getClass(), false);

		executor.shutdownNow();
		scheduledExecutor.shutdownNow();
		processedDeviceIdSet.clear();

		log.debug("deactivate");
	}

	private void sendRA() {
		log.info("routing APP sendRA");
		try {
			for (Device device : deviceService.getAvailableDevices()) {
				DeviceId deviceId = device.id();
				NodeId master = mastershipService.getMasterFor(deviceId);

				log.debug("routing APP : deviceId={}, local={}, master={}",deviceId, local, master);
				if (Objects.equals(local, master)) {
					Set<Interface> intfSets = interfaceService.getInterfaces();
					for(Interface intf : intfSets) {
						for(InterfaceIpAddress interfaceIpAddress : intf.ipAddressesList()) {
							if(interfaceIpAddress.ipAddress().isIp6()) {
								ConnectPoint connectPoint = intf.connectPoint();
								log.debug("send ra connectPoint={}", connectPoint);

								RouterAdvertisement ra = new RouterAdvertisement();
								ra.setCurrentHopLimit((byte) 64);
								ra.setMFlag((byte) 0x01);
								ra.setOFlag((byte) 0x01);
								ra.setRouterLifetime((short) 1800);
								ra.setReachableTime(0);
								ra.setRetransmitTimer(0);


								// Option : Source link-layer address.
								byte[] optionBuffer = new byte[RA_OPTIONS_BUFFER_SIZE];
								ByteBuffer option = ByteBuffer.wrap(optionBuffer);
								MacAddress macAddress = intf.mac();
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
								List<InterfaceIpAddress> ipList = intf.ipAddressesList();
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
								ipv6.setDestinationAddress(Ip6Address.valueOf("ff02::1").toOctets());
								ipv6.setSourceAddress(IPv6.getLinkLocalAddress(macAddress.toBytes()));
								ipv6.setNextHeader(IPv6.PROTOCOL_ICMP6);
								ipv6.setHopLimit((byte) 0xff);
								ipv6.setTrafficClass((byte) 0x00);
								ipv6.setPayload(icmpv6);

								// Ethernet header filling.
								Ethernet ethernet = new Ethernet();
								ethernet.setDestinationMACAddress(MacAddress.valueOf("33:33:00:00:00:01"));
								ethernet.setSourceMACAddress(macAddress.toBytes());
								ethernet.setEtherType(Ethernet.TYPE_IPV6);
								ethernet.setVlanID(intf.vlan().toShort());
								ethernet.setPayload(ipv6);
								ethernet.setPad(false);

								// Flush out PACKET_OUT.
								ByteBuffer stream = ByteBuffer.wrap(ethernet.serialize());
								TrafficTreatment treatment = DefaultTrafficTreatment.builder().setOutput(connectPoint.port()).build();
								OutboundPacket packet = new DefaultOutboundPacket(connectPoint.deviceId(), treatment, stream);
								packetService.emit(packet);
								log.debug("Transmitted Router Advertisement on {}", connectPoint);
							}
						}
					}
				}
			}
		} catch (Exception e) {
			log.error("routing APP error");
			log.error(e.getMessage(), e);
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

		NodeId master = mastershipService.getMasterFor(deviceId);
		log.info("routing DeviceFlowTableEvent : event={},  event.type()={}, local={}, master={}.", event.subject(), event.type(), local, master);

		switch (event.type()) {
			case ACTIVED: {
				if (Objects.equals(local, master)) {
					//设备上线，没有add过的话add一份，设备下线时不需要remove，防止定时器反复执行
					//	alreadyProcessedSetAdd(deviceId);
					//setDefaultStatusByDeviceId(deviceId);
					//p4在设备上线时下发表项，pof在建表结束下完指令块下表项
					if (CheckDevice.checkP4(deviceId)) {
						//rib
						installRouteTable(deviceId, true);
						//host
						for (Host host : hostService.getHosts()) {
							if (host.location().deviceId().equals(deviceId)) {
								installRouteTable(host);
							}
						}
						//	alreadyProcessedSetAdd(deviceId);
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
		log.debug("------------------------deviceid:{},type:{}.",deviceId.toString(),event.type().toString());
		if(CheckDevice.checkPof(deviceId)) {

			boolean state = fibService.getFibInstructionBlocksStoredStateByDeviceId(deviceId);
			log.debug("InterfaceEvent : deviceId={}, event.type()={}, event.subject(), state={}.", deviceId, event.type(), event.subject(), state);

			if (!state) {
				log.info("InternalInterfaceListener : state={}.", state);
				return;
			}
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
					removeHostbyIntf(event.subject());
				}
			}
			break;

			default:
				break;
		}

	}

	private void removeHostbyIntf(Interface intf){
		Set<Host> hosts = hostService.getConnectedHosts(intf.connectPoint());
		for(Host host : hosts){
			hostAdminService.removeHost(host.id());
		}
	}

	private void updateHost(Host host, Host preHost, DeviceId deviceId){
		//删除主机中不包括的旧地址，包括主机表项和下一跳含有该地址表项。
		for(IpAddress ip: preHost.ipAddresses()) {
			if(!host.ipAddresses().contains(ip)) {
//				log.info("---------------------------- remove old ip -------------------------");
				//删除主机表项
				fibService.withdrawByIpPrefix(deviceId, ip.toIpPrefix(),true);
				//rib:如果删除的主机的Ip地址在路由表的下一条中，则要删除该表项
				Collection<RibEntry> ribEntries = ribService.getRouteTableList(deviceId);
				for(RibEntry ribEntry : ribEntries) {
					if(ribEntry.nextHop() != null) {
						if(ip.equals(ribEntry.nextHop())) {
							fibService.withdrawByIpPrefix(deviceId, ribEntry.prefix(),false);
						}
					}
				}
			}
		}

		for(IpAddress ip: host.ipAddresses()) {
			//添加主机中存在的新地址
			if(!preHost.ipAddresses().contains(ip)) {
//				log.info("------------------------- add new ip -------------------------");
				int priority = 0;
				Interface egressInterface = interfaceService.getInterfacesByPort(host.location()).stream()
						.filter(intf -> (intf.connectPoint().deviceId().equals(host.location().deviceId()) && intf.ipAddressesList().stream()
								.anyMatch(ia -> (ia.subnetAddress().contains(ip)))))
						.findFirst().orElse(null);
				//新ip不在接口子网内则跳过
				if(egressInterface == null) {
					continue;
				}
				//添加下一跳路由中含有该ip的表项
				Collection<RibEntry> ribEntries = ribService.getRouteTableList(deviceId);
				for(RibEntry ribEntry : ribEntries) {
					if(ribEntry.nextHop() != null) {
						if(ip.equals(ribEntry.nextHop())) {
							//这里包括nexthop为ipv6的本地链路地址的情况

							priority = FibService.PRIORITY_OFFSET+ribEntry.prefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;

							//p4不能覆盖同样cookie的表项，需要先删除再添加
							if(CheckDevice.checkP4(deviceId)){
								fibService.withdrawByIpPrefix(deviceId, ribEntry.prefix(),false);
							}

							//匹配默认路由对应的表项进行转发的数据包
							if((ribEntry.prefix().isIp4()&&ribEntry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV4)) ||
									(ribEntry.prefix().isIp6()&&ribEntry.prefix().toString().equals(FibService.DEFAULT_ROUTE_IPV6))) {

								Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(ribEntry.deviceId());
								for (Interface intf : intfs) {

									fibService.submit(intf.connectPoint(), ribEntry.prefix(), egressInterface, host.mac(), priority, false);
								}

							}else{
								fibService.submit(new ConnectPoint(deviceId, PortNumber.ANY),ribEntry.prefix(), egressInterface, host.mac(),priority,false);
							}

						}
					}
				}
				//添加主机表项
				priority = FibService.FIBTABLE_BASEENTRY_PRIORITY + ip.toIpPrefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;
				fibService.submit(new ConnectPoint(deviceId, PortNumber.ANY), ip.toIpPrefix(), egressInterface, host.mac(), priority,true);
			}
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
		if(CheckDevice.checkPof(deviceId)) {

			boolean state = fibService.getFibInstructionBlocksStoredStateByDeviceId(deviceId);
			log.info("HostEvent : deviceId={}, event.type()={}, host={},state={}.", deviceId, event.type(), event.subject(), state);

			if (!state) {
				log.debug("InternalHostListener : state={}.", state);
				return;
			}
		}
		switch (event.type()) {
			case HOST_ADDED:
			{
				NodeId master = mastershipService.getMasterFor(deviceId);
				if (Objects.equals(local, master)) {
					//hostservice 检查该ip是否已有host，且location是否相同，mac是否不同，是则为host mac修改
					Set<IpAddress> ipAddresses = event.subject().ipAddresses();
					Set<Host> hosts2Remove = Sets.newHashSet();
					for(IpAddress ip : ipAddresses){
						Set<Host> hosts = hostAdminService.getHostsByIp(ip);
						for(Host host : hosts){
							if(host.ipAddresses().contains(ip) && host.mac() != event.subject().mac()
									&& host.location().equals(event.subject().location())){
								//该host与新增hostip相同位置相同但mac不同,认为该ip的mac变动，删除该host
								hosts2Remove.add(host);
								log.info("remove host: host={}.", host);
							}
						}
					}
					for(Host host : hosts2Remove){
						hostAdminService.removeHost(host.id());
						//log.info("host removed : host={}.", host);
					}

					//Modify the host's macAddress: type is HOST_ADDED.
					installRouteTable(event.subject());
				}
			}
			break;

			case HOST_REMOVED:
			{
				NodeId master = mastershipService.getMasterFor(deviceId);
				if (Objects.equals(local, master)) {
					//如果是mac修改导致的host删除 不删表项;只在该location不包含带有该ip的host时删除表项
					Set<IpAddress> ipAddresses = event.subject().ipAddresses();
					Set<IpAddress> delIpAddress = new HashSet<>();
					for(IpAddress ip : ipAddresses){
						Set<Host> sameIpHosts = hostAdminService.getHostsByIp(ip);
						if(sameIpHosts.isEmpty()){
							// 根据IP没有找到host，表示需要删除这个IP
							delIpAddress.add(ip);
						} else {
							//有同IP的host，检查是否同location， 如果location相同，代表这个IP不需要处理
							int cnt = 0;
							for(Host sameIpHost : sameIpHosts){
								if(sameIpHost.location().equals(event.subject().location())){
									//找到同ip 同location host
									break;
								}
								cnt++;
							}
							// 所有IP相同的host都是不同位置的，该IP需要删除表项
							if (cnt == sameIpHosts.size()) {
								delIpAddress.add(ip);
							}
						}
					}
					if(CollectionUtils.isNotEmpty(delIpAddress)){
						uninstallRouteTable(event.subject().location().deviceId(), delIpAddress);
					}
				}
			}
			break;

			case HOST_UPDATED:
			{
				//host_update事件只支持ip的修改，mac修改认为是新增了主机
				NodeId master = mastershipService.getMasterFor(deviceId);
				if (Objects.equals(local, master)) {
					// 支持mac地址修改的情况
					Host newHost = event.subject();
					Set<IpAddress> ipAddressList = newHost.ipAddresses();
					for (IpAddress ip : ipAddressList) {
						Set<Host> sameIpHosts = hostAdminService.getHostsByIp(ip);
						if (CollectionUtils.isEmpty(sameIpHosts)) {
							continue;
						}
						for (Host host : sameIpHosts) {
							// IP location相同，但是mac不同，表示该host已经被修改了mac地址，需要删除该host
							if (host.ipAddresses().contains(ip)
									&& host.location().equals(newHost.location())
									&& (!host.mac().equals(newHost.mac()))) {
								log.info("remove host when HOST_UPDATED, host={}", host);
								hostAdminService.removeHost(host.id());
								uninstallRouteTable(host);
							}
						}
					}
					// 支持IP地址修改的情况
					updateHost(event.subject(), event.prevSubject(), deviceId);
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
		if (CheckDevice.checkPof(deviceId)) {

			boolean state = fibService.getFibInstructionBlocksStoredStateByDeviceId(deviceId);

			log.info("InternalRibListener : deviceId={}, event.type()={}, state={}.", deviceId, event.type(), state);

			if (!state) {
				log.debug("InternalRibListener : state={}.", state);
				return;
			}
		}

		switch (event.type()) {
			case ROUTE_ADDED: {
				NodeId master = mastershipService.getMasterFor(deviceId);

				if (Objects.equals(local, master)) {
					installRouteTable(event.subject());
				}

			}
			break;
			case ROUTE_UPDATED: {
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
			case ROUTE_REMOVED: {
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



	private class InternalDeviceStatusListener implements DeviceStatusListener {
		@Override
		public void event(DeviceStatusEvent event) {
			executor.execute(() -> processDeviceStatusEvent(event));
		}
	}

	private void processDeviceStatusEvent(DeviceStatusEvent event) {
		log.info("processDeviceStatusEvent, DeviceStatusEvent={}", event);
		NodeId master = mastershipService.getMasterFor(event.subject());
		log.info("processDeviceStatusEvent, device={}, master={}, local={}", event.subject(), master, local);
		DeviceId deviceId = event.subject();
		if(!CheckDevice.checkPof(deviceId)){
			return;
		}
		if(Objects.equals(local, master)) {
			switch(event.type()) {
				case READY:
					// rib 下发从控制台配置的路由表项
					log.info("------------------------- {} processDeviceStatusEvent For RoutingApp.", deviceId);
					installRouteTable(deviceId, true);

					// host
					for (Host host : hostService.getHosts()) {
						if (host.location().deviceId().equals(deviceId)) {
							installRouteTable(host);
						}
					}

					break;
				default:
					break;
			}
		}
	}

	private class InternalRsPacketProcessor implements PacketProcessor {

		@Override
		public void process(PacketContext context) {
			if(respondRs) {
				processPacket(context);
			}
		}
		private byte[] getMcastIP(byte[] addressArray){
			byte[] address = new byte[16];
			address[0]=(byte)0xFF;
			address[1]=0x02;
			address[2]=0x00;
			address[3]=0x00;
			address[4]=0x00;
			address[5]=0x00;
			address[6]=0x00;
			address[7]=0x00;
			address[8]=0x00;
			address[9]=0x00;
			address[10]=0x00;
			address[11]=0x01;
			address[12]=(byte)0xFF;
			address[13]=addressArray[addressArray.length-3];
			address[14]=addressArray[addressArray.length-2];
			address[15]=addressArray[addressArray.length-1];

			return address;
		}

		private void processPacket(PacketContext context) {
			try {
				InboundPacket pkt = context.inPacket();


				ConnectPoint ingressPort=pkt.receivedFrom();

				DeviceId deviceId = ingressPort.deviceId();

//				if(CheckDevice.checkPof(deviceId)){
//					return;
//				}
				//table-id过滤
				Optional<TableId> tableIdOptional = pkt.table();
				if (tableIdOptional.isPresent()) {
					TableId tableId = tableIdOptional.get();
					if (tableId instanceof IndexTableId) {
						IndexTableId indextableId = (IndexTableId) tableId;
						int tid = indextableId.id().intValue();

						if ((CheckDevice.checkPof(deviceId) && TABLE_ID_SET.contains(tid)) || (CheckDevice.checkP4(deviceId) && TABLE_ID_SET_P4.contains(tid))) {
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
						} else {
							log.debug("packetIn process: packet from table={}, no need to handle.", tid);
						}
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

			byte[] localLinkMcastIPBytes = getMcastIP(localIpAdressBytes);
			IpAddress localLinkMcastIP = IpAddress.valueOf(IpAddress.Version.INET6, localLinkMcastIPBytes);

			ICMP6 rsvIcmpv6 = (ICMP6) rsvIpv6.getPayload();
			NeighborSolicitation nsol = (NeighborSolicitation) rsvIcmpv6.getPayload();
			IpAddress target = Ip6Address.valueOf(nsol.getTargetAddress());
			IpAddress dstIp = Ip6Address.valueOf(rsvIpv6.getDestinationAddress());
			log.debug("processIcmpv6Ns, localIPAdress={}, target={}, dstIp={}", localIPAdress, target, dstIp);
			if(localIPAdress.equals(target) && (localIPAdress.equals(dstIp) || localLinkMcastIP.equals(dstIp))) {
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
