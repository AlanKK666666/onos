package nnnmc.p4.controller.fib;

import org.apache.karaf.shell.api.action.lifecycle.Service;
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

import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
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
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleOperations;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;

import org.onlab.packet.Ethernet;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip4Prefix;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.Ip6Prefix;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpAddress.Version;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.util.Tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Dictionary;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;


import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.onlab.util.Tools.groupedThreads;

import nnnmc.p4.controller.api.DeviceStatusEvent;
import nnnmc.p4.controller.api.DeviceStatusListener;
import nnnmc.p4.controller.api.DeviceStatusService;
import nnnmc.p4.controller.api.FibService;
import nnnmc.p4.controller.api.FlowRuleCache;
import nnnmc.p4.controller.util.GetHexStr;
import nnnmc.p4.controller.util.GetIpNetmask;


import static com.google.common.base.Strings.isNullOrEmpty;
import static nnnmc.p4.controller.OsgiPropertyConstants.*;

import org.onosproject.pipelines.basic.P4InfoConstants;

import nnnmc.p4.controller.api.FlowRuleCache;

import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiActionParamId;
import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.model.PiTableId;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.net.flow.criteria.PiCriterion;


@Component(immediate = true)
@Service
public class P4FibApp extends AbstractListenerManager<DeviceStatusEvent, DeviceStatusListener> implements FibAdminService,FibService,DeviceStatusService{
	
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
	

	// private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
	
    //ospf
    private static final int ISIS_OSPF_PRIORITY=5500;
    private static final int VLAN_OFFSET=18;

	private FlowRuleCache flowEntrySentCache=new FlowRuleCache();
	

    
	@Activate
	public void activate(ComponentContext context) {

		appId = coreService.registerApplication("org.onosproject.p4Fib");
		
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/p4/fib", "build-%d", log));
		
		eventDispatcher.addSink(DeviceStatusEvent.class, listenerRegistry);
		
		flowEntrySentCache.clear();
		local = clusterService.getLocalNode().id();
		
        
        log.info("activate");
	}
	

	@Deactivate
	public void deactivate(ComponentContext context) {	
		//Before stopping the application, we first need to delete the entry delivered by the application on the switch
        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            NodeId master = mastershipService.getMasterFor(deviceId);

            if (Objects.equals(local, master)) {

					//TODOD 根据appid删除所有表项
					
            		flowRuleService.removeFlowRulesById(appId);	
					flowEntrySentCache.clear();
            }
        }  	
		
		eventDispatcher.removeSink(DeviceStatusEvent.class);	
		executor.shutdown();
		log.info("deactivate");
	}
	
	
	@Override
	public void submit(ConnectPoint inport,IpPrefix dstPrefix,ConnectPoint outport,MacAddress nexthopMacAddress,int priority, boolean isHost){
		// log.debug("submit {} {} {} {} {}  begin,getAvailableDeviceCount() = {}",inport,dstPrefix,outport,nexthopMacAddress,priority,deviceService.getAvailableDeviceCount());
		// log.info("--------------------inport:{},outport:{},nexthopMacAddress:{},isHost:{}",inport.toString(),outport.toString(),nexthopMacAddress.toString());
		DeviceId deviceId=inport.deviceId();
		
    	PiTableId tableId=P4InfoConstants.ROUTING_IPV4_LPM;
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
				if(ingressInterface==null){
					log.error("submit default route: {} ingressInterface is null! inport={}",deviceId,inport);
					return;
				}
			
				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV4_DST_ADDR, 0, 0);	

			}else if(isHost){	
					
				piCriterionBuilder.matchExact(P4InfoConstants.HDR_IPV4_DST_ADDR,dstPrefix.getIp4Prefix().address().toInt());
	
			}else{
				
			
				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV4_DST_ADDR, dstPrefix.getIp4Prefix().address().toInt(), dstPrefix.prefixLength());
			}
			
		}else{
			
			if(dstPrefix.toString().equals(DEFAULT_ROUTE_IPV6) && !isHost) {
				if(ingressInterface==null){
					log.error("submit default route: {} ingressInterface is null!  inport={}",deviceId,inport);
					return;
				}	
				
				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV6_DST_ADDR, 0, 0);
			}else if(isHost){	
				
				piCriterionBuilder.matchExact(P4InfoConstants.HDR_IPV6_DST_ADDR, dstPrefix.getIp6Prefix().address().toOctets());
				
			}else{
				
				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV6_DST_ADDR, dstPrefix.getIp6Prefix().address().toOctets(), dstPrefix.prefixLength());
			}
		}
		
		
		PiAction.Builder piTableActionBuilder = PiAction.builder();
		//not get nexthopMacAddress
		if((outport==null) && (nexthopMacAddress==null)) {
			// drop
			
			piTableActionBuilder.withId(P4InfoConstants.ROUTING_DROP);
		}else {
			if((outport!=null) && (nexthopMacAddress==null)) {
				//pkin
				
	            piTableActionBuilder.withId(P4InfoConstants.ROUTING_PUNT_TO_CPU)
				.withParameter(new PiActionParam(P4InfoConstants.AC_TABLE_ID, tableIndex));
			}else {
				Interface egressInterface=interfaceService.getInterfacesByPort(outport).stream().findFirst().orElse(null);
		        
				if(egressInterface==null){
					log.error("{} egressInterface is null!",deviceId);
					return;
				}
				
				// 默认路由：当inport与outport相同时drop
				if (((dstPrefix.isIp4() && dstPrefix.toString().equals(DEFAULT_ROUTE_IPV4))
						|| (dstPrefix.isIp6() && dstPrefix.toString().equals(DEFAULT_ROUTE_IPV6))) && inport.port().toLong() == outport.port().toLong()) {
							//inport == outport drop 否则根据出口vlan确认要不要加vlan头
						
						piTableActionBuilder.withId(P4InfoConstants.ROUTING_DROP);

				} else {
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
						.withParameter(new PiActionParam(P4InfoConstants.PORT, outport.port().toLong()))
						.withParameter(new PiActionParam(P4InfoConstants.NEW_MAC_DA, nexthopMacAddress.toBytes()))
						.withParameter(new PiActionParam(P4InfoConstants.NEW_MAC_SA, egressInterface.mac().toBytes()));
	
					}else{
						
						piTableActionBuilder
						.withId(P4InfoConstants.PUSH_VLAN)
						.withParameter(new PiActionParam(P4InfoConstants.VID, egressInterface.vlan().id()))
						.withParameter(new PiActionParam(P4InfoConstants.PORT, outport.port().toLong()))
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

        flowRuleService.applyFlowRules(flowRule);        
        flowEntrySentCache.add(flowRule);
        log.info("--------------------{} p4 submit flowRule {}, cookie:{} end",deviceId,flowRule,flowRule.id().value());
	}
	


	
	@Override
	public void withdrawByDeviceId(DeviceId deviceId) {
		log.info("P4 withdrawByDeviceId {} begin", deviceId);

		if (deviceService==null || !deviceService.isAvailable(deviceId)) {  
			log.error("device {} isn't available!",deviceId);
			return;
		}
		
		if(flowEntrySentCache.isEmpty()) {
			return;
		}
		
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
		//P4表项删除时，需要构造与删除表项一样的表项，根据子网删除，删除lpm表中的表项
		//根据P4规范，匹配域和优先级唯一标识一条表项，与动作无关，故动作随便写一个即可
		//目前仅支持删除fib转发表项，不删除基本表项和Application表项
		//此处cookie需要验证，下发网段表项是否都是同一优先级？
		log.info("P4 withdrawByIpPrefix {} begin,prefix = {}", deviceId,prefix);
		
		if (deviceService==null || !deviceService.isAvailable(deviceId)) {  
			log.error("device {} isn't available!",deviceId);
			return;
		}

		if (prefix == null) {
			log.error("device {} prefix {} is null!", deviceId, prefix);
			return;
		}

		
		//construct selector

		PiTableId tableId = P4InfoConstants.ROUTING_IPV4_LPM;
		PiCriterion.Builder piCriterionBuilder = PiCriterion.builder();
    	if(prefix.isIp4() && !isHost){
    		tableId=P4InfoConstants.ROUTING_IPV4_LPM;
    	}else if(prefix.isIp4() && isHost){
			tableId=P4InfoConstants.ROUTING_IPV4_HOST;
		}else if(prefix.isIp6() && isHost){
			tableId=P4InfoConstants.ROUTING_IPV6_HOST;
		}else if(prefix.isIp6() && !isHost){
			tableId=P4InfoConstants.ROUTING_IPV6_LPM;
		}else{
			log.error("withdrawByIpPrefix error : prefix not match!");
		}
		if(!isHost){
			if(prefix.isIp4()){
				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV4_DST_ADDR, prefix.getIp4Prefix().address().toInt(), prefix.prefixLength());
				
			}else{
				piCriterionBuilder.matchLpm(P4InfoConstants.HDR_IPV6_DST_ADDR, prefix.getIp6Prefix().address().toOctets(), prefix.prefixLength());
			}
		}else{
			if(prefix.isIp4()){
				piCriterionBuilder.matchExact(P4InfoConstants.HDR_IPV4_DST_ADDR, prefix.getIp4Prefix().address().toInt());
				
			}else{
				
				piCriterionBuilder.matchExact(P4InfoConstants.HDR_IPV6_DST_ADDR, prefix.getIp6Prefix().address().toOctets());
			}
		}
		
		
		PiAction.Builder piTableActionBuilder = PiAction.builder().withId(P4InfoConstants.ROUTING_DROP);
		
		
		int priority = FibService.PRIORITY_OFFSET+prefix.prefixLength() * FibService.PRIORITY_MULTIPLIER;
        FlowRule flowRule = DefaultFlowRule.builder()
				.forDevice(deviceId)
				.forTable(tableId)
				.fromApp(appId)
				.withPriority(priority)
				.withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
				.withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
				.makePermanent()
				.build();
	
		//此处判断是否已下发，下发了才能让交换机删除 。 这里构造出来的flowRule在flowEntrySentCache中直接用equals方法判断，会不存在，故构造出cookie，用cookie查找对应的flowRule
        // FlowRule pendingRemoveFlowRule = flowEntrySentCache.getFlowRuleByCookie(deviceId,flowRule.id().value());
        // if(pendingRemoveFlowRule != null) {
        	FlowRuleOperations.Builder flowRuleOperationsBuilder = FlowRuleOperations.builder();
			// flowRuleOperationsBuilder.remove(pendingRemoveFlowRule);
			flowRuleService.apply(flowRuleOperationsBuilder.build());
			
			// flowEntrySentCache.remove(pendingRemoveFlowRule);
			log.info("withdrawByIpPrefix remove : deviceId = {}, flowRule = {}, cookie = {}",deviceId,flowRule,flowRule.id().value());
        // }
	

		log.info("withdrawByIpPrefix {} end", deviceId);
	}
	
	
	@Override
    public void adminAdd(ConnectPoint inport,IpPrefix prefix, ConnectPoint outport, MacAddress nexthop){
		int priority = FibService.PRIORITY_OFFSET+prefix.prefixLength() * FibService.PRIORITY_MULTIPLIER;
		submit(inport,prefix,outport,nexthop,priority,false);
    }  
     

	@Override
	public void adminDeleteByDeviceId(DeviceId deviceId) {
		withdrawByDeviceId(deviceId);
	}


	@Override
	public void adminDeleteByIpPrefix(DeviceId deviceId,IpPrefix prefix){
		withdrawByIpPrefix(deviceId,prefix,false);
	}
  
	
	// @Override
    // public Set<FibEntry> adminList(int priority){
    // 	Set<FibEntry> entrySet=new HashSet<FibEntry>();
    // 	deviceService.getAvailableDevices().forEach(device -> {
    // 		int ipv4Table = ipv4TableBaseId;
    		
    // 		if(flowEntrySentCache.size(device.id()) != 0) {
    // 			for(FlowRule flowRule : flowEntrySentCache.getFlowRuleSet()) {
    //     			if(flowRule.deviceId().equals(device.id()) && (flowRule.priority() >= priority) ){
    //          			FibEntry entry = new FibEntry(ipv4Table,(int)flowRule.id().value(),device.id(), flowRule.selector().toString(), flowRule.treatment().toString());
    //          			entrySet.add(entry);
    //          		}
    //     		}
    // 		}
    // 	});
    	
    // 	return entrySet;
    // }  
    



}