package nnnmc.seanet.controller.gateway;

import nnnmc.seanet.controller.rib.RibApp;
import nnnmc.seanet.controller.rib.RibConfig;
import org.onlab.util.Tools;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.osgi.service.component.ComponentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;

import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip4Prefix;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.Ip6Prefix;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;

import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageActions;
import org.onosproject.net.neighbour.NeighbourMessageContext;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.PortNumber;
import org.onosproject.net.config.ConfigFactory;
import org.onosproject.net.config.NetworkConfigEvent;
import org.onosproject.net.config.NetworkConfigListener;
import org.onosproject.net.config.NetworkConfigRegistry;
import org.onosproject.net.config.NetworkConfigService;
import org.onosproject.net.config.basics.SubjectFactories;

import java.util.Set;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Objects;
import java.util.Optional;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

import javax.xml.crypto.Data;

import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import static org.onlab.packet.ICMP6.NEIGHBOR_ADVERTISEMENT;
import static org.onlab.packet.ICMP6.NEIGHBOR_SOLICITATION;
import static org.onlab.util.Tools.groupedThreads;

import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;

import com.google.common.collect.Lists;

import nnnmc.seanet.controller.api.DeviceStatusEvent;
import nnnmc.seanet.controller.api.DeviceStatusListener;
import nnnmc.seanet.controller.api.DeviceStatusService;
import nnnmc.seanet.controller.api.FibService;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.api.GateWayIpAdminService;
import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.controller.util.GetHexStr;
import nnnmc.seanet.controller.util.GetIpNetmask;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.net.flow.instructions.ExtensionTreatment;


@Component(immediate = true, enabled = true)
@Service
public class GateWayApp implements GateWayIpAdminService {

	private final Logger log = LoggerFactory.getLogger(getClass());

	protected ApplicationId appId;

	private NodeId local;

	private Map<DeviceId, Set<Interface>> gateMap =Maps.newConcurrentMap();
	private Map<Interface, String> typeMap =Maps.newConcurrentMap();


	private ExecutorService executor;

	private static final String CDN = "cdn";
	private static final String PE = "pe";

	private static final int BASE_PRIORITY = 3500;
	private static final int BASE_GATEWAY_PRIORITY = 5000;
	private static final int FIB_PRIORITY = BASE_GATEWAY_PRIORITY+128 * FibService.PRIORITY_MULTIPLIER;

	private static final Set<Integer> TABLE_ID_SET = Sets.newHashSet(0, 4, 6);

	private static final Class<GateWayConfig> GATEWAY_CONFIG_CLASS = GateWayConfig.class;

	private static final int VLAN = 0x8100;
	private static final int IPV4 = 0x0800;
	private static final int IPV6 = 0x86dd;
	private static final int ARP = 0x0806;
	private static final int ICMPv6 = 0x3A;
	private static final int ICMPv4 = 0x01;

	private static final int VLAN_OFFSET=18;

	private static final int Table6InsBlockForLocallinkAndGlobalIP = 1;
	private static final int Table6InsBlockForMcast = 2;
	private static final int Table6InsBlockForOspfv3 = 3;
	private static final int Table6InsBlockForDhcpv6Request = 4;

	private int ethTableId = 0;
	private int ipv6TableId = 6;
	private int ipv4TableId = 4;
	private int fibTableId = 60;
	private int fibV4TableId = 61;


	private InternalDeviceStatusListener internalDeviceStatusListener = new InternalDeviceStatusListener();
	private InternalDeviceListener deviceListener = new InternalDeviceListener();

	private FlowRuleCache instructionBlockSentCache=new FlowRuleCache();
	private FlowRuleCache flowEntrySentCache=new FlowRuleCache();

	private InternalPacketProcessor processor = new InternalPacketProcessor();

	private NeighbourMessageActions actions;

	private final ConfigFactory<ApplicationId, GateWayConfig> GateWayConfigFactory =
			new ConfigFactory<ApplicationId, GateWayConfig>(
					SubjectFactories.APP_SUBJECT_FACTORY,
					GATEWAY_CONFIG_CLASS, "gatewayConfig", true) {
				@Override
				public GateWayConfig createConfig() {
					return new GateWayConfig();
				}
			};

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected FlowRuleService flowRuleService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected MastershipService mastershipService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ClusterService clusterService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceService deviceService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceStatusService deviceStatusService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected PacketService packetService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected FibService fibService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected NetworkConfigRegistry netcfgRegistry;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected NetworkConfigService netcfgService;

	@Activate
	public void activate(ComponentContext context) {

		log.info("gateway config activate. Updated 23/3/20");
		appId = coreService.registerApplication("org.onosproject.gateway");
		local = clusterService.getLocalNode().id();
		netcfgRegistry.registerConfigFactory(GateWayConfigFactory);
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/gateway", "build-%d", log));


		deviceStatusService.addListener(internalDeviceStatusListener);
		deviceService.addListener(deviceListener);

		packetService.addProcessor(processor, PacketProcessor.director(100));

		actions = new DefaultNeighbourMessageActions(packetService);
//		cleanConfig();

		executor.execute(() -> loadConfig());
	}


	@Deactivate
	public void deactivate(ComponentContext context) {
		log.info("deactivate");
		//del all
		for(DeviceId device : gateMap.keySet()) {
			delAllFlowRules(device);
		}
		//remove listener
		deviceStatusService.removeListener(internalDeviceStatusListener);
		deviceService.removeListener(deviceListener);

		netcfgRegistry.unregisterConfigFactory(GateWayConfigFactory);

		packetService.removeProcessor(processor);

		executor.shutdownNow();
	}

	@Override
	public String test() {
		return "interface test";
	}

	public void cleanConfig() {
		//		load config
		log.info("start loading config");
		GateWayConfig gateWayConfig = netcfgService.getConfig(appId, GATEWAY_CONFIG_CLASS);
		netcfgService.removeConfig(appId, GATEWAY_CONFIG_CLASS);

	}

	public void loadConfig() {
		//		load config
		log.info("start loading config");
		Tools.delay(1000);
		GateWayConfig gateWayConfig = netcfgService.getConfig(appId, GATEWAY_CONFIG_CLASS);
		log.debug("{}",gateWayConfig);
		if(gateWayConfig != null) {
			Set<GateWayEntry> sets = gateWayConfig.getAll();
			for(GateWayEntry gateWayEntry : sets) {
				String[] ips = null;
				if(gateWayEntry.getIps() != "null") {
					ips =gateWayEntry.getIps().split(" ");
				}

				log.info("load config: "+Arrays.toString(ips)+" "+gateWayEntry.toString());


				List<InterfaceIpAddress> ipAddresses = Lists.newArrayList();
				if (ips != null) {
					for (String strIp : ips) {

						ipAddresses.add(InterfaceIpAddress.valueOf(strIp));
					}
				}

				Interface intf = new Interface(gateWayEntry.getName(),
						ConnectPoint.deviceConnectPoint(gateWayEntry.getConnectionPoint()),
						ipAddresses, MacAddress.valueOf(gateWayEntry.getMac()), gateWayEntry.getVlan());

				addGateWay(intf,gateWayEntry.getType());
			}
		}
	}

	@Override
	public DeviceId getDeviceByIp(IpAddress ip) {
		for(DeviceId device : gateMap.keySet()) {
			for(Interface gate : gateMap.get(device)) {
				for(InterfaceIpAddress intfIp : gate.ipAddressesList()) {
					if(intfIp.ipAddress().equals(ip)) {
						return device;
					}
				}
			}
		}
		return null;
	}

	public Set<Interface> getGateWay(DeviceId deviceId) {
		return gateMap.get(deviceId);
	}


	public String addGateWay(Interface gateWay, String type) {
		gateMap.putIfAbsent(gateWay.connectPoint().deviceId(), new HashSet<>());
		if(gateMap.get(gateWay.connectPoint().deviceId()).add(gateWay)) {
			typeMap.putIfAbsent(gateWay,type);
			DeviceId deviceId = gateWay.connectPoint().deviceId();
			NodeId master = mastershipService.getMasterFor(deviceId);
			if(deviceService.isAvailable(deviceId) && Objects.equals(local, master)){
				addGateRules(deviceId, gateWay, type);
			}
			String ips = null;
			for(InterfaceIpAddress ip : gateWay.ipAddressesList()) {
				if(null!=ips) {
					ips=ips+" "+ip.toString();
				}else {
					ips = ip.toString();
				}

			}

			GateWayEntry gateWayEntry = new GateWayEntry(gateWay.vlan(), gateWay.name(),gateWay.mac().toString(), gateWay.connectPoint().deviceId().toString()+"/"+gateWay.connectPoint().port().toString(), type, ips);
			log.debug(gateWayEntry.toString());

			GateWayConfig gateWayConfig = netcfgService.getConfig(appId, GATEWAY_CONFIG_CLASS);
			if(gateWayConfig == null) {
				gateWayConfig = netcfgService.addConfig(appId, GATEWAY_CONFIG_CLASS);
			}

			gateWayConfig.add(gateWayEntry);
//			log.info(gateWayConfig.toString());
			netcfgService.applyConfig(appId, GATEWAY_CONFIG_CLASS, gateWayConfig.node());

			return "gateway added";
		};
		return "gateway not added";
	}

	public String showGateWay(DeviceId device) {
		StringBuffer sb = new StringBuffer();
		if(null!=device) {
			Set<Interface> intfs = gateMap.get(device);

			if (intfs == null) {
				return sb.toString();
			}
			for (Interface intf :intfs) {
				sb.append(intf.toString());
				sb.append("\r\n");
			}
		}else {
			for (DeviceId deviceId : gateMap.keySet()) {
				Set<Interface> intfs = gateMap.get(deviceId);
				if (intfs == null) {
					return sb.toString();
				}
				for (Interface intf : intfs) {
					sb.append(intf.toString());
					sb.append("\r\n");
				}
			}

		}
		return sb.toString();
	}


	public String delGateWay(ConnectPoint connectPoint, String name, String type) {
		Set<Interface> intfs = gateMap.get(connectPoint.deviceId());

		if (intfs == null) {
			return "gateway not found";
		}
		Iterator<Interface> it = intfs.iterator();
		boolean flag = false;
		while(it.hasNext()) {
			Interface intf = it.next();
			if(intf.connectPoint().deviceId().equals(connectPoint.deviceId()) && intf.name().equals(name)) {
				flag = true;
				it.remove();
				type = typeMap.get(intf);
				delGateRules(intf.connectPoint().deviceId(), intf);


				String ips = null;
				for(InterfaceIpAddress ip : intf.ipAddressesList()) {
					if(null!=ips) {
						ips=ips+" "+ip.toString();
					}else {
						ips = ip.toString();
					}

				}
				GateWayEntry gateWayEntry = new GateWayEntry(intf.vlan(), intf.name(),intf.mac().toString(), intf.connectPoint().deviceId().toString()+"/"+intf.connectPoint().port().toString(), type, ips);
				log.debug(gateWayEntry.toString());

				GateWayConfig gateWayConfig = netcfgService.getConfig(appId, GATEWAY_CONFIG_CLASS);
				if(gateWayConfig != null) {
					gateWayConfig.del(gateWayEntry);
				}


//				log.info("config deled {}",gateWayConfig.toString());
				netcfgService.applyConfig(appId, GATEWAY_CONFIG_CLASS, gateWayConfig.node());
			}
		}
		if (flag) {
			return "gateway del";
		}
		return "gateway not found";
	}

	public String addGateRules(DeviceId deviceId, Interface intf, String type) {
		//if insblock not cached, sent insblock
		addInsBlock(deviceId);
		log.info("add gateway insblock, device {}, type {}", deviceId, type);
		//add flow rules
		log.info("add gateway EthEntry, device {}, type {}", deviceId, type);
		operateEthTableEntries(deviceId, intf, type, true);
		log.info("add gateway IpEntry, device {}, type {}", deviceId, type);
		operateIpTableEntries(deviceId, intf, true);
		log.info("add gateway FibEntry, device {}, type {}", deviceId, type);
		operateFibTableEntries(deviceId, intf, type, true);
		return "flow rules added for integrated gateway on device: "+deviceId.toString();
	}

	public String delGateRules(DeviceId deviceId, Interface intf) {
		//flowrule cookies只与deviceid tableid 匹配域有关，不同type的gateway相关表项的cookies相同，删除时type随意
		operateEthTableEntries(deviceId, intf, PE, false);
		operateIpTableEntries(deviceId, intf, false);
		operateFibTableEntries(deviceId, intf, CDN, false);
		return "rules deleted for integrated gateways on device: "+deviceId.toString();

	}

//	public String addFlowRules(DeviceId deviceId, String type) {
//		//if insblock not cached, sent insblock
//		addInsBlock(deviceId);
//		//add flow rules
//		addEthTableEntries(deviceId);
//		addIpv6TableEntries(deviceId);
//		addFibTableEntries(deviceId, type);
//		return "flow rules added for integrated gateway on device: "+deviceId.toString();
//	}

	public String delAllFlowRules(DeviceId deviceId) {
		try {

			Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);
			log.debug("entryRemoveSet.size()={} ",entryRemoveSet.size());

			if((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
				for(FlowRule flowRule : entryRemoveSet) {
					flowRuleService.removeFlowRules(flowRule);
					log.debug("removeOldFlowRules {} removeFlowRules {}!",deviceId,flowRule);
				}
			}
			return "rules deleted for integrated gateways on device: "+deviceId.toString();

		} catch (Exception e) {
			log.error(e.getMessage(), e);
			return "error";
		}
	}



	public void addInsBlock(DeviceId deviceId) {

		FlowRule insblock1 = buildGotoTableAndOffsetInstructionBlock(deviceId,14,ipv6TableId,true);
		if(!instructionBlockSentCache.contains(insblock1)) {
			flowRuleService.applyFlowRules(insblock1);
			instructionBlockSentCache.add(insblock1);
		}

		FlowRule insblock11 = buildGotoTableAndOffsetInstructionBlock(deviceId,14,ipv6TableId,false);
		if(!instructionBlockSentCache.contains(insblock11)) {
			flowRuleService.applyFlowRules(insblock11);
			instructionBlockSentCache.add(insblock11);
		}

		FlowRule insblock2 = buildPacketInInstructionBlock(deviceId);
		if(!instructionBlockSentCache.contains(insblock2)) {
			flowRuleService.applyFlowRules(insblock2);
			instructionBlockSentCache.add(insblock2);
		}

		FlowRule table6LocallinkAndGlobalIPInsblock = buildTable6InstructionBlockForLocallinkAndGlobalIP(deviceId);
		if(!instructionBlockSentCache.contains(table6LocallinkAndGlobalIPInsblock)) {
			flowRuleService.applyFlowRules(table6LocallinkAndGlobalIPInsblock);
			instructionBlockSentCache.add(table6LocallinkAndGlobalIPInsblock);
		}

		FlowRule table6McastInsblock = buildTable6InstructionBlockForMcast(deviceId);
		if(!instructionBlockSentCache.contains(table6McastInsblock)) {
			flowRuleService.applyFlowRules(table6McastInsblock);
			instructionBlockSentCache.add(table6McastInsblock);
		}

		FlowRule fibInsBlock = buildTable6InstructionBlockForFib(deviceId);
		if(!instructionBlockSentCache.contains(fibInsBlock)) {
			flowRuleService.applyFlowRules(fibInsBlock);
			instructionBlockSentCache.add(fibInsBlock);
		}

		FlowRule fibCDNInsBlock = buildCDNInstructionBlockForFib(deviceId);
		if(!instructionBlockSentCache.contains(fibCDNInsBlock)) {
			flowRuleService.applyFlowRules(fibCDNInsBlock);
			instructionBlockSentCache.add(fibCDNInsBlock);
		}

		FlowRule table4InsBlock = buildTable4InstructionBlockForLocal(deviceId);
		if(!instructionBlockSentCache.contains(table4InsBlock)) {
			flowRuleService.applyFlowRules(table4InsBlock);
			instructionBlockSentCache.add(table4InsBlock);
		}


	}

	private FlowRule buildInsBlock(DeviceId deviceId) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,new OFMatch20(FieldId.FLOW_METADATA, (0*8), (2*8))));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;

	}

	private void operateEthTableEntries(DeviceId deviceId, Interface intf, String type, boolean add){


		int inport = (int)intf.connectPoint().port().toLong();//获取inport

		MacAddress bcastMac = MacAddress.BROADCAST;//广播地址
		MacAddress localMac = intf.mac();//本机mac地址

//            匹配入端口和eth type，处理网关发来的报文
		if(add) {
			addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,MacAddress.ZERO, IPV6,0,0,14,ipv6TableId,true);
			addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,MacAddress.ZERO, IPV4,0,0,14,ipv4TableId,true);
		}else {
			delEthTableEntry(deviceId,BASE_PRIORITY,inport,true,MacAddress.ZERO, IPV6,0,0,14,ipv6TableId,true);
			delEthTableEntry(deviceId,BASE_PRIORITY,inport,true,MacAddress.ZERO, IPV4,0,0,14,ipv4TableId,true);
		}




		if(VlanId.NONE.equals(intf.vlan())){
			if(add) {
				addEthTableEntry(deviceId,BASE_PRIORITY,inport,false,localMac, IPV4,0,0,14,ipv4TableId,true);//本机，ipv4
				addEthTableEntry(deviceId,BASE_PRIORITY,inport,false,localMac,IPV6,0,0,14,ipv6TableId,true);//本机，ipv6
			}else {
				delEthTableEntry(deviceId,BASE_PRIORITY,inport,false,localMac, IPV4,0,0,14,ipv4TableId,true);//本机，ipv4
				delEthTableEntry(deviceId,BASE_PRIORITY,inport,false,localMac,IPV6,0,0,14,ipv6TableId,true);//本机，ipv6
			}
		}else{
			if(add) {
				addEthTableEntry(deviceId,BASE_PRIORITY,inport,false,localMac,VLAN,intf.vlan().id(),IPV4,18,ipv4TableId,true);//本机，ipv4，带vlan
				addEthTableEntry(deviceId,BASE_PRIORITY,inport,false,localMac,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//本机，ipv6，带vlan
			}else {
				delEthTableEntry(deviceId,BASE_PRIORITY,inport,false,localMac,VLAN,intf.vlan().id(),IPV4,18,ipv4TableId,true);//本机，ipv4，带vlan
				delEthTableEntry(deviceId,BASE_PRIORITY,inport,false,localMac,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//本机，ipv6，带vlan
			}
			//                //ospf带vlan
//                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,MacAddress.valueOf(OSPFv2_DSTMAC_05),VLAN,intf.vlan().id(),IPV4,18,4,true);
//                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,MacAddress.valueOf(OSPFv2_DSTMAC_06),VLAN,intf.vlan().id(),IPV4,18,4,true);
//                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,MacAddress.valueOf(OSPFv3_DSTMAC_05),VLAN,intf.vlan().id(),IPV6,18,6,true);
//                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,MacAddress.valueOf(OSPFv3_DSTMAC_06),VLAN,intf.vlan().id(),IPV6,18,6,true);
		}
		//本地链路/全局地址的组播mac
		for(InterfaceIpAddress addr:intf.ipAddressesList()){
			IpAddress ipAddress = addr.ipAddress();
			if(ipAddress.isIp6()){
				byte[] v6=ipAddress.getIp6Address().toOctets();
				byte[] address=getMcastMAC(v6);

				MacAddress mcastAddr = MacAddress.valueOf(address);//全局地址的组播mac

				//ipv6本地链路地址的mac地址
				byte[] localLinkV6 = IPv6.getLinkLocalAddress(intf.mac().toBytes());
				byte[] localLinkAddress = getMcastMAC(localLinkV6);

				MacAddress mcastLocalLinkAddr = MacAddress.valueOf(localLinkAddress);//本地链路地址的组播mac

				if(VlanId.NONE.equals(intf.vlan())){
					if(add) {
						addEthTableEntry(deviceId,BASE_PRIORITY,inport,false,mcastAddr,IPV6,0,0,14,ipv6TableId,true);//全局地址组播
						addEthTableEntry(deviceId,BASE_PRIORITY,inport,false,mcastLocalLinkAddr,IPV6,0,0,14,ipv6TableId,true);//本地链路地址组播
					}else {
						delEthTableEntry(deviceId,BASE_PRIORITY,inport,false,mcastAddr,IPV6,0,0,14,ipv6TableId,true);//全局地址组播
						delEthTableEntry(deviceId,BASE_PRIORITY,inport,false,mcastLocalLinkAddr,IPV6,0,0,14,ipv6TableId,true);//本地链路地址组播
					}
				}else{
					if(add) {
						addEthTableEntry(deviceId,BASE_PRIORITY,inport,false,mcastAddr,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//全局地址组播，带vlan
						addEthTableEntry(deviceId,BASE_PRIORITY,inport,false,mcastLocalLinkAddr,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//本地链路地址组播，带vlan

					}else {
						delEthTableEntry(deviceId,BASE_PRIORITY,inport,false,mcastAddr,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//全局地址组播，带vlan
						delEthTableEntry(deviceId,BASE_PRIORITY,inport,false,mcastLocalLinkAddr,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//本地链路地址组播，带vlan
					}
				}
			}
		}

		//arp由init下发



		if(CDN.equals(type)){
			if(add) {
				addEthTableEntry(deviceId,BASE_PRIORITY,65280,true,MacAddress.ZERO, IPV6,0,0,14,ipv6TableId,true);
				addEthTableEntry(deviceId,BASE_PRIORITY,65280,true,MacAddress.ZERO, IPV4,0,0,14,ipv4TableId,true);
			}else {
				delEthTableEntry(deviceId,BASE_PRIORITY,65280,true,MacAddress.ZERO, IPV6,0,0,14,ipv6TableId,true);
				delEthTableEntry(deviceId,BASE_PRIORITY,65280,true,MacAddress.ZERO, IPV4,0,0,14,ipv4TableId,true);
			}
		}
	}


	private void addEthTableEntry(DeviceId deviceId,int priority,int inport,boolean flag_inport,MacAddress ethDst,int ethType,int vlanId,int field,int offset,int gotoTableId,boolean flag) {

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		if(flag_inport){
			selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),GetHexStr.shortToHex(inport),"FFFF");
		}else{
			selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),"0000","0000");
		}

		if(MacAddress.ZERO.equals(ethDst)){
			selector.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(6*8), "000000000000", "000000000000");
		}else{
			selector.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(6*8), ethDst.toStringNoColon(), "FFFFFFFFFFFF");
		}

		if(ethType == 0){
			selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),"0000","0000");
		}else{
			selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),GetHexStr.shortToHex(ethType),"FFFF");
		}

		if(vlanId == 0){
			selector.addOFMatchX("VLAN_ID",FieldId.PACKET,(14*8),(16),"0000","0000");
		}else{
			selector.addOFMatchX("VLAN_ID",FieldId.PACKET,(14*8),(16),GetHexStr.shortToHex(vlanId),"0FFF");
		}

		if(field == 0){
			selector.addOFMatchX("FIELD",FieldId.PACKET,(16*8),(2*8),"0000","0000");
		}else{
			selector.addOFMatchX("FIELD",FieldId.PACKET,(16*8),(2*8),GetHexStr.shortToHex(field),"FFFF");
		}

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
		FlowModTreatment flowModTreatment;
		if(flag){
			flowModTreatment = new FlowModTreatment(buildGotoTableAndOffsetInstructionBlock(deviceId,offset,gotoTableId,flag_inport).id().value());
		}else{
			flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
		}

		enableBytesCount(flowModTreatment);
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(ethTableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		if(!flowEntrySentCache.contains(flowRule)) {
			flowRuleService.applyFlowRules(flowRule);
			flowEntrySentCache.add(flowRule);
		}

	}

	private void delEthTableEntry(DeviceId deviceId,int priority,int inport,boolean flag_inport,MacAddress ethDst,int ethType,int vlanId,int field,int offset,int gotoTableId,boolean flag) {

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		if(flag_inport){
			selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),GetHexStr.shortToHex(inport),"FFFF");
		}else{
			selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),"0000","0000");
		}

		if(MacAddress.ZERO.equals(ethDst)){
			selector.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(6*8), "000000000000", "000000000000");
		}else{
			selector.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(6*8), ethDst.toStringNoColon(), "FFFFFFFFFFFF");
		}

		if(ethType == 0){
			selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),"0000","0000");
		}else{
			selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),GetHexStr.shortToHex(ethType),"FFFF");
		}

		if(vlanId == 0){
			selector.addOFMatchX("VLAN_ID",FieldId.PACKET,(14*8),(2*8),"0000","0000");
		}else{
			selector.addOFMatchX("VLAN_ID",FieldId.PACKET,(14*8),(2*8),GetHexStr.shortToHex(vlanId),"FFFF");
		}

		if(field == 0){
			selector.addOFMatchX("FIELD",FieldId.PACKET,(16*8),(2*8),"0000","0000");
		}else{
			selector.addOFMatchX("FIELD",FieldId.PACKET,(16*8),(2*8),GetHexStr.shortToHex(field),"FFFF");
		}

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
		FlowModTreatment flowModTreatment;
		if(flag){
			flowModTreatment = new FlowModTreatment(buildGotoTableAndOffsetInstructionBlock(deviceId,offset,gotoTableId,flag_inport).id().value());
		}else{
			flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
		}
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(ethTableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		if(flowEntrySentCache.contains(flowRule)) {
			flowRuleService.removeFlowRules(flowRule);
			flowEntrySentCache.remove(flowRule);
		}

	}

	private FlowRule buildGotoTableAndOffsetInstructionBlock(DeviceId deviceId,int offset,int gotoTableId,boolean flag_inport) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
		if(gotoTableId == ipv6TableId){
			if(flag_inport){
				instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,288,4),"01"));
			}else{
				instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,288,4),"00"));
			}
		}
		instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(offset));
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;

	}

	private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {

		// instruction block
		TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(instructionBlockBuilder.build())
				.build();

		return flowRule;

	}

	private void operateIpTableEntries(DeviceId deviceId, Interface intf, boolean add){

		log.debug("{} addIpv6TableEntries intf = {}",deviceId,intf);
		byte[] linkLocalAddressArray = IPv6.getLinkLocalAddress(intf.mac().toBytes());
		IpAddress linkLocalAddress = IpAddress.valueOf(IpAddress.Version.INET6, linkLocalAddressArray);
		if(add) {
			addIpv6TableEntry(deviceId,BASE_PRIORITY,linkLocalAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//本地链路地址
		}
		else {
			delIpv6TableEntry(deviceId,BASE_PRIORITY,linkLocalAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//本地链路地址
		}
		//本机链路生成的组播ip
		byte[] localLinkIP = getMcastIP(linkLocalAddressArray);
		IpAddress localLinkMcastIP = IpAddress.valueOf(IpAddress.Version.INET6, localLinkIP);
		if(add) {
			addIpv6TableEntry(deviceId,BASE_PRIORITY,localLinkMcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
		}else {
			delIpv6TableEntry(deviceId,BASE_PRIORITY,localLinkMcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
		}

		List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
		for (int i = 0; i < intfIpAddresses.size(); i++) {
			IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
			//ipv6
			if(ipAddress.isIp6()){
				if(add) {
					addIpv6TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//全局地址
				}else {
					delIpv6TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//全局地址
				}
				//全局地址生成的组播地址
				byte[] addressArray = ipAddress.toOctets();
				byte[] IP = getMcastIP(addressArray);
				IpAddress mcastIP = IpAddress.valueOf(IpAddress.Version.INET6, IP);
				if(add) {
					addIpv6TableEntry(deviceId,BASE_PRIORITY,mcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
				}else {
					delIpv6TableEntry(deviceId,BASE_PRIORITY,mcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
				}
			}
			//ipv4
			if(ipAddress.isIp4()){
				if(add) {
					addIpv4TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp4Prefix(),1);
				}else {
					removeIpv4TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp4Prefix(),1);
				}
			}
		}


//        //dhcpv6 request
//        addIpv6TableEntry(deviceId,BASE_PRIORITY,Ip6Prefix.valueOf(Ipv6mcast_ip),Table6InsBlockForDhcpv6Request);
//        //特殊地址
//        addIpv6TableEntry(deviceId,BASE_PRIORITY,Ip6Prefix.valueOf(OSPFv3_1),Table6InsBlockForOspfv3);
//        addIpv6TableEntry(deviceId,BASE_PRIORITY,Ip6Prefix.valueOf(OSPFv3_2),Table6InsBlockForOspfv3);
//
//        //dsp ip为ff02::2/128的icmpv6包，该ip代表网内所有router
//        addIpv6TableEntry(deviceId,BASE_PRIORITY,Ip6Prefix.valueOf(ICMPv6_MCAST_ROUTER),Table6InsBlockForMcast);
	}



	private FlowRule buildTable6InstructionBlockForLocallinkAndGlobalIP(DeviceId deviceId) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		//OFMatch20 ofMatch20_packet = new OFMatch20(FieldId.PACKET, 48, 8);
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),58));//icmpv6
		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId));//go to fib


		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;

	}

	private FlowRule buildTable4InstructionBlockForLocal(DeviceId deviceId) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();


		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (9*8), (1*8)),0x01));//icmpv4
		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibV4TableId));//goto fib ipv4

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;

	}

	private void addIpv4TableEntry(DeviceId deviceId,int priority,Ip4Prefix ip4Prefix,int flag){
		log.debug("{} addIpv4TableEntry {} {} {} begin",deviceId,priority,ip4Prefix,flag);

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();
		selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), GetHexStr.bytesToHex(ip4Prefix.address().toOctets()), GetIpNetmask.getIpv4Netmask(ip4Prefix.prefixLength()));

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
		FlowModTreatment flowModTreatment = null;
		if(flag == 1){
			flowModTreatment = new FlowModTreatment(buildTable4InstructionBlockForLocal(deviceId).id().value());
//        }else if(flag == 2){
//            flowModTreatment = new FlowModTreatment(buildTable4InstructionBlockForBroadcast(deviceId).id().value());
//        }else if(flag == 3){
//            flowModTreatment = new FlowModTreatment(buildTable4InstructionBlockForOspfv2(deviceId).id().value());
		}

		enableBytesCount(flowModTreatment);
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(ipv4TableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		flowRuleService.applyFlowRules(flowRule);
		flowEntrySentCache.add(flowRule);

		log.debug("{} addIpv4TableEntry end,flowRule is {}",deviceId,flowRule);
	}

	private void addIpv6TableEntry(DeviceId deviceId,int priority,Ip6Prefix ip6Prefix,int flag){
		log.debug("{} addIpv6TableEntry {} {} {} begin",deviceId,priority,ip6Prefix,flag);

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();
		selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), GetHexStr.bytesToHex(ip6Prefix.address().toOctets()), GetIpNetmask.getIpv6Netmask(ip6Prefix.prefixLength()));

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
		FlowModTreatment flowModTreatment = null;
		if(flag == 1){
			flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForLocallinkAndGlobalIP(deviceId).id().value());
		}else if(flag == 2){
			flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForMcast(deviceId).id().value());
		}
		enableBytesCount(flowModTreatment);
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(ipv6TableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		if(!flowEntrySentCache.contains(flowRule)) {
			flowRuleService.applyFlowRules(flowRule);
			flowEntrySentCache.add(flowRule);
		}

		log.debug("{} addIpv6TableEntry end,flowRule is {}",deviceId,flowRule);
	}

	private void removeIpv4TableEntry(DeviceId deviceId,int priority,Ip4Prefix ip4Prefix,int flag){
		log.debug("{} removeIpv4TableEntry {} {} {} begin",deviceId,priority,ip4Prefix,flag);

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();
		selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), GetHexStr.bytesToHex(ip4Prefix.address().toOctets()), GetIpNetmask.getIpv4Netmask(ip4Prefix.prefixLength()));

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
		FlowModTreatment flowModTreatment = new FlowModTreatment(buildTable4InstructionBlockForLocal(deviceId).id().value());
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(ipv4TableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		flowRuleService.removeFlowRules(flowRule);
		if(flowEntrySentCache.contains(flowRule)) {
			flowEntrySentCache.remove(flowRule);
		}
		log.debug("{} removeIpv4TableEntry end,flowRule is {}",deviceId,flowRule);
	}

	private void delIpv6TableEntry(DeviceId deviceId,int priority,Ip6Prefix ip6Prefix,int flag){
		log.debug("{} addIpv6TableEntry {} {} {} begin",deviceId,priority,ip6Prefix,flag);

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();
		selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), GetHexStr.bytesToHex(ip6Prefix.address().toOctets()), GetIpNetmask.getIpv6Netmask(ip6Prefix.prefixLength()));

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
		FlowModTreatment flowModTreatment = null;
		if(flag == 1){
			flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForLocallinkAndGlobalIP(deviceId).id().value());
		}else if(flag == 2){
			flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForMcast(deviceId).id().value());
		}

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(ipv6TableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		if(flowEntrySentCache.contains(flowRule)) {
			flowRuleService.removeFlowRules(flowRule);
			flowEntrySentCache.remove(flowRule);
		}

		log.debug("{} addIpv6TableEntry end,flowRule is {}",deviceId,flowRule);
	}

	private FlowRule buildTable6InstructionBlockForMcast(DeviceId deviceId) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),58));//icmpv6
		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;

	}

	private void operateFibTableEntries(DeviceId deviceId, Interface intf, String type, boolean add){

		log.debug("{} addIpTableEntries intf = {}",deviceId,intf);
		List<InterfaceIpAddress> ipList = intf.ipAddressesList();
		if(add) {
			for (InterfaceIpAddress intfIp : ipList) {
				addFibTableEntry(deviceId, FIB_PRIORITY, intfIp.ipAddress(), (int)intf.connectPoint().port().toLong(), type);
			}
		}else {
			for (InterfaceIpAddress intfIp : ipList) {
				delFibTableEntry(deviceId, FIB_PRIORITY, intfIp.ipAddress(), (int)intf.connectPoint().port().toLong(), type);
			}
		}


	}



	private void addFibTableEntry(DeviceId deviceId,int priority,IpAddress ip, int port, String type){
		log.debug("{} addIpTableEntry {} {} {} begin",deviceId,priority,ip,port);
		int tableId = -1;
		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();
		if(ip.isIp4()){
			tableId = fibV4TableId;
			selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), GetHexStr.bytesToHex(ip.toOctets()), GetIpNetmask.getIpv4Netmask(32));
		}else{
			tableId = fibTableId;
			selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), GetHexStr.bytesToHex(ip.toOctets()), GetIpNetmask.getIpv6Netmask(128));
		}
		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
		FlowModTreatment flowModTreatment = null;

		if (CDN.equals(type)) {
			flowModTreatment = new FlowModTreatment(buildCDNInstructionBlockForFib(deviceId).id().value());
			flowModTreatment.setFlowmetadaLen(2);
			flowModTreatment.putShort2FlowMetadata(0, Integer.valueOf(port).shortValue());
		}else if(PE.equals(type)) {
			flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForFib(deviceId).id().value());
			flowModTreatment.setFlowmetadaLen(2);
			flowModTreatment.putShort2FlowMetadata(0, Integer.valueOf(port).shortValue());
		}

		enableBytesCount(flowModTreatment);
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		if(!flowEntrySentCache.contains(flowRule)) {
			flowRuleService.applyFlowRules(flowRule);
			flowEntrySentCache.add(flowRule);
		}

		log.debug("{} addIpv6TableEntry end,flowRule is {}",deviceId,flowRule);
	}



	private void delFibTableEntry(DeviceId deviceId,int priority,IpAddress ip, int port, String type){
		log.debug("{} addIpv6TableEntry {} {} {} begin",deviceId,priority,ip,port);

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();
		if(ip.isIp4()){
			selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), GetHexStr.bytesToHex(ip.toOctets()), GetIpNetmask.getIpv4Netmask(32));
		}else{
			selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), GetHexStr.bytesToHex(ip.toOctets()), GetIpNetmask.getIpv6Netmask(128));
		}
		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
		FlowModTreatment flowModTreatment = null;
		if (CDN.equals(type)) {
			flowModTreatment = new FlowModTreatment(buildCDNInstructionBlockForFib(deviceId).id().value());
			flowModTreatment.setFlowmetadaLen(2);
			flowModTreatment.putShort2FlowMetadata(0, Integer.valueOf(port).shortValue());
		}else if(PE.equals(type)) {
			flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForFib(deviceId).id().value());
			flowModTreatment.setFlowmetadaLen(2);
			flowModTreatment.putShort2FlowMetadata(0, Integer.valueOf(port).shortValue());
		}


		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(fibTableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		if(flowEntrySentCache.contains(flowRule)) {
			flowRuleService.removeFlowRules(flowRule);
			flowEntrySentCache.remove(flowRule);
		}

		log.debug("{} addIpv6TableEntry end,flowRule is {}",deviceId,flowRule);
	}

	private FlowRule buildTable6InstructionBlockForFib(DeviceId deviceId) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		//vlan
		{
			OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(5, ofMatch20_vlan, VLAN_OFFSET));
		}

		//delete vlan
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));


			// delete vlanID
			instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12*8),(4*8)));
		}

		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,new OFMatch20(FieldId.FLOW_METADATA, (0*8), (2*8))));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;

	}

	private FlowRule buildCDNInstructionBlockForFib(DeviceId deviceId) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		//vlan
		{
			OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(5, ofMatch20_vlan, VLAN_OFFSET));
		}

		//delete vlan
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));


			// delete vlanID
			instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12*8),(4*8)));
		}

		instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(14));

		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),0x92));
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,0,0,0,new OFMatch20(FieldId.FLOW_METADATA, (0*8), (2*8))));
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 65280));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;

	}

	static byte[] getMcastIP(byte[] addressArray){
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

	static byte[] getMcastMAC(byte[] addressArray){
		byte[] address=new byte[6];
		address[0]=0x33;
		address[1]=0x33;
		address[2]=(byte)0xFF;
		address[3]=addressArray[addressArray.length-3];
		address[4]=addressArray[addressArray.length-2];
		address[5]=addressArray[addressArray.length-1];

		return address;
	}


	private class InternalDeviceStatusListener implements DeviceStatusListener {
		@Override
		public void event(DeviceStatusEvent event) {
			executor.execute(() -> processDeviceStatusEvent(event));
		}
	}


	private void processDeviceStatusEvent(DeviceStatusEvent event) {


		NodeId master = mastershipService.getMasterFor(event.subject());
		DeviceId deviceId = event.subject();

		log.info("GateWay DeviceStatusEvent : event={},  event.type()={}, local={}, master={}.",event.subject(),event.type(),local, master);

		switch(event.type()) {
			case READY:
				if(CheckDevice.checkPof(deviceId)) {
					if(Objects.equals(local, master)) {
						Set<Interface> intfs = gateMap.get(deviceId);
						if (intfs != null) {
							intfs.forEach(intf -> addGateRules(deviceId, intf, typeMap.get(intf)));
						}
					}
				}
				break;
			default:
				break;
		}

	}

	private class InternalDeviceListener implements DeviceListener {
		@Override
		public void event(DeviceEvent event) {
			log.info("GateWay DeviceEvent : event={},  event.type()={}, local={}.",event.subject(),event.type(),local);
			switch (event.type()) {
				case DEVICE_AVAILABILITY_CHANGED:
				{
					executor.execute(() -> {
						processDeviceEvent(event);
					});
				}
				break;

				default:
					break;
			}
		}
	}

	private void processDeviceEvent(DeviceEvent event) {
		DeviceId deviceId = event.subject().id();
		if(!deviceService.isAvailable(deviceId)) {
			flowEntrySentCache.remove(deviceId);
			instructionBlockSentCache.remove(deviceId);
			log.debug("flow removef for device {}",deviceId);
		}

	}

	private class InternalPacketProcessor implements PacketProcessor {
		@Override
		public void process(PacketContext context) {
			InboundPacket pkt = context.inPacket();

			Ethernet ether = pkt.parsed();
			ConnectPoint ingressPort=pkt.receivedFrom();
			short vlanId = ether.getVlanID();
			DeviceId deviceId = ingressPort.deviceId();

			if(!gateMap.containsKey(deviceId)) {
				return;
			}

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
//					}else if(CheckDevice.checkP4(deviceId)){
//						if (!TABLE_ID_SET_P4.contains(tid)) {
//							log.debug("packetIn process: packet from table={}, no need to handle.", tid);
//							return;
//						}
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
			}else if(ether.getEtherType() != Ethernet.TYPE_ARP){
				context.block();
				return;
			}
			//处理ARP
			if(ether.getEtherType() == Ethernet.TYPE_ARP) {
				log.debug("-------------------handle ARP : pktin ingressPort = ---------------"+pkt.receivedFrom());

				NeighbourMessageContext neighbourMessageContext =
						DefaultNeighbourMessageContext.createContext(ether, pkt.receivedFrom(), actions);
				handleMessage(neighbourMessageContext);
			}

			//判断是icmp包再执行icmpHandler

			//处理icmp4
			if (ether.getEtherType() == Ethernet.TYPE_IPV4) {
				if ((ipv4Packet.getProtocol() == IPv4.PROTOCOL_ICMP)
						&& (((ICMP) ipv4Packet.getPayload()).getIcmpType() == ICMP.TYPE_ECHO_REQUEST)) {
					IpAddress dstIpAddress = Ip4Address.valueOf(ipv4Packet.getDestinationAddress());

					Interface targetInterface = null;
					Set<Interface> gateSet = gateMap.get(deviceId);
					if (gateSet == null) {
						return;
					}

					for (Interface intf : gateSet) {
						for(InterfaceIpAddress intfIp : intf.ipAddressesList()) {
							if (intfIp.ipAddress().equals(dstIpAddress)) {
								targetInterface = intf;
								break;
							}
						}
						if(targetInterface != null) {
							sendIcmpResponse(ether, ingressPort.port(), deviceId);
							context.block();
							break;
						}
					}
				}
			}


			//处理icmpv6
			if (ipv6Packet != null) {
				if(ipv6Packet.getNextHeader()==IPv6.PROTOCOL_ICMP6) {
					if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
						IPv6 ipv6 = (IPv6) ip;
						if (ipv6.getNextHeader() == IPv6.PROTOCOL_ICMP6) {
							ICMP6 icmpv6 = (ICMP6) ipv6.getPayload();
							if (icmpv6.getIcmpType() == ICMP6.ECHO_REQUEST) {
								IpAddress dstIpAddress = Ip6Address.valueOf(ipv6.getDestinationAddress());
								//如果gateway中存在dstIp，从入端口返回ping包
								Interface targetInterface = null;
								Set<Interface> gateSet = gateMap.get(deviceId);
								if (gateSet == null) {
									return;
								}
								for (Interface intf : gateSet) {
									for(InterfaceIpAddress intfIp : intf.ipAddressesList()) {
										if (intfIp.ipAddress().equals(dstIpAddress)) {
											targetInterface = intf;
											break;
										}
									}
									if(targetInterface != null) {
										sendIcmpv6Response(ether, ingressPort.port(), deviceId);
										context.block();
										break;
									}
								}


							}else if (icmpv6.getIcmpType() == NEIGHBOR_SOLICITATION ||
									icmpv6.getIcmpType() == NEIGHBOR_ADVERTISEMENT) {
								// handle ICMPv6 solicitations and advertisements (NDP)

								log.debug("-------------------handle ICMPv6 solicitations and advertisements (NDP) : pktin ingressPort = ---------------"+pkt.receivedFrom());

								NeighbourMessageContext neighbourMessageContext =
										DefaultNeighbourMessageContext.createContext(ether, pkt.receivedFrom(), actions);

								handleMessage(neighbourMessageContext);
								//context.block();


							}
						}
					}


				}
			}

		}
	}


	private void sendIcmpv6Response(Ethernet icmpRequest, PortNumber outport, DeviceId deviceId) {
		Ethernet icmpReplyEth = ICMP6.buildIcmp6Reply(icmpRequest);

		TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
		builder.setOutput(outport);

		packetService.emit(new DefaultOutboundPacket(deviceId, builder.build(),
				ByteBuffer.wrap(icmpReplyEth.serialize())));
	}

	private void sendIcmpResponse(Ethernet icmpRequest, PortNumber outport, DeviceId deviceId) {
		Ethernet icmpReplyEth = ICMP.buildIcmpReply(icmpRequest);

		TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
		builder.setOutput(outport);

		packetService.emit(new DefaultOutboundPacket(deviceId, builder.build(),
				ByteBuffer.wrap(icmpReplyEth.serialize())));
	}

	public void handleMessage(NeighbourMessageContext context) {
		IpAddress srcIpAddress = context.sender();
		IpAddress dstIpAddress = context.target();
		MacAddress srcMac = context.srcMac();

		ConnectPoint ingressPort=context.inPort();
		DeviceId ingressDevice=ingressPort.deviceId();

		int priority=FibService.FIBTABLE_BASEENTRY_PRIORITY+srcIpAddress.toIpPrefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;

		log.debug("----- ARP/NDP pktIn ----- "+" srcIpAddress = "+srcIpAddress.toString()+" dstIpAddress"+dstIpAddress.toString()+" srcMac = "+srcMac.toStringNoColon()+" ingressPort = "+ingressPort+" priority = "+priority);

		switch (context.type()) {
			case REQUEST:
				log.debug("++++++++++{}", ingressDevice);
				// Reply to requests that target our configured interface IP address on this port. Drop all other requests.
				log.debug("++++++++++Interfaces{}", gateMap.get(ingressDevice));
				log.debug("++++++++++srcIpAddress{} , dstIpAddress {} , srcMac {} ",srcIpAddress, dstIpAddress, srcMac);
				gateMap.get(ingressDevice)
						.stream()
						.filter(intf -> intf.ipAddressesList()
								.stream()
								.anyMatch(ia -> ia.ipAddress().equals(dstIpAddress) && (!ia.ipAddress().equals(srcIpAddress)) &&
										(ia.subnetAddress().contains(srcIpAddress) || srcIpAddress.isLinkLocal())))
						.forEach(intf -> {
							log.debug("++++++++++before reply {}", intf.toString());
							context.reply(intf.mac());
							log.debug("=====================reply   {}====================================",intf.toString());
						});

				break;

//        case REPLY:
//        	gateMap.get(ingressDevice)
//                    .stream()
//                    .filter(intf -> intf.ipAddressesList()
//                            .stream()
//                            .anyMatch(iip -> iip.ipAddress().equals(dstIpAddress) && (!iip.ipAddress().equals(srcIpAddress)) &&
//                    		         iip.subnetAddress().contains(srcIpAddress)))
//                    .forEach(intf -> {
//
//                    	if(!getHostFromHostService(hostService,srcMac)) {
//                    		// ARP/NDP packetIn : Receive an ARP or NDP reply, and deliver an entry with the destination IP being the source IP
//                        	fibService.submit(new ConnectPoint(ingressDevice,PortNumber.ANY), srcIpAddress.toIpPrefix(), intf, srcMac,priority,true);
//                    	}
//                     });
//
//        	context.drop();
//            break;

			default:
				break;
		}

	}

	private void enableBytesCount(ExtensionTreatment extensionTreatment) {
		if (extensionTreatment instanceof FlowModTreatment) {
			FlowModTreatment treatment = ((FlowModTreatment) extensionTreatment);
			treatment.enableFlag(OFModFlags.FlowModFlags.NO_PKT_COUNTS)
					.disableFlag(OFModFlags.FlowModFlags.SEND_FLOW_REM)
					.disableFlag(OFModFlags.FlowModFlags.NO_BYT_COUNTS);
			return;
		}
		if (extensionTreatment instanceof TableModTreatment) {
			TableModTreatment treatment = ((TableModTreatment) extensionTreatment);
			treatment.enableFlag(OFModFlags.TableModFlags.NO_PKT_COUNTS)
					.disableFlag(OFModFlags.TableModFlags.NO_BYT_COUNTS);
		}
	}


}
