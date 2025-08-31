package nnnmc.seanet.mobility;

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
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.*;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleOperations;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.criteria.Criterion.Type;
import org.onosproject.net.Host;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.packet.*;
import org.onosproject.net.PortNumber;

import org.onlab.packet.Ethernet;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip4Prefix;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.Ip6Prefix;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpAddress.Version;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.UDP;
import org.onlab.util.Tools;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Dictionary;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

import nnnmc.seanet.controller.api.FibService;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibService;

/**
 * Skeletal ONOS application component.
 */
@Component(immediate = true, 
enabled = true,
property = {
        "num:Integer=1000",
    })

public class Mobility {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleStore store;

    protected ApplicationId appId; 
    
    private NodeId local;  

    private ExecutorService executor;
       
    private final InternalDeviceListener deviceListener = new InternalDeviceListener(); 

    private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();

    private FlowRuleCache flowEntrySentCache=new FlowRuleCache();

    private FlowRuleCache tableInstalledCache=new FlowRuleCache();

    private FlowRuleCache instructionBlockInstalledCache=new FlowRuleCache();

    private FlowRuleCache tableSentCache=new FlowRuleCache();

    private FlowRuleCache instructionBlockSentCache=new FlowRuleCache();

    private InternalFlowRuleListener flowRuleListener = new InternalFlowRuleListener();

    private InternalMastershipListener mastershipListener = new InternalMastershipListener();

    private final ForwardingProcessor processor = new ForwardingProcessor();
    

    public static final String MOBILITY_VERSION = "2.02";
     
 /*-----------------------------------------------------*/   

    private static final int FEFlowMetadata_SIZE = 32;
    private static final int SIZE_OF_NA = 16;
    private int tableSize = 1024*64;

    private String FLAG_SEANET_HEAD = "99";         /* SEANET-data */
    private String FLAG_SEANET_MOB_M1 = "03";       /* M1-notify-msg */

    private static final int DEFAULT_TABLE_SIZE160 = 1;

    private static final int MobTableID_for_Ipv6 = 2;
    private static final int MobTableID_for_Vlan = 12;
    private static final int MobTableID_for_Qinq = 22;

    private static final int AppServTableID_for_Ipv6 = 8;
    private static final int AppServTableID_for_Vlan = 18;
    private static final int AppServTableID_for_Qinq = 28;

    private static final int MobTableID_for_Ipv6_Next = 4;
    private static final int MobTableID_for_Vlan_Next = 14;
    private static final int MobTableID_for_Qinq_Next = 24;
    
    private static final int Ipv6_OFFSET = 0;
    private static final int Vlan_OFFSET = 4;
    private static final int Qinq_OFFSET = 8;
    
    private String appServTable_inPutPort = "0000";
    private String appServTable_inPutPortMask = "0000";
    private String appServTable_ethDst = "000000000000";
    private String appServTable_ethDstMask = "000000000000";
    private String appServTable_ipNextHeader = "11";        /* UDP only */
    private String appServTable_ipNextHeaderMask = "FF";    

    private static int TIMEOUT_TYPE_Permanent = 0;          /* Permanent */
    private static int TIMEOUT_TYPE_Hard = 1;           /* Hard-timeout */
    private static int TIMEOUT_TYPE_Idle = 2;           /* Idle-timeout */    
    private static int TIMEOUT_V_LateBind = 6;      /* second */
    private static int TIMEOUT_V_Listen = 5;            /* second */

    private static final int Priority_Default_ModTable = 5000;
    private static final int Priority_Default_AppSrvTable = 4100;
    private static final int Priority_LateBind = 3000;
    private static final int Priority_LateBindSpecial = 4000;
    private static final int Priority_Listen = 4000;

    /* instruction block id in asm */
    private static final int aePort = 0xFFFF;  //修改0806
    //private static final int testPort = 1;  //修改0806

    private static final int BlockID_Mob_Default_Ipv6 = 101;
    private static final int BlockID_Mob_LateBind_Ipv6 = 102;
    private static final int BlockID_Mob_Listen_Ipv6 = 103; 
    private static final int BlockID_Mob_TOAE_Ipv6 = 104; 
    private static final int BlockID_Mob_PKTIN_Ipv6 = 105; 

    private static final int BlockID_Mob_Default_Vlan = 111;
    private static final int BlockID_Mob_LateBind_Vlan = 112;
    private static final int BlockID_Mob_Listen_Vlan = 113;
    private static final int BlockID_Mob_TOAE_Vlan = BlockID_Mob_TOAE_Ipv6+10;
    private static final int BlockID_Mob_PKTIN_Vlan = BlockID_Mob_PKTIN_Ipv6+10; 
    
    private static final int BlockID_Mob_Default_Qinq = 121;
    private static final int BlockID_Mob_LateBind_Qinq = 122;
    private static final int BlockID_Mob_Listen_Qinq = 123;
    private static final int BlockID_Mob_TOAE_Qinq = BlockID_Mob_TOAE_Ipv6+20;
    private static final int BlockID_Mob_PKTIN_Qinq = BlockID_Mob_PKTIN_Ipv6+20; 

    private static final int BlockID_TOAE = 108;
    private static final int BlockID_PKTIN = 109;

    private static final int MSG_LISTEN_BX = 0x43; //请求侦听表项,监听 Bx
    private static final int MSG_BIND_NEW_NA = 0x44;//请求后绑定表项 一条
    private static final int MSG_BIND_NEW_NA_MORE = 0x45;//请求后绑定表项 一批（多条）

    private static final int LATE_BIND_REASON_M1 = 0x01;

    private String MobEntry_srcEidDefault = "0000000000000000000000000000000000000000";
    private String MobEntry_srcEidDefaultMask = "0000000000000000000000000000000000000000";
    private String MobEntry_dstEidDefault = "0000000000000000000000000000000000000000";
    private String MobEntry_dstEidDefaultMask = "0000000000000000000000000000000000000000";
    private String MobEntry_initFlowMeta = "0102030405060708091011121314151617181920212223242526272829303132";

    private String MobEntry_srcEidFull0 = "0000000000000000000000000000000000000000";
    private String MobEntry_srcEidMaskFull0 = "0000000000000000000000000000000000000000";
    private String MobEntry_srcEidMaskFull1 = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
    private String MobEntry_dstEidMaskFull1 = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
   
    private String IPMaskFull = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
    private String FLOW_METAMaskFull = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
    //2400:dd01:1038:3:192:168:3:206
    private String NewIPTest = "2400dd01103800030192016800030206";


    //private String MobEntry_idNextHeadType_M1 = "03";
    private String MobEntry_idNextHeadTypeMaskFull1 = "FF";
    private String MobEntry_idNextHeadTypeMaskFull0 = "00";

    final int IPV6_DEFAULT_TABLE_BASE_ID = 2;
    final int IPV4_DEFAULT_TABLE_BASE_ID = 12;
    final int IPV6_APPLICATION_TABLE_BASE_ID = 2;
    final int IPV4_APPLICATION_TABLE_BASE_ID = 12;

    private static final boolean INSTALL_FORCE = false;
    protected boolean installForce = INSTALL_FORCE;

    private long time_m0,time_m1,time_m2,time_m3,time_m4,time_m5,time_end,time_m6;
  /*  protected int ipv6TableBaseId = IPV6_DEFAULT_TABLE_BASE_ID;
    protected int ipv4TableBaseId = IPV4_DEFAULT_TABLE_BASE_ID;
    protected int ipv6ApplicationTableBaseId = IPV6_APPLICATION_TABLE_BASE_ID;
    protected int ipv4ApplicationTableBaseId = IPV4_APPLICATION_TABLE_BASE_ID;
 */
/*-----------------------Block------------------------------*/ 
    int num=1000;
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        //ipv6SeadpTableBaseId=Tools.getIntegerProperty(properties, "ipv6TableBaseId", IPV6_DEFAULT_TABLE_BASE_ID);
        
        //ipv6ApplicationTableBaseId=Tools.getIntegerProperty(properties, "ipv6ApplicationTableBaseId", IPV6_APPLICATION_TABLE_BASE_ID);
    }

    //对于设备标识为DeviceId的某设备，用函数getProcessStatusByDeviceId判断fibApp是否下发过表项，下发过则调用alreadyProcessedSetAdd函数将其记录在processedDeviceIdSet中；
    //当设备下线后，调用setDefaultStatusByDeviceId函数，将该设备的DeviceId从processedDeviceIdSet中移出。以此来避免重复下发表项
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

    @Activate
    protected void activate(ComponentContext context) { 
        appId = coreService.registerApplication("org.onosproject.mobility");
        /*
        if (coreService == null){
            log.info("mobility activate coreService is null!");
        }
        */
        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/fib", "main", log));
		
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
        log.info("Mobility Application activate version {}",MOBILITY_VERSION);

        local = clusterService.getLocalNode().id();

        
        //Send flow tables to the switches that have been connected     
        for (Device device : deviceService.getAvailableDevices()) {
            if(device.id().toString().startsWith("pof")) {
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);

                if (Objects.equals(local, master)) { 
                    setDefaultStatusByDeviceId(deviceId);
                    
                    buildTable(deviceId);
                    if(allMobTablesStored(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
                        log.info("activate: {} add InstructionBlock For Mob App. allMobTablesStored(deviceId)={}, instructionBlockSentCache.size(deviceId)={}",deviceId,allMobTablesStored(deviceId),instructionBlockSentCache.size(deviceId));
                        //所有Mob App需要的Table已建立，则下发指令块
                        //addInstructionBlockForFibApp(deviceId);
                        initializationInstructionBlock();
                    } 
                }
            }
        } 
    
        //initializationInstructionBlock();
        packetService.addProcessor(processor, PacketProcessor.advisor(1000));
        log.info("Mobility Application Started!!!");
    }


    @Deactivate
    protected void deactivate(ComponentContext context) {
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

        packetService.removeProcessor(processor);
        interfaceService.removeListener(interfaceListener);
        flowRuleService.removeListener(flowRuleListener);
        mastershipService.removeListener(mastershipListener);
        deviceService.removeListener(deviceListener);

        executor.shutdown();
        log.info("Mobility time_m0={}, time1={}, **time2={},time3={}, time4={},time5={},**time_end={},time6={}",time_m0,time_m1,time_m2,time_m3,time_m4,time_m5,time_end,time_m6);
        log.info("Mobility Application deactivated");
    
    }

    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
            DeviceId deviceId = event.subject().id();

            switch (event.type()) {
            case DEVICE_AVAILABILITY_CHANGED:
           {
               if(!deviceService.isAvailable(deviceId)) {
                   flowEntrySentCache.remove(deviceId);
                   log.info("mobility device availability changed");
                   instructionBlockSentCache.remove(deviceId); 
                   tableSentCache.remove(deviceId); 
                   
                   instructionBlockInstalledCache.remove(deviceId); 
                   tableInstalledCache.remove(deviceId); 
                   
                   setDefaultStatusByDeviceId(deviceId);
                   log.info("mobility DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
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
            log.info("seanet111 mobility MastershipEvent : event.subject()={}, event.type()={}.",event.subject(),event.type());
            
            switch (event.type()) {
                case MASTER_CHANGED:
                {
                    NodeId master = mastershipService.getMasterFor(deviceId);
                    if(deviceId.toString().startsWith("pof")) {  
                            if (Objects.equals(local, master)) {         
                				 if(tableSentCache.size(deviceId)==0) {
                              		setDefaultStatusByDeviceId(deviceId);
                              		executor.execute(() -> {
                              		buildTable(deviceId);
                                      });
                                  	log.info("Mob MastershipEvent: {} add InstructionBlock For Mob App. allMobTablesStored(deviceId)={}, instructionBlockSentCache.size(deviceId)={}",deviceId,allMobTablesStored(deviceId),instructionBlockSentCache.size(deviceId));
                                  	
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

    private class InternalInterfaceListener implements InterfaceListener {
        @Override
        public void event(InterfaceEvent event) {
            DeviceId deviceId = event.subject().connectPoint().deviceId();
            boolean state = allMobilityInstructionBlocksInstalled(deviceId);
            
            log.info("InterfaceEvent : deviceId={}, event.type()={}, state={}.",deviceId,event.type(),state);

            if(!state) {
                log.info("InternalInterfaceListener : state={}.",state);
                return;
            }
            
            switch (event.type()) {
            case INTERFACE_ADDED:
            {
                NodeId master = mastershipService.getMasterFor(deviceId);
		        if (Objects.equals(local, master)) {
		        	executor.execute(() -> {
	            		onInterfaceAddedOrRemoved(event.subject(),true);             
	            	}); 
		        }             
            }
                break;
            case INTERFACE_UPDATED:
            {
                {
                	NodeId master = mastershipService.getMasterFor(event.prevSubject().connectPoint().deviceId());
    		        if (Objects.equals(local, master)) {
    		        	executor.execute(() -> {
                			onInterfaceAddedOrRemoved(event.prevSubject(),false);          
                    	});
    		        }
                }
                
                {
                	NodeId master = mastershipService.getMasterFor(deviceId);
    		        if (Objects.equals(local, master)) {
    		        	executor.execute(() -> { 
                    		onInterfaceAddedOrRemoved(event.subject(),true);          
                    	});
    		        }
                }
            }
                break;
            case INTERFACE_REMOVED:
            {
                NodeId master = mastershipService.getMasterFor(deviceId);
		        if (Objects.equals(local, master)) {
		        	executor.execute(() -> {
	            		onInterfaceAddedOrRemoved(event.subject(),false);            
	            	});
		        }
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
            
            log.info("Mobflowrule deviceId={}, FlowRuleEvent.type={}.",deviceId,event.type());
            switch (event.type()) {
            case RULE_ADD_REQUESTED:
            {
                if (deviceId.toString().startsWith("pof")) {
                    NodeId master = mastershipService.getMasterFor(deviceId);
                    
                    if(Objects.equals(local, master)) {
                        //log.info("Mobflowrule +++++ RULE_ADD_REQUESTED InternalFlowRuleListener deviceId={}, rule.type()={}.",deviceId,rule.type());
                        switch (rule.type()) {
                        case FlowRuleType.TABLE_MOD:
                        {
                            if(tableSentCache.contains(rule)) {
                                tableInstalledCache.add(rule);
                                //log.info("MobTableflowrule allMobilityTablesInstalled({})={}, instructionBlockSentCache.size(deviceId)={} For Mobility App. rule.tableId()={}.",deviceId,allMobilityTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId),rule.tableId());
                                if(allMobilityTablesInstalled(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) { //addDefaultInstructionBlock
                                    executor.execute(() -> {
                                    log.info("MobTableflowrule allMobilityTablesInstalled({})={}, instructionBlockSentCache.size(deviceId)={} For Mobility App. rule.tableId()={}.",deviceId,allMobilityTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId),rule.tableId());
                                    //所有Mobility App需要的Table已建立，则下发指令块
                                    addInstructionBlockForMobilityApp(MobTableID_for_Ipv6, deviceId);
                                    addInstructionBlockForMobilityApp(MobTableID_for_Vlan, deviceId);
                                    addInstructionBlockForMobilityApp(MobTableID_for_Qinq, deviceId);
                                    addInstructionBlockForMobilityApp(AppServTableID_for_Ipv6, deviceId);
                                    addInstructionBlockForMobilityApp(AppServTableID_for_Vlan, deviceId);
                                    addInstructionBlockForMobilityApp(AppServTableID_for_Qinq, deviceId);
                                    });
                                    log.info("Mobflowrule {} added InstructionBlock For Mobility App. rule.tableId()={}.",deviceId,rule.tableId());
                                }
                            }
                        }
                            break;
                        case FlowRuleType.INSTRUCTION_BLOCK_MOD: //监听到是指令块
                        {
                            if(instructionBlockSentCache.contains(rule)) { //是不是我下的指令块
                                instructionBlockInstalledCache.add(rule);
                                log.info("allMobilityInstructionBlocksInstalled({})={} For Mobility App.",deviceId,allMobilityInstructionBlocksInstalled(deviceId));

                                //需要的指令块全部添加完毕，则下发表项 TODO routing也会下表项记录在flowEntrySentSet里
                                if(allMobilityInstructionBlocksInstalled(deviceId) && (!getProcessStatusByDeviceId(deviceId))) {
                                    executor.execute(() -> {
                                    onMobilityTableAddedByDevice(deviceId);//下发一条默认
                                    onApplicationTableAddedByDevice(deviceId);
                
                                    //add a fixed listen entry 
                                    //addEntryInMobTable_Listen(deviceId, MobEntry_srcEidFull0, MobEntry_srcEidMaskFull0, "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", MobEntry_dstEidMaskFull1, "0102030405060708091011121314151617181920212223242526272829303132");
                                    //add a fixed latebinding entry
                                    //addEntryInMobTable_LateBinding(deviceId, "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa" , MobEntry_dstEidMaskFull1, "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", MobEntry_srcEidMaskFull1, "0102030405060708091011121314151617181920212223242526272829303132", LATE_BIND_REASON_M1); 

                                    alreadyProcessedSetAdd(deviceId);//??
                                    });
                                    log.info("{} add flowentries For MobilityApp.",deviceId);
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
                break;
    
            default:
                break;
            }
        }
    }  

    private boolean allMobTablesStored(DeviceId deviceId) {
        //log.info("allMobTablesStored, tableSentCache.size({})={}.",deviceId,tableSentCache.size(deviceId));
//      tableSentCache.size(deviceId) == 12
        
        boolean tableStored = false;
        int count = 0;
        
        try {
            if(tableSentCache.size(deviceId) == 0) {
                log.info("getMobTableStoreByDeviceId({}).isEmpty()!",deviceId);
                return false;
            }
            
            for(FlowRule table:tableSentCache.getFlowRuleSet()) {//?
                if(store.getFlowEntry(new DefaultFlowEntry(table)) == null) {
                    count++;
                    //log.info("allMobTablesStored count is {}!",count);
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

    private boolean allMobilityTablesInstalled(DeviceId deviceId) {
        //log.info("allMobilityTablesInstalled, tableInstalledCache.size({})={}.",deviceId,tableInstalledCache.size(deviceId));
        //getCacheTableStoreByDeviceId(deviceId).size() == 12
        
        boolean tableInstalled = false;
        
        if(tableSentCache.size(deviceId) == 0) {
            log.info("tableSentCache.size(deviceId) == 0!",deviceId);
            return false;
        }
        tableInstalled = tableSentCache.contrains(tableInstalledCache, deviceId);
        
        return tableInstalled;
    }

    private boolean allMobilityInstructionBlocksInstalled(DeviceId deviceId) {
        //log.info("allmobilityInstructionBlocksInstalled, instructionBlockInstalledCache.size({})={}.",deviceId,instructionBlockInstalledCache.size(deviceId));
        //getCacheInstructionBlockByDeviceId(deviceId).size() == 16
        
        boolean instructionBlockInstalled = false;
        
        if(instructionBlockSentCache.size(deviceId) == 0) {
            log.info("instructionBlockSentCache.size(deviceId) == 0!",deviceId);
            return false;
        }
        instructionBlockInstalled = instructionBlockSentCache.contrains(instructionBlockInstalledCache, deviceId);

        return instructionBlockInstalled;
    }

    private void removeOldFlowRules(DeviceId deviceId, int tableId) {
        //int before = flowEntrySentCache.size(deviceId);
        Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);
        //int after = flowEntrySentCache.size(deviceId);
        //log.info("[cache flag] before is {},  after is {}!",before,after);
        if((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
               for(FlowRule flowRule : entryRemoveSet) {
                   //if(flowRule.tableId() == tableId) 
                   {
                      flowRuleService.removeFlowRules(flowRule);
                       log.info("before rebuild the Table{}, {} removeFlowRules {}!",tableId,deviceId,flowRule);
                   }
               }
           }   
   }

    private void removeOldFlowRules(DeviceId deviceId) {

    try {

            removeOldFlowRules(deviceId, MobTableID_for_Ipv6);
            removeOldFlowRules(deviceId, MobTableID_for_Vlan);
            removeOldFlowRules(deviceId, MobTableID_for_Qinq);
            removeOldFlowRules(deviceId, AppServTableID_for_Ipv6);
            removeOldFlowRules(deviceId, AppServTableID_for_Vlan);
            removeOldFlowRules(deviceId, AppServTableID_for_Qinq);

        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    private void removeEntry_InAppServTable(DeviceId deviceId, int tableId,int blockId, String ipv6Dst, String ipv6DstMask, String udpSrcPort, String udpSrcPortMask, String udpDstPort, String udpDstPortMask, int priority,int app_flag){

        short offset=Ipv6_OFFSET;
        int real_blockId = 0;
        if (tableId == AppServTableID_for_Ipv6){
            offset=Ipv6_OFFSET;
            if (blockId == BlockID_TOAE){
                real_blockId = BlockID_Mob_TOAE_Ipv6;
            }
            else if (blockId == BlockID_PKTIN){
                real_blockId = BlockID_Mob_PKTIN_Ipv6;
            }
            else{
                real_blockId = blockId;
            }
        }else if(tableId==AppServTableID_for_Vlan){
            offset=Vlan_OFFSET;
            if (blockId == BlockID_TOAE){
                real_blockId = BlockID_Mob_TOAE_Vlan;
            }
            else if (blockId == BlockID_PKTIN){
                real_blockId = BlockID_Mob_PKTIN_Vlan;
            }
            else{
                real_blockId = blockId;
            }
        }else if(tableId==AppServTableID_for_Qinq){
            offset=Qinq_OFFSET;
            if (blockId == BlockID_TOAE){
                real_blockId = BlockID_Mob_TOAE_Qinq;
            }
            else if (blockId == BlockID_PKTIN){
                real_blockId = BlockID_Mob_PKTIN_Qinq;
            }
            else{
                real_blockId = blockId;
            }
        }else{
            log.info("++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }

        long blockCookie = 0;
       
        switch (real_blockId){
            case BlockID_Mob_TOAE_Ipv6://output AE
            {
                blockCookie = buildGotoAEInstructionBlock(deviceId).id().value();
                break;
            }
            case BlockID_Mob_PKTIN_Ipv6://packet_in
            {
                
                blockCookie = buildPacketInInstructionBlock(deviceId).id().value();
                break;
            }
            case BlockID_Mob_TOAE_Vlan:
            {
                blockCookie = buildGotoAEInstructionBlock(deviceId).id().value();
                break;
            }
            case BlockID_Mob_PKTIN_Vlan:
            {
                blockCookie = buildPacketInInstructionBlock(deviceId).id().value();
                break;
            }
            case BlockID_Mob_TOAE_Qinq:
            {
                blockCookie = buildGotoAEInstructionBlock(deviceId).id().value();
                break;
            }
            case BlockID_Mob_PKTIN_Qinq:
            {
                blockCookie = buildPacketInInstructionBlock(deviceId).id().value();
                break;
            }
            
            default:
                break;
        } 
        
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("INPUT_PORT",FieldId.INPORT, (0*8), (2*8), appServTable_inPutPort, appServTable_inPutPortMask);    
        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), appServTable_ethDst, appServTable_ethDstMask);
        selector.addOFMatchX("IP_NEXT_HEADER",FieldId.PACKET, (160+offset*8), (1*8), appServTable_ipNextHeader, appServTable_ipNextHeaderMask);
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (short)(38*8+offset*8), (16*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("UDP_SRC_PORT",FieldId.PACKET, (short)(54*8+offset*8), (2*8), udpSrcPort, udpSrcPortMask);
        selector.addOFMatchX("UDP_DST_PORT",FieldId.PACKET, (short)(56*8+offset*8), (2*8), udpDstPort, udpDstPortMask);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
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

    private void onInterfaceAddedOrRemoved(Interface intf, boolean isAdded) {
        DeviceId deviceId=intf.connectPoint().deviceId();
        List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
        if( (!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0) ) 
        {
            for(int i=0; i<intfIpAddresses.size(); i++) 
            {
                IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
                if(ipAddress.isIp6()) 
                {
                    Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
                    String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
                    String ipv6DstMask = getIpv6Netmask(ip6Prefix.prefixLength());
                    log.info("++++++++++++++++++ ipv6Dst={}  ADD  default entry......(num=7*3=21)  in deviceId={}",ipv6Dst,deviceId);
                    int tableId = AppServTableID_for_Ipv6;
                    for(int j=0;j<3;j++){
                        if(j==0)
                            tableId = AppServTableID_for_Ipv6;
                        else if(j==1)
                            tableId = AppServTableID_for_Vlan;
                        else if(j==2)
                            tableId = AppServTableID_for_Qinq;
                        if (isAdded) {
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "2710", "FFFF" , "2328", "FFFF", Priority_Default_AppSrvTable,1);  
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "07e4", "FFFF" , "07e4", "FFFF", Priority_Default_AppSrvTable,1);
                            addEntry_InAppServTable(deviceId, tableId, BlockID_PKTIN, ipv6Dst, ipv6DstMask, "4ee9", "FFFF" , "4ee9", "FFFF", Priority_Default_AppSrvTable,1);
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274d", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274e", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274f", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "276a", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                        }
                        else{
                            removeEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "2710", "FFFF" , "2328", "FFFF", Priority_Default_AppSrvTable,1);  
                            removeEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "07e4", "FFFF" , "07e4", "FFFF", Priority_Default_AppSrvTable,1);
                            removeEntry_InAppServTable(deviceId, tableId, BlockID_PKTIN, ipv6Dst, ipv6DstMask, "4ee9", "FFFF" , "4ee9", "FFFF", Priority_Default_AppSrvTable,1);
                            removeEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274d", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            removeEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274e", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            removeEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274f", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            removeEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "276a", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);

                        }
                    }
                }
            }
        }

    }

   private FlowRule buildIpv6MobTable(DeviceId deviceId,int tableId,int offset){
        //log.info("buildIpv6MobTable {} {} {} begin",deviceId,tableId,offset);
        
        OFMatch20Selector selector = new OFMatch20Selector();
        if(DEFAULT_TABLE_SIZE160 == 1)
        {
            selector.addOFMatch20(FieldId.PACKET, 432+offset*8, 8);
            selector.addOFMatch20(FieldId.PACKET, 464+offset*8, 160);
            selector.addOFMatch20(FieldId.PACKET, 624+offset*8, 160);
        }
        else
        {
            selector.addOFMatch20(FieldId.PACKET, 432+offset*8, 8);
            selector.addOFMatch20(FieldId.PACKET, 58*8+offset*8, 16*8);
            selector.addOFMatch20(FieldId.PACKET, 74*8+offset*8, 4*8);
            selector.addOFMatch20(FieldId.PACKET, 78*8+offset*8, 16*8);
            selector.addOFMatch20(FieldId.PACKET, 94*8+offset*8, 4*8);
        } 

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
     
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        trafficTreatmentBuilder.extension(new TableModTreatment(OFTableType.OF_MM_TABLE,tableSize,"Ipv6Mob"+tableId),deviceId);
       
        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildIpv6ApplicationTable(DeviceId deviceId,int tableId,int offset){
        //log.info("buildIpv6ApplicationTable {} {} {} begin",deviceId,tableId,offset);
        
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

        return flowRule;
    }

    private void buildTable(DeviceId deviceId){
        //log.info("{} Mobility buildTable begin",deviceId);
        
        //seadp table 
        {
            FlowRule table2 = buildIpv6MobTable(deviceId,MobTableID_for_Ipv6,0);//ipv6
            tableSentCache.add(table2);
            
            FlowRule table12 = buildIpv6MobTable(deviceId,MobTableID_for_Vlan,4);//vlan+ipv6
            tableSentCache.add(table12);
            
            FlowRule table22 = buildIpv6MobTable(deviceId,MobTableID_for_Qinq,8);//qinq+ipv6  
            tableSentCache.add(table22);
            log.info("buildIpv6MobTable {} end",deviceId);
        }
            
        //ipv6 application table
        {
            FlowRule table8 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Ipv6,0);
            tableSentCache.add(table8);
            
            FlowRule table18 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Vlan,4);
            tableSentCache.add(table18);
            
            FlowRule table28 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Qinq,8);
            tableSentCache.add(table28);
            log.info("buildIpv6ApplicationTable {} end",deviceId);
        }       

        log.info("{} Mob buildTable end",deviceId);
    }


    private void onMobilityTableAdded(int tableId, DeviceId deviceId) {

        if ((tableId == MobTableID_for_Ipv6) || (tableId == MobTableID_for_Vlan) || (tableId == MobTableID_for_Qinq)) {
            log.info("onMOBTableAdded {} {} begin", deviceId, tableId);

            int offset = BlockID_Mob_Default_Ipv6;
            if (tableId == MobTableID_for_Vlan) {
                offset = BlockID_Mob_Default_Vlan;
            } else if (tableId == MobTableID_for_Qinq) {
                offset = BlockID_Mob_Default_Qinq;
            }
            //下mob默认流表项
            addEntryInMobTable_Default(deviceId, tableId, offset);
            

        }
    }

    private void onApplicationTableAdded(int tableId, DeviceId deviceId) {

        if ((tableId == AppServTableID_for_Ipv6) || (tableId == AppServTableID_for_Vlan) || (tableId == AppServTableID_for_Qinq)) {
            log.info("onAPPTableAdded {} {} begin", deviceId, tableId);
            //下APP默认流表项
            initializeAppServTable(deviceId,tableId);
        }
    }

   //缺少onMoilityTavleAdded、onApplicationTableAdded的定义 还有inernalflowrulelistener也用到这
   private void onMobilityTableAddedByDevice(DeviceId deviceId) {
        try {
            onMobilityTableAdded(MobTableID_for_Ipv6, deviceId);
            onMobilityTableAdded(MobTableID_for_Vlan, deviceId);
            onMobilityTableAdded(MobTableID_for_Qinq, deviceId);

        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

    }

    private void onApplicationTableAddedByDevice(DeviceId deviceId) {
        try {
            onApplicationTableAdded(AppServTableID_for_Ipv6, deviceId);
            onApplicationTableAdded(AppServTableID_for_Vlan, deviceId);
            onApplicationTableAdded(AppServTableID_for_Qinq, deviceId);

        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

     //add default table entry in mobilityTable
    private void addEntryInMobTable_Default(DeviceId deviceId, int tableId, int blockId)
    {
        //removeOldFlowRules(deviceId,tableId);//clean store
        addEntry_InMobTable(deviceId, tableId, blockId, FLAG_SEANET_MOB_M1, MobEntry_idNextHeadTypeMaskFull1, MobEntry_srcEidDefault, MobEntry_srcEidDefaultMask, MobEntry_dstEidDefault, MobEntry_dstEidDefaultMask, Priority_Default_ModTable, TIMEOUT_TYPE_Permanent, 0, MobEntry_initFlowMeta, 0);
        //addEntry_InMobTable(deviceId, tableId, blockId, FLAG_SEANET_MOB_M1, MobEntry_idNextHeadTypeMaskFull0, MobEntry_srcEidDefault, MobEntry_srcEidDefaultMask, MobEntry_dstEidDefault, MobEntry_dstEidDefaultMask, Priority_Default_ModTable, TIMEOUT_TYPE_Permanent, 0, MobEntry_initFlowMeta, 0);
    }

    //下流表项
     private void addEntryInMobTable_LateBinding(DeviceId deviceId, String srcEid, String srcEidMask, String dstEid, String dstEidMask, String initFlowMeta, int lateBindType)
    {
        addEntry_InMobTable(deviceId, MobTableID_for_Ipv6, BlockID_Mob_LateBind_Ipv6, FLAG_SEANET_MOB_M1, MobEntry_idNextHeadTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, Priority_LateBind, TIMEOUT_TYPE_Idle, TIMEOUT_V_LateBind, initFlowMeta, lateBindType);
        addEntry_InMobTable(deviceId, MobTableID_for_Vlan, BlockID_Mob_LateBind_Vlan, FLAG_SEANET_MOB_M1, MobEntry_idNextHeadTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, Priority_LateBind, TIMEOUT_TYPE_Idle, TIMEOUT_V_LateBind, initFlowMeta, lateBindType);
        addEntry_InMobTable(deviceId, MobTableID_for_Qinq, BlockID_Mob_LateBind_Qinq, FLAG_SEANET_MOB_M1, MobEntry_idNextHeadTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, Priority_LateBind, TIMEOUT_TYPE_Idle, TIMEOUT_V_LateBind, initFlowMeta, lateBindType);
    }

     private void addEntryInMobTable_Listen(DeviceId deviceId, String srcEid, String srcEidMask, String dstEid, String dstEidMask, String initFlowMeta)
    {
        addEntry_InMobTable(deviceId, MobTableID_for_Ipv6, BlockID_Mob_Listen_Ipv6, FLAG_SEANET_MOB_M1, MobEntry_idNextHeadTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, Priority_Listen, TIMEOUT_TYPE_Hard, TIMEOUT_V_Listen, initFlowMeta, MSG_LISTEN_BX);
        addEntry_InMobTable(deviceId, MobTableID_for_Vlan, BlockID_Mob_Listen_Vlan, FLAG_SEANET_MOB_M1, MobEntry_idNextHeadTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, Priority_Listen, TIMEOUT_TYPE_Hard, TIMEOUT_V_Listen, initFlowMeta, MSG_LISTEN_BX);
        addEntry_InMobTable(deviceId, MobTableID_for_Qinq, BlockID_Mob_Listen_Qinq, FLAG_SEANET_MOB_M1, MobEntry_idNextHeadTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, Priority_Listen, TIMEOUT_TYPE_Hard, TIMEOUT_V_Listen, initFlowMeta, MSG_LISTEN_BX);
    }

    private void initializeAppServTable(DeviceId deviceId, int tableId){
        int intf_num=0;
        Set<Interface> intfs=interfaceService.getInterfaces();
        for(Interface intf:intfs)
        {
            DeviceId deviceIdInf=intf.connectPoint().deviceId();
            if((deviceIdInf.toString()).equals(deviceId.toString()))
            {
                intf_num++;
                //log.info(" intf_num ={}",intf_num);
                List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();              
                if( (!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0) ) 
                {
                    //log.info(" intfIpAddresses size ={}",intfIpAddresses.size());
                    for(int i=0; i<intfIpAddresses.size(); i++) 
                    {
                        IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
                        if(ipAddress.isIp6()) 
                        {
                            Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
                            String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
                            String ipv6DstMask = getIpv6Netmask(ip6Prefix.prefixLength());      
                            //MobEventMsg    M2&ACK   MobControlMsg Port
                            //0x2710 = 10000 0x2328=9000
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "2710", "FFFF" , "2328", "FFFF", Priority_Default_AppSrvTable,1);
                            //0x07e4=2020
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "07e4", "FFFF" , "07e4", "FFFF", Priority_Default_AppSrvTable,1);
                            //0x4ee9=20201
                            addEntry_InAppServTable(deviceId, tableId, BlockID_PKTIN, ipv6Dst, ipv6DstMask, "4ee9", "FFFF" , "4ee9", "FFFF", Priority_Default_AppSrvTable,1);
                            log.info("++++++++++++++++intfs={}   Done!  addEntry_InAppServTable  FOR : MobEventMsg  M2&ACK  MobControlMsg......",i);

                            //resol-reply port: 0x274d=10061  0x274e=10062 0x274f=10063 0x276a=10090
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274d", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274e", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "274f", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            addEntry_InAppServTable(deviceId, tableId, BlockID_TOAE, ipv6Dst, ipv6DstMask, "276a", "FFFF" , "0000", "0000", Priority_Default_AppSrvTable,0);
                            log.info("++++++++++++++++++intfs={}  Done!   addEntry_InAppServTable  FOR:  4 resol-reply entry......",i);
                        }       
                    }
                }   
            }       
        }   
    }

    //Initialize the blocks
    public void initializationInstructionBlock() {
        //log.info("mobility initialization getAvailableDevices, start default instruction blocks......");
        for (Device device : deviceService.getAvailableDevices()) 
        {
            DeviceId deviceId = device.id();           
            NodeId master = mastershipService.getMasterFor(deviceId);

            //log.info("mobility initialization getAvailableDevices, start default instruction blocks......{}",deviceId);
            
            if (Objects.equals(local, master)) 
            {               
            
                if(device.id().toString().startsWith("pof")) {
                    log.info("mobility initializationInstructionBlocks starts......{}",deviceId);
                    addInstructionBlockForMobilityApp(MobTableID_for_Ipv6, deviceId);
                    addInstructionBlockForMobilityApp(MobTableID_for_Vlan, deviceId);
                    addInstructionBlockForMobilityApp(MobTableID_for_Qinq, deviceId);
                    addInstructionBlockForMobilityApp(AppServTableID_for_Ipv6, deviceId);
                    addInstructionBlockForMobilityApp(AppServTableID_for_Vlan, deviceId);
                    addInstructionBlockForMobilityApp(AppServTableID_for_Qinq, deviceId);
                }
            }    

        }  
        log.info("mobility initializationInstructionBlocks ends");

    }

    public void addInstructionBlockForMobilityApp(int tableId, DeviceId deviceId){
        //log.info("mobility addInstructionBlockForMobilityApp {} start",deviceId);    
        
        switch(tableId){
            case MobTableID_for_Ipv6:
            {
            //101default_M1  
                FlowRule blockFlowRule = buildMobDefaultIpv6Block(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule);
                instructionBlockSentCache.add(blockFlowRule);
                //log.info("Mobility 101defaultM1 blockId={}.", buildMobDefaultIpv6Block(deviceId).id().value());
            //102 late_bind
                FlowRule blockFlowRule1 = buildMobLateBindIpv6Block(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule1);
                instructionBlockSentCache.add(blockFlowRule1);
                //log.info("Mobility 102latebind blockId={}.", buildMobLateBindIpv6Block(deviceId).id().value());
            //103 listen
                FlowRule blockFlowRule2 = buildMobListenIpv6Block(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule2);
                instructionBlockSentCache.add(blockFlowRule2);
                //log.info("Mobility 103listen blockId={}.", buildMobListenIpv6Block(deviceId).id().value());
            }
            break;

            case MobTableID_for_Vlan:
            {
            //111
                FlowRule blockFlowRule = buildMobDefaultVlanBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule);
                instructionBlockSentCache.add(blockFlowRule);
            //112
                FlowRule blockFlowRule1 = buildMobLateBindVlanBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule1);
                instructionBlockSentCache.add(blockFlowRule1);
            //113
                FlowRule blockFlowRule2 = buildMobListenVlanBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule2);
                instructionBlockSentCache.add(blockFlowRule2);
            }
            break;

            case MobTableID_for_Qinq:
            {
            //121
                FlowRule blockFlowRule = buildMobDefaultQinqBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule);
                instructionBlockSentCache.add(blockFlowRule);
            //122
                FlowRule blockFlowRule1 = buildMobLateBindQinqBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule1);
                instructionBlockSentCache.add(blockFlowRule1);
            //123
                FlowRule blockFlowRule2 = buildMobListenQinqBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule2);
                instructionBlockSentCache.add(blockFlowRule2);
            }
            break;

            case AppServTableID_for_Ipv6:
            {
            //addPacketInInstructionBlock
                FlowRule blockFlowRule = buildPacketInInstructionBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule);
                instructionBlockSentCache.add(blockFlowRule);
            //addGotoAEInstructionBlock
                FlowRule blockFlowRule1 = buildGotoAEInstructionBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule1);
                instructionBlockSentCache.add(blockFlowRule1);
            }
            break;

            case AppServTableID_for_Vlan:
            {
            //addPacketInInstructionBlock
                FlowRule blockFlowRule = buildPacketInInstructionBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule);
                instructionBlockSentCache.add(blockFlowRule);
            //addGotoAEInstructionBlock
                FlowRule blockFlowRule1 = buildGotoAEInstructionBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule1);
                instructionBlockSentCache.add(blockFlowRule1);
            }
            break;

            case AppServTableID_for_Qinq:
            {
            //addPacketInInstructionBlock
                FlowRule blockFlowRule = buildPacketInInstructionBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule);
                instructionBlockSentCache.add(blockFlowRule);
            //addGotoAEInstructionBlock
                FlowRule blockFlowRule1 = buildGotoAEInstructionBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule1);
                instructionBlockSentCache.add(blockFlowRule1);
            }
            break;

           
        }
        //log.info("[mobility]addInstructionBlockforMobApp {} end",deviceId);  
    }

    //block
    private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {
        //log.info("Mobblock buildPacketInInstructionBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);
        
        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildPacketInInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildGotoAEInstructionBlock(DeviceId deviceId) {
        //log.info("Mobblock buildGotoAEInstructionBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, 0, 0, 0xffff));//??
        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildGotoAEInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }
    //101
    private FlowRule buildMobDefaultIpv6Block(DeviceId deviceId) {
        //log.info("Mobblock buildMobDefaultIpv6Block({}) start",deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //br
        OFMatch20 ofMatch20_pktinport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pktinport, (int)0xffff));//pkt-inport==ae 0xffff
        //goto table 
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Ipv6_Next));
        //setfeild
        OFMatch20 ofMatch20_pktmetadata = new OFMatch20(FieldId.PACKET_METADATA, (0*8), (1*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pktmetadata, "11"));
        //instructionBlockModTreatment.addInstruction(new OFInstructionSetField(FieldId.PACKET_METADATA, (short)(0*8), (short)(1*8), "11", "FF"));
        //outm
        //instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, 0, aePort));//outm ae？？
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAEM,0,0,0,0xffff));//outm ae
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());//packet_in

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info(" buildMobDefaultIpv6Block({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }
    //102
    private FlowRule buildMobLateBindIpv6Block(DeviceId deviceId) {
        //log.info("[mobility]buildMobLateBindIpv6Block({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //setfeild from flowmetadata(0,16*8)
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (38*8), (16*8)),(0*8), MetadataType.FLOW_METADATA));
        //goto table 
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Ipv6_Next));

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildMobLateBindIpv6Block({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    //103
    private FlowRule buildMobListenIpv6Block(DeviceId deviceId) {
        //log.info("Mobblock buildMobListenIpv6Block({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //setfeild
        OFMatch20 ofMatch20_pktmetadata = new OFMatch20(FieldId.PACKET_METADATA, (0*8), (1*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pktmetadata, "10"));
        //instructionBlockModTreatment.addInstruction(new OFInstructionSetField(FieldId.PACKET_METADATA, (short)(0*8), (short)(1*8), "10", "FF"));//packet metadata,2(0,8)=0x10
        //outm ae
        //instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, 0, aePort));//outm ae？？
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAEM,0,0,0,0xffff));//outm ae
        //setfeild from flowmetadata(0,16*8),new na
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (38*8), (16*8)),(0*8), MetadataType.FLOW_METADATA));
        //goto table 4
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Ipv6_Next));

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildMobListenIpv6Block({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    //111
    private FlowRule buildMobDefaultVlanBlock(DeviceId deviceId) {
        //log.info("Mobblock buildMobDefaultVlanBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //br
        OFMatch20 ofMatch20_pktinport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pktinport, (int)0xffff));//pkt-inport==ae 0xffff
        //goto table 
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Vlan_Next));
        //setfeild
        OFMatch20 ofMatch20_pktmetadata = new OFMatch20(FieldId.PACKET_METADATA, (0*8), (1*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pktmetadata, "21"));
        //instructionBlockModTreatment.addInstruction(new OFInstructionSetField(FieldId.PACKET_METADATA, (short)(0*8), (short)(1*8), "21", "FF"));
        //outm
        //instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, 0, aePort));//outm ae？？
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAEM,0,0,0,0xffff));//outm ae
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());//packet_in

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildMobDefaultVlanBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    //112
    private FlowRule buildMobLateBindVlanBlock(DeviceId deviceId) {
        //log.info("Mobblock buildMobLateBindVlanBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //setfeild from flowmetadata(0,16*8)
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (42*8), (16*8)),(0*8), MetadataType.FLOW_METADATA));
        //goto table 
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Vlan_Next));

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildMobLateBindVlanBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

     //113
    private FlowRule buildMobListenVlanBlock(DeviceId deviceId) {
        //log.info("Mobblock buildMobListenVlanBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //setfeild
        OFMatch20 ofMatch20_pktmetadata = new OFMatch20(FieldId.PACKET_METADATA, (0*8), (1*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pktmetadata, "20"));
        //instructionBlockModTreatment.addInstruction(new OFInstructionSetField(FieldId.PACKET_METADATA, (short)(0*8), (short)(1*8), "20", "FF"));//packet metadata,2(0,8)=0x10
        //outm ae
        //instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, 0, aePort));//outm ae？？
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAEM,0,0,0,0xffff));//outm ae
        //setfeild from flowmetadata(0,16*8),new na
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (42*8), (16*8)),(0*8), MetadataType.FLOW_METADATA));
        //goto table 4
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Vlan_Next));

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildMobListenVlanBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    //121
    private FlowRule buildMobDefaultQinqBlock(DeviceId deviceId) {
        //log.info("Mobblock buildMobDefaultQinqBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //br
        OFMatch20 ofMatch20_pktinport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pktinport, (int)0xffff));//pkt-inport==ae 0xffff
        //goto table 
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Qinq_Next));
        //setfeild
        OFMatch20 ofMatch20_pktmetadata = new OFMatch20(FieldId.PACKET_METADATA, (0*8), (1*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pktmetadata, "31"));
        //instructionBlockModTreatment.addInstruction(new OFInstructionSetField(FieldId.PACKET_METADATA, (short)(0*8), (short)(1*8), "31", "FF"));
        //outm
        //instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, 0, aePort));//outm ae？？
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAEM,0,0,0,0xffff));//outm ae
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());//packet_in

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildMobDefaultQinqBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    //122
    private FlowRule buildMobLateBindQinqBlock(DeviceId deviceId) {
        //log.info("Mobblock buildMobLateBindQinqBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //setfeild from flowmetadata(0,16*8)
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (46*8), (16*8)),(0*8), MetadataType.FLOW_METADATA));
        //goto table 
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Qinq_Next));

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildMobLateBindQinqBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

     //123
    private FlowRule buildMobListenQinqBlock(DeviceId deviceId) {
        //log.info("Mobblock buildMobListenQinqBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //setfeild
        OFMatch20 ofMatch20_pktmetadata = new OFMatch20(FieldId.PACKET_METADATA, (0*8), (1*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pktmetadata, "30"));
        //instructionBlockModTreatment.addInstruction(new OFInstructionSetField(FieldId.PACKET_METADATA, (short)(0*8), (short)(1*8), "30", "FF"));//packet metadata,2(0,8)=0x10
        //outm ae
        //instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, 0, aePort));//outm ae？？
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAEM,0,0,0,0xffff));//outm ae
        //setfeild from flowmetadata(0,16*8),new na
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (46*8), (16*8)),(0*8), MetadataType.FLOW_METADATA));
        //goto table 4
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(MobTableID_for_Qinq_Next));

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.info("Mobblock buildMobListenQinqBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    //下流表项
    //add entry in table 8/18/28    blockId=toae: ResolReply + M2 + MobEventMsg +MobControlMsg ; blockId=pkt-in: control msg
    private void addEntry_InAppServTable(DeviceId deviceId, int tableId,int blockId, String ipv6Dst, String ipv6DstMask, String udpSrcPort, String udpSrcPortMask, String udpDstPort, String udpDstPortMask, int priority,int app_flag)
    {
        if ((deviceService==null) || !deviceService.isAvailable(deviceId)) 
        {    
            log.error("++++++++++++++++++ deviceID= {} isn't available!",deviceId);
            return;
        }
        short offset=Ipv6_OFFSET;
        int real_blockId = 0;
        if (tableId == AppServTableID_for_Ipv6){
            offset=Ipv6_OFFSET;
            if (blockId == BlockID_TOAE){
                real_blockId = BlockID_Mob_TOAE_Ipv6;
            }
            else if (blockId == BlockID_PKTIN){
                real_blockId = BlockID_Mob_PKTIN_Ipv6;
            }
            else{
                real_blockId = blockId;
            }
        }else if(tableId==AppServTableID_for_Vlan){
            offset=Vlan_OFFSET;
            if (blockId == BlockID_TOAE){
                real_blockId = BlockID_Mob_TOAE_Vlan;
            }
            else if (blockId == BlockID_PKTIN){
                real_blockId = BlockID_Mob_PKTIN_Vlan;
            }
            else{
                real_blockId = blockId;
            }
        }else if(tableId==AppServTableID_for_Qinq){
            offset=Qinq_OFFSET;
            if (blockId == BlockID_TOAE){
                real_blockId = BlockID_Mob_TOAE_Qinq;
            }
            else if (blockId == BlockID_PKTIN){
                real_blockId = BlockID_Mob_PKTIN_Qinq;
            }
            else{
                real_blockId = blockId;
            }
        }else{
            log.info("++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }
        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("INPUT_PORT",FieldId.INPORT, (0*8), (2*8), appServTable_inPutPort, appServTable_inPutPortMask);    
        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), appServTable_ethDst, appServTable_ethDstMask);
        selector.addOFMatchX("IP_NEXT_HEADER",FieldId.PACKET, (160+offset*8), (1*8), appServTable_ipNextHeader, appServTable_ipNextHeaderMask);
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (short)(38*8+offset*8), (16*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("UDP_SRC_PORT",FieldId.PACKET, (short)(54*8+offset*8), (2*8), udpSrcPort, udpSrcPortMask);
        selector.addOFMatchX("UDP_DST_PORT",FieldId.PACKET, (short)(56*8+offset*8), (2*8), udpDstPort, udpDstPortMask);
        
        
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = null;

        switch (real_blockId){
            case BlockID_Mob_TOAE_Ipv6://output AE
            {
                flowModTreatment = new FlowModTreatment(buildGotoAEInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_Mob_PKTIN_Ipv6://packet_in
            {
                
                flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_Mob_TOAE_Vlan:
            {
                flowModTreatment = new FlowModTreatment(buildGotoAEInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_Mob_PKTIN_Vlan:
            {
                flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_Mob_TOAE_Qinq:
            {
                flowModTreatment = new FlowModTreatment(buildGotoAEInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_Mob_PKTIN_Qinq:
            {
                flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
                break;
            }
            
            default:
                break;


        } 

        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);
        if(app_flag==0)//
        {
             FlowRule flowRule = new PofFlowRuleBuilder()
                //.fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();
            flowRuleService.applyFlowRules(flowRule);
        }
        else
        {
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
        }
        
       
        
        log.info("addEntry_InAppServTable {} end",deviceId);  

    }

    private void addEntry_InMobTable(DeviceId deviceId, int tableId, int blockId, String idProtocolType,  String idProtocolTypeMask, String srcEid, String srcEidMask, String dstEid, String dstEidMask, int priority, int timeoutType, int timeoutValue, String initFlowMeta, int reasonType)
    {
        //log.info("+++++++++++++ begin --- deviceId={} tableId={}  iblockId={}, reasonType={}",deviceId,tableId,blockId,reasonType);             
        if ((deviceService==null) || !deviceService.isAvailable(deviceId)) 
        {    
            log.error("++++++++++++++++++  device {} isn't available! tableid={},blockId={},reasonType={}",deviceId,tableId,blockId,reasonType);
            return;
        }

        ///construct selector
        //TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();
        //ArrayList<Criterion> entryList = new ArrayList<Criterion>();
        short offset = Ipv6_OFFSET;
        if (tableId == MobTableID_for_Ipv6){
            offset = Ipv6_OFFSET;
        }else if(tableId==MobTableID_for_Vlan){
            offset = Vlan_OFFSET;
        }else if(tableId==MobTableID_for_Qinq){
            offset = Qinq_OFFSET;
        }else{
            //log.info("++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }

        OFMatchXSelector selector = new OFMatchXSelector(); 

        if(DEFAULT_TABLE_SIZE160 == 1)
        {
            selector.addOFMatchX("ID_NEXT_HEAD_TYPE",FieldId.PACKET, (short)(432+offset*8), (short)8, idProtocolType, idProtocolTypeMask);
            selector.addOFMatchX("SRC_EID",FieldId.PACKET, (short)(464+offset*8), (short)160, srcEid, srcEidMask);
            selector.addOFMatchX("DST_EID",FieldId.PACKET, (short)(624+offset*8), (short)160, dstEid, dstEidMask);
        }
        else
        {
            selector.addOFMatchX("ID_NEXT_HEAD_TYPE",FieldId.PACKET, (short)(432+offset*8), (short)8, idProtocolType, idProtocolTypeMask);
            selector.addOFMatchX("SRC_EID_HIGH",FieldId.PACKET, (short)(58*8+offset*8), (short)(16*8), srcEid.substring(0,32), srcEidMask.substring(0,32));
            selector.addOFMatchX("SRC_EID_LOW",FieldId.PACKET, (short)(74*8+offset*8), (short)(4*8), srcEid.substring(32,40), srcEidMask.substring(32,40));
            selector.addOFMatchX("DST_EID_HIGH",FieldId.PACKET, (short)(78*8+offset*8), (short)(16*8), dstEid.substring(0,32), dstEidMask.substring(0,32));
            selector.addOFMatchX("DST_EID_LOW",FieldId.PACKET, (short)(94*8+offset*8), (short)(4*8), dstEid.substring(32,40), dstEidMask.substring(32,40));
        } 


        long blockCookie = 0;

        switch (blockId){
            case BlockID_Mob_Default_Ipv6://101_M1
            {
                blockCookie = buildMobDefaultIpv6Block(deviceId).id().value();

                break;
            }
            case BlockID_Mob_LateBind_Ipv6://102_late
            {
                blockCookie = buildMobLateBindIpv6Block(deviceId).id().value();

                break;
            }
            case BlockID_Mob_Listen_Ipv6://103_listen
            {
                blockCookie = buildMobListenIpv6Block(deviceId).id().value();
                break;
            }
            case BlockID_Mob_Default_Vlan://111
            {
                blockCookie = buildMobDefaultVlanBlock(deviceId).id().value();
                break;
            }
            case BlockID_Mob_LateBind_Vlan://112
            {
                blockCookie =  buildMobLateBindVlanBlock(deviceId).id().value();

                break;
            }
            case BlockID_Mob_Listen_Vlan://113
            {
               blockCookie = buildMobListenVlanBlock(deviceId).id().value();
                break;
            }

            case BlockID_Mob_Default_Qinq://121
            {
                blockCookie = buildMobDefaultQinqBlock(deviceId).id().value();
                break;
            }
            case BlockID_Mob_LateBind_Qinq://122
            {
                blockCookie = buildMobLateBindQinqBlock(deviceId).id().value();
                break;
            }
            case BlockID_Mob_Listen_Qinq://123
            {
               blockCookie = buildMobListenQinqBlock(deviceId).id().value();
                break;
            }
            
            default:
                break;


        }
        
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
        
        byte[] flow_metadata = new byte[32];
        byte [] initFlowMeta17 = hexStringToBytes(initFlowMeta);
        int i=0;
        for (i=0; i< SIZE_OF_NA; i++)
        {
            flow_metadata[i] = initFlowMeta17[i];
        }   

        flow_metadata[31]=(byte) reasonType;
        //set 0-32
        flowModTreatment.putBytes2FlowMetadata(0, flow_metadata);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);
        
        if (timeoutType == TIMEOUT_TYPE_Permanent)
        {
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
        
            //log.info("{} mobilityaddentry flowRule {}, blockCookie:{} end",deviceId,flowRule, blockCookie);
        }
        else if (timeoutType == TIMEOUT_TYPE_Hard)
        {
            FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .withHardTimeout(timeoutValue)
                .build();
            flowRuleService.applyFlowRules(flowRule);        
            flowEntrySentCache.add(flowRule);
        
            //log.info("{} mobilityaddentry flowRule {}, blockCookie:{} end",deviceId,flowRule, blockCookie);
        }
        else if (timeoutType == TIMEOUT_TYPE_Idle)
        {
            FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)               
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .withIdleTimeout(timeoutValue)
                .build();
            flowRuleService.applyFlowRules(flowRule);        
            flowEntrySentCache.add(flowRule);
        
            //log.info("{} mobilityaddentry flowRule {}, blockCookie:{} end",deviceId,flowRule, blockCookie);
        }
        else
        {
            // todo .....
            //log.info(" ++++++++++++++++++mobilityaddentry deviceId={} tableId={} un-expected timeoutType={}!",deviceId,tableId,timeoutType);
            return;
        }  
        //log.info("addEntry_InMobTable {} in deviceId={} tableId={} iblockId={}, reasonType={}",deviceId,tableId,blockId,reasonType);     
    }


    // byte[] -> string 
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

    private static String getIpv6Netmask(int prefixLength)
    {
        StringBuffer sb = new StringBuffer();
        if(prefixLength<=32){
            sb.append(intToHex((0x0FFFFFFFF*1L)<<(32-prefixLength)));
            sb.append("00000000");
            sb.append("00000000");
            sb.append("00000000");
        }else if(prefixLength<=64){
            sb.append("ffffffff");
            sb.append(intToHex((0x0FFFFFFFF*1L)<<(64-prefixLength)));
            sb.append("00000000");
            sb.append("00000000");
        }else if(prefixLength<=96){
            sb.append("ffffffff");
            sb.append("ffffffff");
            sb.append(intToHex((0x0FFFFFFFF*1L)<<(96-prefixLength)));
            sb.append("00000000");
        }else{
            sb.append("ffffffff");
            sb.append("ffffffff");
            sb.append("ffffffff");
            sb.append(intToHex((0x0FFFFFFFF*1L)<<(128-prefixLength)));
        }
        return sb.toString();
    }

    byte[] hexStringToBytes(String hexString)
    {   
        if (hexString == null || hexString.equals("")) 
        {   
            return null;   
        }   
        hexString = hexString.toUpperCase();   
        int length = hexString.length() / 2;   
        char[] hexChars = hexString.toCharArray();   
        byte[] d = new byte[length];   
        for (int i = 0; i < length; i++) 
        {   
            int pos = i * 2;   
            d[i] = (byte) (charToByte(hexChars[pos]) << 4 | charToByte(hexChars[pos + 1]));   
        }   
        return d;   
    } 

    private static String intToHex(long value) 
    {
        StringBuffer sb = new StringBuffer();
        for(int i=0;i<4;i++)
        {
            String tmp = Long.toHexString((value>>((3-i)*8)) & 0xFF);  
            if(tmp.length() < 2)
            {  
                sb.append(0);
            }  
            sb.append(tmp);
        }        
        return sb.toString();  
    }
    
    private static String bytesToHex(byte[] bytes) {  
        StringBuffer sb = new StringBuffer();  
        for(int i = 0; i < bytes.length; i++) {  
            String hex = Integer.toHexString(bytes[i] & 0xFF);  
            if(hex.length() < 2){  
                sb.append(0);  
            }  
            sb.append(hex);  
        }  
        return sb.toString();  
    }
    
    private byte charToByte(char c) 
    {
        return (byte) "0123456789ABCDEF".indexOf(c);   
    }


    

     //Packet processor for packet that be packed-in     
    private class ForwardingProcessor implements PacketProcessor 
    {
        @Override
        public void process(PacketContext context) 
        {
                //log.info("++++++++++++++++++  SEANET Mobility app(VERSION={}) receive packet in PacketProcessor!   ********",MOBILITY_VERSION);
            time_m0 = System.currentTimeMillis();
            if (context.isHandled()) 
            {
                return;
            }

            InboundPacket pkt = context.inPacket();
            Ethernet packet = pkt.parsed();         // packet in ethernet format
            if (packet == null) 
            {  
                //log.info("++++++++++++++++++  packet == null  ");
                return;
            }
            
            DeviceId switchDeviceId = pkt.receivedFrom().deviceId();
            //ByteBuffer packetco = context.inPacket().unparsed();
            //packetco.rewind();
            //byte bytes[] = new byte[packetco.remaining()];
            //packetco.get(bytes, 0, bytes.length);
            //String receivedString = bytesToHexString(bytes);
            //log.info("++++++++++++++++++ pacekt String ( len:{}   from DeviceId={} ) = {}",bytes.length,switchDeviceId,receivedString);

            // Bail if this is deemed to be a control packet.
            short pkt_type = packet.getEtherType();
            if ((pkt_type == Ethernet.TYPE_LLDP) || (pkt_type == Ethernet.TYPE_BSN))
            {
                //log.info("++++++++++++++++++  packet == TYPE_LLDP or TYPE_BSN.  return ");
                return;
            }

            if(pkt_type == Ethernet.TYPE_IPV4) {
                //log.info("++++++++++++++++++  packet == TYPE_IPV4.  return ");
                return;
            }
            
            //if ((pkt_type == Ethernet.TYPE_IPV6) || (pkt_type == Ethernet.TYPE_VLAN) || (pkt_type == Ethernet.TYPE_QINQ) )
            if (pkt_type == Ethernet.TYPE_IPV6)
            {
                IPv6 ipv6Packet = (IPv6) packet.getPayload();
                if(ipv6Packet==null)
                {
                    //log.info("++++++++++++++++++ ipv6 payload is null.  return");
                    return;
                }
                
                    int nextHdr = ipv6Packet.getNextHeader() & 0xff;
                    if (nextHdr == 0x11) {
                            
                            UDP udp = (UDP) ipv6Packet.getPayload();
                            int srcPort = udp.getSourcePort(); 
                            int dstPort = udp.getDestinationPort(); 
                                //log.info("++++++++++++++++++ receive udp packet with srcPort="+srcPort+"   dstPort="+dstPort);
                            if (srcPort == 0x4ee9 && dstPort == 0x4ee9) {
                                //log.info("++++++++++++++++++ Mobility app call mobilityHandler_udpCtrlMsg");
                                time_m1 = System.currentTimeMillis();
                                time_m2 = time_m1-time_m0;
                                addEntryInMobTable_Default(switchDeviceId, MobTableID_for_Ipv6, BlockID_Mob_Default_Ipv6);//chenjun++
                                time_m3 = System.currentTimeMillis();
                                addEntryInMobTable_Default(switchDeviceId, MobTableID_for_Vlan, BlockID_Mob_Default_Vlan);//chenjun++
                                time_m4 = System.currentTimeMillis();
                                addEntryInMobTable_Default(switchDeviceId, MobTableID_for_Qinq, BlockID_Mob_Default_Qinq);//chenjun++
                                time_m5 = System.currentTimeMillis();
                                time_end = time_m5-time_m0;
                                mobilityHandler_udpCtrlMsg(context); 
                                time_m6 = System.currentTimeMillis();
                            } else {
                                //log.info("++++++++++++++++++ UDP packet is NOT mobility contrl_msg !");
                                return;
                            }
                    } 
                    else if (nextHdr == 0x99) {
                        byte[] ipv6PacketByte = ipv6Packet.serialize();
                        //ip_header_protocol_type
                        byte[] protocolType = {ipv6PacketByte[6]};
                        String protocolTypeString = bytesToHexString(protocolType);
                        byte[] idprotocol = {ipv6PacketByte[40]};
                        String idprotocolString = bytesToHexString(idprotocol);     
                        //tackle with the M1
                        //ipv6Packet.getNextHeader()?
                        if (protocolTypeString.equals(FLAG_SEANET_HEAD) && idprotocolString.equals(FLAG_SEANET_MOB_M1)) 
                        {
                            log.info("++++++++++++++++++ Mobility app call mobilityHandler_M1");
                            mobilityHandler_M1(context);
                        }
                        else
                        {
                            //log.info("++++++++++++++++++ unknown seanet packet (NOT M1) ");
                            return;
                        }
            }
            else
            {
                //log.info("++++++++++++++++++ unknown NextHeader ({})",nextHdr);
                return;
            }
        }
    }

    public void mobilityHandler_M1(PacketContext context) {
        //log.info("++++++++++++++++++  received  the M1 message (MOBILITY_VERSION={}) ****************************",MOBILITY_VERSION);
        ConnectPoint connectPoint = context.inPacket().receivedFrom(); //the switch where the packet packeted_in
        DeviceId deviceId = connectPoint.deviceId();
        Ethernet packet = context.inPacket().parsed();
        IPv6 ipv6Packet = (IPv6) packet.getPayload();
        byte[] ipv6PacketByte = ipv6Packet.serialize();

        //ip_header_protocol_type
        byte[] protocolType = {ipv6PacketByte[6]};
        String protocolTypeString = bytesToHexString(protocolType);

        //dstIp
        byte[] destIpv6Address = ipv6Packet.getDestinationAddress();
        String dstIpv6AddressToString = bytesToHexString(destIpv6Address);
        //log.info("++++++++++++++++++ M1 dstIP = " + dstIpv6AddressToString);

        //srcIp
        byte[] srcIpv6Address = ipv6Packet.getSourceAddress();
        String srcIpv6AddressToString = bytesToHexString(srcIpv6Address);
        //srcIp: new IP of the mobile entity
        String newIpString = bytesToHexString(srcIpv6Address);

        //get the srcEid from M1
        byte[] srcEidByte = new byte[20];
        System.arraycopy(ipv6PacketByte, 44, srcEidByte, 0, 20);
        byte[] dstEidByte = new byte[20];
        System.arraycopy(ipv6PacketByte, 64, dstEidByte, 0, 20);

        String srcEidByteHexString = bytesToHexString(srcEidByte);
        String dstEidByteHexString = bytesToHexString(dstEidByte);
        //log.info("++++++++++++++++++++ M1 srcEid = " + srcEidByteHexString + "    dstEid = " + dstEidByteHexString + "    newNA = " + newIpString +"\n");

        String initFlowMetadata = newIpString;
        //send late-binding entry to the switch
        addEntryInMobTable_LateBinding(deviceId, dstEidByteHexString , MobEntry_dstEidMaskFull1, srcEidByteHexString, MobEntry_srcEidMaskFull1, initFlowMetadata, LATE_BIND_REASON_M1); 
        //log.info("++++++++++++++++++++ mobilityHandler_M1 Done! (MOBILITY_VERSION={})   addEntryInMobTable_LateBinding  num=3 ",MOBILITY_VERSION);
    }

    public void mobilityHandler_udpCtrlMsg(PacketContext context) {
        //log.info("++++++++++++++++++++ received  the mob control message /UDP  (MOBILITY_VERSION={})****************************",MOBILITY_VERSION);

        ConnectPoint connectPoint = context.inPacket().receivedFrom(); //the switch where the packet packeted_in
        DeviceId deviceId = connectPoint.deviceId();
        Ethernet packet = context.inPacket().parsed();
        IPv6 ipv6Packet = (IPv6) packet.getPayload();
        byte[] ipv6PacketByte = ipv6Packet.serialize();

        int messageCode = ipv6PacketByte[52];
        int messageLength = ipv6PacketByte[53];                      
        /*-------------------------------------------------------------*/
        //tackle with late binding require message (a bound of)
        /*-------------------------------------------------------------*/ 

        if(messageCode==MSG_BIND_NEW_NA_MORE)
        {
            //log.info("++++++++++++++++++++  receive THE a bound of late-binding require message (0x45)   *******");
            if(ipv6PacketByte.length<90)
            {
                //log.info("++++++++++++++++++++ message (0x45) :  the packet length is too short !!!");
                return;
            }       
            String initFlowMetadata = null;
            byte[] mobilityEid = new byte[20];
            System.arraycopy(ipv6PacketByte, 54, mobilityEid, 0, 20);
            String mobilityEidString = bytesToHexString(mobilityEid);
            byte[] mobilityNewNa = new byte[16];
            System.arraycopy(ipv6PacketByte, 74, mobilityNewNa, 0, 16);
            String mobilityNewNaString = bytesToHexString(mobilityNewNa);
            initFlowMetadata = mobilityNewNaString;
            //addEntryInMobTable_Special_LateBinding(deviceId, MobEntry_srcEidFull0, MobEntry_srcEidMaskFull0, mobilityEidString, MobEntry_dstEidMaskFull1, initFlowMetadata, MSG_BIND_NEW_NA_MORE); 
            if (ipv6PacketByte.length<126) 
            {
                //log.info("++++++++++++++++++++ message (0x45) :  NO communicate node has moved  *******");
                //return;       
            }
            else
            {
                int comNumReal = 0; 
                int comNum = 0;              
                int commuNum = (messageLength - 36)/36;
                //log.info("++++++++++++++++++++ message (0x45) :  the Number of moved communicate nodes is {}",commuNum);
                for(comNumReal = 0; comNumReal  < commuNum; comNumReal ++)
                {
                    byte[] commuEid = new byte[20];
                    System.arraycopy(ipv6PacketByte, comNum+90, commuEid, 0, 20);
                    String commuEidString = bytesToHexString(commuEid);
                    byte[] commuNewNa = new byte[16];
                    System.arraycopy(ipv6PacketByte, comNum+110, commuNewNa, 0, 16);
                    String commuNewNaString = bytesToHexString(commuNewNa); 
                    initFlowMetadata = commuNewNaString;
                    addEntryInMobTable_LateBinding(deviceId, mobilityEidString, MobEntry_srcEidMaskFull1, commuEidString, MobEntry_dstEidMaskFull1, initFlowMetadata, MSG_BIND_NEW_NA_MORE);
                    comNum += 36;   
                }
            }
        }


        /*-------------------------------------------------------------*/
        //tackle with the listen message 
        /*-------------------------------------------------------------*/

        else if(messageCode==MSG_LISTEN_BX)
        {
            //log.info("++++++++++++++++++++ received the listen message (0x43)    ******");

            if(ipv6PacketByte.length<90)
            {
                //log.info("++++++++++++++++++++ message (0x43) : the packet is too short !!!");
                return;
            }
            else
            {
                byte[] mobilityEid = new byte[20];
                System.arraycopy(ipv6PacketByte, 54, mobilityEid, 0, 20);
                String mobilityEidString = bytesToHexString(mobilityEid);
                byte[] mobilityNewNa = new byte[16];
                System.arraycopy(ipv6PacketByte, 74, mobilityNewNa, 0, 16);
                String mobilityNewNaString = bytesToHexString(mobilityNewNa);
                String initFlowMetadata = mobilityNewNaString;
                addEntryInMobTable_Listen(deviceId, MobEntry_srcEidFull0, MobEntry_srcEidMaskFull0, mobilityEidString, MobEntry_dstEidMaskFull1, initFlowMetadata);
                //log.info("++++++++++++++++++++ listen message (0x43) : mobilityEid = {} , NewNa={}.   send table entry done!",mobilityEidString,mobilityNewNaString);
            }
        }
        
        /*-------------------------------------------------------------*/
        //tackle with the late binding require message (only one)
        /*-------------------------------------------------------------*/
        
        else if(messageCode==MSG_BIND_NEW_NA)
        {
            log.info("++++++++++++++++++++ received the listen late binding require table entry [ only one]  (0x44)  ********");
            int comNum = 0;
            int comNumReal = 0; 
            if(ipv6PacketByte.length<110)
            {
                log.info("++++++++++++++++++++ late binding message (0x44) : the packet length is wrong !!!");
                return;
            }
            byte[] mobilityEid = new byte[20];
            System.arraycopy(ipv6PacketByte, 54, mobilityEid, 0, 20);
            String mobilityEidString = bytesToHexString(mobilityEid);
            byte[] mobilityNewNa = new byte[16];
            System.arraycopy(ipv6PacketByte, 74, mobilityNewNa, 0, 16);
            String mobilityNewNaString = bytesToHexString(mobilityNewNa);
            byte[] commuEidByte = new byte[20];
            System.arraycopy(ipv6PacketByte, 90, commuEidByte, 0, 20);
            String commuEidString = bytesToHexString(commuEidByte);
            String initFlowMetadata = mobilityNewNaString;
            addEntryInMobTable_LateBinding(deviceId, commuEidString, MobEntry_dstEidMaskFull1, mobilityEidString, MobEntry_srcEidMaskFull1, initFlowMetadata, MSG_BIND_NEW_NA);
            //log.info("++++++++++++++++++++ late binding message (0x44) : mobilityEid={}, commuEid={} , NewNa={}.  send table entry done!",mobilityEidString,commuEidString,mobilityNewNaString);
        }
                                     
        /*-------------------------------------------------------------*/
        /*   unknown msg type   */
        /*-------------------------------------------------------------*/
        
        else
        {
            log.info("++++++++++++++++++++ udpCtrlMsg other packet  (unknown msg type)   **************************");
            //return;
        }
        

    }
}
    
    

    
}

       