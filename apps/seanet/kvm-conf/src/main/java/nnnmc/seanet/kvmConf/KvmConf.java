package nnnmc.seanet.kvmConf;

import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import static org.onlab.util.Tools.groupedThreads;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collection;
import java.util.Dictionary;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import nnnmc.seanet.controller.util.CheckDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Maps;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;
import org.libvirt.Connect;
import org.libvirt.Domain;
import org.libvirt.LibvirtException;
import org.libvirt.Network;
import org.libvirt.StoragePool;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip4Prefix;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.Ip6Prefix;
import org.onlab.packet.IpAddress;
import org.onlab.packet.TpPort;
import org.onlab.packet.VXLAN;
import org.onlab.packet.VlanId;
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
import org.onosproject.event.AbstractListenerManager;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Port;
import org.onosproject.net.PortNumber;
import org.onosproject.net.behaviour.BridgeConfig;
import org.onosproject.net.behaviour.BridgeDescription;
import org.onosproject.net.behaviour.BridgeName;
import org.onosproject.net.behaviour.DefaultBridgeDescription;
import org.onosproject.net.behaviour.DefaultTunnelDescription;
import org.onosproject.net.behaviour.InterfaceConfig;
import org.onosproject.net.behaviour.TunnelDescription;
import org.onosproject.net.behaviour.TunnelEndPoint;
import org.onosproject.net.behaviour.TunnelKey;
import org.onosproject.net.config.ConfigFactory;
import org.onosproject.net.config.NetworkConfigRegistry;
import org.onosproject.net.config.NetworkConfigService;
import org.onosproject.net.config.basics.SubjectFactories;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceInterfaceDescription;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.edge.EdgePortService;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.ovsdb.controller.OvsdbClientService;
import org.onosproject.ovsdb.controller.OvsdbController;
import org.onosproject.ovsdb.controller.OvsdbNodeId;

import nnnmc.seanet.controller.api.DeviceStatusEvent;
import nnnmc.seanet.controller.api.DeviceStatusListener;
import nnnmc.seanet.controller.api.DeviceStatusService;
import nnnmc.seanet.controller.api.DynamicRoutingEvent;
import nnnmc.seanet.controller.api.DynamicRoutingEntry;
import nnnmc.seanet.controller.api.DynamicRoutingListener;
import nnnmc.seanet.controller.api.DynamicRoutingPacket;
import nnnmc.seanet.controller.api.DynamicRoutingService;
import nnnmc.seanet.controller.api.RibAdminService;
import nnnmc.seanet.controller.api.RibEntry;

import static nnnmc.seanet.kvmConf.OsgiPropertyConstants.*;
import static com.google.common.base.Strings.isNullOrEmpty;

@Component(immediate = true, 
property = {
		DYNAMICROUTING_ENABLED + ":Boolean=" + DYNAMICROUTING_ENABLED_DEFAULT,
    })
public class KvmConf extends AbstractListenerManager<DynamicRoutingEvent, DynamicRoutingListener> implements DynamicRoutingAdminService, DynamicRoutingService {
	private static final String LO_INTERFACE_NAME = "lo";
	
	private final Logger log = LoggerFactory.getLogger(getClass());
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected OvsdbController ovsdbController;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigService netcfgService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigRegistry netcfgRegistry;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected EdgePortService edgeService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceStatusService deviceStatusService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibAdminService ribAdminService;


    
    private ObjectMapper mapper = new ObjectMapper();
    
//    private final DeviceListener ovsdbListener = new InternalOvsdbListener();
    
    private final DeviceListener pofListener = new InternalPofListener();
    
    private InternalPacketProcessor internalPacketProcessor = new InternalPacketProcessor();
//    private InternalMastershipListener mastershipListener = new InternalMastershipListener();
    private InternalDeviceStatusListener internalDeviceStatusListener = new InternalDeviceStatusListener();
    
    private static final Class<DynamicRoutingConfig> CONFIG_CLASS = DynamicRoutingConfig.class;
    
    private DatagramSocket sendDatagramSocket;
    private DatagramSocket receiveDatagramSocket;
    
    private ApplicationId appId;

    private Connect libvirtConnect;
    
    private ExecutorService executor;
    private ScheduledExecutorService scheduledExecutor;
    
    //key为kvm的管理口ip
    private Map<String, KvmObject> kvmObjectMap;
    
    //key为kvm的管理口ip,value为device的id
    private Map<String, String> kvmDeviceIdMap;
    
    //key为vxlan的vni，value为port对象
    private Map<Integer, KvmExchangePort> vniPortMap;
    
    private NodeId local;
    
    private VxlanServerThread vxlanServerThread;
    
    private final ConfigFactory<ApplicationId, DynamicRoutingConfig> dynamicRoutingConfigFactory =
    		new ConfigFactory<ApplicationId, DynamicRoutingConfig>(
    				SubjectFactories.APP_SUBJECT_FACTORY,
    				CONFIG_CLASS, "kvm-conf", true) {
    		@Override
    		public DynamicRoutingConfig createConfig() {
    			return new DynamicRoutingConfig();
    		}
    };
    
    /** If false, dynamic routing is disabled. */
    protected boolean enabled = DYNAMICROUTING_ENABLED_DEFAULT;
    
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        String enabledString = Tools.get(properties, DYNAMICROUTING_ENABLED);
        enabled = isNullOrEmpty(enabledString) || Boolean.parseBoolean(enabledString.trim());
    }
    
    @Modified
    public void modified(ComponentContext context) {
    	readComponentConfiguration(context);
    }    	
    
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.kvm-conf");
		
		componentConfigService.registerProperties(getClass()); 
		modified(context);
		
		netcfgRegistry.registerConfigFactory(dynamicRoutingConfigFactory);
		
		eventDispatcher.addSink(DynamicRoutingEvent.class, listenerRegistry);
		
		executor = newSingleThreadScheduledExecutor(
                groupedThreads("onos/dynamic-routing-initialize", "%d", log));
		
		scheduledExecutor = newSingleThreadScheduledExecutor(groupedThreads("onos/dynamic-routing-ckeck", "%d", log));
		scheduledExecutor.scheduleAtFixedRate(() -> checkSlaver(), 120*1000L, 60*1000L, TimeUnit.MILLISECONDS);
		
		packetService.addProcessor(internalPacketProcessor, PacketProcessor.advisor(1));
		deviceService.addListener(pofListener);
//		mastershipService.addListener(mastershipListener);
		deviceStatusService.addListener(internalDeviceStatusListener);
		
		local = clusterService.getLocalNode().id();
		
		if(enabled) {
			log.info("kvm-conf enabled");
//			deviceService.addListener(ovsdbListener);
			
			try {
				sendDatagramSocket = new DatagramSocket();
			} catch (SocketException e) {
				log.error(e.getMessage());
			}
			
			vxlanServerThread = new VxlanServerThread();
			vxlanServerThread.start();
			
			//初始化kvmObjectLists
			executor.execute(() -> initializeKvmObjects());
			
			//建立ovsdb连接
			executor.execute(() -> establishOVSDB());
			
			//建立libvirt连接，用于虚机管理
			executor.execute(() -> establishLibvirt());
			
			//准备虚机img文件
			executor.execute(() -> prepareKvmImgs());
			
			//KVM相关
			executor.execute(() -> establishKVM());
			
		}
		
		log.info("activate");
	}
	
	@Deactivate
	public void deactivate(ComponentContext context) {	
		if(enabled) {
			//取消已存在device的虚拟机映射关系
			releaseVMs();
//			deviceService.removeListener(ovsdbListener);
			if(libvirtConnect != null) {
				try {
					libvirtConnect.close();
				} catch (LibvirtException e) {
					log.error(e.getMessage());
				}
			}
			
			if(sendDatagramSocket != null) {
				try {
					sendDatagramSocket.close();
				} catch (Exception e) {
					log.error(e.getMessage());
				}
			}
			
			kvmObjectMap = null;
			kvmDeviceIdMap = null;
			vniPortMap = null;
			
			vxlanServerThread.stopVxlanServer();
			
			executor.shutdownNow();
			executor = null;
		}
		
		deviceStatusService.removeListener(internalDeviceStatusListener);
//		mastershipService.removeListener(mastershipListener);
		deviceService.removeListener(pofListener);
		packetService.removeProcessor(internalPacketProcessor);
		
		netcfgRegistry.unregisterConfigFactory(dynamicRoutingConfigFactory);
		
		eventDispatcher.removeSink(DynamicRoutingEvent.class);
		
		componentConfigService.unregisterProperties(getClass(), false);
		log.info("deactivate");
	}
	
	
	@Override
    public synchronized JsonNode ribUpdate(Optional<JsonNode> params, String remoteIp) {
//		long startTime = System.nanoTime();
		log.debug("RibApp ribUpdate, remoteIp is: {}", remoteIp);
		
		JsonNode response = null;
		int status = 0;
		String message = "SUCCESS";
		
		JsonNode ipv4RouteTable = null;
		JsonNode ipv6RouteTable = null;
        
        String destination = null;
        int mask = 0;
        String nextHop = null;
        String intf = null; 
        
        IpAddress nexthopIp = null;

        if (params.isPresent()) {
        	log.debug("RibApp ribUpdate, remoteIp is: {}, params is: {}", remoteIp, params);
        	Map<RibEntry, Boolean> ribEntryMapBefore = null;
        	Map<RibEntry, Boolean> ribEntryMapNow = null;
        	try {
            	DeviceId deviceId = getDeviceIdByVmIp(remoteIp);
            	
            	log.debug("RibApp ribUpdate, remoteIp is: {}, deviceid is {}, params is: {}", remoteIp, deviceId, params);
            	
            	if(deviceId == null) {
            		return response(status,message);
            	}
            	
            	ipv4RouteTable = params.get().get("ipv4RouteTable");
            	ipv6RouteTable = params.get().get("ipv6RouteTable");
            	
//            	long time1 = System.nanoTime(); 
//            	Set<RibEntry> ribEntrySet = adminList();
            	Set<RibEntry> ribEntrySet = ribAdminService.drRibEntryListByDeviceId(deviceId);
//            	long time2 = System.nanoTime();
//            	log.info("process time={} us, adminList()", (time2-time1)/1000);
            	
            	ribEntryMapBefore = new HashMap<RibEntry, Boolean>();
            	ribEntryMapNow = new HashMap<RibEntry, Boolean>();
            	
            	for(RibEntry ribEntry : ribEntrySet) {
//            		if(ribEntry.deviceId().toString().equals(deviceId.toString())) {
            			ribEntryMapBefore.put(ribEntry, false);
            			log.debug("adminDel entry :{}", ribEntry);
//            		}
            	}
            	
            	for(int i=0;i<ipv4RouteTable.size();i++) {
            		JsonNode ipv4RouteEntry = ipv4RouteTable.get(i);
            		
            		destination = ipv4RouteEntry.get("destination").asText();
            		mask = ipv4RouteEntry.get("mask").asInt();
            		intf = ipv4RouteEntry.get("interface").asText();
            		
//            		if(LO_INTERFACE_NAME.equals(intf)) {
//            			continue;
//            		}
            		
            		Ip4Prefix prefix = Ip4Prefix.valueOf(Ip4Address.valueOf(destination), mask);
            		
            		log.debug("ipv4RouteEntry.has(\"nextHop\")"+ipv4RouteEntry.has("nextHop")+"\n");
            		if(ipv4RouteEntry.has("nextHop")) {
                		nextHop = ipv4RouteEntry.get("nextHop").asText();
                		nexthopIp = IpAddress.valueOf(nextHop);
            		}else {
                		nexthopIp = null;
            		}
            		ribEntryMapNow.put(new RibEntry(deviceId,RibEntry.Source.FPM, prefix, nexthopIp), false);
            	}
            	
            	for(int j=0;j<ipv6RouteTable.size();j++) {
            		JsonNode ipv6RouteEntry = ipv6RouteTable.get(j);
            		
        			destination = ipv6RouteEntry.get("destination").asText();
            		mask = ipv6RouteEntry.get("mask").asInt();
            		intf = ipv6RouteEntry.get("interface").asText();
            		
//            		if(LO_INTERFACE_NAME.equals(intf)) {
//            			continue;
//            		}
            		
            		//屏蔽lo网卡带来的包含0.0.0.0以及2002:开头路由
            		if(destination.contains("0.0.0.0") || destination.startsWith("2002:")) {
            			continue;
            		}
            		//屏蔽lo网卡带来的::/96路由
            		if(destination.contains("::") && mask==96) {
            			continue;
            		}
            		
            		Ip6Prefix prefix = Ip6Prefix.valueOf(Ip6Address.valueOf(destination), mask);
            		
            		log.debug("ipv6RouteEntry.has(\"nextHop\")"+ipv6RouteEntry.has("nextHop")+"\n");	
            		if(ipv6RouteEntry.has("nextHop")) {
                		nextHop = ipv6RouteEntry.get("nextHop").asText();
                		nexthopIp = IpAddress.valueOf(nextHop);
                		
                		log.debug("ribUpdate nextHop={}", nextHop);
                		log.debug("ribUpdate isLinkLocalAddress={}", IPv6.isLinkLocalAddress(nexthopIp.toOctets()));
                		if(IPv6.isLinkLocalAddress(nexthopIp.toOctets())) {
                			nexthopIp = getConifgInterfaceIpv6ByLocalLinkAddress(nexthopIp.toOctets(), deviceId.toString(), nexthopIp);
                		}
            		}else {
            			nexthopIp = null;
            		}
            		ribEntryMapNow.put(new RibEntry(deviceId,RibEntry.Source.FPM, prefix, nexthopIp), false);
            	}
            	log.debug("ribUpdate ribEntryMapBefore={}", ribEntryMapBefore);
            	log.debug("ribUpdate ribEntryMapNow={}", ribEntryMapNow);
            	for(RibEntry ribEntryNow : ribEntryMapNow.keySet()) {
            		if(ribEntryMapBefore.containsKey(ribEntryNow)) {
            			ribEntryMapBefore.replace(ribEntryNow, true);
            			ribEntryMapNow.replace(ribEntryNow, true);
            		}
            	}
            	
//            	long time3 = System.nanoTime();
            	for(RibEntry ribEntryBefore : ribEntryMapBefore.keySet()) {
            		if(ribEntryMapBefore.get(ribEntryBefore) == false) {
            			log.debug("ribUpdate adminDel={}, remoteIp is: {}, deviceid is {}", ribEntryBefore, remoteIp, deviceId);
            			ribAdminService.adminDel(ribEntryBefore);
            		}
            	}
            	for(RibEntry ribEntryNow : ribEntryMapNow.keySet()) {
            		if(ribEntryMapNow.get(ribEntryNow) == false) {
            			log.debug("ribUpdate adminAdd={}, remoteIp is: {}, deviceid is {}", ribEntryNow, remoteIp, deviceId);
            			ribAdminService.adminAdd(ribEntryNow);
            		}
            	}
//            	long time4 = System.nanoTime();
//            	log.info("process time={} us, adminDel(), adminAdd()", (time4-time3)/1000);
        	}catch (Exception e) {
        		log.error(e.getMessage(), e);
//				log.error("ribUpdate Exception, {}", e.toString());
//				response = response(status,message);
//				return response;
			} finally {
				ribEntryMapBefore = null;
				ribEntryMapNow = null;
			}
        }else {
        	status = -1;
    		message = "Error in request parameter !!!";
		}
        response = response(status,message);
        
//        long endTime = System.nanoTime();
//        log.info("process time={} us", (endTime-startTime)/1000);
        
		return response;

    }
	
	
	private ObjectNode response(int status,String message) {
		ObjectNode node = mapper.createObjectNode();
		
		try {
			node.put("status", status);
			node.put("message", message);
			
			return node;
		}catch (Exception e) {
			log.error(e.getMessage().toString());
		}
		
		return node;
	}
	
    private IpAddress getConifgInterfaceIpv6ByLocalLinkAddress(byte[] linkLocalAddress, String deviceId, IpAddress nexthopIp) {
    	log.debug("getConifgInterfaceIpv6ByLocalLinkAddress, linkLocalAddress={}, deviceId={}", Ethernet.bytesToHex(linkLocalAddress), deviceId);
    	String conifgInterfaceIpv6 = null;
    	byte[] macAddress = IPv6.getMacAddress(linkLocalAddress);
    	Set<Interface> interfaceMac = interfaceService.getInterfaces();
    	for(Interface intf : interfaceMac) {
    		if(Arrays.equals(intf.mac().toBytes(), macAddress)) {
    			for(InterfaceIpAddress item : intf.ipAddressesList()) {
    				if(item.ipAddress().isIp6()) {
    					conifgInterfaceIpv6 = item.ipAddress().toString();
    					break;
    				}
    			}
    			break; 
    		}
    	}
    	
    	//该local link地址非onos管控设备所配置，直接使用local link
    	if(conifgInterfaceIpv6 == null) {
    		return nexthopIp;
    	}
    	log.debug("getConifgInterfaceIpv6ByLocalLinkAddress, conifgInterfaceIpv6={}", conifgInterfaceIpv6);
    	return IpAddress.valueOf(conifgInterfaceIpv6);
    }
	

	@Override
	public void adminAdd(DynamicRoutingEntry dynamicRoutingEntry) {
		DynamicRoutingConfig dynamicRoutingConfig = netcfgService.getConfig(appId, CONFIG_CLASS);
		if(dynamicRoutingConfig == null) {
			dynamicRoutingConfig = netcfgService.addConfig(appId, CONFIG_CLASS);
		}
		dynamicRoutingConfig.add(dynamicRoutingEntry);
		netcfgService.applyConfig(appId, CONFIG_CLASS, dynamicRoutingConfig.node());
	}

	@Override
	public void adminDel(DynamicRoutingEntry dynamicRoutingEntry) {
		DynamicRoutingConfig dynamicRoutingConfig = netcfgService.getConfig(appId, CONFIG_CLASS);
		if(dynamicRoutingConfig != null) {
			dynamicRoutingConfig.del(dynamicRoutingEntry);
			netcfgService.applyConfig(appId, CONFIG_CLASS, dynamicRoutingConfig.node());	
		}
	}
	
	@Override
	public Set<DynamicRoutingEntry> adminList() {
		DynamicRoutingConfig dynamicRoutingConfig = netcfgService.getConfig(appId, CONFIG_CLASS);
		if(dynamicRoutingConfig != null) {
			return dynamicRoutingConfig.getAll();
		}
		return new HashSet<DynamicRoutingEntry>();
	}
	
	@Override
	public void executeDynamicRoutingConfig(String deviceId) {
		log.info("executeDynamicRoutingConfig, deviceId="+deviceId);
		String managementIp = getManagementIpByDeviceId(deviceId);
		if(managementIp == null) {
			log.info("executeDynamicRoutingConfig, can not get managementIp by deviceId");
			return;
		}
		List<DynamicRoutingEntry> dynamicRoutingEntryList = getDynamicRoutingEntriesByDeviceId(deviceId);
		List<Interface> interfaceList = getInterfaceByDeviceId(deviceId);
		uploadConfigFilesToVM(deviceId, managementIp, dynamicRoutingEntryList, interfaceList);
	}
	
	@Override
	public void clearDynamicRoutingConfig(String deviceId) {
		log.info("clearDynamicRoutingConfig, deviceId="+deviceId);
		
		String managementIp = getManagementIpByDeviceId(deviceId);
		String uploadFileUrl = getUploadFileUrl(managementIp);
		
		//zebra
		String zebraStr = generateZebraConf(null);
		Utils.uploadFile(uploadFileUrl, Const.ZEBRA_CONF_NAME, zebraStr);
		
		//daemons，设置ospfv2, ospfv3, isis均关闭以让虚拟机停止使用
//		String daemonsStr = generateDaemonsConf(false, false, false, false, false);
//		Utils.uploadFile(uploadFileUrl, Conf.DAEMONS_CONF_NAME, daemonsStr);
		
		Utils.uploadFile(uploadFileUrl, Const.CLEAR_CONF_NAME, "clear");
	}
	
	public void clearRibEntry(String deviceId) {
		log.info("clearRibEntry begin, deviceId="+deviceId);
		Collection<RibEntry> ribEntrySet = ribAdminService.drRibEntryListByDeviceId(DeviceId.deviceId(deviceId));
		log.info("clearRibEntry ribEntrySet size={}", ribEntrySet.size());
		for(RibEntry ribEntry : ribEntrySet) {
			log.info("clearRibEntry deleteRibEntry ribEntry={}", ribEntry);
			ribAdminService.adminDel(ribEntry);
		}
		log.info("clearRibEntry end, deviceId="+deviceId);
	}
	
	@Override
	public DeviceId getDeviceIdByVmIp(String vmIp) {
		log.debug("getDeviceIdByVmIp, vmIp={}",vmIp);
		DeviceId deviceId = null;
//		for(String str : kvmDeviceIdMap.keySet()) {
//			log.info("getDeviceIdByVmIp, test kvmDeviceIdMap, key={}, value={}",str, kvmDeviceIdMap.get(str));
//		}
		String device = kvmDeviceIdMap.get(vmIp);
		if(device != null) {
			deviceId = DeviceId.deviceId(device);
			log.debug("getDeviceIdByVmIp, return deviceId={}",deviceId);
		}
		return deviceId;
	}
	
	private void establishOVSDB() {
		log.info("Establish ovsdb connection");
		if(!isOvsdbConnected()) {
			log.info("connect local ovsdb " + Const.OVSDB_IP + ":" + Const.OVSDB_PORT_NUM);
			ovsdbController.connect(IpAddress.valueOf(Const.OVSDB_IP), TpPort.tpPort(Const.OVSDB_PORT_NUM));
		}
	}
	
	private void establishLibvirt() {
		log.info("Establish virtual machine connection");
		try {
			libvirtConnect = new Connect(Const.LIBVIRT_CONNECT_URL, false);
		} catch (LibvirtException e) {
			log.error(e.getMessage());
		}
	}
	
	private void establishKVM() {
		try {
			Thread.sleep(1000L*60);
			Device device = deviceService.getDevice(DeviceId.deviceId("ovsdb:" + "127.0.0.1"));
			
			//创建网桥及对应隧道接口（查询如无则创建）
			createBridges4Kvm(device);
			
			//创建默认存储池
			createDefaultVolPool(libvirtConnect);
			//创建管理网络
			createManagementNetwork(libvirtConnect);
			
			//创建虚机
			createVMs(libvirtConnect);
			
			//为已存在device分配虚拟机
			//目前无需考虑该情况，监听DeviceStatusEvent处理
//			assignVMForExistedPofSwitch();
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}
	
	private void assignVMForExistedPofSwitch() {
		log.info("assignVMForExistedPofSwitch begin");
		deviceService.getAvailableDevices().forEach(new Consumer<Device>() {
			@Override
			public void accept(Device t) {
				String deviceId = t.id().toString();
				if(!(CheckDevice.checkPof(t.id()) || CheckDevice.checkP4(t.id()))) {
					log.info("assignVMForExistedPofSwitch, device {} is not pof or p4 device", deviceId);
					return;
				}
				synchronized (this) {
					NodeId master = mastershipService.getMasterFor(t.id());
					log.info("assignVMForExistedPofSwitch, device={}, master={}, local={}", deviceId, master, local);
					if(Objects.equals(local, master)) {
						assignVMForPofSwitch(t.id());
						executeDynamicRoutingConfig(deviceId);
					}
				}
			}
		});
		log.info("assignVMForExistedPofSwitch end");
	}
	
	private void releaseVMs() {
		log.info("releaseVMs begin");
		try {
			deviceService.getAvailableDevices().forEach(new Consumer<Device>() {
				@Override
				public void accept(Device t) {
					String deviceId = t.id().toString();
					if(!(CheckDevice.checkPof(t.id()) || CheckDevice.checkP4(t.id()))) {
						log.info("releaseVMs, device {} is not pof device, do nothing", deviceId);
						return;
					}
					synchronized (this) {
						clearDynamicRoutingConfig(deviceId);
						releaseVMFromPofSwitch(t.id());
						clearRibEntry(deviceId);
					}
				}
			});
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}

		log.info("releaseVMs end");
	}
	
	private List<Interface> getInterfaceByDeviceId(String deviceId) {
		DeviceId device = DeviceId.deviceId(deviceId);
		List<Interface> interfaceList = new LinkedList<Interface>();
		Set<Interface> Interfaces = interfaceService.getInterfaces();
		for(Interface item : Interfaces) {
			if(item.connectPoint().deviceId().equals(device)) {
				interfaceList.add(item);
			}
		}
		return interfaceList;
	}
	
	
	private String getManagementIpByDeviceId(String deviceId) {
		String managementIp = null;
		if(kvmDeviceIdMap.containsValue(deviceId)) {
			Set<String> keySet = kvmDeviceIdMap.keySet();
			for(String key : keySet) {
				if(kvmDeviceIdMap.get(key).equals(deviceId)) {
					managementIp = key;
					break;
				}
			}
		}
		return managementIp;
	}
	
	private List<DynamicRoutingEntry> getDynamicRoutingEntriesByDeviceId(String deviceId) {
		Set<DynamicRoutingEntry> allEntries = adminList();
		List<DynamicRoutingEntry> list = new LinkedList<DynamicRoutingEntry>();
		for(DynamicRoutingEntry entry : allEntries) {
			if(isPortBelongsToDevice(deviceId, entry.getPort())) {
				list.add(entry);
			}
		}
		return list;
	}
	
	private boolean isPortBelongsToDevice(String deviceId, String port) {
		String portDeviceId = "";
		if(port.contains("/")) {
			portDeviceId = port.split("/")[0];
		} else {
			portDeviceId = port;
		}
		if(deviceId.equals(portDeviceId)) {
			return true;
		} else {
			return false;
		}
	}

	private String getUploadFileUrl(String managementIp) {
		return "http://" + managementIp + ":8081/home/jiaxh";
	}
	
	private void uploadConfigFilesToVM(String deviceId, String managementIp, List<DynamicRoutingEntry> dynamicRoutingEntryList, List<Interface> interfaceList) {
		String uploadFileUrl = getUploadFileUrl(managementIp);
		//zebra
		String zebraStr = generateZebraConf(interfaceList);
//		log.info("zebraStr:\n{}",zebraStr);
		Utils.uploadFile(uploadFileUrl, Const.ZEBRA_CONF_NAME, zebraStr);
		
		//static
		String staticStr = generateStaticConf(dynamicRoutingEntryList);
		Utils.uploadFile(uploadFileUrl, Const.STATICD_CONF_NAME, staticStr);

		//ospfv2
		String ospfv2Str = generateOSPFv2Conf(deviceId, managementIp, interfaceList, dynamicRoutingEntryList);
//		log.info("ospfv2Str:\n{}",ospfv2Str);
		Utils.uploadFile(uploadFileUrl, Const.OSPFD_CONF_NAME, ospfv2Str);
		
		//ospfv3
		String ospfv3Str = generateOSPFv3Conf(deviceId, managementIp, dynamicRoutingEntryList);
//		log.info("ospfv3Str:\n{}",ospfv3Str);
		Utils.uploadFile(uploadFileUrl, Const.OSPF6D_CONF_NAME, ospfv3Str);
		
		//isis
		String isisStr = generateISISConf(deviceId, managementIp, dynamicRoutingEntryList, interfaceList);
//		log.info("isisStr:\n{}",isisStr);
		Utils.uploadFile(uploadFileUrl, Const.ISISD_CONF_NAME, isisStr);
		
		//mac
		String macStr = generateInterfaceConf(interfaceList);
//		log.info("macStr:\n{}",macStr);
		Utils.uploadFile(uploadFileUrl, Const.INTERFACE_CONF_NAME, macStr);
		
		//daemons，目前设置ospfv2, ospfv3, isis均启用
		String daemonsStr = generateDaemonsConf(true, true, true, true, true);
//		log.info("daemonsStr:\n{}",daemonsStr);
		Utils.uploadFile(uploadFileUrl, Const.DAEMONS_CONF_NAME, daemonsStr);
	}
	
	private void prepareKvmImgs() {
		File srcFile = new File(Const.VM_VOL_PATH + Const.BASIC_VM_STORAGE_VOL_NAME);
		Collection<KvmObject> KvmObjects = kvmObjectMap.values();
		for(KvmObject kvmObject : KvmObjects) {
			File file = new File(Const.VM_VOL_PATH + kvmObject.getImgName());
			if(!file.exists()) {
				log.info(kvmObject.getImgName() + " does not exist, create it");
				Utils.copyByFileChannel(srcFile, file);
			}
		}
	}
	
	private boolean initializeKvmObjects() {
		kvmDeviceIdMap = Maps.newConcurrentMap();
		kvmObjectMap = Maps.newConcurrentMap();
		vniPortMap = Maps.newConcurrentMap();
		
		for(int vmNum = 0; vmNum < Const.VM_NUM; vmNum++) {
			KvmObject kvmObject = new KvmObject();
			kvmObject.setName(Utils.getVmName(vmNum));
			kvmObject.setManagementPortMacAddress(Utils.getMac4Kvm(2, vmNum, 0));
			kvmObject.setManagementIp(Utils.getManagementIp(vmNum));
			kvmObject.setImgName(Utils.getVMVolName(vmNum));
			
			List<KvmExchangePort> exchangePorts = new LinkedList<KvmExchangePort>();
			for(int portNum = 0; portNum < Const.VM_PORT_NUM; portNum++) {
				KvmExchangePort kvmExchangePort = new KvmExchangePort();
				kvmExchangePort.setMacAddress(Utils.getMac4Kvm(3, vmNum, portNum));
				kvmExchangePort.setBridgeName(Utils.getBridgeName(vmNum, portNum));
				kvmExchangePort.setTunnelKey(Utils.getTunnelKey(vmNum, portNum));
				kvmExchangePort.setVxlanTunnelName(Utils.getVxlanName(vmNum, portNum));
				kvmExchangePort.setPortNum(portNum);
				kvmExchangePort.setManagementIp(Utils.getManagementIp(vmNum));
				exchangePorts.add(kvmExchangePort);
				vniPortMap.put(kvmExchangePort.getTunnelKey(), kvmExchangePort);
			}
			kvmObject.setExchangePorts(exchangePorts);
			kvmObjectMap.put(kvmObject.getManagementIp(), kvmObject);
		}
		return true;
	}
    
	private boolean createBridges4Kvm(Device device) {
		log.info("createBridge, device="+device);
		if(device == null) {
        	log.error("device is null");
        	return false;
		}
		BridgeConfig bridgeConfig = device.as(BridgeConfig.class);
        if(bridgeConfig == null) {
        	log.error("bridgeConfig is null");
        	return false;
        }
		InterfaceConfig ifaceConfig = device.as(InterfaceConfig.class);
        if(ifaceConfig == null) {
        	log.error("ifaceConfig is null");
        	return false;
        }
        Collection<BridgeDescription> bridgeCollection = null;
        try {
        	//该接口无网桥时会NullPointerException报错
        	bridgeCollection = bridgeConfig.getBridges();	
        } catch (NullPointerException e) {
        	log.info("there is no bridges now, createBridges4Kvm");
        }
        Collection<String> bridgeNames = new LinkedList<String>();
        if(bridgeCollection != null) {
        	for(BridgeDescription bridgeDescription : bridgeCollection) {
            	bridgeNames.add(bridgeDescription.name());
            }	
        }
        Collection<KvmObject> KvmObjects = kvmObjectMap.values();
        for(KvmObject kvmObject : KvmObjects) {
        	for(KvmExchangePort kvmExchangePort : kvmObject.getExchangePorts()) {
        		String bridgeName = kvmExchangePort.getBridgeName();
        		String tunnelName = kvmExchangePort.getVxlanTunnelName();
        		if(!bridgeNames.contains(bridgeName)) {
        			boolean bridgeResult = createBridge(bridgeConfig, bridgeName);
        			if(bridgeResult == false) {
        				log.error("createBridge " + bridgeName + "false");
        				return false;
        			}
        			try {
						Thread.sleep(100L);
					} catch (InterruptedException e) {
						log.error(e.getMessage(), e);
					}
        			boolean tunnelResult = createVxlanTunnel(ifaceConfig, bridgeName, tunnelName, Const.VXLAN_LOCAL_IP, Const.VXLAN_REMOTE_IP, kvmExchangePort.getTunnelKey());
        			if(tunnelResult == false) {
        				log.error("createTunnel " + tunnelName + "false");
        				return false;
        			}
        			try {
						Thread.sleep(200L);
					} catch (InterruptedException e) {
						log.error(e.getMessage(), e);
					}
        		}
        	}
        }
        return true;
	}
	
	private boolean createBridge(BridgeConfig bridgeConfig, String bridgeName) {
		log.info("createBridge, bridgeConfig="+bridgeConfig+",bridgeName="+bridgeName);
		BridgeDescription.Builder builder = DefaultBridgeDescription.builder()
				.name(bridgeName)
//				.failMode(BridgeDescription.FailMode.STANDALONE)
				.enableLocalController();

        boolean result = bridgeConfig.addBridge(builder.build());
        log.info("createBridge, result="+result);
        return result;
	}
	
	private boolean createVxlanTunnel(InterfaceConfig ifaceConfig, String bridgeName, String interfaceName, String localIp, String remoteIp, int tunnelKey) {
		log.info("createVxlanTunnel, ifaceConfig="+ifaceConfig+",bridgeName="+bridgeName+",interfaceName="+interfaceName+",remoteIp="+remoteIp+",tunnelKey="+tunnelKey);
		
        TunnelDescription.Builder tdBuilder =
                DefaultTunnelDescription.builder()
                .deviceId(bridgeName)
                .ifaceName(interfaceName)
                .local(new TunnelEndPoint(localIp))
                .remote(new TunnelEndPoint(remoteIp))
                .key(new TunnelKey(tunnelKey))
                .type(TunnelDescription.Type.VXLAN);
        TunnelDescription tunnelDesc = tdBuilder.build();

        boolean result = ifaceConfig.addTunnelMode(interfaceName, tunnelDesc); 
        log.info("createVxlanTunnel, result="+result);
        return result;
	}
	
	//TODO
	//测试用,ifaceConfig.getInterfaces()接口调用失败,未实现
	private boolean removeAllTunnels(Device device) {
		log.info("removeAllTunnels device="+device);
		InterfaceConfig ifaceConfig = device.as(InterfaceConfig.class);
        if(ifaceConfig == null) {
        	log.error("ifaceConfig is null");
        	return false;
        }
        List<DeviceInterfaceDescription> lists = ifaceConfig.getInterfaces();
        for(DeviceInterfaceDescription item : lists) {
        	ifaceConfig.removeTunnelMode(item.name());
        }
        return true;
	}
	
	//测试用
	private void removeAllBridgesAndTunnels(Device device) {
		Collection<KvmObject> KvmObjects = kvmObjectMap.values();
		if(KvmObjects != null) {
			BridgeConfig bridgeConfig = device.as(BridgeConfig.class);
			for(KvmObject kvmObject : KvmObjects) {
				for(KvmExchangePort kvmExchangePort : kvmObject.getExchangePorts()) {
					try {
						BridgeName bridgeName = BridgeName.bridgeName(kvmExchangePort.getBridgeName());
						bridgeConfig.deletePort(bridgeName, kvmExchangePort.getVxlanTunnelName());
						bridgeConfig.deleteBridge(bridgeName);
					} catch (Exception e) {
						
					}
				}
			}
		}
	}
	
	private boolean isOvsdbConnected() {
		OvsdbNodeId ovsdb = new OvsdbNodeId(IpAddress.valueOf(Const.OVSDB_IP), Const.OVSDB_PORT_NUM);
		OvsdbClientService client = ovsdbController.getOvsdbClient(ovsdb);
        return deviceService.isAvailable(Utils.getOvsdDeviceId()) &&
                client != null &&
                client.isConnected();
	}
	
	private boolean createDefaultVolPool(Connect connect) {
		log.info("createDefaultVolPool begin");
		try {
			StoragePool storagePool = connect.storagePoolLookupByName(Const.DEFAULT_POOL_NAME);
			if (storagePool != null) {
				log.info("storage pool exists, do nothing");
				return true;
			}
		} catch (LibvirtException e) {
			if (e.getMessage() != null && e.getMessage().contains("Storage pool not found")) {
				log.info("storage pool does not exist, create it");
			} else {
				log.error(e.getMessage());
				return false;
			}
		}
		//修改基模板xml的uuid，capacity，allocation，available
		try {
			SAXReader reader = new SAXReader();
			Document document = reader.read(this.getClass().getClassLoader().getResourceAsStream("xml/vm-pool.xml"));
			
			String xmlDescBasic = document.asXML();
			log.debug("xmlDescBasic:\n" + xmlDescBasic);
			
			Element rootElement = document.getRootElement();
			rootElement.element("uuid").setText(UUID.randomUUID().toString());
			rootElement.element("capacity").setText(String.valueOf(500L*1024L*1024L*1024L));
			rootElement.element("allocation").setText("0");
			rootElement.element("available").setText(String.valueOf(500L*1024L*1024L*1024L));
			
			String xmlDesc = document.asXML();
			log.debug("after:\n" + xmlDesc);
			
			//根据xml创建新的存储池
			StoragePool storagePool = connect.storagePoolDefineXML(xmlDesc, 0);
			storagePool.setAutostart(1);
			storagePool.create(0);
		} catch (DocumentException e) {
			log.error(e.getMessage());
			return false;
		} catch (LibvirtException e) {
			log.error(e.getMessage());
			return false;
		}
		log.info("createDefaultVolPool success");
		return true;
	}
	
	private boolean createManagementNetwork(Connect connect) {
		log.info("createManagementNetwork begin");
		// 删除原有default网络
		try {
			Network network = connect.networkLookupByName(Const.DEFAULT_NET_NAME);
			if(network.isActive() == 1) {
				network.destroy();	
			}
			network.undefine();
			log.info("default network deleted");
		} catch (LibvirtException e) {
			if (e.getMessage() != null && e.getMessage().contains("Network not found")) {
				log.info("default network does not exist");
			} else {
				log.error(e.getMessage());
				return false;
			}
		}

		// 检查管理网络是否存在，已存在则不再创建
		try {
			Network network = connect.networkLookupByName(Const.MANAGEMENT_NET_NAME);
			if (network != null) {
				log.info("management network exists, do nothing");
				return true;
			}
		} catch (LibvirtException e) {
			if (e.getMessage() != null && e.getMessage().contains("Network not found")) {
				log.info("management network does not exist, create it");
			} else {
				log.error(e.getMessage());
				return false;
			}
		}

		//修改基模板xml的name，uuid,mac地址,dhcp配置
		try {
			SAXReader reader = new SAXReader();
			Document document = reader.read(this.getClass().getClassLoader().getResourceAsStream("xml/network-management.xml"));
			
			String xmlDescBasic = document.asXML();
			log.debug("xmlDescBasic:\n" + xmlDescBasic);
			
			Element rootElement = document.getRootElement();
			rootElement.element("name").setText(Const.MANAGEMENT_NET_NAME);
			rootElement.element("uuid").setText(UUID.randomUUID().toString());
			rootElement.element("mac").addAttribute("address", Utils.getMac4Kvm(1, 0, 0));
			List<Element> hostElements = rootElement.element("ip").element("dhcp").elements("host");
			for(Element hostElement : hostElements) {
				hostElement.getParent().remove(hostElement);
			}
			Collection<KvmObject> KvmObjects = kvmObjectMap.values();
			for(KvmObject kvmObject : KvmObjects) {
				Element hostElement = rootElement.element("ip").element("dhcp").addElement("host");
				hostElement.addAttribute("mac", kvmObject.getManagementPortMacAddress());
				hostElement.addAttribute("name", kvmObject.getName());
				hostElement.addAttribute("ip", kvmObject.getManagementIp());
			}
			String xmlDesc = document.asXML();
			log.debug("after:\n" + xmlDesc);
			
			//根据xml创建新的网络
	        Network newNetwork = connect.networkDefineXML(xmlDesc);
	        newNetwork.setAutostart(true);
	        newNetwork.create();
		} catch (DocumentException e) {
			log.error(e.getMessage());
			return false;
		} catch (LibvirtException e) {
			log.error(e.getMessage());
			return false;
		}
		log.info("createManagementNetwork success");
		return true;
	}
	
	private void createVMs(Connect connect) {
		Collection<KvmObject> KvmObjects = kvmObjectMap.values();
		for(KvmObject kvmObject : KvmObjects) {
			createVM(connect, kvmObject);
		}
	}
	
	private boolean createVM(Connect connect, KvmObject kvmObject) {
		log.info("createVM, kvmObject="+kvmObject);
		String domainName = kvmObject.getName();
		//查询主机是否已创建
		try {
			Domain domain = connect.domainLookupByName(domainName);
			if (domain != null) {
				if(domain.isActive() == 0) {
					domain.create();
				}
				log.info(domainName + " virtual machine exists, start it if it is not running");
				return true;
			}
		} catch (LibvirtException e) {
			if (e.getMessage() != null && e.getMessage().contains("Domain not found")) {
				log.info(domainName + " virtual machine does not exist, create it");
			} else {
				log.error(e.getMessage());
				return false;
			}
		}
		
		//修改基模板xml的name、uuid、memory、currentMemory、vcpu、source、interface
		try {
			SAXReader reader = new SAXReader();
			Document document = reader.read(this.getClass().getClassLoader().getResourceAsStream("xml/vm-domain.xml"));
			
			String xmlDescBasic = document.asXML();
			log.debug("xmlDescBasic:\n" + xmlDescBasic);
			Element rootElement = document.getRootElement();
			rootElement.element("name").setText(domainName);
			rootElement.element("uuid").setText(UUID.randomUUID().toString());
			rootElement.element("memory").setText(String.valueOf(Const.VM_MEM_SIZE_KIB));
			rootElement.element("currentMemory").setText(String.valueOf(Const.VM_MEM_SIZE_KIB));
			rootElement.element("vcpu").setText(String.valueOf(Const.VM_MEM_CPU));
			Element deviceElement = rootElement.element("devices");
			deviceElement.element("disk").element("source").addAttribute("file", Const.VM_VOL_PATH + kvmObject.getImgName());
			
			//删除基模板的interface
			List<Element> interfaceElements = deviceElement.elements("interface");
			for(Element interfaceElement : interfaceElements) {
				interfaceElement.getParent().remove(interfaceElement);
			}
			//增加管理口interface
			{
				Element managementElement = deviceElement.addElement("interface");
				managementElement.addAttribute("type", "network");
				managementElement.addElement("mac").addAttribute("address", kvmObject.getManagementPortMacAddress());
				managementElement.addElement("source").addAttribute("network", Const.MANAGEMENT_NET_NAME);
				managementElement.addElement("model").addAttribute("type", "virtio");
				Element addressElement = managementElement.addElement("address");
				addressElement.addAttribute("type", "pci");
				addressElement.addAttribute("domain", "0x0000");
				addressElement.addAttribute("bus", "0x00");
				addressElement.addAttribute("slot", "0x03");
				addressElement.addAttribute("function", "0x0");
			}
			//增加网口桥接
			for(KvmExchangePort kvmExchangePort : kvmObject.getExchangePorts()) {
				Element bridgeInterfaceElement = deviceElement.addElement("interface");
				bridgeInterfaceElement.addAttribute("type", "bridge");
				bridgeInterfaceElement.addElement("mac").addAttribute("address", kvmExchangePort.getMacAddress());
				bridgeInterfaceElement.addElement("source").addAttribute("bridge", kvmExchangePort.getBridgeName());
				bridgeInterfaceElement.addElement("virtualport").addAttribute("type", "openvswitch");
				bridgeInterfaceElement.addElement("model").addAttribute("type", "virtio");
				Element bridgeAddressElement = bridgeInterfaceElement.addElement("address");
				bridgeAddressElement.addAttribute("type", "pci");
				bridgeAddressElement.addAttribute("domain", "0x0000");
				bridgeAddressElement.addAttribute("bus", "0x00");
				bridgeAddressElement.addAttribute("slot", Utils.getSlot(kvmExchangePort.getPortNum()));
				bridgeAddressElement.addAttribute("function", "0x0");
			}
			String xmlDesc = document.asXML();
			log.debug("after:\n" + xmlDesc);
			
			Domain domain = connect.domainDefineXML(xmlDesc);
	        domain.setAutostart(false);
	        //定义完后直接启动
	        domain.create(); 
		} catch (DocumentException e) {
			log.error(e.getMessage());
			return false;
		} catch (LibvirtException e) {
			log.error(e.getMessage());
			return false;
		}
		log.info("create virtual machine " + domainName + " success");
		return true;
	}
	
	//测试用
	private void listStoragePool(Connect connect) {
    	log.info("list storage pool execute succeeded");
        String[] pools;
		try {
			pools = connect.listStoragePools();
	        System.out.println("存储池个数："+pools.length);
	        for (String pool : pools) {
	        	log.info("存储池名称："+ pool);
	        }
		} catch (LibvirtException e) {
			log.error(e.getMessage());
		}
    }
	
	public String generateDaemonsConf(boolean zebra, boolean ospfd, boolean ospf6d, boolean isisd, boolean fpm) {
		BufferedReader br = null;
		StringBuilder sb = new StringBuilder();
		try {
			br = new BufferedReader(new InputStreamReader(this.getClass().getClassLoader().getResourceAsStream("file/daemons.conf")));
			String readLine = null;
			while((readLine = br.readLine()) != null) {
				String[] args = readLine.split("=");
				switch(args[0]) {
				case "zebra":
					if(zebra) {
						sb.append("zebra");
						sb.append("=");
						sb.append("yes");
						sb.append(Const.LINE_END);
					} else {
						sb.append(readLine);
						sb.append(Const.LINE_END);
					}
					break;
				case "ospfd":
					if(ospfd) {
						sb.append("ospfd");
						sb.append("=");
						sb.append("yes");
						sb.append(Const.LINE_END);
					} else {
						sb.append(readLine);
						sb.append(Const.LINE_END);
					}
					break;
				case "ospf6d":
					if(ospf6d) {
						sb.append("ospf6d");
						sb.append("=");
						sb.append("yes");
						sb.append(Const.LINE_END);
					} else {
						sb.append(readLine);
						sb.append(Const.LINE_END);
					}
					break;
				case "isisd":
					if(isisd) {
						sb.append("isisd");
						sb.append("=");
						sb.append("yes");
						sb.append(Const.LINE_END);
					} else {
						sb.append(readLine);
						sb.append(Const.LINE_END);
					}
					break;
				case "zebra_options":
					if(fpm) {
						sb.append(readLine);
						sb.append(Const.LINE_END);
					} else {
						sb.append("zebra_options=\"  -A 127.0.0.1 -s 90000000\"");
						sb.append(Const.LINE_END);
					}
					break;
				default:
					sb.append(readLine);
					sb.append(Const.LINE_END);
					break;
				}
			}
		} catch (FileNotFoundException e) {
			log.error(e.getMessage());
		} catch (IOException e) {
			log.error(e.getMessage());
		} finally {
			if(br != null) {
				try {
					br.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
		}
		return sb.toString();
	}
	
	public String generateZebraConf(List<Interface> list) {
		StringBuilder sb = new StringBuilder();
		sb.append("hostname Router");
		sb.append(Const.LINE_END);
		sb.append("password zebra");
		sb.append(Const.LINE_END);
		sb.append("enable password zebra");
		sb.append(Const.LINE_END);
		sb.append("!");
		sb.append(Const.LINE_END);
		sb.append("log file /var/log/frr/zebra.log");
		sb.append(Const.LINE_END);
		
		if(list != null) {
			for(Interface item : list) {
				List<InterfaceIpAddress> ipList = item.ipAddressesList();
				//仅考虑至多ipv4和ipv6各一个的情况
				String ipv4Address = null;
				String ipv6Address = null;
				String ipv6Prefix = null;
				for(InterfaceIpAddress ipAddress : ipList) {
					if(ipAddress.ipAddress().isIp4()) {
						ipv4Address = ipAddress.ipAddress().toString() + "/" 
								+ ipAddress.subnetAddress().getIp4Prefix().toString().split("/")[1];
					}
					if(ipAddress.ipAddress().isIp6()) {
						ipv6Address = ipAddress.ipAddress().toString() + "/"
								+ ipAddress.subnetAddress().getIp6Prefix().toString().split("/")[1];
						ipv6Prefix = ipAddress.subnetAddress().getIp6Prefix().toString();
					}
				}
				String portName = getVMPortName(item);
				portName = addVlanIdForPortName(portName, item);
				sb.append(generateInterfaceConfForZebra(portName, ipv4Address, ipv6Address, ipv6Prefix));
			}
		}
		sb.append(generateInterfaceConfForZebra("lo", null, null, null));
		return sb.toString();
	}
	
	private String addVlanIdForPortName(String portName, Interface item) {
		if(item.vlan().id() != VlanId.UNTAGGED) {
			return portName + "." + item.vlan().id(); 
		}
		return portName;
	}
	
	private String addVlanIdForPortName(String portName, String port) {
		Set<Interface> set = interfaceService.getInterfacesByPort(ConnectPoint.deviceConnectPoint(port));
		Optional<Interface> option = set.stream().findFirst();
		if(option.isPresent()) {
			portName = addVlanIdForPortName(portName, option.get());
		}
		return portName;
	}
	
	private String getVMPortName(Interface item) {
		return getVMPortNameBySwitchIndex(item.connectPoint().port().toLong());
	}
	
	private String getVMPortNameByStringPort(String port) {
		return getVMPortNameBySwitchIndex(Long.valueOf(port.split("/")[1]));
	}
	
	private String getVMPortNameBySwitchIndex(long index) {
		return "eth" + (1+index);
	}
	
	public String generateInterfaceConfForZebra(String interfaceName, String ipv4Address, String ipv6Address, String ipv6Prefix) {
		StringBuilder sb = new StringBuilder();
		sb.append("interface ");
		sb.append(interfaceName);
		sb.append(Const.LINE_END);
		sb.append("  link-detect");
		sb.append(Const.LINE_END);
		sb.append("  no ipv6 nd suppress-ra");
		sb.append(Const.LINE_END);
		if(ipv4Address != null) {
			sb.append("  ip address ");
			sb.append(ipv4Address);
			sb.append(Const.LINE_END);
		}
		if(ipv6Address != null) {
			sb.append("  ipv6 address ");
			sb.append(ipv6Address);
			sb.append(Const.LINE_END);
		}
		if(ipv6Prefix != null) {
			sb.append("  ipv6 nd prefix ");
			sb.append(ipv6Prefix);
			sb.append(Const.LINE_END);
		}
		sb.append("!");
		sb.append(Const.LINE_END);
		return sb.toString();
	}
	
	public String generateStaticConf(List<DynamicRoutingEntry> dynamicRoutingEntryList) {
		StringBuilder sb = new StringBuilder();
		for(DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if(Const.PROTOCOL_TYPE_STATIC.equals(entry.getOption1())) {
				sb.append("ip route ");
				sb.append(entry.getOption2());
				sb.append(" ");
				sb.append(entry.getOption3());
				sb.append(Const.LINE_END);		
			}
		}
		return sb.toString();
	}
	
	public String generateOSPFv2Conf(String deviceId, String managementIp, List<Interface> interfaceList, List<DynamicRoutingEntry> dynamicRoutingEntryList) {
		DeviceId id = DeviceId.deviceId(deviceId);
		Device device = deviceService.getDevice(id);
		StringBuilder sb = new StringBuilder();
		sb.append("hostname HOSTNAME");
		sb.append(Const.LINE_END);
		sb.append("password PASSWORD");
		sb.append(Const.LINE_END);
		sb.append("enable password zebra");
		sb.append(Const.LINE_END);
		sb.append("log file /var/log/frr/ospfd.log");
		sb.append(Const.LINE_END);
		sb.append("!");
		sb.append(Const.LINE_END);
		sb.append("router ospf");
		sb.append(Const.LINE_END);
		
		//当前采用managementIp为ospfv2的router-id配置
		sb.append(" ospf router-id ");
		sb.append(Utils.getOSPFv2RouterId(device));
		sb.append(Const.LINE_END);
		
		for(DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			//option1为ospfv2,option2为area
			if(Const.PROTOCOL_TYPE_OSPFV2.equals(entry.getOption1())) {
				if(Const.TYPE_AREA.equals(entry.getOption2())) {
					//interfaceList中遍历查找相同port项
					for(Interface intf : interfaceList) {
						if(intf.connectPoint().toString().equals(entry.getPort())) {
							//iplist中的ipv4地址
							for(InterfaceIpAddress ipAddress : intf.ipAddressesList()) {
								if(ipAddress.ipAddress().isIp4()) {
									sb.append(" network ");
									sb.append(ipAddress.ipAddress().toString() + "/" 
											+ ipAddress.subnetAddress().getIp4Prefix().toString().split("/")[1]);
									sb.append(" area ");
									sb.append(entry.getOption3());
									sb.append(Const.LINE_END);
									break;	
								}
							}
							break;
						}
					}
				}
			}
		}
		
		//如已配置了static路由，配置ospfv2引入静态路由
		for(DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if(Const.PROTOCOL_TYPE_STATIC.equals(entry.getOption1())) {
				sb.append(" redistribute static");
				sb.append(Const.LINE_END);
				break;
			}
		}
		
		//如已配置了static缺省路由，配置ospfv2引入静态缺省路由
		for(DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if(Const.PROTOCOL_TYPE_STATIC.equals(entry.getOption1())) {
				if(Const.STATIC_IPV4_DEFAULT_ROUTE.equals(entry.getOption2())) {
					sb.append(" default-information originate");
					sb.append(Const.LINE_END);
					break;
				}
			}
		}
		sb.append("!");
		sb.append(Const.LINE_END);
		
		//interface配置，dead-interval
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_OSPFV2.equals(entry.getOption1())) {
				if (Const.OSPF_DEAD_INTERVAL.equals(entry.getOption2())) {
					sb.append("interface ");
					String portName = getVMPortNameByStringPort(entry.getPort());
					portName = addVlanIdForPortName(portName, entry.getPort());
					sb.append(portName);
					sb.append(Const.LINE_END);
					sb.append(" ip ospf dead-interval ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					sb.append("!");
					sb.append(Const.LINE_END);
				}
			}
		}
		
		
		return sb.toString();
	}
	
	public String generateOSPFv3Conf(String deviceId, String managementIp, List<DynamicRoutingEntry> dynamicRoutingEntryList) {
		DeviceId id = DeviceId.deviceId(deviceId);
		Device device = deviceService.getDevice(id);
		StringBuilder sb = new StringBuilder();
		sb.append("hostname ospf6d@plant");
		sb.append(Const.LINE_END);
		sb.append("password zebra");
		sb.append(Const.LINE_END);
		sb.append("!");
		sb.append(Const.LINE_END);
		sb.append("router ospf6");
		sb.append(Const.LINE_END);
		sb.append(" ospf6 router-id ");
		sb.append(Utils.getOSPFv3RouterId(device));
		sb.append(Const.LINE_END);
		
		for(DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			//option1为ospfv3,option2为area
			if(Const.PROTOCOL_TYPE_OSPFV3.equals(entry.getOption1())) {
				if(Const.TYPE_AREA.equals(entry.getOption2())) {
					sb.append(" interface ");
					String portName = getVMPortNameByStringPort(entry.getPort()); 
					portName = addVlanIdForPortName(portName, entry.getPort());
					sb.append(portName);
					sb.append(" area ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
				}
			}
		}
		
		//如已配置了static路由，配置ospfv3引入静态路由
		for(DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if(Const.PROTOCOL_TYPE_STATIC.equals(entry.getOption1())) {
				sb.append(" redistribute static");
				sb.append(Const.LINE_END);
				break;
			}
		}
		//如已配置了static缺省路由，配置ospfv3引入静态缺省路由
		for(DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if(Const.PROTOCOL_TYPE_STATIC.equals(entry.getOption1())) {
				if(Const.STATIC_IPV6_DEFAULT_ROUTE.equals(entry.getOption2())) {
					sb.append(" default-information originate");
					sb.append(Const.LINE_END);
					break;
				}
			}
		}
		
		sb.append("!");
		sb.append(Const.LINE_END);
		sb.append("log file /var/log/frr/ospf6d.log");
		sb.append(Const.LINE_END);
		
		//interface配置，dead-interval
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_OSPFV3.equals(entry.getOption1())) {
				if (Const.OSPF_DEAD_INTERVAL.equals(entry.getOption2())) {
					sb.append("interface ");
					String portName = getVMPortNameByStringPort(entry.getPort());
					portName = addVlanIdForPortName(portName, entry.getPort());
					sb.append(portName);
					sb.append(Const.LINE_END);
					sb.append(" ipv6 ospf6 dead-interval ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					sb.append("!");
					sb.append(Const.LINE_END);
				}
			}
		}
		
		return sb.toString();
	}
	
	public String generateISISConf(String deviceId, String managementIp, List<DynamicRoutingEntry> dynamicRoutingEntryList,
			List<Interface> interfaceList) {
		DeviceId id = DeviceId.deviceId(deviceId);
		Device device = deviceService.getDevice(id);
		StringBuilder sb = new StringBuilder();
		sb.append("hostname isisd");
		sb.append(Const.LINE_END);
		sb.append("password foo");
		sb.append(Const.LINE_END);
		sb.append("enable password foo");
		sb.append(Const.LINE_END);
		sb.append("!");
		sb.append(Const.LINE_END);
		sb.append("router isis test");
		sb.append(Const.LINE_END);
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			// option1为isis,option2为area
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.TYPE_AREA.equals(entry.getOption2())) {
					sb.append("  net ");
					sb.append(entry.getOption3());
					sb.append(".");
					// sb.append(".0000.0000.");
					// sb.append(String.format("%04d",
					// Integer.valueOf(managementIp.split("\\.")[3])));
					sb.append(transSystemIdFromIpAddress(Utils.getISISRouterId(device)));
					sb.append(".00");
					sb.append(Const.LINE_END);
					break;
				}
			}
		}
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			// option1为isis,option2为level
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.TYPE_LEVEL.equals(entry.getOption2())) {
					sb.append("  is-type ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add isis lsp-gen-interval
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_LSP_GEN_INTERVAL.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" lsp-gen-interval ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add isis lsp-refresh-interval
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_LSP_REFRESH_INTERVAL.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" lsp-refresh-interval ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add isis max-lsp-lifetime
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_MAX_LSP_LIFETIME.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" max-lsp-lifetime ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		sb.append("  metric-style transition");
		sb.append(Const.LINE_END);

		// 如已配置了static路由，配置isis引入静态路由
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_STATIC.equals(entry.getOption1())) {
				sb.append("  redistribute ipv4 static level-1");
				sb.append(Const.LINE_END);
				sb.append("  redistribute ipv4 static level-2");
				sb.append(Const.LINE_END);
				sb.append("  redistribute ipv6 static level-1");
				sb.append(Const.LINE_END);
				sb.append("  redistribute ipv6 static level-2");
				sb.append(Const.LINE_END);
				break;
			}
		}

		// 如已配置了static缺省路由，配置isis引入ipv4/ipv6静态缺省路由
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_STATIC.equals(entry.getOption1())) {
				if (Const.STATIC_IPV4_DEFAULT_ROUTE.equals(entry.getOption2())) {
					sb.append("  default-information originate ipv4 level-1");
					sb.append(Const.LINE_END);
					sb.append("  default-information originate ipv4 level-2");
					sb.append(Const.LINE_END);
					break;
				}
			}
		}
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_STATIC.equals(entry.getOption1())) {
				if (Const.STATIC_IPV6_DEFAULT_ROUTE.equals(entry.getOption2())) {
					sb.append("  default-information originate ipv6 level-1");
					sb.append(Const.LINE_END);
					sb.append("  default-information originate ipv6 level-2");
					sb.append(Const.LINE_END);
					break;
				}
			}
		}
		sb.append("!");
		sb.append(Const.LINE_END);

		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			// option1为isis,option2为area
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.TYPE_AREA.equals(entry.getOption2())) {
					sb.append("interface ");
					String portName = getVMPortNameByStringPort(entry.getPort());
					portName = addVlanIdForPortName(portName, entry.getPort());
					sb.append(portName);
					sb.append(Const.LINE_END);
					// interfaceList中遍历查找相同port项
					for (Interface intf : interfaceList) {
						if (intf.connectPoint().toString().equals(entry.getPort())) {
							for (InterfaceIpAddress ipAddress : intf.ipAddressesList()) {
								if (ipAddress.ipAddress().isIp4()) {
									sb.append(" ip router isis test");
									sb.append(Const.LINE_END);
									break;
								}
							}
							for (InterfaceIpAddress ipAddress : intf.ipAddressesList()) {
								if (ipAddress.ipAddress().isIp6()) {
									sb.append(" ipv6 router isis test");
									sb.append(Const.LINE_END);
									break;
								}
							}
							break;
						}
					}

				}
			}
		}

		// add interface type of p2p hello
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.P2P_HELLO.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" network ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add interface  circuit-type
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_CIRCUIT_TYPE.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" circuit-type ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add hello time
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_HELLO_TIME.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" hello-interval ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add hello-multiplier time
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_MULTIPLIER.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" hello-multiplier ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add lsp-interval time
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_LSP_INTERVALTIME.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" lsp-interval ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add isis metric
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_METRIC.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" metric ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add isis priority
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_PRIORITY.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" priority ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		// add isis retransmit-interval
		for (DynamicRoutingEntry entry : dynamicRoutingEntryList) {
			if (Const.PROTOCOL_TYPE_ISIS.equals(entry.getOption1())) {
				if (Const.ISIS_LSP_RETRANSIMIT_INTERVAL.equals(entry.getOption2())) {
					sb.append(" isis");
					sb.append(" retransmit-interval ");
					sb.append(entry.getOption3());
					sb.append(Const.LINE_END);
					break;
				}
			}
		}

		sb.append("!");
		sb.append(Const.LINE_END);

		sb.append("log file /var/log/frr/isisd.log");
		return sb.toString();
	}
	
	public String generateInterfaceConf(List<Interface> interfaceList) {
		StringBuilder sb = new StringBuilder();
		for(Interface intf : interfaceList) {
			sb.append(getVMPortName(intf));
			sb.append("=");
			sb.append(intf.mac().toString());
			sb.append(",");
			sb.append(intf.vlan().id());
			sb.append(Const.LINE_END);
		}
		return sb.toString();
	}
	
	private String transSystemIdFromIpAddress(String ipAddress) {
		log.info("transSystemIdFromIpAddress, ipAddress={}", ipAddress);
		String[] strs = ipAddress.split("\\.");
		StringBuilder sb = new StringBuilder();
		for(String str : strs) {
			sb.append(String.format("%03d", Integer.valueOf(str)));
		}
		String newIpString = sb.toString();
		StringBuilder systemIdSb = new StringBuilder();
		systemIdSb.append(newIpString.substring(0, 4));
		systemIdSb.append(".");
		systemIdSb.append(newIpString.substring(4, 8));
		systemIdSb.append(".");
		systemIdSb.append(newIpString.substring(8, 12));
		log.info("transSystemIdFromIpAddress, systemIdSb={}", systemIdSb.toString());
		return systemIdSb.toString();
	}
	
//	private class InternalOvsdbListener implements DeviceListener {
//	@Override
//	public void event(DeviceEvent event) {
////		Device device = event.subject();
//		switch (event.type()) {
//        case DEVICE_AVAILABILITY_CHANGED:
//        case DEVICE_ADDED:
////        	log.info("device added");
////        	break;
//        case PORT_ADDED:
//        case PORT_REMOVED:
//        case DEVICE_REMOVED:
//        default:
//            break;
//		}
//		
//	}
//	
//}
	
	private class InternalDeviceStatusListener implements DeviceStatusListener {
		@Override
		public void event(DeviceStatusEvent event) {
			if(enabled) {
				executor.execute(() -> processDeviceStatusEvent(event));
			}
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
				if(kvmDeviceIdMap.containsValue(event.subject().toString())) {
					log.info("processDeviceStatusEvent, kvmDeviceIdMap containsValue, do nothing.");
					return;
				}

				synchronized (this) {
					String assignedVmKey = assignVMForPofSwitch(deviceId);
					log.info("device {} added, assign vm {} for this device", deviceId, assignedVmKey);
					executeDynamicRoutingConfig(deviceId.toString());
				}
				break;
			default:
				break;
			} 
		}
	}
	
	private class InternalPacketProcessor implements PacketProcessor {

		@Override
		public void process(PacketContext context) {
			if(enabled) {
				executor.execute(() -> processPacket(context));
			}
		}
		
		private void processPacket(PacketContext context) {
			ConnectPoint connectPoint = context.inPacket().receivedFrom();
			String deviceId = connectPoint.deviceId().toString();

			if(CheckDevice.checkPof(connectPoint.deviceId()) || CheckDevice.checkP4(connectPoint.deviceId())){

				Optional<TableId> tableIdOptional = context.inPacket().table();
				TableId tableId = tableIdOptional.get();
				if(tableIdOptional.isPresent()) {

					if(tableId instanceof IndexTableId) {
						int id = ((IndexTableId)tableId).id().intValue();

						if((CheckDevice.checkPof(DeviceId.deviceId(deviceId)) && Const.TABLE_ID_SET.contains(id)) || (CheckDevice.checkP4(DeviceId.deviceId(deviceId)) && Const.TABLE_ID_SET_P4.contains(id))) {
							int portNum = (int) connectPoint.port().toLong();
							String manamementIp = getManagementIpByDeviceId(deviceId);
							KvmObject kvmObject = kvmObjectMap.get(manamementIp);
							int tunnelKey = kvmObject.getExchangePorts().get(portNum).getTunnelKey();
							log.debug("packet-in, tunnelKey={}, manamementIp={}", tunnelKey, manamementIp);
							sendVxlanToVM(tunnelKey, context.inPacket().parsed());
							
			            	DynamicRoutingPacket dynamicRoutingPacket = new DynamicRoutingPacket(connectPoint, context.inPacket().unparsed().array());
			            	DynamicRoutingEvent dynamicRoutingEvent = new DynamicRoutingEvent(DynamicRoutingEvent.Type.PACKET_RECEIVED, dynamicRoutingPacket);
			            	post(dynamicRoutingEvent);
						}
					}
				}
			}
		}
		
		private void sendVxlanToVM(int tunnelKey, IPacket payload) {
			VXLAN vxlan = new VXLAN();
			vxlan.setFlag((byte) 0x08);
			vxlan.setVni(tunnelKey);
			vxlan.setPayload(payload);
			byte[] sendBytes = vxlan.serialize();
			try {
				InetAddress address = InetAddress.getByName(Const.VXLAN_SEND_IP);
				DatagramPacket sendPscket = new DatagramPacket(sendBytes, sendBytes.length,address,Const.VXLAN_SEND_PORT);
				sendDatagramSocket.send(sendPscket);
			} catch (IOException e) {
				log.error(e.getMessage());
			}
		}
	}
	
	private class VxlanServerThread extends Thread {
		private volatile boolean work = true;

		public void stopVxlanServer() {
			work = false;
		}

		@Override
		public void run() {
			receiveDatagramSocket = null;
			InetAddress address = null;
			DatagramPacket dpReceive = null;
			try {
				address = InetAddress.getByName(Const.VXLAN_LISTEN_IP);
				receiveDatagramSocket = new DatagramSocket(Const.VXLAN_LISTEN_PORT, address);
				byte[] buf = new byte[16*1024];
				dpReceive = new DatagramPacket(buf,buf.length);
			} catch (Exception e) {
				log.error(e.getMessage(), e);
			}
			
	        while(true) {
	        	try {
	        		if(!work) {
	        			break;
	        		}
	            	receiveDatagramSocket.receive(dpReceive);
	            	VXLAN vxlan = VXLAN.deserializer().deserialize(dpReceive.getData(), 0, dpReceive.getLength());
//	            	log.info("receive vxlan, bytes={}", Ethernet.bytesToHex(vxlan.serialize()));
	            	KvmExchangePort kvmExchangePort = vniPortMap.get(vxlan.getVni());

//	            	log.info("receive vxlan, vxlan vni = {}, kvmExchangePort = {}", 
//	            			vxlan.getVni(), kvmExchangePort);
	            	if(kvmExchangePort != null) {
	                	if(kvmExchangePort.isEnable()) {
	                    	String deviceId = kvmDeviceIdMap.get(kvmExchangePort.getManagementIp());

	                    	if(deviceId != null) {
	                        	TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
	                        	builder.setOutput(PortNumber.portNumber(kvmExchangePort.getPortNum()));
	                        	packetService.emit(new DefaultOutboundPacket(DeviceId.deviceId(deviceId), builder.build(), ByteBuffer.wrap(vxlan.getPayload().serialize())));
	                        	log.debug("packet-out, device={},port={},data_length={}", deviceId, kvmExchangePort.getPortNum(), vxlan.getPayload().serialize().length);
	                        	
	                        	DynamicRoutingPacket dynamicRoutingPacket = new DynamicRoutingPacket(new ConnectPoint(DeviceId.deviceId(deviceId), PortNumber.portNumber(kvmExchangePort.getPortNum())), vxlan.getPayload().serialize());
	                        	DynamicRoutingEvent dynamicRoutingEvent = new DynamicRoutingEvent(DynamicRoutingEvent.Type.PACKET_SENT, dynamicRoutingPacket);
	                        	post(dynamicRoutingEvent);
	                    	}
	                	}
	            	}
	            } catch (Exception e) {
	    			log.error(e.getMessage(), e);
	    			try {
	    				Thread.sleep(100L);	
	    			} catch (Exception exception) {
	    				log.error(exception.getMessage(), exception);
	    			}
	    		}
			}
			if(receiveDatagramSocket != null) {
				try {
					receiveDatagramSocket.close();
				} catch (Exception e) {
					log.error(e.getMessage());
				}
			}
			log.info("VxlanServerThread stop!");
		}
	}
	
	private class InternalPofListener implements DeviceListener {
		@Override
		public void event(DeviceEvent event) {
			if(enabled) {
				executor.execute(() -> processDeviceEvent(event));
			}
		}
		
		private void processDeviceEvent(DeviceEvent event) {
			Device device = event.subject();
			String deviceId = device.id().toString();
//			log.info("InternalPofListener, deviceId={}, event.type()={}", deviceId, event.type());

			if(CheckDevice.checkPof(device.id()) || CheckDevice.checkP4(device.id())){
				switch (event.type()) {
					case DEVICE_ADDED:
						if(CheckDevice.checkP4(device.id())){
							if(kvmDeviceIdMap.containsValue(event.subject().toString())) {
								log.info("processDeviceEvent, kvmDeviceIdMap containsValue, do nothing.");
								return;
							}

							synchronized (this) {
								String assignedVmKey = assignVMForPofSwitch(device.id());
								log.info("device {} added, assign vm {} for this device", deviceId, assignedVmKey);
								executeDynamicRoutingConfig(deviceId);
							}
						}

						break;
					case DEVICE_AVAILABILITY_CHANGED:
						if(!deviceService.isAvailable(device.id())) {
							synchronized (this) {
								clearDynamicRoutingConfig(deviceId);
								String releasedVmKey = releaseVMFromPofSwitch(device.id());
								clearRibEntry(deviceId);
								log.info("device {} removed, release vm {} from this device", deviceId, releasedVmKey);
							}
							break;
						}
				default:
					break;
				}
			}
		}
	}
	
	public String assignVMForPofSwitch(DeviceId deviceId) {
		log.info("assignVMForPofSwitch begin, deviceId={}", deviceId);
		String deviceIdStr = deviceId.toString();
		String assignedVmKey = null;
		if(kvmDeviceIdMap.containsValue(deviceIdStr)) {
			Set<String> assignedKeySet = kvmDeviceIdMap.keySet();
			for(String key : assignedKeySet) {
				if(kvmDeviceIdMap.get(key).equals(deviceIdStr)) {
					assignedVmKey = key;
					break;
				}
			}
		} else {
			Set<String> vmKeySet = kvmObjectMap.keySet();
			for(String key : vmKeySet) {
				if(!kvmDeviceIdMap.containsKey(key)) {
					kvmDeviceIdMap.put(key, deviceIdStr);
					assignedVmKey = key;
					break;
				}
			}
		}
		//更新端口对应关系
		KvmObject kvmObject = kvmObjectMap.get(assignedVmKey);
		List<Port> ports = deviceService.getPorts(deviceId);
		List<KvmExchangePort> portLists = kvmObject.getExchangePorts();
		for(Port devicePort : ports) {
			long portNum = devicePort.number().toLong();
			for(KvmExchangePort port : portLists) {
				if(port.getPortNum() == portNum) {
					port.setEnable(true);
					log.info("enable device {} port {}", port.getManagementIp(), port.getPortNum());
					break;
				}
			}
		}
		log.info("assignVMForPofSwitch end, deviceId={}, assignedVmKey={}",deviceId, assignedVmKey);
		return assignedVmKey;
	}
	
	private void getPorts(DeviceId id) {
		// TODO Auto-generated method stub
		
	}

	public String releaseVMFromPofSwitch(DeviceId device) {
		log.info("releaseVMFromPofSwitch begin, device={}", device);
		String deviceId = device.toString();
		String releasedVmKey = null;
		if(kvmDeviceIdMap.containsValue(deviceId)) {
			Set<String> keySet = kvmDeviceIdMap.keySet();
			for(String key : keySet) {
				if(kvmDeviceIdMap.get(key).equals(deviceId)) {
					releasedVmKey = key;
					kvmDeviceIdMap.remove(key);
					break;
				}
			}
		}
		
		//端口使能设为false
		KvmObject kvmObject = kvmObjectMap.get(releasedVmKey);
		List<KvmExchangePort> portLists = kvmObject.getExchangePorts();
		for(KvmExchangePort port : portLists) {
			port.setEnable(false);
			log.info("disable device {} port {}", port.getManagementIp(), port.getPortNum());
		}
		
		log.info("releaseVMFromPofSwitch end, releasedVmKey={}", releasedVmKey);
		return releasedVmKey;
	}
	
	public synchronized void checkSlaver() {
		log.info("checkSlaver begin");
		List<String> clearList = new LinkedList<String>();
		for(String managementIp : kvmDeviceIdMap.keySet()) {
			String deviceId = kvmDeviceIdMap.get(managementIp);
			NodeId master = mastershipService.getMasterFor(DeviceId.deviceId(deviceId));
			if(!Objects.equals(local, master)) {
				clearList.add(deviceId);
			}
		}
		for(String deviceId : clearList) {
			log.info("checkSlaver, clear deviceId={}", deviceId);
			clearDynamicRoutingConfig(deviceId);
			releaseVMFromPofSwitch(DeviceId.deviceId(deviceId));
			clearRibEntry(deviceId);
		}
		log.info("checkSlaver end");
	}
}