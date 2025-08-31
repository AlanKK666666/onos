package nnnmc.seanet.gateway;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip4Prefix;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.Ip6Prefix;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.*;
import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.InterfaceListener;
import java.util.Dictionary;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.controller.api.FlowRuleCache;

import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.onlab.util.Tools.groupedThreads;

import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.DefaultFlowEntry;


@Component(immediate = true, 
enabled = true,
property = {
        "num:Integer=1000",
    })
public class GatewayApp {	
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
    protected FlowRuleStore store;
        
    private NodeId local;	
	protected ApplicationId appId;

	private ExecutorService executor;

	private InternalDeviceListener deviceListener = new InternalDeviceListener();
	private InternalMastershipListener mastershipListener = new InternalMastershipListener();
	private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();
	private InternalFlowRuleListener flowRuleListener = new InternalFlowRuleListener();

    private static final int BASE_PRIORITY = 3500;
    private int tableSize = 1024*64;
    
	protected int ipv6SeadpTableBaseId = 4;
	protected int ipv6ApplicationTableBaseId = 8;
	
	private FlowRuleCache tableSentCache=new FlowRuleCache();
	private FlowRuleCache tableInstalledCache=new FlowRuleCache();
	private FlowRuleCache instructionBlockSentCache=new FlowRuleCache();
	private FlowRuleCache instructionBlockInstalledCache=new FlowRuleCache();
	
	private FlowRuleCache flowEntrySentCache=new FlowRuleCache();
	
    // private static final int Priority_Default_SeacacheTable = 4000;
	// private static final int Priority_Default_SeacacheTable_gotoFib = 2000;
	// private static final int Priority_Default_Output_AE = 1750;
	// private static final int Priority_Default_SeacacheTable_cacheOperation = 1500;
	// private static final int Priority_Default_AppSrvCache = 4100;
	private static final int SeacacheTableID_for_Ipv6 = 4;
    private static final int SeacacheTableID_for_Vlan = 14;
    private static final int SeacacheTableID_for_Qinq = 24;
	// private static final int forwardTableId_for_Ipv6 = 6;  
    // private static final int forwardTableId_for_Vlan = 16;  
    // private static final int forwardTableId_for_Qinq = 26;
	private static final int SeaApplicationTableID_for_Ipv6 = 8;
    private static final int SeaApplicationTableID_for_Vlan = 18;
    private static final int SeaApplicationTableID_for_Qinq = 28;
	private static final boolean INSTALL_FORCE = false;
	protected boolean installForce = INSTALL_FORCE;
	private static final short eid_len128 = 128;
	private static final short eid_len160 = 160;
	private static final short dsteid_offset = 464+eid_len160;
	private static final short seadptype_offset = dsteid_offset+eid_len160;
	private static final short DEFAULT_TABLE_SIZE160 = 1;
	private static final short seacacheflag_offset = 800;

	private static final int Priority_Gateway_Output_AE = 4500;
	private static final int Priority_Gateway_Default = 4750;

    int num=1000;
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        //ipv6SeadpTableBaseId=Tools.getIntegerProperty(properties, "ipv6TableBaseId", IPV6_DEFAULT_TABLE_BASE_ID);
        
        //ipv6ApplicationTableBaseId=Tools.getIntegerProperty(properties, "ipv6ApplicationTableBaseId", IPV6_APPLICATION_TABLE_BASE_ID);
    } 	
    
	@Activate
	public void activate(ComponentContext context) {
		log.info("GatewayApp Activate");
		appId = coreService.registerApplication("org.onosproject.gateway");

		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/gateway", "build-%d", log));
        
		tableSentCache.clear();
		tableInstalledCache.clear();
		instructionBlockSentCache.clear();
		instructionBlockInstalledCache.clear();
		flowEntrySentCache.clear();
		
		deviceService.addListener(deviceListener);
		mastershipService.addListener(mastershipListener);
		flowRuleService.addListener(flowRuleListener);
		interfaceService.addListener(interfaceListener);	

		local = clusterService.getLocalNode().id();
		
		/*componentConfigService.registerProperties(getClass()); */   
		for (Device device : deviceService.getAvailableDevices()) {
        	if(device.id().toString().startsWith("pof")) {

                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) { 
                	buildTable(deviceId);
                	log.info("activate: {} add InstructionBlock For Gateway App. allGWTablesStored(deviceId)={}, instructionBlockSentCache.size(deviceId)={}",deviceId,allGWTablesStored(deviceId),instructionBlockSentCache.size(deviceId));
                	if(allGWTablesStored(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
                		//所有Gateway App需要的Table已建立，则下发指令块
						executor.execute(() -> {
							initializationInstructionBlock();							
						});
                	} 
                }
        	}
        }     
		
		//Send flow tables to the switches that have been connected		
        // for (Device device : deviceService.getAvailableDevices()) {
        // 	if(device.id().toString().startsWith("pof")) {
        //         DeviceId deviceId = device.id();
        //         NodeId master = mastershipService.getMasterFor(deviceId);

        //         if (Objects.equals(local, master)) { 
        //         	//buildTable(deviceId);
        //         	log.info("cache deviceId={}.",deviceId);
        //         }
        // 	}
		// } 
		
		// initializationInstructionBlock();

        log.info("GatewayApp Activate Done");
	}
	
	@Deactivate
	public void deactivate(ComponentContext context) {	
		//Before stopping the application, we first need to delete the entry delivered by the application on the switch
		log.info("GatewayApp deactivate");
        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            NodeId master = mastershipService.getMasterFor(deviceId);

            if (Objects.equals(local, master)) {
            	if(device.id().toString().startsWith("pof")) {
            		removeOldFlowRules(deviceId);	
            	}
            }
        }

		/*componentConfigService.unregisterProperties(getClass(), false);*/

		interfaceService.removeListener(interfaceListener);
		flowRuleService.removeListener(flowRuleListener);
		mastershipService.removeListener(mastershipListener);
		deviceService.removeListener(deviceListener);
		
		executor.shutdown();
		log.info("GatewayApp deactivate done");
    }
    
	public static String bytesToHexString(byte[] src)
    {
        StringBuilder stringBuilder = new StringBuilder("");
        if (src == null || src.length <= 0) 
        {
            return null;
        }
        
        for (int i = 0; i < src.length; i++) 
        {
            int v = src[i] & 0xFF;
            String hv = Integer.toHexString(v);
            if (hv.length() < 2) 
            {
                stringBuilder.append(0);
            }
            stringBuilder.append(hv);
        }

        return stringBuilder.toString();

    }

    // private void addInstructionBlockForCacheApp(int tableId, DeviceId deviceId) {
    	// log.info("addInstructionBlockForCacheApp deviceid = {}, tableid =  {} start",deviceId, tableId);
    	
    	// {
    	// 	FlowRule blockFlowRule =  buildgoToFIBInstructionBlock(deviceId,tableId);
		// 	flowRuleService.applyFlowRules(blockFlowRule);
		// 	instructionBlockSentCache.add(blockFlowRule);
    	// }
    	
    	// {
    	// 	FlowRule blockFlowRule =  buildCacheOperationInstructionBlock(deviceId,tableId);
		// 	flowRuleService.applyFlowRules(blockFlowRule);
		// 	instructionBlockSentCache.add(blockFlowRule);
    	// }

    // }
    
    private void addInstructionBlockForGatewayApp(DeviceId deviceId) {
    	log.info("addInstructionBlockForGatewayApp {} start",deviceId);
    	// {
    	// 	FlowRule blockFlowRule =  buildwriteMetaDataInstructionBlock(deviceId);
		// 	flowRuleService.applyFlowRules(blockFlowRule);
		// 	instructionBlockSentCache.add(blockFlowRule);
    	// }
    	
    	{
    		FlowRule blockFlowRule =  buildoutputAEInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}
		
		log.info("addInstructionBlockForGatewayApp {} done",deviceId);
    }

	//Initialize the blocks
    public void initializationInstructionBlock() {
		log.info("[cache][initialization]  getAvailableDevices, start default instruction blocks......");
        for (Device device : deviceService.getAvailableDevices()) 
        {
            DeviceId deviceId = device.id();           
            NodeId master = mastershipService.getMasterFor(deviceId);

			log.info("[cache][initialization]  getAvailableDevices, start default instruction blocks......{}",deviceId);
			
            if (Objects.equals(local, master)) 
            {            	
            
				if(device.id().toString().startsWith("pof")) {
					log.info("[cache][initialization]  start sendseacasttable instruction blocks......{}",deviceId);
					// addInstructionBlockForCacheApp(SeacacheTableID_for_Ipv6, deviceId);
					// addInstructionBlockForCacheApp(SeacacheTableID_for_Qinq, deviceId);
					// addInstructionBlockForCacheApp(SeacacheTableID_for_Vlan, deviceId);
					addInstructionBlockForGatewayApp(deviceId);
            	}
            }    

        }  
		log.info("[cache][initialization]  getAvailableDevices, start default instruction blocks end");

	}



	private void buildTable(DeviceId deviceId){
    	log.info("{} Cache buildTable begin",deviceId);
    	    	
        //seadp table 
    	{
    		FlowRule table4 = buildIpv6SeadpTable(deviceId,ipv6SeadpTableBaseId,0);//ipv6
    		tableSentCache.add(table4);
        	
        	FlowRule table14 = buildIpv6SeadpTable(deviceId,ipv6SeadpTableBaseId+10,4);//vlan+ipv6
        	tableSentCache.add(table14);
        	
        	FlowRule table24 = buildIpv6SeadpTable(deviceId,ipv6SeadpTableBaseId+20,8);//qinq+ipv6  
        	tableSentCache.add(table24);
        	log.info("buildIpv6SeadpTable {} end",deviceId);
    	}
    	   	
        //ipv6 application table
    	{
    		FlowRule table8 = buildIpv6ApplicationTable(deviceId,ipv6ApplicationTableBaseId,0);
    		tableSentCache.add(table8);
        	
        	FlowRule table18 = buildIpv6ApplicationTable(deviceId,ipv6ApplicationTableBaseId+10,4);
        	tableSentCache.add(table18);
        	
        	FlowRule table28 = buildIpv6ApplicationTable(deviceId,ipv6ApplicationTableBaseId+20,8);
        	tableSentCache.add(table28);
            log.info("buildIpv6ApplicationTable {} end",deviceId);
    	}   	

        log.info("{} Cache buildTable end",deviceId);
	}

	private FlowRule buildIpv6SeadpTable(DeviceId deviceId,int tableId,int offset){
    	log.info("buildIpv6SeadpTable {} {} {} begin",deviceId,tableId,offset);
		
		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+38*8, 16*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+54*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+77*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+78*8, 20*8);
		//selector.addOFMatch20(FieldId.PACKET, offset*8+94*8, 4*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+98*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+100*8, 2*8);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
   	    trafficSelectorBuilder.extension(selector,deviceId);
   	 
   	    TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
   	    trafficTreatmentBuilder.extension(new TableModTreatment(OFTableType.OF_MM_TABLE,tableSize,"Ipv6Seadp"+tableId),deviceId);
       
        FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.build();

        return flowRule;
	}

	private FlowRule buildIpv6ApplicationTable(DeviceId deviceId,int tableId,int offset){
    	log.info("buildIpv6ApplicationTable {} {} {} begin",deviceId,tableId,offset);
		
		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
		selector.addOFMatch20(FieldId.PACKET, 0*8, 6*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+20*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+38*8, 16*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+54*8, 2*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+56*8, 2*8);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
   	    trafficSelectorBuilder.extension(selector,deviceId);
   	 
   	    TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
   	    trafficTreatmentBuilder.extension(new TableModTreatment(OFTableType.OF_MM_TABLE,tableSize,"Ipv6Application"+tableId),deviceId);
       
        FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.build();
				log.info("buildIpv6ApplicationTable {} {} {} end",deviceId,tableId,offset);
        return flowRule;
	}

    private void onSeadpTableAdded(int tableId, DeviceId deviceId) {

		if ((tableId == ipv6SeadpTableBaseId) || (tableId == ipv6SeadpTableBaseId + 10) || (tableId == ipv6SeadpTableBaseId + 20)) {
			log.info("onSeadpTableAdded {} {} begin", deviceId, tableId);

			int offset = 0;
			if (tableId == ipv6SeadpTableBaseId + 20) {
				offset = 8;
			} else if (tableId == ipv6SeadpTableBaseId + 10) {
				offset = 4;
			}

			//add set metadata entrie and goto fib entry for seadp table
			// setCacheStatsTableBaseEntry(deviceId, tableId, Priority_Default_SeacacheTable, offset, "FFFF", "FFFF", "02", "FF");
			// goToFIBTableBaseEntry(deviceId, tableId, Priority_Default_SeacacheTable_gotoFib, offset,   "FFFF", "FFFF", "00", "00", "0000", "0000");
			String ipv6Defult1 = "2400dd01103700180192016800000253";
			String ipv6Defult2 = "2400dd01103700180192016800000254";
			outputAECacheTableBaseEntry(deviceId, tableId, Priority_Gateway_Default, offset, ipv6Defult1, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
			outputAECacheTableBaseEntry(deviceId, tableId, Priority_Gateway_Default, offset, ipv6Defult2, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
			//realize output ae entry
			Set<Interface> intfs = interfaceService.getInterfaces();
			log.info("[cache][activate]  111111111111111111");
			for (Interface intf : intfs) {
				if (intf.connectPoint().deviceId().equals(deviceId)) {
					List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
					log.info("[cache][activate]  222222222222222222222222");
					if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
						log.info("[cache][activate]  333333333333333333333");
						for (int i = 0; i < intfIpAddresses.size(); i++) {
							IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
							log.info("[cache][activate]  44444444444444444444");
							if (ipAddress.isIp6()) {
								log.info("[cache][activate]  5555555555555555555555");
								Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
								String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
			
								log.info("[cache][activate]  start sendEntry_outputAE entry......");
								outputAECacheTableBaseEntry(deviceId, tableId, Priority_Gateway_Output_AE, offset, ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
								log.info("IPv6 is {}",ipv6Dst);
							}
						}
					}
				}
				
			}
			
			//realize outm ae entry
			//CacheOperationTableBaseEntry(deviceId, tableId, Priority_Default_SeacacheTable_cacheOperation, offset,  "0000", "0000","04", "04",  "0100", "FF00");

			log.info("onSeadpTableAdded {} {} end", deviceId, tableId);
		}
    }

    private void onApplicationTableAdded(int tableId, DeviceId deviceId) {

		if ((tableId == ipv6ApplicationTableBaseId) || (tableId == ipv6ApplicationTableBaseId + 10)
				|| (tableId == ipv6ApplicationTableBaseId + 20)) {
			int offset = 0;
			if (tableId == ipv6ApplicationTableBaseId + 20) {
				offset = 8;
			} else if (tableId == ipv6ApplicationTableBaseId + 10) {
				offset = 4;
			}
			log.info("[cache][activate]  start outputAEbyPort_1 entry......");

			String ipv6Defult1 = "2400dd01103700180192016800000253";
			String ipv6Defult2 = "2400dd01103700180192016800000254";
			outputAEAPPTableBaseEntry(deviceId, tableId, Priority_Gateway_Default, offset, ipv6Defult1, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF", true);
			outputAEAPPTableBaseEntry(deviceId, tableId, Priority_Gateway_Default, offset, ipv6Defult2, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF", true);

			Set<Interface> intfs = interfaceService.getInterfaces();
			log.info("[cache][activate]  111111111111111111");
			for (Interface intf : intfs) {
				if (intf.connectPoint().deviceId().equals(deviceId)) {
					List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
					log.info("[cache][activate]  222222222222222222222222");
					if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
						log.info("[cache][activate]  333333333333333333333");
						for (int i = 0; i < intfIpAddresses.size(); i++) {
							IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
							log.info("[cache][activate]  44444444444444444444");
							if (ipAddress.isIp6()) {
								log.info("[cache][activate]  55555555555555555555555");
								Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
								String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
			
								log.info("[cache][activate]  start outputAEbyPort_2 entry......");
								// outputAEbyPortTableBaseEntry(deviceId, tableId, Priority_Default_AppSrvCache, offset, ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF", "274d", "FFFF", false);
								// outputAEbyPortTableBaseEntry(deviceId, tableId, Priority_Default_AppSrvCache, offset, ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF", "274e", "FFFF", false);
								// outputAEbyPortTableBaseEntry(deviceId, tableId, Priority_Default_AppSrvCache, offset, ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF", "274f", "FFFF", false);
								// outputAEbyPortTableBaseEntry(deviceId, tableId, Priority_Default_AppSrvCache, offset, ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF", "276a", "FFFF", false);
								
								//ae communication entry
								outputAEAPPTableBaseEntry(deviceId, tableId, Priority_Gateway_Output_AE, offset, ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF", true);
							}
						}
					}
				}
				
			}

			log.info("[cache][activate]  done outputAEbyPort_1 entry......");
		}
    }
    
    //if ip is changed, this function should be called
    private void onInterfaceAddedOrRemoved(Interface intf, boolean isAdded) {
		DeviceId deviceId = intf.connectPoint().deviceId();

		int ipv6SeadpTableId = ipv6SeadpTableBaseId;
		for (int d = 0; d < 3; d++) {

			int offset = 0;
			if (ipv6SeadpTableId == ipv6SeadpTableBaseId + 20) {
				offset = 8;
			} else if (ipv6SeadpTableId == ipv6SeadpTableBaseId + 10) {
				offset = 4;
			}

			List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
			if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
				for (int i = 0; i < intfIpAddresses.size(); i++) {
					IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
					if (ipAddress.isIp6()) {
						Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
						String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
						// TODO7:
						if (isAdded) {
							addIpv6SeadpTableBaseEntry(deviceId, ipv6SeadpTableId, Priority_Gateway_Output_AE, offset, ipv6Dst,  "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
						} else {
							removeIpv6SeadpTableBaseEntry(deviceId, ipv6SeadpTableId, Priority_Gateway_Output_AE, offset, ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
						}

					}
				}
			}

			ipv6SeadpTableId += 10;
		}

		int ipv6ApplicationTableId = ipv6ApplicationTableBaseId;
		for (int d = 0; d < 3; d++) {

			int offset = 0;
			if (ipv6ApplicationTableId == ipv6ApplicationTableBaseId + 20) {
				offset = 8;
			} else if (ipv6ApplicationTableId == ipv6ApplicationTableBaseId + 10) {
				offset = 4;
			}

			List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
			if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
				for (int i = 0; i < intfIpAddresses.size(); i++) {
					IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
					if (ipAddress.isIp6()) {
						Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
						String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
						if (isAdded) {
							// addIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Default_Output_AE, offset, "274d", "FFFF", ipv6Dst,  "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
							// addIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Default_Output_AE, offset, "274e", "FFFF", ipv6Dst,  "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
							// addIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Default_Output_AE, offset, "274f", "FFFF", ipv6Dst,  "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
							// addIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Default_Output_AE, offset, "276a", "FFFF", ipv6Dst,  "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
							addIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Gateway_Output_AE, offset, ipv6Dst,  "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
						} else {
							// removeIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Default_Output_AE, offset, "274d", "FFFF", ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
							// removeIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Default_Output_AE, offset, "274e", "FFFF", ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
							// removeIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Default_Output_AE, offset, "274f", "FFFF", ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
							// removeIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Default_Output_AE, offset, "276a", "FFFF", ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
							removeIpv6ApplicationTableBaseEntry(deviceId, ipv6ApplicationTableId,Priority_Gateway_Output_AE, offset,ipv6Dst, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
						}

					}
				}
			}

			ipv6ApplicationTableId += 10;
		}

	}
    
    private void addIpv6ApplicationTableBaseEntry(DeviceId deviceId,int tableId,int priority,int offset,  String ipv6Dst, String ipv6DstMask){
		log.info("addIpv6ApplicationTableBaseEntry {} {} {} {} {} begin",deviceId,tableId,priority,offset,ipv6Dst);
		
		//instruction block
        FlowRule blockFlowRule = buildoutputAEInstructionBlock(deviceId);
		
		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		selector.addOFMatchX("INPORT",FieldId.INPORT, (0*8), (2*8), "0000", "0000");
        
		selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), "000000000000", "000000000000");
                
        selector.addOFMatchX("NEXT_HEADER",FieldId.PACKET, (offset*8+20*8), (1*8), "00", "00");

		selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (offset*8+38*8), (16*8), ipv6Dst, ipv6DstMask);
         
        selector.addOFMatchX("SRC_PORT",FieldId.PACKET, (offset*8+54*8), (2*8), "0000", "0000");
        
        selector.addOFMatchX("DST_PORT",FieldId.PACKET, (offset*8+56*8), (2*8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockFlowRule.id().value());
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);
        
        FlowRule flowRule = new PofFlowRuleBuilder()
        		.fromApp(appId)
        		.forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);
        
        log.debug("{} addIpv6ApplicationTableBaseEntry {} end",deviceId,flowRule);
	}
	
	private void addIpv6SeadpTableBaseEntry(DeviceId deviceId,int tableId,int priority,int offset, String ipv6Dst, String ipv6DstMask){
		log.info("addIpv6SeadpTableBaseEntry {} {} {} {} {} begin",deviceId,tableId,priority,offset, ipv6Dst);
		
		//instruction block
        FlowRule blockFlowRule = buildoutputAEInstructionBlock(deviceId);
		
		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("IN_PORT",(short)0, (short)0, (short)16, "0000", "0000");
        selector.addOFMatchX("IPV6_DST",(short)1, (short)(offset*8+38*8), (short)(16*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("ID_Next_Header",(short)1, (short)(offset*8+54*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("SRC_EID_LAST_BYTE",(short)1, (short)(offset*8+77*8), (short)(1*8), "00", "00");
        if(DEFAULT_TABLE_SIZE160 == 1)
        {
            selector.addOFMatchX("DST_EID",(short)1, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

        }
        else{
            selector.addOFMatchX("DST_EID_HIGH",(short)1, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
            selector.addOFMatchX("DST_EID_LOW",(short)1, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
        }
        selector.addOFMatchX("SEADP_TYPE",(short)1, (short)(offset*8+seadptype_offset), (short)8, "00", "00");
        selector.addOFMatchX("OPTION",(short)1, (short)(offset*8+seacacheflag_offset), (short)(2*8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockFlowRule.id().value());
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);
        
        FlowRule flowRule = new PofFlowRuleBuilder()
        		.fromApp(appId)
        		.forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);
        
        log.debug("{} addIpv6ApplicationTableBaseEntry {} end",deviceId,flowRule);
	}
	
	
	private void removeIpv6ApplicationTableBaseEntry(DeviceId deviceId,int tableId,int priority,int offset, String ipv6Dst, String ipv6DstMask){
		log.info("removeIpv6ApplicationTableBaseEntry {} {} {} {} {} begin",deviceId,tableId,priority,offset,ipv6Dst);

		//instruction block
        FlowRule blockFlowRule = buildoutputAEInstructionBlock(deviceId);
		
		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		selector.addOFMatchX("INPORT",FieldId.INPORT, (0*8), (2*8), "0000", "0000");
        
		selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), "000000000000", "000000000000");
                
		selector.addOFMatchX("NEXT_HEADER",FieldId.PACKET, (offset*8+20*8), (1*8), "00", "00");

		selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (offset*8+38*8), (16*8), ipv6Dst, ipv6DstMask);
         
        selector.addOFMatchX("SRC_PORT",FieldId.PACKET, (offset*8+54*8), (2*8), "0000", "0000");
        
        selector.addOFMatchX("DST_PORT",FieldId.PACKET, (offset*8+56*8), (2*8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockFlowRule.id().value());
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);
        
        FlowRule flowRule = new PofFlowRuleBuilder()
        		.fromApp(appId)
        		.forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        
        flowRuleService.removeFlowRules(flowRule);
        if(flowEntrySentCache.contains(flowRule)) {
        	flowEntrySentCache.remove(flowRule);
        }
        
        log.info("removeIpv6ApplicationTableBaseEntry {} end",deviceId);  
	}
	
	private void removeIpv6SeadpTableBaseEntry(DeviceId deviceId,int tableId,int priority,int offset, String ipv6Dst, String ipv6DstMask){
		log.info("removeIpv6ApplicationTableBaseEntry {} {} {} {} {} begin",deviceId,tableId,priority,offset, ipv6Dst);

		//instruction block
        FlowRule blockFlowRule = buildoutputAEInstructionBlock(deviceId);
		
		//construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		selector.addOFMatchX("IN_PORT",(short)0, (short)0, (short)16, "0000", "0000");
        selector.addOFMatchX("IPV6_DST",(short)1, (short)(offset*8+38*8), (short)(16*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("ID_Next_Header",(short)1, (short)(offset*8+54*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("SRC_EID_LAST_BYTE",(short)1, (short)(offset*8+77*8), (short)(1*8), "00", "00");
        if(DEFAULT_TABLE_SIZE160 == 1)
        {
            selector.addOFMatchX("DST_EID",(short)1, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

        }
        else{
            selector.addOFMatchX("DST_EID_HIGH",(short)1, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
            selector.addOFMatchX("DST_EID_LOW",(short)1, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
        }
        selector.addOFMatchX("SEADP_TYPE",(short)1, (short)(offset*8+seadptype_offset), (short)8, "00", "00");
        selector.addOFMatchX("OPTION",(short)1, (short)(offset*8+seacacheflag_offset), (short)(2*8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockFlowRule.id().value());
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);
        
        FlowRule flowRule = new PofFlowRuleBuilder()
        		.fromApp(appId)
        		.forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
        
        flowRuleService.removeFlowRules(flowRule);
        if(flowEntrySentCache.contains(flowRule)) {
        	flowEntrySentCache.remove(flowRule);
        }
        
        log.info("removeIpv6ApplicationTableBaseEntry {} end",deviceId);  
	}
    

    // private FlowRule buildwriteMetaDataInstructionBlock(DeviceId deviceId) {
 	// 	log.info("buildWriteMetaDataInstructionBlock({}) start",deviceId);

 	// 	TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    //  	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	    
    //  	short field_offset = 0;//write 256 byte metadata, field id =3
    //  	  for(int i=0;i<10;i++) {
    //  		  instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.GLOBAL_METADATA1,(short)field_offset,(short)(seadptype_offset + field_offset),(short)192)) ;
    //  		  field_offset+=192;
    //  	  }
    //  	 instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.GLOBAL_METADATA1,(short)field_offset,(short)(seadptype_offset + field_offset),(short)128));
     	
    //  	instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
    //  	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

 	// 	FlowRule blockFlowRule = new PofFlowRuleBuilder()
 	// 			.forDevice(deviceId)
 	// 			.withTreatment(trafficTreatmentBuilder.build())
 	// 			.build();

 	// 	log.info("buildWriteMetaDataInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 	// 	return blockFlowRule;
 	// }
    
    // private void setCacheStatsTableBaseEntry(DeviceId deviceId, int tableId, int priority, int offset, String inPort, String inPortMask, 
	// 		String seanetType, String seanetTypeMask) {
	// 	log.info("setCacheStatsTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
    //     OFMatchXSelector selector = new OFMatchXSelector();
    //     selector.addOFMatchX("IN_PORT",(short)0, (short)0, (short)16, inPort, inPortMask);
    //     selector.addOFMatchX("IPV6_DST",(short)1, (short)(offset*8+38*8), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
    //     selector.addOFMatchX("ID_Next_Header",(short)1, (short)(offset*8+54*8), (short)(1*8), seanetType, seanetTypeMask);
    //     selector.addOFMatchX("SRC_EID_LAST_BYTE",(short)1, (short)(offset*8+77*8), (short)(1*8), "00", "00");
    //     if(DEFAULT_TABLE_SIZE160 == 1)
    //     {
    //         selector.addOFMatchX("DST_EID",(short)1, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

    //     }
    //     else{
    //         selector.addOFMatchX("DST_EID_HIGH",(short)1, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
    //         selector.addOFMatchX("DST_EID_LOW",(short)1, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
    //     }
    //     selector.addOFMatchX("SEADP_TYPE",(short)1, (short)(offset*8+seadptype_offset), (short)8, "00", "00");
    //     selector.addOFMatchX("OPTION",(short)1, (short)(offset*8+seacacheflag_offset), (short)(2*8), "0000", "0000");

    //     TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
    //     trafficSelectorBuilder.extension(selector,deviceId);

    //     TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
    //     FlowModTreatment flowModTreatment = new FlowModTreatment(buildwriteMetaDataInstructionBlock(deviceId).id().value());
    //     trafficTreatmentBuilder.extension(flowModTreatment,deviceId);

    //     FlowRule flowRule = new PofFlowRuleBuilder()
    //             .fromApp(appId)
    //             .forDevice(deviceId)
    //             .forTable(tableId)               
    //             .withTreatment(trafficTreatmentBuilder.build())
    //             .withSelector(trafficSelectorBuilder.build())
    //             .withPriority(priority)
    //             .makePermanent()
    //             .build();

    //     flowRuleService.applyFlowRules(flowRule);
    //     flowEntrySentCache.add(flowRule);

    //     log.info("+++++++++++++setCacheStatsTableBaseEntry {} end cookie is 201", deviceId);

    // }
    
    // private FlowRule buildgoToFIBInstructionBlock(DeviceId deviceId,int tableId) {
    // 	log.info("buildgoToFIBInstructionBlock({}, tableid = {}) start",deviceId, tableId);
    	
	// 	int fibTableId=forwardTableId_for_Ipv6;
	// 	if(tableId==SeacacheTableID_for_Vlan){
	// 		fibTableId=forwardTableId_for_Vlan;
	// 	}else if(tableId==SeacacheTableID_for_Qinq){
	// 		fibTableId=forwardTableId_for_Qinq;
	// 	}

 	// 	TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    //  	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	
    //     instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId)) ;
    //  	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

 	// 	FlowRule blockFlowRule = new PofFlowRuleBuilder()
 	// 			.forDevice(deviceId)
 	// 			.withTreatment(trafficTreatmentBuilder.build())
 	// 			.build();

 	// 	log.info("buildgoToFIBInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 	// 	return blockFlowRule;
    // }

    // private void goToFIBTableBaseEntry(DeviceId deviceId, int tableId, int priority,int offset, String inPort, String inPortMask, 
	// 		String seadpType, String seadpTypeMask, String seadpCacheType, String seadpCacheTypeMask) {

	// 	log.info("goToFIBTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
    // 	OFMatchXSelector selector = new OFMatchXSelector();
    //     selector.addOFMatchX("IN_PORT",(short)0, (short)0, (short)16, inPort, inPortMask);
    //     selector.addOFMatchX("IPV6_DST",(short)1, (short)(offset*8+38*8), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
    //     selector.addOFMatchX("ID_Next_Header",(short)1, (short)(offset*8+54*8), (short)(1*8), "00", "00");
    //     selector.addOFMatchX("SRC_EID_LAST_BYTE",(short)1, (short)(offset*8+77*8), (short)(1*8), "00", "00");
    //     if(DEFAULT_TABLE_SIZE160 == 1)
    //     {
    //         selector.addOFMatchX("DST_EID",(short)1, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

    //     }
    //     else{
    //         selector.addOFMatchX("DST_EID_HIGH",(short)1, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
    //         selector.addOFMatchX("DST_EID_LOW",(short)1, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
    //     }
    //     selector.addOFMatchX("SEADP_TYPE",(short)1, (short)(offset*8+seadptype_offset), (short)8, seadpType, seadpTypeMask);
    //     selector.addOFMatchX("OPTION",(short)1, (short)(offset*8+seacacheflag_offset), (short)(2*8), seadpCacheType, seadpCacheTypeMask);

    //     TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
    //     trafficSelectorBuilder.extension(selector,deviceId);

    //     TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
    //     FlowModTreatment flowModTreatment = new FlowModTreatment(buildgoToFIBInstructionBlock(deviceId,tableId).id().value());
    //     trafficTreatmentBuilder.extension(flowModTreatment,deviceId);

    //     FlowRule flowRule = new PofFlowRuleBuilder()
    //             .fromApp(appId)
    //             .forDevice(deviceId)
    //             .forTable(tableId)               
    //             .withTreatment(trafficTreatmentBuilder.build())
    //             .withSelector(trafficSelectorBuilder.build())
    //             .withPriority(priority)
    //             .makePermanent()
    //             .build();

    //     flowRuleService.applyFlowRules(flowRule);
    //     flowEntrySentCache.add(flowRule);

    //     log.info("+++++++++++++goToFibTableBaseEntry {} end cookie is 202", deviceId);
    // }

    // private FlowRule buildCacheOperationInstructionBlock(DeviceId deviceId,int tableId) {
    // 	log.info("buildCacheOperationInstructionBlock({}, tableid = {}) start",deviceId, tableId);  
    	
    // 	int fibTableId=forwardTableId_for_Ipv6;
	// 	if(tableId==SeacacheTableID_for_Vlan){
	// 		fibTableId=forwardTableId_for_Vlan;
	// 	}else if(tableId==SeacacheTableID_for_Qinq){
	// 		fibTableId=forwardTableId_for_Qinq;
	// 	}
    // 	//cache states
    //     OFMatch20 ofMatch20_1= new OFMatch20();
    //     ofMatch20_1.setFieldId((short) 3);
    //     ofMatch20_1.setFieldName("cache states");
    //     ofMatch20_1.setOffset((short) 16);
    //     ofMatch20_1.setLength((short) 8);

 	// 	TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    //  	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	
    //  	instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_1, 0));
    //  	instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAEM, 0, 0,0,0xffff));
    //  	instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId)) ;
    //  	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

 	// 	FlowRule blockFlowRule = new PofFlowRuleBuilder()
 	// 			.forDevice(deviceId)
 	// 			.withTreatment(trafficTreatmentBuilder.build())
 	// 			.build();

 	// 	log.info("buildCacheOperationInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 	// 	return blockFlowRule;
    // }
    
    // private void CacheOperationTableBaseEntry(DeviceId deviceId, int tableId, int priority, int offset,String inPort, String inPortMask, 
	// 		String seadpType, String seadpTypeMask, String seadpCacheType, String seadpCacheTypeMask) {
	// 	log.info("CacheOperationTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
    	
    // 	OFMatchXSelector selector = new OFMatchXSelector();
    //     selector.addOFMatchX("IN_PORT",(short)0, (short)0, (short)16, inPort, inPortMask);
    //     selector.addOFMatchX("IPV6_DST",(short)1, (short)(offset*8+38*8), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
    //     selector.addOFMatchX("ID_Next_Header",(short)1, (short)(offset*8+54*8), (short)(1*8), "01", "FF");
    //     selector.addOFMatchX("SRC_EID_LAST_BYTE",(short)1, (short)(offset*8+77*8), (short)(1*8), "00", "00");
    //     if(DEFAULT_TABLE_SIZE160 == 1)
    //     {
    //         selector.addOFMatchX("DST_EID",(short)1, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

    //     }
    //     else{
    //         selector.addOFMatchX("DST_EID_HIGH",(short)1, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
    //         selector.addOFMatchX("DST_EID_LOW",(short)1, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
    //     }
    //     selector.addOFMatchX("SEADP_TYPE",(short)1, (short)(offset*8+seadptype_offset), (short)8, seadpType, seadpTypeMask);
    //     selector.addOFMatchX("OPTION",(short)1, (short)(offset*8+seacacheflag_offset), (short)(2*8), seadpCacheType, seadpCacheTypeMask);

    //     TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
    //     trafficSelectorBuilder.extension(selector,deviceId);

    //     TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
    //     FlowModTreatment flowModTreatment = new FlowModTreatment(buildCacheOperationInstructionBlock(deviceId,tableId).id().value());
    //     trafficTreatmentBuilder.extension(flowModTreatment,deviceId);

    //     FlowRule flowRule = new PofFlowRuleBuilder()
    //             .fromApp(appId)
    //             .forDevice(deviceId)
    //             .forTable(tableId)               
    //             .withTreatment(trafficTreatmentBuilder.build())
    //             .withSelector(trafficSelectorBuilder.build())
    //             .withPriority(priority)
    //             .makePermanent()
    //             .build();

    //     flowRuleService.applyFlowRules(flowRule);
    //     flowEntrySentCache.add(flowRule);

    //     log.info("+++++++++++++CacheOperationTableBaseEntry {} end cookie is 203", deviceId);
    // }
    
    private FlowRule buildoutputAEInstructionBlock(DeviceId deviceId) {
    	log.info("buildoutputAEInstructionBlock({}) start",deviceId);  
    	
    	TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
     	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, 0, 0, 0xffff));
     	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);
     	
    	
    	FlowRule blockFlowRule = new PofFlowRuleBuilder()
 				.forDevice(deviceId)
 				.withTreatment(trafficTreatmentBuilder.build())
 				.build();
    	log.info("buildoutputAEInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 		return blockFlowRule;
    }

    private void outputAECacheTableBaseEntry(DeviceId deviceId, int tableId, int priority,int offset,  String ipv6Dst, String ipv6DstMask) {
		log.info("outputAECacheTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
		
		OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",(short)0, (short)0, (short)16, "0000", "0000");
        selector.addOFMatchX("IPV6_DST",(short)1, (short)(offset*8+38*8), (short)(16*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("ID_Next_Header",(short)1, (short)(offset*8+54*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("SRC_EID_LAST_BYTE",(short)1, (short)(offset*8+77*8), (short)(1*8), "00", "00");
        if(DEFAULT_TABLE_SIZE160 == 1)
        {
            selector.addOFMatchX("DST_EID",(short)1, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

        }
        else{
            selector.addOFMatchX("DST_EID_HIGH",(short)1, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
            selector.addOFMatchX("DST_EID_LOW",(short)1, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
        }
        selector.addOFMatchX("SEADP_TYPE",(short)1, (short)(offset*8+seadptype_offset), (short)8, "00", "00");
        selector.addOFMatchX("OPTION",(short)1, (short)(offset*8+seacacheflag_offset), (short)(2*8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildoutputAEInstructionBlock(deviceId).id().value());
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);

        log.info("+++++++++++++outputAECacheTableBaseEntry {} end cookie is 205", deviceId);
    	
	}
	
    
    private void outputAEAPPTableBaseEntry(DeviceId deviceId, int tableId, int priority,int offset, String ipv6Dst, String ipv6DstMask, boolean storeInCache) {
    	log.info("outputAEAPPTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
    	
    	OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",(short)0, (short)0, (short)16, "0000", "0000");
        selector.addOFMatchX("ETH_DST",(short)1, (short)0, (short)48, "000000000000", "000000000000");
        selector.addOFMatchX("ID_Next_Header",(short)1, (short)(160 + offset*8), (short)8, "00", "00");
        selector.addOFMatchX("IPV6_DST",(short)1, (short)(38*8 + offset*8), (short)(16*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("UDP_SRC_PORT",(short)1, (short)(54*8 + offset*8), (short)(2*8), "0000", "0000");
        selector.addOFMatchX("UDP_DST_PORT",(short)1, (short)(56*8 + offset*8), (short)(2*8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildoutputAEInstructionBlock(deviceId).id().value());
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);

		if(storeInCache){
        	flowEntrySentCache.add(flowRule);
		}
        log.info("+++++++++++++outputAEAPPTableBaseEntry {} end cookie is 204", deviceId);
    	
    }
        

    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
        	DeviceId deviceId = event.subject().id();

            switch (event.type()) {
	        case DEVICE_AVAILABILITY_CHANGED:
	       {
	    	   if(!deviceService.isAvailable(deviceId)) {
				   //removeOldFlowRules(deviceId);
				   flowEntrySentCache.remove(deviceId);
		    	   instructionBlockSentCache.remove(deviceId); 
		    	   tableSentCache.remove(deviceId); 
		    	   
		    	   instructionBlockInstalledCache.remove(deviceId); 
		    	   tableInstalledCache.remove(deviceId); 
		    	   log.info("Cache DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
	    	   }
	        }
	          break;

            default:
               break;
            }
        }
    }


    private class InternalMastershipListener implements MastershipListener {
        @Override
        public void event(MastershipEvent event) {
        	DeviceId deviceId = event.subject();
        	log.info("seanet111 Cache MastershipEvent : event.subject()={}, event.type()={}.",event.subject(),event.type());

            switch (event.type()) {
                case MASTER_CHANGED:
                {
                	NodeId master = mastershipService.getMasterFor(deviceId);
                	log.info("seanet111 Cache local={},   master={},   Objects.equals(local, master)={},    tableSentCache.size({})={}", local,master,Objects.equals(local, master),deviceId,tableSentCache.size(deviceId));
                	if(deviceId.toString().startsWith("pof")) {
                		log.info("seanet111 Cache local={},   master={},   Objects.equals(local, master)={},    tableSentCache.size({})={}", local,master,Objects.equals(local, master),deviceId,tableSentCache.size(deviceId));
                		if(Objects.equals(local, master) && (tableSentCache.size(deviceId)==0)) {
							//TODO5: confirm whether to delete and reset entries and blocks...
							buildTable(deviceId);
							if(allCacheTablesInstalled(deviceId)) {
								//所有cache App需要的Table已建立，则下发指令块
								executor.execute(() -> {
									
									//所有Fib App需要的Table已建立，则下发指令块
									addInstructionBlockForGatewayApp(deviceId);							
								});
								
							}
							// executor.execute(() -> {
							// buildTable(deviceId);
                        	// log.info("seanet111 Cache deviceId={}, Cache app, do buildTable etc.",deviceId);
							// //所有cache App需要的Table已建立，则下发指令块
							// 	addInstructionBlockForGatewayApp(deviceId);								
							// });
							
							// addInstructionBlockForCacheApp(SeacacheTableID_for_Ipv6, deviceId);
							// addInstructionBlockForCacheApp(SeacacheTableID_for_Vlan, deviceId);
							// addInstructionBlockForCacheApp(SeacacheTableID_for_Qinq, deviceId);

                		}
                	}
                	
                    log.info("seanet111 Cache Processed mastership event {} on {}", event.type(), event.subject());
                }
                    break;
                default:
                    break;
            }
        }
    }

    private class InternalInterfaceListener implements InterfaceListener {
        @Override
        public void event(InterfaceEvent event) {
        	DeviceId deviceId = event.subject().connectPoint().deviceId();
        	boolean state = allCacheInstructionBlocksInstalled(deviceId);
        	
        	log.info("InterfaceEvent : deviceId={}, event.type()={}, state={}.",deviceId,event.type(),state);

        	if(!state) {
        		log.info("InternalInterfaceListener : state={}.",state);
        		return;
        	}
        	
        	switch (event.type()) {
            case INTERFACE_ADDED:
            {
				executor.execute(() -> {
					onInterfaceAddedOrRemoved(event.subject(),true);             
				});            	
            }
                break;
            case INTERFACE_UPDATED:
            {
            	Interface oldIntf=event.prevSubject();
            	Interface newIntf=event.subject();
            	if(!newIntf.mac().equals(oldIntf.mac())){//TODO6:should we ignore the change of mac...
					executor.execute(() -> {
						onInterfaceAddedOrRemoved(oldIntf,false);  
            			onInterfaceAddedOrRemoved(newIntf,true);         
					});  
            	}
            	log.info("INTERFACE_UPDATED");
            }
                break;
            case INTERFACE_REMOVED:
            {
				executor.execute(() -> {
					onInterfaceAddedOrRemoved(event.subject(),false);            
				});    
            	log.info("INTERFACE_REMOVED");
            }
                break;
            default:
                break;
            }
        }
    }


    private class InternalFlowRuleListener implements FlowRuleListener {
		@Override
		public void event(FlowRuleEvent event) {
			FlowRule rule = event.subject();
			DeviceId deviceId = rule.deviceId();
			
			log.info("cache InternalFlowRuleListener deviceId={}, FlowRuleEvent.type={}...",deviceId,event.type());
			switch (event.type()) {
			case RULE_ADD_REQUESTED:
			{
				if (deviceId.toString().startsWith("pof")) {
					NodeId master = mastershipService.getMasterFor(deviceId);
					
					if(Objects.equals(local, master)) {
						log.info("seanet666 cache +++++ RULE_ADD_REQUESTED InternalFlowRuleListener deviceId={}, rule.type()={}.",deviceId,rule.type());
						
						switch (rule.type()) {
						case FlowRuleType.TABLE_MOD:
						{
							if(tableSentCache.contains(rule)) {
								tableInstalledCache.add(rule);
								log.info("seanet666 cache allCacheTablesInstalled({})={}, instructionBlockSentCache.size(deviceId)={} For Cache App. rule.tableId()={}.",deviceId,allCacheTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId),rule.tableId());
								
								if(allCacheTablesInstalled(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
									//所有cache App需要的Table已建立，则下发指令块
									executor.execute(() -> {
										//所有Fib App需要的Table已建立，则下发指令块
										addInstructionBlockForGatewayApp(deviceId);							
									});
									
									// addInstructionBlockForCacheApp(SeacacheTableID_for_Ipv6, deviceId);
									// addInstructionBlockForCacheApp(SeacacheTableID_for_Vlan, deviceId);
									// addInstructionBlockForCacheApp(SeacacheTableID_for_Qinq, deviceId);
									log.info("seanet666 {} add InstructionBlock For Cache App. rule.tableId()={}.",deviceId,rule.tableId());
								}
								else{
									log.info("table wrong For Cache App. rule.tableId()={}.",deviceId,rule.tableId());
									log.info("allCacheTablesInstalled is {}", allCacheTablesInstalled(deviceId));
									log.info("instructionBlockSentCache.size(deviceId) is {}", instructionBlockSentCache.size(deviceId));
								}
							}
						}
							break;
						case FlowRuleType.INSTRUCTION_BLOCK_MOD:
						{
							if(instructionBlockSentCache.contains(rule)) {
								instructionBlockInstalledCache.add(rule);
								
								log.info("allCacheInstructionBlocksInstalled({})={} For Cache App.",deviceId,allCacheInstructionBlocksInstalled(deviceId));

								//需要的cache指令块全部添加完毕，则下发表项
								if(allCacheInstructionBlocksInstalled(deviceId) && (flowEntrySentCache.size(deviceId)==0)) {
									executor.execute(() -> {
										//所有Fib App需要的Table已建立，则下发指令块
										onCacheTableAddedByDevice(deviceId);
										onApplicationTableAddedByDevice(deviceId);							
									});
									
									
									//interface
				                	/*Set<Interface> intfs = interfaceService.getInterfaces();
				                	if(intfs != null) {
				                		for (Interface intf : intfs) {
					    					if ((intf!=null) && (intf.connectPoint().deviceId().equals(deviceId))) {
					    						onInterfaceAddedOrRemoved(intf,true); 
					    					}
					    				}
				                	}*/

									log.info("{} add flowentries For CacheApp.",deviceId);
								}
								else{
									log.info("flowEntrySentCache.size = {} ",flowEntrySentCache.size(deviceId));
								}
							}
							else{
								log.info("instructionBlockSentCache.contains(rule) is {}", instructionBlockSentCache.contains(rule));
							}
						}
							break;	
						default:
							break;
						}
					}
				}

			}
			    break;
	
			default:
				break;
			}
        }    
    }
	
	private boolean allGWTablesStored(DeviceId deviceId) {
		log.info("allGWTablesStored, tableSentCache.size({})={}.",deviceId,tableSentCache.size(deviceId));
	//		tableSentCache.size(deviceId) == 12
		
		boolean tableStored = false;
		int count = 0;
		
		try {
			if(tableSentCache.size(deviceId) == 0) {
				log.info("getGWTableStoreByDeviceId({}).isEmpty()!",deviceId);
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

    private boolean allCacheTablesInstalled(DeviceId deviceId) {
		log.info("allCacheTablesInstalled, tableInstalledCache.size({})={}.",deviceId,tableInstalledCache.size(deviceId));
        //getCacheTableStoreByDeviceId(deviceId).size() == 12
		
    	boolean tableInstalled = false;
    	
        if(tableSentCache.size(deviceId) == 0) {
			log.info("tableSentCache.size(deviceId) == 0!",deviceId);
			return false;
		}
    	tableInstalled = tableSentCache.contrains(tableInstalledCache, deviceId);
    	
    	return tableInstalled;
    }

    private boolean allCacheInstructionBlocksInstalled(DeviceId deviceId) {
		log.info("allCacheInstructionBlocksInstalled, instructionBlockInstalledCache.size({})={}.",deviceId,instructionBlockInstalledCache.size(deviceId));
		//getCacheInstructionBlockByDeviceId(deviceId).size() == 16
    	
    	boolean instructionBlockInstalled = false;
    	
    	if(instructionBlockSentCache.size(deviceId) == 0) {
			log.info("instructionBlockSentCache.size(deviceId) == 0!",deviceId);
			return false;
		}
    	instructionBlockInstalled = instructionBlockSentCache.contrains(instructionBlockInstalledCache, deviceId);

    	return instructionBlockInstalled;
    }

    /*
	 * Currently there is only the operation of creating a table without deleting
	 * it.The InternalFlowTableListener does not work when the application is
	 * updated. !!Need onCacheTableAdded!!
	 */
	private void onCacheTableAddedByDevice(DeviceId deviceId) {
		log.info("onCacheTableAddedByDevice!!!!!!",deviceId);
		try {
            
            onSeadpTableAdded(SeacacheTableID_for_Vlan, deviceId);
			onSeadpTableAdded(SeacacheTableID_for_Qinq, deviceId);
			onSeadpTableAdded(SeacacheTableID_for_Ipv6, deviceId);

		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
    }
    
    private void onApplicationTableAddedByDevice(DeviceId deviceId) {
		log.info("{} add onApplicationTableAddedByDevice For CacheApp.",deviceId);
		try {
			onApplicationTableAdded(SeaApplicationTableID_for_Ipv6, deviceId);
			onApplicationTableAdded(SeaApplicationTableID_for_Vlan, deviceId);
			onApplicationTableAdded(SeaApplicationTableID_for_Qinq, deviceId);

		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
    }
    
    private void removeOldFlowRules(DeviceId deviceId, int tableId) {
		int before = flowEntrySentCache.size(deviceId);
        Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);
		int after = flowEntrySentCache.size(deviceId);
		int RemoveSet = entryRemoveSet.size();
		log.info("[cache remove flag] flowEntrySentCache.size_before is {},  flowEntrySentCache.size_after is {}, RemoveSet.size is {}!",before,after,RemoveSet);
        if((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
               for(FlowRule flowRule : entryRemoveSet) {
                   //if(flowRule.tableId() == tableId) 
				   {
                    	flowRuleService.removeFlowRules(flowRule);
						//flowEntrySentCache.remove(flowRule);
                    	log.info("cache warming!!! before rebuild the Table{}, {} removeFlowRules {}!",tableId,deviceId,flowRule);
                   }
               }
           }   
   }

   private void removeOldFlowRules(DeviceId deviceId) {

    try {

        removeOldFlowRules(deviceId, SeacacheTableID_for_Ipv6);
        //removeOldFlowRules(deviceId, SeacacheTableID_for_Qinq);
		//removeOldFlowRules(deviceId, SeacacheTableID_for_Vlan);
		//removeOldFlowRules(deviceId, forwardTableId_for_Ipv6);
        //removeOldFlowRules(deviceId, forwardTableId_for_Qinq);
        //removeOldFlowRules(deviceId, forwardTableId_for_Vlan);

    } catch (Exception e) {
        log.error(e.getMessage(), e);
    }
}

	


}