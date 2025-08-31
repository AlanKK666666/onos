package nnnmc.seanet.mobility3;
import nnnmc.seanet.mobility3.MobParamConst;
import nnnmc.seanet.mobility3.task.mobseaep.*;
import nnnmc.seanet.mobility3.task.mobmanager.*;
import nnnmc.seanet.mobility3.task.mobcnInfo.*;
import nnnmc.seanet.mobility3.task.MobTask;
import nnnmc.seanet.mobility3.cn.*;
import nnnmc.seanet.mobility3.utils.*;
import nnnmc.seanet.mobility3.hashmap.HashMap;
import nnnmc.seanet.mobility3.sendMessage;
import nnnmc.seanet.mobility3.hashmap.*;

import java.util.ArrayList;
import java.util.Optional;

import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.IndexTableId;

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

//import java.net.InetAddress;
//import java.net.UnknownHostException;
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
import java.util.Timer;  
import java.util.TimerTask;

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

public class Mobility3 {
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

    //private InternalMastershipListener mastershipListener = new InternalMastershipListener();
	private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();

    private final ForwardingProcessor processor = new ForwardingProcessor();

	private static final boolean INSTALL_FORCE = false;
    protected boolean installForce = INSTALL_FORCE;

	/*-----------------------------------------------------*/  
	private static final boolean iblock_CN_PKTIN = true;	/*true表示依靠fe主动pktin的包来获取cn信息；false表示需要app主动发cnReq请求去向fe查询*/
	private static final short 	flag_pktin_flowmetadata = 0x00;	/* =0表示正常的pktin。=0x02(MetadataFlags.FLOW_METADATA)表示pktin的同时携带metadata */

    private static final OFTableType MobTableType = MobParamConst.MobTableType;
    private static final int MobTableID_for_Ipv6 = MobParamConst.MobTableID_for_Ipv6;
    private static final int MobTableID_for_Vlan = MobParamConst.MobTableID_for_Vlan;
    private static final int MobTableID_for_Qinq = MobParamConst.MobTableID_for_Qinq;

    private static final int MobTableID_for_Ipv6_Next = MobParamConst.MobTableID_for_Ipv6_Next;
    private static final int MobTableID_for_Vlan_Next = MobParamConst.MobTableID_for_Vlan_Next;
    private static final int MobTableID_for_Qinq_Next = MobParamConst.MobTableID_for_Qinq_Next;

	private static final OFTableType AppServTableType = MobParamConst.AppServTableType;
    private static final int AppServTableID_for_Ipv6 = MobParamConst.AppServTableID_for_Ipv6;
    private static final int AppServTableID_for_Vlan = MobParamConst.AppServTableID_for_Vlan;
    private static final int AppServTableID_for_Qinq = MobParamConst.AppServTableID_for_Qinq;

	/* for 2021-05_test */
	private static final int AppServTable2ID_for_Ipv6 = MobParamConst.AppServTable2ID_for_Ipv6;
	private static final int AppServTable2ID_for_Vlan = MobParamConst.AppServTable2ID_for_Vlan;
	private static final int AppServTable2ID_for_Qinq = MobParamConst.AppServTable2ID_for_Qinq;


    private static final int Ipv6_OFFSET_inEthHead = 0;		//0 bytes offset
    private static final int Vlan_OFFSET_inEthHead = 4;		//4 bytes offset
    private static final int Qinq_OFFSET_inEthHead = 8;		//8 bytes offset

	private String MobEntry_srcEidFull0 = "0000000000000000000000000000000000000000";
	private String MobEntry_dstEidFull0 = "0000000000000000000000000000000000000000";
    private String MobEntry_EidMaskFull0 = "0000000000000000000000000000000000000000";
    private String MobEntry_EidMaskFull1 = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";

    private String MobEntry_idMsgTypeMaskFull1 = "FF";
    private String MobEntry_idMsgTypeMaskFull0 = "00";

    private String appServTable_inPutPort = "0000";
    private String appServTable_inPutPortMask = "0000";
    private String appServTable_ethDst = "000000000000";
    private String appServTable_ethDstMask = "000000000000";
    private String appServTable_ipNextHeader = "11";        // UDP only
    private String appServTable_ipNextHeaderMask = "FF";   
	
    private static final short SIZE_OF_NA_Bytes = MobParamConst.SIZE_OF_NA_Bytes;
    private static final short SIZE_OF_ID_Bytes = MobParamConst.SIZE_OF_ID_Bytes;

	private static final short SIZE_OF_IP6_bits = SIZE_OF_NA_Bytes*8;		//16*8
    private static final short SIZE_OF_EID_bits = SIZE_OF_ID_Bytes*8;		//20*8

    private static int TIMEOUT_TYPE_Permanent = 0;      // Permanent 
    private static int TIMEOUT_TYPE_Hard = 1;           // Hard-timeout /
    private static int TIMEOUT_TYPE_Idle = 2;           // Idle-timeout /    
    
    private static int TIMEOUT_V_LateBind = 90;      	// value of timeout (second) /

    private static final int Priority_ProcessM1 = 5000;
    private static final int Priority_LateBind = 3000;
    private static final int Priority_LateBindAndListen = 4000;
    private static final int Priority_Mob_AppSrvTable = 4200;

    private static final int BlockID_Mob_ProcessM1 = 101;
    private static final int BlockID_Mob_LateBind = 102;
	private static final int BlockID_Mob_LateBindAndListen = 103;
	

    private static final int BlockID_TOAE = 108;
    private static final int BlockID_PKTIN = 109;
	private static final int BlockID_GOTOTABLE = 110;

	private static final int LATE_BIND_REASON_M2 = 0x02;
    private static final int LATE_BIND_REASON_M1 = 0x01;
	private static final int LATE_BIND_REASON_RESACK = 0x09;
	private static final int LATE_BIND_REASON_MOVEVNT = 0x08;	

	short Mob_IDMSG_M1_Code_Native = 0;		/* m1-Created-by-native */
	short Mob_IDMSG_M1_Code_FwdIn = 1;		/* m1-Fwd-From-Other-device */
	String str_IDMSG_M1_Code_Native = "00";
	String str_IDMSG_M1_Code_FwdIn = "01";

	// for getCNx in MobTableEntryInstruction
	private static final short Mob_IDMSG_TAG_NeedCHK = 0x01;
	private static final short Mob_IDMSG_TAG_NoCHK = 0x00;
	private String str_Mob_IDMSG_TAG_NoCHK = "00";
	
	private static final short pkt_IP6_nextHead_offset = 20*8;
  	private static final short pkt_srcIP6_offset = 22*8;
  	private static final short pkt_dstIP6_offset = pkt_srcIP6_offset+SIZE_OF_IP6_bits;			//38*8=304

	private static final short pkt_srcUdpPort_offset = pkt_dstIP6_offset+ SIZE_OF_IP6_bits;		//54*8=432;
	private static final short pkt_dstUdpPort_offset = pkt_srcUdpPort_offset+ 2*8;				//56*8=448;
	
	private static final short pkt_EID_NEXT_HEADER_offset = pkt_dstIP6_offset+SIZE_OF_IP6_bits;	//54*8=432;
	private static final short pkt_srcEid_offset = pkt_EID_NEXT_HEADER_offset+4*8;				//58*8=464;
	private static final short pkt_dstEid_offset = pkt_srcEid_offset+SIZE_OF_EID_bits;			//78*8=624;
	
	private static final short pkt_EID_MSG_TYPE_offset = pkt_dstEid_offset+SIZE_OF_EID_bits;	//98*8=784;
	private static final short pkt_EID_M_TYPE_offset = pkt_EID_MSG_TYPE_offset + 1*8;
	private static final short pkt_EID_M_CODE_offset = pkt_EID_M_TYPE_offset + 1*8;
	private static final short pkt_EID_M_CNnum_offset = pkt_EID_M_CODE_offset + 1*8;
	private static final short pkt_EID_M_CNList_offset = pkt_EID_M_CNnum_offset + 1*8;

    //private String MobEntry_initFlowMeta = "01020304050607080910111213141516000005002400dd011037000601920168";	//32 Bytes
    private String MobEntry_initFlowMeta = "0102030405060708091011121314151600000501";	//20 Bytes
    private byte[] MobEntry_initFlowMeta_IDNA = {
		(byte)0xf1,(byte)0xf2,(byte)0xf3,(byte)0xf4,(byte)0xf5,(byte)0x01,(byte)0x02,(byte)0x03,(byte)0x04,(byte)0x05,
		(byte)0x06,(byte)0x07,(byte)0x08,(byte)0x09,(byte)0x0a,(byte)0x0b,(byte)0x0c,(byte)0x0d,(byte)0x0e,(byte)0x0f,
		(byte)0x24,(byte)0x00,(byte)0xdd,(byte)0x01,(byte)0x10,(byte)0x37,(byte)0x00,(byte)0x06,(byte)0x01,(byte)0x92,
		(byte)0x01,(byte)0x68,(byte)0x00,(byte)0x06,(byte)0x00,(byte)0x20,};	//only for test
	
	private static final short flowMeta_newNa_offset = 0;
	private static final short flowMeta_tag_offset = 16*8;
	private static final short flowMeta_reason_offset = 17*8;
	private static final short flowMeta_cnMaxNum_offset = 18*8;		//value must be SIZE_OF_MaxCNx
	private static final short flowMeta_cnCurNum_offset = 19*8;		//value must<= SIZE_OF_MaxCNx
	private static final short flowMeta_CNList_id1_offset = 20*8;
	private static final short flowMeta_CNList_ip1_offset = flowMeta_CNList_id1_offset+SIZE_OF_EID_bits;

    private long time_m0_ns,time_inHandler;
	private long usetime_ipParse,usetime_dataPktout,usetime_buildBlk;
	private long ut10,ut11,ut13,ut14;	
	
	/* 关于log：debug用于调试，info展示重要信息、warn显示警告、error显示错误 */

/*-----------------------------------------------------*/ 
    int num=1000;
	private sendMessage sendmessage;

	ArrayList<PktRecord> printRecords = new ArrayList<PktRecord>(5000);
	ArrayList<mBlockIdCache> BlockIdCache = new ArrayList<mBlockIdCache>(MobParamConst.max_deviceId_num);
	private FlowRule buildBlockID_latebind_2,buildBlockID_latebind_12,buildBlockID_latebind_22;
	
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();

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
        appId = coreService.registerApplication("org.onosproject.mobility3");

        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/mobility", "build-%d", log));
		
        tableSentCache.clear();
        tableInstalledCache.clear();
        instructionBlockSentCache.clear();
        instructionBlockInstalledCache.clear();
        flowEntrySentCache.clear();
        
        deviceService.addListener(deviceListener);
        //mastershipService.addListener(mastershipListener);
		deviceFlowTableService.addListener(deviceFlowTableListener);
        flowRuleService.addListener(flowRuleListener);
        interfaceService.addListener(interfaceListener);    

        local = clusterService.getLocalNode().id();
        log.info("[mob app] Mobility Application activate version {}",MobParamConst.MOBILITY_VERSION);

        //Send flow tables to the switches that have been connected     
        for (Device device : deviceService.getAvailableDevices()) {
			
            if(device.id().toString().startsWith("pof")) {
                DeviceId deviceId = device.id();                
                NodeId master = mastershipService.getMasterFor(deviceId);
				
                if (Objects.equals(local, master)) { 
                    setDefaultStatusByDeviceId(deviceId);
                    
                    buildTable(deviceId);
                    if(allMobTablesStored(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) {
                        //log.info("[mob app] activate: {} add InstructionBlock For Mob App. allMobTablesStored(deviceId)={}, instructionBlockSentCache.size(deviceId)={}",deviceId,allMobTablesStored(deviceId),instructionBlockSentCache.size(deviceId));
                        //所有Mob App需要的Table已建立，则下发指令块
                        installMobIBlockForAlldevice();
                    } 
                }
            }
        } 
    
        packetService.addProcessor(processor, PacketProcessor.advisor(1000));
        log.info("[mob app] Mobility Application Started!!!");

		sendmessage = new sendMessage(packetService,interfaceService);

		MobTask.init();
        for (Device device : deviceService.getAvailableDevices()) {
            
            if(device.id().toString().startsWith("pof")) {
                DeviceId deviceId = device.id();
                MobTask.addDevice(deviceId);
            }
        }
    }


    @Deactivate
    protected void deactivate(ComponentContext context) {

		long time1 = System.currentTimeMillis();
		long usetime;

		MobTask.fini();
	    usetime= System.currentTimeMillis()-time1;
		log.info("[mob app] Mobility MobTask.fini usetime={}",usetime);
 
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

        /*配置功能相关，可以通过控制器命令行配置一些内容*/
        /*componentConfigService.unregisterProperties(getClass(), false);*/

        packetService.removeProcessor(processor);
        interfaceService.removeListener(interfaceListener);
        flowRuleService.removeListener(flowRuleListener);
        //mastershipService.removeListener(mastershipListener);
		deviceFlowTableService.removeListener(deviceFlowTableListener);
        deviceService.removeListener(deviceListener);

        tableSentCache.clear();
        tableInstalledCache.clear();
        instructionBlockSentCache.clear();
        instructionBlockInstalledCache.clear();
        flowEntrySentCache.clear();
        
        executor.shutdown();

		log.info("[mob app] [mobPktHandler_MobEventMsg] sendAck_time---addLateBind_time---[size={}]",printRecords.size());
		for (int i = 0; i < printRecords.size(); i++) {
            PktRecord pktrc = printRecords.get(i);
            log.info("[{}]:eid={},STEP={},pktin-TS={}, inHandlerTS={}, end-TS={},  pktin-to-Ack={}(ns),  pktin-to-FlowMod={}(ns),  addMobSeaep-UseTime={}(ns)",i,bytesToHexString(pktrc.eid),pktrc.rtype,pktrc.pktin_timestamp,pktrc.inHandlerTS,pktrc.end_timestamp,pktrc.usetime1,pktrc.usetime2,pktrc.addMobSeaepUT);
		}
		printRecords.clear();
		printRecords=null;

		BlockIdCache.clear();
		
        log.info("[mob app] Mobility :[packetProcess] usetime_for_parse_Ipv6PKT={} (ns)",usetime_ipParse);
		log.info("[mob app] [buildMobBlock_LateBind_PktinCN] use time of build_latebind_iblock={} (ns)",usetime_buildBlk);
		log.info("[mob app] [mobPktHandler_pktin_flowMetadata] use time of seadp-pktout={} (ns)",usetime_dataPktout);
		log.info("[mob app] -----------------------------------------------");
		log.info("[mob app] Mobility Application deactivated !-------------");
		log.info("[mob app] -----------------------------------------------");
    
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

		if(!deviceService.isAvailable(deviceId)) {
	   	   log.debug("[mob app] device off line,deviceid:{}",deviceId);
           flowEntrySentCache.remove(deviceId);
           instructionBlockSentCache.remove(deviceId); 
           tableSentCache.remove(deviceId); 
           
           instructionBlockInstalledCache.remove(deviceId); 
           tableInstalledCache.remove(deviceId); 
           
           setDefaultStatusByDeviceId(deviceId);
           log.debug("[mob app] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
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
			//log.debug("Mob DeviceFlowTableEvent : event={},	event.type()={}, local={}, master={}.",event.subject(),event.type(),local, master);
	
			switch (event.type()) {
			case ACTIVED:
			{
				if(deviceId.toString().startsWith("pof")) {
	
					 if (Objects.equals(local, master)) { 
						 processDeviceRoleChangedFromSlaverToMaster(deviceId);
						 buildTable(deviceId);
					 	 log.debug("[mob app] DeviceFlowTableEvent ACTIVED: deviceId={}, todo install-iBlock etc.",deviceId);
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
  
	   //log.debug("Mob DeviceFlowTableEvent : deviceId={}, tableSentCache.size={}, flowEntrySentCache.size={}.",deviceId,tableSentCache.size(deviceId),flowEntrySentCache.size(deviceId));
	}


    private class InternalInterfaceListener implements InterfaceListener {
        @Override
        public void event(InterfaceEvent event) {
            DeviceId deviceId = event.subject().connectPoint().deviceId();
            boolean state = allMobilityInstructionBlocksInstalled(deviceId);
            
            log.debug("[mob app] InterfaceEvent : deviceId={}, event.type()={}, state={}.",deviceId,event.type(),state);

            if(!state) {
                log.error("[mob app] InternalInterfaceListener : state={}.",state);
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
            switch (event.type()) {
			case RULE_ADD_REQUESTED:
			{
				executor.execute(() -> {
					processFlowRuleEvent_addRule(event);            
            	});
			}
			    break;
	
			default:
				break;
			}
        }
    }  

	private void processFlowRuleEvent_addRule(FlowRuleEvent event) {
		FlowRule rule = event.subject();
		DeviceId deviceId = rule.deviceId();
		log.debug("[mob app] processFlowRuleEvent: deviceId={}, event.type()={}, rule.type()={}.",deviceId,event.type(),rule.type());

		if (deviceId.toString().startsWith("pof")) {
				
		   NodeId master = mastershipService.getMasterFor(deviceId);
		   if(Objects.equals(local, master)) {
			   //log.debug("[mob app] Mobflowrule +++++ RULE_ADD_REQUESTED InternalFlowRuleListener deviceId={}, rule.type()={}.",deviceId,rule.type());

			   switch (rule.type()) {
			   case FlowRuleType.TABLE_MOD:
			   {
				   if(tableSentCache.contains(rule)) {
					   tableInstalledCache.add(rule);
					   	//所有Mobility App需要的Table已建立，则下发指令块
						if(allMobilityTablesInstalled(deviceId) && (instructionBlockSentCache.size(deviceId)==0)) { //addDefaultInstructionBlock
						   //log.info("[mob app] [FlowRuleEvent] allMobilityTablesInstalled({})={}, instructionBlockSentCache.size(deviceId)={} For Mobility App. rule.tableId()={}.",deviceId,allMobilityTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId),rule.tableId());
						   installAllMobIBlocksByDevice(deviceId);
						   log.info("[mob app] [FlowRuleEvent] {} added All InstructionBlock For Mobility App. rule.tableId()={}.",deviceId,rule.tableId());
					   }
				   }
			   }
				   break;
			   
			   case FlowRuleType.INSTRUCTION_BLOCK_MOD: //监听到是指令块
			   {
				   if(instructionBlockSentCache.contains(rule)) { 
				   	   instructionBlockInstalledCache.add(rule);
					   //需要的指令块全部添加完毕，则下发表项
					   if(allMobilityInstructionBlocksInstalled(deviceId) && (!getProcessStatusByDeviceId(deviceId))) {
						   //log.info("[mob app] allMobilityInstructionBlocksInstalled({})={} For Mobility App.",deviceId,allMobilityInstructionBlocksInstalled(deviceId));
						   installAllStaticEntryByDevice(deviceId);//下发静态表项
						   log.info("[mob app] [FlowRuleEvent] {} finish install All Static-Entry For Mobility App.",deviceId);
						   
						   //add a fixed latebinding entry for test (chenjun-test)
						   //addEntryInMobTable_LateBinding(deviceId, "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", MobEntry_EidMaskFull1, "0102030405060708091011121314151617181920212223242526272829303132", LATE_BIND_REASON_RESACK); 

						   alreadyProcessedSetAdd(deviceId);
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


    private boolean allMobTablesStored(DeviceId deviceId) {
        
        boolean tableStored = false;
        int count = 0;
        
        try {
            if(tableSentCache.size(deviceId) == 0) {
                log.debug("[mob app] getMobTableStoreByDeviceId({}).isEmpty()!",deviceId);
                return false;
            }
            
            for(FlowRule table:tableSentCache.getFlowRuleSet()) {//?
                if(store.getFlowEntry(new DefaultFlowEntry(table)) == null) {
                    count++;
                    //log.debug("allMobTablesStored count is {}!",count);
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
        
        boolean tableInstalled = false;
        
        if(tableSentCache.size(deviceId) == 0) {
            log.debug("[mob app] tableSentCache.size(deviceId) == 0!",deviceId);
            return false;
        }
        tableInstalled = tableSentCache.contrains(tableInstalledCache, deviceId);
        
        return tableInstalled;
    }

    private boolean allMobilityInstructionBlocksInstalled(DeviceId deviceId) {
        
        boolean instructionBlockInstalled = false;
        
        if(instructionBlockSentCache.size(deviceId) == 0) {
            log.debug("[mob app] Mob_instructionBlockSentCache.size(deviceId) == 0!",deviceId);
            return false;
        }
        instructionBlockInstalled = instructionBlockSentCache.contrains(instructionBlockInstalledCache, deviceId);

        return instructionBlockInstalled;
    }

    private void removeOldFlowRules(DeviceId deviceId, int tableId) {
        Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);
        if((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
               for(FlowRule flowRule : entryRemoveSet) {
                   //if(flowRule.tableId() == tableId) 
                   {
                      flowRuleService.removeFlowRules(flowRule);
                       log.debug("[mob app] before rebuild the Table{}, {} removeFlowRules {}!",tableId,deviceId,flowRule);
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
			if (MobParamConst.NATIVE_CONTROLLER_TEST){
				removeOldFlowRules(deviceId, AppServTable2ID_for_Ipv6);
            	removeOldFlowRules(deviceId, AppServTable2ID_for_Vlan);
            	removeOldFlowRules(deviceId, AppServTable2ID_for_Qinq);
				}

        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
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
                    UpdateEntryS_InAppServTable(isAdded,deviceId, AppServTableID_for_Ipv6, ipv6Dst, ipv6DstMask);
					UpdateEntryS_InAppServTable(isAdded,deviceId, AppServTableID_for_Vlan, ipv6Dst, ipv6DstMask);
					UpdateEntryS_InAppServTable(isAdded,deviceId, AppServTableID_for_Qinq, ipv6Dst, ipv6DstMask);
					if (MobParamConst.NATIVE_CONTROLLER_TEST){
						UpdateEntryS_InAppServTable2(isAdded,deviceId, AppServTable2ID_for_Ipv6, ipv6Dst, ipv6DstMask);
						UpdateEntryS_InAppServTable2(isAdded,deviceId, AppServTable2ID_for_Vlan, ipv6Dst, ipv6DstMask);
						UpdateEntryS_InAppServTable2(isAdded,deviceId, AppServTable2ID_for_Qinq, ipv6Dst, ipv6DstMask);
					}
                }
            }
        }

    }

   private FlowRule buildIpv6MobTable(DeviceId deviceId,int tableId,int offset){
        //log.debug("buildIpv6MobTable {} {} {} begin",deviceId,tableId,offset);
        
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, (short)(pkt_EID_NEXT_HEADER_offset+offset*8), 8);			//EID_NEXT_HEADER 54*8
        //selector.addOFMatch20(FieldId.PACKET, (short)(pkt_EID_MSG_TYPE_offset+offset*8), 8);			//EID_MSG_TYPE 98*8
        selector.addOFMatch20(FieldId.PACKET, (short)(pkt_srcEid_offset+offset*8), SIZE_OF_EID_bits);	//srcEid 58*8
        selector.addOFMatch20(FieldId.PACKET, (short)(pkt_dstEid_offset+offset*8), SIZE_OF_EID_bits);	//dstEid 78*8

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
     
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        trafficTreatmentBuilder.extension(new TableModTreatment(MobTableType,MobParamConst.SIZE_OF_tableSize,MobParamConst.SIZE_OF_MobTableFlowMetadata,MobParamConst.MobTableName+tableId),deviceId);
       
        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildIpv6ApplicationTable(DeviceId deviceId,int tableId,int offset){
        //log.debug("buildIpv6ApplicationTable {} {} {} begin",deviceId,tableId,offset);
        
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);										//INPUT_PORT
        selector.addOFMatch20(FieldId.PACKET, 0*8, 6*8);										//ETH_DST
        selector.addOFMatch20(FieldId.PACKET, offset*8+pkt_IP6_nextHead_offset, 1*8);			//IP_NEXT_HEADER
        selector.addOFMatch20(FieldId.PACKET, offset*8+pkt_dstIP6_offset, SIZE_OF_NA_Bytes*8);	//IPV6_DST
        selector.addOFMatch20(FieldId.PACKET, offset*8+pkt_srcUdpPort_offset, 2*8);				//UDP_SRC_PORT
        selector.addOFMatch20(FieldId.PACKET, offset*8+pkt_dstUdpPort_offset, 2*8);				//UDP_DST_PORT

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
     
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        trafficTreatmentBuilder.extension(new TableModTreatment(AppServTableType,MobParamConst.SIZE_OF_tableSize,MobParamConst.AppServTableName+tableId),deviceId);
       
        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();

        return flowRule;
    }

	private FlowRule buildIpv6ApplicationTable2(DeviceId deviceId,int tableId,int offset){
		log.debug("[mob app] [buildIpv6ApplicationTable2] {} {} {} begin",deviceId,tableId,offset);
		
		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
		selector.addOFMatch20(FieldId.PACKET, 0*8, 6*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+20*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+38*8, 16*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+54*8, 2*8);
		selector.addOFMatch20(FieldId.PACKET, offset*8+56*8, 2*8);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,MobParamConst.SIZE_OF_tableSize,"MobilityAppTable2"+tableId),deviceId);
	   
		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.build();

		return flowRule;
	}

    private void buildTable(DeviceId deviceId){
        //log.debug("{} Mobility buildTable begin",deviceId);
        
        //mob table 
        {
            FlowRule table2 = buildIpv6MobTable(deviceId,MobTableID_for_Ipv6,Ipv6_OFFSET_inEthHead);//ipv6
            tableSentCache.add(table2);
            
            FlowRule table12 = buildIpv6MobTable(deviceId,MobTableID_for_Vlan,Vlan_OFFSET_inEthHead);//vlan+ipv6
            tableSentCache.add(table12);
            
            FlowRule table22 = buildIpv6MobTable(deviceId,MobTableID_for_Qinq,Qinq_OFFSET_inEthHead);//qinq+ipv6  
            tableSentCache.add(table22);
            log.debug("[mob app] buildIpv6MobTable {} end",deviceId);
        }
            
        //ipv6 application table
        {
            FlowRule table8 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Ipv6,Ipv6_OFFSET_inEthHead);
            tableSentCache.add(table8);
            
            FlowRule table18 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Vlan,Vlan_OFFSET_inEthHead);
            tableSentCache.add(table18);
            
            FlowRule table28 = buildIpv6ApplicationTable(deviceId,AppServTableID_for_Qinq,Qinq_OFFSET_inEthHead);
            tableSentCache.add(table28);
            log.debug("[mob app] buildIpv6ApplicationTable {} end",deviceId);
        }       

		if (MobParamConst.NATIVE_CONTROLLER_TEST)
		//ipv6 application table2.  only for test
        {
            FlowRule table10 = buildIpv6ApplicationTable2(deviceId,AppServTable2ID_for_Ipv6,Ipv6_OFFSET_inEthHead);
            tableSentCache.add(table10);
            
            FlowRule table20 = buildIpv6ApplicationTable2(deviceId,AppServTable2ID_for_Vlan,Vlan_OFFSET_inEthHead);
            tableSentCache.add(table20);
            
            FlowRule table30 = buildIpv6ApplicationTable2(deviceId,AppServTable2ID_for_Qinq,Qinq_OFFSET_inEthHead);
            tableSentCache.add(table30);
            log.debug("[mob-app] buildIpv6ApplicationTable2 {} end",deviceId);
        } 

        //log.debug("{} Mob buildTable end",deviceId);
    }



	//下发流表项
     private void installAllStaticEntryByDevice(DeviceId deviceId) {
        try {
			//下发mobTable的静态流表项(处理IDP-M1)
            addEntryFor_ProcessM1(deviceId, MobTableID_for_Ipv6);
			addEntryFor_ProcessM1(deviceId, MobTableID_for_Vlan);
			addEntryFor_ProcessM1(deviceId, MobTableID_for_Qinq);

			//下发AppServTable的静态流表项
			initializeAppServTableEntryS(deviceId,AppServTableID_for_Ipv6);
			initializeAppServTableEntryS(deviceId,AppServTableID_for_Vlan);
			initializeAppServTableEntryS(deviceId,AppServTableID_for_Qinq);

			if (MobParamConst.NATIVE_CONTROLLER_TEST){
				initializeAppServTableEntryS(deviceId,AppServTable2ID_for_Ipv6);
				initializeAppServTableEntryS(deviceId,AppServTable2ID_for_Vlan);
				initializeAppServTableEntryS(deviceId,AppServTable2ID_for_Qinq);
			}

        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

    }

     private void addEntryFor_ProcessM1(DeviceId deviceId, int tableId)
    {
        //addEntry_InMobTable(deviceId, tableId, BlockID_Mob_ProcessM1, MobParamConst.FLAG_SEANET_IDP_TYPE, MobEntry_idMsgTypeMaskFull1, MobParamConst.FLAG_SEANET_MOB_M1, MobEntry_idMsgTypeMaskFull1, MobEntry_dstEidFull0, MobEntry_EidMaskFull0, MobEntry_initFlowMeta, 0);
        addEntry_InMobTable(deviceId, tableId, BlockID_Mob_ProcessM1, MobParamConst.FLAG_SEANET_IDP_TYPE, MobEntry_idMsgTypeMaskFull1, MobEntry_srcEidFull0, MobEntry_EidMaskFull0, MobEntry_dstEidFull0, MobEntry_EidMaskFull0, MobEntry_initFlowMeta, 0);
    }

     private void addEntryFor_LateBinding(DeviceId deviceId,       String srcEid, String srcEidMask, String dstEid, String dstEidMask, String initFlowMeta, int lateBindType)
    {
    	//log.debug("[mob app] addEntryFor_LateBinding (dstEid={},lateBindType={},initFlowMeta={})",dstEid,lateBindType,initFlowMeta);
        addEntry_InMobTable(deviceId, MobTableID_for_Ipv6, BlockID_Mob_LateBind, "00", MobEntry_idMsgTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, initFlowMeta, lateBindType);
        addEntry_InMobTable(deviceId, MobTableID_for_Vlan, BlockID_Mob_LateBind, "00", MobEntry_idMsgTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, initFlowMeta, lateBindType);
        addEntry_InMobTable(deviceId, MobTableID_for_Qinq, BlockID_Mob_LateBind, "00", MobEntry_idMsgTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, initFlowMeta, lateBindType);
    }
	 
	 private void addEntryFor_LateBindAndListen(DeviceId deviceId,       String srcEid, String srcEidMask, String dstEid, String dstEidMask, String initFlowMeta, int lateBindType)
    {
    	//log.debug("[mob app] addEntryFor_LateBindAndListen (dstEid={},lateBindType={},initFlowMeta={})",dstEid,lateBindType,initFlowMeta);
        addEntry_InMobTable(deviceId, MobTableID_for_Ipv6, BlockID_Mob_LateBindAndListen, "00", MobEntry_idMsgTypeMaskFull0, MobEntry_srcEidFull0, MobEntry_EidMaskFull0, dstEid, dstEidMask, initFlowMeta, lateBindType);
        addEntry_InMobTable(deviceId, MobTableID_for_Vlan, BlockID_Mob_LateBindAndListen, "00", MobEntry_idMsgTypeMaskFull0, MobEntry_srcEidFull0, MobEntry_EidMaskFull0, dstEid, dstEidMask, initFlowMeta, lateBindType);
        addEntry_InMobTable(deviceId, MobTableID_for_Qinq, BlockID_Mob_LateBindAndListen, "00", MobEntry_idMsgTypeMaskFull0, MobEntry_srcEidFull0, MobEntry_EidMaskFull0, dstEid, dstEidMask, initFlowMeta, lateBindType);
    }

 	private void delEntryFor_LateBinding(DeviceId deviceId, String srcEid, String srcEidMask, String dstEid, String dstEidMask, String initFlowMeta, int lateBindType)
	{
        removeEntry_InMobTable(deviceId, MobTableID_for_Ipv6, BlockID_Mob_LateBind, "00", MobEntry_idMsgTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, initFlowMeta, lateBindType);
        removeEntry_InMobTable(deviceId, MobTableID_for_Vlan, BlockID_Mob_LateBind, "00", MobEntry_idMsgTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, initFlowMeta, lateBindType);
        removeEntry_InMobTable(deviceId, MobTableID_for_Qinq, BlockID_Mob_LateBind, "00", MobEntry_idMsgTypeMaskFull0, srcEid, srcEidMask, dstEid, dstEidMask, initFlowMeta, lateBindType);
	}


    private void initializeAppServTableEntryS(DeviceId deviceId, int tableId){
        //int intf_num=0;
        Set<Interface> intfs=interfaceService.getInterfaces();
        for(Interface intf:intfs)
        {
            DeviceId deviceIdInf=intf.connectPoint().deviceId();
            if((deviceIdInf.toString()).equals(deviceId.toString()))
            {
                //intf_num++;
                //log.debug(" intf_num ={}",intf_num);
                List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();              
                if( (!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0) ) 
                {
                    //log.debug(" intfIpAddresses size ={}",intfIpAddresses.size());
                    for(int i=0; i<intfIpAddresses.size(); i++) 
                    {
                        IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
                        if(ipAddress.isIp6()) 
                        {
                            Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
                            String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
                            String ipv6DstMask = getIpv6Netmask(ip6Prefix.prefixLength());    
							UpdateEntryS_InAppServTable(true,deviceId, tableId, ipv6Dst, ipv6DstMask);
							if (MobParamConst.NATIVE_CONTROLLER_TEST){
								UpdateEntryS_InAppServTable2(true,deviceId, tableId, ipv6Dst, ipv6DstMask);
							}
							//log.debug("[mob app] +++++[initializeAppServTableEntryS] intfs={}  Done!   addEntry_InAppServTable",i);
                        }       
                    }
                }   
            }       
        }   
    }


	private void UpdateEntryS_InAppServTable(boolean isAdded, DeviceId deviceId, int tableId, String ipv6Dst, String ipv6DstMask)
    {
    	int blockId = BlockID_PKTIN;
    	if(MobParamConst.NATIVE_CONTROLLER_TEST){
			blockId = BlockID_GOTOTABLE;
    		}
		
		if (isAdded) {
			addEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_MoveEventMsg, "FFFF" , MobParamConst.appServTable_DstPort_MoveEventMsg, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);  
            addEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_M2, "FFFF" , MobParamConst.appServTable_DstPort_M2, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
            addEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C1, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
            addEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C2, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
            addEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C3, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			}
		else{
			removeEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_MoveEventMsg, "FFFF" , MobParamConst.appServTable_DstPort_MoveEventMsg, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);  
			removeEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_M2, "FFFF" , MobParamConst.appServTable_DstPort_M2, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			removeEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C1, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			removeEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C2, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			removeEntry_InAppServTable(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C3, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			}
	}

	private void UpdateEntryS_InAppServTable2(boolean isAdded, DeviceId deviceId, int tableId, String ipv6Dst, String ipv6DstMask)
	{
		int blockId = BlockID_PKTIN;
	
		if (isAdded) {
			addEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_MoveEventMsg, "FFFF" , MobParamConst.appServTable_DstPort_MoveEventMsg, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);	
			addEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_M2, "FFFF" , MobParamConst.appServTable_DstPort_M2, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			addEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C1, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			addEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C2, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			addEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C3, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			}
		else{
			removeEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_MoveEventMsg, "FFFF" , MobParamConst.appServTable_DstPort_MoveEventMsg, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);  
			removeEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_M2, "FFFF" , MobParamConst.appServTable_DstPort_M2, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			removeEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C1, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			removeEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C2, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			removeEntry_InAppServTable2(deviceId, tableId, blockId, ipv6Dst, ipv6DstMask, MobParamConst.appServTable_SrcPort_ResAck_C3, "FFFF" , MobParamConst.appServTable_DstPort_ResAck_forMob, "FFFF", Priority_Mob_AppSrvTable,MobParamConst.mob_app_flag);
			}
	}


    //Initialize the blocks
    public void installMobIBlockForAlldevice() {
        //log.debug("[mob app] [installMobIBlockForAlldevice] getAvailableDevices, start default instruction blocks......");
        for (Device device : deviceService.getAvailableDevices()) 
        {
            DeviceId deviceId = device.id();           
            NodeId master = mastershipService.getMasterFor(deviceId);
            
            if (Objects.equals(local, master)) 
            {               
                if(device.id().toString().startsWith("pof")) {
                    installAllMobIBlocksByDevice(deviceId);
                }
            }    
        }  
        log.info("[mob app] [installMobIBlockForAlldevice] done!");
    }

	//在table创建完成后，下发指令块
	 private void installAllMobIBlocksByDevice(DeviceId deviceId) {
		 try {
			//下发mobTable2的指令块（M1、后绑定）
			addInstructionBlockForMobilityApp(MobTableID_for_Ipv6, deviceId);
            addInstructionBlockForMobilityApp(MobTableID_for_Vlan, deviceId);
            addInstructionBlockForMobilityApp(MobTableID_for_Qinq, deviceId);
			//下发appServTable的指令块（pktin）
            addInstructionBlockForMobilityApp(AppServTableID_for_Ipv6, deviceId);
            addInstructionBlockForMobilityApp(AppServTableID_for_Vlan, deviceId);
            addInstructionBlockForMobilityApp(AppServTableID_for_Qinq, deviceId);

			//下发用于本地控制器测试的table10的指令块（pktin）
			if (MobParamConst.NATIVE_CONTROLLER_TEST){
				addInstructionBlockForMobilityApp(AppServTable2ID_for_Ipv6, deviceId);
            	addInstructionBlockForMobilityApp(AppServTable2ID_for_Vlan, deviceId);
            	addInstructionBlockForMobilityApp(AppServTable2ID_for_Qinq, deviceId);
				}
 
		 } catch (Exception e) {
			 log.error(e.getMessage(), e);
		 }
 
	 }


    public void addInstructionBlockForMobilityApp(int tableId, DeviceId deviceId){
        //log.debug("[mob app]  addInstructionBlockForMobilityApp {} start",deviceId);    
        
        switch(tableId){
            case MobTableID_for_Ipv6:
			case MobTableID_for_Vlan:
			case MobTableID_for_Qinq:
            {
            	//process_M1  
                FlowRule blockFlowRule = buildMobBlock_ProcessM1(deviceId,tableId);
                flowRuleService.applyFlowRules(blockFlowRule);
                instructionBlockSentCache.add(blockFlowRule);
                log.info("[mob app] Mobility Apply MobBlock_ProcessM1 [{}].tableid={} blockId={}.", deviceId,tableId,buildMobBlock_ProcessM1(deviceId,tableId).id().value());
            	// late_bind
                FlowRule blockFlowRule1 = buildMobBlock_LateBind_Activate(deviceId,tableId);
                flowRuleService.applyFlowRules(blockFlowRule1);
                instructionBlockSentCache.add(blockFlowRule1);
                log.info("[mob app] Mobility Apply MobBlock_LateBind [{}].tableid={} blockId={} ", deviceId,tableId,buildMobBlock_LateBind_Activate(deviceId,tableId).id().value());
            }
            break;

            case AppServTableID_for_Ipv6:
			case AppServTableID_for_Vlan:
			case AppServTableID_for_Qinq:
            {
            	if(MobParamConst.NATIVE_CONTROLLER_TEST){
					//buildGotoTableInstructionBlock to table10/20/30
					FlowRule blockFlowRule = buildGotoTableInstructionBlock(deviceId,tableId+2);
	                flowRuleService.applyFlowRules(blockFlowRule);
	                instructionBlockSentCache.add(blockFlowRule);
            	}
				else{
	            	//addPacketInInstructionBlock
	                FlowRule blockFlowRule = buildPacketInInstructionBlock(deviceId);
	                flowRuleService.applyFlowRules(blockFlowRule);
	                instructionBlockSentCache.add(blockFlowRule);
					
					if (! MobParamConst.Employ_NO_AE){
		            	//addGotoAEInstructionBlock
		                FlowRule blockFlowRule1 = buildGotoAEInstructionBlock(deviceId);
		                flowRuleService.applyFlowRules(blockFlowRule1);
		                instructionBlockSentCache.add(blockFlowRule1);
					}
				}
            }
            break;

			case AppServTable2ID_for_Ipv6:
			case AppServTable2ID_for_Vlan:
			case AppServTable2ID_for_Qinq:
            {
            	//addPacketInInstructionBlock
                FlowRule blockFlowRule = buildPacketInInstructionBlock(deviceId);
                flowRuleService.applyFlowRules(blockFlowRule);
                instructionBlockSentCache.add(blockFlowRule);
				
				if (! MobParamConst.Employ_NO_AE){
	            	//addGotoAEInstructionBlock
	                FlowRule blockFlowRule1 = buildGotoAEInstructionBlock(deviceId);
	                flowRuleService.applyFlowRules(blockFlowRule1);
	                instructionBlockSentCache.add(blockFlowRule1);
				}
            }
            break;
           
        }
        //log.debug("[mob app] addInstructionBlockforMobApp {} end",deviceId);  
    }


	private FlowRule buildGotoTableInstructionBlock(DeviceId deviceId,int gotoTableId) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;

	}
	
    private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);
        
        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return blockFlowRule;
    }

    private FlowRule buildGotoAEInstructionBlock(DeviceId deviceId) {
        //log.debug("[mob app] Mobblock buildGotoAEInstructionBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, 0, 0, MobParamConst.aePort));
        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.debug("[mob app] Mobblock buildGotoAEInstructionBlock({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }
	
	
	private FlowRule buildMobBlock_ProcessM1(DeviceId deviceId,int tableId) {	 

		short pkt_offset=Ipv6_OFFSET_inEthHead;
		int nextTableid=MobTableID_for_Ipv6_Next;
		if(tableId==MobTableID_for_Vlan){
				pkt_offset=Vlan_OFFSET_inEthHead;
				nextTableid=MobTableID_for_Vlan_Next;
		}
		else if(tableId==MobTableID_for_Qinq){
				pkt_offset=Qinq_OFFSET_inEthHead;
				nextTableid = MobTableID_for_Qinq_Next;
		}
		
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //br ae-port
        //OFMatch20 ofMatch20_pktinport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
        //instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pktinport, (int)0xffff));//pkt-inport==ae 0xffff

/* 由于Native构造的M1，通过指定FIB直接转发了，不会经过table2。导致code字段没有修改。
   经过table2的一定是外来转发的。
	因此，在处理M1时，也可对code字段不做特意区分 */
/*
		//br判断   if (pkt_EID_MSG_CODE==native) 是否为本节点构造的消息
		OFMatch20 ofMatch20_pkt_msg_code = new OFMatch20(FieldId.PACKET, (short)(pkt_EID_M_CODE_offset+pkt_offset*8), (short)8);
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_pkt_msg_code, (int)Mob_IDMSG_M1_Code_Native));
		//如是，则pkt_EID_MSG_CODE为fwd后，goto next-table 
		instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pkt_msg_code,str_IDMSG_M1_Code_FwdIn));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(nextTableid));
		//否则，修改pkt_EID_MSG_CODE为native后，packet_in
	    instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pkt_msg_code,str_IDMSG_M1_Code_Native));
*/        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return blockFlowRule;

    }


	private FlowRule buildMobBlock_LateBind(DeviceId deviceId,int tableId) {

		//return (buildMobBlock_LateBind_Activate(deviceId,tableId));

		return (getBlockIdCache(deviceId,tableId));

	}


	//buildMobLateBindInstructionBlock
	private FlowRule buildMobBlock_LateBind_Activate(DeviceId deviceId,int tableId) {
		if (iblock_CN_PKTIN)
			return buildMobBlock_LateBind_PktinCN(deviceId,tableId);
		else
			return buildMobBlock_LateBind_WaitForCNreq(deviceId,tableId);
	}

	/*在找到新cn后，首先记录到metadata，再将pkt进行late_bind，之后主动pktin上报控制器（以便控制器从pkt头部提取cn信息）。
	 对于这个数据包，app在提取信息后，再pktout回table2后，以便fib转发 */
	private FlowRule buildMobBlock_LateBind_PktinCN(DeviceId deviceId,int tableId) {

			long time_build_0 = System.nanoTime();
			short i=0,j=0;
			short pkt_offset=Ipv6_OFFSET_inEthHead;
			int nextTableid=MobTableID_for_Ipv6_Next;
			if(tableId==MobTableID_for_Vlan){
					pkt_offset=Vlan_OFFSET_inEthHead;
					nextTableid=MobTableID_for_Vlan_Next;
			}else if(tableId==MobTableID_for_Qinq){
					pkt_offset=Qinq_OFFSET_inEthHead;
					nextTableid = MobTableID_for_Qinq_Next;
			}

			OFMatch20 ofMatch20_pkt_dstIP = new OFMatch20(FieldId.PACKET, (pkt_dstIP6_offset+pkt_offset*8), (SIZE_OF_IP6_bits));
			OFMatch20 ofMatch20_pkt_srcIP = new OFMatch20(FieldId.PACKET, (pkt_srcIP6_offset+pkt_offset*8), (SIZE_OF_IP6_bits));
			OFMatch20 ofMatch20_pkt_srcEid = new OFMatch20(FieldId.PACKET, (short)(pkt_srcEid_offset+pkt_offset*8), (short)SIZE_OF_EID_bits);
			
			OFMatch20 ofMatch20_flowmeta_cnList_id1 = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_id1_offset),(short)SIZE_OF_EID_bits);
			OFMatch20 ofMatch20_flowmeta_cnList_ip1 = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_ip1_offset),(short)SIZE_OF_IP6_bits);

			OFMatch20 ofMatch20_flowmeta_cnNum = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_cnCurNum_offset), (short)8);
	
			TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
			InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
					
			//br check if tag==0(NO need to check CNx)
			OFMatch20 ofMatch20_flowmeta_tag = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_tag_offset), (short)8);
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_flowmeta_tag, (int)(Mob_IDMSG_TAG_NoCHK)));

			/*Lable后绑定转发:  JMP HERE===================================	*/
			//setfeild from flowmetadata(0,16*8) into  FieldId.PACKET.dstIP
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(ofMatch20_pkt_dstIP,(flowMeta_newNa_offset), MetadataType.FLOW_METADATA));
			//goto next-table 
			instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(nextTableid));
			
			/*根据当前cn数量，逐个比较*/    
			// br if cnNum==0 ----------------------
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(6, ofMatch20_flowmeta_cnNum, (int)0));
			// setfield：cnNum=1
			instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_flowmeta_cnNum, "01"));
			// 设置 cnList[0]中id、ip值
			instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_id1_offset),(short)(pkt_srcEid_offset+pkt_offset*8),(short)(SIZE_OF_EID_bits))) ;
			instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;	
			// 修改pkt目的ip (late_bind): setfeild from flowmetadata(0,16*8) into  FieldId.PACKET.dstIP
			instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (pkt_dstIP6_offset+pkt_offset*8), (SIZE_OF_IP6_bits)),(flowMeta_newNa_offset), MetadataType.FLOW_METADATA));
			// 将pkt包pktin
			if (flag_pktin_flowmetadata>0)
				instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn(flag_pktin_flowmetadata));//need MetadataFlags.FLOW_METADATA
			else
				instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());//No need MetadataFlags.FLOW_METADATA
			
			// br else cnNum！=0 then check cnNum from 1 to SIZE_OF_MaxCNx-1 ----------------------
			// 理论上应当br pkt.srcEid & pkt.srcIP with CNList[]  目前实现中，只比较eid，不比较ip 
			String strCnNum;
			i=0;
			j=1;
			if (MobParamConst.SIZE_OF_MaxCNx > 1){
				do{
					//br current cnNum
					instructionBlockModTreatment.addInstruction(new OFInstructionBranch((int)(7+5*i+5), ofMatch20_flowmeta_cnNum, (int)(i+1)));
					//br cnList[0]中的ID值
					instructionBlockModTreatment.addInstruction(new OFInstructionBranch(6, ofMatch20_pkt_srcEid, ofMatch20_flowmeta_cnList_id1));
					//if pkt-dstEid与cn-eid相等，需进一步判断pkt-ip是否与cn-ip相等；如不等，则应认为是一个新的CNx（但计数不增加），需覆盖cnList且pktin上报
					instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pkt_srcIP, ofMatch20_flowmeta_cnList_ip1));
					//都相等，则：JMP到“Lable后绑定转发”
					if(i==0){
						instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(3+6+2))); 
					}
					else if(i==1){
						//这里特殊是因为要回退到i==0时的JMP到“Lable后绑定转发”，比其他i值的情况要多一步
						instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(3+5+4))); 
					}
					else{
						instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(3+5+3))); 
					}
					
					//当有相同ID但不同IP时: 只需更新cnList[0]中id对应的ip（但不增加cnNum），且pktin上报
					//更新cnList[0]中该id对应的ip
					instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;	  
					//Lable：“修改pkt目的ip后pktin”
					instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (pkt_dstIP6_offset+pkt_offset*8), (SIZE_OF_IP6_bits)),(flowMeta_newNa_offset), MetadataType.FLOW_METADATA));
					//然后pktin
					if (flag_pktin_flowmetadata>0)
						instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn(flag_pktin_flowmetadata));//need MetadataFlags.FLOW_METADATA
					else
						instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());//No need MetadataFlags.FLOW_METADATA
					
					if(i>0)
						for(j=1;j<i+1;j++) {
							//br next cnList
							instructionBlockModTreatment.addInstruction(new OFInstructionBranch(5, ofMatch20_pkt_srcEid, new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_id1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)SIZE_OF_EID_bits)));
							instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pkt_srcIP, new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_ip1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)SIZE_OF_IP6_bits)));
							if (j==1){
								//如果都相等，则JMP跳回到“Lable后绑定转发”
								instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(6)));
								//如果ID相同/仅IP不同，则：先修改cnList中的当前IP
								instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;	  
								//然后，JMP跳转到：“修改pkt目的ip后pktin”
								instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(6)));								
							}
							else{
								//与j==1时的处理一致，差别仅在于：JMP回上一个处理循环中的相对位置即可
								instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(5)));
								instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;	  
								instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(5)));
							}
						}

					//当与所有已有cnList的eid不等，则认为是一个新的CNx,需将计数cnNum加1，并增加cnList，且pktin上报
					//setfield：cnNum+1
					strCnNum = String.format("%02d",i+2);
					instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_flowmeta_cnNum, strCnNum));
					//setfield：cnList中的ID
					instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_id1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)(pkt_srcEid_offset+pkt_offset*8),(short)(SIZE_OF_EID_bits))) ;
					//setfield：cnList中的ip
					instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;	  
					//setfield：pkt中的dstIP（late_bind）: setfeild from flowmetadata(0,16*8) into  FieldId.PACKET.dstIP
					instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (pkt_dstIP6_offset+pkt_offset*8), (SIZE_OF_IP6_bits)),(flowMeta_newNa_offset), MetadataType.FLOW_METADATA));
					//pktin
					if (flag_pktin_flowmetadata>0)
						instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn(flag_pktin_flowmetadata));//need MetadataFlags.FLOW_METADATA
					else
						instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());//No need MetadataFlags.FLOW_METADATA
					i++;
				}while (i<MobParamConst.SIZE_OF_MaxCNx-1);

				/*此时 : i==MobParamConst.SIZE_OF_MaxCNx-1    意味着当前cn数量已经达到允许的最大值了----------------------
				//需要注意：不能再增加cnNum。
				//对于已有cnList.ID识别出新ip后，只需更新cnList.ip值并pktin
				//如果识别到的不在已有cnList.ID中，则直接将该pkt后绑定转发，无需pktin     */
				//br current cnNum
				instructionBlockModTreatment.addInstruction(new OFInstructionBranch((int)(7+5*i), ofMatch20_flowmeta_cnNum, (int)(i+1)));
				//br cnList[0]中的ID值
				instructionBlockModTreatment.addInstruction(new OFInstructionBranch(6, ofMatch20_pkt_srcEid, ofMatch20_flowmeta_cnList_id1));
				//if pkt-dstEid与cn-eid相等，需进一步判断pkt-ip是否与cn-ip相等；如不等，则应认为是一个新的CNx（但计数不增加），需覆盖cnList且pktin上报
				instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pkt_srcIP, ofMatch20_flowmeta_cnList_ip1));
				//都相等，则：JMP到“Lable后绑定转发”
				if(i==1){
					//这里特殊是因为要回退到i==0时的JMP到“Lable后绑定转发”，比其他i值的情况要多一步
					instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(3+5+4))); 
				}
				else{
					instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(3+5+3))); 
				}
				
				//当有相同ID但不同IP时: 只需更新cnList[0]中id对应的ip（但不增加cnNum），且pktin上报
				//更新cnList[0]中该id对应的ip
				instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;	  
				//Lable：“修改pkt目的ip后pktin”
				instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (pkt_dstIP6_offset+pkt_offset*8), (SIZE_OF_IP6_bits)),(flowMeta_newNa_offset), MetadataType.FLOW_METADATA));
				//然后pktin
				if (flag_pktin_flowmetadata>0)
					instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn(flag_pktin_flowmetadata));//need MetadataFlags.FLOW_METADATA
				else
					instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());//No need MetadataFlags.FLOW_METADATA
				
				for(j=1;j<i+1;j++) {
					//br next cnList
					instructionBlockModTreatment.addInstruction(new OFInstructionBranch(5, ofMatch20_pkt_srcEid, new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_id1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)SIZE_OF_EID_bits)));
					instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pkt_srcIP, new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_ip1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)SIZE_OF_IP6_bits)));
					if (j==1){
						//如果都相等，则JMP跳回到“Lable后绑定转发”
						instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(6)));
						//如果ID相同/仅IP不同，则：先修改cnList中的当前IP
						instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;	  
						//然后，JMP跳转到：“修改pkt目的ip后pktin”
						instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(6)));								
					}
					else{
						//与j==1时的处理一致，差别仅在于：JMP回上一个处理循环中的相对位置即可
						instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(5)));
						instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;	  
						instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(5)));
					}
				}

				//here表示与已有eid都不等。由于当前cnNum已经到达或超过了最大允许CN数量，因此不需再提取pkt中的CN信息，直接JMP跳回到“Lable后绑定转发”
				instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(3)));
	
			}
			else{
				//JMP跳回到“Lable后绑定转发”
				instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(6+2)));
			}
		
			trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);
	
			FlowRule blockFlowRule = new PofFlowRuleBuilder()
					.forDevice(deviceId)
					.withTreatment(trafficTreatmentBuilder.build())
					.build();

			usetime_buildBlk = System.nanoTime()-time_build_0;

			if(tableId==MobTableID_for_Vlan){
				buildBlockID_latebind_12 = blockFlowRule;
			}else if(tableId==MobTableID_for_Qinq){
				buildBlockID_latebind_22 = blockFlowRule;

				/*TODO 临时措施，假设到这里已经有3个指令块id了*/
				addBlockIdCache(deviceId,buildBlockID_latebind_2,buildBlockID_latebind_12,buildBlockID_latebind_22);  
			}
			else{
				buildBlockID_latebind_2 = blockFlowRule;
			}
			
			return blockFlowRule;
		}


	/* 等待控制器主动发消息来查询提取metadata中的cn数据 */
    private FlowRule buildMobBlock_LateBind_WaitForCNreq(DeviceId deviceId,int tableId) {

		short i=0,j=0;
		short pkt_offset=Ipv6_OFFSET_inEthHead;
		int nextTableid=MobTableID_for_Ipv6_Next;
		if(tableId==MobTableID_for_Vlan){
				pkt_offset=Vlan_OFFSET_inEthHead;
				nextTableid=MobTableID_for_Vlan_Next;
		}else if(tableId==MobTableID_for_Qinq){
				pkt_offset=Qinq_OFFSET_inEthHead;
				nextTableid = MobTableID_for_Qinq_Next;
		}

		OFMatch20 ofMatch20_pkt_srcEid = new OFMatch20(FieldId.PACKET, (short)(pkt_srcEid_offset+pkt_offset*8), (short)SIZE_OF_EID_bits);
	    OFMatch20 ofMatch20_pkt_srcIP6 = new OFMatch20(FieldId.PACKET, (short)(pkt_srcIP6_offset+pkt_offset*8), (short)SIZE_OF_IP6_bits);
	    OFMatch20 ofMatch20_pkt_m_type = new OFMatch20(FieldId.PACKET, (short)(pkt_EID_M_TYPE_offset+pkt_offset*8), (short)(8*1));
	    OFMatch20 ofMatch20_pkt_m_cnNum = new OFMatch20(FieldId.PACKET, (short)(pkt_EID_M_CNnum_offset+pkt_offset*8), (short)(8*1));
	    
	    OFMatch20 ofMatch20_flowmeta_cnList_id1 = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_id1_offset),(short)SIZE_OF_EID_bits);
	    OFMatch20 ofMatch20_flowmeta_cnList_ip1 = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_ip1_offset),(short)SIZE_OF_IP6_bits);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder(); 
	    InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		//br if (pkt_EidNextHead == Mob_SEANET_IDP_TYPE){是idp，则进一步检查msg_type；否则，按seadp数据处理}
		OFMatch20 ofMatch20_pkt_EidNextHead_type = new OFMatch20(FieldId.PACKET, (short)(pkt_EID_NEXT_HEADER_offset+pkt_offset*8), (short)(8*1));
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch((int)(6+2*MobParamConst.SIZE_OF_MaxCNx), ofMatch20_pkt_EidNextHead_type, (int)MobParamConst.Mob_SEANET_IDP_TYPE));
		
		//br   if (pkt_EID_MSG_TYPE==0x0f){提取flowMeta_CNList构造ACK并pktout(ack)}  else {check tag...}
	    OFMatch20 ofMatch20_pkt_msg_type = new OFMatch20(FieldId.PACKET, (short)(pkt_EID_MSG_TYPE_offset+pkt_offset*8), (short)8);
	    instructionBlockModTreatment.addInstruction(new OFInstructionBranch((int)(5+2*MobParamConst.SIZE_OF_MaxCNx), ofMatch20_pkt_msg_type, (int)MobParamConst.Mob_IDMSG_TYPE_reqCN));//request CNx info

		//if request CNx --------------------------		
		// SET:type==ack(0x01)
		instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pkt_m_type, "01"));
		// SET:cnCurNum
		instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(ofMatch20_pkt_m_cnNum,(int)(flowMeta_cnCurNum_offset), MetadataType.FLOW_METADATA));
		// SET:List
		short copy_offset = (short)(pkt_EID_M_CNList_offset + pkt_offset*8);
		i=0;
	    do {
	    	instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (short)(copy_offset), (short)SIZE_OF_EID_bits),(int)(flowMeta_CNList_id1_offset+i*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)), MetadataType.FLOW_METADATA));
	    	copy_offset += SIZE_OF_EID_bits;
	    	instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (short)(copy_offset), (short)SIZE_OF_IP6_bits),(int)(flowMeta_CNList_ip1_offset+i*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)), MetadataType.FLOW_METADATA));
	    	copy_offset += SIZE_OF_IP6_bits;
			i++;
	 	}while(i<MobParamConst.SIZE_OF_MaxCNx);
		
		// SET: packet metadata,2(0,8)=0xff
		OFMatch20 ofMatch20_pktmetadata = new OFMatch20(FieldId.PACKET_METADATA, (0*8), (1*8));
	    instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_pktmetadata, MobParamConst.FLAG_SEANET_MOB_CnReq));
		if (MobParamConst.Employ_NO_AE){
				//packet_in
        		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
			}
		else{
				//toae信令单元
				instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, 0, 0, MobParamConst.aePort));
			}

			
		//else: --------------------------		
		//br check if tag==1(need to check CNx)
		OFMatch20 ofMatch20_flowmeta_tag = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_tag_offset), (short)8);
	    instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_flowmeta_tag, (int)(Mob_IDMSG_TAG_NeedCHK)));
	    
	    //br check if cnNum==CNmax
	    OFMatch20 ofMatch20_flowmeta_cnMaxNum = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_cnMaxNum_offset), (short)8);
	    OFMatch20 ofMatch20_flowmeta_cnNum = new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_cnCurNum_offset), (short)8);
	    instructionBlockModTreatment.addInstruction(new OFInstructionBranch(4, ofMatch20_flowmeta_cnNum, ofMatch20_flowmeta_cnMaxNum));
	    // SET:Tag=0 no need to check again
		instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_flowmeta_tag, str_Mob_IDMSG_TAG_NoCHK));
		/*Lable后绑定转发:  JMP HERE===================================    */
	    //setfeild from flowmetadata(0,16*8) into  FieldId.PACKET.dstIP
	    instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (pkt_dstIP6_offset+pkt_offset*8), (SIZE_OF_IP6_bits)),(flowMeta_newNa_offset), MetadataType.FLOW_METADATA));
	    //goto next-table 
	    instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(nextTableid));
	    
	    /*根据当前cn数量，逐个比较*/    
	    // br if cnNum==0
	    instructionBlockModTreatment.addInstruction(new OFInstructionBranch(5, ofMatch20_flowmeta_cnNum, (int)0));
	    instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_flowmeta_cnNum, "01"));
	    instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_id1_offset),(short)(pkt_srcEid_offset+pkt_offset*8),(short)(SIZE_OF_EID_bits))) ;
		instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;    
		//jmp to Label:后绑定转发  JMP(-6)
		instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(6)));
	    
	    // br else cnNum！=0 then check cnNum from 1 to 4 
	    // 理论上应当br pkt.srcEid & pkt.srcIP with CNList[]  目前实现中，只比较eid，不比较ip 
	    String strCnNum;
	    i=0;
		j=1;
		if (MobParamConst.SIZE_OF_MaxCNx > 1){
		    //for(i=0;i<MobParamConst.SIZE_OF_MaxCNx-1;i++) {
		    do{
			    instructionBlockModTreatment.addInstruction(new OFInstructionBranch((int)(7+2*i), ofMatch20_flowmeta_cnNum, (int)(i+1)));
			    //br first
			    instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pkt_srcEid, ofMatch20_flowmeta_cnList_id1));
			    instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(3)));
			    if(i>0)
				    for(j=1;j<i+1;j++) {
				    	//br next
				    	instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_pkt_srcEid, new OFMatch20(FieldId.FLOW_METADATA, (short)(flowMeta_CNList_id1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)SIZE_OF_EID_bits)));
			    		instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(2)));
				    }
			    //else setfield：cnNum+1，并记录cnList
			    strCnNum = String.format("%02d",i+2);
				instructionBlockModTreatment.addInstruction(new OFInstructionSetField(ofMatch20_flowmeta_cnNum, strCnNum));
				instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_id1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)(pkt_srcEid_offset+pkt_offset*8),(short)(SIZE_OF_EID_bits))) ;
				instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.FLOW_METADATA,(short)(flowMeta_CNList_ip1_offset+j*(SIZE_OF_EID_bits+SIZE_OF_IP6_bits)),(short)(pkt_srcIP6_offset+pkt_offset*8),(short)(SIZE_OF_IP6_bits))) ;    
				instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(4)));
				i++;
		 	}while (i<MobParamConst.SIZE_OF_MaxCNx-1);

	    }
		instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,(int)(1)));
  	
    	trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		if(tableId==MobTableID_for_Vlan){
			buildBlockID_latebind_12 = blockFlowRule;
		}else if(tableId==MobTableID_for_Qinq){
			buildBlockID_latebind_22 = blockFlowRule;
		}
		else{
			buildBlockID_latebind_2 = blockFlowRule;
		}
		
		return blockFlowRule;
	}


    private void removeEntry_InAppServTable(DeviceId deviceId, int tableId,int blockId, String ipv6Dst, String ipv6DstMask, String udpSrcPort, String udpSrcPortMask, String udpDstPort, String udpDstPortMask, int priority,int app_flag){

        if ((deviceService==null) || !deviceService.isAvailable(deviceId)) 
        {    
            log.error("[mob app] removeEntry_InAppServTable ++++++++++++++++++ deviceID= {} isn't available!",deviceId);
            return;
        }
        
        short offset=Ipv6_OFFSET_inEthHead;       
        if (tableId == AppServTableID_for_Ipv6){
            offset=Ipv6_OFFSET_inEthHead;
        }else if(tableId==AppServTableID_for_Vlan){
            offset=Vlan_OFFSET_inEthHead;
        }else if(tableId==AppServTableID_for_Qinq){
            offset=Qinq_OFFSET_inEthHead;
        }else{
            //log.debug("[mob app] ++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }

			//construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("INPUT_PORT",FieldId.INPORT, (0*8), (2*8), appServTable_inPutPort, appServTable_inPutPortMask);    
        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), appServTable_ethDst, appServTable_ethDstMask);
        selector.addOFMatchX("IP_NEXT_HEADER",FieldId.PACKET, (pkt_IP6_nextHead_offset+offset*8), (1*8), appServTable_ipNextHeader, appServTable_ipNextHeaderMask);
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (short)(pkt_dstIP6_offset+offset*8), (SIZE_OF_NA_Bytes*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("UDP_SRC_PORT",FieldId.PACKET, (short)(pkt_srcUdpPort_offset+offset*8), (2*8), udpSrcPort, udpSrcPortMask);
        selector.addOFMatchX("UDP_DST_PORT",FieldId.PACKET, (short)(pkt_dstUdpPort_offset+offset*8), (2*8), udpDstPort, udpDstPortMask);
        
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = null;
                
        long blockCookie = 0;
       
        switch (blockId){
            case BlockID_TOAE://output AE
            {
                flowModTreatment = new FlowModTreatment(buildGotoAEInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_PKTIN://packet_in
            {
                flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
                break;
            }
			case BlockID_GOTOTABLE://goto_table
            {
                flowModTreatment = new FlowModTreatment(buildGotoTableInstructionBlock(deviceId,tableId+2).id().value());
                break;
            }
           
            default:
            {
            		log.error("[mob app] ++++++++++++++++++ deviceID= {} blockId unknown!",deviceId);
            		return;
                //break;
            }
        } 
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
        
        log.debug("[mob app] removeIpv6ApplicationTableBaseEntry {} end",deviceId);  
    }


    //下发流表项
    private void addEntry_InAppServTable(DeviceId deviceId, int tableId,int blockId, String ipv6Dst, String ipv6DstMask, String udpSrcPort, String udpSrcPortMask, String udpDstPort, String udpDstPortMask, int priority,int app_flag)
    {
        if ((deviceService==null) || !deviceService.isAvailable(deviceId)) 
        {    
            log.error("[mob app] addEntry_InAppServTable ++++++++++++++++++ deviceID= {} isn't available!",deviceId);
            return;
        }
		
        short offset=Ipv6_OFFSET_inEthHead;
        if (tableId == AppServTableID_for_Ipv6){
            offset=Ipv6_OFFSET_inEthHead;
        }else if(tableId==AppServTableID_for_Vlan){
            offset=Vlan_OFFSET_inEthHead;
        }else if(tableId==AppServTableID_for_Qinq){
            offset=Qinq_OFFSET_inEthHead;
        }else{
            //log.debug("++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }

        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("INPUT_PORT",FieldId.INPORT, (0*8), (2*8), appServTable_inPutPort, appServTable_inPutPortMask);    
        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), appServTable_ethDst, appServTable_ethDstMask);
        selector.addOFMatchX("IP_NEXT_HEADER",FieldId.PACKET, (pkt_IP6_nextHead_offset+offset*8), (1*8), appServTable_ipNextHeader, appServTable_ipNextHeaderMask);
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (short)(pkt_dstIP6_offset+offset*8), (SIZE_OF_NA_Bytes*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("UDP_SRC_PORT",FieldId.PACKET, (short)(pkt_srcUdpPort_offset+offset*8), (2*8), udpSrcPort, udpSrcPortMask);
        selector.addOFMatchX("UDP_DST_PORT",FieldId.PACKET, (short)(pkt_dstUdpPort_offset+offset*8), (2*8), udpDstPort, udpDstPortMask);
        
        
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = null;

        switch (blockId){
            case BlockID_TOAE://output AE
            {
                flowModTreatment = new FlowModTreatment(buildGotoAEInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_PKTIN://packet_in
            {
                flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
                break;
            }
			case BlockID_GOTOTABLE://goto_table
            {
                flowModTreatment = new FlowModTreatment(buildGotoTableInstructionBlock(deviceId,tableId+2).id().value());
                break;
            }

            default:
            {
            	log.error("[mob app] ++++++++++++++++++ deviceID= {} blockId unknown!",deviceId);
            	return;
                //break;
            }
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
        
        //log.debug("[mob app] addEntry_InAppServTable {} end",deviceId);  

    }

    private void removeEntry_InAppServTable2(DeviceId deviceId, int tableId,int blockId, String ipv6Dst, String ipv6DstMask, String udpSrcPort, String udpSrcPortMask, String udpDstPort, String udpDstPortMask, int priority,int app_flag){

        if ((deviceService==null) || !deviceService.isAvailable(deviceId)) 
        {    
            log.error("[mob app] ++++++++++++++++++ deviceID= {} isn't available!",deviceId);
            return;
        }
        
        short offset=Ipv6_OFFSET_inEthHead;       
        if (tableId == AppServTable2ID_for_Ipv6){
            offset=Ipv6_OFFSET_inEthHead;
        }else if(tableId==AppServTable2ID_for_Vlan){
            offset=Vlan_OFFSET_inEthHead;
        }else if(tableId==AppServTable2ID_for_Qinq){
            offset=Qinq_OFFSET_inEthHead;
        }else{
            //log.debug("++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }

			//construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("INPUT_PORT",FieldId.INPORT, (0*8), (2*8), appServTable_inPutPort, appServTable_inPutPortMask);    
        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), appServTable_ethDst, appServTable_ethDstMask);
        selector.addOFMatchX("IP_NEXT_HEADER",FieldId.PACKET, (pkt_IP6_nextHead_offset+offset*8), (1*8), appServTable_ipNextHeader, appServTable_ipNextHeaderMask);
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (short)(pkt_dstIP6_offset+offset*8), (SIZE_OF_NA_Bytes*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("UDP_SRC_PORT",FieldId.PACKET, (short)(pkt_srcUdpPort_offset+offset*8), (2*8), udpSrcPort, udpSrcPortMask);
        selector.addOFMatchX("UDP_DST_PORT",FieldId.PACKET, (short)(pkt_dstUdpPort_offset+offset*8), (2*8), udpDstPort, udpDstPortMask);
        
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = null;
                
        long blockCookie = 0;
       
        switch (blockId){
            case BlockID_TOAE://output AE
            {
                flowModTreatment = new FlowModTreatment(buildGotoAEInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_PKTIN://packet_in
            {
                flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
                break;
            }
			case BlockID_GOTOTABLE://goto_table
            {
                flowModTreatment = new FlowModTreatment(buildGotoTableInstructionBlock(deviceId,tableId+2).id().value());
                break;
            }
           
            default:
            {
            		log.error("[mob app] ++++++++++++++++++ deviceID= {} blockId unknown!",deviceId);
            		return;
                //break;
            }
        } 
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
        
        log.debug("[mob app] removeIpv6ApplicationTable2BaseEntry {} end",deviceId);  
    }


    //下发流表项
    private void addEntry_InAppServTable2(DeviceId deviceId, int tableId,int blockId, String ipv6Dst, String ipv6DstMask, String udpSrcPort, String udpSrcPortMask, String udpDstPort, String udpDstPortMask, int priority,int app_flag)
    {
        if ((deviceService==null) || !deviceService.isAvailable(deviceId)) 
        {    
            log.error("[mob app] ++++++++++++++++++ deviceID= {} isn't available!",deviceId);
            return;
        }
		
        short offset=Ipv6_OFFSET_inEthHead;
        if (tableId == AppServTable2ID_for_Ipv6){
            offset=Ipv6_OFFSET_inEthHead;
        }else if(tableId==AppServTable2ID_for_Vlan){
            offset=Vlan_OFFSET_inEthHead;
        }else if(tableId==AppServTable2ID_for_Qinq){
            offset=Qinq_OFFSET_inEthHead;
        }else{
            //log.debug("++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }

        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("INPUT_PORT",FieldId.INPORT, (0*8), (2*8), appServTable_inPutPort, appServTable_inPutPortMask);    
        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), appServTable_ethDst, appServTable_ethDstMask);
        selector.addOFMatchX("IP_NEXT_HEADER",FieldId.PACKET, (pkt_IP6_nextHead_offset+offset*8), (1*8), appServTable_ipNextHeader, appServTable_ipNextHeaderMask);
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (short)(pkt_dstIP6_offset+offset*8), (SIZE_OF_NA_Bytes*8), ipv6Dst, ipv6DstMask);
        selector.addOFMatchX("UDP_SRC_PORT",FieldId.PACKET, (short)(pkt_srcUdpPort_offset+offset*8), (2*8), udpSrcPort, udpSrcPortMask);
        selector.addOFMatchX("UDP_DST_PORT",FieldId.PACKET, (short)(pkt_dstUdpPort_offset+offset*8), (2*8), udpDstPort, udpDstPortMask);
        
        
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = null;

        switch (blockId){
            case BlockID_TOAE://output AE
            {
                flowModTreatment = new FlowModTreatment(buildGotoAEInstructionBlock(deviceId).id().value());
                break;
            }
            case BlockID_PKTIN://packet_in
            {
                flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
                break;
            }
			case BlockID_GOTOTABLE://goto_table
            {
                flowModTreatment = new FlowModTreatment(buildGotoTableInstructionBlock(deviceId,tableId+2).id().value());
                break;
            }

            default:
            {
            	log.error("[mob app] ++++++++++++++++++ deviceID= {} blockId unknown!",deviceId);
            	return;
                //break;
            }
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
        
        //log.debug("addEntry_InAppServTable2 {} end",deviceId);  

    }


	private void addEntry_InMobTable(DeviceId deviceId, int tableId, int blockId, String idProtocolType,  String idProtocolTypeMask, String srcEid, String srcEidMask, String dstEid, String dstEidMask, String initFlowMeta, int reasonType)
    //private void addEntry_InMobTable(DeviceId deviceId, int tableId, int blockId, String idProtocolType,  String idProtocolTypeMask, String msgType, String msgTypeMask, String dstEid, String dstEidMask, String initFlowMeta, int reasonType)
    {
        //log.debug("MyAddEntry_InMobTable+++++++++++++ begin --- deviceId={} tableId={}  iblockId={}, reasonType={}",deviceId,tableId,blockId,reasonType);             
        if ((deviceService==null) || !deviceService.isAvailable(deviceId)) 
        {    
            log.error("[mob app] addEntry_InMobTable++++++++++++++++++  device {} isn't available! tableid={},blockId={},reasonType={}",deviceId,tableId,blockId,reasonType);
            return;
        }

        short offset = Ipv6_OFFSET_inEthHead;
        if (tableId == MobTableID_for_Ipv6){
            offset = Ipv6_OFFSET_inEthHead;
        }else if(tableId==MobTableID_for_Vlan){
            offset = Vlan_OFFSET_inEthHead;
        }else if(tableId==MobTableID_for_Qinq){
            offset = Qinq_OFFSET_inEthHead;
        }else{
            //log.debug("[mob app] addEntry_InMobTable++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }

        OFMatchXSelector selector = new OFMatchXSelector(); 
        selector.addOFMatchX("ID_NEXT_HEAD_TYPE",FieldId.PACKET, (short)(pkt_EID_NEXT_HEADER_offset+offset*8), (short)8, idProtocolType, idProtocolTypeMask);
        //selector.addOFMatchX("MSG_TYPE",FieldId.PACKET, (short)(pkt_EID_MSG_TYPE_offset+offset*8), (short)8, msgType, msgTypeMask);
        selector.addOFMatchX("SRC_EID",FieldId.PACKET, (short)(pkt_srcEid_offset+offset*8), (short)(SIZE_OF_EID_bits), srcEid, srcEidMask);
        selector.addOFMatchX("DST_EID",FieldId.PACKET, (short)(pkt_dstEid_offset+offset*8), (short)(SIZE_OF_EID_bits), dstEid, dstEidMask);

		/* 构建初始flow_metadata值，重点参数是：newNA、是否启动CNx监测（Mob_IDMSG_TAG_NeedCHK） */
		byte[] flow_metadata = new byte[MobParamConst.SIZE_OF_MobTableFlowMetadata];
		byte[] initFlowMeta17 = hexStringToBytes(initFlowMeta);
		int i=0;
		for (i=0; i< SIZE_OF_NA_Bytes; i++)
		{
			flow_metadata[i] = initFlowMeta17[i];
		}	
		//if ((reasonType == LATE_BIND_REASON_RESACK) || (reasonType == LATE_BIND_REASON_MOVEVNT))
		//	flow_metadata[i]=(byte) Mob_IDMSG_TAG_NeedCHK;	//tag
		//else
			flow_metadata[i]=(byte) Mob_IDMSG_TAG_NoCHK;	//set tag=NoNeedCHK CNx
		flow_metadata[i+1]=(byte) reasonType;
		flow_metadata[i+2]=(byte) MobParamConst.SIZE_OF_MaxCNx; 		//maxNum
		flow_metadata[i+3]=(byte) 0;						//curNum
		//flow_metadata后面的对应List[36*5]，也应都设置为0	

        long blockCookie = 0;
		int priority = Priority_ProcessM1; 
		int timeoutType = TIMEOUT_TYPE_Permanent;
		int timeoutValue = 0;

        switch (blockId){
            case BlockID_Mob_ProcessM1:
            {
            	blockCookie = buildMobBlock_ProcessM1(deviceId,tableId).id().value();
				priority = Priority_ProcessM1; 
				timeoutType = TIMEOUT_TYPE_Permanent;
				timeoutValue = 0;
                break;
            }
            case BlockID_Mob_LateBind:
            {
                blockCookie = buildMobBlock_LateBind(deviceId,tableId).id().value();
				priority = Priority_LateBind; 
				timeoutType = TIMEOUT_TYPE_Idle;
				timeoutValue = TIMEOUT_V_LateBind;
                break;
            }
			case BlockID_Mob_LateBindAndListen:
            {
                blockCookie = buildMobBlock_LateBind(deviceId,tableId).id().value();
				priority = Priority_LateBindAndListen; 
				timeoutType = TIMEOUT_TYPE_Idle;
				timeoutValue = TIMEOUT_V_LateBind;
				flow_metadata[SIZE_OF_NA_Bytes]=(byte) Mob_IDMSG_TAG_NeedCHK;	//set tag=NeedCHK CNx
                break;
            }
            
            default:
            {
            	return;
	            //break;
            }
        }

		FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie,flow_metadata);
        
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
        
            //log.debug("[mob app] {} addentry flowRule {}, blockCookie:{} end",deviceId,flowRule, blockCookie);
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
        
            //log.debug("[mob app] {} addentry flowRule {}, blockCookie:{} end",deviceId,flowRule, blockCookie);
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
        
            //log.debug("[mob app] {} addentry flowRule {}, blockCookie:{} end",deviceId,flowRule, blockCookie);
        }
        else
        {
            //log.error(" [mob app] ++++++++++++++++++mobilityaddentry deviceId={} tableId={} un-expected timeoutType={}!",deviceId,tableId,timeoutType);
            return;
        }  
        //log.debug("[mob app] addEntry_InMobTable in deviceId={} tableId={} iblockId={}, reasonType={}",deviceId,tableId,blockId,reasonType);     
    }


    private void removeEntry_InMobTable(DeviceId deviceId, int tableId, int blockId, String idProtocolType,  String idProtocolTypeMask, String srcEid, String srcEidMask, String dstEid, String dstEidMask, String initFlowMeta, int reasonType)
    {
        if ((deviceService==null) || !deviceService.isAvailable(deviceId)) 
        {    
            log.error("[mob app] removeEntry_InMobTable++++++++++++++++++  device {} isn't available! tableid={},blockId={},reasonType={}",deviceId,tableId,blockId,reasonType);
            return;
        }

        short offset = Ipv6_OFFSET_inEthHead;
        if (tableId == MobTableID_for_Ipv6){
            offset = Ipv6_OFFSET_inEthHead;
        }else if(tableId==MobTableID_for_Vlan){
            offset = Vlan_OFFSET_inEthHead;
        }else if(tableId==MobTableID_for_Qinq){
            offset = Qinq_OFFSET_inEthHead;
        }else{
            //log.debug("[mob app] removeEntry_InMobTable++++++++++++++++++ tableid= {} isn't expected!",tableId);
            return;
        }
       
        byte[] flow_metadata = new byte[MobParamConst.SIZE_OF_MobTableFlowMetadata];
        byte [] initFlowMeta17 = hexStringToBytes(initFlowMeta);
        int i=0;
        for (i=0; i< SIZE_OF_NA_Bytes; i++)
        {
            flow_metadata[i] = initFlowMeta17[i];
        }   
		flow_metadata[i]=(byte) Mob_IDMSG_TAG_NoCHK; 	//tag
        flow_metadata[i+1]=(byte) reasonType;
        flow_metadata[i+2]=(byte) MobParamConst.SIZE_OF_MaxCNx;			//maxNum
        flow_metadata[i+3]=(byte) 0;					//curNum

       //construct selector
        OFMatchXSelector selector = new OFMatchXSelector(); 
        selector.addOFMatchX("ID_NEXT_HEAD_TYPE",FieldId.PACKET, (short)(pkt_EID_NEXT_HEADER_offset+offset*8), (short)8, idProtocolType, idProtocolTypeMask);
		//selector.addOFMatchX("MSG_TYPE",FieldId.PACKET, (short)(pkt_EID_MSG_TYPE_offset+offset*8), (short)8, msgType, msgTypeMask);
		selector.addOFMatchX("SRC_EID",FieldId.PACKET, (short)(pkt_srcEid_offset+offset*8), (short)(SIZE_OF_EID_bits), srcEid, srcEidMask);
        selector.addOFMatchX("DST_EID",FieldId.PACKET, (short)(pkt_dstEid_offset+offset*8), (short)(SIZE_OF_EID_bits), dstEid, dstEidMask);
        
        long blockCookie = 0;
		int priority=Priority_LateBind;	
		int timeoutType=TIMEOUT_TYPE_Idle;
		int timeoutValue=TIMEOUT_V_LateBind;

        switch (blockId){
            case BlockID_Mob_ProcessM1:
            {
            	blockCookie = buildMobBlock_ProcessM1(deviceId,tableId).id().value();
				priority = Priority_ProcessM1; 
				timeoutType = TIMEOUT_TYPE_Permanent;
				timeoutValue = 0;
                break;
            }
            case BlockID_Mob_LateBind:
            {
                blockCookie = buildMobBlock_LateBind(deviceId,tableId).id().value();
				priority = Priority_LateBind; 
				timeoutType = TIMEOUT_TYPE_Idle;
				timeoutValue = TIMEOUT_V_LateBind;
                break;
            }
            case BlockID_Mob_LateBindAndListen:
            {
                blockCookie = buildMobBlock_LateBind(deviceId,tableId).id().value();
				priority = Priority_LateBindAndListen; 
				timeoutType = TIMEOUT_TYPE_Idle;
				timeoutValue = TIMEOUT_V_LateBind;
				break;
            }
            default:
            {
            	return;
                //break;
            }

        }

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie,flow_metadata);
        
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
            flowRuleService.removeFlowRules(flowRule);        
            if(flowEntrySentCache.contains(flowRule)) {
            		flowEntrySentCache.remove(flowRule);
        		}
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
            flowRuleService.removeFlowRules(flowRule);        
            if(flowEntrySentCache.contains(flowRule)) {
            		flowEntrySentCache.remove(flowRule);
        		}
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
            flowRuleService.removeFlowRules(flowRule);        
            if(flowEntrySentCache.contains(flowRule)) {
            		flowEntrySentCache.remove(flowRule);
        		}
        }
        else
        {
            //log.error(" [mob app] ++++++++++++++++++remove entry deviceId={} tableId={} un-expected timeoutType={}!",deviceId,tableId,timeoutType);
            return;
        }  
        //log.debug("[mob app] removeEntry_InMobTable {} in deviceId={} tableId={} iblockId={}, reasonType={}",deviceId,tableId,blockId,reasonType);     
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


	private boolean checkDeviceInterfaceAddress(DeviceId deviceId,String askIp){
			//int intf_num=0;
			//log.debug("[mob app] [checkDeviceInterfaceAddress] askIp ={}",askIp);
			boolean find = false;
			Set<Interface> intfs=interfaceService.getInterfaces();
			for(Interface intf:intfs)
			{
				DeviceId deviceIdInf=intf.connectPoint().deviceId();
				if((deviceIdInf.toString()).equals(deviceId.toString()))
				{
					//intf_num++;
					//log.debug(" intf_num ={}",intf_num);
					List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();				
					if( (!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0) ) 
					{
						//log.debug(" intfIpAddresses size ={}",intfIpAddresses.size());
						for(int i=0; i<intfIpAddresses.size(); i++) 
						{
							IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
							if(ipAddress.isIp6()) 
							{
								Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
								String ipv6Dst = bytesToHexString(ip6Prefix.address().toOctets());
								//log.debug("[mob app] [checkDeviceInterfaceAddress] ipv6Dst ={}",ipv6Dst);
								if(ipv6Dst.equals(askIp)==true){
									find = true;
									//log.debug("[mob app] [checkDeviceInterfaceAddress] find !!!");
									break;
								}
								
							}		
						}
					}	
				}		
			}
			return find;
		}


	/* M1通告的数据结构：
		ID头部：（共44字节）
			下一个头类型（1B） =0x02   表示需要沿路SEANet交换机节点处理这个报文
			本首部长度（1B）
			SEANET协议属性（2B）
			源EID （20字节）
			目的EID （20字节）
		ID负载：（共80字节）
			MSG_TYPE （1B）	= 0x01表示是M1通告。0xff表示是对端CNx信息提取消息。
			Type（1B） =   0表示M1，1表示M1-ACK
			Code（1B） = 0表示是来自本节点构造，1表示否（即来自其他节点转发）
			保留（1B）
			对端CN的EID（20字节）
			移动端MN的EID（20字节）
			移动端MN的新NA（16字节）
			M1构造节点ID（20字节）
	*/
	private void createM1_Msg(DeviceId deviceId,byte[] srcIp,byte[] dstIp,byte[] cnEid,byte[] mnEid,byte[] mnNewIp) {

		  log.info("[createM1_Msg] ({})=== srcIp:{},dstIp:{},cnEid={},mnEid={},mnNewIp={}",deviceId,bytesToHexString(srcIp),bytesToHexString(dstIp),bytesToHexString(cnEid),bytesToHexString(mnEid),bytesToHexString(mnNewIp));
	 
		  byte[] idpPayload = new byte[48+3*SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes];
		 
		  idpPayload[0] = (byte)(MobParamConst.Mob_SEANET_IDP_TYPE);				  
		  idpPayload[1] = (byte)(48+3*SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes);	//len
		  idpPayload[2] = 0; 	 
		  idpPayload[3] = 0; 	
		  int pos=4;
		  System.arraycopy(mnEid, 0, idpPayload, pos, SIZE_OF_ID_Bytes);
		  pos = pos+SIZE_OF_ID_Bytes;
		  System.arraycopy(cnEid, 0, idpPayload, pos, SIZE_OF_ID_Bytes);
		  pos = pos+SIZE_OF_ID_Bytes;
		  
		  idpPayload[pos] = (byte)(MobParamConst.Mob_IDMSG_TYPE_M1);//msg_type=0x01
		  pos += 1;
		  idpPayload[pos] = 0;	//Type=0,request
		  pos += 1;
		  idpPayload[pos] = (byte)(Mob_IDMSG_M1_Code_Native);	//code=0, Mob_IDMSG_M1_Code_Native; code=1,Mob_IDMSG_M1_Code_FwdIn
		  pos += 1;
		  idpPayload[pos] = 0;	//reserved=0
		  pos += 1;
		  System.arraycopy(cnEid, 0, idpPayload, pos, SIZE_OF_ID_Bytes);
		  pos = pos+SIZE_OF_ID_Bytes;
		  System.arraycopy(mnEid, 0, idpPayload, pos, SIZE_OF_ID_Bytes);
		  pos = pos+SIZE_OF_ID_Bytes;
		  System.arraycopy(mnNewIp, 0, idpPayload, pos, SIZE_OF_NA_Bytes);
		  pos = pos+SIZE_OF_NA_Bytes;
		  /* 源交换机节点ID：目前使用deviceID */
		  /* 因为deviceID目前看都是类似“pof:0000000000000001”这样固定长度20的字符串 */
		  System.arraycopy(deviceId.toString().getBytes(), 0, idpPayload, pos, SIZE_OF_ID_Bytes); 
		  
		  sendmessage.sendIdpPacketOutMsgToTable(deviceId,MobParamConst.PktoutTableID_FIB,srcIp,dstIp,idpPayload);	 
		  
	 }
	 

	

     //Packet processor for packet that be packed-in     
    private class ForwardingProcessor implements PacketProcessor 
    {
        @Override
        public void process(PacketContext context) 
        {
            //log.debug("++++++++++++++++++  SEANET Mobility app(VERSION={}) receive packet in PacketProcessor!   ********",MobParamConst.MOBILITY_VERSION);
			time_m0_ns = System.nanoTime();
            if (context.isHandled()) 
            {
                return;
            }

            InboundPacket pkt = context.inPacket();
            Ethernet packet = pkt.parsed();         // packet in ethernet format
            if (packet == null) 
            {  
                //log.debug("++++++++++++++++++  packet == null  ");
                return;
            }

			// Bail if this is deemed to be a control packet.
            short pkt_type = packet.getEtherType();
            if ((pkt_type == Ethernet.TYPE_LLDP) || (pkt_type == Ethernet.TYPE_BSN))
            {
                //log.debug("++++++++++++++++++  packet == TYPE_LLDP or TYPE_BSN.  return ");
                return;
            }

            if(pkt_type == Ethernet.TYPE_IPV4) {
                //log.debug("++++++++++++++++++  packet == TYPE_IPV4.  return ");
                return;
            }

			int tableidInt = 0;
            if (pkt_type == Ethernet.TYPE_IPV6){
				//check: if the pkt is sent from mob table
				Optional<TableId> tableId = pkt.table();
				TableId tableidd = tableId.get();
			   	if(tableId.isPresent()) {
					if(tableidd instanceof IndexTableId) {
						//log.debug("[mob app]+++  pkt.table().get() = "+tableidd);
					 	IndexTableId tid = (IndexTableId)tableidd;
					 	tableidInt =  tid.id().intValue();
					 	//log.debug("[mob app]+++  tableidInt = "+tableidInt);
					 	if (MobParamConst.NATIVE_CONTROLLER_TEST){
							if (!((tableidInt == MobTableID_for_Ipv6) || (tableidInt == MobTableID_for_Vlan) || (tableidInt == MobTableID_for_Qinq) 
								|| (tableidInt == AppServTable2ID_for_Ipv6)  || (tableidInt == AppServTable2ID_for_Vlan)  || (tableidInt == AppServTable2ID_for_Qinq))){
								return;
							}
					 	}
						else{
							if (!((tableidInt == MobTableID_for_Ipv6) || (tableidInt == MobTableID_for_Vlan) || (tableidInt == MobTableID_for_Qinq) 
								|| (tableidInt == AppServTableID_for_Ipv6)  || (tableidInt == AppServTableID_for_Vlan)  || (tableidInt == AppServTableID_for_Qinq))){
								return;
							}
						}
						//log.debug("[mob app]+++  tableidInt = "+tableidInt);
					}
					else{
							log.error("[mob app] get tableId fails in pktin.   return!");
							return;
					}
			   	}
				else{
					log.error("[mob app] NO tableId is Present in pktin.   return!");
					return;
				}
         
	            DeviceId switchDeviceId = pkt.receivedFrom().deviceId();
	            //ByteBuffer packetco = context.inPacket().unparsed();
	            //packetco.rewind();
	            //byte bytes[] = new byte[packetco.remaining()];
	            //packetco.get(bytes, 0, bytes.length);
	            //String receivedString = bytesToHexString(bytes);
	            //log.debug("++++++++++++++++++ pacekt String ( len:{}   from DeviceId={} ) = {}",bytes.length,switchDeviceId,receivedString);

           
                IPv6 ipv6Packet = (IPv6) packet.getPayload();
                if(ipv6Packet==null)
                {
                    //log.debug("++++++++++++++++++ ipv6 payload is null.  return");
                    return;
                }
				usetime_ipParse=System.nanoTime()-time_m0_ns;
                
                byte nextHdr = (byte)(ipv6Packet.getNextHeader());
				//log.debug("[mob app] ++++++++++++++++++ NextHeader= ({})",nextHdr);
                if (nextHdr == IPv6.PROTOCOL_UDP) {
                    UDP udp = (UDP) ipv6Packet.getPayload();
                    short srcPort = (short)(udp.getSourcePort()); 
                    short dstPort = (short)(udp.getDestinationPort()); 
					//log.debug("[mob app]++++++++++++++++++ receive udp packet with srcPort="+srcPort+"   dstPort="+dstPort);
                    if ((srcPort == MobParamConst.SrcPort_MoveEventMsg) && (dstPort == MobParamConst.DstPort_MoveEventMsg)){
                    		mobPktHandler_MobEventMsg(switchDeviceId,ipv6Packet);
                    }
                    else if ((srcPort == MobParamConst.SrcPort_M2) && (dstPort == MobParamConst.DstPort_M2)){
                    		mobPktHandler_M2_MsgOrAck(switchDeviceId,ipv6Packet);
                    }
					else if ((dstPort == MobParamConst.DstPort_ResAck_forMob) && ((srcPort == MobParamConst.SrcPort_ResAck_C3) || (srcPort == MobParamConst.SrcPort_ResAck_C2) || (srcPort == MobParamConst.SrcPort_ResAck_C1)) ){
                    		mobPktHandler_ResReqAck(switchDeviceId,ipv6Packet);
                    }
					else {
                        //log.error("[mob app]++++++++++++++++++ UDP packet is NOT mobility contrl_msg !");
                        return;
                    }
                } 
                else if (nextHdr == (byte)(MobParamConst.Mob_SEANET_HEAD_TYPE)) {
                    byte[] ipv6Payload = ipv6Packet.getPayload().serialize();
                    short idHeadType =  (short)(ipv6Payload[0]);
					short mobMsgHeadType =  (short)(ipv6Payload[4+2*SIZE_OF_ID_Bytes]);
					//log.debug("[mob app] nextHdr={}, idHeadType={}, mobMsgHeadType={}",nextHdr,idHeadType,mobMsgHeadType);
					if ((idHeadType == MobParamConst.Mob_SEANET_IDP_TYPE) && (mobMsgHeadType==MobParamConst.Mob_IDMSG_TYPE_M1)){
						mobPktHandler_M1_Msg(switchDeviceId,packet,tableidInt);
					}
					else if ((idHeadType == MobParamConst.Mob_SEANET_IDP_TYPE) && (mobMsgHeadType==MobParamConst.Mob_IDMSG_TYPE_reqCN)){
						mobPktHandler_CnReqAck(switchDeviceId,ipv6Packet);
					}
                    else if(idHeadType == MobParamConst.Mob_SEANET_SEADP_TYPE){
						//log.debug("[mob app]=== process : get seadp-pkt for CNx");
						if (!iblock_CN_PKTIN)	{
							return;
						}
						if((flag_pktin_flowmetadata>0) &&(pkt.metadata().isPresent())) {
	    					//log.debug("[mob app]++++++++++++++++++ pkt.metadata().get() = "+Arrays.toString(pkt.metadata().get()));
	         				byte[] f_metadata = pkt.metadata().get();
							log.debug("[mob app]++++++++++++++++++++ switchDeviceId={} pkt.metadata().get() = {}",switchDeviceId,bytesToHexString(f_metadata));
						}
						mobPktHandler_pktin_flowMetadata(switchDeviceId,packet,tableidInt);
                    }
					else
                    {
                        //log.debug("[mob app] ++++++++++++++++++ unknown seanet packet (NOT Mob pkt) ");
                        return;
                    }
	            }
	            else
	            {
	                //log.error("[mob app]++++++++++++++++++ unknown NextHeader ({})",nextHdr);
	                return;
	            }
        }
    }


/*
typedef struct mob_evt_req{
    unsigned short mob_evt_ack_type;//2B  消息类型（2B） = 0x100，表示本分组是移动事件消息,0x101表示ack
    unsigned short mob_evt_ack_len;	//2B   表示整个Payload的长度
    unsigned char ueeid[EID_LEN]; 	//20B
    unsigned char resIp[IPV6_ADDR_LEN]; //16B    UE移动后所在的解析节点IP地址
    unsigned char resLevel;				//1B     UE移动后所在的解析节点等级（取值范围1-3）
    								当resLevel==0时，表示在resIp字段直接携带了newNa，交换机不需要再去查解析，也不用携带ue_old_Ip字段
    unsigned char targetSWIp[IPV6_ADDR_LEN]; //16B  UE移动后的目标AP所在的边缘交换机IP地址
    unsigned char ue_old_Ip[IPV6_ADDR_LEN];  //16B  UE移动前使用的IPv6地址.用于区分解析给出的地址是不是尚未更新还是移动前的
}mob_evt_req;
*/
	private void mobPktHandler_MobEventMsg(DeviceId deviceId,IPv6 requestIp) {

		time_inHandler = System.nanoTime();

		UDP requestUdp = (UDP) requestIp.getPayload();

	    byte[] reqUdpPayload = requestUdp.getPayload().serialize();
		byte resLevel = reqUdpPayload[2+2+SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes];

		/*先检查reqUdpPayload字段: 类型、解析节点等级*/
		if (!((reqUdpPayload[0]== 0x01) && (reqUdpPayload[1]== 0x00) && (resLevel>=0) && (resLevel<4) )){
			log.error("[mobPktHandler_MobEventMsg] (deviceId={}) wrong msg_format",deviceId);
			return;
		}
		/*if ((reqUdpPayload.length!=73) || (reqUdpPayload.length!=57)){
			log.error("[mobPktHandler_MobEventMsg] (deviceId={}) wrong msg_length={}",deviceId,reqUdpPayload.length);
			return;
		}*/

		//构造并发送MobEventMsgAck
		byte[] ackUdpPayload = new byte[2+2+SIZE_OF_ID_Bytes];
		System.arraycopy(reqUdpPayload, 0, ackUdpPayload, 0, 2+2+SIZE_OF_ID_Bytes);
		ackUdpPayload[0] = 0x01;		//ACK-type=0x0101		
		ackUdpPayload[1] = 0x01;
		ackUdpPayload[2] = 0x00;		//len=24
		ackUdpPayload[3] = 2+2+SIZE_OF_ID_Bytes;
		sendmessage.sendUdpPacketOutMsgToTable(deviceId,MobParamConst.PktoutTableID_FIB,requestIp.getDestinationAddress(),requestIp.getSourceAddress(),MobParamConst.DstPort_MoveEventMsg,MobParamConst.SrcPort_MoveEventMsg,ackUdpPayload);

		ut10 = System.nanoTime()-time_m0_ns;

		/* 从reqUdpPayload中提取信息，构造并发送解析请求 */
		byte[] ueEid = new byte[SIZE_OF_ID_Bytes];
		byte[] resIp = new byte[SIZE_OF_NA_Bytes];
		byte[] targetSWIp = new byte[SIZE_OF_NA_Bytes];
		
		System.arraycopy(reqUdpPayload, 4, ueEid, 0, SIZE_OF_ID_Bytes);
		System.arraycopy(reqUdpPayload, 4+SIZE_OF_ID_Bytes, resIp, 0, SIZE_OF_NA_Bytes);	
		System.arraycopy(reqUdpPayload, 4+SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes+1, targetSWIp, 0, SIZE_OF_NA_Bytes);
		
		/*MobManager mobWork = MobManagerList.get(deviceId.toString(),ueEid);
		if (mobWork!=null){
			log.error("[mobPktHandler_MobEventMsg] (deviceId={}) 111 (mobWork!=null) exist ueEid={}",deviceId,bytesToHexString(ueEid));
			return;
		}*/
		MobSeaep resWork = MobSeaepList.get(deviceId.toString(),ueEid);
		if (resWork!=null){
			log.error("[mobPktHandler_MobEventMsg] (deviceId={}) 112 (MobSeaepList!=null) exist ueEid={}",deviceId,bytesToHexString(ueEid));
			return;
		}

		/* 通过resLevel检查是否直接携带了新NA（在resIp字段） */
		if  (resLevel==0){
			log.info("[mobPktHandler_MobEventMsg]  (resLevel==0) deviceId={} got newNA for ueEid={},newIP={},targetSWIp={}",deviceId,bytesToHexString(ueEid),bytesToHexString(resIp),bytesToHexString(targetSWIp));
			
			/*add entry in mobTable*/
			addEntryFor_LateBindAndListen(deviceId, MobEntry_srcEidFull0, MobEntry_EidMaskFull0, bytesToHexString(ueEid), MobEntry_EidMaskFull1, bytesToHexString(resIp), LATE_BIND_REASON_MOVEVNT); 

			ut11 = System.nanoTime();
			ut13 = ut11 -time_m0_ns;

			MobManager MobWork = new MobManager(sendmessage,deviceId,ueEid,resIp,targetSWIp,1);
			MobManagerList.add(deviceId.toString(),MobWork);

			ut14 = System.nanoTime()-ut11;

			PktRecord ri = new PktRecord(ueEid,0,ut10,ut13,time_m0_ns,System.nanoTime(),time_inHandler,ut14);  
			printRecords.add(ri);

			return;
		}

		byte[] ueOldIp = new byte[SIZE_OF_NA_Bytes];
		System.arraycopy(reqUdpPayload, 4+SIZE_OF_ID_Bytes+2*SIZE_OF_NA_Bytes+1, ueOldIp, 0, SIZE_OF_NA_Bytes);

		//ut11 = System.currentTimeMillis();
		ut11 = System.nanoTime();

		/* 加入seaep任务队列====0表示立即执行，延迟时间单位ms=================== */
		resWork=new MobSeaep(sendmessage,deviceId,ueEid,resIp,resLevel,0,targetSWIp,ueOldIp);
		MobSeaepList.add(deviceId.toString(),resWork);
		log.info("[mobPktHandler_MobEventMsg]  deviceId={} add MobSeaep-task for ueEid={},resIp={},targetSWIp={},ueOldIp={} (add time:{})",deviceId,bytesToHexString(ueEid),bytesToHexString(resIp),bytesToHexString(targetSWIp),bytesToHexString(ueOldIp),System.currentTimeMillis());

		ut13 = System.nanoTime() -time_m0_ns;
		ut14 = System.nanoTime()-ut11;
		PktRecord ri = new PktRecord(ueEid,1,ut10,ut13,time_m0_ns,System.nanoTime(),time_inHandler,ut14);  
		printRecords.add(ri);
			
		/* 发送解析请求。
		此处可以不调用，因为已经在上面的resWork启动参数里设置了0（立即执行），
		所以任务启动后，会立即查一次解析 */
		//sendmessage.createResRequestMsg(deviceId,resIp,resLevel,ueEid); 

	}		


	/*
	解析应答消息的udpPayload定义：
			type	1B	消息类别114    (0x72)
			status	1B	1:成功       0 ：失败
			Format	1B	1:格式一
			pad 	1B	是否有后续包
			request_id	4B	请求ID
			timestamp	4B	时间戳
			num 	2B	返回名字数量
			EID&NA 	36B	160bit名字+128bit网络地址
			... ... ...
			EID&NA 	36B	160bit名字+128bit网络地址
	*/
	private void mobPktHandler_ResReqAck(DeviceId deviceId,IPv6 IPackMsg) {

		time_inHandler = System.nanoTime();

		UDP	ackMsgUdp = (UDP) IPackMsg.getPayload();

	    byte[] ackUdpPayload = ackMsgUdp.getPayload().serialize();

		//log.debug("[mobPktHandler_ResReqAck] pkt={},num={}",bytesToHexString(ackUdpPayload),ackUdpPayload[13]);
		
		/*先检查ackUdpPayload字段: 消息类别114、格式一*/
		if (!((ackUdpPayload[0] == 114) && (ackUdpPayload[2]== 1))){
			log.error("[mobPktHandler_ResReqAck] (deviceId={}) msg-type wrong  type={},Format={} (should be 114 and 1)",deviceId,ackUdpPayload[0],ackUdpPayload[2]);
			return;
		}

		byte status = ackUdpPayload[1];
		byte num = ackUdpPayload[13];
		byte[] mnEid = new byte[SIZE_OF_ID_Bytes];
		byte[] mnNewIp = new byte[SIZE_OF_NA_Bytes];
		if (ackUdpPayload.length != 14+num*36){
			log.error("[mobPktHandler_ResReqAck] (deviceId={}) wrong msg_length={} (reply_num={}, msg_length should be={})",deviceId,ackUdpPayload.length,num,14+num*36);
			return;
		}

		/* if resAck status=0, 查询失败 */
		if (status==0){
			log.error("[mobPktHandler_ResReqAck] (deviceId={}) get resACK status={} fail",deviceId,status);
			/* 更新seaep任务(立即重置下次查询延迟。参数0表示立即)          
					如果不调用，则resWork会继续按自己的节奏去周期发送解析请求 				*/
			/*if (resWork!=null){
				resWork.reschedule_mob_seaep(0);
				}*/
		}
		else if(status==1){
			//log.debug("[mobPktHandler_ResReqAck] receive res_reply_NA_num={}",num);
			if (num<=0) {
				return;
			}
			System.arraycopy(ackUdpPayload, 14, mnEid, 0, SIZE_OF_ID_Bytes);
			MobSeaep resWork = MobSeaepList.get(deviceId.toString(),mnEid);
			if (resWork==null){
				log.error("[mobPktHandler_ResReqAck] (deviceId={}) can't find resWork in MobSeaepList(mnEid={}) get time:{}",deviceId,bytesToHexString(mnEid),System.currentTimeMillis());
				return;
				}
			byte[] ueOldIp = resWork.getUeOldIp();
			boolean findNewNa=false;
			for (int i=0;i<num;i++){
				/* 如何在返回的多个na中选取一个作为newIP？是任选一个都可以吗？那就选第一个！ */
				//System.arraycopy(ackUdpPayload, 14+i*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes), mnEid, 0, SIZE_OF_ID_Bytes);
				System.arraycopy(ackUdpPayload, 14+SIZE_OF_ID_Bytes+i*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes), mnNewIp, 0, SIZE_OF_NA_Bytes);	
				if(!Arrays.equals(ueOldIp,mnNewIp)){
					findNewNa = true;
					break;
				}
			}
			if (!findNewNa){
				log.error("[mobPktHandler_ResReqAck] (deviceId={}) receive res_reply_NA_num={} But can't find newNA",deviceId,num);
				return;
				}
			
			/* 通知seaep解析查询任务停止（取出targetSWIp），并加入移动任务队列（携带targetSWIp）======================= */
			byte[] targetSWIp = resWork.getTargetSWIp();
			resWork.notify_stop_resolve();
			MobManager MobWork=MobManagerList.get(deviceId.toString(),mnEid);
			/*if (MobWork != null){
				log.debug("[mobPktHandler_ResReqAck] (deviceId={}) MobManagerList already eixt for mnEid={}",deviceId,bytesToHexString(mnEid));
				return;
				}*/

			ut10 = System.nanoTime();
			
			MobWork = new MobManager(sendmessage,deviceId,mnEid,mnNewIp,targetSWIp,1);
			MobManagerList.add(deviceId.toString(),MobWork);
			/* 之后，MobWork中会自动启动cn查询和发送M2  */

			ut14 = System.nanoTime()-ut10;

			/*add entry in mobTable*/
			addEntryFor_LateBindAndListen(deviceId, MobEntry_srcEidFull0, MobEntry_EidMaskFull0, bytesToHexString(mnEid), MobEntry_EidMaskFull1, bytesToHexString(mnNewIp), LATE_BIND_REASON_RESACK); 

			ut13 = System.nanoTime() -time_m0_ns;
			PktRecord ri = new PktRecord(mnEid,2,0,ut13,time_m0_ns,System.nanoTime(),time_inHandler,ut14);  
			printRecords.add(ri);

			log.info("[mobPktHandler_ResReqAck] (deviceId={}) res_reply_NA_num={} . get mnEid={}, mnNewIp={}",deviceId,num,bytesToHexString(mnEid),bytesToHexString(mnNewIp));
			
			}
		else {
			log.error("[mobPktHandler_ResReqAck] (deviceId={}) ++++++++++++++++++ unknown ResReqAck status ({})",deviceId,status);
			}
	
		}


	/*
	M2-udp-payload定义:
		消息类型(1B)=0x40
		保留（1B）=0x1F
		消息序号（2B）
		消息代码（1B）=0x41（表示M2），0x42（表示M2_ACK）
		消息长度（1B）=Len
		消息体（共Len字节）：本报文发送交换机节点ID（20B）、移动端MN的EID（20B）+新NA（16B）、通信对端CNy的EID（20B）+当前NA（16B）
	*/
	private void mobPktHandler_M2_MsgOrAck(DeviceId deviceId,IPv6 IPMsg) {

		UDP MsgUdp = (UDP) IPMsg.getPayload();
		
		byte[] msgUdpPayload = MsgUdp.getPayload().serialize();
				
		/*先检查UdpPayload字段: 消息类别0x40、消息代码0x41/0x42*/
		if (!((msgUdpPayload[0] == 0x40) && (msgUdpPayload[1]== 0x1f))){
			log.error("[mobPktHandler_M2_MsgOrAck] (deviceId={}) wrong msg_type={}(should be 0x40)  reserved={}(should be 0x1f)",deviceId,msgUdpPayload[0],msgUdpPayload[1]);
			return;
		}
		if ((msgUdpPayload[4]!= MobParamConst.M2_MSG_TYPE_M2) && (msgUdpPayload[4] != MobParamConst.M2_MSG_TYPE_M2ACK)){
			log.error("[mobPktHandler_M2_MsgOrAck] (deviceId={}) wrong msg_code={}(should be 0x41 or 0x42))",deviceId,msgUdpPayload[4]);
			return;
		}
		
		short seqnum =	(short)((msgUdpPayload[2] << 8) & 0xff00 + msgUdpPayload[3]);
		short len = msgUdpPayload[5];
		short cnNum = (short)((len-SIZE_OF_ID_Bytes)/(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes)-1);
		int pos=6;
		byte[] creatorEid = new byte[SIZE_OF_ID_Bytes];
		System.arraycopy(msgUdpPayload, pos, creatorEid, 0, SIZE_OF_ID_Bytes);
		String str_creatorEid = new String(creatorEid);
		pos = pos + SIZE_OF_ID_Bytes;
		byte[] mnEid = new byte[SIZE_OF_ID_Bytes];
		System.arraycopy(msgUdpPayload, pos, mnEid, 0, SIZE_OF_ID_Bytes);
		pos = pos + SIZE_OF_ID_Bytes;
		byte[] mnNewIp = new byte[SIZE_OF_NA_Bytes];
		System.arraycopy(msgUdpPayload, pos, mnNewIp, 0, SIZE_OF_NA_Bytes);
		pos = pos + SIZE_OF_NA_Bytes;

		byte[] cnEid = new byte[SIZE_OF_ID_Bytes];
		byte[] cnIp = new byte[SIZE_OF_NA_Bytes];
		
		/* 处理M2-ACK */
		if (msgUdpPayload[4]== MobParamConst.M2_MSG_TYPE_M2ACK){
			/* here deal with mobPktHandler_M2_Ack */

			/* 更新mob任务状态，通知已收到M2-ack。由任务管理自己判定是否停止监测m2-ack */
			MobManager MobWork=MobManagerList.get(deviceId.toString(),mnEid);
			if (MobWork == null){
					log.error("[mobPktHandler_M2_Ack] ({}) no MobManagerList for mnEid={}",deviceId,bytesToHexString(mnEid));
					return;
				}
			MobWork.notify_received_m2_ack(seqnum);
		
			/* 检查该M2-ACK对应的原始M2是否为本节点构造.
			   如否，则删对端信息表CNy，删除mn-to-CNy对应的这些后绑定表项；
			   如是，则都不删，结束 */
			if(!str_creatorEid.equals(deviceId.toString())){
					/* 根据“mnEid--AllCn”删对端信息表CNy的一批记录	*/
					MobTask.delCNInHashMap(deviceId,mnEid);
					
					/* 根据M2-ACK负载中携带的CNy信息，逐条删除本节点上的后绑定表项mn-to-CNy */
					//if ((cnNum>0) && (cnNum<=MobParamConst.SIZE_OF_MaxCNx)){
					if (cnNum>0){
						log.info("[mobPktHandler_M2_Ack] ({}) get CNy : Num={} , mnEid={}",deviceId,cnNum,bytesToHexString(mnEid));
						for (int j=0;j<cnNum;j++){
							System.arraycopy(msgUdpPayload, pos, cnEid, 0, SIZE_OF_ID_Bytes);
							pos = pos + SIZE_OF_ID_Bytes;
							System.arraycopy(msgUdpPayload, pos, cnIp, 0, SIZE_OF_NA_Bytes);
							pos = pos + SIZE_OF_NA_Bytes;

							/* 根据mnEid_to_(cnEid和cnIp) 删除后绑定表项 */
							delEntryFor_LateBinding(deviceId, bytesToHexString(mnEid), MobEntry_EidMaskFull1, bytesToHexString(cnEid), MobEntry_EidMaskFull1, bytesToHexString(cnIp), LATE_BIND_REASON_M2); 
							log.info("[mobPktHandler_M2_Ack] ({}) del_LateBinding! mnEid={},cnEid={},cnIp={}",deviceId,bytesToHexString(mnEid),bytesToHexString(cnEid),bytesToHexString(cnIp));
						}
					}
			}
			
			return;
		}
		
		/* 处理M2 */
		/* 如果M2不是来自本节点，则:根据M2中的mnEid和mnIP，下发一条启动侦听的后绑定表项 */ 
		if(!str_creatorEid.equals(deviceId.toString())){
			log.info("[mobPktHandler_M2_Msg] ({}) recv-M2 : mnEid={}, mnNewIp={}, cnNum={}",deviceId,bytesToHexString(mnEid),bytesToHexString(mnNewIp),cnNum);
			MobManager MobWork = new MobManager(sendmessage,deviceId,mnEid,mnNewIp,mnNewIp,0);
			MobManagerList.add(deviceId.toString(),MobWork);
									
			addEntryFor_LateBindAndListen(deviceId, MobEntry_srcEidFull0, MobEntry_EidMaskFull0, bytesToHexString(mnEid), MobEntry_EidMaskFull1, bytesToHexString(mnNewIp), LATE_BIND_REASON_M2);		

			MobSeaep resWork = null;
			/* 更新（增加）CNy对端信息表 */
			//if ((cnNum>0) && (cnNum<=MobParamConst.SIZE_OF_MaxCNx)){
			if (cnNum>0){
				log.info("[mobPktHandler_M2_Msg] ({}) process-payload: add CNy: cnNum={} ,mnEid={}",deviceId,cnNum,bytesToHexString(mnEid));
				for (int i=0;i<cnNum;i++){
					System.arraycopy(msgUdpPayload, pos, cnEid, 0, SIZE_OF_ID_Bytes);
					pos = pos + SIZE_OF_ID_Bytes;
					System.arraycopy(msgUdpPayload, pos, cnIp, 0, SIZE_OF_NA_Bytes);
					pos = pos + SIZE_OF_NA_Bytes;
					
					/* 逐个将“mnEid--cnEid/cnIp”信息更新（增加）保存到对端信息表CNy */
					MobTask.addCNToHashMap(deviceId,mnEid,cnEid,cnIp);
					log.info("[mobPktHandler_M2_Msg] ({}) add CNToHashMap: cnEid={},cnIp={}",deviceId,bytesToHexString(cnEid),bytesToHexString(cnIp));

					/* 对于cnEid/cnIp，向MobSeaepList和MobManagerList检查该cnEid是否为刚从本节点离开。
					如是，则本节点上应有该cnEid带侦听的后绑定，所以这里就不用再为该cnEid下后绑定 */
					resWork = MobSeaepList.get(deviceId.toString(),cnEid);
					if (resWork==null){
						MobWork=MobManagerList.get(deviceId.toString(),cnEid);
						if (MobWork == null){
							/* 根据mnEid_to_cnEid和cnIp下发后绑定表项 */
							addEntryFor_LateBinding(deviceId, bytesToHexString(mnEid), MobEntry_EidMaskFull1, bytesToHexString(cnEid), MobEntry_EidMaskFull1, bytesToHexString(cnIp), LATE_BIND_REASON_M2); 
							log.info("[mobPktHandler_M2_Msg] ({}) add LateBinding! cnEid={},cnIp={}",deviceId,bytesToHexString(cnEid),bytesToHexString(cnIp));
						}
					}

				}
			}
		}

		/* send m2-ack */
		msgUdpPayload[4] = MobParamConst.M2_MSG_TYPE_M2ACK;
		System.arraycopy(deviceId.toString().getBytes(), 0, msgUdpPayload, 6, SIZE_OF_ID_Bytes);
		sendmessage.sendUdpPacketOutMsgToTable(deviceId,MobParamConst.PktoutTableID_FIB,IPMsg.getDestinationAddress(),IPMsg.getSourceAddress(),MobParamConst.SrcPort_M2,MobParamConst.DstPort_M2,msgUdpPayload);
		log.info("[mobPktHandler_M2_Msg] ({}) send-M2-ack : mnEid={},cnNum={}",deviceId,bytesToHexString(mnEid),cnNum);
	}


	/*处理对端信息ACK*/
	/*报文格式定义：
		ID头部：
			下一个头类型（1B） =0x02
			本首部长度（1B）
			SEANET协议属性（2B）
			源EID （20字节）
			目的EID （20字节）
		ID负载：
			MSG_TYPE （1B）	= 0xff	表示是对端CNx信息提取消息。0x01表示是M1通告
			Type（1B） =   0表示请求，1表示ACK
			Code（1B） =0	
			对端CN的实际数量（1B）= 不超过5
			FlowMetadata中的CN_list[5*36B]	
	*/
	public void mobPktHandler_CnReqAck(DeviceId deviceId,IPv6 IPackMsg) {
							
		byte[] ackPayload = IPackMsg.getPayload().serialize();
		short tlen = 48+MobParamConst.SIZE_OF_MaxCNx*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes);
		short len = (short)(ackPayload[1] & 0x0ff);
		int pos = 4+2*SIZE_OF_ID_Bytes+1;
		byte type = ackPayload[pos];
		pos++;
		byte code = ackPayload[pos];
		pos++;
		byte cnNum = ackPayload[pos];
		pos++;

		//type==1 means ACK
		if (!((len == tlen) && (type==1) && (code==0)) ){
			/* got error ack. 
			如果后续还需要继续周期查cn，则无需告诉任务队列，任务会自动按自己的策略去启动查询。
			只有需要停止cn查询时，才通知任务 */
			log.error("[mobPktHandler_CnReqAck] deviceId={} got error ack ! (len={},tlen={},type={},code={})",deviceId,len,tlen,type,code);
			return;	
		}
		if (cnNum==0){
			log.debug("[mobPktHandler_CnReqAck] deviceId={} cnNum==0 ",deviceId);
			return;	
			}

		byte[] mnEid = new byte[SIZE_OF_ID_Bytes];
		System.arraycopy(ackPayload, 4, mnEid, 0, SIZE_OF_ID_Bytes);
		
//		byte[] cnInfo = new byte[MobParamConst.SIZE_OF_MaxCNx*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes)];
//		System.arraycopy(ackPayload, pos, cnInfo, 0, MobParamConst.SIZE_OF_MaxCNx*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes));

		MobManager MobWork=MobManagerList.get(deviceId.toString(),mnEid);
		if (MobWork == null){
			log.error("[mobPktHandler_CnReqAck] deviceId={} no MobManagerList for mnEid={}",deviceId,bytesToHexString(mnEid));
			return;
			}

		if (cnNum >= MobParamConst.SIZE_OF_MaxCNx){
			log.debug("[mobPktHandler_CnReqAck] deviceId={} cnNum=={}  STOP cn_request",deviceId,cnNum);
			MobWork.notify_received_cn_ack();
			}

		int cnListSize = 0;
		ArrayList<CnNode> cnList = MobWork.getCnNodeList();
		if(cnList!=null) {
			cnListSize = cnList.size();
			}

		/* 理论上应逐个比较CN的eid和na值。if (Arrays.equals(cnEid,cnList.get(i).eid)) */
		/* 当前简化实现，仅比较CN个数。假设新的cn都加在后面，不存在从中间删去一个cn的情况   */
		int newCnNum = cnNum-cnListSize;
		log.debug("[mobPktHandler_CnReqAck] deviceId={}  find newCnNum={}  ",deviceId,newCnNum);
		if (newCnNum<=0){
			return;
		}

		/* 对于发现的每个新cn：（1）发送M1      （2）增加保存到MobWork的cnList中 （3）增加保存到对端信息表CNy        */
		byte[] mnNewIP = MobWork.getNewNa();
		byte[] cnEid = new byte[SIZE_OF_ID_Bytes];
		byte[] cnIp = new byte[SIZE_OF_NA_Bytes];	
		pos += cnListSize*(SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes);

		
		CnNode cnNodeInfo = null;
		int j=0;
		
		for (int i=0;i<newCnNum;i++){
			System.arraycopy(ackPayload, pos, cnEid, 0, SIZE_OF_ID_Bytes);
			pos = pos + SIZE_OF_ID_Bytes;
			System.arraycopy(ackPayload, pos, cnIp, 0, SIZE_OF_NA_Bytes);
			pos = pos + SIZE_OF_NA_Bytes;

			//for test
			j=0;
			while(j<cnListSize){
				cnNodeInfo = cnList.get(j);
				log.debug("[mobPktHandler_CnReqAck] deviceId={} cnList.get({}).eid={} ",deviceId,j,bytesToHexString(cnNodeInfo.getEid()));
				if (Arrays.equals(cnEid,cnNodeInfo.getEid()))	{
						log.debug("[mobPktHandler_CnReqAck] deviceId={} find CN({}) in cnList_{} ",deviceId,bytesToHexString(cnEid),j);
						break;
					}
				j++;
			}
			
			/* 发送M1 */
			createM1_Msg(deviceId,IPackMsg.getDestinationAddress(),cnIp,cnEid,mnEid,mnNewIP);
			
			/* 将cnEid增加保存到MobWork的cnList中，用于后续排查pktin收到的cn是否真的是新的 */
			CnNode addNode = new CnNode(cnEid,cnIp);
			MobWork.addCnNode(addNode);

			/* 根据“cnEid--mnEid/mnNewIP”增加保存到对端信息表CNy */
			MobTask.addCNToHashMap(deviceId,cnEid,mnEid, mnNewIP);

			if (MobParamConst.Employ_M1_ACK){
				/* 设置该cnEID对应的M1sent情况 */
				MobTask.addM1SentToHashMap(deviceId,mnEid,cnEid,cnIp);
				
			}
		}
	}


	public void mobPktHandler_M1_ACK(DeviceId deviceId,Ethernet Msg,byte[] cnEid,byte[] mnEid,byte[] creatorEid,int pktoutTableId) {
		IPv6 IPMsg = (IPv6) Msg.getPayload();

		/* 检查目的IP是否为本节点IP。如否，则不做改变，直接转发Msg */
		byte[] dstIp = IPMsg.getDestinationAddress();
		boolean find = checkDeviceInterfaceAddress(deviceId,bytesToHexString(dstIp));
		if(!find){
			sendmessage.sendToFE(deviceId,pktoutTableId,ByteBuffer.wrap(Msg.serialize()));
			//log.debug("[mobPktHandler_M1_ACK] ({}) NOT for this node.  Just fwd it ",deviceId);
			return;
		}

		//log.debug("[mobPktHandler_M1_ACK] for this node.   deviceId={}",deviceId);
			
		/* 对于发给本节点的M1-ACK，需要检查原始M1是否为本节点构造。
		   如是，则不用再处理，结束（因为本节点是该M1的源交换机，不删除表项） 
		   否则，删除对应的一条后绑定表项，且删除CNy记录、m1SentHash记录      	*/
		String ss = new String(creatorEid);
		if(ss.equals(deviceId.toString())){
			log.info("[mobPktHandler_M1_ACK] this node(deviceId={}) is the M1_creatorEid ={} , Don't delete the EntryInMobTable(mnEid={})!",deviceId,ss,bytesToHexString(mnEid));
			return;
		}

		/*delete entry in mobTable*/
		delEntryFor_LateBinding(deviceId, bytesToHexString(cnEid), MobEntry_EidMaskFull1,bytesToHexString(mnEid), MobEntry_EidMaskFull1, MobEntry_initFlowMeta, LATE_BIND_REASON_M1); 
		log.info("[mobPktHandler_M1_ACK] deleteEntry_LateBinding for deviceId={} cnEid={} mnEid={}",deviceId,bytesToHexString(cnEid),bytesToHexString(mnEid));
		
		/* 根据"cnEID--mnEid+newIP" 删除一条对端信息表CNy记录 */
		MobTask.delCNInHashMap(deviceId,cnEid,mnEid);

		/* 检查该mnEid对应的已发送M1是否都已收到ACK。 */
		/* return:  -1：失败；   0：正常删除，1：该mnEid对应的cnEid已被全部删完 */
		int M1Status = MobTask.delM1SentInHashMap(deviceId,mnEid,cnEid);
		//log.debug("[mobPktHandler_M1_ACK] (deviceId={}) delM1SentInHashMap  return M1Status={} ",deviceId,M1Status);
		if (M1Status==-1){
			log.error("[mobPktHandler_M1_ACK] delM1SentInHashMap error! (deviceId={}) mnEid={}",deviceId,bytesToHexString(mnEid));
			return;
		}
		
	}



	/*
		ID头部：
			下一个头类型（1B） =0x02   表示需要沿路SEANet交换机节点处理这个报文
			本首部长度（1B）
			SEANET协议属性（2B）
			源EID （20字节）
			目的EID （20字节）
		ID负载：
			MSG_TYPE （1B）	= 0x01表示是M1通告。0xff表示是对端CNx信息提取消息。
			Type（1B） =   0表示M1，1表示M1-ACK
			Code（1B） =0	
			保留（1B）
			对端CN的EID（20字节）
			移动端MN的EID（20字节）
			移动端MN的新NA（16字节）
			M1构造节点ID（20字节）
	*/
	public void mobPktHandler_M1_Msg(DeviceId deviceId,Ethernet Msg,int pktinTableId) {
		IPv6 IPMsg = (IPv6) Msg.getPayload();
		byte[] m1AckDstIP = IPMsg.getSourceAddress();
		byte[] m1AckPayload = IPMsg.getPayload().serialize();
		byte[] msgPayload = IPMsg.getPayload().serialize();
		short tlen = 48+3*SIZE_OF_ID_Bytes+SIZE_OF_NA_Bytes;
		short len = msgPayload[1];
		if (!(len == tlen) ){
			/*  got error ack.  */
			log.error("[mobPktHandler_M1_Msg]+++++ (deviceId={}) get M1 packet-len error! ",deviceId);
			return;	
		}
		int pktoutTableId = MobParamConst.PktoutTableID_FIB + pktinTableId- MobParamConst.MobTableID_for_Ipv6;
		//log.debug("[mobPktHandler_M1_Msg] ({}) get m1-msg FROM tableid={}. will pktout_to_tableid={} ",deviceId,pktinTableId,pktoutTableId);
		
		int pos = 4+2*SIZE_OF_ID_Bytes+1;
		byte type = msgPayload[pos];
		pos = pos+3;
		byte[] cnEid = new byte[SIZE_OF_ID_Bytes];
		System.arraycopy(msgPayload, pos, cnEid, 0, SIZE_OF_ID_Bytes);
		pos = pos+SIZE_OF_ID_Bytes;
		byte[] mnEid = new byte[SIZE_OF_ID_Bytes];
		System.arraycopy(msgPayload, pos, mnEid, 0, SIZE_OF_ID_Bytes);
		pos = pos+SIZE_OF_ID_Bytes;
		byte[] mnNewIP = new byte[SIZE_OF_NA_Bytes];
		System.arraycopy(msgPayload, pos, mnNewIP, 0, SIZE_OF_NA_Bytes);
		pos = pos+SIZE_OF_NA_Bytes;
		byte[] creatorEid = new byte[SIZE_OF_ID_Bytes];
		System.arraycopy(msgPayload, pos, creatorEid, 0, SIZE_OF_ID_Bytes);

		//type==1 means M1-ACK
		if(type==1){
			if (MobParamConst.Employ_M1_ACK){
				//log.debug("[mobPktHandler_M1_Msg] ({}) get m1-ack ",deviceId);
				mobPktHandler_M1_ACK(deviceId,Msg,cnEid,mnEid,creatorEid,pktoutTableId);
			}
			return;
		}

		//type==0 means M1; 
		if(type!=0){
			log.error("[mobPktHandler_M1_Msg] (deviceId={}) ++++++ unknown IDP type={} ! ",deviceId,type);
			return;
		}

		/*add entry in mobTable*/
		addEntryFor_LateBinding(deviceId, bytesToHexString(cnEid), MobEntry_EidMaskFull1, bytesToHexString(mnEid), MobEntry_EidMaskFull1, bytesToHexString(mnNewIP), LATE_BIND_REASON_M1); 
		log.info("[mobPktHandler_M1_Msg] ({}) get M1  (mnEid={},cnEid={}) and addEntryFor_LateBinding...",deviceId,bytesToHexString(mnEid),bytesToHexString(cnEid));		

		/* 根据“cnEid--mnEid/mnNewIP”增加（或更新）一条对端信息表CNy */
		MobTask.addCNToHashMap(deviceId,cnEid,mnEid,mnNewIP);

		if (! MobParamConst.Employ_M1_ACK){
			/* 不作改动，直接转发M1 */
			sendmessage.sendToFE(deviceId,pktoutTableId,ByteBuffer.wrap(Msg.serialize()));
		}
		else{
			/* 修改srcIP为本节点，之后转发M1        */
			byte[] dstIp = IPMsg.getDestinationAddress();
			byte[] nativeIP = new byte[SIZE_OF_NA_Bytes];
			boolean find = sendmessage.GetDeviceInterfaceAddress(deviceId,nativeIP);
			if (find){
				IPMsg.setSourceAddress(nativeIP);
				Msg.setPayload(IPMsg);
				sendmessage.sendToFE(deviceId,pktoutTableId,ByteBuffer.wrap(Msg.serialize()));
				
				/* 记录该mnEid对应的cnEid的M1已发送.  函数api中的srceid是key */
				/*该M1hashMap表是用来存已发送的M1信息（mnEid、cnEid），以mnEid作为key。 
					在发送M1时增加，在收到M1-ACK时删除。当删除后mnEid对应的记录信息为空时，应删除表项mnEid*/
				MobTask.addM1SentToHashMap(deviceId,mnEid,cnEid,dstIp);
				log.info("[mobPktHandler_M1_Msg] ({}) fwd M1 with new srcIP={} ! ",deviceId,bytesToHexString(nativeIP));	
			}
			else{
				log.error("[mobPktHandler_M1_Msg]+++++++++ (deviceId={}) can not find interface ip ! ",deviceId);
				return;
			}
			
			/* create M1_Ack , then send */
			pos=4+2*SIZE_OF_ID_Bytes+1;
			m1AckPayload[pos] = 1;		//set Type=1,M1-ack
			m1AckPayload[pos+1] = (byte)Mob_IDMSG_M1_Code_Native;	//set code=0, native; code=1,fwd
			sendmessage.sendIdpPacketOutMsgToTable(deviceId,MobParamConst.PktoutTableID_FIB,nativeIP,m1AckDstIP,m1AckPayload);
			log.info("[mobPktHandler_M1_Msg] ({}) create and send M1_Ack srcIP={} dstIP={} ",deviceId,bytesToHexString(nativeIP),bytesToHexString(m1AckDstIP));	
		}

	}

/*ID头部：
			下一个头类型（1B） =0x02   表示需要沿路SEANet交换机节点处理这个报文
			本首部长度（1B）
			SEANET协议属性（2B）
			源EID （20字节）
			目的EID （20字节）
*/
/*flowMetadata数据字段定义如下：
  MN的新NA（16B）	
  Tag     （1B）	
  保留字段（1B）	
  允许最大CNx数量（1B）=N
  当前CNx数量    	 （1B）<=N	
  CN_List [N][36B]  其中，36B = 20B的EID+16B的IP
*/
	public void mobPktHandler_pktin_flowMetadata(DeviceId deviceId,Ethernet Msg,int pktinTableId) {

		//先将收到的来自pktin的seadp包，再发回fe中table2的下一张表进行转发
		if ((pktinTableId == MobTableID_for_Ipv6) || (pktinTableId == MobTableID_for_Vlan) || (pktinTableId == MobTableID_for_Qinq) ){
			sendmessage.sendToFE(deviceId,pktinTableId+MobParamConst.MobTableID_for_Ipv6_Next-MobParamConst.MobTableID_for_Ipv6,ByteBuffer.wrap(Msg.serialize()));
			//log.debug("[pktin_flowMetadata] ({}) pktout the seadp pkt to tableid={} ",deviceId,pktinTableId+MobParamConst.MobTableID_for_Ipv6_Next-MobParamConst.MobTableID_for_Ipv6);
			usetime_dataPktout = System.nanoTime()-time_m0_ns;
		}

		//从pkt的ID头部获取 cnEID、mnEID信息
		IPv6 IPMsg = (IPv6) Msg.getPayload();
		byte[] cnIp = IPMsg.getSourceAddress();	
		byte[] msgPayload = IPMsg.getPayload().serialize();
		int pos = 4;
		byte[] cnEid = new byte[SIZE_OF_ID_Bytes];
		System.arraycopy(msgPayload, pos, cnEid, 0, SIZE_OF_ID_Bytes);
		pos = pos+SIZE_OF_ID_Bytes;
		byte[] mnEid = new byte[SIZE_OF_ID_Bytes];
		System.arraycopy(msgPayload, pos, mnEid, 0, SIZE_OF_ID_Bytes);

		//从MobManagerList获取mnEID对应的newNA信息
		MobManager MobWork=MobManagerList.get(deviceId.toString(),mnEid);
		if (MobWork == null){
			log.error("[mobPktHandler_pktin_flowMetadata] (deviceId={}) no MobManagerList for mnEid={}",deviceId,bytesToHexString(mnEid));
			return;
			}
		byte[] mnNewIP = MobWork.getNewNa();

		/* 对于发现的新cn：（1）发送M1 	  	（2）增加保存到对端信息表CNy 	   */
		/* （1）发送M1 */
		byte[] nativeIP = new byte[SIZE_OF_NA_Bytes];
		boolean find = sendmessage.GetDeviceInterfaceAddress(deviceId,nativeIP);
		if (!find){
			log.error("[mobPktHandler_pktin_flowMetadata] (deviceId={}) can not find Native interface ip ! ",deviceId);
			return;
		}
		createM1_Msg(deviceId,nativeIP,cnIp,cnEid,mnEid,mnNewIP);
		log.info("[mobPktHandler_pktin_flowMetadata] (deviceId={}) createM1_Msg for mnEid={} cnEid={}",deviceId,bytesToHexString(mnEid),bytesToHexString(cnEid));

		/* （2）根据“cnEid--mnEid/mnNewIP”增加保存到对端信息表CNy */
		MobTask.addCNToHashMap(deviceId,cnEid,mnEid, mnNewIP);

		/* （3）记录该mnEid、cnEID对应的M1发送情况，到M1hashMap表 */
		/*该M1hashMap表是用来存已发送的M1信息（mnEid、cnEid），以mnEid作为key。 
		在发送M1时增加，在收到M1-ACK时删除。当删除后mnEid对应的记录信息为空时，应删除表项mnEid*/
		if (MobParamConst.Employ_M1_ACK){
			MobTask.addM1SentToHashMap(deviceId,mnEid,cnEid,cnIp);
		}

	}

    
	}

	
	private class PktRecord {
		public byte[] eid;
		public int rtype;//0:movEvent(newNA)-to-flowMod; 1:movEvent-to-resReq;  2:resAck-to-flowMod
		public long usetime1;
		public long usetime2;
		//public long usetime3;
		public long pktin_timestamp;
		public long end_timestamp;
		public long inHandlerTS;//timestamp
		public long addMobSeaepUT;//useTime
	
		public PktRecord(byte[] eid,int typ,long ut1,long ut2,long pktinTS,long endTS,long inHandlerTS,long addMobSeaepUT){
			this.eid = new byte[eid.length];
			System.arraycopy(eid,0,this.eid,0,eid.length);
			this.rtype = typ;
			this.usetime1 = ut1;
			this.usetime2 = ut2;
			this.pktin_timestamp = pktinTS;
			this.end_timestamp = endTS;
			this.inHandlerTS = inHandlerTS;
			this.addMobSeaepUT = addMobSeaepUT;
		}
	}

	private class mBlockIdCache {
		public String deviceID;
		public FlowRule BlockID_latebind_2,BlockID_latebind_12,BlockID_latebind_22;
	
		public mBlockIdCache(DeviceId deviceId,FlowRule b2,FlowRule b12,FlowRule b22){
			this.deviceID = new String(deviceId.toString());
			this.BlockID_latebind_2 = b2;
			this.BlockID_latebind_12 = b12;
			this.BlockID_latebind_22 = b22;
		}
	}

	public FlowRule getBlockIdCache(DeviceId deviceId,int tableId){
	    mBlockIdCache blkIdCache = null;
	    for(int i=0;i<BlockIdCache.size();i++){
	        blkIdCache = BlockIdCache.get(i);
	        if(blkIdCache.deviceID.equals(deviceId.toString())){

				if(tableId==MobTableID_for_Vlan){
					return blkIdCache.BlockID_latebind_12;
				}else if(tableId==MobTableID_for_Qinq){
					return blkIdCache.BlockID_latebind_22;
				}
				else{
					return blkIdCache.BlockID_latebind_2;
				}
	        }
	    }
		//log.error("[mob app] getBlockIdCache error! ",deviceId,tableId);
	    return (FlowRule)(null);
	}

	public void addBlockIdCache(DeviceId deviceId,FlowRule b2,FlowRule b12,FlowRule b22){
		FlowRule find = getBlockIdCache(deviceId,0);
		if (find == null){
			mBlockIdCache rc = new mBlockIdCache(deviceId,b2,b12,b22);  
			BlockIdCache.add(rc);
		}
		
	}

	
}       
