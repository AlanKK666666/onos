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
package nnnmc.seanet.multicast3;

import nnnmc.seanet.multicast3.packet.MFTInfo;
import nnnmc.seanet.multicast3.MFT;
import nnnmc.seanet.multicast3.MST;
import nnnmc.seanet.multicast3.SEAEPMessage;
import nnnmc.seanet.multicast3.HexUtil;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.seaepGlobalNA;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SEAEP_GLOBAL_NA_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.seaepGlobalPort;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SEAEP_GLOBAL_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.seaepLevel1NA;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SEAEP_LEVEL1_NA_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.seaepLevel1Port;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SEAEP_LEVEL1_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.seaepLevel2NA;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SEAEP_LEVEL2_NA_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.seaepLevel2Port;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SEAEP_LEVEL2_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.seaepLevel3NA;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SEAEP_LEVEL3_NA_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.seaepLevel3Port;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SEAEP_LEVEL3_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.startCheckDueTimer;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.START_CHECKDUETIMER_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.checkDueInterval;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.CHECK_DUEINTERVAL_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.checkJoinHeartBeat;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.CHECK_JOINHEARTBEAT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.joinDueTime;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.JOIN_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.checkSourceHeartBeat ;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.CHECK_SOURCEHEARTBEAT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.sourceDueTime;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.SOURCE_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.checkGraft;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.CHECK_GRAFT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.graftDueTime;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.GRAFT_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.checkGraftAck;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.CHECK_GRAFTACK_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.graftAckDueTime;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.GRAFTACK_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.startPrintTimer;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.START_PRINTIMER_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.printInterval;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.PRINT_INTERVAL_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.checkPeerJoinHeartBeat;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.CHECK_PEERJOINHEARTBEAT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.peerjoinDueTime;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.PEER_JOIN_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.checkPeerGraft;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.CHECK_PEERGRAFT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.peergraftDueTime;
import static nnnmc.seanet.multicast3.OsgiPropertyConstants.PEERGRAFT_DUE_DEFAULT_VALUE;

import org.apache.karaf.shell.api.action.lifecycle.Service;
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

import org.onlab.packet.IpAddress.Version;
import org.onlab.util.Tools;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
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

import javax.tools.Tool;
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
			seaepGlobalNA + ":String=" + SEAEP_GLOBAL_NA_DEFAULT_VALUE,
			seaepGlobalPort + ":Integer=" + SEAEP_GLOBAL_PORT_DEFAULT_VALUE,
			seaepLevel1NA + ":String=" + SEAEP_LEVEL1_NA_DEFAULT_VALUE,
			seaepLevel1Port + ":Integer=" + SEAEP_LEVEL1_PORT_DEFAULT_VALUE,
			seaepLevel2NA + ":String=" + SEAEP_LEVEL2_NA_DEFAULT_VALUE,
			seaepLevel2Port + ":Integer=" + SEAEP_LEVEL2_PORT_DEFAULT_VALUE,
			seaepLevel3NA + ":String=" + SEAEP_LEVEL3_NA_DEFAULT_VALUE,
			seaepLevel3Port + ":Integer=" + SEAEP_LEVEL3_PORT_DEFAULT_VALUE,
			startCheckDueTimer + ":Boolean=" + START_CHECKDUETIMER_DEFAULT_VALUE,
			checkDueInterval + ":Long=" + CHECK_DUEINTERVAL_DEFAULT_VALUE,
			checkJoinHeartBeat + ":Boolean=" + CHECK_JOINHEARTBEAT_DEFAULT_VALUE,
			joinDueTime + ":Long=" + JOIN_DUE_DEFAULT_VALUE,
			checkSourceHeartBeat + ":Boolean=" + CHECK_SOURCEHEARTBEAT_DEFAULT_VALUE,
			sourceDueTime + ":Long=" + SOURCE_DUE_DEFAULT_VALUE,
			checkPeerJoinHeartBeat + ":Boolean=" + CHECK_PEERJOINHEARTBEAT_DEFAULT_VALUE,
			peerjoinDueTime + ":Long=" + PEER_JOIN_DUE_DEFAULT_VALUE,
			checkGraft + ":Boolean=" + CHECK_GRAFT_DEFAULT_VALUE,
			graftDueTime + ":Long=" + GRAFT_DUE_DEFAULT_VALUE,
			checkGraftAck + ":Boolean=" + CHECK_GRAFTACK_DEFAULT_VALUE,
			graftAckDueTime + ":Long=" + GRAFTACK_DUE_DEFAULT_VALUE,
			checkPeerGraft + ":Boolean=" + CHECK_PEERGRAFT_DEFAULT_VALUE,
			peergraftDueTime + ":Long=" +PEERGRAFT_DUE_DEFAULT_VALUE,
			startPrintTimer + ":Boolean=" + START_PRINTIMER_DEFAULT_VALUE,
			printInterval + ":Long=" + PRINT_INTERVAL_DEFAULT_VALUE			
})
public class Multicast3 {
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
	private static final String MULTICAST_VERSION = "4.0";

	private static final int ETHTableID = 0;
	private static final int SeacastTableID_for_Ipv6 = 20;
	private static final int SeacacheTableID_for_Ipv6 = 30;

	private static final OFTableType SeacastTableType = OFTableType.OF_EM_TABLE;

	private static final int forwardTableId_for_Ipv6 = 60;
	private static final int forwardTableId_for_Ipv4 = 61;

	private static final int UDPTableID = 11;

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
	private String appServTable_ipNextHeader = "11";        /* UDP only */
	private String appServTable_ipNextHeaderMask = "FF";

	private String IDP_header = "01";
	private String IDP_headerMask = "FF";

	private static final String EMPTYEID160 = "0000000000000000000000000000000000000000";
	private static final String EIDEMPTYMASK160 = "0000000000000000000000000000000000000000";
	private static final String EIDMASK160 = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
	private static final String DSTIPMASK = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
	private static final String EMPTYIPMASK = "00000000000000000000000000000000";

	//l2
	private static final short ether_hdr_len = 6 + 6 + 2;

	//vlan
	private static final short vlan_len = 2 + 2;

	//ipv6
	private static final short ipv6_len = 16 * 8;
	private static final short ipv6srcip_offset_inseacasttable = 8 * 8;
	private static final short ipv6dstip_offset_inseacasttable = 8 * 8 + ipv6_len;

	private static final short eidnxthdr_offset = 40 * 8;
	private static final short eidnxthdr_len = 1 * 8;
	private static final short eidnxthdr_seacast = 0x1;
	private static final short eid_len160 = 20 * 8;
	private static final short srceid_offset = 464;
	private static final short dsteid_offset = eidnxthdr_offset + 4 * 8 + eid_len160;

	private static final short seadptype_offset = dsteid_offset + eid_len160;
	private static final short seadptype_len = 8;
	private static final short seacasttype_offset = seadptype_offset + seadptype_len;
	private static final short seacasttype_len = 4;
	private static final String seadpTypeMask = "FF";

	private static final String SEADPTYPE_SEACASTDATA = "60";

	//udp port
	private static final short udp_dst_port_offset = 2 * 8;
	private static final short udp_dst_port_len = 2 * 8;

	//static seacast data entries
	private static int addstaticseacastdataentries = 0;
	private static int staticseacastdataeidbegin = 1;
	private static int staticseacastdataeidnum = 1;

	//usedeviceip
	private static boolean ifusedeviceip = true;

	//seacast protocol
	private static byte IPPROTO_UDP = (byte) 0x11;
	private static byte IPPROTO_EID = (byte) 0x99;
	private static byte EIDPROTO_SEADP = (byte) 0x01;
	/*
	uint8_t next_hdr;
	uint8_t hdr_len;
	uint16_t attr;
	struct eid_addr src_eid;
	struct eid_addr dst_eid;
	*/
	private static short EID_HEADER_LEN = 1 + 1 + 2 + 20 + 20;
	private static short IPV6_HEADER_LEN = 40;
	private static short UDP_HEADER_LEN = 8;
	/*
	  uint8_t type : 4, pflag : 4;
	#elif __BYTE_ORDER == __LITTLE_ENDIAN
	  uint8_t pflag : 4, type : 4;
	#endif
	  uint8_t reserved;
	  uint16_t cksum;
	  */
	//private static short SEACAST_LEN = 1+1+1+2;
	private static short SEACAST_LEN = 1 + 1 + 2 + 16;

	private Map<FlowRule, Set<MFT>> seacastdataentrytobesentmap = new ConcurrentHashMap<>();//seacastdata iblock,mftinfo
	private Map<FlowRule, Integer> seacastdataentrytobesenttableidmap = new ConcurrentHashMap<>();//seacastdata iblock,tableid
	private Map<MFT, String> graftSentmap = new ConcurrentHashMap<>();//graftSent,to wait graft ack
	private FlowRuleCache seacastdataiblockSentCache = new FlowRuleCache();
	private FlowRuleCache seacastdataiblockInstalledCache = new FlowRuleCache();

	private FlowRuleCache instructionBlockSentCache = new FlowRuleCache();
	private FlowRuleCache instructionBlockInstalledCache = new FlowRuleCache();

	private FlowRuleCache flowEntrySentCache = new FlowRuleCache();

	private FlowRuleCache tableSentCache = new FlowRuleCache();
	private FlowRuleCache tableInstalledCache = new FlowRuleCache();

	private FlowRuleCache dropInstuctionCache = new FlowRuleCache();

	//deviceid,deviceip
	private Map<DeviceId, String> deviceipmap = new ConcurrentHashMap<DeviceId, String>();
	private Map<DeviceId, Set<String>> deviceiplistmap = new ConcurrentHashMap<DeviceId, Set<String>>();
	private final boolean ifstaticdeviceipmap = true;
	private final boolean iflingang = false;
	private final boolean ifstaticpeerdevice = true;
	private final Set<String> deviceipList = new HashSet<String>();
	private final Set<String> BN_RN_List = new HashSet<String>();
	private final Set<String> DN_RN_List = new HashSet<String>();

	private Map<String, Short> nxtipvlanmap = new ConcurrentHashMap<String, Short>();
	private Map<String, MacAddress> nxtipmacmap = new ConcurrentHashMap<String, MacAddress>();
	private Map<String, Long> nxtipportmap = new ConcurrentHashMap<String, Long>();

	private boolean ifusenxtipmap = false;

	/**********MST***********/
	private Map<String, MST> eidmstmap = new ConcurrentHashMap<String, MST>();

	/**********MFT***********/
	private Map<String, Set<MFT>> eidmftmap = new ConcurrentHashMap<String, Set<MFT>>();//<eid,map<deviceid,MFT>>
	private Map<DeviceId, Set<MFT>> deviceidmftmap = new ConcurrentHashMap<DeviceId, Set<MFT>>();//<eid,map<deviceid,MFT>>
	//private Map<String, Map<DeviceId,MFT>> mftmap = new HashMap<String, Map<DeviceId,MFT>>();//<eid,map<deviceid,MFT>>

	//CheckDueTimeTask,check mft and mst
	protected boolean startCheckDueTimer = START_CHECKDUETIMER_DEFAULT_VALUE;
	protected long checkDueInterval = CHECK_DUEINTERVAL_DEFAULT_VALUE;//5*60s
	protected boolean checkJoinHeartBeat = CHECK_JOINHEARTBEAT_DEFAULT_VALUE;
	protected long joinDueTime = JOIN_DUE_DEFAULT_VALUE;//210ms
	protected boolean checkPeerJoinHeartBeat = CHECK_PEERJOINHEARTBEAT_DEFAULT_VALUE;
	protected long peerjoinDueTime = PEER_JOIN_DUE_DEFAULT_VALUE;
	protected boolean checkSourceHeartBeat = CHECK_SOURCEHEARTBEAT_DEFAULT_VALUE;
	protected long sourceDueTime = SOURCE_DUE_DEFAULT_VALUE;//210ms
	protected boolean checkGraft = CHECK_GRAFT_DEFAULT_VALUE;
	protected long graftDueTime = GRAFT_DUE_DEFAULT_VALUE;//210ms
	protected boolean checkPeerGraft = CHECK_PEERGRAFT_DEFAULT_VALUE;
	protected long peergraftDueTime = PEERGRAFT_DUE_DEFAULT_VALUE;
	protected boolean checkGraftAck = CHECK_GRAFTACK_DEFAULT_VALUE;
	protected long graftAckDueTime = GRAFTACK_DUE_DEFAULT_VALUE;//210ms
	protected long stopSendGraftTime = 5 * 60 * 1000;
	//300s
	//private static Timer checkDueTimer = null;
	private static CheckDueTimeTask checkDueTimer = null;
	private static ScheduledFuture checkDuescheduledfuture = null;

	//PrintEntriesTimeTask
	protected boolean startPrintTimer = START_PRINTIMER_DEFAULT_VALUE;
	protected long printInterval = PRINT_INTERVAL_DEFAULT_VALUE;//5*60s
	//private static Timer printEntriesTimer = null;
	private static PrintEntriesTimeTask printEntriesTimer = null;
	private static ScheduledFuture printscheduledfuture = null;

	//SEAEP
	//use CID
	private static boolean SEAEP_useCID = true;
	private static byte[] SEAEP_EMPTYCID = new byte[SEAEPMessage.CID_LEN];

	private enum seaep_type {
		SEAEP_TYPE_NONE,
		SEAEP_TYPE_REG,
		SEAEP_TYPE_RES,
		SEAEP_TYPE_UNR,
		SEAEP_TYPE_BREG,
		SEAEP_TYPE_BUNR,
		SEAEP_TYPE_RES_TGT
	}

	private enum seaep_level {
		SEAEP_GLOBAL((byte) 0), SEAEP_LEVEL_1((byte) 1), SEAEP_LEVEL_2((byte) 2), SEAEP_LEVEL_3((byte) 3);

		private final byte value;

		private seaep_level(byte value) {
			this.value = value;
		}

		public byte getLevel() {
			return value;
		}

		public seaep_level valueOf(byte value) {
			switch (value) {
				case 0:
					return seaep_level.SEAEP_GLOBAL;
				case 1:
					return seaep_level.SEAEP_LEVEL_1;
				case 2:
					return seaep_level.SEAEP_LEVEL_2;
				case 3:
					return seaep_level.SEAEP_LEVEL_3;
				default:
					return seaep_level.SEAEP_GLOBAL;
			}
		}
	}

	private static byte SEAEP_LEVEL_BEGIN = seaep_level.SEAEP_LEVEL_1.getLevel();
	private static byte SEAEP_LEVEL_END = seaep_level.SEAEP_LEVEL_1.getLevel();
	private static byte SEAEP_TTL = 1;
	private static byte SEAEP_MOVEFLAG = 0;
	private static int SEAEP_SRCPORT = 44445;
	private static String SEAEP_SRCPORT_STR = "AD9D";
	private static byte RN_ABILITY_REGISTER = 0x03;
	private static byte RN_REGISTER = 0x02;
	private static byte LN_REGISTER = 0x03;
	private static byte MCASTNODE_ATTRIBUTE_KEY = 0x03;
	private static byte RNLN_SEAEP_TLV_VALUE_LEN = (byte) 0;
	private static byte RNABILITY_SEAEP_TLV_VALUE_LEN = (byte) 1;
	private Map<String, nnnmc.seanet.multicast3.SEAEPRegisterTLV> registerwaitingmap = new ConcurrentHashMap<String, nnnmc.seanet.multicast3.SEAEPRegisterTLV>();
	private Map<String, nnnmc.seanet.multicast3.SEAEPUnRegisterTLV> unregisterwaitingmap = new ConcurrentHashMap<String, nnnmc.seanet.multicast3.SEAEPUnRegisterTLV>();
	private static long SEAEP_REGISTER_TIMEOUT = 5;//ms
	//0=[2400:dd01:1037:3:192:167:3:9]:10090
	//1=[2400:dd01:1037:3:192:168:3:204]:10061
	//2=[2400:dd01:1037:3:192:168:3:204]:10061
	//3=[2400:dd01:1037:3:192:168:3:204]:10061

	//Global
	protected String seaepGlobalNA = SEAEP_GLOBAL_NA_DEFAULT_VALUE;
	protected int seaepGlobalPort = SEAEP_GLOBAL_PORT_DEFAULT_VALUE;
	//Level 1
	protected String seaepLevel1NA = SEAEP_LEVEL1_NA_DEFAULT_VALUE;
	protected int seaepLevel1Port = SEAEP_LEVEL1_PORT_DEFAULT_VALUE;
	//Level 2
	protected String seaepLevel2NA = SEAEP_LEVEL2_NA_DEFAULT_VALUE;
	protected int seaepLevel2Port = SEAEP_LEVEL2_PORT_DEFAULT_VALUE;
	//Level 3
	protected String seaepLevel3NA = SEAEP_LEVEL3_NA_DEFAULT_VALUE;
	protected int seaepLevel3Port = SEAEP_LEVEL3_PORT_DEFAULT_VALUE;

	//if send seaep message
	private static boolean ifsendseaepmsg = true;

	//seasw info collection
	private static int SEASWINFO_COLLECTION_PORT = 0xAD9E;
	private static String SEASWINFO_COLLECTION_STR = "AD9E";
	private static String SEASWINFO_ADVERTISE_IP = "ff02:0000:0000:0000:0000:0000:0000:000D";
	private static String SEASWINFO_ADVERTISE_IP_ENTRY = "ff02000000000000000000000000000D";

	public interface SEASWINFO_COLLECTION_Message {
		int NA_LEN = 16;
		int EID_LEN = 20;

		int TYPE_LEN = 1;//request or response
		int MSGTYPE_LEN = 1;
		int SEASWNUM_LEN = 2;
		int SEASWIP_LEN = 16;
		int ENTRYNUM_LEN = 4;

		int REQUEST_TYPE = 0x40;
		int RESPONSE_TYPE = 0x41;
		int REPORT_NEIGHBOR_TYPE = 0x42;

		int REQUEST_ENTRYNUM_TYPE = 0x01;//组播表项大小
		int REQUEST_FLOW_TYPE = 0x02;//每个端口当前负载
		int REQUEST_HOPS_TYPE = 0x03;//链路状态信息跳数
		int REQUEST_TREE_TYPE = 0x04;//组播树结构化信息
		int REPORT_NEIGHBOR_INFO_TYPE = 0x05;//邻居节点通告信息
	}

	//test the peak of multicast packet pre 60s
	private Long lastrecordtime = 0L;
	private int packetnum = 0;
	private int registerpacketnum = 0;
	private int deregisterpacketnum = 0;
	private int joinpacketnum = 0;
	private int graftpacketnum = 0;
	private int graftackpacketnum = 0;
	private int peer_joinpacketnum = 0;
	private int peer_graftpacketnum = 0;
	private int packetoutnum = 0;
	private int seaepnum = 0;

	private interface Command {
		int ADD = 1;//set flowmetadata by mftinfo
		int REMOVE = 2;//remove flow entry
		int RESET = 3;//set flowmetadata to 0
		int INIT = 4;//not set flowmetadata
	}

	//对于设备标识为DeviceId的某设备，用函数getProcessStatusByDeviceId判断fibApp是否下发过表项，下发过则调用alreadyProcessedSetAdd函数将其记录在processedDeviceIdSet中；
	//当设备下线后，调用setDefaultStatusByDeviceId函数，将该设备的DeviceId从processedDeviceIdSet中移出。以此来避免重复下发表项
	private CopyOnWriteArraySet<DeviceId> processedDeviceIdSet = new CopyOnWriteArraySet<DeviceId>();

	private synchronized void alreadyProcessedSetAdd(DeviceId deviceId) {
		processedDeviceIdSet.add(deviceId);
	}

	private synchronized void setDefaultStatusByDeviceId(DeviceId deviceId) {
		if (!processedDeviceIdSet.isEmpty() && processedDeviceIdSet.contains(deviceId)) {
			processedDeviceIdSet.remove(deviceId);
		}
	}

	private synchronized boolean getProcessStatusByDeviceId(DeviceId deviceId) {
		boolean processed = false;
		if (!processedDeviceIdSet.isEmpty() && processedDeviceIdSet.contains(deviceId)) {
			processed = true;
		}

		return processed;
	}

	private void readComponentConfiguration(ComponentContext context) {
		Dictionary<?, ?> properties = context.getProperties();

		seaepGlobalNA = Tools.get(properties, "seaepGlobalNA");
		seaepGlobalPort = Tools.getIntegerProperty(properties, "seaepGlobalPort", SEAEP_GLOBAL_PORT_DEFAULT_VALUE);

		seaepLevel1NA = Tools.get(properties, "seaepLevel1NA");
		seaepLevel1Port = Tools.getIntegerProperty(properties, "seaepLevel1Port", SEAEP_GLOBAL_PORT_DEFAULT_VALUE);

		seaepLevel2NA = Tools.get(properties, "seaepLevel2NA");
		seaepLevel2Port = Tools.getIntegerProperty(properties, "seaepLevel2Port", SEAEP_GLOBAL_PORT_DEFAULT_VALUE);

		seaepLevel3NA = Tools.get(properties, "seaepLevel3NA");
		seaepLevel3Port = Tools.getIntegerProperty(properties, "seaepLevel3Port", SEAEP_GLOBAL_PORT_DEFAULT_VALUE);
		////log.info("seaepGlobalNA:{},seaepGlobalPort:{},seaepLevel1NA:{},seaepLevel1Port:{},seaepLevel2NA:{},seaepLevel2Port:{},seaepLevel3NA:{},seaepLevel3Port:{}",
		//seaepGlobalNA,seaepGlobalPort,seaepLevel1NA,seaepLevel1Port,seaepLevel2NA,seaepLevel2Port,seaepLevel3NA,seaepLevel3Port);

		Boolean startCheckDueTimertmp = Tools.isPropertyEnabled(properties, "startCheckDueTimer");
		if (startCheckDueTimertmp == null) {
			////log.info("startCheckDueTimer is not enabled " + "using current value of {}", startCheckDueTimer);

		} else {
			startCheckDueTimer = startCheckDueTimertmp;
			////log.info("Configured. startCheckDueTimer {}",startCheckDueTimer ? "enabled" : "disabled");
		}

		if (startCheckDueTimer == true) {
			Long checkDueIntervaltmp = Tools.getLongProperty(properties, "checkDueInterval");
			if (checkDueIntervaltmp == null || checkDueIntervaltmp == 0) {
				////log.info("checkDueInterval is not set default value of {}", checkDueInterval);

			} else {
				checkDueInterval = checkDueIntervaltmp;
				////log.info("Configured. checkDueIntervaltmp {}", checkDueInterval);
			}
			//checkDueTimer = new Timer(true);
			//checkDueTimer.schedule(new CheckDueTimeTask(),30*1000,checkDueInterval);

			//join heartbeat
			Boolean checkJoinHeartBeattmp = Tools.isPropertyEnabled(properties, "checkJoinHeartBeat");
			if (checkJoinHeartBeattmp == null) {
				////log.info("checkJoinHeartBeat is not enabled " +"using current value of {}", checkJoinHeartBeat);
			} else {
				checkJoinHeartBeat = checkJoinHeartBeattmp;
				////log.info("Configured. checkJoinHeartBeat {}",checkJoinHeartBeat ? "enabled" : "disabled");
			}
			if (checkJoinHeartBeat == true) {
				//join due time
				Long joinDueTimetmp = Tools.getLongProperty(properties, "joinDueTime");
				if (joinDueTimetmp == null || joinDueTimetmp == 0) {
					////log.info("joinDueTime is not set default value of {}", joinDueTime);
				} else {
					joinDueTime = joinDueTimetmp;
					////log.info("Configured. joinDueTime {}", joinDueTime);
				}
			}

			//source heartbeat
			Boolean checkSourceHeartBeattmp = Tools.isPropertyEnabled(properties, "checkSourceHeartBeat");
			if (checkSourceHeartBeattmp == null) {
				////log.info("checkSourceHeartBeat is not enabled " + "using current value of {}", checkSourceHeartBeat);
			} else {
				checkSourceHeartBeat = checkSourceHeartBeattmp;
				////log.info("Configured. checkSourceHeartBeat {}", checkSourceHeartBeat ? "enabled" : "disabled");
			}
			if (checkSourceHeartBeat == true) {
				//source due time
				Long sourceDueTimetmp = Tools.getLongProperty(properties, "sourceDueTime");
				if (sourceDueTimetmp == null || sourceDueTimetmp == 0) {
					////log.info("sourceDueTime is not set default value of {}", sourceDueTime);
				} else {
					sourceDueTime = sourceDueTimetmp;
					////log.info("Configured. sourceDueTime {}", sourceDueTime);
				}
			}

			//graft heartbeat
			Boolean checkGrafttmp = Tools.isPropertyEnabled(properties, "checkGraft");
			if (checkGrafttmp == null) {
				////log.info("checkGraft is not enabled " +"using current value of {}", checkGraft);
			} else {
				checkGraft = checkGrafttmp;
				////log.info("Configured. checkGraft {}",checkGraft ? "enabled" : "disabled");
			}
			if (checkGraft == true) {
				//graft due time
				Long graftDueTimetmp = Tools.getLongProperty(properties, "graftkDueTime");
				if (graftDueTimetmp == null || graftDueTimetmp == 0) {
					////log.info("graftDueTime is not set default value of {}", graftDueTime);
				} else {
					graftDueTime = graftDueTimetmp;
					////log.info("Configured. graftDueTime {}", graftDueTime);
				}
			}

			//graft ack heartbeat
			Boolean checkGraftAcktmp = Tools.isPropertyEnabled(properties, "checkGraftAck");
			if (checkGraftAcktmp == null) {
				////log.info("checkGraftAck is not enabled " +"using current value of {}", checkGraftAck);
			} else {
				checkGraftAck = checkGraftAcktmp;
				////log.info("Configured. checkGraftAck {}", checkGraftAck ? "enabled" : "disabled");
			}
			if (checkGraftAck == true) {
				//graftack due time
				Long graftAckDueTimetmp = Tools.getLongProperty(properties, "graftAckDueTime");
				if (graftAckDueTimetmp == null || graftAckDueTimetmp == 0) {
					////log.info("graftAckDueTime is not set default value of {}", graftAckDueTime);
				} else {
					graftAckDueTime = graftAckDueTimetmp;
					////log.info("Configured. graftAckDueTime {}", graftAckDueTime);
				}
			}

			//peerjoin heartbeat
			Boolean checkPeerJoinHeartBeattmp = Tools.isPropertyEnabled(properties, "checkPeerJoinHeartBeat");
			if (checkPeerJoinHeartBeattmp == null) {
				////log.info("checkPeerJoinHeartBeat is not enabled " +"using current value of {}", checkPeerJoinHeartBeat);
			} else {
				checkPeerJoinHeartBeat = checkPeerJoinHeartBeattmp;
				////log.info("Configured. checkPeerJoinHeartBeat {}",checkPeerJoinHeartBeat ? "enabled" : "disabled");
			}
			if (checkPeerJoinHeartBeat == true) {
				//peerjoin due time
				Long peerjoinDueTimetmp = Tools.getLongProperty(properties, "peerjoinDueTime");
				if (peerjoinDueTimetmp == null || peerjoinDueTimetmp == 0) {
					////log.info("peerjoinDueTime is not set default value of {}", peerjoinDueTime);
				} else {
					peerjoinDueTime = peerjoinDueTimetmp;
					////log.info("Configured. joinDueTime {}", peerjoinDueTime);
				}
			}
			//peergraft heartbeat
			Boolean checkPeerGrafttmp = Tools.isPropertyEnabled(properties, "checkPeerGraft");
			if (checkPeerGrafttmp == null) {
				log.info("checkPeerGraft is not enabled " + "using current value of {}", checkPeerGraft);
			} else {
				checkPeerGraft = checkPeerGrafttmp;
			}
			if (checkPeerGraft == true) {
				Long peergraftDueTimetmp = Tools.getLongProperty(properties, "peergraftDueTime");
				if (peergraftDueTimetmp == null || peergraftDueTimetmp == 0) {
					log.info("peergraftDueTime is not set default value of {}", peergraftDueTime);
				} else {
					peergraftDueTime = peergraftDueTimetmp;
				}
			}

			if (checkDueTimer == null) {
				////log.info("start checkdue thread");
				checkDueTimer = new CheckDueTimeTask();
				checkDuescheduledfuture = scheduledExecutor.scheduleAtFixedRate(checkDueTimer, 0, checkDueInterval, TimeUnit.SECONDS);
			}
		} else if ((startCheckDueTimer == false) && (checkDueTimer != null)) {
			////log.info("cancel checkdue thread");
			checkDuescheduledfuture.cancel(true);
			checkDueTimer = null;
		}
		//print timer
		Boolean startPrintTimertmp = Tools.isPropertyEnabled(properties, "startPrintTimer");
		if (startPrintTimertmp == null) {
			////log.info("startPrintTimer is not enabled " +"using current value of {}", startPrintTimer);
		} else {
			startPrintTimer = startPrintTimertmp;
			////log.info("Configured. startPrintTimer {}", startPrintTimer ? "enabled" : "disabled");
		}
		if (startPrintTimer == true) {
			//print interval
			Long printIntervaltmp = Tools.getLongProperty(properties, "printInterval");
			if (printIntervaltmp == null || printIntervaltmp == 0) {
				////log.info("printInterval is not set default value of {}", printInterval);
			} else {
				printInterval = printIntervaltmp;
				////log.info("Configured. printInterval {}", printInterval);
			}

			if ((startPrintTimer == true) && (printEntriesTimer == null)) {
				////log.info("Configured. startPrintTimer {},printInterval {}",startPrintTimer,printInterval);
				//printEntriesTimer = new Timer(true);
				//printEntriesTimer.schedule(new PrintEntriesTimeTask(),10*1000,printInterval);
				printEntriesTimer = new PrintEntriesTimeTask();
				printscheduledfuture = scheduledExecutor.scheduleAtFixedRate(printEntriesTimer, 10, printInterval, TimeUnit.SECONDS);
			}
		} else {
			////log.info("Configured. startPrintTimer {},printInterval {}",startPrintTimer,printInterval);

			if (printEntriesTimer != null) {
				////log.info("cancel print thread");
				printscheduledfuture.cancel(true);
				printEntriesTimer = null;
			}
		}

	}

	@Modified
	public void modified(ComponentContext context) {
		readComponentConfiguration(context);
	}

	@Activate
	private void activate(ComponentContext context) {
		log.info("[multicast][activate]multicast Application activate version {}", MULTICAST_VERSION);
		appId = coreService.registerApplication("org.onosproject.multicast3");

		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/multicast", "main", log));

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
		deviceiplistmap.clear();
		eidmstmap.clear();
		eidmftmap.clear();
		deviceidmftmap.clear();
		registerwaitingmap.clear();

		if (ifstaticdeviceipmap == true) {
			deviceipList.clear();
			if (iflingang == true) {
				//000000000000000b
				deviceipList.add("fec02020000300000000000000000001");
				//000000000000001f
				deviceipList.add("fec02020000300000000000000000002");
				//0000000000000020
				deviceipList.add("fec02020000300040000000000000006");
				//0000000000000021
				deviceipList.add("fec02020000300080000000000000010");
				//0000000000000022
				deviceipList.add("fec02020000300120000000000000014");

			} else {
				//1-1
				deviceipList.add("2400dd01103702420032000000000033");

				//2-1
				deviceipList.add("2400dd01103702400012000000000014");
				//3-1
				deviceipList.add("2400dd01103702400044000000000046");
				//deviceipList.add("2400dd01103702400048000000000050");

				//2-2
				deviceipList.add("2400dd01103702400016000000000018");
				//3-3
				deviceipList.add("2400dd01103702400068000000000070");
				//3-4
				//deviceipList.add("2400dd01103702400072000000000074");

				//3-11
				deviceipList.add("2400dd01103702400168000000000170");

				//2-7
				//deviceipList.add("2400dd01103702400136000000000138");
				deviceipList.add("2400dd01103702400192000000000193");
				//3-13
				deviceipList.add("2400dd01103702400192000000000194");
			}
		}
		if (ifstaticpeerdevice) {
			BN_RN_List.clear();
			DN_RN_List.clear();
			BN_RN_List.add("pof:000000000000005b");//00000000000000cb
			//DN_RN_List.add("pof:000000000000005b");
		}

		componentConfigService.registerProperties(getClass());
		modified(context);


		//Send flow tables to the switches that have been connected
		for (Device device : deviceService.getAvailableDevices()) {
			if (device.id().toString().startsWith("pof")) {

				DeviceId deviceId = device.id();
				NodeId master = mastershipService.getMasterFor(deviceId);
				if (Objects.equals(local, master)) {
					setDefaultStatusByDeviceId(deviceId);

					//////log.info(" {} add InstructionBlock For Multicast App. allMulticastTablesStored(deviceId)={}, instructionBlockSentCache.size(deviceId)={}",deviceId,allMulticastTablesStored(deviceId),instructionBlockSentCache.size(deviceId));
					if (instructionBlockSentCache.size(deviceId) == 0) {
						//所有Multicast App需要的Table已建立，则下发指令块
						//initializationInstructionBlock();
						addDefaultInstructionBlock(deviceId);
					}
				}
			}
		}

		packetService.addProcessor(processor, PacketProcessor.advisor(2000));

		if ((startPrintTimer == true) && (printEntriesTimer == null)) {
			//printEntriesTimer = new Timer(true);
			//printEntriesTimer.schedule(new PrintEntriesTimeTask(),10*1000,printInterval);
			printEntriesTimer = new PrintEntriesTimeTask();
			printscheduledfuture = scheduledExecutor.scheduleAtFixedRate(printEntriesTimer, 10, printInterval, TimeUnit.SECONDS);
		}

		if ((startCheckDueTimer == true) && (checkDueTimer == null)) {
			//////log.info("start checkDueTimer");
			//checkDueTimer = new Timer(true);
			//checkDueTimer.schedule(new CheckDueTimeTask(),30*1000,checkDueInterval);
			checkDueTimer = new CheckDueTimeTask();
			checkDuescheduledfuture = scheduledExecutor.scheduleAtFixedRate(checkDueTimer, 0, checkDueInterval, TimeUnit.SECONDS);
		}

		//DeviceId deviceId1 = DeviceId.deviceId("pof:0000000000000004");
		//String eidstr = "1111100000000000000000000000000000000001";
		//sendSEAEPMsg(deviceId1,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400044000000000046",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		//createSeacastControlMsg(deviceId,eidstr,HexUtil.hexStringToBytes("2400dd01103702420032000000000033"),srcIpv6Address,(byte)0x24);
/*
		DeviceId deviceIdtmp = DeviceId.deviceId("pof:0000000000000004");
		String eidstr = "000000000000000000000000000000000000C350";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C351";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C352";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C353";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C354";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C355";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C356";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C357";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C358";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C359";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		eidstr = "000000000000000000000000000000000000C35A";
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.DEREGISTER_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
		sendSEAEPMsg(deviceIdtmp,"2400dd01103702420032000000000033",SEAEPMessage.RESOLVE_TLV,eidstr, "2400dd01103702400012000000000013",RNLN_SEAEP_TLV_VALUE_LEN,RN_REGISTER);
*/
		//DeviceId deviceId1 = DeviceId.deviceId("pof:0000000000000004");
		//registerOrUnregisterRNAtrribute(deviceId1,"2400dd01103702400192000000000194",SEAEPMessage.REGISTER_TLV);

/*
		DeviceId deviceId1 = DeviceId.deviceId("pof:0000000000000004");
		Interface testinterface1 = getOUTPort(deviceId1,IpAddress.valueOf("2400:dd01:1037:240:168::170"));
		Interface testinterface2 = getOUTPort(deviceId1,IpAddress.valueOf("2400:dd01:1037:240:136::138"));
		Interface testinterface3 = getOUTPort(deviceId1,IpAddress.valueOf("2400:dd01:1037:240:16::18"));
		Interface testinterface4 = getOUTPort(deviceId1,IpAddress.valueOf("2400:dd01:1037:240:12::14"));
		//getNexthopMacAddress(deviceId1, IpAddress.valueOf("2400:dd01:1037:240:168::170"), testinterface1);
		//getNexthopMacAddress(deviceId1, IpAddress.valueOf("2400:dd01:1037:240:136::138"), testinterface2);*/
		//log.debug("[multicast][activate]Multicast Application Started!!!");
	}

	@Deactivate
	private void deactivate(ComponentContext context) {
		packetService.removeProcessor(processor);
		interfaceService.removeListener(interfaceListener);
		flowRuleService.removeListener(flowRuleListener);
		//mastershipService.removeListener(mastershipListener);
		deviceFlowTableService.removeListener(deviceFlowTableListener);
		deviceService.removeListener(deviceListener);

		//log.debug("[multicast][deactivate] {}");
		//Before stopping the application, we first need to delete the entry delivered by the application on the switch
		if (startPrintTimer == true) {
			if (printEntriesTimer != null) {
				printscheduledfuture.cancel(true);
				printEntriesTimer = null;
			}
		}
		if (startCheckDueTimer == true) {
			//////log.info("stop checkDueTimer");
			if (checkDueTimer != null) {
				////log.info("stop checkDueTimer");
				checkDuescheduledfuture.cancel(true);
				checkDueTimer = null;
			}
		}
		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();
			NodeId master = mastershipService.getMasterFor(deviceId);

			if (Objects.equals(local, master)) {
				if (device.id().toString().startsWith("pof")) {
					removeOldFlowRules(deviceId);


					//deregister device
					String deviceip = deviceipmap.get(deviceId);
					if (deviceip != null) {

						//deregister rn attribute
						registerOrUnregisterRNAtrribute(deviceId, deviceip, SEAEPMessage.DEREGISTER_TLV);

						//deregister rn and ln
						Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
						if (devicemftlist != null) {
							Iterator<MFT> it = devicemftlist.iterator();
							while (it.hasNext()) {
								MFT mftinfo = it.next();
								sendSEAEPMsg(deviceId, deviceip, SEAEPMessage.DEREGISTER_TLV, mftinfo.getEid(), deviceip, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
							}
						}
						deviceidmftmap.remove(deviceId);
						//////log.info(" deviceid:{} devicemftlist.size():{}",deviceId,devicemftlist.size());
					}
				}
			}
		}

		Set<String> msteidlist = eidmstmap.keySet();
		Iterator<String> msteidlistit = msteidlist.iterator();
		while (msteidlistit.hasNext()) {
			//////log.info("[multicast][CheckMFTDueTimeTask]remove data entries,deviceid:{},mcastEid:{}\n",deviceId,mftinfo.getEid());
			String eid = msteidlistit.next();
			MST mst = eidmstmap.get(eid);
			if (mst != null) {
				String rndeviceip = deviceipmap.get(mst.deviceid);
				//////log.info("msib(eid:{},deviceid:{},deviceip:{}) register timeout,delete msib",eid,mst.deviceid,rndeviceip);
				sendSEAEPMsg(mst.deviceid, rndeviceip, SEAEPMessage.DEREGISTER_TLV, eid, rndeviceip, RNLN_SEAEP_TLV_VALUE_LEN, RN_REGISTER);
				eidmstmap.remove(eid);
			}
		}
		if (ifstaticdeviceipmap == true) {
			deviceipList.clear();
		}
		nxtipportmap.clear();
		nxtipmacmap.clear();
		nxtipvlanmap.clear();
		deviceipmap.clear();
		eidmstmap.clear();
		eidmftmap.clear();
		deviceidmftmap.clear();
		registerwaitingmap.clear();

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
			List<Runnable> tasks = executor.shutdownNow();
			List<Runnable> tasks2 = scheduledExecutor.shutdownNow();
			////log.info("[multicast] tasks.size = {},{}",tasks.size(),tasks2.size());
		} catch (Exception e) {
			////log.info("error: " + e);
			executor.shutdownNow();
			scheduledExecutor.shutdownNow();
		}

		////log.info("[multicast][deactivate]Multicast Application Stopped");
	}

	private void registerOrUnregisterRNAtrribute(DeviceId deviceId, String rnNA, byte registerorunregister) {
		String eidstr = HexUtil.strSEAHASH(rnNA, rnNA.length());//EMPTYEID160;//HexUtil.strSEAHASH(RN_ABILITY_REGISTER, RN_ABILITY_REGISTER.length());//EMPTYEID160
		//String eidstr = HexUtil.bytesToHexString(eid);
		//byte[] eid = HexUtil.hexStringToBytes(eidstr);
		//log.info("deviceid:{},rnna:{},,flowEntrySentCache.size(deviceId):{}",deviceId,rnNA,flowEntrySentCache.size(deviceId));

		sendSEAEPMsg(deviceId, rnNA, registerorunregister, eidstr, rnNA, RNABILITY_SEAEP_TLV_VALUE_LEN, RN_ABILITY_REGISTER);
		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.RESOLVE_TLV,eidstr, rnNA,RNABILITY_SEAEP_TLV_VALUE_LEN,RN_ABILITY_REGISTER);
		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.RESOLVE_TLV,"0000000000000000000000000000000000000002", rnNA,RNABILITY_SEAEP_TLV_VALUE_LEN,RN_ABILITY_REGISTER);
		//String eidstr1 = HexUtil.strSEAHASH("2400dd01103702400072000000000074", rnNA.length());
		///sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,eidstr1, "2400dd01103702400072000000000074",RNABILITY_SEAEP_TLV_VALUE_LEN,RN_ABILITY_REGISTER);

		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000007", "2400dd01103702420032000000000033",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000002", "2400dd01103702420032000000000033",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);

		/*
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000003", "2400dd01103702420032000000000033",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000003", "2400dd01103702400136000000000138",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000003", "2400dd01103702400016000000000018",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000003", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000003", "2400dd01103702400192000000000194",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000003", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000002", "2400dd01103702420032000000000033",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000002", "2400dd01103702400136000000000138",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000002", "2400dd01103702400016000000000018",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000002", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000002", "2400dd01103702400192000000000194",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000002", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);

		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000004", "2400dd01103702420032000000000033",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000004", "2400dd01103702400136000000000138",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000004", "2400dd01103702400016000000000018",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000004", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000004", "2400dd01103702400192000000000194",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000004", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);

		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000001", "2400dd01103702420032000000000033",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000001", "2400dd01103702400136000000000138",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000001", "2400dd01103702400016000000000018",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000001", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000001", "2400dd01103702400192000000000194",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000001", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);

		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000005", "2400dd01103702420032000000000033",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000005", "2400dd01103702400136000000000138",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000005", "2400dd01103702400016000000000018",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000005", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000005", "2400dd01103702400192000000000194",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000005", "2400dd01103702400068000000000070",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		*/
		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,EMPTYEID160, "2400dd01103702400068000000000069",RNABILITY_SEAEP_TLV_VALUE_LEN,RN_ABILITY_REGISTER);
	}

	//Initialize seacast default instruction blocks
	private void addDefaultInstructionBlock(DeviceId deviceId) {
		//log.debug("[multicast]addDefaultInstructionBlock {} start",deviceId);

		//addPacketInInstructionBlock
		{
			FlowRule blockFlowRule = buildPacketInInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//addUDPTablePacketInInstructionBlock
		{
			FlowRule blockFlowRule = buildUDPTablePacketInInstructionBlock(deviceId);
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
			FlowRule blockFlowRule = buildGotoTableInstructionBlock(deviceId, forwardTableId_for_Ipv6);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//addeleteVlanGotoAEBlock
		{
			FlowRule blockFlowRule = buildDeleteVlanGotoAEInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//buildDefaultControlInstructionBlock
		{
			FlowRule blockFlowRule = buildDefaultControlInstructionBlock(deviceId);
			flowRuleService.applyFlowRules(blockFlowRule);
			instructionBlockSentCache.add(blockFlowRule);
		}

		//log.debug("[multicast]addDefaultInstructionBlock {} end",deviceId);
	}

	//Initialize the entries
	private void initializationInstructionBlock() {
		//log.debug("[multicast][initialization]  getAvailableDevices, start default instruction blocks......");
		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();
			NodeId master = mastershipService.getMasterFor(deviceId);

			////log.debug("[multicast][initialization]  getAvailableDevices, start default instruction blocks......{}",deviceId);

			if (Objects.equals(local, master)) {

				if (device.id().toString().startsWith("pof")) {
					////log.debug("[multicast][initialization]  start sendseacasttable instruction blocks......{}",deviceId);
					addDefaultInstructionBlock(deviceId);
				}
			}

			////log.debug("[multicast][initialization]  getAvailableDevices, add default instruction blocks end......{} ",deviceId);
		}
		////log.debug("[multicast][initialization]  getAvailableDevices, start default instruction blocks end");

	}

	//default seacast action:
	private void initializeSeacastEntry(DeviceId deviceId) {
		//////log.info("deviceId:{}",deviceId);
		/*
		addOrRemoveSeacastEntry(Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "21", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "22", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "23", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "24", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "25", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "26", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		*/
		boolean ifregisterrn = false;
		String interfaceipv6 = null;
		Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
		for (Interface intf : intfs) {
			List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
			if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
				//////log.info("[multicast][initializeSeacastDataEntry]  intfIpAddresses.size():{}......",intfIpAddresses.size());
				for (int i = 0; i < intfIpAddresses.size(); i++) {
					IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
					if (ipAddress.isIp6()) {
						Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
						String ipv6Dst = HexUtil.bytesToHexString(ip6Prefix.address().toOctets());
						String ipv6DstMask = Util.getIpv6Netmask(ip6Prefix.prefixLength());
						interfaceipv6 = ipv6Dst;
						//////log.info("deviceId:{},ipv6Dst:{},port:{}",deviceId,ipv6Dst,intf.connectPoint().port().toLong());
						if (ifregisterrn == false) {
							String existedip = deviceipmap.get(deviceId);
							log.info("deviceId:{},ipv6Dst:{},intf:{}", deviceId, ipv6Dst, intf);
							if (existedip == null) {
								if ((ifstaticdeviceipmap == false) || ((ifstaticdeviceipmap == true) && deviceipList.contains(ipv6Dst))) {
									log.info("deviceId:{},ipv6Dst:{}", deviceId, ipv6Dst);
									deviceipmap.put(deviceId, ipv6Dst);
									registerOrUnregisterRNAtrribute(deviceId, ipv6Dst, SEAEPMessage.REGISTER_TLV);
									ifregisterrn = true;
								}
							}
						}
					}

				}
			}

		}
		if (ifregisterrn == false && interfaceipv6 != null && (deviceipmap.get(deviceId) == null)) {
			log.info("deviceId:{},ipv6Dst:{}", deviceId, interfaceipv6);
			deviceipmap.put(deviceId, interfaceipv6);
			registerOrUnregisterRNAtrribute(deviceId, interfaceipv6, SEAEPMessage.REGISTER_TLV);
			ifregisterrn = true;
		}
	}

	//if ip is changed, this function should be called
	private void onInterfaceAddedOrRemoved(Interface intf, boolean isAdded) {
		updateAppServEntryByInterface(intf, isAdded);
	}

	//add entry in table 8/18/28	blockId=toae: mfib ; blockId=pkt-in: control msg
	private void updateAppServEntryByInterface(Interface intf, boolean isAdded) {
		DeviceId deviceId = intf.connectPoint().deviceId();
		if (isAdded) {
			log.info("[multicast][onInterfaceAddedOrRemoved] add entrys......");
			//seaep-reply
			addOrRemoveSeacastAppServDefaultEntry(Command.ADD, deviceId, UDPTableID, SEAEP_SRCPORT_STR, "FFFF", Priority_Default_AppSrvMcast);

			//seasw info collection
			addOrRemoveSeacastAppServDefaultEntry(Command.ADD, deviceId, UDPTableID, SEASWINFO_COLLECTION_STR, "FFFF", Priority_Default_AppSrvMcast);
		} else {
			//log.debug("[multicast][onInterfaceAddedOrRemoved] remove entrys......");
			//seaep-reply
			addOrRemoveSeacastAppServDefaultEntry(Command.REMOVE, deviceId, UDPTableID, SEAEP_SRCPORT_STR, "FFFF", Priority_Default_AppSrvMcast);

			//seasw info collection
			addOrRemoveSeacastAppServDefaultEntry(Command.REMOVE, deviceId, UDPTableID, SEASWINFO_COLLECTION_STR, "FFFF", Priority_Default_AppSrvMcast);
		}
	}

	private void initializeAppServEntry(DeviceId deviceId) {
		Set<Interface> intfs = interfaceService.getInterfaces();
		for (Interface intf : intfs) {
			if (intf.connectPoint().deviceId().equals(deviceId)) {
				updateAppServEntryByInterface(intf, true);
			}
		}
	}

	//add seacast default entry
	private void addOrRemoveSeacastEntry(int command, DeviceId deviceId, int tableId, int priority, String seadptype, String seadptypemask, String dsteid, String dsteidmask,
										 DeviceService deviceService, FlowRuleService flowRuleService) {
		//log.debug("[multicast][addSeacastDefaultEntry]  {} {}", deviceId, tableId);
		int fibtableid = forwardTableId_for_Ipv6;

		// construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		selector.addOFMatchX("INNER_Next_Header", FieldId.PACKET, (short) (eidnxthdr_offset), (short) (eidnxthdr_len), "01", "FF");
		selector.addOFMatchX("DST_EID", FieldId.PACKET, (short) (dsteid_offset), (short) eid_len160, dsteid, dsteidmask);
		selector.addOFMatchX("SEADP_TYPE", FieldId.PACKET, (short) (seadptype_offset), (short) seadptype_len, seadptype, seadptypemask);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
		trafficSelectorBuilder.extension(selector, deviceId);

		long blockCookie = 0;

		//TODO build instruction
		blockCookie = buildDefaultControlInstructionBlock(deviceId).id().value();//buildDefaultControlInstructionBlock(deviceId,tableId).id().value();

		//default control instruction
		//blockCookie = buildDefaultControlInstructionBlock(deviceId,tableId).id().value();

		//construct treatment
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		//FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie,SeacastTableType);
		FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
		trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		if (command == Command.ADD) {
			//////log.info("{}",flowRule);
			flowRuleService.applyFlowRules(flowRule);
			flowEntrySentCache.add(flowRule);
		} else {
			////log.info("{},blockid:{}, remove flowrule:{}",deviceId,blockCookie,flowRule);
			flowRuleService.removeFlowRules(flowRule);
			if (flowEntrySentCache.contains(flowRule)) {
				flowEntrySentCache.remove(flowRule);
			}
		}

		//log.info("[multicast][addSeacastDefaultEntry] end {},{},entry size:{}", deviceId, tableId,flowEntrySentCache.size(deviceId));
	}

	//add entry in table 11
	private void addOrRemoveSeacastAppServDefaultEntry(int command, DeviceId deviceId, int tableId, String udpDstPort, String udpDstPortMask, int priority) {

		// construct treatment
		OFMatchXSelector selector = new OFMatchXSelector();

		selector.addOFMatchX("UDP_DST_PORT", FieldId.PACKET, (short) (udp_dst_port_offset), (short) (udp_dst_port_len), udpDstPort, udpDstPortMask);


		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
		trafficSelectorBuilder.extension(selector, deviceId);

		////log.debug("123[multicast][addSeacastAppServDefaultEntry] table {} blockId{}",tableId,blockId);
		long blockCookie = 0;

		blockCookie = buildUDPTablePacketInInstructionBlock(deviceId).id().value();

		//construct treatment
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
		trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority)
				.makePermanent()
				.build();

		if (command == Command.ADD) {
			//////log.info("{}",flowRule);
			flowRuleService.applyFlowRules(flowRule);
			flowEntrySentCache.add(flowRule);
		} else {
			////log.info("{},blockid:{}, remove flowrule:{}",deviceId,blockCookie,flowRule);
			flowRuleService.removeFlowRules(flowRule);
			if (flowEntrySentCache.contains(flowRule)) {
				flowEntrySentCache.remove(flowRule);
			}
		}
		//log.info("[multicast][addSeacastAppServDefaultEntry] in the deviceId={} table {} end!	,flowEntrySentCache.size(deviceId) is {}",deviceId,tableId,flowEntrySentCache.size(deviceId));
	}

	private void onDefaultBlocksAddedByDevice(DeviceId deviceId) {
		try {
			initializeAppServEntry(deviceId);
			initializeSeacastEntry(deviceId);

		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}

	private void addOrRemoveSeacastDataEntry(int command, DeviceId deviceId, int tableId, FlowRule in_iblockrule, String ipv6Dst, MFT mftinfo) {
		//log.info("device {} flowTable {} eid:{} ipv6Dst:{} begin!",deviceId, tableId,mftinfo.getEid(),ipv6Dst);

		int fibtableid = forwardTableId_for_Ipv6;

		String mcastEid = mftinfo.getEid();

		// construct selector
		OFMatchXSelector selector = new OFMatchXSelector();

		selector.addOFMatchX("INNER_Next_Header", FieldId.PACKET, (short) (eidnxthdr_offset), (short) (eidnxthdr_len), IDP_header, IDP_headerMask);
		selector.addOFMatchX("DST_EID", FieldId.PACKET, (short) (dsteid_offset), (short) eid_len160, mcastEid, EIDMASK160);
		selector.addOFMatchX("SEADP_TYPE", FieldId.PACKET, (short) (seadptype_offset), (short) seadptype_len, SEADPTYPE_SEACASTDATA, seadpTypeMask);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
		trafficSelectorBuilder.extension(selector, deviceId);

		long blockCookie = 0;

		//build instruction
		blockCookie = in_iblockrule.id().value();

		//construct treatment
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		//FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie,SeacastTableType);
		FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
		trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(priority_seacastentry)
				.makePermanent()
				.build();

		if (command == Command.ADD) {
			//////log.info("{}",flowRule);
			flowRuleService.applyFlowRules(flowRule);
			flowEntrySentCache.add(flowRule);
			mftinfo.getOrSetTime(2, 3, System.currentTimeMillis());//FlowmodTime
			mftinfo.getOrSetStatus(2, 1);
			mftinfo.getOrSetFlowEntry(2, tableId, flowRule);
		} else {
			////log.info("{},blockid:{}, remove flowrule:{}",deviceId,blockCookie,flowRule);
			flowRuleService.removeFlowRules(flowRule);
			if (flowEntrySentCache.contains(flowRule)) {
				flowEntrySentCache.remove(flowRule);
			}
		}
		//log.info("device {} flowTable {} eid {} blockid {} entryid{} size {}!",deviceId, tableId,mftinfo.getEid(),blockCookie,flowRule.id().value(),flowEntrySentCache.size(deviceId));

	}

	//set rp's mac to data's src mac
	private FlowRule buildSeacastDataInstructionsByMFIB(DeviceId deviceId, int tableId, MFT mftinfo, int isrp, String ipv6Local) {
		//log.debug("device:{},tableId:{},eid:{},dstip:{}",deviceId,tableId,HexUtil.bytesToHexString(mftinfo.getEid()),ipv6Local);
		if (!deviceService.isAvailable(deviceId)) {
			//log.debug("deviceId:{} is not available",deviceId);
			return null;
		}
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		//instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

		int actionnum = 0;
		int maxinstructionnum = 65536;//6-1;
		int maxactionpreinstruction = 6;
		int actionscount = 0;
		int minslistcount = 0;
		int inscount = 1;

		Map<String, Long> iplistmap = mftinfo.getNxtIPList();
		Set<String> ipList = iplistmap.keySet();
		int maxipnum = Math.min(maxinstructionnum, ipList.size());
		//if isrp ,set src mac
		if (isrp == 1) {
			////log.debug("isRP==1 srcIP {}",ipv6Local);
			//set srcIP
			instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short) (ipv6srcip_offset_inseacasttable), (short) (ipv6_len)), ipv6Local));
			actionnum += 2;
			/*
			//set srcMac
			try {
				InetAddress localIpInetAddress = InetAddress.getByAddress(HexUtil.hexStringToBytes(ipv6Local));
				IpAddress localIpAddress = IpAddress.valueOf(localIpInetAddress);
				Interface egressInterface=interfaceService.getInterfacesByIp(localIpAddress).stream().findFirst().orElse(null);
				//log.debug("set srcmac {} srcip {}",egressInterface.mac().toStringNoColon(),ipv6Local);
				instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short)(6*8), (short)(6*8)),egressInterface.mac().toStringNoColon()));
				actionnum+=2;
				} catch (UnknownHostException e) {
					//log.debug("can't get srcmac {}",ipv6Local);
					e.printStackTrace();
				}*/
		}

		//for (int ipnum = 0; ipnum < maxipnum; ipnum++) {
		int ipnum = 0;
		Iterator<String> it = ipList.iterator();
		while (it.hasNext()) {
			ipnum++;
			String nxtip = it.next();
			//set dst ip
			//instructionBlockModTreatment.addInstruction(new OFInstructionSetField(FieldId.PACKET, (short)(38*8), (short)(16*8),ipList.get(ipnum), DSTIPMASK));
			if (mftinfo.ifpeerRN()) {
				String UENA = mftinfo.getFirstUeinfo();
				if (UENA != null) {
					instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short) (ipv6dstip_offset_inseacasttable), (short) (ipv6_len)), UENA));
				}
			} else {
				instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short) (ipv6dstip_offset_inseacasttable), (short) (ipv6_len)), nxtip));
			}
			actionnum += 2;
			instructionBlockModTreatment.addInstruction(new OFInstructionDup(forwardTableId_for_Ipv6));
			actionnum += 1;
		}

		//drop
		instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		////log.debug("update Multicast Forward Table deviceId {} actionnum {}",deviceId,actionnum);

		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("device:{} eid{} end,blockid:{}, blockFlowRule={}",deviceId,HexUtil.bytesToHexString(mftinfo.getEid()),blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildUDPTablePacketInInstructionBlock(DeviceId deviceId) {
		//log.debug("[multicast]buildPacketInInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		int fibtableid = forwardTableId_for_Ipv6;

		//packetmedata:local
		OFMatch20 ofMatch20_localmetadata = new OFMatch20(FieldId.PACKET_METADATA, 0, (1 * 8));
		//outport
		OFMatch20 ofMatch20_packetout = new OFMatch20(FieldId.OUTPORT, (0 * 8), (1 * 8));

		//if this packet is from packetout, goto table forward
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_packetout, 0x1));
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));

		//not local goto fib table
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_localmetadata, 0x11));//local
		//packetin
		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());

		instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(1,40));
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));

		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[multicast]buildPacketInInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}


	private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {
		//log.debug("[multicast]buildPacketInInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[multicast]buildPacketInInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildDropInstructionBlock(DeviceId deviceId) {
		//log.debug("[multicast]buildDropInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[multicast]buildDropInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildGotoAEInstructionBlock(DeviceId deviceId) {
		//log.debug("[multicast]buildGotoAEInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8))));
		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[multicast]buildGotoAEInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildGotoTableInstructionBlock(DeviceId deviceId, int gotoTableId) {
		//log.debug("[multicast]buildGotoTableInstructionBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[multicast]buildGotoTableInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildDeleteVlanGotoAEInstructionBlock(DeviceId deviceId) {
		//log.debug("[multicast]buildDeleteVlanBlock({}) start",deviceId);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12 * 8), (4 * 8)));
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8))));
		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		//log.debug("[multicast]buildDeleteVlanBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
		return blockFlowRule;
	}

	private FlowRule buildDefaultControlInstructionBlock(DeviceId deviceId) {
		int fibtableid = SeacacheTableID_for_Ipv6;

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		//br
		OFMatch20 ofMatch20_seadpnxtheader = new OFMatch20(FieldId.PACKET, (short) (eidnxthdr_offset), (short) eidnxthdr_len);
		OFMatch20 ofMatch20_seadptype = new OFMatch20(FieldId.PACKET, (short) (seadptype_offset), (short) seadptype_len);
		//packetmedata:local
		OFMatch20 ofMatch20_localmetadata = new OFMatch20(FieldId.PACKET_METADATA, 0, (1 * 8));

		OFMatch20 ofMatch20_packetout = new OFMatch20(FieldId.OUTPORT, (0 * 8), (1 * 8));

		//if this packet is from packetout, goto table forward
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_packetout, 0x1));
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));
		//If(seadpnxtheader==0x1)
		//judge seadatype(TODO)
		//else
		//goto fib table
		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(25, ofMatch20_seadpnxtheader, eidnxthdr_seacast));//register,packetin

		//register
		{
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x21));//register,packetin
			//not local goto fib table
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(23, ofMatch20_localmetadata, 0x11));//local
			//local packetin
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		}
		//deregister
		{
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x22));//register,packetin
			//not local goto fib table
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(20, ofMatch20_localmetadata, 0x11));//local
			//local packetin
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		}
		//If(SEAdp type==0x23||0x24||25||27||28) Packetin
		{
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x23));//join,packetin
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x24));//graft,packetin
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x27));//peer_join,packetin
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x28));//peer_graft,packetin
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x29));//peer_prune,packetin
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x25));//graft-ack,packetin
			//graft-ack not local goto fib table
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(7, ofMatch20_localmetadata, 0x11));//local
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		}
		//prune,packetin
		{
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x26));//prune,drop
			instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		}
		//data
		//if local,drop
		{
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x11));//register,packetin
			//not local goto fib table
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_localmetadata, 0x11));//register,packetin
			instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
		}
		//default goto table
		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));


		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return blockFlowRule;
	}

	private boolean allDefaultInstructionBlocksInstalled(DeviceId deviceId) {
		//log.debug("[multicast]allDefaultInstructionBlocksInstalled, instructionBlockInstalledCache.size({})={}.",deviceId,instructionBlockInstalledCache.size(deviceId));

		boolean instructionBlockInstalled = false;

		if (instructionBlockSentCache.size(deviceId) == 0) {
			//log.debug("[multicast]instructionBlockSentCache.size({}) == 0!",deviceId);
			return false;
		}
		instructionBlockInstalled = instructionBlockSentCache.contrains(instructionBlockInstalledCache, deviceId);
		//log.debug("[multicast]allDefaultInstructionBlocksInstalled instructionBlockInstalled:{}",instructionBlockInstalled);

		return instructionBlockInstalled;
	}

	private boolean allseacastdataInstructionBlocksInstalled(DeviceId deviceId) {
		//log.debug("[multicast]allInstructionBlocksInstalled, seacastdataiblockSentCache.size({})={}.",deviceId,seacastdataiblockSentCache.size(deviceId));

		boolean instructionBlockInstalled = false;

		if (seacastdataiblockSentCache.size(deviceId) == 0) {
			//log.debug("[multicast]allInstructionBlocksInstalled seacastdataiblockSentCache.size({}) == 0!",deviceId);
			return false;
		}
		instructionBlockInstalled = seacastdataiblockSentCache.contrains(seacastdataiblockInstalledCache, deviceId);
		//log.debug("[multicast]allInstructionBlocksInstalled instructionBlockInstalled:{}",instructionBlockInstalled);

		return instructionBlockInstalled;
	}

	private void mcastBuildSeacastEntries(DeviceId deviceId, String mcastEid, MFT mftinfo, String deviceipstr) {
		boolean ifiblockinstalled = false;
		FlowRule blockFlowRule = null;

		//////log.info("call buildSeacastDataInstructionsByMFIB,deviceid:{},mcastEid:{},time:{}\n",deviceId,mcastEid,System.currentTimeMillis());
		{
			blockFlowRule = buildSeacastDataInstructionsByMFIB(deviceId, SeacastTableID_for_Ipv6, mftinfo, 1, deviceipstr);
			seacastdataentrytobesenttableidmap.put(blockFlowRule, SeacastTableID_for_Ipv6);
			//////log.info("call buildSeacastDataInstructionsByMFIB1,deviceid:{},mcastEid:{},blockFlowRule:{}\n",deviceId,mcastEid,blockFlowRule);
			if (seacastdataiblockInstalledCache.contains(blockFlowRule) == false) {
				flowRuleService.applyFlowRules(blockFlowRule);
				seacastdataiblockSentCache.add(blockFlowRule);
				Set<MFT> mftinfolist = seacastdataentrytobesentmap.get(blockFlowRule);
				if (mftinfolist == null) {
					//log.debug("new SeacastDataInstruction SeacastTableID_for_Ipv6,deviceid:{},mcastEid:{}\n",deviceId,mcastEid);
					mftinfolist = new HashSet<MFT>();
					mftinfolist.add(mftinfo);
					seacastdataentrytobesentmap.put(blockFlowRule, mftinfolist);
				} else {
					mftinfolist.add(mftinfo);
				}
			} else
				ifiblockinstalled = true;
		}

		//////log.info("new SeacastDataInstruction over,deviceid:{},mcastEid:{},time:{}\n",deviceId,mcastEid,System.currentTimeMillis());

		if (ifiblockinstalled == false)
			return;
		if (ifusedeviceip == true) {
			if (ifiblockinstalled == true) {
				//log.debug("add data entries,SeacastTableID_for_Ipv6,deviceid:{},deviceip:{},mcastEid:{}\n",deviceId,deviceip,mcastEid);
				addOrRemoveSeacastDataEntry(Command.ADD, deviceId, SeacastTableID_for_Ipv6, blockFlowRule, deviceipstr, mftinfo);
			}
		} else {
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
								mftinfo.getOrSetStatus(2, 1);
								if (ifiblockinstalled == true) {
									//log.debug("add data entries,SeacastTableID_for_Ipv6,deviceid:{},mcastEid:{},ipv6Dst:{}\n",deviceId,mcastEid,ipv6Dst);
									addOrRemoveSeacastDataEntry(Command.ADD, deviceId, SeacastTableID_for_Ipv6, blockFlowRule, ipv6Dst, mftinfo);
								}
							}
						}
					}
				}
			}
		}
	}

	//DeviceListener for device off line
	private class InternalDeviceListener implements DeviceListener {
		@Override
		public void event(DeviceEvent event) {
			DeviceId deviceId = event.subject().id();
			//log.debug("[multicast][DeviceListener] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
			switch (event.type()) {
				case DEVICE_AVAILABILITY_CHANGED: {
					if (!deviceService.isAvailable(deviceId)) {
						executor.execute(() -> {
							log.debug("[multicast]device off line,deviceid:{}", deviceId);
							removeOldFlowRules(deviceId);
							//log.debug("[multicast]DeviceListener removeoldflowrules end...");

							instructionBlockSentCache.remove(deviceId);
							seacastdataiblockSentCache.remove(deviceId);
							instructionBlockInstalledCache.remove(deviceId);
							seacastdataiblockInstalledCache.remove(deviceId);

							flowEntrySentCache.remove(deviceId);
							tableSentCache.remove(deviceId);
							tableInstalledCache.remove(deviceId);
							dropInstuctionCache.remove(deviceId);

							setDefaultStatusByDeviceId(deviceId);
							//log.debug("[multicast]DeviceListener end...");
							//log.debug("[multicast] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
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
				case RULE_ADD_REQUESTED: {
					if (deviceId.toString().startsWith("pof")) {
						NodeId master = mastershipService.getMasterFor(deviceId);

						if (Objects.equals(local, master)) {
							switch (rule.type()) {
								case FlowRuleType.TABLE_MOD://flow table
								{
									//log.debug("[Multicast]TABLE_MOD addDefaultInstructionBlock deviceid:{},tableId:{},tableSentCache.contains(rule):{}\n",deviceId,tableId,tableSentCache.contains(rule));
									if (tableSentCache.contains(rule)) {
										tableInstalledCache.add(rule);
										//log.debug("[Multicast]allMulticastTablesInstalled({})={}, instructionBlockSentCache.size(deviceId)={} rule.tableId()={}.",deviceId,allMulticastTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId),rule.tableId());

										if (instructionBlockSentCache.size(deviceId) == 0) {
											executor.execute(() -> {
												addDefaultInstructionBlock(deviceId);
											});
										}
									} else {
										//log.debug("[Multicast]table wrong For Multicast App. deviceid={},rule.tableId()={},allMulticastTablesInstalled:{},instructionBlockSentCache.size(deviceId):{}",deviceId,rule.tableId(),allMulticastTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId));
									}
								}
								break;
								case FlowRuleType.INSTRUCTION_BLOCK_MOD://instruction block
								{

									//log.debug("INSTRUCTION_BLOCK_MOD deviceid:{},time:{}\n",deviceId,System.currentTimeMillis());
									executor.execute(() -> {
										if (instructionBlockSentCache.contains(rule)) {
											//log.debug("INSTRUCTION_BLOCK_MOD instructionBlockSentCache.contains\n");
											instructionBlockInstalledCache.add(rule);
											//instructionBlockSentCache.remove(rule);
											//需要的默认指令块全部添加完毕，则下发表项
											if (allDefaultInstructionBlocksInstalled(deviceId) && (!getProcessStatusByDeviceId(deviceId))) {
												//log.debug("INSTRUCTION_BLOCK_MOD call onDefaultBlocksAddedByDevice,add default entries\n");
												executor.execute(() -> {
													onDefaultBlocksAddedByDevice(deviceId);

													alreadyProcessedSetAdd(deviceId);
													//sendNeighborSEASWMsg(deviceId);
												});
											}
										}

										if (seacastdataiblockSentCache.contains(rule)) {
											//////log.info("INSTRUCTION_BLOCK_MOD seacastdataiblockSentCache.contains rule:{}\n",rule.id().value());
											seacastdataiblockInstalledCache.add(rule);
											if (true) {//if(allseacastdataInstructionBlocksInstalled(deviceId)){
												Set<MFT> mftinfolist = seacastdataentrytobesentmap.get(rule);
												int iblockmaptableid = seacastdataentrytobesenttableidmap.get(rule);
												if (mftinfolist == null)
													return;
												//////log.info("INSTRUCTION_BLOCK_MOD seacastdataiblockSentCache.contains rule:{},mftinfolist.size():{},iblockmaptableid:{}\n",rule.id().value(),mftinfolist.size(),iblockmaptableid);
												Iterator<MFT> it = mftinfolist.iterator();
												while (it.hasNext()) {
													MFT mftinfo = it.next();
													//////log.info("INSTRUCTION_BLOCK_MOD seacastdataiblockSentCache.contains rule:{},eid():{},iblockmaptableid:{}\n",rule.id().value(),mftinfo.getEid(),iblockmaptableid);
													if (mftinfo != null) {//&&(mftinfo.getStatus()==0)
														//mftinfo.setStatus(1);
														//prev ip,if prev ip == local ip,this is rp
														String deviceip = deviceipmap.get(deviceId);
														String previpstr = mftinfo.getOrSetPrevIp(1, null);

														if (ifusedeviceip == true) {
															//////log.info("INSTRUCTION_BLOCK_MOD seacastdataiblockSentCache.contains rule:{},mftinfolist.size():{},iblockmaptableid:{}\n",rule.id().value(),mftinfolist.size(),iblockmaptableid);
															////log.debug("usedeviceip INSTRUCTION_BLOCK_MOD SeacastTableID_for_Ipv6 call addSeacastDataEntry,add data entries,deviceId:{},deviceipstr:{},tableId:{},eid:{}\n",deviceId,deviceipstr,tableId,HexUtil.bytesToHexString(mftinfo.getEid()));
															//addSeacastDataEntry(deviceId, SeacastTableID_for_Ipv6, rule,isrp, deviceipstr, mftinfo);
															//log.debug("usedeviceip INSTRUCTION_BLOCK_MOD SeacastTableID_for_Vlan call addSeacastDataEntry,add data entries,deviceId:{},deviceipstr:{},tableId:{},eid:{}\n",deviceId,deviceipstr,tableId,HexUtil.bytesToHexString(mftinfo.getEid()));
															addOrRemoveSeacastDataEntry(Command.ADD, deviceId, iblockmaptableid, rule, deviceip, mftinfo);
															////log.debug("usedeviceip INSTRUCTION_BLOCK_MOD SeacastTableID_for_Qinq call addSeacastDataEntry,add data entries,deviceId:{},deviceipstr:{},tableId:{},eid:{}\n",deviceId,deviceipstr,tableId,HexUtil.bytesToHexString(mftinfo.getEid()));
															//addSeacastDataEntry(deviceId, SeacastTableID_for_Qinq, rule,isrp, deviceipstr, mftinfo);

														} else {
															addOrRemoveSeacastDataEntry(Command.ADD, deviceId, iblockmaptableid, rule, deviceip, mftinfo);

														}
														seacastdataentrytobesentmap.remove(rule);
													}
												}
											}
										}
									});
									break;
								}
								case FlowRuleType.FLOW_MOD://flow entry
								{
									TrafficSelector selector = rule.selector();
									int priority = rule.priority();

									if (isMulticastTable(tableId) == false)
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
			case ACTIVED: {
				if (deviceId.toString().startsWith("pof")) {

					if (Objects.equals(local, master)) {
						processDeviceRoleChangedFromSlaverToMaster(deviceId);
						//TODO
						//buildTable(deviceId);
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

			//log.debug("[multicast]InterfaceEvent : deviceId={}, event.type()={}, state={}.",deviceId,event.type(),state);

			if (!state) {
				//log.debug("[multicast]InternalInterfaceListener : state={}.",state);
				return;
			}

			switch (event.type()) {
				case INTERFACE_ADDED: {
					onInterfaceAddedOrRemoved(event.subject(), true);
				}
				break;
				case INTERFACE_UPDATED: {
					Interface oldIntf = event.prevSubject();
					Interface newIntf = event.subject();
					if (!newIntf.mac().equals(oldIntf.mac())) {//TODO6:should we ignore the change of mac...
						onInterfaceAddedOrRemoved(oldIntf, false);
						onInterfaceAddedOrRemoved(newIntf, true);
					}
					//log.debug("[multicast]INTERFACE_UPDATED");
				}
				break;
				case INTERFACE_REMOVED: {
					onInterfaceAddedOrRemoved(event.subject(), false);
					//log.debug("[multicast]INTERFACE_REMOVED");
				}
				break;
				default:
					break;
			}
		}
	}

	private class MulticastPacketProcessor implements PacketProcessor {

		@Override
		public void process(PacketContext context) {
			////log.debug("[multicast][MulticastPacketProcessor]SEANET Multicast app receive packet in MulticastPacketProcessor!");
			// Stop processing if the packet has been handled.

			if (context.isHandled()) {
				return;
			}
			//////log.info("[multicast][MulticastPacketProcessor]");
			InboundPacket pkt = context.inPacket();
			//ByteBuffer packetco = context.inPacket().unparsed();
			//byte bytes[] = new byte[packetco.remaining()];
			Ethernet ethPkt = pkt.parsed();
			DeviceId deviceId = pkt.receivedFrom().deviceId();
			if (!deviceId.toString().startsWith("pof")){
				return;
			}
			//if(!deviceService.isAvailable(deviceId)){
			//////log.info("deviceId{} is not available",deviceId);
			//return;
			//}
			if (ethPkt == null) {
				return;
			}
			//packetco.get(bytes, 0, bytes.length);
			//
			//String receivedString= HexUtil.bytesToHexString(bytes);
			//short ethtype = ethPkt.getEtherType();

			//log.info("[multicast][MulticastPacketProcessor]SEANET Multicast app deviceId{} receive packet in ,eth.getEtherType(){}",deviceId,ethPkt.getEtherType());

			// Bail if this is deemed to be a control packet.
			if (isControlPacket(ethPkt)) {
				//////log.info("[multicast][MulticastPacketProcessor] error");
				return;
			}

			short ethType = ethPkt.getEtherType();
			if (ethType != Ethernet.TYPE_IPV6) {
				//Don't process packet which is not IPv6 packet.
				//////log.info("[multicast][MulticastPacketProcessor] error");
				return;
			}

			//check: if the pkt is sent from multicast table
			Optional<TableId> tableId = pkt.table();
			TableId tableidd = tableId.get();
			int tableidInt = -1;
			if (tableId.isPresent()) {
				if (tableidd instanceof IndexTableId) {
					//////log.info("+++  pkt.table().get() = "+tableidd);
					IndexTableId tid = (IndexTableId) tableidd;
					tableidInt = tid.id().intValue();
					//log.info("+++  tableidInt = "+tableidInt);
					if (!((tableidInt == SeacastTableID_for_Ipv6) || (tableidInt == UDPTableID))) {
						return;
					}
					//////log.info("+++  tableidInt = "+tableidInt);
				}
			}

			IPv6 ipv6Pkt = (IPv6) ethPkt.getPayload();
			byte nextHdr = (byte) (ipv6Pkt.getNextHeader());
			//log.info("[multicast][MulticastPacketProcessor]nextHdr:{}",nextHdr);

			if (nextHdr == IPv6.PROTOCOL_UDP) {
				UDP udp = (UDP) ipv6Pkt.getPayload();
				int srcPort = udp.getSourcePort();
				int dstPort = udp.getDestinationPort();
				//////log.info("[multicast][MulticastPacketProcessor]SEANET Multicast app receive udp packet:"+srcPort+";dstPort:"+dstPort);
				if ((dstPort == SEAEP_SRCPORT) && ((srcPort == seaepGlobalPort) || (srcPort == seaepLevel1Port) || (srcPort == seaepLevel2Port) || (srcPort == seaepLevel3Port))) {
					byte[] udpPacket = udp.serialize();
					log.info("SEAEP response packet!udpPacket.length:{}",udpPacket.length);
					if ((udpPacket.length - 8) <= 0) {
						////log.info("SEAEP response packet,length error!");
						return;
					}
					byte[] sig = new byte[udpPacket.length - 8];
					System.arraycopy(udpPacket, 8, sig, 0, udpPacket.length - 8);
					//src ipv6
					byte[] srcIpv6Address = ipv6Pkt.getSourceAddress();
					String srcIpv6AddressToString = HexUtil.bytesToHexString(srcIpv6Address);
					//dst ipv6
					byte[] dstIpv6Address = ipv6Pkt.getDestinationAddress();
					String dstIpv6AddressToString = HexUtil.bytesToHexString(dstIpv6Address);
					seaepnum++;
					packetnum++;
					mcastSEAEPMsgHandler(sig, dstIpv6AddressToString, deviceId);
				} else if ((dstPort == SEASWINFO_COLLECTION_PORT) && (srcPort == SEASWINFO_COLLECTION_PORT)) {
					////log.info("SEASW info collection!");
					byte[] udpPacket = udp.serialize();
					byte[] sig = new byte[udpPacket.length - 8];
					System.arraycopy(udpPacket, 8, sig, 0, udpPacket.length - 8);
					//src ipv6
					byte[] srcIpv6Address = ipv6Pkt.getSourceAddress();
					String srcIpv6AddressToString = HexUtil.bytesToHexString(srcIpv6Address);
					//dst ipv6
					byte[] dstIpv6Address = ipv6Pkt.getDestinationAddress();
					String dstIpv6AddressToString = HexUtil.bytesToHexString(dstIpv6Address);
					mcastSEASWInfoCollectionMsgHandler(deviceId, dstIpv6AddressToString, srcIpv6AddressToString, sig);
				} else {
					//log.debug("[multicast][MulticastPacketProcessor]UDP packet which is not seacast packet!");
				}
			} else if (nextHdr == (byte) 0x99) {
				log.info("SEADP packet!");
				try {
					seacastMsgHandler(deviceId, tableidInt, ipv6Pkt, pkt, ethPkt, context);
					context.block();
					////log.info("SEADP packet:{}",context.isHandled());
				} catch (Exception e) {
					context.block();
					////log.info("seacastMsgHandler error:"+e);
				}
				return;
			} else {
				////log.debug("[multicast][MulticastPacketProcessor]IPv6 packet which is not SEANET packet!");
				//ipv6UnistHandler(context);
				return;
			}
		}

		// Indicates whether this is a control packet, e.g. LLDP, BDDP
		private boolean isControlPacket(Ethernet eth) {
			short type = eth.getEtherType();
			return type == Ethernet.TYPE_LLDP || type == Ethernet.TYPE_BSN;
		}

		private void seacastMsgHandler(DeviceId deviceId, int pktinTableId, IPv6 ipv6Pkt, InboundPacket pkt, Ethernet ethPkt, PacketContext context) {
			//log.info("[multicast][seacastMsgHandler]!vlan:{},mac:{}",ethPkt.getVlanID(),ethPkt.getSourceMAC().toString());
			//ConnectPoint connectPoint = context.inPacket().receivedFrom();
			//DeviceId deviceId = pkt.receivedFrom().deviceId();

			long inport = pkt.receivedFrom().port().toLong();

			//IPv6 ipv6Packet = (IPv6) ethPkt.getPayload();
			byte[] ipv6PacketByte = ipv6Pkt.serialize();

			//src ipv6
			byte[] srcIpv6Address = ipv6Pkt.getSourceAddress();
			String srcIpv6AddressToString = HexUtil.bytesToHexString(srcIpv6Address);
			//dst ipv6
			byte[] dstIpv6Address = ipv6Pkt.getDestinationAddress();
			String dstIpv6AddressToString = HexUtil.bytesToHexString(dstIpv6Address);

			//ip_header_protocol_type
			byte[] protocolType = {ipv6PacketByte[6]};
			String protocolTypeString = HexUtil.bytesToHexString(protocolType);
			byte[] idprotocol = {ipv6PacketByte[40]};
			String idprotocolString = HexUtil.bytesToHexString(idprotocol);

			//get the srcEid and dstEid
			byte[] srcEidByte = new byte[20];
			System.arraycopy(ipv6PacketByte, 44, srcEidByte, 0, 20);
			String srcEidByteHexString = HexUtil.bytesToHexString(srcEidByte);

			byte[] dstEidByte = new byte[20];
			System.arraycopy(ipv6PacketByte, 64, dstEidByte, 0, 20);
			String dstEidByteHexString = HexUtil.bytesToHexString(dstEidByte);

			int seacasttype = ipv6PacketByte[84];
			//get seacast_payload
			//String seacasttypeString = HexUtil.bytesToHexString(seacasttype);
			//get deviceip
			String deviceIp = deviceipmap.get(deviceId);
			log.info("*****deviceid:{},TableId:{},srcIP:{},dstIP:{},eid:{},seacasttype:{},deviceIp:{}******", deviceId, pktinTableId, srcIpv6AddressToString, dstIpv6AddressToString, dstEidByteHexString, Integer.toHexString(seacasttype), deviceIp);
			if (deviceIp == null) {
				Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
				for (Interface intf : intfs) {
					List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
					for (int i = 0; i < intfIpAddresses.size(); i++) {
						IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
						if (ipAddress.isIp6()) {
							Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
							String ipv6Dst = HexUtil.bytesToHexString(ip6Prefix.address().toOctets());
							//log.info("deviceid:{},ipv6Dst:{}",deviceId,ipv6Dst);
							if ((ifstaticdeviceipmap == false) || ((ifstaticdeviceipmap == true) && deviceipList.contains(ipv6Dst))) {
								deviceipmap.put(deviceId, ipv6Dst);
								deviceIp = ipv6Dst;
								//////log.info("deviceid:{},deviceip==null,set deviceip:{}",deviceId,deviceIp);
								//registerOrUnregisterRNAtrribute(deviceId,ipv6Dst,SEAEPMessage.REGISTER_TLV);
								break;
							}
						}
					}
				}
			}
			if (srcIpv6AddressToString.equals(deviceIp))
				return;
			/*
			if(System.currentTimeMillis()>(lastrecordtime+60*1000)){
				log.info("packetnum:{},{},{},{},{},{},{},{}, pre:{}s\n",packetnum,registerpacketnum,deregisterpacketnum,joinpacketnum,graftpacketnum,graftackpacketnum,packetoutnum,seaepnum,(System.currentTimeMillis()-lastrecordtime)/1000);
				lastrecordtime = System.currentTimeMillis();
				packetnum = registerpacketnum = deregisterpacketnum = joinpacketnum = graftpacketnum = graftackpacketnum = packetoutnum = seaepnum = 0;
				}
			else
				packetnum++;
			*/

			byte[] peerinfo = new byte[16];
			if (seacasttype == 0x27 || seacasttype == 0x28 || seacasttype == 0x29) {
				System.arraycopy(ipv6PacketByte, 88, peerinfo, 0, 16);
			}
			String peerinfoByteHexString = HexUtil.bytesToHexString(peerinfo);

			//register msg
			if (seacasttype == 0x21) {
				log.info("[multicast][seacastMsgHandler] seacasttype==0x21,Register*****");
				seacastRegisterMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
				registerpacketnum++;
			} else
				//deregister msg
				if (seacasttype == 0x22) {
					seacastDeRegisterMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					deregisterpacketnum++;
				} else
					//RN and LN can receive seacast join msg
					if (seacasttype == 0x23) {
						seacastJoinMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
						joinpacketnum++;
					} else
						//graft
						if (seacasttype == 0x24) {
							seacastGraftMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);

							//ipv6Packet.setSourceAddress(HexUtil.hexStringToBytes(deviceIp));
							graftpacketnum++;
						} else
							//graft ack
							if (seacasttype == 0x25) {
								//////log.info("[multicast][seacastMsgHandler] seacasttype==0x25,deviceid:{},eid:{},nxt ip:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString);
								seacastGraftACKMsgHandler(pktinTableId, inport, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
								graftackpacketnum++;
							} else
								//prune
								if (seacasttype == 0x26) {
									seacastPruneMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
								} else
									//peer_join
									if (seacasttype == 0x27) {
										log.info("[multicast][seacastMsgHandler] seacasttype==0x27,deviceid:{},eid:{},nxt ip:{},prev ip:{}", deviceId, dstEidByteHexString, srcIpv6AddressToString, dstIpv6AddressToString);
										seacastPeerJoinMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcEidByte, srcEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
										peer_joinpacketnum++;
									} else
										//peer_graft
										if (seacasttype == 0x28) {
											seacastPeerGraftMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
											peer_graftpacketnum++;
										} else
											//peer_prune
											if (seacasttype == 0x29) {
												seacastPeerPruneMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
											}
		}

		private void seacastRegisterMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			MST mst = eidmstmap.get(dstEidByteHexString);
			//msib has not existed
			if (mst == null) {
				log.info("deviceid:{},eid:{},msib has not existed", deviceId, dstEidByteHexString);
				MST newmst = new MST(deviceId, dstEidByteHexString, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
				eidmstmap.put(dstEidByteHexString, newmst);
				sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.REGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, RN_REGISTER);
			} else {
				////log.info("deviceid:{},eid:{},msib has existed,update due time",deviceId,dstEidByteHexString);
				mst.updateDue(System.currentTimeMillis() + sourceDueTime);
			}
		}

		private void seacastDeRegisterMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			MST mst = eidmstmap.get(dstEidByteHexString);
			//msib has not existed
			if (mst == null) {
				////log.info("deviceid:{},eid:{},msib has not existed",deviceId,dstEidByteHexString);
			} else {
				log.info("deviceid:{},eid:{},unregister source", deviceId, dstEidByteHexString);
				//unregister to seaep
				String rndeviceip = deviceipmap.get(mst.deviceid);
				////log.info("msib(eid:{},deviceid:{},deviceip:{}) register timeout,delete msib",eid,mst.deviceid,rndeviceip);
				sendSEAEPMsg(mst.deviceid, rndeviceip, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, rndeviceip, RNLN_SEAEP_TLV_VALUE_LEN, RN_REGISTER);

				//delete this eid's mfib
				deleteEntriesInMFIB(dstEidByteHexString);

				eidmstmap.remove(dstEidByteHexString);
			}
		}

		private void seacastJoinMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
			//Set<MFT> deviceidmftlist = deviceidmftmap.get(deviceId);
			boolean forwardjoin = false;
			boolean creategraft = false;
			int forwardTableId = forwardTableId_for_Ipv6;

			//if this eid has been in mfib,update time and send graft
			if (mftlist != null) {//&&deviceidmftlist!=null){
				forwardjoin = false;
				creategraft = true;
				Iterator<MFT> it = mftlist.iterator();
				while (it.hasNext()) {
					MFT mftinfo = it.next();
					if (mftinfo.getDeviceId().equals(deviceId)) {
						mftinfo.getOrSetTime(2, 1, System.currentTimeMillis());//jointime
						String previp = mftinfo.getOrSetPrevIp(1, null);
						graftSentmap.put(mftinfo, srcIpv6AddressToString);
						//This eid has been in mfib and this device is RN,update time and send graft
						if (previp.equals(deviceIp)) {
							////log.info("deviceid:{},eid:{},srcip:{},dstip:{},This eid has been in mfib,update time and send graft",deviceId,dstEidByteHexString,deviceIp,srcIpv6AddressToString);
							//createSeacastControlMsg(deviceId,dstEidByte,HexUtil.hexStringToBytes(deviceIp),srcIpv6Address,(byte)0x24);
							mcastRNControlJoinMsgHandler(pktinTableId, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
							//check rn
							if (checkSourceHeartBeat == true) {
								MST mst = eidmstmap.get(dstEidByteHexString);
								//log.info("deviceid:{},eid:{},mst:{}",deviceId,dstEidByteHexString,mst);
								//This eid source has not registered in mst,or this source has expired
								if (mst == null) {
									//log.info("deviceid:{},eid:{},This eid source has not registered in mst",deviceId,dstEidByteHexString);

									sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
									return;
								}
								if (mst.due < System.currentTimeMillis()) {
									////log.info("deviceid:{},eid:{}, this source has expired",deviceId,dstEidByteHexString);
									//return;
								}
								if (!deviceId.equals(mst.deviceid)) {
									////log.info("deviceid:{},eid:{},This eid source(in device:{}) has not registered in this device",deviceId,dstEidByteHexString,mst.deviceid);
									sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
									return;
								}
							}
							mftinfo.getOrSetTime(2, 1, System.currentTimeMillis());//jointime
							graftSentmap.put(mftinfo, srcIpv6AddressToString);
							return;
						} else {
							////log.info("deviceid:{},eid:{},srcip:{},This eid has been in mfib,update time and send join to prev ip:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,previp);
							//send join to prev ip
							createSeacastControlMsg(deviceId, ETHTableID, dstEidByte, srcIpv6Address, HexUtil.hexStringToBytes(previp), (byte) 0x23);
							return;
						}
					}
				}
			}
			//log.info("deviceid:{},eid:{},this eid has not been in this deviceid,dstIpv6AddressToString:{},deviceIp:{}",deviceId,dstEidByteHexString,dstIpv6AddressToString,deviceIp);
			{//this eid has not been in this deviceid
				//MST mst = eidmstmap.get(dstEidByteHexString);
				//join's dstip == this device,and has this eid's source
				if (dstIpv6AddressToString.equals(deviceIp)) {
					log.info("deviceid:{},eid:{},this is join's dstip", deviceId, dstEidByteHexString);
					mcastRNControlJoinMsgHandler(pktinTableId, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					return;
				} else {//join's dstip!=this device,forward join
					////log.info("deviceid:{},eid:{},this is join's not dstip and this eid is not in msib()",deviceId,dstEidByteHexString);
					forwardjoin = true;
					creategraft = false;
				}
			}
			if (forwardjoin == true) {
				forwardTableId = ETHTableID;
				log.info("deviceid:{},eid:{},srcip:{},dstip:{},forward join msg to Table:{}", deviceId, dstEidByteHexString, srcIpv6AddressToString, dstIpv6AddressToString, forwardTableId);
				sendTo(deviceId, forwardTableId, ByteBuffer.wrap(ethPkt.serialize()));
				//sendTo(deviceId,forwardTableId_for_Vlan,ByteBuffer.wrap(ethPkt.serialize()));
				//sendTo(deviceId,forwardTableId_for_Qinq,ByteBuffer.wrap(ethPkt.serialize()));
			}
			if (creategraft == true) {
				//create graft
				log.info("deviceid:{},eid:{},srcip:{},dstip:{},create graft msg", deviceId, dstEidByteHexString, dstIpv6AddressToString, srcIpv6AddressToString);
				createSeacastControlMsg(deviceId, ETHTableID, dstEidByte, dstIpv6Address, srcIpv6Address, (byte) 0x24);
			}
		}

		//just RN can receive join
		private void mcastRNControlJoinMsgHandler(int pktinTableId, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			if (checkSourceHeartBeat == true) {
				MST mst = eidmstmap.get(dstEidByteHexString);
				//This eid source has not registered in mst,or this source has expired
				if (mst == null) {
					log.info("deviceid:{},eid:{},This eid source has not registered in mst", deviceId, dstEidByteHexString);

					sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
					return;
				}
				if (mst.due < System.currentTimeMillis()) {
					//log.info("deviceid:{},eid:{}, this source has expired",deviceId,dstEidByteHexString);
					//return;
				}
				if (!deviceId.equals(mst.deviceid)) {
					log.info("deviceid:{},eid:{},This eid source(in device:{}) has not registered in this device", deviceId, dstEidByteHexString, mst.deviceid);

					sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
					return;
				}
			}
			/*
			//get deviceip
			String deviceIp = deviceipmap.get(deviceId);
			if(deviceIp==null){
				deviceipmap.put(deviceId,dstIpv6AddressToString);
				deviceIp = dstIpv6AddressToString;
				}*/

			Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
			Set<MFT> deviceidmftlist = deviceidmftmap.get(deviceId);
			//TODO:judge if is in SIB
			//mfib has not existed
			if (mftlist == null || deviceidmftlist == null) {
				MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, null, true, System.currentTimeMillis() + sourceDueTime);
				newmft.getOrSetTime(2, 1, System.currentTimeMillis());//jointime
				graftSentmap.put(newmft, srcIpv6AddressToString);
				if (mftlist == null) {
					mftlist = Collections.synchronizedSet(new HashSet<MFT>());
					mftlist.add(newmft);
					eidmftmap.put(dstEidByteHexString, mftlist);
				} else {
					mftlist.add(newmft);
				}
				if (deviceidmftlist == null) {
					deviceidmftlist = Collections.synchronizedSet(new HashSet<MFT>());
					deviceidmftlist.add(newmft);
					deviceidmftmap.put(deviceId, deviceidmftlist);
				} else {
					deviceidmftlist.add(newmft);
				}
			} else {
				//////log.info("dstEidByteHexString:{},seacasttypeString:{},mftlist.size():{}",idprotocolString,dstEidByteHexString,mftlist.size());
				//this eid has not been in mfib,create graft
				if (mftlist.size() == 0) {
					//////log.info("seacasttype==0x23,deviceid:{},eid:{},add nxt ip:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString);
					MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, null, true, System.currentTimeMillis() + sourceDueTime);
					mftlist.add(newmft);
					deviceidmftlist.add(newmft);
					newmft.getOrSetTime(2, 1, System.currentTimeMillis());//jointime
					graftSentmap.put(newmft, srcIpv6AddressToString);
				} else {
					Iterator<MFT> it = mftlist.iterator();
					while (it.hasNext()) {
						MFT mftinfo = it.next();
						if (mftinfo.getDeviceId().equals(deviceId)) {
							mftinfo.getOrSetTime(2, 1, System.currentTimeMillis());//jointime
							graftSentmap.put(mftinfo, srcIpv6AddressToString);
						}
					}
				}
			}
			int forwardTableId = ETHTableID;
			//create graft
			createSeacastControlMsg(deviceId, forwardTableId, dstEidByte, dstIpv6Address, srcIpv6Address, (byte) 0x24);
			//replySeacastControlMsg(deviceId,ethPkt,(byte)0x24);
		}

		private void seacastGraftMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
			Set<MFT> deviceidmftlist = deviceidmftmap.get(deviceId);
			//nodes has no mft,create mft
			if (mftlist == null || deviceidmftlist == null) {
				//////log.info("seacasttype==0x24,deviceid:{},dstEidByteHexString:{}",deviceId,dstEidByteHexString);
				if (mftlist == null) {
					mftlist = Collections.synchronizedSet(new HashSet<MFT>());
					eidmftmap.put(dstEidByteHexString, mftlist);
				}
				if (deviceidmftlist == null) {
					deviceidmftlist = Collections.synchronizedSet(new HashSet<MFT>());
					deviceidmftmap.put(deviceId, deviceidmftlist);
				}
			}
			log.info("seacasttype==0x24,deviceid:{},dstEidByteHexString:{},mftlist:{}", deviceId, dstEidByteHexString, mftlist.size());
			//set prev ip and send graft-ack
			Iterator<MFT> it = mftlist.iterator();
			boolean hasmftindevice = false;
			int forwardTableId = forwardTableId_for_Ipv6;
			while (it.hasNext()) {
				MFT mftinfo = it.next();
				//////log.info("seacasttype==0x24,deviceid:{},dstEidByteHexString:{},mftlist:{},mftinfo device:{}",deviceId,dstEidByteHexString,mftlist.size(),mftinfo.getDeviceId());
				if (mftinfo.getDeviceId().equals(deviceId)) {
					String previp = mftinfo.getOrSetPrevIp(1, null);
					if (previp == null) {
						mftinfo.getOrSetPrevIp(2, srcIpv6AddressToString);
					} else {
						if (!previp.equals(srcIpv6AddressToString)) {
							////log.info("deviceid:{},eid:{},srcIP:{},dstIP:{},previp:{},srcip!=previp,error",deviceId,dstEidByteHexString,deviceIp,srcIpv6AddressToString,mftlist.size(),previp);
							return;
						}
					}
					//update graft time
					mftinfo.getOrSetTime(2, 4, System.currentTimeMillis());
					hasmftindevice = true;
					////log.info("deviceid:{},eid:{},srcIP:{},dstIP:{},mftlist:{} send graft-ack",deviceId,dstEidByteHexString,deviceIp,srcIpv6AddressToString,mftlist.size());
					//send graft-ack
					createSeacastControlMsg(deviceId, ETHTableID, dstEidByte, HexUtil.hexStringToBytes(deviceIp), srcIpv6Address, (byte) 0x25);
					//replySeacastControlMsg(deviceId,ethPkt,(byte)0x25);
				}
			}
			//this eid has no mfts in this device
			if (hasmftindevice == false) {
				MFT newmft = new MFT(deviceId, dstEidByteHexString, srcIpv6AddressToString, null, System.currentTimeMillis() + sourceDueTime);
				mftlist.add(newmft);
				deviceidmftlist.add(newmft);
				//update graft time
				newmft.getOrSetTime(2, 4, System.currentTimeMillis());
				//send graft-ack
				//log.info("deviceid:{},eid:{},mftlist:{} send graft-ack",deviceId,dstEidByteHexString,mftlist.size());
				createSeacastControlMsg(deviceId, ETHTableID, dstEidByte, HexUtil.hexStringToBytes(deviceIp), srcIpv6Address, (byte) 0x25);
			}
			if (dstIpv6AddressToString.equals(deviceIp) == false) {
				log.info("deviceid:{},deviceip:{},dstIpv6Address:{},eid:{},mftlist:{},send graft", deviceId, deviceIp, HexUtil.bytesToHexString(dstIpv6Address), dstEidByteHexString, mftlist.size());
				//forward graft
				//sendTo(deviceId,forwardTableId,ByteBuffer.wrap(ethPkt.serialize()));
				createSeacastControlMsg(deviceId, ETHTableID, dstEidByte, HexUtil.hexStringToBytes(deviceIp), dstIpv6Address, (byte) 0x24);
			}
		}

		private void seacastGraftACKMsgHandler(int pktinTableId, long inport, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			short vlan = ethPkt.getVlanID();
			MacAddress srcmac = ethPkt.getSourceMAC();
			nxtipmacmap.put(srcIpv6AddressToString, srcmac);
			nxtipvlanmap.put(srcIpv6AddressToString, vlan);
			nxtipportmap.put(srcIpv6AddressToString, inport);
			Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
			Set<MFT> deviceidmftlist = deviceidmftmap.get(deviceId);
			if (mftlist == null || deviceidmftlist == null) {
				//////log.info("seacasttype==0x24,deviceid:{},eid({}) isn't in mft",deviceId,dstEidByteHexString);
				/*
				MFT newmft = new MFT(deviceId,dstEidByteHexString,deviceip,srcIpv6AddressToString);
				if(mftlist==null){
					mftlist = new HashSet<MFT>();
					mftlist.add(newmft);
					eidmftmap.put(dstEidByteHexString,mftlist);
					}
				else{
					mftlist.add(newmft);
					}
				if(deviceidmftlist==null){
					deviceidmftlist = new HashSet<MFT>();
					deviceidmftlist.add(newmft);
					deviceidmftmap.put(deviceId,deviceidmftlist);
					}
				else{
					deviceidmftlist.add(newmft);
					}
				mcastBuildSeacastEntries(deviceId,dstEidByteHexString,newmft,deviceip);
				*/
				return;
			}
			//log.info("[multicast][seacastMsgHandler] seacasttype==0x25,deviceid:{},eid:{},nxt ip:{},mftlist.size():{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,mftlist.size());
			//judge if existed mfts has entries of this eid and device
			Iterator<MFT> it = mftlist.iterator();
			while (it.hasNext()) {
				MFT mftinfo = it.next();
				//////log.info("[multicast][seacastMsgHandler] seacasttype==0x25,deviceid:{},mft deviceid:{},eid:{},nxt ip:{},mftlist.size():{},mftinfo.containsNxtIP(srcIpv6AddressToString):{}",deviceId,mftinfo.getDeviceId(),dstEidByteHexString,srcIpv6AddressToString,mftlist.size(),mftinfo.containsNxtIP(srcIpv6AddressToString));
				if (mftinfo.getDeviceId().equals(deviceId)) {
					graftSentmap.remove(mftinfo);
					//this nxtip has not been in mfib,add nxt ip
					if (mftinfo.containsNxtIP(srcIpv6AddressToString) == -1) {
						//log.info("[multicast][seacastMsgHandler] seacasttype==0x25");
						mftinfo.getOrSetTime(2, 2, System.currentTimeMillis());//GraftACKTime
						mftinfo.addOrRemoveNxtIP(1, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
						mcastBuildSeacastEntries(deviceId, dstEidByteHexString, mftinfo, deviceIp);
						sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.REGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
					} else {
						//this nxtip has been in mfib,update time
						//////log.info("[multicast][seacastMsgHandler] seacasttype==0x25 update nxtip due time");
						mftinfo.addOrRemoveNxtIP(1, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
					}
					return;
				}
			}
			//this device has no entries of this eid,add
			log.info("seacasttype==0x25,deviceid:{},eid({} isn't in mft", deviceId, dstEidByteHexString);
			MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
			mftlist.add(newmft);
			deviceidmftlist.add(newmft);
			graftSentmap.remove(newmft);
			newmft.getOrSetTime(2, 2, System.currentTimeMillis());//GraftACKTime
			mcastBuildSeacastEntries(deviceId, dstEidByteHexString, newmft, deviceIp);
		}

		private void seacastPruneMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
			if (mftlist == null) {
				//////log.info("seacasttype==0x26,eid({}) isn't in mft",dstEidByteHexString);
				return;
			}
			int forwardTableId = forwardTableId_for_Ipv6;
			////log.info("deviceid:{},eid:{},remove nxt ip:{},mftlist size:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,mftlist.size());
			Iterator<MFT> it = mftlist.iterator();
			while (it.hasNext()) {
				MFT mftinfo = it.next();
				if (mftinfo.getDeviceId().equals(deviceId)) {
					////log.info("deviceid:{},eid:{},remove nxt ip:{},nxt ip num:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,mftinfo.getNxtIPNum());

					int nxtipsize = mftinfo.addOrRemoveNxtIP(2, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
					////log.info("deviceid:{},eid:{},remove nxt ip:{},nxt ip num:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,nxtipsize);
					if (nxtipsize == 0) {

						try {
							it.remove();
						} catch (Exception e) {
							////log.info("remove error:"+e);
						}
						if (ifusedeviceip == true) {
							////log.info("deviceid:{},eid:{},remove data entries,\n",deviceId,dstEidByteHexString);
							addOrRemoveSeacastDataEntry(Command.REMOVE, deviceId, SeacastTableID_for_Ipv6, buildDropInstructionBlock(deviceId), deviceIp, mftinfo);
							mftinfo.getOrSetTime(2, 1, 0L);//JoinTime
							mftinfo.getOrSetTime(2, 2, 0L);//GraftACKTime
							mftinfo.getOrSetTime(2, 3, 0L);//FlowmodTime

							//////log.info("remove data entries,deviceid:{}\n",deviceId,dstEidByteHexString);
							MST mst = eidmstmap.get(dstEidByteHexString);
							//////log.info("deviceid:{},eid:{},mst:{},remove data entries\n",deviceId,dstEidByteHexString,mst);
							if ((mst == null) || (mst != null && !deviceId.equals(mst.getDeviceId())))
								sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
						}
						//////log.info("deviceid:{},eid:{}remove data entries\n",deviceId,dstEidByteHexString);
						//this eid has no mft
						if (mftlist.size() == 0)
							eidmftmap.remove(dstEidByteHexString);

						String previp = mftinfo.getOrSetPrevIp(1, null);
						////log.info("deviceid:{},eid:{},previp:{},forward prune\n",deviceId,dstEidByteHexString,previp);
						//forward prune
						if (deviceIp.equals(previp) == false)
							createSeacastControlMsg(deviceId, ETHTableID, dstEidByte, HexUtil.hexStringToBytes(deviceIp), HexUtil.hexStringToBytes(previp), (byte) 0x26);


						//////log.info("deviceid:{},eid:{},remove data entries\n",deviceId,dstEidByteHexString);
						//delete mft in device
						Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
						if (devicemftlist == null)
							return;
						//////log.info("seacasttype==0x26,deviceid:{},eid:{},remove nxt ip:{},devicemftlist:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,devicemftlist.size());
						//remove mft in devicelist
						Iterator<MFT> devicemftit = devicemftlist.iterator();
						while (devicemftit.hasNext()) {
							MFT devicemftinfo = devicemftit.next();
							if (mftinfo.equals(devicemftinfo)) {
								try {
									devicemftit.remove();
								} catch (Exception e) {
									////log.info("remove error:"+e);
								}
								//////log.info("seacasttype==0x26,deviceid:{},eid:{},remove devicemftlist nxt ip:{},devicemftlist:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,devicemftlist.size());
							}
						}
						if (devicemftlist == null)
							deviceidmftmap.remove(deviceId);

						//sendControlMsg(deviceId,pkt,ethPkt,connectPoint,(byte)0x26);
					} else
						mcastBuildSeacastEntries(deviceId, dstEidByteHexString, mftinfo, deviceIp);
				}
			}
			//////log.info("seacasttype==0x26,deviceid:{},eid:{},remove nxt ip:{},mftlist size:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,eidmftmap.get(dstEidByteHexString).size());
		}

		private void mcastSEASWInfoCollectionMsgHandler(DeviceId deviceId, String localIP, String msgSrcIpv6AddressToString, byte[] sig) {
			try {
				////log.info("sig:{}",sig);
				int point = 0;
				byte requestorresponse = sig[point];
				point += SEASWINFO_COLLECTION_Message.TYPE_LEN;
				byte msgtype = sig[point];
				point += SEASWINFO_COLLECTION_Message.MSGTYPE_LEN;
				byte high = sig[point];
				point += 1;
				byte low = sig[point];
				point += 1;
				int swnum = (int) high << 8;
				swnum += low;
				//point +=SEASWINFO_COLLECTION_Message.SEASWNUM_LEN;
				//log.info("requestorresponse:{},msgtype:{},swnum:{},point:{}",requestorresponse,msgtype,swnum,point);
				if (requestorresponse == SEASWINFO_COLLECTION_Message.REQUEST_TYPE) {
					byte[] nas = null;
					switch (msgtype) {
						case SEASWINFO_COLLECTION_Message.REQUEST_TREE_TYPE:
							nas = Arrays.copyOfRange(sig, point, point + swnum * (SEASWINFO_COLLECTION_Message.NA_LEN + SEASWINFO_COLLECTION_Message.EID_LEN));
							break;
						default:
							nas = Arrays.copyOfRange(sig, point, point + swnum * SEASWINFO_COLLECTION_Message.NA_LEN);
							break;
					}
					////log.info("requestorresponse:{},msgtype:{},swnum:{},point:{},nas:{}",requestorresponse,msgtype,swnum,point,HexUtil.bytesToHexString(nas));
					sendSEASWInfoMsg(deviceId, localIP, msgSrcIpv6AddressToString, msgtype, swnum, nas);
				}

			} catch (Exception e) {
				////log.info("mcastSEASWInfoCollectionMsgHandler error:"+e);
			}
		}

		private void mcastSEAEPMsgHandler(byte[] sig, String localIpv6AddressToString, DeviceId deviceId) {
			try {
				int point = 0;
				byte type = sig[point];
				point += SEAEPMessage.TYPE_LEN;
				////log.info("mcastSEAEPMsgHandler type:{}",type);
				if (type == SEAEPMessage.RESOLVE_RESP_TLV) {
					byte status = sig[point];
					point += SEAEPMessage.STATUS_LEN;
					if (SEAEP_useCID) {
						byte querytype = sig[point];
						point += SEAEPMessage.QUERYTYPE_LEN;
					}
					byte format = sig[point];
					point += SEAEPMessage.FORMAT_LEN;
					byte more = sig[point];
					point += SEAEPMessage.PADDING_LEN;
					byte[] requestIDBytes = Arrays.copyOfRange(sig, point, point + SEAEPMessage.REQUESTID_LEN);
					point += SEAEPMessage.REQUESTID_LEN;

					byte[] timestampBytes = Arrays.copyOfRange(sig, point, point + SEAEPMessage.TIMESTAMP_LEN);
					String timestamp = HexUtil.bytesToHexString(timestampBytes);
					point += SEAEPMessage.TIMESTAMP_LEN;

					//num
					byte high = sig[point];
					point += 1;
					byte low = sig[point];
					point += 1;
					int eidNaNum = (int) high << 8;
					eidNaNum += low;
					//byte[] eidnasbyte = Arrays.copyOfRange(sig, point, point+eidNaNum*(SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN));
					//String eidnas= HexUtil.bytesToHexString(eidnasbyte);
					//Collection existedvalues = deviceipmap.values();
					log.info("type:{},requestIDBytes:{},status:{},eidNaNum:{}",type,HexUtil.bytesToHexString(requestIDBytes),status,eidNaNum);
					for (int i = 0; i < eidNaNum; i++) {
						byte[] eidnabyte = Arrays.copyOfRange(sig, point, point + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN);
						String eidna = HexUtil.bytesToHexString(eidnabyte);
						point += SEAEPMessage.EID_LEN;

						if (SEAEP_useCID) {
							point += SEAEPMessage.CID_LEN;
						}

						String na = eidna.substring(40);
						log.info("eidna[{}]:{}",i,eidna);
						point += SEAEPMessage.NA_LEN;
						if (SEAEP_useCID && format == 1) {//结果中包含TAG
							byte[] tlvlenbyte = Arrays.copyOfRange(sig, point, point + SEAEPMessage.TLV_LEN);
							byte tlvlenhigh = tlvlenbyte[0];
							byte tlvlenlow = tlvlenbyte[1];
							int tlvlen = (int) high << 8;
							tlvlen += low;
							point += tlvlen;
						}

						if ((ifstaticdeviceipmap == true) && !deviceipList.contains(na)) {//if(!existedvalues.contains(na)){
							////log.info("send deregister");
							sendSEAEPMsg(deviceId, localIpv6AddressToString, SEAEPMessage.DEREGISTER_TLV, EMPTYEID160, na, RNABILITY_SEAEP_TLV_VALUE_LEN, RN_ABILITY_REGISTER);
						}
					}
				} else {//register/deregister
					byte[] requestIDBytes = Arrays.copyOfRange(sig, point, point + SEAEPMessage.REQUESTID_LEN);
					String requestIDBytesStr = HexUtil.bytesToHexString(requestIDBytes);
					point += SEAEPMessage.REQUESTID_LEN;
					byte status = sig[point];
					point += SEAEPMessage.STATUS_LEN;
					//byte[] timestamp = HexUtil.bytesToHexString(sig, point, SEAEPMessage.TIMESTAMP_LEN);
					//log.info("type:{},requestIDBytes:{},status:{},registerwaitingmap size:{},unregisterwaitingmap size:{}",type,requestIDBytesStr,status,registerwaitingmap.size(),unregisterwaitingmap.size());
					if (status == 1) {//success
						if (type == SEAEPMessage.REGISTER_RESP_TLV) {
							nnnmc.seanet.multicast3.SEAEPRegisterTLV registerinfo = registerwaitingmap.get(requestIDBytesStr);//EMPTYEID160
							log.info("register success!registerinfo.deviceId:{},registerinfo.na:{},registerinfo.eid:{},registerinfo.tlv_value_len:{}",registerinfo.deviceId,registerinfo.na,registerinfo.eid,registerinfo.tlv_value_len);
							sendSEAEPMsg(registerinfo.deviceId,registerinfo.na, SEAEPMessage.RESOLVE_TLV,registerinfo.eid, registerinfo.na,registerinfo.tlv_value_len,registerinfo.tlv_value);
							//sendSEAEPMsg(registerinfo.deviceId,registerinfo.na, SEAEPMessage.RESOLVE_TLV,EMPTYEID160, registerinfo.na,registerinfo.tlv_value_len,registerinfo.tlv_value);
							registerwaitingmap.remove(requestIDBytesStr);
						}
						if (type == SEAEPMessage.DEREGISTER_RESP_TLV) {
							//SEAEPUnRegisterTLV unregisterinfo = unregisterwaitingmap.get(requestIDBytesStr);
							//sendSEAEPMsg(unregisterinfo.deviceId,unregisterinfo.na, SEAEPMessage.RESOLVE_TLV,unregisterinfo.eid, unregisterinfo.na,unregisterinfo.tlv_value_len,unregisterinfo.tlv_value);
							unregisterwaitingmap.remove(requestIDBytesStr);
						}
						if (type == SEAEPMessage.RESOLVE_RESP_TLV) {
						}

					} else if (status == 0) {//fail
						if (type == SEAEPMessage.REGISTER_RESP_TLV) {
							nnnmc.seanet.multicast3.SEAEPRegisterTLV registerinfo = registerwaitingmap.get(requestIDBytesStr);
							log.info("register fail!registerinfo.deviceId:{},registerinfo.na:{},registerinfo.eid:{},registerinfo.tlv_value_len:{}",registerinfo.deviceId,registerinfo.na,registerinfo.eid,registerinfo.tlv_value_len);
							sendSEAEPMsg(registerinfo.deviceId, registerinfo.na, SEAEPMessage.REGISTER_TLV, registerinfo.eid, registerinfo.na, registerinfo.tlv_value_len, registerinfo.tlv_value);
							registerwaitingmap.remove(requestIDBytesStr);
						}
						if (type == SEAEPMessage.DEREGISTER_RESP_TLV) {
							nnnmc.seanet.multicast3.SEAEPUnRegisterTLV unregisterinfo = unregisterwaitingmap.get(requestIDBytesStr);
							sendSEAEPMsg(unregisterinfo.deviceId, unregisterinfo.na, SEAEPMessage.DEREGISTER_TLV, unregisterinfo.eid, unregisterinfo.na, unregisterinfo.tlv_value_len, unregisterinfo.tlv_value);
							unregisterwaitingmap.remove(requestIDBytesStr);
						}
					}
				}
			} catch (Exception e) {
				////log.info("mcastSEAEPMsgHandler error:"+e);
			}
		}

		private void seacastPeerJoinMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcEidByte, String srcEidByteHexString, byte[] peerinfo, String peerinfoByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			log.info("BN_or_DN's RN,deviceIp:{},deviceId:{},isBNRN:{},isDNRN:{}", deviceIp,deviceId.toString(),BN_RN_List.contains(deviceId.toString()),DN_RN_List.contains(deviceId.toString()));
			int forwardTableId = forwardTableId_for_Ipv6;
			if (DN_RN_List.contains(deviceId.toString())) {
				Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
				boolean forwardjoin = false;
				boolean creategraft = false;
				boolean ifpeerinfo_nxtip = false;
				//if this eid has been in mfib
				if (mftlist != null) {
					forwardjoin = false;
					creategraft = true;
					Iterator<MFT> it = mftlist.iterator();
					while (it.hasNext()) {
						MFT mftinfo = it.next();
						if (mftinfo.getDeviceId().equals(deviceId)) {
							//if peerinfo has been in nxt_ip_list,update time,save UE info and send graft
							if (mftinfo.containsNxtIP(peerinfoByteHexString) == 0) {
								ifpeerinfo_nxtip = true;
								mcastDNRNControlJoinMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString, ifpeerinfo_nxtip);
							}
							//if peerinfo is not in nxt_ip_list,create......
							else {
								ifpeerinfo_nxtip = false;
								mcastDNRNControlJoinMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString, ifpeerinfo_nxtip);
							}
						}
					}
				}
				//if this eid is not in mfib
				else {
					MST mst = eidmstmap.get(dstEidByteHexString);
					//if this eid has been in mst,create graft
					if (mst != null) {
						if (mst.deviceid.equals(deviceId)) {
							forwardjoin = false;
							creategraft = true;
							log.info("This eid:{} is in mSib", dstEidByteHexString);
						} else {
							forwardjoin = true;
							creategraft = false;
						}
					}
					//if this eid is not in mst,send to FIB or drop
					else {
						if (dstIpv6AddressToString.equals(deviceIp)) {
							log.info("Drop this packet");
						} else {
							forwardjoin = true;
							creategraft = false;
						}
					}
				}


				if (forwardjoin == true) {
					forwardTableId = ETHTableID;
					log.info("deviceid:{},eid:{},srcip:{},dstip:{},forward peer_join msg to Table:{}", deviceId, dstEidByteHexString, srcIpv6AddressToString, dstIpv6AddressToString, forwardTableId);
					sendTo(deviceId, forwardTableId, ByteBuffer.wrap(ethPkt.serialize()));
				}
				if (creategraft == true) {
					log.info("deviceid:{},eid:{},srcip:{},dstip:{},create peer_graft msg", deviceId, dstEidByteHexString, deviceIp, srcIpv6AddressToString);
					createSeacastControlMsg(deviceId, ETHTableID, dstEidByte, HexUtil.hexStringToBytes(deviceIp), srcIpv6Address, (byte) 0x28);
				}
			}
			if(BN_RN_List.contains(deviceId.toString())){
				log.info("deviceid:{},deviceIp:{},dstip:{},forward join msg", deviceId, deviceIp, dstIpv6AddressToString);
				if (dstIpv6AddressToString.equals(deviceIp)) {
					IPv6 ipv6pkt = (IPv6) ethPkt.getPayload();
					forwardPeerMsg(deviceId,deviceIp,ethPkt,ipv6pkt);
					//sendTo(deviceId, forwardTableId, ByteBuffer.wrap(new_ethPkt));
					log.info("this is BN RN,deviceid:{},eid:{},srcip:{},dstip:{},forward peer_join msg to Table:{}", deviceId, dstEidByteHexString, srcIpv6AddressToString, dstIpv6AddressToString, forwardTableId);
				}
			}
		}

		private void mcastDNRNControlJoinMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] peerinfo, String peerinfoByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString, boolean ifpeerinfo_nxtip) {
			if (checkSourceHeartBeat == true) {
				MST mst = eidmstmap.get(dstEidByteHexString);
				//This eid source has not registered in mst,or this source has expired
				if (mst == null) {
					log.info("deviceid:{},eid:{},This eid source has not registered in mst", deviceId, dstEidByteHexString);
					sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
					return;
				}
				if (mst.due < System.currentTimeMillis()) {
					//log.info("deviceid:{},eid:{}, this source has expired",deviceId,dstEidByteHexString);
				}
				if (!deviceId.equals(mst.deviceid)) {
					log.info("deviceid:{},eid:{},This eid source(in device:{}) has not registered in this device", deviceId, dstEidByteHexString, mst.deviceid);
					sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
					return;
				}
			}
			Set<MFT> mftList = eidmftmap.get(dstEidByteHexString);
			Set<MFT> devicemftList = deviceidmftmap.get(deviceId);
			if (mftList == null || devicemftList == null) {
				MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, peerinfoByteHexString, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
				newmft.getOrSetTime(2, 1, System.currentTimeMillis());//peerjointime
				graftSentmap.put(newmft, srcIpv6AddressToString);
				if (mftList == null) {
					mftList = Collections.synchronizedSet(new HashSet<MFT>());
					mftList.add(newmft);
					eidmftmap.put(dstEidByteHexString, mftList);
				} else {
					mftList.add(newmft);
				}
				if (devicemftList == null) {
					devicemftList = Collections.synchronizedSet(new HashSet<MFT>());
					devicemftList.add(newmft);
					deviceidmftmap.put(deviceId, devicemftList);
				} else {
					devicemftList.add(newmft);
				}
			} else {
				Iterator<MFT> mftListit = mftList.iterator();
				while (mftListit.hasNext()) {
					MFT mft = mftListit.next();
					if (mft.getDeviceId().equals(deviceId)) {
						if (ifpeerinfo_nxtip) {
							if (devicemftList.contains(mft)) {
								devicemftList.remove(mft);
							}
							mft.addOrRemoveNxtIP(1, peerinfoByteHexString, System.currentTimeMillis() + joinDueTime);
							mft.addOrRemoveUeinfo(1, srcIpv6AddressToString, System.currentTimeMillis() + joinDueTime);
							graftSentmap.put(mft, peerinfoByteHexString);
							devicemftList.add(mft);
						} else {
							mftList.remove(mft);
							MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, peerinfoByteHexString, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
							newmft.getOrSetTime(2, 1, System.currentTimeMillis());
							newmft.addOrRemoveNxtIP(1, peerinfoByteHexString, System.currentTimeMillis() + joinDueTime);
							newmft.addOrRemoveUeinfo(1, srcIpv6AddressToString, System.currentTimeMillis() + joinDueTime);
							mftList.add(newmft);
							devicemftList.add(newmft);
							graftSentmap.put(mft, peerinfoByteHexString);
							mcastBuildSeacastEntries(deviceId, dstEidByteHexString, newmft, deviceIp);
						}
					}
				}
			}
		}

		private void seacastPeerGraftMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] peerinfo, String peerinfoByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			if (BN_RN_List.contains(deviceId.toString())) {
				MST mst = eidmstmap.get(dstEidByteHexString);
				//msib has not existed
				if (mst == null) {
					log.info("deviceid:{},eid:{},msib has not existed", deviceId, dstEidByteHexString);
					MST newmst = new MST(deviceId, dstEidByteHexString, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
					eidmstmap.put(dstEidByteHexString, newmst);
					sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.REGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, RN_REGISTER);
				}
				else{
					mst.updateDue(System.currentTimeMillis() + sourceDueTime);

				}
				log.info("forward graft to UE");
				sendTo(deviceId, forwardTableId_for_Ipv6 , ByteBuffer.wrap(ethPkt.serialize()));
			}
		}


		private void seacastPeerPruneMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] peerinfo, String peerinfoByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			if (BN_RN_List.contains(deviceId.toString())) {
				IPv6 ipv6pkt = (IPv6) ethPkt.getPayload();
				forwardPeerMsg(deviceId,deviceIp,ethPkt,ipv6pkt);
				return;
			}
			if (DN_RN_List.contains(deviceId.toString())) {
				int forwardTableId = ETHTableID;
				Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
				if (mftlist == null) {
					return;
				}
				Iterator<MFT> it = mftlist.iterator();
				while (it.hasNext()) {
					MFT mftinfo = it.next();
					if (mftinfo.getDeviceId().equals(deviceId)) {
						it.remove();
						addOrRemoveSeacastDataEntry(Command.REMOVE, deviceId, SeacastTableID_for_Ipv6, buildDropInstructionBlock(deviceId), deviceIp, mftinfo);
						eidmstmap.remove(dstEidByteHexString);
						sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
						Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
						if (devicemftlist == null) {
							deviceidmftmap.remove(deviceId);
						}
						Iterator<MFT> devicemftit = devicemftlist.iterator();
						while (devicemftit.hasNext()) {
							MFT devicemftinfo = devicemftit.next();
							if (mftinfo.equals(devicemftinfo)) {
								try {
									devicemftit.remove();
								} catch (Exception e) {
									log.info("remove error:" + e);
								}
							}
						}
					}
				}
			}
		}

		}

		private int isLocalIP(DeviceId deviceId, String cmpip) {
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

								if (cmpip.equalsIgnoreCase(ipv6Dst)) {
									//log.debug("[multicast][isLocalIP] localip {} == cmpip {}......",ipv6Dst,cmpip);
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
			boolean ret = (tableId == SeacastTableID_for_Ipv6) || (tableId == UDPTableID);
			return ret;
		}

		/*
		 * When the switch is online, if you need to rebuild the table, you must first query all flowRules corresponding to the table,
		 * and then delete them. In this case, you can rebuild the table.
		 */
		private void removeOldFlowRules(DeviceId deviceId, int tableId) {
			//log.debug("[multicast][removeOldFlowRules] flowEntrySentCache Table{}, {} flowEntrySentCache {}!",tableId,deviceId,flowEntrySentCache.size(deviceId));
			Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);

			if ((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
				for (FlowRule flowRule : entryRemoveSet) {
					//log.debug("[multicast][removeOldFlowRules] before rebuild the Table{}, {} removeFlowRules {}!",tableId,deviceId,flowRule);
					flowRuleService.removeFlowRules(flowRule);
				}

			} else {
				//log.debug("[multicast][removeOldFlowRules] {} The original table {} is empty, no need to delete entries",deviceId,tableId);
			}
		}

		private void removeOldFlowRules(DeviceId deviceId) {
			try {
				//seacast
				//log.debug("[multicast][removeOldFlowRules] delete seacast entry");
				removeOldFlowRules(deviceId, SeacastTableID_for_Ipv6);
				//packetin
				//log.debug("[multicast][removeOldFlowRules] delete packetin entry");
				removeOldFlowRules(deviceId, UDPTableID);
			} catch (Exception e) {
				log.error(e.getMessage(), e);
			}
		}

		private Interface getOUTPort(DeviceId deviceId, IpAddress dstIpAddress) {

			//if (ribService == null){
			//log.debug("[multicast][getOUTPort] ribService is null!");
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

			Interface egressInterface = null;
			Host host = hostService.getHostsByIp(dstIpAddress).stream().findFirst().orElse(null);
			//////log.info("deviceId:{},dstIpAddress:{},host:{}",deviceId,dstIpAddress,host);
			if ((host != null) && (host.mac() != null)) {
				HostLocation hl = host.location();
				if (hl != null) {
					DeviceId hldeviceid = hl.deviceId();
					//////log.info("deviceId:{},dstIpAddress:{},hldeviceid:{}",deviceId,dstIpAddress,hldeviceid);
					if (deviceId.equals(hldeviceid)) {
						PortNumber portNumber = hl.port();
						Set<Interface> egressInterfacelist = interfaceService.getInterfacesByPort(hl);
						for (Interface intf : egressInterfacelist) {
							egressInterface = intf;
						}
						//////log.info("deviceId:{},dstIpAddress:{},port:{},mac:{},vlan:{}",deviceId,dstIpAddress,portNumber.toLong(),host.mac(),host.vlan().id());
						return egressInterface;
					}
				}

			}

			//dstip is not host
			//Interface egressInterface=null;
			Optional<RibEntry> route = ribService.longestPrefixMatch(deviceId, dstIpAddress);
			final IpAddress dstIpAddressFinal = dstIpAddress;
			//////log.info("deviceId:{},dstIpAddress:{},route:{}",deviceId,dstIpAddress,route);
			if (route.isPresent() && (route.get().nextHop() != null)) {
				host = hostService.getHostsByIp(route.get().nextHop()).stream().findFirst().orElse(null);
				if (host.mac() != null) {
					HostLocation hl = host.location();
					if (hl != null) {
						DeviceId deviceid = hl.deviceId();
						PortNumber portNumber = hl.port();
						Set<Interface> egressInterfacelist = interfaceService.getInterfacesByPort(hl);
						for (Interface intf : egressInterfacelist) {
							egressInterface = intf;
						}
						//////log.info("deviceId:{},dstIpAddress:{},port:{},mac:{},vlan:{}",deviceId,dstIpAddress,portNumber.toLong(),host.mac(),host.vlan().id());
					}

				} else if (host == null || host.mac() == null) {
					////log.info("dstIpAddress:{},host==null || host.mac() ==null",dstIpAddress.toString());
					hostService.startMonitoringIp(dstIpAddress);
					return null;
				}
			} else {
				egressInterface = interfaceService.getInterfaces()
						.stream()
						.filter(intf -> intf.connectPoint().deviceId().equals(deviceId) && (intf.ipAddressesList()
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


		private MacAddress getNexthopMacAddress(DeviceId deviceId, IpAddress dstIpAddress, Interface in_egressInterface) {
			//////log.info("getNexthopMacAddress:{}",in_egressInterface);
			if (!deviceService.isAvailable(deviceId)) {
				//log.debug("deviceId{} is not available",deviceId);
				return null;
			}
			if (ribService == null) {
				//log.debug("ribService is null!");
				return null;
			}

			Optional<RibEntry> route = ribService.longestPrefixMatch(deviceId, dstIpAddress);
			final IpAddress dstIpAddressFinal = dstIpAddress;
			//////log.info("device {},dstip {}",deviceId,dstIpAddress.toString());

			if (route.isPresent()) {
				MacAddress nexthopMacAddress = null;
				Interface egressInterface = null;
				if (in_egressInterface == null) {
					if (route.get().nextHop() == null) {
						egressInterface = interfaceService.getInterfaces()
								.stream()
								.filter(intf -> intf.connectPoint().deviceId().equals(deviceId) && (intf.ipAddressesList()
										.stream()
										.anyMatch(intfIp -> intfIp.subnetAddress().contains(dstIpAddress))))
								.findFirst().orElse(null);
					} else {
						egressInterface = interfaceService.getInterfaces()
								.stream()
								.filter(intf -> intf.connectPoint().deviceId().equals(deviceId) && (intf.ipAddressesList()
										.stream()
										.anyMatch(intfIp -> intfIp.subnetAddress().contains(route.get().nextHop()))))
								.findFirst().orElse(null);
					}
				} else {
					egressInterface = in_egressInterface;
					//if(egressInterface!=null)
					//return egressInterface.mac();
				}

				if (egressInterface != null) {
					//////log.info("egressInterface!=null {} {}",deviceId,dstIpAddress.toString());
					boolean isDirectLink = false;
					for (InterfaceIpAddress iip : egressInterface.ipAddressesList()) {
						////log.debug("[multicast][getNexthopMacAddress]egressInterface!=null {} iip:{} {}",deviceId,iip.ipAddress().toString(),dstIpAddress.toString());
						if (iip.subnetAddress().contains(dstIpAddress)) {
							isDirectLink = true;
							break;
						}
					}
					//////log.info("device:{},dstip:{},isDirectLink:{}",deviceId,dstIpAddress.toString(),isDirectLink);

					if (isDirectLink) {
						Interface nextHopInterfaceOfOtherDevice = interfaceService.getInterfacesByIp(route.get().nextHop())
								.stream()
								.filter(intf -> !intf.connectPoint().deviceId().equals(deviceId))
								.findFirst().orElse(null);

						if (nextHopInterfaceOfOtherDevice != null) {
							//pofsw
							nexthopMacAddress = nextHopInterfaceOfOtherDevice.mac();
							log.info("nextHopInterfaceOfOtherDevice!=null,device {},dstip{},nexthopMacAddress:{}", deviceId, dstIpAddress.toString(), nexthopMacAddress.toStringNoColon());
						} else {
							//gw but not POFSW
							Host host = hostService.getHostsByIp(dstIpAddress).stream().findFirst().orElse(null);
							if (host == null) {
								////////log.info("dstIpAddress:{},host==null",dstIpAddress.toString());
							} else if (host.mac() == null) {
								////log.info("dstIpAddress:{},host.mac()==null",dstIpAddress.toString());
							}
							if (host == null || host.mac() == null) {
								////log.info("dstIpAddress:{},host==null || host.mac() ==null",dstIpAddress.toString());
								hostService.startMonitoringIp(dstIpAddress);
								return null;
							} else {
								nexthopMacAddress = host.mac();
								log.info("nexthopMacAddress:{}", nexthopMacAddress.toStringNoColon());
							}
						}
					} else {
						log.info("isDirectLink==false,device {},dstip{}", deviceId, dstIpAddress.toString());
						Interface nextHopInterface = interfaceService.getInterfacesByIp(route.get().nextHop()).stream().findFirst().orElse(null);
						if (nextHopInterface != null) {
							//log.debug("nextHopInterface!=null dstIpAddress:{}",dstIpAddress);
							//pofsw
							nexthopMacAddress = nextHopInterface.mac();
						} else {
							//gw but not POFSW
							Host host = hostService.getHostsByIp(route.get().nextHop()).stream().findFirst().orElse(null);
							log.info("nextHopInterface==null dstIpAddress:{}", dstIpAddress);
							if (host == null || host.mac() == null) {
								hostService.startMonitoringIp(route.get().nextHop());
							} else {
								nexthopMacAddress = host.mac();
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
			packetoutnum++;
		}

		private void sendTo(DeviceId deviceId, int tableId, ByteBuffer packet) {
			////log.info("deviceId:{},tableid:{}",deviceId,tableId);
			TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
			InstructionTreatment instructionTreatment = new InstructionTreatment();

			instructionTreatment.addInstruction(new OFInstructionGotoTable(tableId));

			trafficTreatmentBuilder.extension(instructionTreatment, deviceId);

			packetService.emit(new DefaultOutboundPacket(deviceId, trafficTreatmentBuilder.build(), packet));
			packetoutnum++;
		}

		private void sendPacketOutMsgToTable(DeviceId deviceId, int forwardTableId, byte[] srcIp, byte[] dstIp, byte ipNextHeaderType, byte[] seadpPayload) {
			log.info("forwardTableId:{},srcIp:{},dstIp:{}", forwardTableId, HexUtil.bytesToHexString(srcIp), HexUtil.bytesToHexString(dstIp));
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

			//int tableid = forwardTableId_for_Ipv6;
			//////log.info("deviceId:{},tableid:{},srcIp:{},dstIp:{}",deviceId,tableid,HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
			sendTo(deviceId, forwardTableId, ByteBuffer.wrap(eth.serialize()));
			//sendTo(deviceId,forwardTableId_for_Vlan,ByteBuffer.wrap(eth.serialize()));
			//sendTo(deviceId,forwardTableId_for_Qinq,ByteBuffer.wrap(eth.serialize()));
		}

		private void sendPacketOutMsg(DeviceId deviceId, MacAddress in_srcMac, byte[] srcIp, MacAddress in_dstMac, byte[] dstIp, short vlan, byte ipNextHeaderType, byte[] seadpPayload) {
			//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
			Interface outport = null;
			MacAddress srcMac = null;
			MacAddress dstMac = null;
			if (in_srcMac == null) {
				try {
					log.info("srcIp:{},dstIp:{}", HexUtil.bytesToHexString(srcIp), HexUtil.bytesToHexString(dstIp));
					InetAddress srcIpInetAddress = InetAddress.getByAddress(srcIp);
					IpAddress srcIpAddress = IpAddress.valueOf(srcIpInetAddress);
					Interface egressInterface = interfaceService.getInterfacesByIp(srcIpAddress).stream().findFirst().orElse(null);
					if (egressInterface != null) {
						srcMac = egressInterface.mac();
						log.info("get srcMac ok {}", srcMac.toStringNoColon());
					} else {
						log.info("can't get srcmac {}", dstIp);
						return;
					}
				} catch (UnknownHostException e) {
					log.info("can't get srcmac {}", srcIp);
					e.printStackTrace();
					return;
				}
			}

			if (in_dstMac == null) {
				try {
					log.info("srcIp:{},dstIp:{}", HexUtil.bytesToHexString(srcIp), HexUtil.bytesToHexString(dstIp));
					InetAddress dstIpInetAddress = InetAddress.getByAddress(dstIp);
					IpAddress dstIpAddress = IpAddress.valueOf(dstIpInetAddress);
					outport = getOUTPort(deviceId, dstIpAddress);
					log.info("outport:{}", outport);
					if (outport != null) {
						log.info("srcIp:{},dstIp:{}", HexUtil.bytesToHexString(srcIp), HexUtil.bytesToHexString(dstIp));
						dstMac = getNexthopMacAddress(deviceId, dstIpAddress, outport);//outport.mac();
						log.info("get dstmac ok {}", dstMac.toStringNoColon());
					} else {
						log.info("can't get dstmac {}", HexUtil.bytesToHexString(dstIp));
						return;
					}
				} catch (UnknownHostException e) {
					log.info("can't get dstmac {}", HexUtil.bytesToHexString(dstIp));
					e.printStackTrace();
					return;
				}
			}

			//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
			Ethernet eth = new Ethernet();
			eth.setDestinationMACAddress(dstMac);
			eth.setSourceMACAddress(srcMac);
			eth.setEtherType(Ethernet.TYPE_IPV6);
			if (vlan == -1) {
				if (outport.vlan().id() != Ethernet.VLAN_UNTAGGED)
					eth.setVlanID(outport.vlan().id());
			} else {
				eth.setVlanID(vlan);
			}
			log.info("srcIp:{},dstIp:{}", HexUtil.bytesToHexString(srcIp), HexUtil.bytesToHexString(dstIp));

			IPv6 ipv6 = new IPv6();
			ipv6.setSourceAddress(srcIp);
			ipv6.setDestinationAddress(dstIp);
			ipv6.setHopLimit((byte) 255);
			ipv6.setNextHeader(ipNextHeaderType);

			ipv6.setPayload(new Data(seadpPayload));
			eth.setPayload(ipv6);

			sendTo(eth, outport.connectPoint());
		}

		private void sendUDPPacketOutMsgToTable(DeviceId deviceId, int tableid, MacAddress in_srcMac, byte[] srcIp, MacAddress in_dstMac, byte[] dstIp, byte hopLimit, short vlan, UDP udpPayload) {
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
			sendTo(deviceId, tableid, ByteBuffer.wrap(eth.serialize()));

			//sendTo(eth, outport.connectPoint());
		}

		private void sendUDPPacketOutMsg(DeviceId deviceId, MacAddress in_srcMac, byte[] srcIp, MacAddress in_dstMac, byte[] dstIp, short vlan, UDP udpPayload) {
			//////log.info("srcIp:{},dstIp:{}",HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
			Interface outport = null;
			MacAddress srcMac = null;
			MacAddress dstMac = null;
			if (in_srcMac == null) {
				try {
					InetAddress srcIpInetAddress = InetAddress.getByAddress(srcIp);
					IpAddress srcIpAddress = IpAddress.valueOf(srcIpInetAddress);
					Interface egressInterface = interfaceService.getInterfacesByIp(srcIpAddress).stream().findFirst().orElse(null);
					if (egressInterface != null) {
						srcMac = egressInterface.mac();
						//////log.info("get srcMac ok {}",srcMac.toStringNoColon());
					} else {
						////log.info("can't get srcmac {}",HexUtil.bytesToHexString(srcIp));
						return;
					}
				} catch (UnknownHostException e) {
					////log.info("can't get srcmac {}",HexUtil.bytesToHexString(srcIp));
					e.printStackTrace();
					return;
				}
			}

			if (in_dstMac == null) {
				try {
					InetAddress dstIpInetAddress = InetAddress.getByAddress(dstIp);
					IpAddress dstIpAddress = IpAddress.valueOf(dstIpInetAddress);
					outport = getOUTPort(deviceId, dstIpAddress);
					if (outport != null) {
						dstMac = getNexthopMacAddress(deviceId, dstIpAddress, outport);//outport.mac();
						//////log.info("get dstmac ok {}",dstMac.toStringNoColon());
						if (dstMac == null) {
							////log.info("can't get dstmac {}",HexUtil.bytesToHexString(dstIp));
							return;
						}
					} else {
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
			if (vlan == -1) {
				if (outport.vlan().id() != Ethernet.VLAN_UNTAGGED)
					eth.setVlanID(outport.vlan().id());
			} else {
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

		private void createSeacastControlMsg(DeviceId deviceId, int forwardTableId, byte[] mcastEid, byte[] srcIp, byte[] dstIp, byte ControlType) {
			log.info("eid:{},srcIp:{},dstIp:{},ControlType:{}", HexUtil.bytesToHexString(mcastEid), HexUtil.bytesToHexString(srcIp), HexUtil.bytesToHexString(dstIp), Integer.toHexString(ControlType));
			byte[] dstseadpdata = new byte[EID_HEADER_LEN + SEACAST_LEN];
			dstseadpdata[0] = EIDPROTO_SEADP;
			dstseadpdata[1] = (byte) EID_HEADER_LEN;
			System.arraycopy(mcastEid, 0, dstseadpdata, 24, 20);
			dstseadpdata[4 + 40] = ControlType;
			//if(SeacastTableType == OFTableType.OF_MM_TABLE)
			//sendPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,IPPROTO_EID,dstseadpdata);
			//else
			sendPacketOutMsgToTable(deviceId, forwardTableId, srcIp, dstIp, IPPROTO_EID, dstseadpdata);
			//sendPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,IPPROTO_EID,dstseadpdata);
			//////log.info("eid:{},ControlType:{},dstseadpdata:{}",mcastEid,ControlType,dstseadpdata);
		}

		private void createSeacastControlMsg(DeviceId deviceId, int forwardTableId, byte[] srcEid, byte[] mcastEid, byte[] srcIp, byte[] dstIp, byte ControlType) {
			log.info("srcEid:{},dstEid:{},srcIp:{},dstIp:{},ControlType:{}", HexUtil.bytesToHexString(srcEid), HexUtil.bytesToHexString(mcastEid), HexUtil.bytesToHexString(srcIp), HexUtil.bytesToHexString(dstIp), Integer.toHexString(ControlType));
			byte[] dstseadpdata = new byte[EID_HEADER_LEN + SEACAST_LEN];
			dstseadpdata[0] = EIDPROTO_SEADP;
			dstseadpdata[1] = (byte) EID_HEADER_LEN;
			System.arraycopy(srcEid, 0, dstseadpdata, 4, 20);
			System.arraycopy(mcastEid, 0, dstseadpdata, 24, 20);
			dstseadpdata[4 + 40] = ControlType;
			if (ControlType == (byte) 0x27) {
				log.info("This device:{} is BN_RN,create peer_join msg.srcEid:{},dstEid:{}", deviceId, HexUtil.bytesToHexString(srcEid), HexUtil.bytesToHexString(mcastEid));
				String deviceIp = deviceipmap.get(deviceId);
				System.arraycopy(HexUtil.hexStringToBytes(deviceIp), 0, dstseadpdata, 48, 16);
				sendPacketOutMsgToTable(deviceId, forwardTableId, srcIp, dstIp, IPPROTO_EID, dstseadpdata);
			}
		}

		private void createSeacastControlMsg(DeviceId deviceId, Ethernet request, byte ControlType) {
			IPv6 requestIp = (IPv6) request.getPayload();

			byte[] srcseadpdata = requestIp.getPayload().serialize();

			byte[] dstseadpdata = new byte[srcseadpdata.length];
			System.arraycopy(srcseadpdata, 0, dstseadpdata, 0, srcseadpdata.length);
			dstseadpdata[4 + 40] = ControlType;
			sendPacketOutMsg(deviceId, request.getDestinationMAC(), requestIp.getDestinationAddress(), request.getSourceMAC(), requestIp.getSourceAddress(), request.getVlanID(), (byte) 0x99, dstseadpdata);
			//////log.info("srcseadpdata.length:{},ControlType:{},dstseadpdata:{}",srcseadpdata.length,ControlType,dstseadpdata);
		}

		private void replySeacastControlMsg(DeviceId deviceId, Ethernet request, byte ControlType) {
			IPv6 requestIp = (IPv6) request.getPayload();

			byte[] srcseadpdata = requestIp.getPayload().serialize();

			byte[] dstseadpdata = new byte[srcseadpdata.length];
			System.arraycopy(srcseadpdata, 0, dstseadpdata, 0, srcseadpdata.length);
			dstseadpdata[4 + 40] = ControlType;
			sendPacketOutMsg(deviceId, request.getDestinationMAC(), requestIp.getDestinationAddress(), request.getSourceMAC(), requestIp.getSourceAddress(), request.getVlanID(), (byte) 0x99, dstseadpdata);
			//////log.info("srcseadpdata.length:{},ControlType:{},dstseadpdata:{}",srcseadpdata.length,ControlType,dstseadpdata);
		}

		private byte[] serializeRegisterSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
			int totalLen = SEAEPMessage.TYPE_LEN + SEAEPMessage.REQUESTID_LEN + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN + SEAEPMessage.LEVEL_LEN + SEAEPMessage.TTL_LEN + SEAEPMessage.FLAG_LEN + SEAEPMessage.TIMESTAMP_LEN + SEAEPMessage.TLV_LEN + tlv_value_len;
			ByteArrayOutputStream baos = new ByteArrayOutputStream(totalLen);
			try {
				baos.write(type);
				baos.write(requestIDBytes);
				baos.write(HexUtil.hexStringToBytes(eid));
				if (SEAEP_useCID) {
					baos.write(SEAEP_EMPTYCID);
				}
				baos.write(HexUtil.hexStringToBytes(na));
				baos.write(level);
				baos.write(ttl);
				baos.write(moveFlag);
				String timestamp = Long.toHexString((System.currentTimeMillis()) / 1000);
				baos.write(HexUtil.hexStringToBytes(timestamp));
				int tlvnum = 0;
				if (HexUtil.byteArrayToInt(tlv_value_len) > 0) {
					tlvnum = 1 + 1 + tlv_value_len;
					baos.write(HexUtil.hexStringToBytes(HexUtil.int2HexString(tlvnum, 4)));
					baos.write(MCASTNODE_ATTRIBUTE_KEY);
					baos.write(tlv_value_len);
					baos.write(tlv_value);
				} else {
					tlvnum = 0;
					baos.write(HexUtil.hexStringToBytes(HexUtil.int2HexString(tlvnum, 4)));
				}
			} catch (Exception e) {
				////log.info("error {}",e);
				e.printStackTrace();
				return null;
			}
			return baos.toByteArray();
		}

		private byte[] serializeUnRegisterSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
			int totalLen = SEAEPMessage.TYPE_LEN + SEAEPMessage.FLAG_LEN + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN + SEAEPMessage.TIMESTAMP_LEN;
			ByteArrayOutputStream baos = new ByteArrayOutputStream(totalLen);
			try {
				baos.write(type);
				baos.write(requestIDBytes);

				if (SEAEP_useCID) {
					baos.write(SEAEPMessage.PAD_NA);
				} else {
					baos.write(moveFlag);
				}
				baos.write(HexUtil.hexStringToBytes(eid));
				if (SEAEP_useCID) {
					baos.write(SEAEP_EMPTYCID);
				}
				baos.write(HexUtil.hexStringToBytes(na));
				String timestamp = Long.toHexString((System.currentTimeMillis()) / 1000);
				baos.write(HexUtil.hexStringToBytes(timestamp));
			} catch (Exception e) {
				////log.info("error {}",e);
				e.printStackTrace();
				return null;
			}
			return baos.toByteArray();
		}

		private byte[] serializeUnRegisterEIDNAsSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
			int totalLen = SEAEPMessage.TYPE_LEN + SEAEPMessage.FLAG_LEN + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN + SEAEPMessage.TIMESTAMP_LEN;
			ByteArrayOutputStream baos = new ByteArrayOutputStream(totalLen);
			try {
				baos.write(type);
				baos.write(requestIDBytes);
				baos.write(moveFlag);
				baos.write(1);
				baos.write(HexUtil.hexStringToBytes(na));
				String timestamp = Long.toHexString((System.currentTimeMillis()) / 1000);
				baos.write(HexUtil.hexStringToBytes(timestamp));
			} catch (Exception e) {
				////log.info("error {}",e);
				e.printStackTrace();
				return null;
			}
			return baos.toByteArray();
		}

		private byte[] serializeResolveSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
			int totalLen = SEAEPMessage.TYPE_LEN + SEAEPMessage.REQUESTID_LEN + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN + SEAEPMessage.LEVEL_LEN + SEAEPMessage.TTL_LEN + SEAEPMessage.FLAG_LEN + SEAEPMessage.TIMESTAMP_LEN + SEAEPMessage.TLV_LEN + tlv_value_len;
			ByteArrayOutputStream baos = new ByteArrayOutputStream(totalLen);
			try {
				baos.write(type);
				baos.write((byte) 0);
				if (SEAEP_useCID) {
					baos.write(SEAEPMessage.QUERYTYPE_IP_BY_EID);
				}

				int tlvnum = 0;
				if (HexUtil.byteArrayToInt(tlv_value_len) > 0) {
					tlvnum = 1 + 1 + tlv_value_len;
				}
				baos.write(HexUtil.hexStringToBytes(HexUtil.int2HexString(tlvnum, 4)));
				baos.write(requestIDBytes);
				baos.write(HexUtil.hexStringToBytes(eid));
				if (SEAEP_useCID) {
					baos.write(SEAEP_EMPTYCID);
				}
				String timestamp = Long.toHexString((System.currentTimeMillis()) / 1000);
				baos.write(HexUtil.hexStringToBytes(timestamp));
				if (HexUtil.byteArrayToInt(tlv_value_len) > 0) {
					baos.write(MCASTNODE_ATTRIBUTE_KEY);
					baos.write(tlv_value_len);
					baos.write(tlv_value);
				}
			} catch (Exception e) {
				////log.info("error {}",e);
				e.printStackTrace();
				return null;
			}
			return baos.toByteArray();
		}

		private byte[] getSEAEPRequestID() {
			String requestIDString = UUID.randomUUID().toString().substring(0, 4);
			return requestIDString.getBytes();
		}

		private int getSEAEPDelayParameterToLevel(int ttl) {
			if (ttl < 10)
				return -1;
			else if (ttl >= 10 && ttl < 50)
				return 3;
			else if (ttl >= 50 && ttl < 100)
				return 2;
			else
				return 1;
		}

		private void createSEAEPMsg(DeviceId deviceId, byte[] srcIp, byte[] dstIp, int src_port, int dst_port, byte type, byte[] requestIDBytes, String eid, String na, int level, int ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
			////log.info("requestIDBytes:{},type:{},eid:{},srcIp:{},dstIp:{},srcport:{},dstport:{},level:{},na:{}",HexUtil.bytesToHexString(requestIDBytes),type,eid,HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp),src_port,dst_port,level,na);
			UDP udpmsg = new UDP();

			udpmsg.setSourcePort​(src_port);
			udpmsg.setDestinationPort​(dst_port);
			udpmsg.resetChecksum();

			//int level = getSEAEPDelayParameterToLevel(delayParameter);
			byte[] seaepdata = null;
			if (type == SEAEPMessage.RESOLVE_TLV) {
				seaepdata = serializeResolveSEAEP(type, requestIDBytes, eid, na, (byte) level, (byte) SEAEP_TTL, moveFlag, tlv_value_len, tlv_value);
			} else if (type == SEAEPMessage.REGISTER_TLV)
				seaepdata = serializeRegisterSEAEP(type, requestIDBytes, eid, na, (byte) level, (byte) SEAEP_TTL, moveFlag, tlv_value_len, tlv_value);
			else if (type == SEAEPMessage.DEREGISTER_TLV)
				seaepdata = serializeUnRegisterSEAEP(type, requestIDBytes, eid, na, (byte) level, (byte) SEAEP_TTL, moveFlag, tlv_value_len, tlv_value);
				//byte[] seaepdata = serializeRegisterSEAEP(type,requestIDBytes,eid,HexUtil.ipv62HexString(na).substring(0, 32),(byte)level,(byte)SEAEP_TTL,moveFlag,tlv_value_len,tlv_value);
			else if (type == (byte) 119)
				seaepdata = serializeUnRegisterEIDNAsSEAEP(type, requestIDBytes, eid, na, (byte) level, (byte) SEAEP_TTL, moveFlag, tlv_value_len, tlv_value);
			udpmsg.setPayload(new Data(seaepdata));
			//sendUDPPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,udpmsg);
			sendUDPPacketOutMsgToTable(deviceId, ETHTableID, null, srcIp, null, dstIp, (byte) 255, (short) -1, udpmsg);
			//sendUDPPacketOutMsgToTable(deviceId,forwardTableId_for_Vlan,null,srcIp,null,dstIp,(byte) 255,(short)-1,udpmsg);
			//sendUDPPacketOutMsgToTable(deviceId,forwardTableId_for_Qinq,null,srcIp,null,dstIp,(byte) 255,(short)-1,udpmsg);
		}

		private void sendSEAEPMsg(DeviceId deviceId, String localIP, byte type, String eid, String na, byte tlv_value_len, byte tlv_value) {
			if (ifsendseaepmsg == false)
				return;
			if (na == null || localIP == null)
				return;

			String seaepnodena = seaepGlobalNA;
			int seaepnodeport = seaepGlobalPort;

			for (byte i = SEAEP_LEVEL_BEGIN; i <= SEAEP_LEVEL_END; i++) {
				switch (i) {
					case 1: {
						seaepnodena = seaepLevel1NA;
						seaepnodeport = seaepLevel1Port;
					}
					break;
					case 2: {
						seaepnodena = seaepLevel2NA;
						seaepnodeport = seaepLevel2Port;
					}
					break;
					case 3: {
						seaepnodena = seaepLevel3NA;
						seaepnodeport = seaepLevel3Port;
					}
					break;
					default: {
						seaepnodena = seaepGlobalNA;
						seaepnodeport = seaepGlobalPort;
					}
					break;
				}
				byte[] requestID = getSEAEPRequestID();
				if (type == SEAEPMessage.REGISTER_TLV) {
					nnnmc.seanet.multicast3.SEAEPRegisterTLV newregister = new nnnmc.seanet.multicast3.SEAEPRegisterTLV(deviceId, requestID, eid, na, i, SEAEP_TTL, (byte) SEAEP_MOVEFLAG, tlv_value_len, tlv_value);
					registerwaitingmap.put(HexUtil.bytesToHexString(requestID), newregister);
				}
				if (type == SEAEPMessage.DEREGISTER_TLV) {
					nnnmc.seanet.multicast3.SEAEPUnRegisterTLV newunregister = new nnnmc.seanet.multicast3.SEAEPUnRegisterTLV(deviceId, requestID, (byte) 0, eid, na);
					unregisterwaitingmap.put(HexUtil.bytesToHexString(requestID), newunregister);
				}

				createSEAEPMsg(deviceId, HexUtil.hexStringToBytes(localIP), HexUtil.hexStringToBytes(seaepnodena), SEAEP_SRCPORT, seaepnodeport, type, requestID, eid, na, i, SEAEP_TTL, (byte) SEAEP_MOVEFLAG, tlv_value_len, tlv_value);
			}
		}

		private void createSEASWInfoMsg(DeviceId deviceId, String localIP, String dstIP, byte[] payload) {
			////log.info("localIP:{},dstIP:{}", localIP, dstIP);
			UDP udpmsg = new UDP();

			udpmsg.setSourcePort​(SEASWINFO_COLLECTION_PORT);
			udpmsg.setDestinationPort​(SEASWINFO_COLLECTION_PORT);
			udpmsg.resetChecksum();

			udpmsg.setPayload(new Data(payload));

			sendUDPPacketOutMsgToTable(deviceId, forwardTableId_for_Ipv6, null, HexUtil.hexStringToBytes(localIP), null, HexUtil.hexStringToBytes(dstIP), (byte) 255, (short) -1, udpmsg);
		}

		private int getSEASWEntryNum(String swna) {
			int swnum = 0;
			if (!deviceipmap.containsValue(swna))
				return swnum;
			Set<DeviceId> deviceids = deviceipmap.keySet();
			for (Iterator<DeviceId> deviceiditerator = deviceids.iterator(); deviceiditerator.hasNext(); ) {
				DeviceId deviceid = deviceiditerator.next();
				String devicena = (String) deviceipmap.get(deviceid);
				if (devicena.equals(swna)) {
					swnum = flowEntrySentCache.size(deviceid);
					return swnum;
				}
			}
			return swnum;
		}

		private void sendSEASWInfoMsg(DeviceId deviceId, String localIP, String dstIP, byte requesttype, int swnum, byte[] swnas) {
			int point = 0;
			////log.info("swnas:{}",HexUtil.bytesToHexString(swnas));
			byte[] seaswinfo = new byte[SEASWINFO_COLLECTION_Message.TYPE_LEN + SEASWINFO_COLLECTION_Message.MSGTYPE_LEN + SEASWINFO_COLLECTION_Message.SEASWNUM_LEN + swnum * (SEASWINFO_COLLECTION_Message.SEASWIP_LEN + SEASWINFO_COLLECTION_Message.ENTRYNUM_LEN)];
			seaswinfo[point] = SEASWINFO_COLLECTION_Message.RESPONSE_TYPE;
			point += SEASWINFO_COLLECTION_Message.TYPE_LEN;
			seaswinfo[point] = requesttype;
			point += SEASWINFO_COLLECTION_Message.MSGTYPE_LEN;
			seaswinfo[point + 0] = (byte) ((swnum >> 8) & 0xFF);
			seaswinfo[point + 1] = (byte) (swnum & 0xFF);
			point += SEASWINFO_COLLECTION_Message.SEASWNUM_LEN;
			//log.info("seaswinfo:{}",HexUtil.bytesToHexString(seaswinfo));

			for (int i = 0; i < swnum; i++) {
				byte[] naeidbyte = null;
				if (requesttype == SEASWINFO_COLLECTION_Message.REQUEST_TREE_TYPE)
					naeidbyte = Arrays.copyOfRange(swnas, i * (SEASWINFO_COLLECTION_Message.NA_LEN + SEASWINFO_COLLECTION_Message.EID_LEN), (i + 1) * (SEASWINFO_COLLECTION_Message.NA_LEN + SEASWINFO_COLLECTION_Message.EID_LEN));
				else
					naeidbyte = Arrays.copyOfRange(swnas, i * SEASWINFO_COLLECTION_Message.NA_LEN, (i + 1) * SEASWINFO_COLLECTION_Message.NA_LEN);
				String naeid = HexUtil.bytesToHexString(naeidbyte);
				//////log.info("na:{}",na);

				switch (requesttype) {
					case SEASWINFO_COLLECTION_Message.REQUEST_ENTRYNUM_TYPE:
						//seasw ip
						System.arraycopy(naeidbyte, 0, seaswinfo, point, SEASWINFO_COLLECTION_Message.SEASWIP_LEN);
						//////log.info("swnas:{}",HexUtil.bytesToHexString(seaswinfo));
						point += SEASWINFO_COLLECTION_Message.SEASWIP_LEN;

						//seasw entry num
						int swentrynum = getSEASWEntryNum(naeid);
						//log.info("deviceId:{},naeid:{},swentrynum:{}",deviceId,naeid,swentrynum);
						seaswinfo[point + 0] = (byte) ((swentrynum >> 24) & 0xFF);
						seaswinfo[point + 1] = (byte) ((swentrynum >> 16) & 0xFF);
						seaswinfo[point + 2] = (byte) ((swentrynum >> 8) & 0xFF);
						seaswinfo[point + 3] = (byte) (swentrynum & 0xFF);
						////log.info("na:{},swentrynum:{}",naeid,swentrynum);
						point += SEASWINFO_COLLECTION_Message.ENTRYNUM_LEN;
						break;
					case SEASWINFO_COLLECTION_Message.REQUEST_TREE_TYPE:
						byte[] nabyte = new byte[SEASWINFO_COLLECTION_Message.SEASWIP_LEN];
						byte[] eidbyte = new byte[SEASWINFO_COLLECTION_Message.EID_LEN];

						System.arraycopy(naeid, 0, nabyte, 0, SEASWINFO_COLLECTION_Message.SEASWIP_LEN);
						System.arraycopy(naeid, SEASWINFO_COLLECTION_Message.SEASWIP_LEN, eidbyte, 0, SEASWINFO_COLLECTION_Message.EID_LEN);

						String na = HexUtil.bytesToHexString(nabyte);
						String eid = HexUtil.bytesToHexString(eidbyte);

						//seasw ip
						System.arraycopy(nabyte, 0, seaswinfo, point, SEASWINFO_COLLECTION_Message.SEASWIP_LEN);
						//////log.info("swnas:{}",HexUtil.bytesToHexString(seaswinfo));
						point += SEASWINFO_COLLECTION_Message.SEASWIP_LEN;

						//seasw eid
						System.arraycopy(eidbyte, 0, seaswinfo, point, SEASWINFO_COLLECTION_Message.EID_LEN);
						//////log.info("swnas:{}",HexUtil.bytesToHexString(seaswinfo));
						point += SEASWINFO_COLLECTION_Message.EID_LEN;

						////log.info("na:{},eid:{}",na,eid);
						if (deviceipmap.containsValue(na)) {
							Set<DeviceId> deviceids = deviceipmap.keySet();
							for (Iterator<DeviceId> deviceiditerator = deviceids.iterator(); deviceiditerator.hasNext(); ) {
								DeviceId deviceid = deviceiditerator.next();
								String devicena = (String) deviceipmap.get(deviceid);
								if (devicena.equals(na)) {
									Set<MFT> devicemftlist = deviceidmftmap.get(deviceid);
									if (devicemftlist != null) {
										Iterator<MFT> it = devicemftlist.iterator();
										while (it.hasNext()) {
											MFT mftinfo = it.next();
											if (mftinfo.getEid().equals(eid)) {
												//PrevIP
												System.arraycopy(mftinfo.getOrSetPrevIp(1, null), 0, seaswinfo, point, SEASWINFO_COLLECTION_Message.EID_LEN);
												point += SEASWINFO_COLLECTION_Message.NA_LEN;

												//nxt ip num
												int nxtipnum = mftinfo.getNxtIPNum();
												seaswinfo[point + 0] = (byte) ((nxtipnum >> 24) & 0xFF);
												seaswinfo[point + 1] = (byte) ((nxtipnum >> 16) & 0xFF);
												seaswinfo[point + 2] = (byte) ((nxtipnum >> 8) & 0xFF);
												seaswinfo[point + 3] = (byte) (nxtipnum & 0xFF);
												point += SEASWINFO_COLLECTION_Message.ENTRYNUM_LEN;

												//nxt ip
												Map<String, Long> nxtipList = mftinfo.getNxtIPList();
												Set<String> nxtiplistkey = nxtipList.keySet();
												Iterator<String> nxtiplistkeyit = nxtiplistkey.iterator();
												while (nxtiplistkeyit.hasNext()) {
													String nxtip = nxtiplistkeyit.next();
													//nxtip
													System.arraycopy(nxtip, 0, seaswinfo, point, SEASWINFO_COLLECTION_Message.NA_LEN);
													point += SEASWINFO_COLLECTION_Message.NA_LEN;
												}
											}
										}
									}
								}
							}
						}
						break;
					default:
						break;
				}
			}
			////log.info("swnas:{}",HexUtil.bytesToHexString(seaswinfo));
			createSEASWInfoMsg(deviceId, localIP, dstIP, seaswinfo);
		}

		private void sendNeighborSEASWMsg(DeviceId deviceId) {
			////log.info("deviceid:{},dstip:{}",deviceId,SEASWINFO_ADVERTISE_IP);
			int point = 0;
			byte[] seaswdata = new byte[SEASWINFO_COLLECTION_Message.TYPE_LEN + SEASWINFO_COLLECTION_Message.MSGTYPE_LEN + SEASWINFO_COLLECTION_Message.SEASWNUM_LEN + SEASWINFO_COLLECTION_Message.SEASWIP_LEN + SEASWINFO_COLLECTION_Message.ENTRYNUM_LEN * 2];
			seaswdata[point] = SEASWINFO_COLLECTION_Message.REPORT_NEIGHBOR_TYPE;
			point += SEASWINFO_COLLECTION_Message.TYPE_LEN;
			seaswdata[point] = SEASWINFO_COLLECTION_Message.REPORT_NEIGHBOR_INFO_TYPE;
			point += SEASWINFO_COLLECTION_Message.MSGTYPE_LEN;
			seaswdata[point + 0] = (byte) 0;
			seaswdata[point + 1] = (byte) 0;
			point += SEASWINFO_COLLECTION_Message.SEASWNUM_LEN;

			String deviceIp = deviceipmap.get(deviceId);
			if (deviceIp == null)
				return;

			//seasw entry num
			int swentrynum = getSEASWEntryNum(deviceIp);
			seaswdata[point + 0] = (byte) ((swentrynum >> 24) & 0xFF);
			seaswdata[point + 1] = (byte) ((swentrynum >> 16) & 0xFF);
			seaswdata[point + 2] = (byte) ((swentrynum >> 8) & 0xFF);
			seaswdata[point + 3] = (byte) (swentrynum & 0xFF);
			point += SEASWINFO_COLLECTION_Message.ENTRYNUM_LEN;
			seaswdata[point + 0] = (byte) ((swentrynum >> 24) & 0xFF);
			seaswdata[point + 1] = (byte) ((swentrynum >> 16) & 0xFF);
			seaswdata[point + 2] = (byte) ((swentrynum >> 8) & 0xFF);
			seaswdata[point + 3] = (byte) (swentrynum & 0xFF);
			//sendUDPPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,udpmsg);
			try {
				createNeighborSEASWMsg(deviceId, HexUtil.hexStringToBytes(deviceIp), HexUtil.hexStringToBytes(SEASWINFO_ADVERTISE_IP_ENTRY), SEASWINFO_COLLECTION_PORT, SEASWINFO_COLLECTION_PORT, seaswdata);
			} catch (Exception e) {
				////log.info("error {}",e);
				return;
			}

		}

		private void forwardPeerMsg(DeviceId deviceId,String deviceIp, Ethernet orgethPkt,IPv6 orgipv6Pkt) {
			byte[] ethPkttoByte = orgethPkt.serialize();
			log.info("deviceid:{},deviceIp:{},forward join msg,ethPkttoByte:{}", deviceId, deviceIp, HexUtil.bytesToHexString(ethPkttoByte));

			int l2_l3_Len = ether_hdr_len+IPV6_HEADER_LEN;
			int EID_SEACAST_LEN = EID_HEADER_LEN + SEACAST_LEN;
			int UDP_GTP_PDU_LEN = ethPkttoByte.length - l2_l3_Len - EID_SEACAST_LEN - ipv6_len/8;

			if(UDP_GTP_PDU_LEN<0)
				return;

			int new_ethPkt_len = ethPkttoByte.length - EID_SEACAST_LEN;
			byte[] new_ethPkt = new byte[new_ethPkt_len];
			int ipv6payloadlen = ethPkttoByte.length-ether_hdr_len-IPV6_HEADER_LEN-EID_SEACAST_LEN;
			if(orgethPkt.getVlanID() != Ethernet.VLAN_UNTAGGED){
				l2_l3_Len+=vlan_len;
				ipv6payloadlen-=vlan_len;
			}

			System.arraycopy(ethPkttoByte, 0, new_ethPkt, 0, l2_l3_Len);
			System.arraycopy(ethPkttoByte, l2_l3_Len+EID_SEACAST_LEN, new_ethPkt, l2_l3_Len, UDP_GTP_PDU_LEN);
			System.arraycopy(HexUtil.hexStringToBytes(deviceIp), 0, new_ethPkt, l2_l3_Len + UDP_GTP_PDU_LEN, ipv6_len/8);

			//log.info("ipv6payloadlen:{},new_ethPkt:{}",ipv6payloadlen,HexUtil.bytesToHexString(new_ethPkt));

			//modify ipv6 payload len
			new_ethPkt[ether_hdr_len+4+0] = (byte) ((ipv6payloadlen >> 8) & 0xFF);
			new_ethPkt[ether_hdr_len+4+1] = (byte) (ipv6payloadlen & 0xFF);

			//modify ipv6 nxt header=0x11
			new_ethPkt[ether_hdr_len+6] = (byte) (0x11);

			//log.info("ipv6payloadlen:{},new_ethPkt:{}",ipv6payloadlen,HexUtil.bytesToHexString(new_ethPkt));
			//modify checksum
			{
				int accumulation = 0;
				int length = new_ethPkt_len-l2_l3_Len-UDP_HEADER_LEN+8;
				final byte[] udppayloaddata = new byte[length];
				//log.info("ipv6payloadlen:{},new_ethPkt:{}",ipv6payloadlen,HexUtil.bytesToHexString(udppayloaddata));
				byte[] udppayload = new byte[new_ethPkt_len-l2_l3_Len-UDP_HEADER_LEN];
				System.arraycopy(new_ethPkt, l2_l3_Len+UDP_HEADER_LEN, udppayload, 0, new_ethPkt_len-l2_l3_Len-UDP_HEADER_LEN);
				//log.info("ipv6payloadlen:{},udppayload:{}",ipv6payloadlen,HexUtil.bytesToHexString(udppayload));

				final ByteBuffer bb = ByteBuffer.wrap(udppayloaddata);

				//log.info("ipv6payloadlen:{},udppayloaddata:{}",ipv6payloadlen,HexUtil.bytesToHexString(udppayloaddata));

				byte[] udpport = new byte[2];
				//udp source port
				System.arraycopy(new_ethPkt,l2_l3_Len,udpport,0,2);
				short udpsourceport = HexUtil.byte2short(udpport);
				bb.putShort((short) (udpsourceport & 0xffff));
				//udp dst port
				System.arraycopy(new_ethPkt,l2_l3_Len+2,udpport,0,2);
				short udpdstport = HexUtil.byte2short(udpport);
				//log.info("udpsourceport:{},udpdstport:{}",udpsourceport,udpdstport);
				bb.putShort((short) (udpdstport & 0xffff));

				bb.putShort((short)length);
				bb.putShort((short)0);
				bb.put(udppayload);
				bb.rewind();
				// compute pseudo header mac
				final int bbLength =
						Ip6Address.BYTE_LENGTH * 2 // IPv6 src, dst
								+ 2  // nextHeader (with padding)
								+ 4; // length
				final ByteBuffer bbChecksum = ByteBuffer.allocate(bbLength);
				bbChecksum.put(orgipv6Pkt.getSourceAddress());
				bbChecksum.put(orgipv6Pkt.getDestinationAddress());
				bbChecksum.put((byte) 0); // padding
				bbChecksum.put((byte)0x11);// UDP
				bbChecksum.putInt(length);
				bbChecksum.rewind();
				for (int i = 0; i < bbLength / 2; ++i) {
					accumulation += 0xffff & bbChecksum.getShort();
				}

				for (int i = 0; i < length / 2; ++i) {
					accumulation += 0xffff & bb.getShort();
				}
				// pad to an even number of shorts
				if (length % 2 > 0) {
					accumulation += (bb.get() & 0xff) << 8;
				}

				accumulation = (accumulation >> 16 & 0xffff)
						+ (accumulation & 0xffff);
				short checksum = (short) (~accumulation & 0xffff);
				//log.info("ipv6payloadlen:{},checksum:{}",ipv6payloadlen,checksum);
				new_ethPkt[ether_hdr_len+IPV6_HEADER_LEN+6+0] = (byte) ((checksum >> 8) & 0xFF);
				new_ethPkt[ether_hdr_len+IPV6_HEADER_LEN+6+1] = (byte) (checksum & 0xFF);
				log.info("checksum:{}",checksum);

				}
			sendTo(deviceId, forwardTableId_for_Ipv6, ByteBuffer.wrap(new_ethPkt));
		}


		private void createNeighborSEASWMsg(DeviceId deviceId, byte[] srcIp, byte[] dstIp, int src_port, int dst_port, byte[] seaswdata) {
			////log.info("srcIp:{},dstIp:{},srcport:{},dstport:{}",HexUtil.bytesToHexString(srcIp),dstIp,src_port,dst_port);
			UDP udpmsg = new UDP();

			udpmsg.setSourcePort(src_port);
			udpmsg.setDestinationPort(dst_port);
			udpmsg.resetChecksum();

			udpmsg.setPayload(new Data(seaswdata));
			//sendUDPPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,udpmsg);
			sendUDPPacketOutMsgToTable(deviceId, forwardTableId_for_Ipv6, null, srcIp, null, dstIp, (byte) 2, (short) -1, udpmsg);
		}

		private void deleteEntriesInMFIBByDevice(DeviceId deviceId, String deviceip, String eid) {
			boolean ifrn = false;
			MST mst = eidmstmap.get(eid);
			if (mst != null && deviceId.equals(mst.getDeviceId()))
				ifrn = true;
			Set<MFT> eidmftlist = eidmftmap.get(eid);
			if (eidmftlist != null) {
				Iterator<MFT> it = eidmftlist.iterator();
				while (it.hasNext()) {
					MFT mftinfo = it.next();
					if (deviceId.equals(mftinfo.getDeviceId())) {
						////log.info("deleteEntriesInMFIBByDevice(eid:{},deviceid:{})",eid,mftinfo.getDeviceId());
						addOrRemoveSeacastDataEntry(Command.REMOVE, mftinfo.getDeviceId(), SeacastTableID_for_Ipv6, buildDropInstructionBlock(deviceId), deviceip, mftinfo);
						if (ifrn == false) {
							sendSEAEPMsg(mftinfo.getDeviceId(), deviceip, SEAEPMessage.DEREGISTER_TLV, eid, deviceip, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
						}
						mftinfo.getOrSetTime(2, 1, 0L);//JoinTime
						mftinfo.getOrSetTime(2, 2, 0L);//GraftACKTime
						mftinfo.getOrSetTime(2, 3, 0L);//FlowmodTime
						it.remove();
					}
				}
			}
		}

		private void deleteEntriesInMFIB(String eid) {
			Set<MFT> eidmftlist = eidmftmap.get(eid);
			if (eidmftlist != null) {
				////log.info("msib(eid:{}) register timeout,delete msib,eidmftlist size:{}",eid,eidmftlist.size());
				Iterator<MFT> it = eidmftlist.iterator();
				while (it.hasNext()) {
					MFT mftinfo = it.next();
					String deviceip = deviceipmap.get(mftinfo.getDeviceId());
					////log.info("msib register delete entries(eid:{},deviceid:{})",eid,mftinfo.getDeviceId());
					addOrRemoveSeacastDataEntry(Command.REMOVE, mftinfo.getDeviceId(), SeacastTableID_for_Ipv6, buildDropInstructionBlock(mftinfo.getDeviceId()), deviceip, mftinfo);
					sendSEAEPMsg(mftinfo.getDeviceId(), deviceip, SEAEPMessage.DEREGISTER_TLV, eid, deviceip, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);

					//delete mft in device
					Set<MFT> devicemftlist = deviceidmftmap.get(mftinfo.getDeviceId());
					if (devicemftlist != null) {
						Iterator<MFT> devicemftit = devicemftlist.iterator();
						while (devicemftit.hasNext()) {
							MFT devicemftinfo = devicemftit.next();
							if (mftinfo.equals(devicemftinfo)) {
								try {
									devicemftit.remove();
								} catch (Exception e) {
									//////log.info("seacasttype==0x26 remove error:"+e);
								}
								//////log.info("seacasttype==0x26,deviceid:{},eid:{},remove devicemftlist nxt ip:{},devicemftlist:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,devicemftlist.size());
							}
						}
						if (devicemftlist == null)
							deviceidmftmap.remove(mftinfo.getDeviceId());
					}
					it.remove();
				}
				eidmftmap.remove(eid);
			}
		}

		private void checkMSTDue() {
			Set<String> msteidlist = eidmstmap.keySet();
			Iterator<String> msteidlistit = msteidlist.iterator();
			while (msteidlistit.hasNext()) {
				String eid = msteidlistit.next();
				MST mst = eidmstmap.get(eid);
				if (mst == null) {
					//delete this eid's mfib
					deleteEntriesInMFIB(eid);
					continue;
				}
				log.info("[multicast][checkMSTDue]remove data entries,deviceid:{},mcastEid:{}\n",mst.getDeviceId(),mst.getEid());
				Long mstdue = mst.due;
				////log.info("msib(eid:{},deviceid:{}) due:{},now:{}",eid,mst.deviceid,mstdue,System.currentTimeMillis());
				//msib register timeout,delete msib
				if (mstdue < System.currentTimeMillis()) {
					//unregister to seaep
					String rndeviceip = deviceipmap.get(mst.deviceid);
					log.info("msib(eid:{},deviceid:{},deviceip:{}) register timeout,delete msib",eid,mst.deviceid,rndeviceip);
					sendSEAEPMsg(mst.deviceid, rndeviceip, SEAEPMessage.DEREGISTER_TLV, eid, rndeviceip, RNLN_SEAEP_TLV_VALUE_LEN, RN_REGISTER);

					//delete this eid's mfib
					deleteEntriesInMFIB(eid);

					eidmstmap.remove(eid);
				}
			}
		}

		public void checkMFTDue(DeviceId deviceId) {
			String deviceip = deviceipmap.get(deviceId);
			Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
			if (devicemftlist == null) {
				//////log.info("[multicast][CheckMFTDueTimeTask] deviceid:{} hasn't mftlist",deviceId);
				return;
			}
			//////log.info(" deviceid:{} devicemftlist.size():{}",deviceId,devicemftlist.size());
			Iterator<MFT> it = devicemftlist.iterator();
			try {
				while (it.hasNext()) {
					boolean ifdeleteentry = false;
					MFT mftinfo = it.next();
					Map<String, Long> nxtipList = mftinfo.getNxtIPList();
					//////log.info("deviceid:{},deviceip:{},eid:{}",deviceId,deviceip,mftinfo.getEid());

					boolean ifrn = false;
					MST mst = eidmstmap.get(mftinfo.getEid());
					if (mst != null && deviceId.equals(mst.getDeviceId()))
						ifrn = true;

					//check graft due
					if (checkGraft == true) {
						//if this is not RN,check graft due
						if (ifrn == false) {
							Long grafttime = mftinfo.getOrSetTime(1, 4, 0L);
							if (grafttime + graftDueTime < System.currentTimeMillis()) {
								////log.info("deviceid:{},deviceip:{},eid:{} graft due,delete",deviceId,deviceip,mftinfo.getEid());
								ifdeleteentry = true;
								//deleteEntriesInMFIBByDevice(deviceId,deviceip,mftinfo.getEid());
								//////log.info("deviceid:{},deviceip:{},eid:{},{} graft due,delete",deviceId,deviceip,mftinfo.getEid(),it.hasNext());
								//continue;
							}
						}
					}
					//////log.info("eid:{},nxtip.size():{}",mftinfo.getEid(),nxtipList.size());
			/*//if(nxtipList.size()==0){
				////log.info(" deviceid:{},eid:{},nxtipList.size()==0,delete",deviceId,mftinfo.getEid());
				Set<MFT> eidmftlist = eidmftmap.get(mftinfo.getEid());
				if(eidmftlist!=null)
					eidmftlist.remove(mftinfo);
				//////log.info(" deviceid:{},eid:{},nxtipList.size()==0,delete",deviceId,mftinfo.getEid());
				if(ifusedeviceip==true){
					////log.info("remove data entries,deviceid:{},mcastEid:{},deviceipstr:{}\n",deviceId,mftinfo.getEid(),deviceip);
					if(useallseacasttables==1||useallseacasttables==4)
						removeSeacastDataEntry(deviceId, SeacastTableID_for_Ipv6, mftinfo.getEid(), deviceip);
					if(useallseacasttables==2||useallseacasttables==4)
						removeSeacastDataEntry(deviceId, SeacastTableID_for_Vlan, mftinfo.getEid(), deviceip);
					if(useallseacasttables==3||useallseacasttables==4)
						removeSeacastDataEntry(deviceId, SeacastTableID_for_Qinq, mftinfo.getEid(), deviceip);
					}
				//////log.info("[multicast][CheckMFTDueTimeTask]remove data entries,deviceid:{},mcastEid:{},deviceipstr:{} over\n",deviceId,mftinfo.getEid());
				try{
				  it.remove();
				} catch (Exception e){
				  ////log.info("[multicast][CheckMFTDueTimeTask]remove error:"+e);
				  return;
				}
				//////log.info("[multicast][CheckMFTDueTimeTask] deviceid:{},eid:{}nxtipList.size()==0",deviceId,mftinfo.getEid());
				continue;
			  }*/
					if (ifdeleteentry == false) {
						Set<String> nxtiplistkey = nxtipList.keySet();
						Iterator<String> nxtiplistkeyit = nxtiplistkey.iterator();
						while (nxtiplistkeyit.hasNext()) {
							//////log.info("[multicast][CheckMFTDueTimeTask]remove data entries,deviceid:{},mcastEid:{}\n",deviceId,mftinfo.getEid());
							String nxtip = nxtiplistkeyit.next();
							Long nxtipdue = nxtipList.get(nxtip);
							//check join due time
							if (nxtipdue < System.currentTimeMillis()) {
								//////log.info("deviceid:{},eid:{},nxtip:{} due,delete",deviceId,mftinfo.getEid(),nxtip);
								int nxtiplistsize = mftinfo.addOrRemoveNxtIP(2, nxtip, System.currentTimeMillis() + sourceDueTime);
								//nxtiplistkeyit.remove();
								//////log.info("[multicast][CheckMFTDueTimeTask] deviceid:{},eid:{},nxtip:{} due,delete,nxtiplistsize:{}",deviceId,mftinfo.getEid(),nxtip,nxtiplistsize);
								if (nxtiplistsize == 0) {
									//devicemftlist.remove(mftinfo);
									//////log.info("deviceid:{},eid:{},nxtip:{} due,delete,nxtiplistsize:{}",deviceId,mftinfo.getEid(),nxtip,nxtiplistsize);
									//Set<MFT> eidmftlist = eidmftmap.get(mftinfo.getEid());
									//if(eidmftlist!=null)
									//eidmftlist.remove(mftinfo);
									////log.info("deviceid:{},eid:{},nxtip:{} due,delete,nxtiplistsize:{}",deviceId,mftinfo.getEid(),nxtip,nxtiplistsize);
									//deleteEntriesInMFIBByDevice(deviceId,deviceip,mftinfo.getEid());
									ifdeleteentry = true;
									//////log.info("[multicast][CheckMFTDueTimeTask]remove data entries,deviceid:{},mcastEid:{},deviceipstr:{} over\n",deviceId,mftinfo.getEid(),nxtip);
							/*
							try{
							  it.remove();
							} catch (Exception e){
							  //////log.info("remove error:"+e);
							  return;
							}*/
									//////log.info("[multicast][CheckMFTDueTimeTask] deviceid:{},eid:{},nxtip:{} due,delete,nxtiplistsize:{}",deviceId,mftinfo.getEid(),nxtip,nxtiplistsize);
								} else {
									mcastBuildSeacastEntries(deviceId, mftinfo.getEid(), mftinfo, deviceip);
								}
							}

							//////log.info("[multicast][CheckMFTDueTimeTask]remove data entries,deviceid:{},mcastEid:{},deviceipstr:{} over\n",deviceId,mftinfo.getEid(),nxtip);
						}
					}
					//////log.info("remove data entries,deviceid:{},mcastEid:{}\n",deviceId,mftinfo.getEid());
					if (ifdeleteentry) {
						////log.info("deviceid:{},eid:{},delete entry",deviceId,mftinfo.getEid());
						deleteEntriesInMFIBByDevice(deviceId, deviceip, mftinfo.getEid());
						try {
							it.remove();
						} catch (Exception e) {
							////log.info("remove error:"+e);
							return;
						}
					}
				}
				////log.info(" deviceid:{} devicemftlist.size():{}",deviceId,devicemftlist.size());
			} catch (Exception e) {
				////log.info("while error:"+e);
				return;
			}
		}

		private void checkRegisterDue() {
			for (Map.Entry<String, nnnmc.seanet.multicast3.SEAEPRegisterTLV> entry : registerwaitingmap.entrySet()) {
				nnnmc.seanet.multicast3.SEAEPRegisterTLV registerinfo = entry.getValue();
				if (registerinfo.getOrSetRegisterTime(1) + SEAEP_REGISTER_TIMEOUT < System.currentTimeMillis()) {
					////log.info("register due,key:{}",entry.getKey());
					registerinfo.getOrSetRegisterTime(2);

					sendSEAEPMsg(registerinfo.deviceId, registerinfo.na, SEAEPMessage.REGISTER_TLV, registerinfo.eid, registerinfo.na, registerinfo.tlv_value_len, registerinfo.tlv_value);
					registerwaitingmap.remove(entry.getKey());
				}
			}
		/*
		Collection<SEAEPRegisterTLV> registertlvlist = registerwaitingmap.values();
		//////log.info("registertlvlist:{}",registertlvlist.size());
		Iterator<SEAEPRegisterTLV> registertlvit = registertlvlist.iterator();
		while (registertlvit.hasNext()) {
			SEAEPRegisterTLV registerinfo = registertlvit.next();
			//////log.info("registertlvlist:{},time:{}",registertlvlist.size(),registerinfo.getOrSetRegisterTime(1));
			if(registerinfo.getOrSetRegisterTime(1)+SEAEP_REGISTER_TIMEOUT<System.currentTimeMillis()){
				////log.info("register due,registertlvlist:{}",registertlvlist.size());
				registerinfo.getOrSetRegisterTime(2);

				sendSEAEPMsg(registerinfo.deviceId,registerinfo.na, SEAEPMessage.REGISTER_TLV,registerinfo.eid, registerinfo.na,registerinfo.tlv_value_len,registerinfo.tlv_value);
				}
			}*/
		}

		private void checkGraftACKDue() {
			Long nowtime = System.currentTimeMillis();
			Set<MFT> graftsentmftkey = graftSentmap.keySet();
			Iterator<MFT> graftsentmftit = graftsentmftkey.iterator();
			while (graftsentmftit.hasNext()) {
				MFT graftsendmft = graftsentmftit.next();
				Long jointime = graftsendmft.getOrSetTime(1, 1, 0L);
				if (jointime + graftAckDueTime < nowtime) {
					////log.info("graftack due,send graft again data entries,deviceid:{},mcastEid:{}\n",graftsendmft.getDeviceId(),graftsendmft.getEid());
					String dstip = graftSentmap.get(graftsendmft);
					String deviceip = deviceipmap.get(graftsendmft.getDeviceId());
					//send graft again
					createSeacastControlMsg(graftsendmft.getDeviceId(), ETHTableID, HexUtil.hexStringToBytes(graftsendmft.getEid()), HexUtil.hexStringToBytes(deviceip), HexUtil.hexStringToBytes(dstip), (byte) 0x24);
				}
				if (jointime + stopSendGraftTime < nowtime) {
					graftSentmap.remove(graftsendmft);
				}
			}
		}

		private void checkPeerJoinDue(DeviceId deviceId) {
		/*
			Long nowtime = System.currentTimeMillis();
			Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
			if (devicemftlist == null) {
				return;
			}
			Iterator<MFT> devicemftit = devicemftlist.iterator();
			while (devicemftit.hasNext()) {
				MFT mft = devicemftit.next();
				if (mft.ifpeerRN()) {
					String dstIpv6Address = mft.getFirstUeinfo();
					Long UeDueTime = mft.getUeDueTime(dstIpv6Address);
					String deviceIp = deviceipmap.get(deviceId);
					String dstEid = mft.getEid();
					Set<MFT> eidmftlist = eidmftmap.get(dstEid);
					if (eidmftlist.contains(mft)) {
						eidmftlist.remove(mft);
					}
					if (UeDueTime < nowtime) {
						if (mft.getUeinfoNum() > 1) {
							mft.addOrRemoveUeinfo(2, dstIpv6Address, 0L);
							eidmftlist.add(mft);
							mcastBuildSeacastEntries(deviceId, dstEid, mft, deviceIp);
						} else {
							devicemftlist.remove(mft);
							deleteEntriesInMFIBByDevice(deviceId, deviceIp, dstEid);
							//deleteEntriesInMFIB(dstEid);
						}
					}
				}
			}
			*/
		}

		private void checkPeerGraftDue() {
		/*
			Long nowtime = System.currentTimeMillis();
			Set<MFT> graftsentmftkey = graftSentmap.keySet();
			Iterator<MFT> graftsentmftit = graftsentmftkey.iterator();
			while (graftsentmftit.hasNext()) {
				MFT graftsendmft = graftsentmftit.next();
				DeviceId deviceId = graftsendmft.getDeviceId();
				if (BN_RN_List.contains(deviceId.toString())) {
					Long jointime = graftsendmft.getOrSetTime(1, 1, 0L);
					if (jointime + peergraftDueTime < nowtime) {
						//graftsentmftit.remove();
						String mcastEid = graftsendmft.getEid();
						//delete local mft info
						Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
						if (devicemftlist == null) {
							return;
						}
						Iterator<MFT> devicemftit = devicemftlist.iterator();
						while (devicemftit.hasNext()) {
							MFT devicemft = devicemftit.next();
							if (devicemft.getEid().equals(mcastEid)) {
								devicemftit.remove();
							}
						}
						//delete mst info
						if (eidmstmap.containsKey(mcastEid)) {
							eidmstmap.remove(mcastEid);
						}
						deleteEntriesInMFIBByDevice(deviceId, deviceipmap.get(deviceId), mcastEid);
					}
				}
			}
			*/
		}

		public class CheckDueTimeTask extends TimerTask {
			public void run() {
				try {
					////log.info("************************Multicast CheckDueTimeTask***********************");
					if (checkJoinHeartBeat == true || checkPeerJoinHeartBeat == true) {
						for (Device device : deviceService.getAvailableDevices()) {
							if (device.id().toString().startsWith("pof")) {
								DeviceId deviceId = device.id();
								NodeId master = mastershipService.getMasterFor(deviceId);
								if (Objects.equals(local, master)) {
									if (checkJoinHeartBeat == true) {
										checkMFTDue(deviceId);
									}
									if (checkPeerJoinHeartBeat == true) {
										checkPeerJoinDue(deviceId);
									}
								}
							}
						}
					}
					if (checkGraftAck == true) {
						checkGraftACKDue();
					}
					if (checkSourceHeartBeat == true) {
						checkMSTDue();
					}
					if (checkPeerGraft == true) {
						checkPeerGraftDue();
					}
					checkRegisterDue();

					////log.info("************************Multicast CheckDueTimeTask over***********************");
				} catch (Exception e) {
					log.error(e.getMessage(), e);
				}
			}
		}

		private static DeviceId getDeviceIdByIP(Map<DeviceId, String> map, String ip) {
			Iterator<DeviceId> it = map.keySet().iterator();

			while (it.hasNext()) {
				DeviceId key = it.next();
				if (map.get(key).equals(ip))
					return key;
			}
			return null;
		}

		private void printSubNodeTree(int level, String ip, int tableId, String eid) {
			DeviceId deviceId = getDeviceIdByIP(deviceipmap, ip);
			if (deviceId == null)
				return;

			Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
			if (devicemftlist == null) {
				//////log.info("deviceid:{} hasn't mftlist",deviceId);
				return;
			}
			Iterator<MFT> it = devicemftlist.iterator();
			while (it.hasNext()) {
				MFT mftinfo = it.next();
				if (eid.equals(mftinfo.getEid())) {
					////log.info("{}--eid:{},deviceid:{},previp:{},nxtipnum:{}",level,eid,deviceId,mftinfo.getOrSetPrevIp(1,null),mftinfo.getNxtIPNum());
					Map<String, Long> nxtipList = mftinfo.getNxtIPList();
					Set<String> nxtiplistkey = nxtipList.keySet();
					Iterator<String> nxtiplistkeyit = nxtiplistkey.iterator();
					while (nxtiplistkeyit.hasNext()) {
						//////log.info("[multicast][CheckMFTDueTimeTask]remove data entries,deviceid:{},mcastEid:{}\n",deviceId,mftinfo.getEid());
						String nxtip = nxtiplistkeyit.next();
						//Long nxtipdue = nxtipList.get(nxtip);
						printSubNodeTree(level + 1, ip, tableId, eid);
					}
				}
			}
		}

		private void printMulticastTree(DeviceId deviceId, int tableId, String eid) {
			////log.info("****************deviceid:{},tableid:{},eid:{}******************",deviceId,tableId,eid);
			int level = 1;

			String deviceip = deviceipmap.get(deviceId);

			printSubNodeTree(level, deviceip, tableId, eid);

			////log.info("****************deviceid:{},tableid:{},eid:{} end******************",deviceId,tableId,eid);
		}

		public class PrintEntriesTimeTask extends TimerTask {
			public void run() {
				try {
					int tableId = SeacastTableID_for_Ipv6;
					int multicastentriesnum = 0;
					int mftinfonum = 1;
					////log.info("************************Multicast TimerTask,eidmstmap size:{}***********************",eidmstmap.size());

					//print multicast tree
				/*
				Set<String> msteidlist = eidmstmap.keySet();
				Iterator<String> msteidlistit = msteidlist.iterator();
				while (msteidlistit.hasNext()) {
					String eid = msteidlistit.next();
					////log.info("mcastEid:{}\n",eid);
					MST mst = eidmstmap.get(eid);
					if(mst!=null){
						////log.info("mcastEid:{}\n",eid);
						printMulticastTree(mst.getDeviceId(),tableId,mst.getEid());
						}
					}*/
					//鎵ц鐨勫畾鏃跺櫒浠诲姟
					for (Device device : deviceService.getAvailableDevices()) {
						if (device.id().toString().startsWith("pof")) {

							DeviceId deviceId = device.id();
							NodeId master = mastershipService.getMasterFor(deviceId);
							if (Objects.equals(local, master)) {

								multicastentriesnum = 0;
								mftinfonum = 1;
						/*

							Set<Host> hosts=hostService.getConnectedHosts(deviceId);
							Iterator<Host> hostit = hosts.iterator();
							while (hostit.hasNext()) {
								Host host = hostit.next();
								HostLocation hl=host.location();
								if(hl!=null){
									DeviceId hldeviceid=hl.deviceId();
									if(deviceId.equals(hldeviceid)){
										PortNumber portNumber=hl.port();
										Set<IpAddress> ips = host.ipAddresses();

										Iterator<IpAddress> ipsit = ips.iterator();
										while (ipsit.hasNext()) {
											IpAddress ipAddress = ipsit.next();
											if(ipAddress.isIp6())
											{
												Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
												String ipv6Dst = HexUtil.bytesToHexString(ip6Prefix.address().toOctets());
												////log.info("deviceId:{},dstIpAddress:{},port:{},mac:{},vlan:{}",deviceId,ipv6Dst,portNumber.toLong(),host.mac(),host.vlan().id());
											}
										}
									}
								}
								}*/
							/*
								Set<Interface> intfs=interfaceService.getInterfacesByDeviceId(deviceId);
								for(Interface intf:intfs)
								{
										List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
										if( (!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0) )
										{
											//////log.info("[multicast][initializeSeacastDataEntry]  intfIpAddresses.size():{}......",intfIpAddresses.size());
											for(int i=0; i<intfIpAddresses.size(); i++)
											{
												IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
												if(ipAddress.isIp6())
												{
													Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
													String ipv6Dst = HexUtil.bytesToHexString(ip6Prefix.address().toOctets());
													String ipv6DstMask = Util.getIpv6Netmask(ip6Prefix.prefixLength());
													////log.info("deviceId:{},dstIpAddress:{}",deviceId,ipv6Dst);
													}
											}
										}
								}*/
								////log.info("***deviceId:{},deviceip:{},tableId {},flowEntrySentCache.size {}***",deviceId,deviceipmap.get(deviceId),tableId,flowEntrySentCache.size(deviceId));
								for (FlowRule flowRule : flowEntrySentCache.getFlowRuleSet()) {
									//////log.info("deviceId:{},tableId {},flowRule.priority() {}",deviceId,tableId,flowRule.priority());
									if (flowRule.deviceId().equals(deviceId) && (flowRule.tableId() == tableId)) {
										boolean ismulticastentry = (flowRule.priority() >= Priority_Default_SeacastTable_Data_GotoFIB)
												&& (flowRule.priority() <= Priority_Default_MAX_SeacastTable_Data);
										////log.debug("flowRule.priority() {},ismulticastentry {},multicastentriesnum {}",flowRule.priority(),ismulticastentry,multicastentriesnum);

										if (ismulticastentry) {
											multicastentriesnum++;
										}
									}
								}
							/*
							//print time
							Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
							if(devicemftlist==null){
								 //////log.info("[multicast][CheckMFTDueTimeTask] deviceid:{} hasn't mftlist",deviceId);
								 continue;
								 }
							Iterator<MFT> it = devicemftlist.iterator();
							while (it.hasNext()) {
								MFT mftinfo = it.next();
								if(mftinfo.getOrSetStatus(1,0)==1){
									////log.info("[{}]status:{},deviceid:{},e:{},previp:{},nxtipnum:{},j:{},g:{},a:{}",mftinfonum,mftinfo.getOrSetStatus(1,0),mftinfo.getEid(),mftinfo.getDeviceId(),mftinfo.getOrSetPrevIp(1, null),mftinfo.getNxtIPNum(),mftinfo.getOrSetTime(1,1,0L),mftinfo.getOrSetTime(1,2,0L),mftinfo.getOrSetTime(1,3,0L));
									Map<String,Long> nxtipList = mftinfo.getNxtIPList();
									Set<String> nxtiplistkey = nxtipList.keySet();
									Iterator<String> nxtiplistkeyit = nxtiplistkey.iterator();
									int nxtipnum = 0;
									while (nxtiplistkeyit.hasNext()) {
										String nxtip = nxtiplistkeyit.next();
										////log.info("-----nxtip[{}]:{}",nxtipnum,nxtip);
										nxtipnum++;
										}
									mftinfonum++;
									}
								}
							//print time end

								*/
								//log.info("**********************deviceId:{},tableId {},total num:{} end******************",deviceId,tableId,multicastentriesnum);
							}
						}
					}

					////log.info("************************Multicast TimerTask over***********************");
				} catch (Exception e) {
					log.error(e.getMessage(), e);
				}
			}
		}
	}
