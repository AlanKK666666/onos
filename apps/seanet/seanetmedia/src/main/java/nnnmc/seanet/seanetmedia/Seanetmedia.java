/*
 * Copyright 2019-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package nnnmc.seanet.seanetmedia;

import nnnmc.seanet.seanetmedia.HexUtil;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.seaepGlobalNA;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SEAEP_GLOBAL_NA_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.seaepGlobalPort;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SEAEP_GLOBAL_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.seaepLevel1NA;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SEAEP_LEVEL1_NA_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.seaepLevel1Port;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SEAEP_LEVEL1_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.seaepLevel2NA;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SEAEP_LEVEL2_NA_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.seaepLevel2Port;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SEAEP_LEVEL2_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.seaepLevel3NA;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SEAEP_LEVEL3_NA_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.seaepLevel3Port;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SEAEP_LEVEL3_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.startCheckDueTimer;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.START_CHECKDUETIMER_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.checkDueInterval;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.CHECK_DUEINTERVAL_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.checkJoinHeartBeat;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.CHECK_JOINHEARTBEAT_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.joinDueTime;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.JOIN_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.checkSourceHeartBeat ;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.CHECK_SOURCEHEARTBEAT_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.sourceDueTime;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.SOURCE_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.checkGraft;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.CHECK_GRAFT_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.graftDueTime;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.GRAFT_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.checkGraftAck;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.CHECK_GRAFTACK_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.graftAckDueTime;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.GRAFTACK_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.startPrintTimer;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.START_PRINTIMER_DEFAULT_VALUE;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.printInterval;
import static nnnmc.seanet.seanetmedia.OsgiPropertyConstants.PRINT_INTERVAL_DEFAULT_VALUE; 		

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
//import org.onosproject.mastership.MastershipEvent;
//import org.onosproject.mastership.MastershipListener;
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
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.criteria.Criterion.Type;

import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.IndexTableId;

import org.onosproject.net.Host;
import org.onosproject.net.HostLocation;

import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.packet.*;
import org.onosproject.net.PortNumber;

import org.onlab.packet.Data;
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
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Dictionary;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.Timer;  
import java.util.TimerTask;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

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
import org.onosproject.pof.InstructionTreatment;
import nnnmc.seanet.controller.api.FibService;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static org.onlab.util.Tools.groupedThreads;


/**
 * Skeletal ONOS application component.
 */
@Component(immediate = true, 
		property = {
})
public class Seanetmedia {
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
    protected DeviceFlowTableService deviceFlowTableService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected FlowRuleStore store;

    private ApplicationId appId;
	
	private ExecutorService executor;
	private ScheduledExecutorService scheduledExecutor;
    
    private NodeId local;

	private final InternalDeviceListener deviceListener = new InternalDeviceListener();
	//private final InternalMastershipListener mastershipListener = new InternalMastershipListener();
	private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
	private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();
	private final InternalFlowRuleListener flowRuleListener = new InternalFlowRuleListener();
    private final MulticastPacketProcessor processor = new MulticastPacketProcessor();
    
    //private FlowManager flowManager = null;
    private static final String SEANETMEDIA_VERSION = "3.5";

    private static final int SeacastTableID_for_Ipv6 = 4;
    private static final int SeacastTableID_for_Vlan = 14;
    private static final int SeacastTableID_for_Qinq = 24;
    private static final OFTableType SeacastTableType = OFTableType.OF_MM_TABLE;

    private static final int forwardTableId_for_Ipv6 = 6;  
    private static final int forwardTableId_for_Vlan = 16;  
    private static final int forwardTableId_for_Qinq = 26;  

	private static final int AppServTableID_for_Ipv6 = 8;
	private static final int AppServTableID_for_Vlan = 18;
	private static final int AppServTableID_for_Qinq = 28;

    private static final int Ipv6_OFFSET = 0;
    private static final int Vlan_OFFSET = 4;
    private static final int Qinq_OFFSET = 8;

	//if use all seacast tables
	private static int useallseacasttables = 4;//1-table 4,2-table14,3-table24,4 all

	//independent seanetmedia table that has no other apps
	private static final boolean onlyMuliticastInTable = true;

    private static final int Priority_Default_SeacastTable_Data_GotoFIB = 3000;//seacast data to goto RN
    private static final int Priority_Default_SeacastTable_Data = 3001;//seacast data to drop in RN
    private static final int Priority_Default_SeacastTable = 3301;//seacast control msg
	private static final int Priority_Default_AppSrvMcast = 4300;
    private static final int Priority_Default_MIN_SeacastTable_Data = 3010;//seacast data
    private static final int Priority_Default_MAX_SeacastTable_Data = 3300;
	private static int priority_seacastentry = Priority_Default_MIN_SeacastTable_Data;//3010<priority_seacastentry<Priority_Default_MAX_SeacastTable_Data

	private String appServTable_inPutPort = "0000";
    private String appServTable_inPutPortMask = "0000";
    private String appServTable_ethDst = "000000000000";
    private String appServTable_ethDstMask = "000000000000";
    private String appServTable_ipNextHeader = "11";		/* UDP only */
    private String appServTable_ipNextHeaderMask = "FF";	

    private String IDP_header = "01";
    private String IDP_headerMask = "FF";	
	
    private static final String EMPTYEID = "00000000000000000000";
    private static final String EIDMASK = "FFFFFFFFFFFFFFFFFFFF";
    private static final String EMPTYEID160 = "0000000000000000000000000000000000000000";
    private static final String EIDEMPTYMASK160 = "0000000000000000000000000000000000000000";
    private static final String EIDMASK160 = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
	private static final String DSTIPMASK =   "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
	private static final String EMPTYIPMASK = "00000000000000000000000000000000";

    private static final int BlockID_PKTIN = 109;

	private static final short eid_len160 = 160;
	private static final short eid_len80 = 80;
	private static final short eid_len128 = 128;
	private static final short eid_len32 = 32;
	private static final short seadptype_len = 8;
	private static final short seacasttype_len = 4;
	private static final short srceid_lastbyte_len = 8;
	private static final short eidnxthdr_offset = 432;
	private static final short srceid_offset = 464;
	private static final short srceid_lastbyte_offset = 77*8;
	private static final short dsteid_offset = 464+eid_len160;
	private static final short seadptype_offset = dsteid_offset+eid_len160;
	private static final short seacasttype_offset = seadptype_offset+seadptype_len;

    private static final short DEFAULT_TABLE_SIZE160 = 1;

    private static final short SEND_APPSERVICETABLE = 1;

    private int tableSize = 1024*64;
	
	private static final short MAX_INSTRUCTIONNUM = 200;
	
	//static seacast data entries
	private static int addstaticseacastdataentries = 0;
	private static int addstaticseacastdataentries_remove = 0;//don't remove entries
	private static int addstaticseacastdataentries_invlan = 0;//don't add in table 4銆�24 
	private static int staticseacastdataeidbegin = 1;
	private static int staticseacastdataeidnum = 1;

	//usedeviceip
	private static boolean ifusedeviceip = true;

	//seacast protocol
	private static byte IPPROTO_UDP = (byte)0x11;
	private static byte IPPROTO_EID = (byte)0x99;
	private static byte EIDPROTO_SEADP = (byte)0x01;
	/*
	uint8_t next_hdr;
	uint8_t hdr_len;
	uint16_t attr;
	struct eid_addr src_eid;
	struct eid_addr dst_eid;
	*/
	private static short EID_HEADER_LEN = 1+1+2+20+20;
	/*	
	  uint8_t type : 4, pflag : 4;
	#elif __BYTE_ORDER == __LITTLE_ENDIAN
	  uint8_t pflag : 4, type : 4;
	#endif
	  uint8_t reserved;
	  uint16_t cksum;
	  */
	private static short SEACAST_LEN = 1+1+1+2;

	private static String PACKETIN_PORT_STR = "D903";//55555

	private FlowRuleCache seacastdataiblockSentCache=new FlowRuleCache();
	private FlowRuleCache seacastdataiblockInstalledCache=new FlowRuleCache();

	private FlowRuleCache instructionBlockSentCache=new FlowRuleCache();
	private FlowRuleCache instructionBlockInstalledCache=new FlowRuleCache();
	
	private FlowRuleCache flowEntrySentCache=new FlowRuleCache();
	
	private FlowRuleCache tableSentCache=new FlowRuleCache();
	private FlowRuleCache tableInstalledCache=new FlowRuleCache();

	private FlowRuleCache dropInstuctionCache=new FlowRuleCache();

	//seacast data delete entries
    private Set<FlowRule> datadeleteentryStoreList = new HashSet<FlowRule>();

	//deviceid,deviceip
	private Map<DeviceId,String> deviceipmap = new ConcurrentHashMap<DeviceId,String>();
	private final boolean ifstaticdeviceipmap = false;
	private final boolean iflingang = false;
	private final Set<String> deviceipList = new HashSet<String>();
	
	private Map<String,Short> nxtipvlanmap = new ConcurrentHashMap<String,Short>();
	private Map<String,MacAddress> nxtipmacmap = new ConcurrentHashMap<String,MacAddress>();
	private Map<String,Long> nxtipportmap = new ConcurrentHashMap<String,Long>();

	private boolean ifusenxtipmap = false;

    //对于设备标识为DeviceId的某设备，用函数getProcessStatusByDeviceId判断fibApp是否下发过表项，下发过则调用alreadyProcessedSetAdd函数将其记录在processedDeviceIdSet中；
    //当设备下线后，调用setDefaultStatusByDeviceId函数，将该设备的DeviceId从processedDeviceIdSet中移出。以此来避免重复下发表项
    private CopyOnWriteArraySet<DeviceId> processedDeviceIdSet = new CopyOnWriteArraySet<DeviceId>();
    private synchronized void alreadyProcessedSetAdd(DeviceId deviceId) {
        processedDeviceIdSet.add(deviceId);
    }
    
    private synchronized void setDefaultStatusByDeviceId(DeviceId deviceId) {
        if(!processedDeviceIdSet.isEmpty() && processedDeviceIdSet.contains(deviceId)) {
            processedDeviceIdSet.remove(deviceId);
        }
    }
    
    private synchronized boolean getProcessStatusByDeviceId(DeviceId deviceId) {
        boolean processed = false;
        if(!processedDeviceIdSet.isEmpty() && processedDeviceIdSet.contains(deviceId)) {
            processed = true;
        }

        return processed;
    }   
	
    private void readComponentConfiguration(ComponentContext context) {
		
    }
    
    @Modified
    public void modified(ComponentContext context) {
    	readComponentConfiguration(context);
    }    	
    
    @Activate
	private void activate(ComponentContext context) {
		log.info("[seanetmedia][activate]seanetmedia Application activate version {}",SEANETMEDIA_VERSION);
        appId = coreService.registerApplication("org.onosproject.seanetmedia");
		
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/seanetmedia", "main", log));

		scheduledExecutor = Executors.newScheduledThreadPool(2);

		deviceService.addListener(deviceListener);
		//mastershipService.addListener(mastershipListener);
		deviceFlowTableService.addListener(deviceFlowTableListener);
		flowRuleService.addListener(flowRuleListener);		
		interfaceService.addListener(interfaceListener);	
		
		local = clusterService.getLocalNode().id();

		instructionBlockSentCache.clear();
		instructionBlockInstalledCache.clear();
		flowEntrySentCache.clear();
		tableSentCache.clear();
		tableInstalledCache.clear();
		seacastdataiblockSentCache.clear();
		seacastdataiblockInstalledCache.clear();
		dropInstuctionCache.clear();

		nxtipportmap.clear();
		nxtipmacmap.clear();
		nxtipvlanmap.clear();
		deviceipmap.clear();
		
        componentConfigService.registerProperties(getClass());        
		modified(context);

		
        //Send flow tables to the switches that have been connected		
        for (Device device : deviceService.getAvailableDevices()) {
        	if(device.id().toString().startsWith("pof")) {

                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) { 
                	setDefaultStatusByDeviceId(deviceId);
                	
                	buildTable(deviceId);
                	if(allMulticastTablesStored(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
                		//所有需要的Table已建立，则下发指令块
						//initializationInstructionBlock();
						addDefaultInstructionBlock(deviceId);
                	} 
                }
        	}
        } 
        
        packetService.addProcessor(processor, PacketProcessor.advisor(2000));
		
    }

    @Deactivate
	private void deactivate(ComponentContext context) {	
		packetService.removeProcessor(processor);		
		interfaceService.removeListener(interfaceListener);
        flowRuleService.removeListener(flowRuleListener);	
		//mastershipService.removeListener(mastershipListener);
		deviceFlowTableService.removeListener(deviceFlowTableListener);
        deviceService.removeListener(deviceListener);
		
		//log.debug("[seanetmedia][deactivate] {}");
		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();
			NodeId master = mastershipService.getMasterFor(deviceId);
		
			if (Objects.equals(local, master)) { 
            	if(device.id().toString().startsWith("pof")) {
					removeOldFlowRules(deviceId);

            		}
			}
		}
		
		nxtipportmap.clear();
		nxtipmacmap.clear();
		nxtipvlanmap.clear();
		deviceipmap.clear();
		
		instructionBlockSentCache.clear();
		instructionBlockInstalledCache.clear();
		flowEntrySentCache.clear();
		tableSentCache.clear();
		tableInstalledCache.clear();
		seacastdataiblockSentCache.clear();
		seacastdataiblockInstalledCache.clear();
		dropInstuctionCache.clear();
		
		componentConfigService.unregisterProperties(getClass(), false);
		//executor.shutdown();
		try { 
			List<Runnable> tasks=executor.shutdownNow();
	        List<Runnable> tasks2=scheduledExecutor.shutdownNow();
			////log.info("[seanetmedia] tasks.size = {},{}",tasks.size(),tasks2.size());
		} catch (Exception e) {	
			////log.info("error: " + e);  
			executor.shutdownNow();
			scheduledExecutor.shutdownNow();  
		}  

        ////log.info("[seanetmedia][deactivate]Multicast Application Stopped");
    }

	//Initialize seacast default instruction blocks
	private void addDefaultInstructionBlock(DeviceId deviceId){
		//log.debug("[seanetmedia]addDefaultInstructionBlock {} start",deviceId);	
		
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
			dropInstuctionCache.add(blockFlowRule);
		}

		/*
		//addGotoAEInstructionBlock
		{
			FlowRule blockFlowRule = buildGotoAEInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}*/
		
		//addGotoFIBInstructionBlock
		{
			FlowRule blockFlowRule = buildGotoTableInstructionBlock(deviceId,forwardTableId_for_Ipv6);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}
		{
			FlowRule blockFlowRule = buildGotoTableInstructionBlock(deviceId,forwardTableId_for_Vlan);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}
		{
			FlowRule blockFlowRule = buildGotoTableInstructionBlock(deviceId,forwardTableId_for_Qinq);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}
		/*
		//addeleteVlanGotoAEBlock
		{
			FlowRule blockFlowRule = buildDeleteVlanGotoAEInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}*/

		//buildDefaultControlInstructionBlock
		if(useallseacasttables==1||useallseacasttables==4){
			FlowRule blockFlowRule = buildDefaultControlInstructionBlock(deviceId,SeacastTableID_for_Ipv6);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//buildDefaultControlInstructionBlock-vlan
		if(useallseacasttables==2||useallseacasttables==4){
			FlowRule blockFlowRule = buildDefaultControlInstructionBlock(deviceId,SeacastTableID_for_Vlan);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//buildDefaultControlInstructionBlock-Qinq
		if(useallseacasttables==3||useallseacasttables==4){
			FlowRule blockFlowRule = buildDefaultControlInstructionBlock(deviceId,SeacastTableID_for_Qinq);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//log.debug("[seanetmedia]addDefaultInstructionBlock {} end",deviceId);	
	}
	
    //Initialize the entries
    private void initializationInstructionBlock() {
		//log.debug("[seanetmedia][initialization]  getAvailableDevices, start default instruction blocks......");
        for (Device device : deviceService.getAvailableDevices()) 
        {
            DeviceId deviceId = device.id();           
            NodeId master = mastershipService.getMasterFor(deviceId);

			////log.debug("[seanetmedia][initialization]  getAvailableDevices, start default instruction blocks......{}",deviceId);
			
            if (Objects.equals(local, master)) 
            {            	
            
				if(device.id().toString().startsWith("pof")) {
					////log.debug("[seanetmedia][initialization]  start sendseacasttable instruction blocks......{}",deviceId);
					addDefaultInstructionBlock(deviceId);
            	}
            }    
			
			////log.debug("[seanetmedia][initialization]  getAvailableDevices, add default instruction blocks end......{} ",deviceId);
        }  
		////log.debug("[seanetmedia][initialization]  getAvailableDevices, start default instruction blocks end");

	}

	//add entry in table 8/18/28	blockId=toae: mfib ; blockId=pkt-in: control msg
	private void updateAppServEntryByInterface(Interface intf,boolean isAdded){
		DeviceId deviceId=intf.connectPoint().deviceId();
		List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
		if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
			for (int i = 0; i < intfIpAddresses.size(); i++) {
				IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
				if (ipAddress.isIp6()) {
					Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
					String ipv6Dst = HexUtil.bytesToHexString(ip6Prefix.address().toOctets());
					String ipv6DstMask = Util.getIpv6Netmask(ip6Prefix.prefixLength());
					int tableId = AppServTableID_for_Ipv6;
					for(int j=0;j<3;j++){
						if(j==0)
							tableId = AppServTableID_for_Ipv6;
						else if(j==1)
							tableId = AppServTableID_for_Vlan;
						else if(j==2)
							tableId = AppServTableID_for_Qinq;
						if (isAdded) {
							//log.debug("[seanetmedia][onInterfaceAddedOrRemoved] add entrys......");
							//packetin
							addSeacastAppServDefaultEntry(deviceId, tableId, BlockID_PKTIN, ipv6Dst, ipv6DstMask, PACKETIN_PORT_STR, "FFFF" , PACKETIN_PORT_STR, "FFFF", Priority_Default_AppSrvMcast);
						}
						else{
							//log.debug("[seanetmedia][onInterfaceAddedOrRemoved] remove entrys......");
							//packetin
							removeSeacastAppServDefaultEntry(deviceId, tableId, BlockID_PKTIN, ipv6Dst, ipv6DstMask, PACKETIN_PORT_STR, "FFFF" , PACKETIN_PORT_STR, "FFFF", Priority_Default_AppSrvMcast);
						}
					}
				}
			}
		}
	}

	private void initializeAppServEntry(DeviceId deviceId){
		Set<Interface> intfs = interfaceService.getInterfaces();
		for (Interface intf : intfs) {
			if (intf.connectPoint().deviceId().equals(deviceId)) {	
				updateAppServEntryByInterface(intf,true);
				}
			}
	}
	
	//add entry in table 8/18/28	blockId=toae: mfib ; blockId=pkt-in: control msg
	private void addSeacastAppServDefaultEntry(DeviceId deviceId, int tableId,int blockId, String ipv6Dst, String ipv6DstMask, String udpSrcPort, String udpSrcPortMask, String udpDstPort, String udpDstPortMask, int priority){
	
		short offset=Ipv6_OFFSET;
		if(tableId==AppServTableID_for_Vlan){
			offset=Vlan_OFFSET;
		}else if(tableId==AppServTableID_for_Qinq){
			offset=Qinq_OFFSET;
		}
	
		// construct treatment
		OFMatchXSelector selector = new OFMatchXSelector();
			
		selector.addOFMatchX("INPUT_PORT",FieldId.INPORT, (short)0, (short)16, appServTable_inPutPort, appServTable_inPutPortMask);
		selector.addOFMatchX("ETH_DST",FieldId.PACKET, (short)0, (short)48, appServTable_ethDst, appServTable_ethDstMask);
		selector.addOFMatchX("IP_NEXT_HEADER",FieldId.PACKET, (short)(160+offset*8), (short)8, appServTable_ipNextHeader, appServTable_ipNextHeaderMask);
		selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (short)(38*8+offset*8), (short)(16*8), ipv6Dst, ipv6DstMask);
		selector.addOFMatchX("UDP_SRC_PORT",FieldId.PACKET, (short)(54*8+offset*8), (short)(2*8), udpSrcPort, udpSrcPortMask);
		selector.addOFMatchX("UDP_DST_PORT",FieldId.PACKET, (short)(56*8+offset*8), (short)(2*8), udpDstPort, udpDstPortMask);
	
		
		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
		////log.debug("123[seanetmedia][addSeacastAppServDefaultEntry] table {} blockId{}",tableId,blockId);
		long blockCookie = 0;

		blockCookie = buildPacketInInstructionBlock(deviceId).id().value();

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

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);
		//log.info("[seanetmedia][addSeacastAppServDefaultEntry] in the deviceId={} table {} end!	,flowEntrySentCache.size(deviceId) is {}",deviceId,tableId,flowEntrySentCache.size(deviceId));
	}
	
	//remove entry in table 8/18/28	blockId=toae: mfib ; blockId=pkt-in: control msg
	private void removeSeacastAppServDefaultEntry(DeviceId deviceId, int tableId,int blockId, String ipv6Dst, String ipv6DstMask, String udpSrcPort, String udpSrcPortMask, String udpDstPort, String udpDstPortMask, int priority){
		short offset=Ipv6_OFFSET;
		if(tableId==AppServTableID_for_Vlan){
			offset=Vlan_OFFSET;
		}else if(tableId==AppServTableID_for_Qinq){
			offset=Qinq_OFFSET;
		}
	
		// construct treatment
		OFMatchXSelector selector = new OFMatchXSelector();
			
		selector.addOFMatchX("INPUT_PORT",FieldId.INPORT, (short)0, (short)16, appServTable_inPutPort, appServTable_inPutPortMask);
		selector.addOFMatchX("ETH_DST",FieldId.PACKET, (short)8, (short)48, appServTable_ethDst, appServTable_ethDstMask);
		selector.addOFMatchX("IP_NEXT_HEADER",FieldId.PACKET, (short)(160+offset*8), (short)8, appServTable_ipNextHeader, appServTable_ipNextHeaderMask);
		selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (short)(38*8+offset*8), (short)(16*8), ipv6Dst, ipv6DstMask);
		selector.addOFMatchX("UDP_SRC_PORT",FieldId.PACKET, (short)(54*8+offset*8), (short)(2*8), udpSrcPort, udpSrcPortMask);
		selector.addOFMatchX("UDP_DST_PORT",FieldId.PACKET, (short)(56*8+offset*8), (short)(2*8), udpDstPort, udpDstPortMask);
	
		
		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
		////log.debug("123[seanetmedia][removeSeacastAppServDefaultEntry] table {} blockId{}",tableId,blockId);
		long blockCookie = 0;

		blockCookie = buildPacketInInstructionBlock(deviceId).id().value();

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
        //flowEntrySentCache.add(flowRule);//app service entries can't be deleted
		//log.debug("[seanetmedia][removeSeacastAppServDefaultEntry] in the deviceId={} table {} end!	cookie is {}",deviceId,tableId,blockCookie);
	}

	private void onDefaultBlocksAddedByDevice(DeviceId deviceId) {
		try {
			//used for packetin
			initializeAppServEntry(deviceId);
		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}

	private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {
		//log.debug("[seanetmedia]buildPacketInInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
    	
    	instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
    	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);
    	
		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[seanetmedia]buildPacketInInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}
	
	private FlowRule buildDropInstructionBlock(DeviceId deviceId) {
		//log.debug("[seanetmedia]buildDropInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
    	
    	instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
    	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[seanetmedia]buildDropInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}
	
	private FlowRule buildGotoAEInstructionBlock(DeviceId deviceId) {
		//log.debug("[seanetmedia]buildGotoAEInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
    	
    	instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8))));
    	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[seanetmedia]buildGotoAEInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}
	
	private FlowRule buildGotoTableInstructionBlock(DeviceId deviceId, int gotoTableId) {
		//log.debug("[seanetmedia]buildGotoTableInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
    	
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
    	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[seanetmedia]buildGotoTableInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildDeleteVlanGotoAEInstructionBlock(DeviceId deviceId) {
		//log.debug("[seanetmedia]buildDeleteVlanBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
    	
		instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12*8),(4*8)));
    	instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, new OFMatch20(FieldId.FLOW_METADATA, (17*8), (4*8))));
    	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[seanetmedia]buildDeleteVlanBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}

	
	//If(SEAdp type==0x21||0x24)//Register/graft
	//Packetin
	//If(SEAdp type==0x25||0x26)//graft-ack/prune
	//Drop
	private FlowRule buildDefaultControlInstructionBlock(DeviceId deviceId,int tableId) {
		//log.debug("[seanetmedia]buildDeleteVlanBlock({}) start",deviceId);
		short offset=Ipv6_OFFSET;
		int fibtableid=forwardTableId_for_Ipv6;
		if(tableId==SeacastTableID_for_Vlan){
			offset=Vlan_OFFSET;
			fibtableid=forwardTableId_for_Vlan;
		}else if(tableId==SeacastTableID_for_Qinq){
			offset=Qinq_OFFSET;
			fibtableid=forwardTableId_for_Qinq;
		}

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
    	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //br
        OFMatch20 ofMatch20_seadptype = new OFMatch20(FieldId.PACKET, (short)(offset*8+seadptype_offset), (short)seadptype_len);
        OFMatch20 ofMatch20_metadata = new OFMatch20(FieldId.FLOW_METADATA,(short)0,(short)seadptype_len);

		//write metadata
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(ofMatch20_metadata,ofMatch20_seadptype));   
		//instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.FLOW_METADATA, (short)0, (short)(8)),"12"));
		//instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short)(offset*8+seadptype_offset), (short)seadptype_len),"21"));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x21));//register,packetin
		//If(SEAdp type==0x21||0x24)//Register/graft
		//Packetin
    	instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x24));//graft,packetin	
		//If(SEAdp type==0x21||0x24)//Register/graft
		//Packetin
    	instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x25));//graft-ack,drop
		//If(SEAdp type==0x25||0x26)//graft-ack/prune
		//Drop
    	instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x26));//prune,drop
		//If(SEAdp type==0x25||0x26)//graft-ack/prune
		//Drop
    	instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        //default goto table 
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));

		
    	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[seanetmedia]buildDeleteVlanBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}
	
	private void buildTable(DeviceId deviceId){
    	//log.debug("[seanetmedia]{}  buildTable begin",deviceId);
    	    	
        //seadp table 
    	{
    		FlowRule table4 = buildIpv6SeadpTable(deviceId,SeacastTableID_for_Ipv6,0);//ipv6
    		tableSentCache.add(table4);
        	
        	FlowRule table14 = buildIpv6SeadpTable(deviceId,SeacastTableID_for_Vlan,4);//vlan+ipv6
        	tableSentCache.add(table14);
        	
        	FlowRule table24 = buildIpv6SeadpTable(deviceId,SeacastTableID_for_Qinq,8);//qinq+ipv6  
        	tableSentCache.add(table24);
        	//log.debug("[seanetmedia]buildIpv6SeadpTable {} end",deviceId);
    	}
    	   	
        //ipv6 application table
    	{
    		FlowRule table8 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Ipv6,0);
    		tableSentCache.add(table8);
        	
        	FlowRule table18 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Vlan,4);
        	tableSentCache.add(table18);
        	
        	FlowRule table28 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Qinq,8);
        	tableSentCache.add(table28);
            //log.debug("[seanetmedia]buildIpv6ApplicationTable {} end",deviceId);
    	}   	

	}

	private FlowRule buildIpv6SeadpTable(DeviceId deviceId,int tableId,int offset){
    	//log.debug("[seanetmedia]buildIpv6SeadpTable {} {} {} begin",deviceId,tableId,offset);
		
		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+38*8, 16*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+54*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+77*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+78*8, 16*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+94*8, 4*8);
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
    	//log.debug("[seanetmedia]buildIpv6ApplicationTable {} {} {} begin",deviceId,tableId,offset);
		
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
    
    //if ip is changed, this function should be called
    private void onInterfaceAddedOrRemoved(Interface intf, boolean isAdded) {		
		updateAppServEntryByInterface(intf,isAdded);
    }
	
	private boolean allMulticastTablesStored(DeviceId deviceId) {
		//log.debug("[seanetmedia]allMulticastTablesStored, tableSentCache.size({})={}.",deviceId,tableSentCache.size(deviceId));
	//		tableSentCache.size(deviceId) == 12
			
		boolean tableStored = false;
		int count = 0;
			
		try {
			if(tableSentCache.size(deviceId) == 0) {
				//log.debug("[seanetmedia]getMulticastTableStoreByDeviceId({}).isEmpty()!",deviceId);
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

	private boolean allMulticastTablesInstalled(DeviceId deviceId) {
		//log.debug("[seanetmedia]allMulticastTablesInstalled, tableInstalledCache.size({})={}.",deviceId,tableInstalledCache.size(deviceId));
		//		tableInstalledCache.size(deviceId) == 12
			
		boolean tableInstalled = false;
			
		if(tableSentCache.size(deviceId) == 0) {
			//log.debug("[seanetmedia]allMulticastTablesInstalled tableSentCache.size(deviceId) == 0!",deviceId);
			return false;
		}
		tableInstalled = tableSentCache.contrains(tableInstalledCache, deviceId);
			
		return tableInstalled;
		}
	
	private boolean allDefaultInstructionBlocksInstalled(DeviceId deviceId) {
		//log.debug("[seanetmedia]allDefaultInstructionBlocksInstalled, instructionBlockInstalledCache.size({})={}.",deviceId,instructionBlockInstalledCache.size(deviceId));
    	
    	boolean instructionBlockInstalled = false;
    	
    	if(instructionBlockSentCache.size(deviceId) == 0) {
			//log.debug("[seanetmedia]instructionBlockSentCache.size({}) == 0!",deviceId);
			return false;
		}
    	instructionBlockInstalled = instructionBlockSentCache.contrains(instructionBlockInstalledCache, deviceId);
		//log.debug("[seanetmedia]allDefaultInstructionBlocksInstalled instructionBlockInstalled:{}",instructionBlockInstalled);

    	return instructionBlockInstalled;
    }
	
	private boolean allseacastdataInstructionBlocksInstalled(DeviceId deviceId) {
		//log.debug("[seanetmedia]allInstructionBlocksInstalled, seacastdataiblockSentCache.size({})={}.",deviceId,seacastdataiblockSentCache.size(deviceId));
    	
    	boolean instructionBlockInstalled = false;
    	
    	if(seacastdataiblockSentCache.size(deviceId) == 0) {
			//log.debug("[seanetmedia]allInstructionBlocksInstalled seacastdataiblockSentCache.size({}) == 0!",deviceId);
			return false;
		}
    	instructionBlockInstalled = seacastdataiblockSentCache.contrains(seacastdataiblockInstalledCache, deviceId);
		//log.debug("[seanetmedia]allInstructionBlocksInstalled instructionBlockInstalled:{}",instructionBlockInstalled);

    	return instructionBlockInstalled;
    }

	//DeviceListener for device off line
    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
        	DeviceId deviceId = event.subject().id();
			//log.debug("[seanetmedia][DeviceListener] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
            switch (event.type()) {
				 case DEVICE_AVAILABILITY_CHANGED:
				{
					if(!deviceService.isAvailable(deviceId)) {
						executor.execute(() -> {											
							log.debug("[seanetmedia]device off line,deviceid:{}",deviceId);
							removeOldFlowRules(deviceId);
							//log.debug("[seanetmedia]DeviceListener removeoldflowrules end...");
							
							instructionBlockSentCache.remove(deviceId); 
							seacastdataiblockSentCache.remove(deviceId);
							instructionBlockInstalledCache.remove(deviceId); 
							seacastdataiblockInstalledCache.remove(deviceId);
							
							flowEntrySentCache.remove(deviceId);
							tableSentCache.remove(deviceId); 
							tableInstalledCache.remove(deviceId);
							dropInstuctionCache.remove(deviceId);
							
							setDefaultStatusByDeviceId(deviceId);
							//log.debug("[seanetmedia]DeviceListener end...");
							//log.debug("[seanetmedia] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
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
				int tableId = rule.tableId(); 
				DeviceId deviceId = rule.deviceId();
				//if(tableId!=SeacastTableID_for_Ipv6||tableId!=SeacastTableID_for_Vlan||tableId!=SeacastTableID_for_Qinq)
					//return;
				//////log.info("event.type(){},tableId{},deviceId:{}\n",event.type(),tableId,deviceId);
				switch (event.type()) {
					//case RULE_ADDED:
					//case RULE_UPDATED:
					case RULE_ADD_REQUESTED:
					{
						if (deviceId.toString().startsWith("pof")) {
							NodeId master = mastershipService.getMasterFor(deviceId);
							
							if(Objects.equals(local, master)) {
							switch (rule.type()) {
								case FlowRuleType.TABLE_MOD://flow table
								{
									//log.debug("[Multicast]TABLE_MOD addDefaultInstructionBlock deviceid:{},tableId:{},tableSentCache.contains(rule):{}\n",deviceId,tableId,tableSentCache.contains(rule));
									if(tableSentCache.contains(rule)) {
										tableInstalledCache.add(rule);
										//log.debug("[Multicast]allMulticastTablesInstalled({})={}, instructionBlockSentCache.size(deviceId)={} rule.tableId()={}.",deviceId,allMulticastTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId),rule.tableId());
										
										if(allMulticastTablesInstalled(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
											executor.execute(() -> {											
												addDefaultInstructionBlock(deviceId);
												});
											}
										}
									else{
										//log.debug("[Multicast]table wrong For Multicast App. deviceid={},rule.tableId()={},allMulticastTablesInstalled:{},instructionBlockSentCache.size(deviceId):{}",deviceId,rule.tableId(),allMulticastTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId));
									}
									}
									break;
								case FlowRuleType.INSTRUCTION_BLOCK_MOD://instruction block
								{
									
									//log.debug("INSTRUCTION_BLOCK_MOD deviceid:{},time:{}\n",deviceId,System.currentTimeMillis());
									executor.execute(() -> {											
									if(instructionBlockSentCache.contains(rule)) {
										//log.debug("INSTRUCTION_BLOCK_MOD instructionBlockSentCache.contains\n");
										instructionBlockInstalledCache.add(rule);
										//instructionBlockSentCache.remove(rule);
										//需要的默认指令块全部添加完毕，则下发表项
										if(allDefaultInstructionBlocksInstalled(deviceId) && (!getProcessStatusByDeviceId(deviceId))) {
											//log.debug("INSTRUCTION_BLOCK_MOD call onDefaultBlocksAddedByDevice,add default entries\n");
											executor.execute(() -> {											
												onDefaultBlocksAddedByDevice(deviceId);
											
												alreadyProcessedSetAdd(deviceId);
												//sendNeighborSEASWMsg(deviceId);
												});
											}
										}

									});
									break;
								}
								case FlowRuleType.FLOW_MOD://flow entry
								{
									TrafficSelector selector = rule.selector();
									int priority = rule.priority();

									if(isMulticastTable(tableId)==false)
										return;
									
									break;
								  }
								}
							}
							}	
						break;
						}
					}
				}
	}
		

	/* 参照fib修改：用DeviceFlowTableEvent事件代替MastershipEvent，当集群中master发生变化，app收到DeviceFlowTableEvent的ACTIVED，则清理应用自己的各个缓存set，重新走一遍流程。*/	
	/*//MastershipListener:for device on line
    private class InternalMastershipListener implements MastershipListener {
        @Override
        public void event(MastershipEvent event) {
        	DeviceId deviceId = event.subject();
			//FlowRule rule = event.subject();
			//int tableId = rule.tableId(); 
        	//log.debug("[seanetmedia][InternalMastershipListener] MastershipEvent : deviceId={}, event.type()={}, event.subject()={},tableSentCache.size(deviceId)={}.",deviceId,event.type(),event.subject(),tableSentCache.size(deviceId));
        	
            switch (event.type()) {
                case MASTER_CHANGED:
                {
					NodeId master = mastershipService.getMasterFor(deviceId);
					if(deviceId.toString().startsWith("pof")) {
						if(Objects.equals(local, master) && (tableSentCache.size(deviceId)==0)) {
							//TODO5: confirm whether to delete and reset entries and blocks...
							buildTable(deviceId);
							//log.debug("[seanetmedia][InternalMastershipListener] MastershipEvent: {} add InstructionBlock For Multicast App. allMulticastTablesStored(deviceId)={}, instructionBlockSentCache.size(deviceId)={}",deviceId,allMulticastTablesStored(deviceId),instructionBlockSentCache.size(deviceId));
							//所有Multicast App需要的Table已建立，则下发指令块
							executor.execute(() -> {											
								//log.debug("[seanetmedia]MastershipListener begin...");
								addDefaultInstructionBlock(deviceId);
								//log.debug("[seanetmedia]MastershipListener end...");
								});
					
						}
						else{
							//log.debug("[seanetmedia][InternalMastershipListener] !Objects.equals(local, master) MastershipEvent : deviceId={}, event.type()={}, event.subject()={},tableSentCache.size(deviceId)={}.",deviceId,event.type(),event.subject(),tableSentCache.size(deviceId));
							executor.execute(() -> {											
								removeOldFlowRules(deviceId);
								
								instructionBlockSentCache.remove(deviceId); 
								seacastdataiblockSentCache.remove(deviceId);
								instructionBlockInstalledCache.remove(deviceId); 
								seacastdataiblockInstalledCache.remove(deviceId);
								
								flowEntrySentCache.remove(deviceId);
								tableSentCache.remove(deviceId); 
								tableInstalledCache.remove(deviceId);
								dropInstuctionCache.remove(deviceId);
								
								setDefaultStatusByDeviceId(deviceId);
								//log.debug("[seanetmedia] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
								});
							}
					}
                    ////log.debug("[seanetmedia][InternalMastershipListener] Processed mastership event {} on {}", event.type(), event.subject());
                }
                    break;
                default:
                    break;
            }
        }
    }*/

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
			////log.info("DeviceFlowTableEvent : event={},	event.type()={}, local={}, master={}.",event.subject(),event.type(),local, master);
	
			switch (event.type()) {
			case ACTIVED:
			{
				if(deviceId.toString().startsWith("pof")) {
	
					 if (Objects.equals(local, master)) { 
						 processDeviceRoleChangedFromSlaverToMaster(deviceId);
						 buildTable(deviceId);
					 }
				}
			}
				break;
			
			default:
				break;
			}
		}
		
	private void processDeviceRoleChangedFromSlaverToMaster(DeviceId deviceId) {
	   flowEntrySentCache.remove(deviceId);
	   instructionBlockSentCache.remove(deviceId); 
	   tableSentCache.remove(deviceId); 
	   instructionBlockInstalledCache.remove(deviceId); 
	   tableInstalledCache.remove(deviceId); 
	   
	   setDefaultStatusByDeviceId(deviceId);
  
	   ////log.info("DeviceFlowTableEvent : deviceId={}, tableSentCache.size={}, flowEntrySentCache.size={}.",deviceId,tableSentCache.size(deviceId),flowEntrySentCache.size(deviceId));
	}

	
    private class InternalInterfaceListener implements InterfaceListener {
        @Override
        public void event(InterfaceEvent event) {
        	DeviceId deviceId = event.subject().connectPoint().deviceId();
        	boolean state = allDefaultInstructionBlocksInstalled(deviceId);
        	boolean seacaststate = allseacastdataInstructionBlocksInstalled(deviceId);//TODO?
        	
        	//log.debug("[seanetmedia]InterfaceEvent : deviceId={}, event.type()={}, state={}.",deviceId,event.type(),state);

        	if(!state) {
        		//log.debug("[seanetmedia]InternalInterfaceListener : state={}.",state);
        		return;
        	}
        	
        	switch (event.type()) {
            case INTERFACE_ADDED:
            {
            	onInterfaceAddedOrRemoved(event.subject(),true);            	
            }
                break;
            case INTERFACE_UPDATED:
            {
            	Interface oldIntf=event.prevSubject();
            	Interface newIntf=event.subject();
            	if(!newIntf.mac().equals(oldIntf.mac())){//TODO6:should we ignore the change of mac...
            		onInterfaceAddedOrRemoved(oldIntf,false);  
            		onInterfaceAddedOrRemoved(newIntf,true);   
            	}
            	//log.debug("[seanetmedia]INTERFACE_UPDATED");
            }
                break;
            case INTERFACE_REMOVED:
            {
            	onInterfaceAddedOrRemoved(event.subject(),false);    
            	//log.debug("[seanetmedia]INTERFACE_REMOVED");
            }
                break;
            default:
                break;
            }
        }
    }
	
    private class MulticastPacketProcessor implements PacketProcessor {

        @Override
        public void process (PacketContext context) {
            ////log.debug("[seanetmedia][MulticastPacketProcessor]SEANET Multicast app receive packet in MulticastPacketProcessor!");
            // Stop processing if the packet has been handled.
			
			if (context.isHandled()) {
                return;
            }
    		//////log.info("[seanetmedia][MulticastPacketProcessor]");
            InboundPacket pkt = context.inPacket();
            Ethernet ethPkt = pkt.parsed();
            DeviceId deviceId = pkt.receivedFrom().deviceId();
			//if(!deviceService.isAvailable(deviceId)){
				//////log.info("deviceId{} is not available",deviceId);
				//return;
				//}
            if (ethPkt == null) {
                return;
            }
			//ByteBuffer packetco = context.inPacket().unparsed();
			//byte bytes[] = new byte[packetco.remaining()];
			//packetco.get(bytes, 0, bytes.length);
			//
			//String receivedString= HexUtil.bytesToHexString(bytes);
			//short ethtype = ethPkt.getEtherType();
			
            //////log.info("[seanetmedia][MulticastPacketProcessor]SEANET Multicast app deviceId{} receive packet in ,eth.getEtherType(){},receivedString:{}",deviceId,ethPkt.getEtherType(),receivedString);
    
            // Bail if this is deemed to be a control packet.
            if (isControlPacket(ethPkt )) {
                //////log.info("[seanetmedia][MulticastPacketProcessor] error");
                return;
            }
            
            short ethType = ethPkt.getEtherType();
            if (ethType != Ethernet.TYPE_IPV6) {
                //Don't process packet which is not IPv6 packet. 
                //////log.info("[seanetmedia][MulticastPacketProcessor] error");
                return;
            }
			
			//check: if the pkt is sent from seanetmedia table
			Optional<TableId> tableId = pkt.table();
			TableId tableidd = tableId.get();
			int tableidInt = -1;
			if(tableId.isPresent()) {
				if(tableidd instanceof IndexTableId) {
				//////log.info("+++  pkt.table().get() = "+tableidd);
				IndexTableId tid = (IndexTableId)tableidd;
				tableidInt =  tid.id().intValue();
				//////log.info("+++  tableidInt = "+tableidInt);
				if (!((tableidInt == SeacastTableID_for_Ipv6) || (tableidInt == SeacastTableID_for_Vlan) || (tableidInt == SeacastTableID_for_Qinq) 
					|| (tableidInt == AppServTableID_for_Ipv6)	|| (tableidInt == AppServTableID_for_Vlan)	|| (tableidInt == AppServTableID_for_Qinq))){
					return;
					}
				//////log.info("+++  tableidInt = "+tableidInt);
				}
			}

            IPv6 ipv6Pkt = (IPv6) ethPkt.getPayload();
            byte nextHdr = (byte) (ipv6Pkt.getNextHeader());
			//////log.info("[seanetmedia][MulticastPacketProcessor]nextHdr:{}",nextHdr);
            
            if (nextHdr == IPv6.PROTOCOL_UDP) {
                UDP udp = (UDP) ipv6Pkt.getPayload();
                int srcPort = udp.getSourcePort(); 
                int dstPort = udp.getDestinationPort(); 
            	//////log.info("[seanetmedia][MulticastPacketProcessor]SEANET Multicast app receive udp packet:"+srcPort+";dstPort:"+dstPort);
                if (srcPort == 4444 && dstPort == 4444) {
					//log.debug("[seanetmedia][MulticastPacketProcessor]SEANET Multicast app call mcastHandler:{}",System.currentTimeMillis());
					byte[] udpPacket = udp.serialize();
                    byte[] sig = new byte[udpPacket.length - 8];
                    System.arraycopy(udpPacket, 8, sig, 0, udpPacket.length - 8);
                    //ipv6UnistHandler(context);
                } else{
                	//log.debug("[seanetmedia][MulticastPacketProcessor]UDP packet which is not seacast packet!");
                }
            } else if (nextHdr == (byte)0x99) { 
            	////log.info("SEADP packet!");
            	try{
					context.block();
					////log.info("SEADP packet:{}",context.isHandled());
            	}catch (Exception e){
					context.block();
					////log.info("seacastMsgHandler error:"+e);
					}				
				return;
            }else {
            	////log.debug("[seanetmedia][MulticastPacketProcessor]IPv6 packet which is not SEANET packet!");
                //ipv6UnistHandler(context);
                return;
            }
        }

        // Indicates whether this is a control packet, e.g. LLDP, BDDP
        private boolean isControlPacket(Ethernet eth) {
            short type = eth.getEtherType();
            return type == Ethernet.TYPE_LLDP || type == Ethernet.TYPE_BSN;
        }
    } 
	       
	private int isLocalIP(DeviceId deviceId,String cmpip)
	{
		Set<Interface> intfs = interfaceService.getInterfaces();
		for (Interface intf : intfs) {
			if (intf.connectPoint().deviceId().equals(deviceId)) {
				List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
				if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
					for (int i = 0; i < intfIpAddresses.size(); i++) {
						IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
						if (ipAddress.isIp6()) {
							Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
							String ipv6Dst = HexUtil.bytesToHexString(ip6Prefix.address().toOctets());
		
							if(cmpip.equalsIgnoreCase(ipv6Dst)){
								//log.debug("[seanetmedia][isLocalIP] localip {} == cmpip {}......",ipv6Dst,cmpip);
								return 1;
								}
							}
						}
					}
				}
			}
		return 0;
	}

	private boolean isMulticastTable(int tableId) {
		boolean ret = (tableId==SeacastTableID_for_Ipv6)||(tableId==SeacastTableID_for_Vlan)||(tableId==SeacastTableID_for_Qinq)||(tableId==AppServTableID_for_Ipv6)||(tableId==AppServTableID_for_Vlan)||(tableId==AppServTableID_for_Qinq);
		return ret;
	}
	
	/*
	* When the switch is online, if you need to rebuild the table, you must first query all flowRules corresponding to the table, 
	* and then delete them. In this case, you can rebuild the table.
	*/
	private void removeOldFlowRules(DeviceId deviceId,int tableId) {   	   
		//log.debug("[seanetmedia][removeOldFlowRules] flowEntrySentCache Table{}, {} flowEntrySentCache {}!",tableId,deviceId,flowEntrySentCache.size(deviceId));
		Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);
		
		if ((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
			for(FlowRule flowRule : entryRemoveSet) {
				//log.debug("[seanetmedia][removeOldFlowRules] before rebuild the Table{}, {} removeFlowRules {}!",tableId,deviceId,flowRule);
				flowRuleService.removeFlowRules(flowRule);
			}

		} else {
				//log.debug("[seanetmedia][removeOldFlowRules] {} The original table {} is empty, no need to delete entries",deviceId,tableId);
		}
	}
          
	private void removeOldFlowRules(DeviceId deviceId) {
       	   try {
		   	   //seacast
       		   //log.debug("[seanetmedia][removeOldFlowRules] delete seacast entry");
       		   removeOldFlowRules(deviceId,SeacastTableID_for_Ipv6); 
       		   removeOldFlowRules(deviceId,SeacastTableID_for_Vlan); 
       		   removeOldFlowRules(deviceId,SeacastTableID_for_Qinq); 
			   //packetin
			   //log.debug("[seanetmedia][removeOldFlowRules] delete packetin entry");
       		   removeOldFlowRules(deviceId,AppServTableID_for_Ipv6); 
       		   removeOldFlowRules(deviceId,AppServTableID_for_Vlan); 
       		   removeOldFlowRules(deviceId,AppServTableID_for_Qinq); 
       	   }catch (Exception e) {
   			log.error(e.getMessage(),e);
   		}   	   
   	}
											  
	private Interface getOUTPort(DeviceId deviceId,IpAddress dstIpAddress){
	
		//if (ribService == null){
			//log.debug("[seanetmedia][getOUTPort] ribService is null!");
			//return null;
		//}
		/*
		Interface egressInterface=interfaceService.getInterfacesByIp(dstIpAddress)
				.stream()
				.filter(intf -> !intf.connectPoint().deviceId().equals(deviceId))
				.findFirst()
		.orElse(null);
		////log.info("deviceId:{},dstIpAddress:{},egressInterface:{}",deviceId,dstIpAddress,egressInterface);
		if(egressInterface!=null){
			////log.info("deviceId:{},dstIpAddress:{},egressInterface:{},port:{}",deviceId,dstIpAddress,egressInterface,egressInterface.connectPoint().port().toLong());
			return egressInterface;
			}*/
		/*
		Interface egressInterface = null;
		Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
		//////log.info("deviceId:{},dstIpAddress:{}",deviceId,dstIpAddress);
		for(Interface intf: intfs) {
			for(InterfaceIpAddress intfIp : intf.ipAddressesList()) {
				//加最长前缀匹配排序，选前缀最长的TODO
				if(intfIp.subnetAddress().contains(dstIpAddress)) {
					//////log.info("deviceId:{},dstIpAddress:{},egressInterface:{}",deviceId,dstIpAddress,egressInterface);
					egressInterface = intf;
				}
			}
		}
		////log.info("deviceId:{},dstIpAddress:{},egressInterface:{}",deviceId,dstIpAddress,egressInterface);
		if(egressInterface!=null)
			return egressInterface;*/

		Interface egressInterface=null;
		Host host=hostService.getHostsByIp(dstIpAddress).stream().findFirst().orElse(null);
		//////log.info("deviceId:{},dstIpAddress:{},host:{}",deviceId,dstIpAddress,host);
		if((host != null)&&(host.mac() != null)){
			HostLocation hl=host.location();
			if(hl!=null){
				DeviceId hldeviceid=hl.deviceId();
				//////log.info("deviceId:{},dstIpAddress:{},hldeviceid:{}",deviceId,dstIpAddress,hldeviceid);
				if(deviceId.equals(hldeviceid)){
					PortNumber portNumber=hl.port();
					Set<Interface> egressInterfacelist=interfaceService.getInterfacesByPort(hl);
					for(Interface intf: egressInterfacelist) {
						egressInterface = intf;
					}
					//////log.info("deviceId:{},dstIpAddress:{},port:{},mac:{},vlan:{}",deviceId,dstIpAddress,portNumber.toLong(),host.mac(),host.vlan().id());
					return egressInterface;
				}
			}
			
		}

		//dstip is not host
		//Interface egressInterface=null;
		Optional<RibEntry> route=ribService.longestPrefixMatch(deviceId, dstIpAddress); 	
		final IpAddress dstIpAddressFinal = dstIpAddress;
		//////log.info("deviceId:{},dstIpAddress:{},route:{}",deviceId,dstIpAddress,route);
		if (route.isPresent()&&(route.get().nextHop() != null)) {
			host=hostService.getHostsByIp(route.get().nextHop()).stream().findFirst().orElse(null);
			if(host.mac() != null){
				HostLocation hl=host.location();
				if(hl!=null){
					DeviceId deviceid=hl.deviceId();
					PortNumber portNumber=hl.port();
					Set<Interface> egressInterfacelist=interfaceService.getInterfacesByPort(hl);
					for(Interface intf: egressInterfacelist) {
						egressInterface = intf;
					}
					//////log.info("deviceId:{},dstIpAddress:{},port:{},mac:{},vlan:{}",deviceId,dstIpAddress,portNumber.toLong(),host.mac(),host.vlan().id());
				}
				
			}
			else if (host==null || host.mac() ==null) {
				////log.info("dstIpAddress:{},host==null || host.mac() ==null",dstIpAddress.toString());
				hostService.startMonitoringIp(dstIpAddress);
				return null;
			}
			}
		else{
			egressInterface=interfaceService.getInterfaces()
					.stream()
					.filter(intf -> intf.connectPoint().deviceId().equals(deviceId)&&(intf.ipAddressesList()
							.stream()
							.anyMatch(intfIp -> intfIp.subnetAddress().contains(dstIpAddress))))
					.findFirst().orElse(null);
			//if(egressInterface!=null)
			//////log.info("deviceId:{},dstIpAddress:{},port:{},mac:{},vlan:{}",deviceId,dstIpAddress,egressInterface.connectPoint().port().toLong(),egressInterface.mac(),egressInterface.vlan().id());
			
			}
		return egressInterface;
		
			/*			
			//Interface egressInterface=null;
			MacAddress nexthopMacAddress=null;
			
			if(route.get().nextHop() == null) {
				egressInterface=interfaceService.getInterfaces()
						.stream()
						.filter(intf -> intf.connectPoint().deviceId().equals(deviceId)&&(intf.ipAddressesList()
								.stream()
								.anyMatch(intfIp -> intfIp.subnetAddress().contains(dstIpAddress))))
						.findFirst().orElse(null);
			}else {
				egressInterface=interfaceService.getInterfaces()
						.stream()
						.filter(intf -> intf.connectPoint().deviceId().equals(deviceId)&&(intf.ipAddressesList()
								.stream()
								.anyMatch(intfIp -> intfIp.subnetAddress().contains(route.get().nextHop())||(intfIp.subnetAddress().contains(dstIpAddress))||(route.get().nextHop().isLinkLocal()))))
						.findFirst().orElse(null);
			}
			return egressInterface;
		}
		return null;*/
		/*
		
		Interface egressInterface = null;
		Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
		////log.info("deviceId:{},dstIpAddress:{}",deviceId,dstIpAddress);
		for(Interface intf: intfs) {
			for(InterfaceIpAddress intfIp : intf.ipAddressesList()) {
				//加最长前缀匹配排序，选前缀最长的TODO
				if(intfIp.subnetAddress().contains(dstIpAddress)) {
					////log.info("deviceId:{},dstIpAddress:{}",deviceId,dstIpAddress);
					egressInterface = intf;
				}
			}
		}
		return egressInterface;
		*/
	}

	
	private MacAddress getNexthopMacAddress(DeviceId deviceId,IpAddress dstIpAddress,Interface in_egressInterface){
		//////log.info("getNexthopMacAddress:{}",in_egressInterface);
		if(!deviceService.isAvailable(deviceId)){
			//log.debug("deviceId{} is not available",deviceId);
			return null;
			}
		if (ribService == null){
			//log.debug("ribService is null!");
			return null;
		}
			
		Optional<RibEntry> route=ribService.longestPrefixMatch(deviceId, dstIpAddress); 	
		final IpAddress dstIpAddressFinal = dstIpAddress;
		//////log.info("device {},dstip {}",deviceId,dstIpAddress.toString());
			
		if (route.isPresent()) {
			MacAddress nexthopMacAddress=null;
			Interface egressInterface=null;
			if(in_egressInterface==null){
				if(route.get().nextHop() == null) {
					egressInterface=interfaceService.getInterfaces()
							.stream()
							.filter(intf -> intf.connectPoint().deviceId().equals(deviceId)&&(intf.ipAddressesList()
									.stream()
									.anyMatch(intfIp -> intfIp.subnetAddress().contains(dstIpAddress))))
							.findFirst().orElse(null);
				}else {
					egressInterface=interfaceService.getInterfaces()
							.stream()
							.filter(intf -> intf.connectPoint().deviceId().equals(deviceId)&&(intf.ipAddressesList()
									.stream()
									.anyMatch(intfIp -> intfIp.subnetAddress().contains(route.get().nextHop()))))
							.findFirst().orElse(null);
				}
				}
			else{
				egressInterface=in_egressInterface;
				//if(egressInterface!=null)
					//return egressInterface.mac();
				}
			
			if(egressInterface!=null){
				//////log.info("egressInterface!=null {} {}",deviceId,dstIpAddress.toString());
				boolean isDirectLink=false;
				for(InterfaceIpAddress iip:egressInterface.ipAddressesList()){
					////log.debug("[seanetmedia][getNexthopMacAddress]egressInterface!=null {} iip:{} {}",deviceId,iip.ipAddress().toString(),dstIpAddress.toString());
					if(iip.subnetAddress().contains(dstIpAddress)){
						isDirectLink=true;
						break;
					}
				}
				//////log.info("device:{},dstip:{},isDirectLink:{}",deviceId,dstIpAddress.toString(),isDirectLink);
				
				if(isDirectLink){
					Interface nextHopInterfaceOfOtherDevice=interfaceService.getInterfacesByIp(route.get().nextHop())
							.stream()
							.filter(intf -> !intf.connectPoint().deviceId().equals(deviceId))
							.findFirst().orElse(null);
					
					if(nextHopInterfaceOfOtherDevice!=null){
						//pofsw
						nexthopMacAddress=nextHopInterfaceOfOtherDevice.mac();				
						//log.debug("nextHopInterfaceOfOtherDevice!=null,device {},dstip{},nexthopMacAddress:{}",deviceId,dstIpAddress.toString(),nexthopMacAddress.toStringNoColon());
					}else{ 
						//gw but not POFSW
						Host host=hostService.getHostsByIp(dstIpAddress).stream().findFirst().orElse(null);
						if (host==null){
							////////log.info("dstIpAddress:{},host==null",dstIpAddress.toString());
							}
						else
							if(host.mac() ==null){
								////log.info("dstIpAddress:{},host.mac()==null",dstIpAddress.toString());
								}
						if (host==null || host.mac() ==null) {
							////log.info("dstIpAddress:{},host==null || host.mac() ==null",dstIpAddress.toString());
							hostService.startMonitoringIp(dstIpAddress);
							return null;
						} else {
							nexthopMacAddress=host.mac();
							////log.info("nexthopMacAddress:{}",nexthopMacAddress.toStringNoColon());
						}
					}
				}
				else{
					//////log.info("isDirectLink==false,device {},dstip{}",deviceId,dstIpAddress.toString());
					Interface nextHopInterface=interfaceService.getInterfacesByIp(route.get().nextHop()).stream().findFirst().orElse(null);
					if(nextHopInterface!=null){
						//log.debug("nextHopInterface!=null dstIpAddress:{}",dstIpAddress);
						//pofsw
						nexthopMacAddress=nextHopInterface.mac();				
					}else{							
						//gw but not POFSW
						Host host=hostService.getHostsByIp(route.get().nextHop()).stream().findFirst().orElse(null);
						//log.debug("nextHopInterface==null dstIpAddress:{}",dstIpAddress);
						if (host==null || host.mac() ==null) {
							hostService.startMonitoringIp(route.get().nextHop());
						} else {
							nexthopMacAddress=host.mac();
						}						
					}
					}
			}
			return nexthopMacAddress;
		}
		return null;
	}
	
    private void sendTo(Ethernet packet, ConnectPoint outPort) {
        sendTo(ByteBuffer.wrap(packet.serialize()), outPort);
    }

    private void sendTo(ByteBuffer packet, ConnectPoint outPort) {
        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
        builder.setOutput(outPort.port());
        packetService.emit(new DefaultOutboundPacket(outPort.deviceId(),
                builder.build(), packet));
    }

    private void sendTo(DeviceId deviceId, int tableId, ByteBuffer packet) {
		//////log.info("deviceId:{},tableid:{}",deviceId,tableId);
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
		InstructionTreatment instructionTreatment = new InstructionTreatment();
		
		instructionTreatment.addInstruction(new OFInstructionGotoTable(tableId));
		
		trafficTreatmentBuilder.extension(instructionTreatment,deviceId);	
		
		packetService.emit(new DefaultOutboundPacket(deviceId, trafficTreatmentBuilder.build(), packet));
    }

	private void sendPacketOutMsgToTable(DeviceId deviceId,int forwardTableId,byte[] srcIp,byte[] dstIp,byte ipNextHeaderType,byte[] seadpPayload) {
		//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
		MacAddress srcMac = MacAddress.ZERO;
		MacAddress dstMac = MacAddress.ZERO;
		Ethernet eth = new Ethernet();
		eth.setDestinationMACAddress(dstMac);
		eth.setSourceMACAddress(srcMac);
		eth.setEtherType(Ethernet.TYPE_IPV6);
	
		IPv6 ipv6 = new IPv6();
		ipv6.setSourceAddress(srcIp);
		ipv6.setDestinationAddress(dstIp);
		ipv6.setHopLimit((byte) 255);
		ipv6.setNextHeader(ipNextHeaderType);
	
		ipv6.setPayload(new Data(seadpPayload));
		eth.setPayload(ipv6);

		int tableid = forwardTableId_for_Ipv6;
		if(useallseacasttables==2)
			tableid = forwardTableId_for_Vlan;
		else
			if(useallseacasttables==3)
				tableid = forwardTableId_for_Qinq;
		//////log.info("deviceId:{},tableid:{},srcIp:{},dstIp:{}",deviceId,tableid,HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
		sendTo(deviceId,forwardTableId_for_Ipv6,ByteBuffer.wrap(eth.serialize()));
		//sendTo(deviceId,forwardTableId_for_Vlan,ByteBuffer.wrap(eth.serialize()));
		//sendTo(deviceId,forwardTableId_for_Qinq,ByteBuffer.wrap(eth.serialize()));
	}

	private void sendPacketOutMsg(DeviceId deviceId,MacAddress in_srcMac,byte[] srcIp,MacAddress in_dstMac,byte[] dstIp,short vlan,byte ipNextHeaderType,byte[] seadpPayload) {
		//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
		Interface outport = null;
		MacAddress srcMac = null;
		MacAddress dstMac = null;
		if(in_srcMac==null){
			try {
				//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
				InetAddress srcIpInetAddress = InetAddress.getByAddress(srcIp);
				IpAddress srcIpAddress = IpAddress.valueOf(srcIpInetAddress);
				Interface egressInterface=interfaceService.getInterfacesByIp(srcIpAddress).stream().findFirst().orElse(null);
				if(egressInterface!=null){
					srcMac = egressInterface.mac();
					//////log.info("get srcMac ok {}",srcMac.toStringNoColon());
				}
				else{
					////log.info("can't get srcmac {}",dstIp);
					return;
					}
			} catch (UnknownHostException e) {
				////log.info("can't get srcmac {}",srcIp);
				e.printStackTrace();
				return;
			}
		}

		if(in_dstMac==null){
			try {
				//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
				InetAddress dstIpInetAddress = InetAddress.getByAddress(dstIp);
				IpAddress dstIpAddress = IpAddress.valueOf(dstIpInetAddress);
				outport = getOUTPort(deviceId,dstIpAddress);
				//////log.info("outport:{}",outport);
				if(outport!=null){
					//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
					dstMac = getNexthopMacAddress(deviceId,dstIpAddress,outport);//outport.mac();
					//////log.info("get dstmac ok {}",dstMac.toStringNoColon());
					}
				else{
					////log.info("can't get dstmac {}",HexUtil.bytesToHexString(dstIp));
					return;
					}
				} catch (UnknownHostException e) {
					////log.info("can't get dstmac {}",HexUtil.bytesToHexString(dstIp));
					e.printStackTrace();
					return;
				}
			}

		//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
		Ethernet eth = new Ethernet();
		eth.setDestinationMACAddress(dstMac);
		eth.setSourceMACAddress(srcMac);
		eth.setEtherType(Ethernet.TYPE_IPV6);
		if(vlan==-1){
			if(outport.vlan().id() != Ethernet.VLAN_UNTAGGED) 
				eth.setVlanID(outport.vlan().id());
			}
		else{
			eth.setVlanID(vlan);
			}
		//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
	
		IPv6 ipv6 = new IPv6();
		ipv6.setSourceAddress(srcIp);
		ipv6.setDestinationAddress(dstIp);
		ipv6.setHopLimit((byte) 255);
		ipv6.setNextHeader(ipNextHeaderType);
	
		ipv6.setPayload(new Data(seadpPayload));
		eth.setPayload(ipv6);

		sendTo(eth, outport.connectPoint());
	}

	private void sendUDPPacketOutMsgToTable(DeviceId deviceId,int tableid,MacAddress in_srcMac,byte[] srcIp,MacAddress in_dstMac,byte[] dstIp,byte hopLimit,short vlan,UDP udpPayload) {
		MacAddress srcMac = MacAddress.ZERO;
		MacAddress dstMac = MacAddress.ZERO;
		Ethernet eth = new Ethernet();
		eth.setDestinationMACAddress(dstMac);
		eth.setSourceMACAddress(srcMac);
		eth.setEtherType(Ethernet.TYPE_IPV6);
	
		IPv6 ipv6 = new IPv6();
		ipv6.setSourceAddress(srcIp);
		ipv6.setDestinationAddress(dstIp);
		ipv6.setHopLimit(hopLimit);
		ipv6.setNextHeader(IPPROTO_UDP);
	
		ipv6.setPayload(udpPayload);
		eth.setPayload(ipv6);

		//int tableid = forwardTableId_for_Vlan;
		//if(useallseacasttables==2)
			//tableid = forwardTableId_for_Vlan;
		//else
			//if(useallseacasttables==3)
				//tableid = forwardTableId_for_Qinq;
		//////log.info("deviceId:{},tableid:{},srcIp:{},dstIp:{}",deviceId,tableid,HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
		sendTo(deviceId,tableid,ByteBuffer.wrap(eth.serialize()));

		//sendTo(eth, outport.connectPoint());
	}

	private void sendUDPPacketOutMsg(DeviceId deviceId,MacAddress in_srcMac,byte[] srcIp,MacAddress in_dstMac,byte[] dstIp,short vlan,UDP udpPayload) {
		//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
		Interface outport = null;
		MacAddress srcMac = null;
		MacAddress dstMac = null;
		if(in_srcMac==null){
			try {
				InetAddress srcIpInetAddress = InetAddress.getByAddress(srcIp);
				IpAddress srcIpAddress = IpAddress.valueOf(srcIpInetAddress);
				Interface egressInterface=interfaceService.getInterfacesByIp(srcIpAddress).stream().findFirst().orElse(null);
				if(egressInterface!=null){
					srcMac = egressInterface.mac();
					//////log.info("get srcMac ok {}",srcMac.toStringNoColon());
				}
				else{
					////log.info("can't get srcmac {}",HexUtil.bytesToHexString(srcIp));
					return;
					}
			} catch (UnknownHostException e) {
					////log.info("can't get srcmac {}",HexUtil.bytesToHexString(srcIp));
				e.printStackTrace();
				return;
			}
		}

		if(in_dstMac==null){
			try {
				InetAddress dstIpInetAddress = InetAddress.getByAddress(dstIp);
				IpAddress dstIpAddress = IpAddress.valueOf(dstIpInetAddress);
				outport = getOUTPort(deviceId,dstIpAddress);
				if(outport!=null){
					dstMac = getNexthopMacAddress(deviceId,dstIpAddress,outport);//outport.mac();
					//////log.info("get dstmac ok {}",dstMac.toStringNoColon());
					if(dstMac==null){
						////log.info("can't get dstmac {}",HexUtil.bytesToHexString(dstIp));
						return;
						}
					}
				else{
					////log.info("can't get dstmac {}",HexUtil.bytesToHexString(dstIp));
					return;
					}
				} catch (UnknownHostException e) {
					////log.info("can't get dstmac {}",HexUtil.bytesToHexString(dstIp));
					e.printStackTrace();
					return;
				}
			}

		Ethernet eth = new Ethernet();
		eth.setDestinationMACAddress(dstMac);
		eth.setSourceMACAddress(srcMac);
		eth.setEtherType(Ethernet.TYPE_IPV6);
		if(vlan==-1){
			if(outport.vlan().id() != Ethernet.VLAN_UNTAGGED) 
				eth.setVlanID(outport.vlan().id());
			}
		else{
			eth.setVlanID(vlan);
			}
	
		IPv6 ipv6 = new IPv6();
		ipv6.setSourceAddress(srcIp);
		ipv6.setDestinationAddress(dstIp);
		ipv6.setHopLimit((byte) 255);
		ipv6.setNextHeader(IPPROTO_UDP);
	
		ipv6.setPayload(udpPayload);
		eth.setPayload(ipv6);

		sendTo(eth, outport.connectPoint());
	}
	
	private void createSeacastControlMsg(DeviceId deviceId,int forwardTableId,byte[] mcastEid,byte[] srcIp,byte[] dstIp,byte ControlType) {
		//log.info("eid:{},srcIp:{},dstIp:{},ControlType:{}",HexUtil.bytesToHexString(mcastEid),HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp),Integer.toHexString(ControlType));
		byte[] dstseadpdata = new byte[EID_HEADER_LEN+SEACAST_LEN];
		dstseadpdata[0] = EIDPROTO_SEADP;
		System.arraycopy(mcastEid,0,dstseadpdata,24,20);
		dstseadpdata[4+40] = ControlType;
		//if(SeacastTableType == OFTableType.OF_MM_TABLE)
			//sendPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,IPPROTO_EID,dstseadpdata);
		//else
			sendPacketOutMsgToTable(deviceId,forwardTableId,srcIp,dstIp,IPPROTO_EID,dstseadpdata);
		//sendPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,IPPROTO_EID,dstseadpdata);
		//////log.info("eid:{},ControlType:{},dstseadpdata:{}",mcastEid,ControlType,dstseadpdata);
	}

	private static DeviceId getDeviceIdByIP(Map<DeviceId,String> map,String ip) {
		Iterator<DeviceId> it = map.keySet().iterator();
		
		while (it.hasNext()) {
			DeviceId key = it.next();
			if (map.get(key).equals(ip)) 
				return key;
		}
		return null;
	}

}
