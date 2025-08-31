package nnnmc.seanet.cache;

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
public class CacheApp {	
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
    
	protected int ipv6SeadpTableBaseId = 25;
	protected int udpTableId = 11;
	// protected int ipv6ApplicationTableBaseId = 8;
	
	private FlowRuleCache tableSentCache=new FlowRuleCache();
	private FlowRuleCache tableInstalledCache=new FlowRuleCache();
	private FlowRuleCache instructionBlockSentCache=new FlowRuleCache();
	private FlowRuleCache instructionBlockInstalledCache=new FlowRuleCache();
	
	private FlowRuleCache flowEntrySentCache=new FlowRuleCache();
	
    private static final int Priority_Default_SeacacheTable = 4000;
	private static final int Priority_Default_SeacacheTable_gotoFib = 2000;
	private static final int Priority_Default_Output_AE = 1750;
	private static final int Priority_Default_SeacacheTable_cacheOperation = 1500;
	private static final int Priority_Default_AppSrvCache = 4100;
	private static final int Priority_Default_AppSrvCache_TCP = 4150;

	private static final int Priority_Default_Request_To_AE = 1750;
	private static final int Priority_Default_Request_Hop_Plus = 2000;
	private static final int Priority_Default_Data_Hop_Reduce = 1500;
	private static final int Priority_Default_Data_To_AEM = 4000;

	private static final int SeacacheTableID_for_Ipv6 = 25;
    private int oFibTableId = 45;
    
	private static final int forwardTableId_for_Ipv6 = 45;  
	private static final boolean INSTALL_FORCE = false;
	protected boolean installForce = INSTALL_FORCE;
	private static final short eid_len128 = 128;
	private static final short eid_len160 = 160;
	private static final short dsteid_offset = 464+eid_len160;
	private static final short seadptype_offset = dsteid_offset+eid_len160;
	private static final short DEFAULT_TABLE_SIZE160 = 1;
	private static final short seacacheflag_offset = 800;

    int num=1000;
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        //ipv6SeadpTableBaseId=Tools.getIntegerProperty(properties, "ipv6TableBaseId", IPV6_DEFAULT_TABLE_BASE_ID);
        
        //ipv6ApplicationTableBaseId=Tools.getIntegerProperty(properties, "ipv6ApplicationTableBaseId", IPV6_APPLICATION_TABLE_BASE_ID);
    } 	
    
	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.cache");

		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/cache", "build-%d", log));
        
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
		
		//Send flow tables to the switches that have been connected		
        for (Device device : deviceService.getAvailableDevices()) {
        	if(device.id().toString().startsWith("pof")) {
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);

                if (Objects.equals(local, master)) { 
                	buildTable(deviceId);
					log.info("cache deviceId={}.",deviceId);
					if(allCacheTablesStored(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
                		//所有Gateway App需要的Table已建立，则下发指令块
						executor.execute(() -> {
							initializationInstructionBlock();							
						});
                	} 
                }
        	}
		} 
		
		//initializationInstructionBlock();

        log.info("cache activate");
	}
	
	@Deactivate
	public void deactivate(ComponentContext context) {	
		//Before stopping the application, we first need to delete the entry delivered by the application on the switch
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
		log.info("cache deactivate");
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

    private void addInstructionBlockForCacheApp(int tableId, DeviceId deviceId) {
    	log.info("addInstructionBlockForCacheApp deviceid = {}, tableid =  {} start",deviceId, tableId);
    	
    	{
    		FlowRule blockFlowRule =  buildgoToFIBInstructionBlock(deviceId,tableId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
    	}
    	
    	{
    		FlowRule blockFlowRule =  buildCacheOperationInstructionBlock(deviceId,tableId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
    	}

		{
    		FlowRule blockFlowRule =  buildCacheHopPlusInstructionBlock(deviceId,tableId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
    	}

		{
    		FlowRule blockFlowRule =  buildCacheHopReduceInstructionBlock(deviceId,tableId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
    	}

    }
    
    private void addInstruction2BlockForCacheApp(DeviceId deviceId) {
    	log.info("addInstruction2BlockForCacheApp {} start",deviceId);
    	{
    		FlowRule blockFlowRule =  buildwriteMetaDataInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
    	}
    	
    	{
    		FlowRule blockFlowRule =  buildoutputAEInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
    	}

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
					addInstructionBlockForCacheApp(SeacacheTableID_for_Ipv6, deviceId);
					addInstruction2BlockForCacheApp(deviceId);
            	}
            }    

        }  
		log.info("[cache][initialization]  getAvailableDevices, start default instruction blocks end");

	}



	private void buildTable(DeviceId deviceId){
    	log.info("{} Cache buildTable begin",deviceId);
    	    	
        //seadp table 
    	{
    		FlowRule table25 = buildIpv6SeadpTable(deviceId,ipv6SeadpTableBaseId,0);//ipv6
    		tableSentCache.add(table25);
        	
        	log.info("buildIpv6SeadpTable {} end",deviceId);
    	}

		{
            FlowRule table11 = buildUDPTable(deviceId,udpTableId);
            // flowRuleService.applyFlowRules(table11);
            tableSentCache.add(table11);
			log.info("buildUDPTable {} end",deviceId);
        }
    	   	
        //ipv6 application table
    	// {
    	// 	FlowRule table8 = buildIpv6ApplicationTable(deviceId,ipv6ApplicationTableBaseId,0);
    	// 	tableSentCache.add(table8);
        	
        // 	FlowRule table18 = buildIpv6ApplicationTable(deviceId,ipv6ApplicationTableBaseId+10,4);
        // 	tableSentCache.add(table18);
        	
        // 	FlowRule table28 = buildIpv6ApplicationTable(deviceId,ipv6ApplicationTableBaseId+20,8);
        // 	tableSentCache.add(table28);
        //     log.info("buildIpv6ApplicationTable {} end",deviceId);
    	// }   	

        log.info("{} Cache buildTable end",deviceId);
	}

	private FlowRule buildIpv6SeadpTable(DeviceId deviceId,int tableId,int offset){
    	log.info("buildIpv6SeadpTable {} {} {} begin",deviceId,tableId,offset);
		
		OFMatch20Selector selector = new OFMatch20Selector();
	
        // selector.addOFMatchX("DST_ID_TYPE",FieldId.PACKET, (short)(offset*8+42*8), (short)(1*8), "10", "F0");
        // selector.addOFMatchX("INP_Internet",FieldId.PACKET, (short)(offset*8+45*8), (short)(1*8), "80", "80");
        // selector.addOFMatchX("IrA_Flag",FieldId.PACKET, (short)(offset*8+46*8), (short)(1*8), "00", "00");

        // selector.addOFMatchX("SRC_ID_TYPE",FieldId.PACKET, (short)(offset*8+42*8), (short)(1*8), "00", "00");
		// selector.addOFMatchX("Immediate_Readdress_Param3",FieldId.PACKET, (short)(offset*8+48*8), (short)(1*8), "00", "00");

		selector.addOFMatch20(FieldId.PACKET, offset*8+42*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+45*8, 1*8);
		//selector.addOFMatch20(FieldId.PACKET, offset*8+78*8, 20*8);
		//selector.addOFMatch20(FieldId.PACKET, offset*8+94*8, 4*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+46*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+48*8, 1*8);


		// selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
		// selector.addOFMatch20(FieldId.PACKET_METADATA, 0*8, 1*8);
		// selector.addOFMatch20(FieldId.PACKET, offset*8+40*8, 1*8);
		// selector.addOFMatch20(FieldId.PACKET, offset*8+63*8, 1*8);
		// //selector.addOFMatch20(FieldId.PACKET, offset*8+78*8, 20*8);
		// //selector.addOFMatch20(FieldId.PACKET, offset*8+94*8, 4*8);
		// selector.addOFMatch20(FieldId.PACKET, offset*8+84*8, 1*8);
		// selector.addOFMatch20(FieldId.PACKET, offset*8+86*8, 2*8);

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

	private FlowRule buildUDPTable(DeviceId deviceId,int tableId){
        log.debug("buildUDPTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 2*8, 2*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,tableSize,0,"UDPTable"+tableId),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();

        return flowRule;
    }

    private void onSeadpTableAdded(int tableId, DeviceId deviceId) {

		if (tableId == ipv6SeadpTableBaseId) {
			log.info("onSeadpTableAdded {} {} begin", deviceId, tableId);

			int offset = 0;

			//add set metadata entrie and goto fib entry for seadp table
			// setCacheStatsTableBaseEntry(deviceId, tableId, Priority_Default_SeacacheTable, offset, "FFFF", "FFFF", "02", "FF");
			// goToFIBTableBaseEntry(deviceId, tableId, Priority_Default_SeacacheTable_gotoFib, offset,   "FFFF", "FFFF", "00", "00", "0000", "0000");

			// outputAETableBaseEntry(deviceId, tableId, Priority_Default_Output_AE, offset, "11", "FF");
			
			// //realize outm ae entry
			// CacheOperationTableBaseEntry(deviceId, tableId, Priority_Default_SeacacheTable_cacheOperation, offset,  "0000", "0000","04", "04",  "0100", "FF00");

			CacheReqToAeBaseEntry(deviceId, tableId, Priority_Default_Request_To_AE);
			CacheReqHopPlusBaseEntry(deviceId, tableId, Priority_Default_Request_Hop_Plus);
			CacheDataToAeBaseEntry(deviceId, tableId, Priority_Default_Data_To_AEM);/* 先判断缓存跳数是否为0 */
			CacheDataHopReduceBaseEntry(deviceId, tableId, Priority_Default_Data_Hop_Reduce);			
		}
    }

	private void onUDPTableAdded(int tableId, DeviceId deviceId) {

		if (tableId == udpTableId) {
			log.info("onUDPTableAdded {} {} begin", deviceId, tableId);
			// addUDPTableEntry(deviceId,BASE_PRIORITY,"274d",false);
			// addUDPTableEntry(deviceId,BASE_PRIORITY,"274e",false);
			// addUDPTableEntry(deviceId,BASE_PRIORITY,"274f",false);
			// addUDPTableEntry(deviceId,BASE_PRIORITY,"276a",false);
			
			addUDPTableEntry(deviceId,BASE_PRIORITY,"22b8",true);		
			addUDPTableEntry(deviceId,BASE_PRIORITY,"07e3",true);
	
		}
    }
    

    private FlowRule buildwriteMetaDataInstructionBlock(DeviceId deviceId) {
 		log.info("buildWriteMetaDataInstructionBlock({}) start",deviceId);

 		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
     	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	    
     	short field_offset = 0;//write 256 byte metadata, field id =3
     	  for(int i=0;i<10;i++) {
     		  instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.GLOBAL_METADATA1,(short)field_offset,(short)(seadptype_offset + field_offset),(short)192)) ;
     		  field_offset+=192;
     	  }
     	 instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.GLOBAL_METADATA1,(short)field_offset,(short)(seadptype_offset + field_offset),(short)128));
     	
     	instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
     	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

 		FlowRule blockFlowRule = new PofFlowRuleBuilder()
 				.forDevice(deviceId)
 				.withTreatment(trafficTreatmentBuilder.build())
 				.build();

 		log.info("buildWriteMetaDataInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 		return blockFlowRule;
 	}
    
    private void setCacheStatsTableBaseEntry(DeviceId deviceId, int tableId, int priority, int offset, String inPort, String inPortMask, 
			String seanetType, String seanetTypeMask) {
		log.info("setCacheStatsTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (short)0, (short)16, inPort, inPortMask);
        selector.addOFMatchX("LOCAL",FieldId.PACKET_METADATA, (short)(offset*8+0*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("ID_Next_Header",FieldId.PACKET, (short)(offset*8+40*8), (short)(1*8), seanetType, seanetTypeMask);
        selector.addOFMatchX("SRC_EID_LAST_BYTE",FieldId.PACKET, (short)(offset*8+63*8), (short)(1*8), "00", "00");
        // if(DEFAULT_TABLE_SIZE160 == 1)
        // {
        //     selector.addOFMatchX("DST_EID",FieldId.PACKET, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

        // }
        // else{
        //     selector.addOFMatchX("DST_EID_HIGH",FieldId.PACKET, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        //     selector.addOFMatchX("DST_EID_LOW",FieldId.PACKET, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
        // }
        selector.addOFMatchX("SEADP_TYPE",FieldId.PACKET, (short)(offset*8+84*8), (short)8, "00", "00");
        selector.addOFMatchX("OPTION",FieldId.PACKET, (short)(offset*8+86*8), (short)(2*8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildwriteMetaDataInstructionBlock(deviceId).id().value());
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

        log.info("+++++++++++++setCacheStatsTableBaseEntry {} end cookie is 201", deviceId);

    }
    
    private FlowRule buildgoToFIBInstructionBlock(DeviceId deviceId,int tableId) {
    	log.info("buildgoToFIBInstructionBlock({}, tableid = {}) start",deviceId, tableId);
    	
		int fibTableId=forwardTableId_for_Ipv6;

 		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
     	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId)) ;
     	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

 		FlowRule blockFlowRule = new PofFlowRuleBuilder()
 				.forDevice(deviceId)
 				.withTreatment(trafficTreatmentBuilder.build())
 				.build();

 		log.info("buildgoToFIBInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 		return blockFlowRule;
    }

    private void goToFIBTableBaseEntry(DeviceId deviceId, int tableId, int priority,int offset, String inPort, String inPortMask, 
			String seadpType, String seadpTypeMask, String seadpCacheType, String seadpCacheTypeMask) {

		log.info("goToFIBTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
    	OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (short)0, (short)16, inPort, inPortMask);
        selector.addOFMatchX("LOCAL",FieldId.PACKET_METADATA, (short)(offset*8+0*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("ID_Next_Header",FieldId.PACKET, (short)(offset*8+40*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("SRC_EID_LAST_BYTE",FieldId.PACKET, (short)(offset*8+63*8), (short)(1*8), "00", "00");
        // if(DEFAULT_TABLE_SIZE160 == 1)
        // {
        //     selector.addOFMatchX("DST_EID",FieldId.PACKET, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

        // }
        // else{
        //     selector.addOFMatchX("DST_EID_HIGH",FieldId.PACKET, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        //     selector.addOFMatchX("DST_EID_LOW",FieldId.PACKET, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
        // }
        selector.addOFMatchX("SEADP_TYPE",FieldId.PACKET, (short)(offset*8+84*8), (short)8, seadpType, seadpTypeMask);
        selector.addOFMatchX("OPTION",FieldId.PACKET, (short)(offset*8+86*8), (short)(2*8), seadpCacheType, seadpCacheTypeMask);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildgoToFIBInstructionBlock(deviceId,tableId).id().value());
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

        log.info("+++++++++++++goToFibTableBaseEntry {} end cookie is 202", deviceId);
    }
	/* INP set 1 Hop ++ */
    private FlowRule buildCacheHopPlusInstructionBlock(DeviceId deviceId,int tableId) {
    	log.info("buildCacheHopPlusInstructionBlock({}, tableid = {}) start",deviceId, tableId);  
    	
    	int fibTableId=forwardTableId_for_Ipv6;
		int multiroadTableID = 27;
    	//cache states
        // OFMatch20 ofMatch20_1= new OFMatch20();
        // ofMatch20_1.setFieldId((short) 3);
        // ofMatch20_1.setFieldName("cache states");
        // ofMatch20_1.setOffset((short) 16);
        // ofMatch20_1.setLength((short) 8);

 		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
     	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	
		/* INP_Internet set 1 */
		 OFMatch20 ofMatch20_INP = new OFMatch20(FieldId.PACKET, (short) (0*8 + 45*8), (short) (1*8));
		 instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_BITWISE_OR,ofMatch20_INP, 0x80));
		
		 /* hop ++ */
		 OFMatch20 ofMatch20_Hop = new OFMatch20(FieldId.PACKET, (short) (0*8 + 48*8), (short) (1*8));
		 instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD,ofMatch20_Hop, 0x10));
		 instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.PACKET_METADATA, 4*8, 92*8, 16*8));

		 instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (46*8), (1*8)),0x60));
		 instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(multiroadTableID));
     	instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId));
     	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

 		FlowRule blockFlowRule = new PofFlowRuleBuilder()
 				.forDevice(deviceId)
 				.withTreatment(trafficTreatmentBuilder.build())
 				.build();

 		log.info("buildCacheHopPlusInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 		return blockFlowRule;
    }

	/* hop--  */
	private FlowRule buildCacheHopReduceInstructionBlock(DeviceId deviceId,int tableId) {
    	log.info("buildCacheHopReduceInstructionBlock({}, tableid = {}) start",deviceId, tableId);  
    	
    	int fibTableId=forwardTableId_for_Ipv6;
		int multiroadTableID = 27;
    	//cache states
        // OFMatch20 ofMatch20_1= new OFMatch20();
        // ofMatch20_1.setFieldId((short) 3);
        // ofMatch20_1.setFieldName("cache states");
        // ofMatch20_1.setOffset((short) 16);
        // ofMatch20_1.setLength((short) 8);

 		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
     	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	
		
		 /* hop -- */
		 OFMatch20 ofMatch20_Hop = new OFMatch20(FieldId.PACKET, (short) (0*8 + 48*8), (short) (1*8));
		 instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT,ofMatch20_Hop, 0x10));
		 instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.PACKET_METADATA, 4*8, 92*8, 16*8));
		
		 instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (46*8), (1*8)),0x60));
		 instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(multiroadTableID));
     	instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId));
     	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

 		FlowRule blockFlowRule = new PofFlowRuleBuilder()
 				.forDevice(deviceId)
 				.withTreatment(trafficTreatmentBuilder.build())
 				.build();

 		log.info("buildCacheHopReduceInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 		return blockFlowRule;
    }


	/* to aem  Ira_flag set 0  */
    private FlowRule buildCacheOperationInstructionBlock(DeviceId deviceId,int tableId) {
    	log.info("buildCacheOperationInstructionBlock({}, tableid = {}) start",deviceId, tableId);  
    	
    	int fibTableId=forwardTableId_for_Ipv6;
		int multiroadTableID = 27;


 		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
     	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		/* to_aem */
     	instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, 0, 0,0,0xffff));


    		// instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		// /* Ira_flag set 0 */
		OFMatch20 ofMatch20_Ira = new OFMatch20(FieldId.PACKET, (short) (0*8 + 46*8), (short) (1*8));
		instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_BITWISE_ADD,ofMatch20_Ira, 0xDF));

		instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.PACKET_METADATA, 4*8, 92*8, 16*8));		
		// /* goto table */
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (46*8), (1*8)),0x40));
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(multiroadTableID));
     	instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId));
     	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

 		FlowRule blockFlowRule = new PofFlowRuleBuilder()
 				.forDevice(deviceId)
 				.withTreatment(trafficTreatmentBuilder.build())
 				.build();

 		log.info("buildCacheOperationInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 		return blockFlowRule;
    }
	
		/* 请求报文 转发 */
    private void CacheReqToAeBaseEntry(DeviceId deviceId, int tableId, int priority) {
		log.info("CacheReqToAeBaseEntry {} {} {} {} begin",deviceId,tableId,priority);
    	int offset = 0;
    	OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("ID_TYPE",FieldId.PACKET, (short)(offset*8+42*8), (short)(1*8), "10", "F0");
        selector.addOFMatchX("INP_Internet",FieldId.PACKET, (short)(offset*8+45*8), (short)(1*8), "80", "80");
        selector.addOFMatchX("IrA_Flag",FieldId.PACKET, (short)(offset*8+46*8), (short)(1*8), "00", "00");

        // selector.addOFMatchX("SRC_ID_TYPE",FieldId.PACKET, (short)(offset*8+42*8), (short)(1*8), "00", "00");
		selector.addOFMatchX("Immediate_Readdress_Param3",FieldId.PACKET, (short)(offset*8+48*8), (short)(1*8), "00", "00");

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

        log.info("+++++++++++++outputAETableBaseEntry {} end cookie is 205", deviceId);
	}

	/* 即可重寻址参数3的缓存跳数字段++ */
    private void CacheReqHopPlusBaseEntry(DeviceId deviceId, int tableId, int priority) {
		log.info("CacheReqHopPlusBaseEntry {} {} {} {} begin",deviceId,tableId,priority);
		int offset = 0;
    	OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("ID_TYPE",FieldId.PACKET, (short)(offset*8+42*8), (short)(1*8), "10", "F0");
        selector.addOFMatchX("INP_Internet",FieldId.PACKET, (short)(offset*8+45*8), (short)(1*8), "00", "80");
        selector.addOFMatchX("IrA_Flag",FieldId.PACKET, (short)(offset*8+46*8), (short)(1*8), "20", "20");
		selector.addOFMatchX("Immediate_Readdress_Param3",FieldId.PACKET, (short)(offset*8+48*8), (short)(1*8), "00", "00");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildCacheHopPlusInstructionBlock(deviceId,tableId).id().value());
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

        log.info("+++++++++++++CacheOperationTableBaseEntry {} end cookie is 203", deviceId);
	}

	/* Data to AE */
    private void CacheDataToAeBaseEntry(DeviceId deviceId, int tableId, int priority) {
		log.info("CacheDataToAeBaseEntry {} {} {} {} begin",deviceId,tableId,priority);
		int offset = 0;
    	OFMatchXSelector selector = new OFMatchXSelector();


        selector.addOFMatchX("ID_TYPE",FieldId.PACKET, (short)(offset*8+42*8), (short)(1*8), "01", "0F");
		selector.addOFMatchX("INP_Internet",FieldId.PACKET, (short)(offset*8+45*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("IrA_Flag",FieldId.PACKET, (short)(offset*8+46*8), (short)(1*8), "20", "20");
		selector.addOFMatchX("Immediate_Readdress_Param3",FieldId.PACKET, (short)(offset*8+48*8), (short)(1*8), "00", "F0");



        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildCacheOperationInstructionBlock(deviceId,tableId).id().value());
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

        log.info("+++++++++++++CacheDataToAeBaseEntry {} end cookie is 203", deviceId);
	}
	/* 即可重寻址参数3的缓存跳数字段-- */
    private void CacheDataHopReduceBaseEntry(DeviceId deviceId, int tableId, int priority) {
		log.info("CacheOperationTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority);
		int offset = 0;
    	OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("ID_TYPE",FieldId.PACKET, (short)(offset*8+42*8), (short)(1*8), "01", "0F");
        selector.addOFMatchX("INP_Internet",FieldId.PACKET, (short)(offset*8+45*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("IrA_Flag",FieldId.PACKET, (short)(offset*8+46*8), (short)(1*8), "20", "20");
		selector.addOFMatchX("Immediate_Readdress_Param3",FieldId.PACKET, (short)(offset*8+48*8), (short)(1*8), "00", "00");


        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildCacheHopReduceInstructionBlock(deviceId,tableId).id().value());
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

        log.info("+++++++++++++CacheOperationTableBaseEntry {} end cookie is 203", deviceId);
	}




    private void CacheOperationTableBaseEntry(DeviceId deviceId, int tableId, int priority, int offset,String inPort, String inPortMask, 
			String seadpType, String seadpTypeMask, String seadpCacheType, String seadpCacheTypeMask) {
		log.info("CacheOperationTableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
    	
    	OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (short)0, (short)16, inPort, inPortMask);
        selector.addOFMatchX("LOCAL",FieldId.PACKET_METADATA, (short)(offset*8+0*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("ID_Next_Header",FieldId.PACKET, (short)(offset*8+40*8), (short)(1*8), "01", "FF");
        selector.addOFMatchX("SRC_EID_LAST_BYTE",FieldId.PACKET, (short)(offset*8+63*8), (short)(1*8), "00", "00");






        // if(DEFAULT_TABLE_SIZE160 == 1)
        // {
        //     selector.addOFMatchX("DST_EID",FieldId.PACKET, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

        // }
        // else{
        //     selector.addOFMatchX("DST_EID_HIGH",FieldId.PACKET, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        //     selector.addOFMatchX("DST_EID_LOW",FieldId.PACKET, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
        // }
        selector.addOFMatchX("SEADP_TYPE",FieldId.PACKET, (short)(offset*8+84*8), (short)8, seadpType, seadpTypeMask);
        selector.addOFMatchX("OPTION",FieldId.PACKET, (short)(offset*8+86*8), (short)(2*8), seadpCacheType, seadpCacheTypeMask);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildCacheOperationInstructionBlock(deviceId,tableId).id().value());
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

        log.info("+++++++++++++CacheOperationTableBaseEntry {} end cookie is 203", deviceId);
    }
    
    private FlowRule buildoutputAEInstructionBlock(DeviceId deviceId) {
    	log.info("buildoutputAEInstructionBlock({}) start",deviceId);  

		// instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8))));


    	TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
     	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
     	instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, 0, 0, 0xffff));

     	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);
     	
    	
    	FlowRule blockFlowRule = new PofFlowRuleBuilder()
 				.forDevice(deviceId)
 				.withTreatment(trafficTreatmentBuilder.build())
 				.build();
    	log.info("buildoutputAEInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
 		return blockFlowRule;
    }

    private void outputAETableBaseEntry(DeviceId deviceId, int tableId, int priority,int offset,  String local, String localMask) {
		log.info("outputAETableBaseEntry {} {} {} {} begin",deviceId,tableId,priority,offset);
		
		OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (short)0, (short)16, "0000", "0000");
        selector.addOFMatchX("LOCAL",FieldId.PACKET_METADATA, (short)(offset*8+0*8), (short)(1*8), local, localMask);
        selector.addOFMatchX("ID_Next_Header",FieldId.PACKET, (short)(offset*8+40*8), (short)(1*8), "00", "00");
        selector.addOFMatchX("SRC_EID_LAST_BYTE",FieldId.PACKET, (short)(offset*8+63*8), (short)(1*8), "00", "00");
        // if(DEFAULT_TABLE_SIZE160 == 1)
        // {
        //     selector.addOFMatchX("DST_EID",FieldId.PACKET, (short)(offset*8+dsteid_offset), (short)(20*8), "0000000000000000000000000000000000000000", "0000000000000000000000000000000000000000");

        // }
        // else{
        //     selector.addOFMatchX("DST_EID_HIGH",FieldId.PACKET, (short)(offset*8+dsteid_offset), (short)(16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        //     selector.addOFMatchX("DST_EID_LOW",FieldId.PACKET, (short)(offset*8+dsteid_offset+eid_len128), (short)(4*8), "00000000", "00000000");
        // }
        selector.addOFMatchX("SEADP_TYPE",FieldId.PACKET, (short)(offset*8+84*8), (short)8, "00", "00");
        selector.addOFMatchX("OPTION",FieldId.PACKET, (short)(offset*8+86*8), (short)(2*8), "0000", "0000");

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

        log.info("+++++++++++++outputAETableBaseEntry {} end cookie is 205", deviceId);
    	
    }

	private void addUDPTableEntry(DeviceId deviceId,int priority,String dstPort, boolean remove){
        log.debug("{} addUDPTableEntry {} {} begin",deviceId,priority,dstPort);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("DST_PORT",FieldId.PACKET, (short)(2*8), (short)(2*8), dstPort, "FFFF");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildoutputAEInstructionBlock(deviceId).id().value());
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(udpTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
		if(remove){
			flowEntrySentCache.add(flowRule);
		}
        

        log.debug("{} addUDPTableEntry end",deviceId);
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
        	// log.info("seanet111 Cache MastershipEvent : event.subject()={}, event.type()={}.",event.subject(),event.type());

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
							executor.execute(() -> {
								log.info("seanet111 Cache deviceId={}, Cache app, do buildTable etc.",deviceId);
								//所有cache App需要的Table已建立，则下发指令块
									addInstruction2BlockForCacheApp(deviceId);
									addInstructionBlockForCacheApp(SeacacheTableID_for_Ipv6, deviceId);				
								});
							}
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
        	
        	// log.info("InterfaceEvent : deviceId={}, event.type()={}, state={}.",deviceId,event.type(),state);

        	if(!state) {
        		log.info("InternalInterfaceListener : state={}.",state);
        		return;
        	}
        	
        	switch (event.type()) {
            case INTERFACE_ADDED:
            {
				// executor.execute(() -> {
				// 	onInterfaceAddedOrRemoved(event.subject(),true);             
				// }); 
            	//onInterfaceAddedOrRemoved(event.subject(),true);            	
            }
                break;
            case INTERFACE_UPDATED:
            {
            	Interface oldIntf=event.prevSubject();
            	Interface newIntf=event.subject();
				if(!newIntf.mac().equals(oldIntf.mac())){//TODO6:should we ignore the change of mac...
					executor.execute(() -> {
						// onInterfaceAddedOrRemoved(oldIntf,false);  
            			// onInterfaceAddedOrRemoved(newIntf,true);         
					}); 
            		//onInterfaceAddedOrRemoved(oldIntf,false);  
            		//onInterfaceAddedOrRemoved(newIntf,true);   
            	}
            	log.info("INTERFACE_UPDATED");
            }
                break;
            case INTERFACE_REMOVED:
            {
				executor.execute(() -> {
					// onInterfaceAddedOrRemoved(event.subject(),false);            
				}); 
            	//onInterfaceAddedOrRemoved(event.subject(),false);    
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
			
			// log.info("cache InternalFlowRuleListener deviceId={}, FlowRuleEvent.type={}...",deviceId,event.type());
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
										addInstruction2BlockForCacheApp(deviceId);
										addInstructionBlockForCacheApp(SeacacheTableID_for_Ipv6, deviceId);					
									});
									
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
										onUDPleAddedByDevice(deviceId);
									
										// onApplicationTableAddedByDevice(deviceId);						
									});
									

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
    private boolean allCacheTablesStored(DeviceId deviceId) {
		log.info("allCacheTablesStored, tableSentCache.size({})={}.",deviceId,tableSentCache.size(deviceId));
	//		tableSentCache.size(deviceId) == 12
		
		boolean tableStored = false;
		int count = 0;
		
		try {
			if(tableSentCache.size(deviceId) == 0) {
				log.info("getCacheTableStoreByDeviceId({}).isEmpty()!",deviceId);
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
            
			onSeadpTableAdded(SeacacheTableID_for_Ipv6, deviceId);

		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
    }

	private void onUDPleAddedByDevice(DeviceId deviceId) {
		log.info("onUDPTableAddedByDevice!!!!!!",deviceId);
		try {
			onUDPTableAdded(udpTableId, deviceId);

		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
    }
	
    
    // private void onApplicationTableAddedByDevice(DeviceId deviceId) {
	// 	log.info("{} add onApplicationTableAddedByDevice For CacheApp.",deviceId);
	// 	try {
	// 		onApplicationTableAdded(SeaApplicationTableID_for_Ipv6, deviceId);
	// 		onApplicationTableAdded(SeaApplicationTableID_for_Vlan, deviceId);
	// 		onApplicationTableAdded(SeaApplicationTableID_for_Qinq, deviceId);

	// 	} catch (Exception e) {
	// 		log.error(e.getMessage(), e);
	// 	}
    // }
    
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
    } catch (Exception e) {
        log.error(e.getMessage(), e);
    }
}









}
