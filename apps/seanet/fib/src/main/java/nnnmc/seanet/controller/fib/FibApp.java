package nnnmc.seanet.controller.fib;

import nnnmc.seanet.controller.api.DeviceStatusEvent;
import nnnmc.seanet.controller.api.DeviceStatusListener;
import nnnmc.seanet.controller.api.DeviceStatusService;
import nnnmc.seanet.controller.api.FibService;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.controller.util.GetHexStr;
import nnnmc.seanet.controller.util.GetIpNetmask;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.event.AbstractListenerManager;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionAddField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionBranch;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateCheckSum;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDeleteField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDrop;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionRelativeJump;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetFieldFromMetadata;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetPacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleOperations;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.PiCriterion;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiTableId;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.pipelines.basic.P4InfoConstants;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Dictionary;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.google.common.base.Strings.isNullOrEmpty;
import static nnnmc.seanet.controller.OsgiPropertyConstants.DEFAULT_ENABLE_ARPPROXY;
import static nnnmc.seanet.controller.OsgiPropertyConstants.ENABLE_ARPPROXY;
import static nnnmc.seanet.controller.OsgiPropertyConstants.IPV4_DEFAULT_TABLE_BASE_ID;
import static nnnmc.seanet.controller.OsgiPropertyConstants.IPV6_DEFAULT_TABLE_BASE_ID;
import static nnnmc.seanet.controller.OsgiPropertyConstants.ipv4TableBaseId;
import static nnnmc.seanet.controller.OsgiPropertyConstants.ipv6TableBaseId;
import static org.onlab.util.Tools.groupedThreads;

@Component(immediate = true,
		property = {
				ipv6TableBaseId + ":Integer=" + IPV6_DEFAULT_TABLE_BASE_ID,
				ipv4TableBaseId + ":Integer=" + IPV4_DEFAULT_TABLE_BASE_ID,
				ENABLE_ARPPROXY + ":Boolean=" + DEFAULT_ENABLE_ARPPROXY
		})
@Service
public class FibApp extends AbstractListenerManager<DeviceStatusEvent, DeviceStatusListener> implements FibAdminService,FibService,DeviceStatusService{

	private final Logger log = LoggerFactory.getLogger(getClass());

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected FlowRuleService flowRuleService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected InterfaceService interfaceService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ClusterService clusterService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected MastershipService mastershipService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ComponentConfigService componentConfigService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceService deviceService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected HostService hostService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceFlowTableService deviceFlowTableService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected FlowRuleStore store;

	private NodeId local;
	protected ApplicationId appId;

	private ExecutorService executor;

	protected boolean enableArpproxy = DEFAULT_ENABLE_ARPPROXY;

	private InternalDeviceListener deviceListener = new InternalDeviceListener();
	private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();

	private InternalFlowRuleListener flowRuleListener = new InternalFlowRuleListener();

	private int tableSize = 1024*64;
	private static final int VLAN_OFFSET=18;
	protected int ipv6TableBaseId = IPV6_DEFAULT_TABLE_BASE_ID;
	protected int ipv4TableBaseId = IPV4_DEFAULT_TABLE_BASE_ID;

	private FlowRuleCache tableSentCache=new FlowRuleCache();
	private FlowRuleCache tableInstalledCache=new FlowRuleCache();
	private FlowRuleCache instructionBlockSentCache=new FlowRuleCache();
	private FlowRuleCache instructionBlockInstalledCache=new FlowRuleCache();

	private FlowRuleCache flowEntrySentCache=new FlowRuleCache();

	protected int LOOPBAK = 0xfe00;
	/*
	 *对于设备标识为DeviceId的某设备，用函数getProcessStatusByDeviceId判断fibApp是否下发过表项，下发过则调用alreadyProcessedSetAdd函数将其记录在processedDeviceIdSet中；
	 * 当设备下线后，调用setDefaultStatusByDeviceId函数，将该设备的DeviceId从processedDeviceIdSet中移出。以此来避免重复下发表项
	 */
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


	private void readComponentConfiguration(ComponentContext context) {
		Dictionary<?, ?> properties = context.getProperties();
		ipv6TableBaseId=Tools.getIntegerProperty(properties, "ipv6TableBaseId", IPV6_DEFAULT_TABLE_BASE_ID);
		ipv4TableBaseId=Tools.getIntegerProperty(properties, "ipv4TableBaseId", IPV4_DEFAULT_TABLE_BASE_ID);

		String enabledString = Tools.get(properties, "enableArpproxy");
		enableArpproxy = isNullOrEmpty(enabledString) || Boolean.parseBoolean(enabledString.trim());
	}

	@Modified
	public void modified(ComponentContext context) {
		readComponentConfiguration(context);
	}

	@Override
	public int getIpv6FibBaseTableId(){
		return ipv6TableBaseId;
	}

	@Override
	public int getIpv4FibBaseTableId(){
		return ipv4TableBaseId;
	}

	@Override
	public boolean getFibTablesStoredStateByDeviceId(DeviceId deviceId){
		return allFibTablesInstalled(deviceId);
	}

	@Override
	public boolean getFibInstructionBlocksStoredStateByDeviceId(DeviceId deviceId){
		return allFibInstructionBlocksInstalled(deviceId);
	}


	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.fib");

		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/fib", "build-%d", log));

		tableSentCache.clear();
		tableInstalledCache.clear();
		instructionBlockSentCache.clear();
		instructionBlockInstalledCache.clear();
		flowEntrySentCache.clear();

		eventDispatcher.addSink(DeviceStatusEvent.class, listenerRegistry);

		deviceService.addListener(deviceListener);
		deviceFlowTableService.addListener(deviceFlowTableListener);
		flowRuleService.addListener(flowRuleListener);


		local = clusterService.getLocalNode().id();

		componentConfigService.registerProperties(getClass());
		modified(context);

		//Send flow tables to the switches that have been connected
		for (Device device : deviceService.getAvailableDevices()) {
			if(CheckDevice.checkPof(device.id())) {

				DeviceId deviceId = device.id();
				NodeId master = mastershipService.getMasterFor(deviceId);
				if (Objects.equals(local, master)) {
					setDefaultStatusByDeviceId(deviceId);

					buildTable(deviceId);
					log.info("activate: {} add InstructionBlock For Fib App. allFibTablesStored(deviceId)={}, instructionBlockSentCache.size(deviceId)={}",deviceId,allFibTablesStored(deviceId),instructionBlockSentCache.size(deviceId));
					if(allFibTablesStored(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
						//所有Fib App需要的Table已建立，则下发指令块
						addInstructionBlockForFibApp(deviceId);
					}
				}
			}
		}

		log.info("activate");
	}


	@Deactivate
	public void deactivate(ComponentContext context) {
		//Before stopping the application, we first need to delete the entry delivered by the application on the switch
		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();
			NodeId master = mastershipService.getMasterFor(deviceId);

			if (Objects.equals(local, master)) {
				removeOldFlowRules(deviceId);
			}
		}
		componentConfigService.unregisterProperties(getClass(), false);

		flowRuleService.removeListener(flowRuleListener);
		deviceFlowTableService.removeListener(deviceFlowTableListener);
		deviceService.removeListener(deviceListener);
		eventDispatcher.removeSink(DeviceStatusEvent.class);

		executor.shutdown();
		log.info("deactivate");
	}


	@Override
	public void submit(ConnectPoint inport,IpPrefix dstPrefix,Interface egressInterface,MacAddress nexthopMacAddress,int priority,boolean isHost){
		log.debug("submit {} {} {} {} {}  begin,getAvailableDeviceCount() = {}",inport,dstPrefix,egressInterface,nexthopMacAddress,priority,deviceService.getAvailableDeviceCount());

		DeviceId deviceId=inport.deviceId();
		FlowRule flowRule = null;

		if(CheckDevice.checkPof(deviceId)){
			flowRule = submitPof(deviceId, inport, dstPrefix, egressInterface, nexthopMacAddress, priority);
		}else if(CheckDevice.checkP4(deviceId)){
			flowRule = submitP4(deviceId, inport, dstPrefix, egressInterface, nexthopMacAddress, priority, isHost);
		}else{
			log.error("submit device type error!");
		}

		flowRuleService.applyFlowRules(flowRule);
		flowEntrySentCache.add(flowRule);
	}

	private FlowRule submitPof(DeviceId deviceId,ConnectPoint inport,IpPrefix dstPrefix,Interface egressInterface,MacAddress nexthopMacAddress,int priority){
		int tableId=ipv6TableBaseId;
		if(dstPrefix.isIp4()){
			tableId=ipv4TableBaseId;
		}else{
			tableId=ipv6TableBaseId;

		}

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		if(dstPrefix.isIp4()){

			if(dstPrefix.toString().equals(DEFAULT_ROUTE_IPV4)) {
				selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), "00000000", "00000000");

			}else {
				selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), GetHexStr.intToHex(dstPrefix.getIp4Prefix().address().toInt()), GetIpNetmask.getIpv4Netmask(dstPrefix.prefixLength()));
			}

		}else{

			if(dstPrefix.toString().equals(DEFAULT_ROUTE_IPV6)) {
				selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), "00000000000000000000000000000000","00000000000000000000000000000000");
			}else {

				selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), GetHexStr.bytesToHex(dstPrefix.getIp6Prefix().address().toOctets()), GetIpNetmask.getIpv6Netmask(dstPrefix.prefixLength()));
			}
		}

		long blockCookie = 0;
		FlowModTreatment flowModTreatment = null;

		//not get nexthopMacAddress
		if((egressInterface==null) && (nexthopMacAddress==null)) {

			blockCookie = buildDropInstructionBlock(deviceId).id().value();
			flowModTreatment = new FlowModTreatment(blockCookie);
		}else {

			if((egressInterface!=null) && (nexthopMacAddress==null)) {
				blockCookie = buildPacketInInstructionBlock(deviceId).id().value();
				flowModTreatment = new FlowModTreatment(blockCookie);
			}else {

				if(egressInterface==null){
					log.error("{} egressInterface is null!",deviceId);
					return null;
				}

				// 默认路由：当inport与outport相同时drop
				if ((dstPrefix.isIp4() && dstPrefix.toString().equals(DEFAULT_ROUTE_IPV4))
						|| (dstPrefix.isIp6() && dstPrefix.toString().equals(DEFAULT_ROUTE_IPV6))) {
					flowModTreatment = buildForwardFlowModTreatment(deviceId, dstPrefix, nexthopMacAddress,egressInterface, true);

				} else {
					flowModTreatment = buildForwardFlowModTreatment(deviceId,dstPrefix, nexthopMacAddress,egressInterface, false);
				}
			}
		}

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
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
		log.info("--------------------{} submitPof flowRule {}, blockCookie:{} end",deviceId,flowRule,blockCookie);
		return flowRule;
	}

	private FlowRule submitP4(DeviceId deviceId,ConnectPoint inport,IpPrefix dstPrefix,Interface egressInterface,MacAddress nexthopMacAddress,int priority,boolean isHost){
		PiTableId tableId= P4InfoConstants.ROUTING_IPV4_LPM;
		short tableIndex = 0;
		if(dstPrefix.isIp4() && isHost){
			tableId=P4InfoConstants.ROUTING_IPV4_HOST;
			tableIndex = P4InfoConstants.IPV4_HOST;
		}else if(dstPrefix.isIp4() && !isHost){
			tableId=P4InfoConstants.ROUTING_IPV4_LPM;
			tableIndex = P4InfoConstants.IPV4_LPM;
		}else if(dstPrefix.isIp6() && isHost){
			tableId=P4InfoConstants.ROUTING_IPV6_HOST;
			tableIndex = P4InfoConstants.IPV6_HOST;
		}else if(dstPrefix.isIp6() && !isHost){
			tableId=P4InfoConstants.ROUTING_IPV6_LPM;
			tableIndex = P4InfoConstants.IPV6_LPM;
		}else{
			log.error("submit error : dstPrefix and isHost not match!");
		}

		Interface ingressInterface=interfaceService.getInterfacesByPort(inport).stream().findFirst().orElse(null);

		//construct selector
		PiCriterion.Builder piCriterionBuilder = PiCriterion.builder();


		if(dstPrefix.isIp4()){
			//默认路由走lpm表
			if(dstPrefix.toString().equals(DEFAULT_ROUTE_IPV4) && !isHost) {
//				if(ingressInterface==null){
//					log.error("submit default route: {} ingressInterface is null! inport={}",deviceId,inport);
//					return null;
//				}

//				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV4_DST_ADDR, dstPrefix.getIp4Prefix().address().toInt(), dstPrefix.prefixLength());

			}else if(isHost){

				piCriterionBuilder.matchExact(P4InfoConstants.HDR_IPV4_DST_ADDR,dstPrefix.getIp4Prefix().address().toInt());

			}else{


				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV4_DST_ADDR, dstPrefix.getIp4Prefix().address().toInt(), dstPrefix.prefixLength());
			}

		}else{

			if(dstPrefix.toString().equals(DEFAULT_ROUTE_IPV6) && !isHost) {

//				if(ingressInterface==null){
//					log.error("submit default route: {} ingressInterface is null!  inport={}",deviceId,inport);
//					return null;
//				}

//				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV6_DST_ADDR, 0, 0);
//				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV6_DST_ADDR, dstPrefix.getIp6Prefix().address().toOctets(), dstPrefix.prefixLength());

			}else if(isHost){

				piCriterionBuilder.matchExact(P4InfoConstants.HDR_IPV6_DST_ADDR, dstPrefix.getIp6Prefix().address().toOctets());

			}else{

				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV6_DST_ADDR, dstPrefix.getIp6Prefix().address().toOctets(), dstPrefix.prefixLength());
			}
		}


		PiAction.Builder piTableActionBuilder = PiAction.builder();
		//not get nexthopMacAddress
		if((egressInterface==null) && (nexthopMacAddress==null)) {
			// drop

			piTableActionBuilder.withId(P4InfoConstants.ROUTING_DROP);
		}else {
			if((egressInterface!=null) && (nexthopMacAddress==null)) {
				//pkin

				piTableActionBuilder.withId(P4InfoConstants.ROUTING_PUNT_TO_CPU)
						.withParameter(new PiActionParam(P4InfoConstants.AC_TABLE_ID, tableIndex));
			}else {

				if(egressInterface==null){
					log.error("{} egressInterface is null!",deviceId);
					return null;
				}

				// 默认路由：当inport与outport相同时drop
//				if (((dstPrefix.isIp4() && dstPrefix.toString().equals(DEFAULT_ROUTE_IPV4))
//						|| (dstPrefix.isIp6() && dstPrefix.toString().equals(DEFAULT_ROUTE_IPV6))) && inport.port().toLong() == outport.port().toLong()) {
//					//inport == outport drop 否则根据出口vlan确认要不要加vlan头
//
//					piTableActionBuilder.withId(P4InfoConstants.ROUTING_DROP);
//
//				}
//				else
				{
					//ingress处理时打掉了vlan头，出口无vlan时直接转发，有vlan时加上vlan后转发
					if(egressInterface.vlan().id() == Ethernet.VLAN_UNTAGGED){

						PiActionId action = P4InfoConstants.ROUTING_IPV4_FWD;
						if(dstPrefix.isIp4()){
							action = P4InfoConstants.ROUTING_IPV4_FWD;
						}else if(dstPrefix.isIp6()){
							action = P4InfoConstants.ROUTING_IPV6_FWD;
						}else{
							log.error("dstPrefix is error");
						}
						piTableActionBuilder
								.withId(action)
								.withParameter(new PiActionParam(P4InfoConstants.PORT, egressInterface.connectPoint().port().toLong()))
								.withParameter(new PiActionParam(P4InfoConstants.NEW_MAC_DA, nexthopMacAddress.toBytes()))
								.withParameter(new PiActionParam(P4InfoConstants.NEW_MAC_SA, egressInterface.mac().toBytes()));

					}else{

						piTableActionBuilder
								.withId(P4InfoConstants.PUSH_VLAN)
								.withParameter(new PiActionParam(P4InfoConstants.VID, egressInterface.vlan().id()))
								.withParameter(new PiActionParam(P4InfoConstants.PORT, egressInterface.connectPoint().port().toLong()))
								.withParameter(new PiActionParam(P4InfoConstants.NEW_MAC_DA, nexthopMacAddress.toBytes()))
								.withParameter(new PiActionParam(P4InfoConstants.NEW_MAC_SA, egressInterface.mac().toBytes()));
					}
				}
			}
		}


		FlowRule flowRule = DefaultFlowRule.builder()
				.forDevice(deviceId)
				.forTable(tableId)
				.fromApp(appId)
				.withPriority(priority)
				.withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
				.withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
				.makePermanent()
				.build();
		log.info("--------------------{} submitP4 flowRule {} end",deviceId,flowRule);
		return flowRule;
	}

	private FlowModTreatment buildForwardFlowModTreatment(DeviceId deviceId,IpPrefix dstPrefix,MacAddress nexthopMacAddress,Interface egressInterface, boolean isDefaultRoute) {
		log.debug("buildForwardFlowModTreatment deviceId={}, dstPrefix={},egressInterface={} start",deviceId,dstPrefix,egressInterface);

		long blockCookie = 0;
		ConnectPoint outport = egressInterface.connectPoint();

		//IPv6
		if(dstPrefix.isIp6()) {
			if(egressInterface.vlan().id() == Ethernet.VLAN_UNTAGGED) {
				//delete or continue vlan
				blockCookie = buildForwardInstructionBlockForIPv6(deviceId,isDefaultRoute).id().value();

			}else {
				//insert or set vlan
				blockCookie = buildForwardInstructionBlockForIPv6AndSetOrInsertVlan(deviceId,isDefaultRoute).id().value();

			}

		}else {
			//IPv4
			if(egressInterface.vlan().id() == Ethernet.VLAN_UNTAGGED) {
				//delete or continue vlan
				blockCookie = buildForwardInstructionBlockForIPv4(deviceId,isDefaultRoute).id().value();
			}else {
				//insert or set vlan
				blockCookie = buildForwardInstructionBlockForIPv4AndSetOrInsertVlan(deviceId,isDefaultRoute).id().value();
			}
		}

		FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
		flowModTreatment.setFlowmetadaLen(64);

		//set dstMac 0-5
		flowModTreatment.putBytes2FlowMetadata(0, nexthopMacAddress.toBytes());

		//set srcMac 6-11
		flowModTreatment.putBytes2FlowMetadata(6, egressInterface.mac().toBytes());

		//VLAN
		if(egressInterface.vlan().id() != Ethernet.VLAN_UNTAGGED) {
			//set vlanID 13-16
			flowModTreatment.putShort2FlowMetadata(13, Ethernet.TYPE_VLAN);
			flowModTreatment.putShort2FlowMetadata(15, egressInterface.vlan().id());
		}

		//output 17-20
		flowModTreatment.putInt2FlowMetadata(17, (int)outport.port().toLong());
		flowModTreatment.enableFlag(OFModFlags.FlowModFlags.NO_PKT_COUNTS)
				.disableFlag(OFModFlags.FlowModFlags.NO_BYT_COUNTS);
		byte[] v6 = new byte[16];

		for(InterfaceIpAddress addr:egressInterface.ipAddressesList()){
			IpAddress ipAddress = addr.ipAddress();
			if(ipAddress.isIp6()){
				v6=ipAddress.getIp6Address().toOctets();
				break;
			}
		}
		//outport ip 21-36
		flowModTreatment.putBytes2FlowMetadata(21, v6);

		return flowModTreatment;
	}


	private void addInstructionBlockForFibApp(DeviceId deviceId) {
		log.info("addInstructionBlockForFibApp {} start",deviceId);

		//addPacketInInstructionBlock
		{
			FlowRule blockFlowRule = buildPacketInInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//addDropInstructionBlock
		{
			FlowRule blockFlowRule = buildDropInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//addForwardInstructionBlock
		{
			FlowRule blockFlowRule = buildForwardInstructionBlockForIPv6(deviceId,false);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		{
			FlowRule blockFlowRule = buildForwardInstructionBlockForIPv6AndSetOrInsertVlan(deviceId,false);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		{
			FlowRule blockFlowRule = buildForwardInstructionBlockForIPv4(deviceId,false);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		{
			FlowRule blockFlowRule = buildForwardInstructionBlockForIPv4AndSetOrInsertVlan(deviceId,false);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}


		//默认路由：当inport与outport相同时drop
		{
			FlowRule blockFlowRule = buildForwardInstructionBlockForIPv6(deviceId,true);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		{
			FlowRule blockFlowRule = buildForwardInstructionBlockForIPv6AndSetOrInsertVlan(deviceId,true);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		{
			FlowRule blockFlowRule = buildForwardInstructionBlockForIPv4(deviceId,true);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		{
			FlowRule blockFlowRule = buildForwardInstructionBlockForIPv4AndSetOrInsertVlan(deviceId,true);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}


		log.info("addInstructionBlockForFibApp {} end size:{}.",deviceId,instructionBlockSentCache.size(deviceId));
	}


	private void buildTable(DeviceId deviceId){
		log.debug("{} Fib buildTable begin",deviceId);

		//fib table

		{
			FlowRule table60 = buildFibTable(deviceId,ipv6TableBaseId);
			tableSentCache.add(table60);
		}

		{
			FlowRule table61 = buildFibTable(deviceId,ipv4TableBaseId);
			tableSentCache.add(table61);
		}

		log.debug("{} Fib buildTable end",deviceId);
	}

	private FlowRule buildFibTable(DeviceId deviceId,int tableId){
		log.debug("buildFibTable {} begin",deviceId);

		OFMatch20Selector selector = new OFMatch20Selector();
		if(tableId == ipv4TableBaseId) {
			selector.addOFMatch20(FieldId.PACKET, 16*8, 4*8);
		}else {
			selector.addOFMatch20(FieldId.PACKET, 24*8, 16*8);
		}

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,tableSize,"Ipv4FibTable"+tableId),deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.build();

		return flowRule;
	}

	@Override
	public void withdrawByDeviceId(DeviceId deviceId) {
		log.debug("withdrawByDeviceId {} begin", deviceId);

		if(flowEntrySentCache.isEmpty()) {
			return;
		}

		if (deviceService==null || !deviceService.isAvailable(deviceId)) {
			log.error("device {} isn't available!",deviceId);
			return;
		}

		if(CheckDevice.checkPof(deviceId)){
			withdrawByDeviceIdToPof(deviceId);
		}else if(CheckDevice.checkP4(deviceId)){
			withdrawByDeviceIdToP4(deviceId);
		}
	}

	private void withdrawByDeviceIdToPof(DeviceId deviceId){

		FlowRuleOperations.Builder flowRuleOperationsBuilder = FlowRuleOperations.builder();

		for(FlowRule flowRule : flowEntrySentCache.getFlowRuleSet()) {
			if(flowRule.deviceId().equals(deviceId)) {
				boolean DELETEBYPRIORITY = (flowRule.priority() >= PRIORITY_OFFSET)
						&& (flowRule.priority() != FIBTABLE_BASEENTRY_PRIORITY)
						&& (flowRule.priority() != BASE_PRIORITY);

				if (DELETEBYPRIORITY) {
					flowRuleOperationsBuilder.remove(flowRule);
					flowEntrySentCache.remove(flowRule);
				}
			}
		}

		flowRuleService.apply(flowRuleOperationsBuilder.build());
		log.debug("withdrawByDeviceId {} end", deviceId);
	}

	private void withdrawByDeviceIdToP4(DeviceId deviceId){
		log.info("P4 withdrawByDeviceIdToP4 {} begin", deviceId);


		FlowRuleOperations.Builder flowRuleOperationsBuilder = FlowRuleOperations.builder();

		for(FlowRule flowRule : flowEntrySentCache.getFlowRuleSet()) {
			if(flowRule.deviceId().equals(deviceId)) {

				flowRuleOperationsBuilder.remove(flowRule);
				flowEntrySentCache.remove(flowRule);
			}
		}

		flowRuleService.apply(flowRuleOperationsBuilder.build());
		log.info("P4 withdrawByDeviceId {} end", deviceId);
	}

	@Override
	public void withdrawByIpPrefix(DeviceId deviceId, IpPrefix prefix, boolean isHost) {
		//表项构造时，其cookie值只与deviceId，tableId和匹配域有关，与其余参数如:tableId，优先级，指令块等无关，故构造需要删除的flowrule时，此类无关参数值不固定
		//目前仅支持删除fib转发表项，不删除基本表项和Application表项
		log.info("withdrawByIpPrefix {} begin,prefix = {}", deviceId,prefix);

		if (deviceService==null || !deviceService.isAvailable(deviceId)) {
			log.error("device {} isn't available!",deviceId);
			return;
		}

		if (prefix == null) {
			log.error("device {} prefix {} is null!", deviceId, prefix);
			return;
		}
		FlowRule flowRule = null;
		if(CheckDevice.checkPof(deviceId)){
			flowRule = withdrawByIpPrefixToPof(deviceId,prefix,isHost);
		}else if(CheckDevice.checkP4(deviceId)){
			flowRule = withdrawByIpPrefixToP4(deviceId,prefix,isHost);
		}else{
			log.error("withdrawByIpPrefix deviceId error!!");
		}

		//此处判断是否已下发，下发了才能让交换机删除 。 这里构造出来的flowRule在flowEntrySentCache中直接用equals方法判断，会不存在，故构造出cookie，用cookie查找对应的flowRule
		FlowRule pendingRemoveFlowRule = flowEntrySentCache.getFlowRuleByCookie(deviceId,flowRule.id().value());
		if(pendingRemoveFlowRule != null) {
			FlowRuleOperations.Builder flowRuleOperationsBuilder = FlowRuleOperations.builder();
			flowRuleOperationsBuilder.remove(pendingRemoveFlowRule);
			flowRuleService.apply(flowRuleOperationsBuilder.build());

			flowEntrySentCache.remove(pendingRemoveFlowRule);
			log.info("withdrawByIpPrefix remove : deviceId = {}, flowRule.id().value() = {}",deviceId,flowRule.id().value());
		}

		log.info("withdrawByIpPrefix {} end", deviceId);
	}

	private FlowRule withdrawByIpPrefixToPof(DeviceId deviceId, IpPrefix prefix, boolean isHost){
		int tableId = ipv4TableBaseId;
		int priority;
		if(isHost){
			priority = FibService.FIBTABLE_BASEENTRY_PRIORITY + prefix.prefixLength() * FibService.PRIORITY_MULTIPLIER;
		}else{
			priority = FibService.PRIORITY_OFFSET + prefix.prefixLength() * FibService.PRIORITY_MULTIPLIER;
		}

		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		if(prefix.isIp4()){
			tableId = ipv4TableBaseId;
			selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), GetHexStr.intToHex(prefix.getIp4Prefix().address().toInt()), GetIpNetmask.getIpv4Netmask(prefix.prefixLength()));

		}else{
			tableId = ipv6TableBaseId;
			selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), GetHexStr.bytesToHex(prefix.getIp6Prefix().address().toOctets()), GetIpNetmask.getIpv6Netmask(prefix.prefixLength()));
		}

		FlowModTreatment flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		//construct treatment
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
		log.debug("withdrawByIpPrefixToPof, deviceId:{},flowrule:{}",deviceId,flowRule);
		return flowRule;
	}

	private FlowRule withdrawByIpPrefixToP4(DeviceId deviceId, IpPrefix prefix, boolean isHost){

		PiTableId tableId = P4InfoConstants.ROUTING_IPV4_LPM;
		PiCriterion.Builder piCriterionBuilder = PiCriterion.builder();
		int priority = FibService.PRIORITY_OFFSET+prefix.prefixLength() * FibService.PRIORITY_MULTIPLIER;
		if(prefix.isIp4() && !isHost){
			tableId=P4InfoConstants.ROUTING_IPV4_LPM;
		}else if(prefix.isIp4() && isHost){
			priority = FibService.FIBTABLE_BASEENTRY_PRIORITY + prefix.prefixLength() * FibService.PRIORITY_MULTIPLIER;
			tableId=P4InfoConstants.ROUTING_IPV4_HOST;
		}else if(prefix.isIp6() && isHost){
			priority = FibService.FIBTABLE_BASEENTRY_PRIORITY + prefix.prefixLength() * FibService.PRIORITY_MULTIPLIER;
			tableId=P4InfoConstants.ROUTING_IPV6_HOST;
		}else if(prefix.isIp6() && !isHost){
			tableId=P4InfoConstants.ROUTING_IPV6_LPM;
		}else{
			log.error("withdrawByIpPrefix error : prefix not match!");
		}

		if(!isHost){
			if(prefix.isIp4()){
				//默认路由采用dont care的写法
				if(prefix.toString().equals(DEFAULT_ROUTE_IPV4)){
					log.info("-------------------------- ipv4 host add, remove default drop---------------------");
				}else{
					piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV4_DST_ADDR, prefix.getIp4Prefix().address().toInt(), prefix.prefixLength());
				}

			}else{
				if(prefix.toString().equals(DEFAULT_ROUTE_IPV6)){
					log.info("-------------------------- ipv6 host add, remove default drop---------------------");
				}else{
					piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV6_DST_ADDR, prefix.getIp6Prefix().address().toOctets(), prefix.prefixLength());
				}

			}
		}else{
			if(prefix.isIp4()){
				piCriterionBuilder.matchExact(P4InfoConstants.HDR_IPV4_DST_ADDR, prefix.getIp4Prefix().address().toInt());

			}else{

				piCriterionBuilder.matchExact(P4InfoConstants.HDR_IPV6_DST_ADDR, prefix.getIp6Prefix().address().toOctets());
			}
		}


		PiAction.Builder piTableActionBuilder = PiAction.builder().withId(P4InfoConstants.ROUTING_DROP);


		FlowRule flowRule = DefaultFlowRule.builder()
				.forDevice(deviceId)
				.forTable(tableId)
				.fromApp(appId)
				.withPriority(priority)
				.withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
				.withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
				.makePermanent()
				.build();
		log.debug("withdrawByIpPrefixToP4, deviceId:{},flowrule:{}",deviceId,flowRule);
		return flowRule;
	}


	@Override
	public boolean adminDeleteByCookie(DeviceId deviceId,long cookie) {
		log.debug("withdrawByEntryCookie {} begin,cookie = {}", deviceId,cookie);

		boolean deleteSuccess = false;
		if (deviceService==null || !deviceService.isAvailable(deviceId)) {
			log.error("device {} isn't available!",deviceId);
			return false;
		}

		FlowRuleOperations.Builder flowRuleOperationsBuilder = FlowRuleOperations.builder();

		for(FlowEntry entry : store.getFlowEntries(deviceId)) {
			if(entry.deviceId().equals(deviceId) && (entry.type() == FlowRuleType.FLOW_MOD)) {
				if((entry.id().value()==cookie) && (store.getFlowEntry(new DefaultFlowEntry(entry)) != null)) {
					flowRuleOperationsBuilder.remove(entry);
					flowRuleService.apply(flowRuleOperationsBuilder.build());
//					store.removeFlowRule(entry);
					deleteSuccess = true;
					log.debug("withdrawByEntryCookie {}, cookie={}, flowRule={}.", deviceId,cookie,entry);
				}
			}
		}

		return deleteSuccess;
	}


	private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {
		log.debug("buildPacketInInstructionBlock({}) start",deviceId);

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		log.debug("buildPacketInInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildDropInstructionBlock(DeviceId deviceId) {
		log.debug("buildDropInstructionBlock({}) start",deviceId);

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		log.debug("buildDropInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildForwardInstructionBlockForIPv6AndSetOrInsertVlan(DeviceId deviceId,boolean isDefaultRoute) {
		log.debug("buildForwardInstructionBlockForIPv6AndSetVlanID({},{}) start",deviceId,isDefaultRoute);

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		//rflag set ip to rsip
		{
			//数据包偏移设置到idp头部最后
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET_METADATA,293,1),1));
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA, 304, (2*8))));
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, 19*8, (16*8)), 21*8,MetadataType.FLOW_METADATA));
		}

		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(4,new OFMatch20(FieldId.PACKET_METADATA, 294, 1),1));//loopbak
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8)),65532));
		instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,2));
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,LOOPBAK));//到环回口

		//默认路由：当inport与outport相同时drop
		if(isDefaultRoute) {
			OFMatch20 ofMatch20_inport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
			OFMatch20 ofMatch20_outport = new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8));

			//注：branch指令比较两个域时，都是按四个字节长度比较
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_inport, ofMatch20_outport));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		}

		//vlan
		{
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,1*8,(1*8))));//跳回ip层头
			OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(9, ofMatch20_vlan, VLAN_OFFSET));
		}

		//set vlan
		{   //set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));

			// TTL-1
			OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (4*8 + 21*8), (1*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

			// set vlanID
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (12*8), (4*8)), (13*8), MetadataType.FLOW_METADATA));
			instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,8));
		}

		//insert vlan
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));
			// TTL-1
			OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (short) (0*8 + 21*8), (short) (1*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT,ofMatch20_hopLimit, 1));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,ofMatch20_hopLimit, 0));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

			// insert vlanID
			OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.FLOW_METADATA, (13*8), (4*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionAddField((12*8), ofMatch20_vlan));

		}



		// output
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8))));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		log.debug("buildForwardInstructionBlockForIPv6AndSetVlanID({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
		return blockFlowRule;

	}

	private FlowRule buildForwardInstructionBlockForIPv6(DeviceId deviceId,boolean isDefaultRoute) {
		log.debug("buildForwardInstructionBlockForIPv6({},{}) start",deviceId,isDefaultRoute);

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		//rflag set ip to rsip
		{
			//数据包偏移设置到idp头部最后
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET_METADATA,293,1),1));
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA, 304, (2*8))));
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, 19*8, (16*8)), 21*8,MetadataType.FLOW_METADATA));
		}
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(4,new OFMatch20(FieldId.PACKET_METADATA, 294, 1),1));//loopbak
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8)),65532));
		instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,2));
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,LOOPBAK));//到环回口

		if(isDefaultRoute) {
			OFMatch20 ofMatch20_inport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
			OFMatch20 ofMatch20_outport = new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8));

			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_inport, ofMatch20_outport));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		}

		//vlan
		{
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,1*8,(1*8))));//跳回ip层头
			OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(9, ofMatch20_vlan, VLAN_OFFSET));
		}

		//delete vlan
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));

			// TTL-1
			OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (4*8 + 21*8), (1*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

			// delete vlanID
			instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12*8),(4*8)));
			instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,7));
		}

		//continue
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));

			// TTL-1
			OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET,  (0*8 + 21*8), (1*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		}



		// output
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8))));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		log.debug("buildForwardInstructionBlockForIPv6({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildForwardInstructionBlockForIPv4AndSetOrInsertVlan(DeviceId deviceId,boolean isDefaultRoute) {
		log.debug("buildForwardInstructionBlockForIPv4AndSetVlanID({} {}) start",deviceId,isDefaultRoute);

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		if(isDefaultRoute) {
			OFMatch20 ofMatch20_inport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
			OFMatch20 ofMatch20_outport = new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8));

			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_inport, ofMatch20_outport));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		}


		//vlan
		{
			OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(10, ofMatch20_vlan, VLAN_OFFSET));
		}
		//set vlan
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));
			// TTL-1
			OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (22*8+4*8), (1*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateCheckSum(FieldId.PACKET, FieldId.PACKET,(24*8+4*8), (2*8),(14*8+4*8), (20*8)));

			// set vlanID??
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (12*8), (4*8)), (13*8), MetadataType.FLOW_METADATA));
			instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,9));
		}

		//insert vlan
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));

			// TTL-1
			OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (short) (0*8 + 22*8), (short) (1*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT,ofMatch20_hopLimit, 1));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,ofMatch20_hopLimit, 0));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateCheckSum(FieldId.PACKET, FieldId.PACKET,(24*8), (2*8),(14*8), (20*8)));

			// insert vlanID
			OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.FLOW_METADATA, (13*8), (4*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionAddField((12*8), ofMatch20_vlan));
		}

		// output
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8))));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		log.debug("buildForwardInstructionBlockForIPv4AndSetVlanID({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildForwardInstructionBlockForIPv4(DeviceId deviceId, boolean isDefaultRoute) {
		log.debug("buildForwardInstructionBlockForIPv4({} {}) start",deviceId,isDefaultRoute);

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		if(isDefaultRoute) {
			OFMatch20 ofMatch20_inport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
			OFMatch20 ofMatch20_outport = new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8));

			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_inport, ofMatch20_outport));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		}


		//vlan
		{
			OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(10, ofMatch20_vlan, VLAN_OFFSET));
		}

		//delete vlan
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));

			// TTL-1
			OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET, (22*8+4*8), (1*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateCheckSum(FieldId.PACKET, FieldId.PACKET,(24*8+4*8), (2*8),(14*8+4*8), (20*8)));

			// delete vlanID
			instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12*8), (4*8)));
			instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,8));
		}

		//continue
		{
			//set packet offset
			instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

			// set dstMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (6*8)),(0*8), MetadataType.FLOW_METADATA));

			// set srcMac
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), (6*8), MetadataType.FLOW_METADATA));
			// TTL-1
			OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET,  (0*8 + 22*8), (1*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
			instructionBlockModTreatment.addInstruction(new OFInstructionCalculateCheckSum(FieldId.PACKET, FieldId.PACKET,(24*8), (2*8),(14*8), (20*8)));
		}


		// output
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8))));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		log.debug("buildForwardInstructionBlockForIPv4({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
		return blockFlowRule;
	}


	@Override
	public void adminAdd(ConnectPoint inport,IpPrefix prefix, Interface egressInterface, MacAddress nexthop){
		int priority = FibService.PRIORITY_OFFSET+prefix.prefixLength() * FibService.PRIORITY_MULTIPLIER;
		//host参数对pof没有意义
		submit(inport,prefix,egressInterface,nexthop,priority,false);
	}


	@Override
	public void adminDeleteByDeviceId(DeviceId deviceId) {
		withdrawByDeviceId(deviceId);
	}


	@Override
	public void adminDeleteByIpPrefix(DeviceId deviceId,IpPrefix prefix){
		withdrawByIpPrefix(deviceId,prefix,false);
	}


	@Override
	public Set<FibEntry> adminList(int priority){
		Set<FibEntry> entrySet=new HashSet<FibEntry>();
		deviceService.getAvailableDevices().forEach(device -> {
			int ipv4Table = ipv4TableBaseId;

			if(flowEntrySentCache.size(device.id()) != 0) {
				for(FlowRule flowRule : flowEntrySentCache.getFlowRuleSet()) {
					if(flowRule.deviceId().equals(device.id()) && (flowRule.priority() >= priority) ){
						FibEntry entry = new FibEntry(ipv4Table,(int)flowRule.id().value(),device.id(), flowRule.selector().toString(), flowRule.treatment().toString());
						entrySet.add(entry);
					}
				}
			}
		});

		return entrySet;
	}



	private class InternalDeviceListener implements DeviceListener {
		@Override
		public void event(DeviceEvent event) {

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
		if(!CheckDevice.checkPof(deviceId)){
			return;
		}
		if(!deviceService.isAvailable(deviceId)) {
			flowEntrySentCache.remove(deviceId);

			instructionBlockSentCache.remove(deviceId);
			tableSentCache.remove(deviceId);

			instructionBlockInstalledCache.remove(deviceId);
			tableInstalledCache.remove(deviceId);

			setDefaultStatusByDeviceId(deviceId);
			log.info("fib DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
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
		if(!CheckDevice.checkPof(deviceId)){
			return;
		}
		NodeId master = mastershipService.getMasterFor(deviceId);
		log.info("fib DeviceFlowTableEvent : event={},  event.type()={}, local={}, master={}.",event.subject(),event.type(),local, master);

		switch (event.type()) {
			case ACTIVED:
			{
				if(CheckDevice.checkPof(deviceId)) {

					if (Objects.equals(local, master)) {
						processDeviceRoleChangedFromStandbyToMaster(deviceId);
						buildTable(deviceId);
					}
				}
			}
			break;

			default:
				break;
		}
	}

	private void processDeviceRoleChangedFromStandbyToMaster(DeviceId deviceId) {
		flowEntrySentCache.remove(deviceId);

		instructionBlockSentCache.remove(deviceId);
		tableSentCache.remove(deviceId);

		instructionBlockInstalledCache.remove(deviceId);
		tableInstalledCache.remove(deviceId);

		setDefaultStatusByDeviceId(deviceId);

		log.info("fib DeviceFlowTableEvent : deviceId={}, tableSentCache.size={}, flowEntrySentCache.size={}.",deviceId,tableSentCache.size(deviceId),flowEntrySentCache.size(deviceId));
	}


	private void addFlowRulesForHostsByDeviceId(DeviceId deviceId){
		try {

			if(hostService.getConnectedHosts(deviceId).isEmpty()) {
				log.info("fib DeviceFlowTableEvent : hostService.getConnectedHosts({}).isEmpty().",deviceId);
				return;
			}

			for(Host host : hostService.getConnectedHosts(deviceId)) {
				Interface connectInterface=interfaceService.getInterfacesByPort(host.location()).stream().findFirst().orElse(null);
				if(connectInterface == null) {
					return;
				}

				if(host.vlan().id().shortValue() !=connectInterface.vlan().id().shortValue()) {
					log.info("fib DeviceFlowTableEvent : deviceId={}, host.vlan().id().shortValue()={}, connectInterface.vlan().id()={}.",deviceId,host.vlan().id().shortValue(),connectInterface.vlan().id().shortValue());
					return;
				}

				if(host.ipAddresses().isEmpty()) {
					log.info("fib DeviceFlowTableEvent : deviceId={} host.ipAddresses().isEmpty().",deviceId);
					return;
				}

				for(IpAddress hostIpAddress : host.ipAddresses()) {
					int priority=FibService.FIBTABLE_BASEENTRY_PRIORITY+hostIpAddress.toIpPrefix().prefixLength() * FibService.PRIORITY_MULTIPLIER;

					Interface egressInterface = interfaceService.getInterfacesByPort(host.location()).stream()
							.filter(intf -> (intf.connectPoint().deviceId().equals(host.location().deviceId()) && intf.ipAddressesList().stream()
									.anyMatch(ia -> (ia.subnetAddress().contains(hostIpAddress)))))
							.findFirst().orElse(null);

					submit(new ConnectPoint(deviceId,PortNumber.ANY), hostIpAddress.toIpPrefix(), egressInterface, host.mac(),priority,false);

				}
			}

		}catch(Exception e) {
			log.error(e.getMessage(),e);
		}
	}


	private class InternalFlowRuleListener implements FlowRuleListener {
		@Override
		public void event(FlowRuleEvent event) {

			log.debug("fib InternalFlowRuleListener deviceId={}, FlowRuleEvent.type={}.",event.subject().deviceId(),event.type());
			switch (event.type()) {
				case RULE_ADD_REQUESTED:
				{
					executor.execute(() -> {
						processFlowRuleEvent(event);
					});
				}
				break;

				default:
					break;
			}
		}
	}


	private void processFlowRuleEvent(FlowRuleEvent event) {
		FlowRule rule = event.subject();
		DeviceId deviceId = rule.deviceId();

		if(CheckDevice.checkPof(deviceId)){
			NodeId master = mastershipService.getMasterFor(deviceId);

			if(Objects.equals(local, master)) {

				switch (rule.type()) {
					case FlowRuleType.TABLE_MOD:
					{
						tableInstalledCache.add(rule);
						log.info("allFibTablesInstalled({})={}, instructionBlockSentCache.size(deviceId)={} For Fib App. rule.tableId()={}.",deviceId,allFibTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId),rule.tableId());

						if(allFibTablesInstalled(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
							//所有Fib App需要的Table已建立，则下发指令块
							addInstructionBlockForFibApp(deviceId);
							log.info("{} add InstructionBlock For Fib App. rule.tableId()={}.",deviceId,rule.tableId());
						}
					}
					break;
					case FlowRuleType.INSTRUCTION_BLOCK_MOD:
					{
						if(instructionBlockSentCache.contains(rule)) {
							instructionBlockInstalledCache.add(rule);
							log.info("allFibInstructionBlocksInstalled({})={} For Fib App.",deviceId,allFibInstructionBlocksInstalled(deviceId));

							//需要的指令块全部添加完毕，则下发表项 . routing应用下发表项也通过调用fib中的submit函数，随即记录在flowEntrySentSet里,造成不能用flowEntrySentCache的size来判断是否下过表项
							if(allFibInstructionBlocksInstalled(deviceId) && (!getProcessStatusByDeviceId(deviceId))) {
								//集群切换后补充下发连在device上的主机对应的主机路由表项
								addFlowRulesForHostsByDeviceId(deviceId);

								alreadyProcessedSetAdd(deviceId);
								setDeviceReadyStatus(deviceId);
								log.info("{} add flowentries For FibApp.",deviceId);
							}
						}
					}
					break;
					default:
						break;
				}
			}
		}

	}

	private boolean allFibTablesStored(DeviceId deviceId) {
		log.debug("allFibTablesStored, tableSentCache.size({})={}.",deviceId,tableSentCache.size(deviceId));
//		tableSentCache.size(deviceId) == 12

		boolean tableStored = false;
		int count = 0;

		try {
			if(tableSentCache.size(deviceId) == 0) {
				log.error("getFibTableStoreByDeviceId({}).isEmpty()!",deviceId);
				return false;
			}

			for(FlowRule table:tableSentCache.getFlowRuleSet()) {
				if(store.getFlowEntry(new DefaultFlowEntry(table)) == null) {
					count++;
				}
			}

			if(count == 0) {
				tableStored = true;
			}

		}catch(Exception e) {
			log.error(e.getMessage(),e);
		}

		return tableStored;
	}


	private boolean allFibTablesInstalled(DeviceId deviceId) {
		log.debug("allFibTablesInstalled, tableInstalledCache.size({})={}.",deviceId,tableInstalledCache.size(deviceId));
//		tableInstalledCache.size(deviceId) == 12

		boolean tableInstalled = false;

		if(tableSentCache.size(deviceId) == 0) {
			log.error("tableSentCache.size(deviceId={}) == 0!",deviceId);
			return false;
		}
		tableInstalled = tableSentCache.contrains(tableInstalledCache, deviceId);

		return tableInstalled;
	}


	private boolean allFibInstructionBlocksInstalled(DeviceId deviceId) {
		log.debug("allFibInstructionBlocksInstalled, instructionBlockInstalledCache.size({})={}.",deviceId,instructionBlockInstalledCache.size(deviceId));
		//instructionBlockInstalledCache.size(deviceId) == 16

		boolean instructionBlockInstalled = false;

		if(instructionBlockSentCache.size(deviceId) == 0) {
			log.error("instructionBlockSentCache.size(deviceId) == 0!， device {}",deviceId);
			return false;
		}
		instructionBlockInstalled = instructionBlockSentCache.contrains(instructionBlockInstalledCache, deviceId);

		return instructionBlockInstalled;
	}


	private void removeOldFlowRules(DeviceId deviceId) {

		try {

			Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);
			log.debug("entryRemoveSet.size()={} ",entryRemoveSet.size());

			if((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
				for(FlowRule flowRule : entryRemoveSet) {
					flowRuleService.removeFlowRules(flowRule);
					log.debug("removeOldFlowRules {} removeFlowRules {}!",deviceId,flowRule);
				}
			}

		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}


	private void setDeviceReadyStatus(DeviceId deviceId) {
		DeviceStatusEvent deviceStatusEvent = new DeviceStatusEvent(DeviceStatusEvent.Type.READY, deviceId);
		post(deviceStatusEvent);

		log.info("----post deviceStatusEvent : {} .",deviceStatusEvent);
	}

}
