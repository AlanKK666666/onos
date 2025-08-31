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
package nnnmc.seanet.multicast4;

import nnnmc.seanet.multicast4.Constants;
import nnnmc.seanet.multicast4.MulticastFlowRule;
import nnnmc.seanet.multicast4.MFT;
import nnnmc.seanet.multicast4.MST;
import nnnmc.seanet.multicast4.SEAEPMessage;
import nnnmc.seanet.multicast4.SEAEPRegisterTLV;
import nnnmc.seanet.multicast4.SEAEPUnRegisterTLV;
import nnnmc.seanet.multicast4.HexUtil;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.BOOLEAN_FALSE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.BOOLEAN_TRUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.bnpeerAddPofID;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.bnpeerDeletePofID;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.bnpeerDeleteALL;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.BNPEER_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.dnpeerAddPofID;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.dnpeerDeletePofID;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.dnpeerDeleteALL;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.DNPEER_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.PEER_EMPTY_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepBeginLevel;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_BEGIN_LEVEL_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepEndLevel;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_END_LEVEL_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepGlobalNA;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_GLOBAL_NA_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepGlobalPort;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_GLOBAL_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepGlobalUseCID;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_GLOBAL_USECID_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel1NA;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL1_NA_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel1Port;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL1_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel1UseCID;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL1_USECID_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel2NA;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL2_NA_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel2Port;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL2_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel2UseCID;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL2_USECID_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel3NA;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL3_NA_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel3Port;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL3_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.seaepLevel3UseCID;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SEAEP_LEVEL3_USECID_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.startCheckDueTimer;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.START_CHECKDUETIMER_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.checkDueInterval;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.CHECK_DUEINTERVAL_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.checkJoinHeartBeat;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.CHECK_JOINHEARTBEAT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.joinDueTime;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.JOIN_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.checkSourceHeartBeat ;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.CHECK_SOURCEHEARTBEAT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.sourceDueTime;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.SOURCE_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.checkGraft;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.CHECK_GRAFT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.graftDueTime;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.GRAFT_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.checkGraftAck;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.CHECK_GRAFTACK_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.graftAckDueTime;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.GRAFTACK_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.startPrintTimer;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.START_PRINTIMER_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.printInterval;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.PRINT_INTERVAL_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.checkPeerJoinHeartBeat;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.CHECK_PEERJOINHEARTBEAT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.peerjoinDueTime;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.PEER_JOIN_DUE_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.checkPeerGraft;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.CHECK_PEERGRAFT_DEFAULT_VALUE;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.peergraftDueTime;
import static nnnmc.seanet.multicast4.OsgiPropertyConstants.PEERGRAFT_DUE_DEFAULT_VALUE;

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
import nnnmc.seanet.controller.util.CheckDevice;
import javax.tools.Tool;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static org.onlab.util.Tools.groupedThreads;
import static org.onlab.util.Tools.isNullOrEmpty;

import org.onosproject.net.group.DefaultGroup;
import org.onosproject.net.group.DefaultGroupDescription;
import org.onosproject.net.group.DefaultGroupKey;
import org.onosproject.net.group.Group;
import org.onosproject.net.group.GroupBucket;
import org.onosproject.net.group.GroupBuckets;
import org.onosproject.net.group.GroupDescription;
import org.onosproject.net.group.GroupKey;
import org.onosproject.net.group.GroupService;
import org.onosproject.core.GroupId;
import org.onosproject.net.group.DefaultGroupBucket;
import com.google.common.collect.ImmutableList;


/**
 * Skeletal ONOS application component.
 */
@Component(immediate = true,
		property = {
				bnpeerAddPofID + ":String=" + BNPEER_DEFAULT_VALUE,
				bnpeerDeletePofID + ":String=" + PEER_EMPTY_DEFAULT_VALUE,
				bnpeerDeleteALL  + ":Boolean=" + BOOLEAN_FALSE_DEFAULT_VALUE,
				dnpeerAddPofID + ":String=" + DNPEER_DEFAULT_VALUE,
				dnpeerDeletePofID + ":String=" + PEER_EMPTY_DEFAULT_VALUE,
				dnpeerDeleteALL  + ":Boolean=" + BOOLEAN_FALSE_DEFAULT_VALUE,
				seaepBeginLevel + ":Integer=" + SEAEP_BEGIN_LEVEL_DEFAULT_VALUE,
				seaepEndLevel + ":Integer=" + SEAEP_END_LEVEL_DEFAULT_VALUE,
				seaepGlobalNA + ":String=" + SEAEP_GLOBAL_NA_DEFAULT_VALUE,
				seaepGlobalPort + ":Integer=" + SEAEP_GLOBAL_PORT_DEFAULT_VALUE,
				seaepGlobalUseCID + ":Boolean=" + SEAEP_GLOBAL_USECID_DEFAULT_VALUE,
				seaepLevel1NA + ":String=" + SEAEP_LEVEL1_NA_DEFAULT_VALUE,
				seaepLevel1Port + ":Integer=" + SEAEP_LEVEL1_PORT_DEFAULT_VALUE,
				seaepLevel1UseCID + ":Boolean=" + SEAEP_LEVEL1_USECID_DEFAULT_VALUE,
				seaepLevel2NA + ":String=" + SEAEP_LEVEL2_NA_DEFAULT_VALUE,
				seaepLevel2Port + ":Integer=" + SEAEP_LEVEL2_PORT_DEFAULT_VALUE,
				seaepLevel2UseCID + ":Boolean=" + SEAEP_LEVEL2_USECID_DEFAULT_VALUE,
				seaepLevel3NA + ":String=" + SEAEP_LEVEL3_NA_DEFAULT_VALUE,
				seaepLevel3Port + ":Integer=" + SEAEP_LEVEL3_PORT_DEFAULT_VALUE,
				seaepLevel3UseCID + ":Boolean=" + SEAEP_LEVEL3_USECID_DEFAULT_VALUE,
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
public class Multicast4 {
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

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected GroupService groupService;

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

	//l2
	private static final short ether_hdr_len = 6 + 6 + 2;

	//vlan
	private static final short vlan_len = 2 + 2;

	//ipv6
	private static final short ipv6_len = 16 * 8;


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

	private Map<MFT, String> graftSentmap = new ConcurrentHashMap<>();//graftSent,to wait graft ack

	//deviceid,deviceip
	private Map<DeviceId, DeviceInfo> deviceinfomap = new ConcurrentHashMap<DeviceId, DeviceInfo>();
	private Map<DeviceId, String> deviceipmap = new ConcurrentHashMap<DeviceId, String>();
	private Map<DeviceId, Set<String>> deviceiplistmap = new ConcurrentHashMap<DeviceId, Set<String>>();
	private final boolean ifstaticdeviceipmap = true;
	private final boolean iflingang = false;
	private final Set<String> deviceipList = new HashSet<String>();
	private final Set<String> BN_RN_List = new HashSet<String>();
	private final Set<String> DN_RN_List = new HashSet<String>();

	protected String bnpeerAddPofID = BNPEER_DEFAULT_VALUE;
	protected String bnpeerDeletePofID = PEER_EMPTY_DEFAULT_VALUE;
	protected boolean bnpeerDeleteALL = BOOLEAN_FALSE_DEFAULT_VALUE;
	protected boolean dnpeerDeleteALL = BOOLEAN_FALSE_DEFAULT_VALUE;
	protected String dnpeerAddPofID = DNPEER_DEFAULT_VALUE;
	protected String dnpeerDeletePofID = PEER_EMPTY_DEFAULT_VALUE;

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

	private static int seaepBeginLevel = SEAEP_BEGIN_LEVEL_DEFAULT_VALUE;//seaep_level.SEAEP_LEVEL_1.getLevel();
	private static int seaepEndLevel = SEAEP_END_LEVEL_DEFAULT_VALUE;//seaep_level.SEAEP_LEVEL_2.getLevel();
	private static byte SEAEP_TTL = 1;
	private static byte SEAEP_MOVEFLAG = 0;
	private static byte RN_ABILITY_REGISTER = 0x03;
	private static byte RN_REGISTER = 0x02;
	private static byte LN_REGISTER = 0x03;
	private static byte MCASTNODE_ATTRIBUTE_KEY = 0x03;
	private static byte RNLN_SEAEP_TLV_VALUE_LEN = (byte) 0;
	private static byte RNABILITY_SEAEP_TLV_VALUE_LEN = (byte) 1;
	private Map<String, nnnmc.seanet.multicast4.SEAEPRegisterTLV> registerwaitingmap = new ConcurrentHashMap<String, nnnmc.seanet.multicast4.SEAEPRegisterTLV>();
	private Map<String, nnnmc.seanet.multicast4.SEAEPUnRegisterTLV> unregisterwaitingmap = new ConcurrentHashMap<String, nnnmc.seanet.multicast4.SEAEPUnRegisterTLV>();
	private static long SEAEP_REGISTER_TIMEOUT = 5;//ms
	//0=[2400:dd01:1037:3:192:167:3:9]:10090
	//1=[2400:dd01:1037:3:192:168:3:204]:10061
	//2=[2400:dd01:1037:3:192:168:3:204]:10061
	//3=[2400:dd01:1037:3:192:168:3:204]:10061

	//Global
	protected String seaepGlobalNA = SEAEP_GLOBAL_NA_DEFAULT_VALUE;
	protected int seaepGlobalPort = SEAEP_GLOBAL_PORT_DEFAULT_VALUE;
	protected boolean seaepGlobalUseCID = SEAEP_GLOBAL_USECID_DEFAULT_VALUE;
	//Level 1
	protected String seaepLevel1NA = SEAEP_LEVEL1_NA_DEFAULT_VALUE;
	protected int seaepLevel1Port = SEAEP_LEVEL1_PORT_DEFAULT_VALUE;
	protected boolean seaepLevel1UseCID = SEAEP_LEVEL1_USECID_DEFAULT_VALUE;
	//Level 2
	protected String seaepLevel2NA = SEAEP_LEVEL2_NA_DEFAULT_VALUE;
	protected int seaepLevel2Port = SEAEP_LEVEL2_PORT_DEFAULT_VALUE;
	protected boolean seaepLevel2UseCID = SEAEP_LEVEL2_USECID_DEFAULT_VALUE;
	//Level 3
	protected String seaepLevel3NA = SEAEP_LEVEL3_NA_DEFAULT_VALUE;
	protected int seaepLevel3Port = SEAEP_LEVEL3_PORT_DEFAULT_VALUE;
	protected boolean seaepLevel3UseCID = SEAEP_LEVEL3_USECID_DEFAULT_VALUE;

	//if send seaep message
	private static boolean ifsendseaepmsg = true;

	//seasw info collection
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

	private void readComponentConfiguration(ComponentContext context,boolean modified) {
		Dictionary<?, ?> properties = context.getProperties();
		log.info("{}", modified);

		if (modified == false) {
			seaepBeginLevel = Tools.getIntegerProperty(properties, "seaepBeginLevel", SEAEP_BEGIN_LEVEL_DEFAULT_VALUE);
			seaepEndLevel = Tools.getIntegerProperty(properties, "seaepEndLevel", SEAEP_END_LEVEL_DEFAULT_VALUE);

			seaepGlobalNA = Tools.get(properties, "seaepGlobalNA");
			seaepGlobalPort = Tools.getIntegerProperty(properties, "seaepGlobalPort", SEAEP_GLOBAL_PORT_DEFAULT_VALUE);
			seaepGlobalUseCID = Tools.isPropertyEnabled(properties, "seaepGlobalUseCID");

			seaepLevel1NA = Tools.get(properties, "seaepLevel1NA");
			seaepLevel1Port = Tools.getIntegerProperty(properties, "seaepLevel1Port", SEAEP_LEVEL1_PORT_DEFAULT_VALUE);
			seaepLevel1UseCID = Tools.isPropertyEnabled(properties, "seaepLevel1UseCID");

			seaepLevel2NA = Tools.get(properties, "seaepLevel2NA");
			seaepLevel2Port = Tools.getIntegerProperty(properties, "seaepLevel2Port", SEAEP_LEVEL2_PORT_DEFAULT_VALUE);
			seaepLevel2UseCID = Tools.isPropertyEnabled(properties, "seaepLevel2UseCID");

			seaepLevel3NA = Tools.get(properties, "seaepLevel3NA");
			seaepLevel3Port = Tools.getIntegerProperty(properties, "seaepLevel3Port", SEAEP_LEVEL3_PORT_DEFAULT_VALUE);
			seaepLevel3UseCID = Tools.isPropertyEnabled(properties, "seaepLevel3UseCID");

			log.info("seaepBeginLevel:{},seaepEndLevel:{},seaepGlobalNA:{},seaepGlobalPort:{},seaepGlobalUseCID:{},seaepLevel1NA:{},seaepLevel1Port:{},seaepLevel1UseCID:{},seaepLevel2NA:{},seaepLevel2Port:{},seaepLevel2UseCID:{},seaepLevel3NA:{},seaepLevel3Port:{},seaepLevel3UseCID:{}",
					 seaepBeginLevel, seaepEndLevel, seaepGlobalNA, seaepGlobalPort, seaepGlobalUseCID, seaepLevel1NA, seaepLevel1Port, seaepLevel1UseCID, seaepLevel2NA, seaepLevel2Port, seaepLevel2UseCID, seaepLevel3NA, seaepLevel3Port, seaepLevel3UseCID);
		}
		////log.info("seaepGlobalNA:{},seaepGlobalPort:{},seaepLevel1NA:{},seaepLevel1Port:{},seaepLevel2NA:{},seaepLevel2Port:{},seaepLevel3NA:{},seaepLevel3Port:{}",
		//seaepGlobalNA,seaepGlobalPort,seaepLevel1NA,seaepLevel1Port,seaepLevel2NA,seaepLevel2Port,seaepLevel3NA,seaepLevel3Port);

		bnpeerAddPofID = Tools.get(properties, "bnpeerAddPofID");
		if(bnpeerAddPofID!=null){
			log.info("bnpeerAddPofID:{}",bnpeerAddPofID);
			BN_RN_List.add(bnpeerAddPofID);
			for(String bn:BN_RN_List)
				log.info("BN_RN_List:{}",bn);

		}
		bnpeerDeletePofID = Tools.get(properties, "bnpeerDeletePofID");
		if(bnpeerDeletePofID!=null){
			log.info("bnpeerDeletePofID:{}",bnpeerDeletePofID);
			BN_RN_List.remove(bnpeerDeletePofID);
			for(String bn:BN_RN_List)
				log.info("BN_RN_List:{}",bn);
		}

		dnpeerAddPofID = Tools.get(properties, "dnpeerAddPofID");
		if(dnpeerAddPofID!=null){
			log.info("dnpeerAddPofID:{}",dnpeerAddPofID);
			DN_RN_List.add(dnpeerAddPofID);
			for(String dn:DN_RN_List)
				log.info("DN_RN_List:{}",dn);
		}

		dnpeerDeletePofID = Tools.get(properties, "dnpeerDeletePofID");
		if(dnpeerDeletePofID!=null){
			log.info("dnpeerDeletePofID:{}",dnpeerDeletePofID);
			DN_RN_List.remove(dnpeerDeletePofID);
			for(String dn:DN_RN_List)
				log.info("DN_RN_List:{}",dn);
		}

		if (modified == true) {
			Boolean bnpeerDeleteALLtmp = Tools.isPropertyEnabled(properties, "bnpeerDeleteALL");
			if (bnpeerDeleteALLtmp == null) {
			} else {
				bnpeerDeleteALL = bnpeerDeleteALLtmp;
				log.info("bnpeerDeleteALL:{}", bnpeerDeleteALL);
				if (bnpeerDeleteALL == true)
					BN_RN_List.clear();
				log.info("BN_RN_List:{}", BN_RN_List.size());
			}
			Boolean dnpeerDeleteALLtmp = Tools.isPropertyEnabled(properties, "dnpeerDeleteALL");
			if(dnpeerDeleteALLtmp == null) {
			}
			else{
				dnpeerDeleteALL = dnpeerDeleteALLtmp;

				log.info("dnpeerDeleteALL:{}",dnpeerDeleteALL);
				if(dnpeerDeleteALL==true)
					DN_RN_List.clear();
				log.info("DN_RN_List:{}",DN_RN_List.size());
			}
		}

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
				log.info("checkPeerJoinHeartBeat is not enabled " + "using current value of {}", checkPeerJoinHeartBeat);
			} else {
				checkPeerJoinHeartBeat = checkPeerJoinHeartBeattmp;
				log.info("Configured. checkPeerJoinHeartBeat {}", checkPeerJoinHeartBeat ? "enabled" : "disabled");
			}
			if (checkPeerJoinHeartBeat == true) {
				//peerjoin due time
				Long peerjoinDueTimetmp = Tools.getLongProperty(properties, "peerjoinDueTime");
				if (peerjoinDueTimetmp == null || peerjoinDueTimetmp == 0) {
					log.info("peerjoinDueTime is not set default value of {}", peerjoinDueTime);
				} else {
					peerjoinDueTime = peerjoinDueTimetmp;
					log.info("Configured. peerjoinDueTime {}", peerjoinDueTime);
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
		readComponentConfiguration(context,true);
	}

	@Activate
	private void activate(ComponentContext context) {
		log.info("[multicast][activate]multicast Application activate version {}", MULTICAST_VERSION);

		appId = coreService.registerApplication("org.onosproject.multicast4");
		local = clusterService.getLocalNode().id();
		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/multicast", "main", log));

		scheduledExecutor = Executors.newScheduledThreadPool(2);

		deviceService.addListener(deviceListener);
		//mastershipService.addListener(mastershipListener);
		deviceFlowTableService.addListener(deviceFlowTableListener);
		flowRuleService.addListener(flowRuleListener);
		interfaceService.addListener(interfaceListener);



		nxtipportmap.clear();
		nxtipmacmap.clear();
		nxtipvlanmap.clear();
		deviceipmap.clear();
		deviceinfomap.clear();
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
				//科技网中alpha
				//1-1
				deviceipList.add("2400dd01101b0009f00c000000000013");

				//2-1
				deviceipList.add("2400dd01101b0009f02c000000000045");
				//3-1
				deviceipList.add("2400dd01101b0009f03c000000000062");
				//deviceipList.add("2400dd01101b0009f300000000000001");

				//2-2
				deviceipList.add("2400dd01101b0009f020000000000033");
				//deviceipList.add("2400dd01101b0009f044000000000069");
				//3-3
				deviceipList.add("2400dd01101b0009f044000000000070");
				//3-4
				//deviceipList.add("2400dd01101b0009f048000000000074");
				deviceipList.add("2400dd01101b0009f20c000000000013");

				//3-11
				deviceipList.add("2400dd01101b0009f0a8000000000170");

				//2-7
				deviceipList.add("2400dd01101b0009f0c0000000000193");
				//3-13
				deviceipList.add("2400dd01101b0009f0c0000000000194");

				//旧alpha
				//1-1
				deviceipList.add("2400dd01103702420032000000000033");

				//2-1
				deviceipList.add("2400dd01103702400012000000000014");
				//3-1
				deviceipList.add("2400dd01103702400044000000000046");

				//2-2
				deviceipList.add("2400dd01103702400016000000000018");
				//3-1
				deviceipList.add("2400dd01103702430000000000000001");
				//3-3
				deviceipList.add("2400dd01103702400068000000000070");
				//3-4
				//deviceipList.add("2400dd01103702400072000000000074");

				//3-11
				deviceipList.add("2400dd01103702400168000000000170");

				deviceipList.add("2400dd01103702400192000000000193");
				//3-13
				deviceipList.add("2400dd01103702400192000000000194");

				//北京-网络中心信息化大厦机房
				//左核心
				deviceipList.add("2400dd01101b0001000a000000000001");
				//右核心
				deviceipList.add("2400dd01101b0001000a000000000002");
				//下核心
				deviceipList.add("2400dd01101b0001000b000000000002");
				//小会场SEA-PE(网络中心-接入)
				deviceipList.add("2400dd01101b0001000d000000000002");

				//上海beta

				deviceipList.add("20010da8801d0f640000000000000002");
			}
		}
		BN_RN_List.clear();
		DN_RN_List.clear();

		componentConfigService.registerProperties(getClass());
		//modified(context);
		readComponentConfiguration(context,false);

		//Send flow tables to the switches that have been connected
		for (Device device : deviceService.getAvailableDevices()) {

				DeviceId deviceId = device.id();
				NodeId master = mastershipService.getMasterFor(deviceId);
				if (Objects.equals(local, master)) {
					setDefaultStatusByDeviceId(deviceId);

					int isdnbn = Constants.Device_DNBN.Device_NOTDNBN;
					if(DN_RN_List.contains(deviceId.toString()))
						isdnbn = Constants.Device_DNBN.Device_DN;
					if(BN_RN_List.contains(deviceId.toString()))
						isdnbn = Constants.Device_DNBN.Device_DN;
					DeviceInfo deviceinfo = new DeviceInfo(deviceId,flowRuleService,packetService,groupService,appId,isdnbn);
					deviceinfomap.put(deviceId,deviceinfo);
					initializeDevice(deviceId);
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

	}

	@Deactivate
	private void deactivate(ComponentContext context) {
		packetService.removeProcessor(processor);
		interfaceService.removeListener(interfaceListener);
		flowRuleService.removeListener(flowRuleListener);
		//mastershipService.removeListener(mastershipListener);
		deviceFlowTableService.removeListener(deviceFlowTableListener);
		deviceService.removeListener(deviceListener);

		log.debug("[multicast][deactivate]");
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

		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();
			NodeId master = mastershipService.getMasterFor(deviceId);

			if (Objects.equals(local, master)) {
				if (CheckDevice.checkPof(deviceId)||CheckDevice.checkP4(deviceId)) {
					DeviceInfo deviceinfo = deviceinfomap.get(deviceId);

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
					if(deviceinfo!=null){
						deviceinfo.removeOldFlowRules();
						deviceinfomap.remove(deviceId);
					}

				}
			}
		}

		if (ifstaticdeviceipmap == true) {
			deviceipList.clear();
		}

		BN_RN_List.clear();
		DN_RN_List.clear();
		nxtipportmap.clear();
		nxtipmacmap.clear();
		nxtipvlanmap.clear();
		deviceipmap.clear();
		deviceinfomap.clear();
		eidmstmap.clear();
		eidmftmap.clear();
		deviceidmftmap.clear();
		registerwaitingmap.clear();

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
		log.info("deviceid:{},rnna:{},,registerorunregister:{}",deviceId,rnNA,registerorunregister);

		sendSEAEPMsg(deviceId, rnNA, registerorunregister, eidstr, rnNA, RNABILITY_SEAEP_TLV_VALUE_LEN, RN_ABILITY_REGISTER);
		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.RESOLVE_TLV,eidstr, rnNA,RNABILITY_SEAEP_TLV_VALUE_LEN,RN_ABILITY_REGISTER);
		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.RESOLVE_TLV,"0000000000000000000000000000000000000002", rnNA,RNABILITY_SEAEP_TLV_VALUE_LEN,RN_ABILITY_REGISTER);
		//String eidstr1 = HexUtil.strSEAHASH("2400dd01103702400072000000000074", rnNA.length());
		///sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,eidstr1, "2400dd01103702400072000000000074",RNABILITY_SEAEP_TLV_VALUE_LEN,RN_ABILITY_REGISTER);

		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,"0000000000000000000000000000000000000007", "2400dd01103702420032000000000033",RNLN_SEAEP_TLV_VALUE_LEN,LN_REGISTER);
		//sendSEAEPMsg(deviceId,rnNA,SEAEPMessage.DEREGISTER_TLV,EMPTYEID160, "2400dd01103702400068000000000069",RNABILITY_SEAEP_TLV_VALUE_LEN,RN_ABILITY_REGISTER);
	}

	private void initializeDevice(DeviceId deviceId){
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		if(deviceinfo==null) {
			int isdnbn = Constants.Device_DNBN.Device_NOTDNBN;
			if(DN_RN_List.contains(deviceId.toString()))
				isdnbn = Constants.Device_DNBN.Device_DN;
			if(BN_RN_List.contains(deviceId.toString()))
				isdnbn = Constants.Device_DNBN.Device_DN;
			deviceinfo = new DeviceInfo(deviceId,flowRuleService,packetService,groupService,appId,isdnbn);
			deviceinfomap.put(deviceId,deviceinfo);
		}
		boolean ifregisterrn = false;
		String interfaceipv6 = null;
		Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
		for (Interface intf : intfs) {
			List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
			if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
				//log.info("[multicast][initializeSeacastDataEntry]  intfIpAddresses.size():{}......",intfIpAddresses.size());
				for (int i = 0; i < intfIpAddresses.size(); i++) {
					IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
					if (ipAddress.isIp6()) {
						Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
						String ipv6Dst = HexUtil.bytesToHexString(ip6Prefix.address().toOctets());
						String ipv6DstMask = Util.getIpv6Netmask(ip6Prefix.prefixLength());
						interfaceipv6 = ipv6Dst;
						//log.info("deviceId:{},ipv6Dst:{},port:{}",deviceId,ipv6Dst,intf.connectPoint().port().toLong());
						if (ifregisterrn == false) {
							String existedip = deviceipmap.get(deviceId);
							log.info("deviceId:{},ipv6Dst:{},intf:{}", deviceId, ipv6Dst, intf);
							if (existedip == null) {
								if ((ifstaticdeviceipmap == false) || ((ifstaticdeviceipmap == true) && deviceipList.contains(ipv6Dst))) {
									log.info("deviceId:{},ipv6Dst:{}", deviceId, ipv6Dst);
									deviceipmap.put(deviceId, ipv6Dst);
									deviceinfo.addDeviceIp(ipv6Dst);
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
			deviceinfo.addDeviceIp(interfaceipv6);
			registerOrUnregisterRNAtrribute(deviceId, interfaceipv6, SEAEPMessage.REGISTER_TLV);
			ifregisterrn = true;
		}
	}

	//if ip is changed, this function should be called
	private void onInterfaceAddedOrRemoved(DeviceId deviceId,Interface intf, boolean isAdded) {
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		if(deviceinfo==null) {
			return;
		}
		boolean ifregisterrn = false;
		String interfaceipv6 = null;
		//updateAppServEntryByInterface(intf, isAdded);
		List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
		if ((!intfIpAddresses.isEmpty()) && (intfIpAddresses.size() != 0)) {
			//////log.info("[multicast][initializeSeacastDataEntry]  intfIpAddresses.size():{}......",intfIpAddresses.size());
			for (int i = 0; i < intfIpAddresses.size(); i++) {
				IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
				if (ipAddress.isIp6()) {
					Ip6Prefix ip6Prefix = ipAddress.toIpPrefix().getIp6Prefix();
					String ipv6Dst = HexUtil.bytesToHexString(ip6Prefix.address().toOctets());
					interfaceipv6 = ipv6Dst;
					log.info("deviceId:{},ipv6Dst:{},isAdded:{}", deviceId, ipv6Dst,isAdded);
					if(isAdded==true){
						deviceinfo.addDeviceIp(ipv6Dst);
						if (ifregisterrn == false) {
							String existedip = deviceipmap.get(deviceId);
							log.info("deviceId:{},ipv6Dst:{},intf:{}", deviceId, ipv6Dst, intf);
							if (existedip == null) {
								if ((ifstaticdeviceipmap == false) || ((ifstaticdeviceipmap == true) && deviceipList.contains(ipv6Dst))) {
									log.info("deviceId:{},ipv6Dst:{}", deviceId, ipv6Dst);
									deviceipmap.put(deviceId, ipv6Dst);
									deviceinfo.addDeviceIp(ipv6Dst);
									registerOrUnregisterRNAtrribute(deviceId, ipv6Dst, SEAEPMessage.REGISTER_TLV);
									ifregisterrn = true;
								}
							}
						}
					}
					else {
						deviceinfo.removeDeviceIp(ipv6Dst);
						deviceipmap.remove(deviceId, ipv6Dst);
					}
				}
			}
		}
		if (isAdded== true && ifregisterrn == false && interfaceipv6 != null && (deviceipmap.get(deviceId) == null)) {
			log.info("deviceId:{},ipv6Dst:{}", deviceId, interfaceipv6);
			deviceipmap.put(deviceId, interfaceipv6);
			deviceinfo.addDeviceIp(interfaceipv6);
			registerOrUnregisterRNAtrribute(deviceId, interfaceipv6, SEAEPMessage.REGISTER_TLV);
			ifregisterrn = true;
		}
	}

	private void onDefaultBlocksAddedByDevice(DeviceId deviceId) {
		try {
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			if(deviceinfo!=null){
				deviceinfo.initializeEntries();
			}


		} catch (Exception e) {
			log.error(e.getMessage(), e);
		}
	}

	//DeviceListener for device off line
	private class InternalDeviceListener implements DeviceListener {
		@Override
		public void event(DeviceEvent event) {
			DeviceId deviceId = event.subject().id();
			log.info("[multicast][DeviceListener] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
			switch (event.type()) {
				case DEVICE_AVAILABILITY_CHANGED: {
					if (!deviceService.isAvailable(deviceId)) {
						executor.execute(() -> {
							log.info("[multicast]device off line,deviceid:{}", deviceId);
							DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
							if(deviceinfo!=null){
								deviceinfo.removeOldFlowRules();

							}
							//log.debug("[multicast]DeviceListener removeoldflowrules end...");

							deleteEntriesByDevice(deviceId);
							setDefaultStatusByDeviceId(deviceId);
							deviceinfomap.remove(deviceId);
							deviceipmap.remove(deviceId);
							//log.debug("[multicast]DeviceListener end...");
							//log.debug("[multicast] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
						});
					}
					else{
						log.info("[multicast]device on line,deviceid:{}", deviceId);
						initializeDevice(deviceId);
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
			//////log.info("event.type(){},tableId{},deviceId:{}\n",event.type(),tableId,deviceId);
			switch (event.type()) {
				//case RULE_ADDED:
				//case RULE_UPDATED:
				case RULE_ADD_REQUESTED: {
					if (CheckDevice.checkPof(deviceId)) {
						NodeId master = mastershipService.getMasterFor(deviceId);

						if (Objects.equals(local, master)) {
							switch (rule.type()) {
								case FlowRuleType.TABLE_MOD://flow table
								{
									//log.info("TABLE_MOD addDefaultInstructionBlock deviceid:{},tableId:{},isMulticastTable.contains(rule):{}\n",deviceId,tableId,isMulticastTable(tableId));
									//if (isMulticastTable(tableId)) {
										//log.debug("[Multicast]allMulticastTablesInstalled({})={}, instructionBlockSentCache.size(deviceId)={} rule.tableId()={}.",deviceId,allMulticastTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId),rule.tableId());

										//if (instructionBlockSentCache.size(deviceId) == 0) {
											executor.execute(() -> {
												DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
												if(deviceinfo==null) {
													int isdnbn = Constants.Device_DNBN.Device_NOTDNBN;
													if(DN_RN_List.contains(deviceId.toString()))
														isdnbn = Constants.Device_DNBN.Device_DN;
													if(BN_RN_List.contains(deviceId.toString()))
														isdnbn = Constants.Device_DNBN.Device_DN;
													deviceinfo = new DeviceInfo(deviceId,flowRuleService,packetService,groupService,appId,isdnbn);
												}

											});
										//}
									//} else {
										//log.debug("[Multicast]table wrong For Multicast App. deviceid={},rule.tableId()={},allMulticastTablesInstalled:{},instructionBlockSentCache.size(deviceId):{}",deviceId,rule.tableId(),allMulticastTablesInstalled(deviceId),instructionBlockSentCache.size(deviceId));
									//}
								}
								break;
								case FlowRuleType.INSTRUCTION_BLOCK_MOD://instruction block
								{
									//TODO?
									break;
								}
								case FlowRuleType.FLOW_MOD://flow entry
								{
									TrafficSelector selector = rule.selector();
									int priority = rule.priority();

									//if (isMulticastTable(tableId) == false)
										//return;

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
				if (CheckDevice.checkPof(deviceId)||CheckDevice.checkP4(deviceId)) {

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
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		if(deviceinfo!=null){
			deviceinfo.removeOldFlowRules();
		}
		setDefaultStatusByDeviceId(deviceId);
	}


	private class InternalInterfaceListener implements InterfaceListener {
		@Override
		public void event(InterfaceEvent event) {
			DeviceId deviceId = event.subject().connectPoint().deviceId();

			switch (event.type()) {
				case INTERFACE_ADDED: {
					onInterfaceAddedOrRemoved(deviceId,event.subject(), true);
				}
				break;
				case INTERFACE_UPDATED: {
					Interface oldIntf = event.prevSubject();
					Interface newIntf = event.subject();
					if (!newIntf.mac().equals(oldIntf.mac())) {//TODO6:should we ignore the change of mac...
						onInterfaceAddedOrRemoved(deviceId,oldIntf, false);
						onInterfaceAddedOrRemoved(deviceId,newIntf, true);
					}
					//log.debug("[multicast]INTERFACE_UPDATED");
				}
				break;
				case INTERFACE_REMOVED: {
					onInterfaceAddedOrRemoved(deviceId,event.subject(), false);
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
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);

			Optional<TableId> tableId = pkt.table();
			TableId tableidd = tableId.get();
			int tableidInt = -1;
			if (tableId.isPresent()) {
				if (tableidd instanceof IndexTableId) {
					//////log.info("+++  pkt.table().get() = "+tableidd);
					IndexTableId tid = (IndexTableId) tableidd;
					tableidInt = tid.id().intValue();
					//log.info("+++  tableidInt = "+tableidInt);
					if ((deviceinfo!=null)&&!(deviceinfo.isMulticastTable(tableidInt))) {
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
				if ((dstPort == Constants.SEAEP_SRCPORT) && ((srcPort == seaepGlobalPort) || (srcPort == seaepLevel1Port) || (srcPort == seaepLevel2Port) || (srcPort == seaepLevel3Port))) {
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
				} else if ((dstPort == Constants.SEASWINFO_COLLECTION_PORT) && (srcPort == Constants.SEASWINFO_COLLECTION_PORT)) {
					log.info("SEASW info collection!");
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
				} else if (dstPort == Constants.UE2DN_HELLO_PORT) {
					byte[] udpPacket = udp.serialize();
					//src ipv6
					byte[] srcIpv6Address = ipv6Pkt.getSourceAddress();
					String srcIpv6AddressToString = HexUtil.bytesToHexString(srcIpv6Address);
					//dst ipv6
					byte[] dstIpv6Address = ipv6Pkt.getDestinationAddress();
					String dstIpv6AddressToString = HexUtil.bytesToHexString(dstIpv6Address);
					UE2DNHelloMsgHandler(deviceId, srcIpv6AddressToString, dstIpv6AddressToString);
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

			switch(seacasttype) {
				//register msg
				case(0x21):{
					//log.info("[multicast][seacastMsgHandler] seacasttype==0x21,Register*****");
					seacastRegisterMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					registerpacketnum++;
				}
				break;
				case(0x22):{
					seacastDeRegisterMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					deregisterpacketnum++;
				}
				break;
				case(0x23):{
					//RN and LN can receive seacast join msg
					seacastJoinMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					joinpacketnum++;
				}
				break;
				case(0x24):{
					//graft
					seacastGraftMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					graftpacketnum++;
				}
				break;
				case(0x25):{
					//graft ack
					seacastGraftACKMsgHandler(pktinTableId, inport, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					graftackpacketnum++;
				}
				break;
				case(0x26):{
					//prune
					seacastPruneMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
				}
				break;
				case(0x27):{
					//peer_join
					log.info("[multicast][seacastMsgHandler] seacasttype==0x27,deviceid:{},eid:{},nxt ip:{},prev ip:{}", deviceId, dstEidByteHexString, srcIpv6AddressToString, dstIpv6AddressToString);
					seacastPeerJoinMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					peer_joinpacketnum++;
				}
				break;
				case(0x28): {
					//peer_graft
					seacastPeerGraftMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
					peer_graftpacketnum++;
				}
				break;
				case(0x29): {
					//peer_prune
					log.info("[multicast][seacastMsgHandler] seacasttype==0x29, deviceid:{}, eid:{}, deviceIP:{}", deviceId, dstEidByteHexString, deviceIp);
					seacastPeerPruneMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString);
				}
				break;
				default:
					break;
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
				log.info("deviceid:{},eid:{},msib has existed,update due time",deviceId,dstEidByteHexString);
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

			//if this eid has been in mfib,update time and send graft
			if (mftlist != null) {//&&deviceidmftlist!=null){
				forwardjoin = false;
				creategraft = true;
				Iterator<MFT> it = mftlist.iterator();
				while (it.hasNext()) {
					MFT mftinfo = it.next();
					if (mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == false) {
						//normal_mft = true;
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
							DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
							int forwardTableId = deviceinfo.getFirstTableId();
							////log.info("deviceid:{},eid:{},srcip:{},This eid has been in mfib,update time and send join to prev ip:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,previp);
							//send join to prev ip
							createSeacastControlMsg(deviceId, forwardTableId, dstEidByte, srcIpv6Address, HexUtil.hexStringToBytes(previp), (byte) 0x23);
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
				DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
				int forwardTableId = deviceinfo.getFirstTableId();
				log.info("deviceid:{},eid:{},srcip:{},dstip:{},forward join msg to Table:{}", deviceId, dstEidByteHexString, srcIpv6AddressToString, dstIpv6AddressToString, forwardTableId);
				deviceinfo.packetOut(deviceId, forwardTableId, ByteBuffer.wrap(ethPkt.serialize()));
				//deviceinfo.packetOut(deviceId,forwardTableId_for_Vlan,ByteBuffer.wrap(ethPkt.serialize()));
				//deviceinfo.packetOut(deviceId,forwardTableId_for_Qinq,ByteBuffer.wrap(ethPkt.serialize()));
			}
			if (creategraft == true) {
				DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
				int forwardTableId = deviceinfo.getFirstTableId();
				//create graft
				log.info("deviceid:{},eid:{},srcip:{},dstip:{},create graft msg", deviceId, dstEidByteHexString, dstIpv6AddressToString, srcIpv6AddressToString);
				createSeacastControlMsg(deviceId, forwardTableId, dstEidByte, dstIpv6Address, srcIpv6Address, (byte) 0x24);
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
						if (mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == false) {
							mftinfo.getOrSetTime(2, 1, System.currentTimeMillis());//jointime
							graftSentmap.put(mftinfo, srcIpv6AddressToString);
						}
					}
				}
			}
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			int forwardTableId = deviceinfo.getFirstTableId();
			//create graft
			createSeacastControlMsg(deviceId, forwardTableId, dstEidByte, HexUtil.hexStringToBytes(deviceIp), srcIpv6Address, (byte) 0x24);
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
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			int forwardTableId = deviceinfo.getFirstTableId();

			while (it.hasNext()) {
				MFT mftinfo = it.next();
				//////log.info("seacasttype==0x24,deviceid:{},dstEidByteHexString:{},mftlist:{},mftinfo device:{}",deviceId,dstEidByteHexString,mftlist.size(),mftinfo.getDeviceId());
				if (mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == false) {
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
					createSeacastControlMsg(deviceId, forwardTableId, dstEidByte, HexUtil.hexStringToBytes(deviceIp), srcIpv6Address, (byte) 0x25);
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
				createSeacastControlMsg(deviceId, forwardTableId, dstEidByte, HexUtil.hexStringToBytes(deviceIp), srcIpv6Address, (byte) 0x25);
			}
			if (dstIpv6AddressToString.equals(deviceIp) == false) {
				log.info("deviceid:{},deviceip:{},dstIpv6Address:{},eid:{},mftlist:{},send graft", deviceId, deviceIp, HexUtil.bytesToHexString(dstIpv6Address), dstEidByteHexString, mftlist.size());
				//forward graft
				//deviceinfo.packetOut(deviceId,forwardTableId,ByteBuffer.wrap(ethPkt.serialize()));
				createSeacastControlMsg(deviceId, forwardTableId, dstEidByte, HexUtil.hexStringToBytes(deviceIp), dstIpv6Address, (byte) 0x24);
			}
		}

		private void seacastGraftACKMsgHandler(int pktinTableId, long inport, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			if(deviceinfo==null){
				log.info("no such device({})",deviceId);
				return ;
			}
			short vlan = ethPkt.getVlanID();
			MacAddress srcmac = ethPkt.getSourceMAC();
			nxtipmacmap.put(srcIpv6AddressToString, srcmac);
			nxtipvlanmap.put(srcIpv6AddressToString, vlan);
			nxtipportmap.put(srcIpv6AddressToString, inport);
			boolean peer_mft = false;
			boolean normal_mft = false;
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
				DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
									if(deviceinfo==null){
										log.info("no such device({})",deviceId);
										return ;
									}
									deviceinfo.addSeacastDataEntry(deviceId,dstEidByteHexString,newmft,deviceip);
				*/
				return;
			}
			//log.info("[multicast][seacastMsgHandler] seacasttype==0x25,deviceid:{},eid:{},nxt ip:{},mftlist.size():{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,mftlist.size());
			//judge if existed mfts has entries of this eid and device
			Iterator<MFT> it = mftlist.iterator();
			while (it.hasNext()) {
				MFT mftinfo = it.next();
				//////log.info("[multicast][seacastMsgHandler] seacasttype==0x25,deviceid:{},mft deviceid:{},eid:{},nxt ip:{},mftlist.size():{},mftinfo.containsNxtIP(srcIpv6AddressToString):{}",deviceId,mftinfo.getDeviceId(),dstEidByteHexString,srcIpv6AddressToString,mftlist.size(),mftinfo.containsNxtIP(srcIpv6AddressToString));
				if (mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == false) {
					normal_mft = true;
					graftSentmap.remove(mftinfo);
					//this nxtip has not been in mfib,add nxt ip
					if (mftinfo.containsNxtIP(srcIpv6AddressToString) == -1) {
						//log.info("[multicast][seacastMsgHandler] seacasttype==0x25");
						mftinfo.getOrSetTime(2, 2, System.currentTimeMillis());//GraftACKTime
						mftinfo.addOrRemoveNxtIP(1, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
						deviceinfo.addOrRemoveNxtIP(1, srcIpv6AddressToString);
						deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, mftinfo, deviceIp,null,deviceidmftlist);
						sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.REGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
					} else {
						//this nxtip has been in mfib,update time
						//////log.info("[multicast][seacastMsgHandler] seacasttype==0x25 update nxtip due time");
						mftinfo.addOrRemoveNxtIP(1, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
					}
					return;
				}
				if(mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == true){
					peer_mft = true;
				}
			}
			if(peer_mft == true && normal_mft == false){
				MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
				mftlist.add(newmft);
				eidmftmap.put(dstEidByteHexString,mftlist);
				deviceidmftlist.add(newmft);
				deviceidmftmap.put(deviceId,deviceidmftlist);
				graftSentmap.remove(newmft);
				newmft.getOrSetTime(2, 2, System.currentTimeMillis());
				deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, newmft, deviceIp,null,deviceidmftlist);
				return;
			}
			//this device has no entries of this eid,add
			log.info("seacasttype==0x25,deviceid:{},eid({} isn't in mft", deviceId, dstEidByteHexString);
			MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
			mftlist.add(newmft);
			deviceidmftlist.add(newmft);
			graftSentmap.remove(newmft);
			newmft.getOrSetTime(2, 2, System.currentTimeMillis());//GraftACKTime
			deviceinfo.addOrRemoveNxtIP(1, srcIpv6AddressToString);
			deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, newmft, deviceIp,null,deviceidmftlist);
		}

		private void seacastPruneMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			if(deviceinfo==null){
				log.info("no such device({})",deviceId);
				return ;
			}

			Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
			if (mftlist == null) {
				log.info("seacasttype==0x26,eid({}) isn't in mft",dstEidByteHexString);
				return;
			}
			Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
			if (devicemftlist == null)
				return;
			int forwardTableId = deviceinfo.getFIBTableId();
			log.info("deviceid:{},eid:{},remove nxt ip:{},mftlist size:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,mftlist.size());
			Iterator<MFT> it = mftlist.iterator();
			while (it.hasNext()) {
				MFT mftinfo = it.next();
				if (mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == false) {
					log.info("deviceid:{},eid:{},remove nxt ip:{},nxt ip num:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,mftinfo.getNxtIPNum());

					int nxtipsize = mftinfo.addOrRemoveNxtIP(2, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
					log.info("deviceid:{},eid:{},remove nxt ip:{},nxt ip num:{}",deviceId,dstEidByteHexString,srcIpv6AddressToString,nxtipsize);
					if (nxtipsize == 0) {

						try {
							it.remove();
						} catch (Exception e) {
							////log.info("remove error:"+e);
						}
						MST mst = eidmstmap.get(dstEidByteHexString);
						if (Constants.ifusedeviceip == true) {
							////log.info("deviceid:{},eid:{},remove data entries,\n",deviceId,dstEidByteHexString);
							if(mst!=null&&mst.isfromdn==true) {
								deviceinfo.removeSeacastDataEntry(deviceId, mftinfo, deviceIp,mst);
							}
							else{
								deviceinfo.removeSeacastDataEntry(deviceId, mftinfo, deviceIp,null);
							}

							mftinfo.getOrSetTime(2, 1, 0L);//JoinTime
							mftinfo.getOrSetTime(2, 2, 0L);//GraftACKTime
							mftinfo.getOrSetTime(2, 3, 0L);//FlowmodTime

							//////log.info("remove data entries,deviceid:{}\n",deviceId,dstEidByteHexString);

							//////log.info("deviceid:{},eid:{},mst:{},remove data entries\n",deviceId,dstEidByteHexString,mst);
							if ((mst == null) || (mst != null && !deviceId.equals(mst.getDeviceId())))
								sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
						}
						//////log.info("deviceid:{},eid:{}remove data entries\n",deviceId,dstEidByteHexString);
						//this eid has no mft
						if (mftlist.size() == 0)
							eidmftmap.remove(dstEidByteHexString);

						String previp = mftinfo.getOrSetPrevIp(1, null);
						log.info("deviceid:{},eid:{},device_ip:{},previp:{},forward prune\n",deviceId,dstEidByteHexString,deviceIp,previp);
						//forward prune
						if (deviceIp.equals(previp) == false)
							createSeacastControlMsg(deviceId, deviceinfo.getFirstTableId(), dstEidByte, HexUtil.hexStringToBytes(deviceIp), HexUtil.hexStringToBytes(previp), (byte) 0x26);


						//////log.info("deviceid:{},eid:{},remove data entries\n",deviceId,dstEidByteHexString);
						//delete mft in device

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
						if (devicemftlist == null || devicemftlist.size() ==0)
							deviceidmftmap.remove(deviceId);

						//sendControlMsg(deviceId,pkt,ethPkt,connectPoint,(byte)0x26);
					}
					else {
                        //log.info("check and build entry.");
                        deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, mftinfo, deviceIp, null, devicemftlist);
                    }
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
							//point += SEAEPMessage.CID_LEN;
						}

						String na = eidna.substring(40);
						log.info("eidna[{}]:{},na:{}",i,eidna,na);
						point += SEAEPMessage.NA_LEN;
						if (SEAEP_useCID && format == 2) {//结果中包含TAG
							log.info("");
							byte[] tlvlenbyte = Arrays.copyOfRange(sig, point, point + SEAEPMessage.TLV_LEN);
							byte tlvlenhigh = tlvlenbyte[0];
							byte tlvlenlow = tlvlenbyte[1];
							int tlvlen = (int) high << 8;
							tlvlen += low;
							point += tlvlen;
						}

						//if ((ifstaticdeviceipmap == true) && !deviceipList.contains(na)) {//if(!existedvalues.contains(na)){
						////log.info("send deregister");
						//sendSEAEPMsg(deviceId, localIpv6AddressToString, SEAEPMessage.DEREGISTER_TLV, EMPTYEID160, na, RNABILITY_SEAEP_TLV_VALUE_LEN, RN_ABILITY_REGISTER);
						//}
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
							nnnmc.seanet.multicast4.SEAEPRegisterTLV registerinfo = registerwaitingmap.get(requestIDBytesStr);//EMPTYEID160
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
							nnnmc.seanet.multicast4.SEAEPRegisterTLV registerinfo = registerwaitingmap.get(requestIDBytesStr);
							log.info("register fail!registerinfo.deviceId:{},registerinfo.na:{},registerinfo.eid:{},registerinfo.tlv_value_len:{}",registerinfo.deviceId,registerinfo.na,registerinfo.eid,registerinfo.tlv_value_len);
							sendSEAEPMsg(registerinfo.deviceId, registerinfo.na, SEAEPMessage.REGISTER_TLV, registerinfo.eid, registerinfo.na, registerinfo.tlv_value_len, registerinfo.tlv_value);
							registerwaitingmap.remove(requestIDBytesStr);
						}
						if (type == SEAEPMessage.DEREGISTER_RESP_TLV) {
							nnnmc.seanet.multicast4.SEAEPUnRegisterTLV unregisterinfo = unregisterwaitingmap.get(requestIDBytesStr);
							sendSEAEPMsg(unregisterinfo.deviceId, unregisterinfo.na, SEAEPMessage.DEREGISTER_TLV, unregisterinfo.eid, unregisterinfo.na, unregisterinfo.tlv_value_len, unregisterinfo.tlv_value);
							unregisterwaitingmap.remove(requestIDBytesStr);
						}
					}
				}
			} catch (Exception e) {
				////log.info("mcastSEAEPMsgHandler error:"+e);
			}
		}

		private void seacastPeerJoinMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] peerinfo, String peerinfoByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			log.info("BN_or_DN's RN,deviceIp:{},deviceId:{},isBNRN:{},isDNRN:{}", deviceIp,deviceId.toString(),BN_RN_List.contains(deviceId.toString()),DN_RN_List.contains(deviceId.toString()));
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			if(deviceinfo==null){
				log.info("no such device({})",deviceId);
				return ;
			}
			int ethTableId = deviceinfo.getFirstTableId();
			int forwardTableId = deviceinfo.getFIBTableId();
			if (DN_RN_List.contains(deviceId.toString())==false && BN_RN_List.contains(deviceId.toString())==false && dstIpv6AddressToString.equals(deviceIp)==false) {
				log.info("this isn't BN or DN or dstip,forward");
				deviceinfo.packetOut(deviceId, forwardTableId , ByteBuffer.wrap(ethPkt.serialize()));
			}
			if (DN_RN_List.contains(deviceId.toString())) {
				Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
				Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
				boolean normal_mft = false;
				boolean peer_mft = false;
				boolean forwardjoin = false;
				boolean creategraft = false;
				boolean ifpeerinfo_nxtip = false;
				boolean UE_First_Join = false;
				//if this eid has been in mfib
				if (mftlist != null) {
					forwardjoin = false;
					creategraft = true;
					Iterator<MFT> it = mftlist.iterator();
					while (it.hasNext()) {
						MFT mftinfo = it.next();
						if (mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == true) {
							peer_mft = true;
							//if peerinfo has been in nxt_ip_list,update time,save UE info and send graft
							if (mftinfo.containsNxtIP(peerinfoByteHexString) == 0) {
								ifpeerinfo_nxtip = true;
							}
							//if peerinfo is not in nxt_ip_list,create......
							else {
								ifpeerinfo_nxtip = false;
							}
							mcastDNRNControlJoinMsgHandler(pktinTableId, ethPkt, deviceId, deviceIp, dstEidByte, dstEidByteHexString, peerinfo, peerinfoByteHexString, srcIpv6Address, srcIpv6AddressToString, dstIpv6Address, dstIpv6AddressToString, ifpeerinfo_nxtip);
						}
						if(mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == false){
							normal_mft = true;
						}
					}
					if(peer_mft == false && normal_mft == true){
						MFT newmft = new MFT(deviceId,dstEidByteHexString,deviceIp,peerinfoByteHexString,srcIpv6AddressToString,System.currentTimeMillis()+peerjoinDueTime);
						newmft.getOrSetTime(2,1,System.currentTimeMillis());
						mftlist.add(newmft);
						eidmftmap.put(dstEidByteHexString,mftlist);
						devicemftlist.add(newmft);
						deviceidmftmap.put(deviceId,devicemftlist);
						MST mst = eidmstmap.get(dstEidByteHexString);
						if(mst!=null&&mst.isfromdn==true) {
							deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, newmft, deviceIp, mst,devicemftlist);
						}
						else
							deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, newmft, deviceIp, null,devicemftlist);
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
							UE_First_Join = true;
							log.info("This eid:{} is in mSib", dstEidByteHexString);
						} else {
							forwardjoin = true;
							creategraft = false;
							UE_First_Join = false;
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
					log.info("deviceid:{},eid:{},srcip:{},dstip:{},forward peer_join msg to Table:{}", deviceId, dstEidByteHexString, srcIpv6AddressToString, dstIpv6AddressToString, ethTableId);
					deviceinfo.packetOut(deviceId, ethTableId, ByteBuffer.wrap(ethPkt.serialize()));
				}
				if (creategraft == true) {
					log.info("deviceid:{},eid:{},srcip:{},dstip:{},create peer_graft msg", deviceId, dstEidByteHexString, deviceIp, srcIpv6AddressToString);
					createSeacastPeerControlMsg(deviceId, ethTableId, dstEidByte, HexUtil.hexStringToBytes(deviceIp), srcIpv6Address, peerinfo,(byte) 0x28);
				}
				if(UE_First_Join == true){
					MFT newmft = new MFT(deviceId,dstEidByteHexString,deviceIp,peerinfoByteHexString,srcIpv6AddressToString,System.currentTimeMillis()+peerjoinDueTime);
					newmft.getOrSetTime(2,1,System.currentTimeMillis());
					mftlist = Collections.synchronizedSet(new HashSet<MFT>());
					mftlist.add(newmft);
					eidmftmap.put(dstEidByteHexString, mftlist);
					devicemftlist = Collections.synchronizedSet(new HashSet<MFT>());
					devicemftlist.add(newmft);
					deviceidmftmap.put(deviceId, devicemftlist);
					log.info("new mft has been added.It last until:{}",newmft.getUeDueTime(srcIpv6AddressToString));
					MST mst = eidmstmap.get(dstEidByteHexString);
					if(mst!=null&&mst.isfromdn==true) {
						deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, newmft, deviceIp, mst,devicemftlist);
					}
					else
						deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, newmft, deviceIp, null,devicemftlist);
				}
			}
			if(BN_RN_List.contains(deviceId.toString())){
				log.info("deviceid:{},deviceIp:{},dstip:{},forward join msg", deviceId, deviceIp, dstIpv6AddressToString);
				//if (dstIpv6AddressToString.equals(deviceIp)) {
				IPv6 ipv6pkt = (IPv6) ethPkt.getPayload();
				forwardPeerMsg(deviceId,deviceIp,ethPkt,ipv6pkt);
				//deviceinfo.packetOut(deviceId, forwardTableId, ByteBuffer.wrap(new_ethPkt));
				log.info("this is BN RN,deviceid:{},eid:{},srcip:{},dstip:{},forward peer_join msg to Table:{}", deviceId, dstEidByteHexString, srcIpv6AddressToString, dstIpv6AddressToString, forwardTableId);
				//}
			}
		}

		private void mcastDNRNControlJoinMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] peerinfo, String peerinfoByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString, boolean ifpeerinfo_nxtip) {
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			if(deviceinfo==null){
				log.info("no such device({})",deviceId);
				return ;
			}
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
				MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, peerinfoByteHexString, srcIpv6AddressToString, System.currentTimeMillis() + peerjoinDueTime);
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
					if (mft.getDeviceId().equals(deviceId) && mft.ifpeerRN() == true) {
						if (ifpeerinfo_nxtip == true) {
							log.info("[BN_RN_NA] as NXT_IP contained,update due time.");
							if (devicemftList.contains(mft)) {
								devicemftList.remove(mft);
							}
							mft.addOrRemoveNxtIP(1, peerinfoByteHexString, System.currentTimeMillis() + peerjoinDueTime);
							mft.addOrRemoveUeinfo(1, srcIpv6AddressToString, System.currentTimeMillis() + peerjoinDueTime);
							mft.getOrSetTime(2,1,System.currentTimeMillis());
							//graftSentmap.put(mft, peerinfoByteHexString);
							devicemftList.add(mft);
						} else {
							log.info("[BN_RN_NA] as NXT_IP NOT contained! Build new MFT and new Entry.");
							mftList.remove(mft);
							MFT newmft = new MFT(deviceId, dstEidByteHexString, deviceIp, peerinfoByteHexString, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
							newmft.getOrSetTime(2, 1, System.currentTimeMillis());
							mftList.add(newmft);
							devicemftList.add(newmft);
							//graftSentmap.put(mft, peerinfoByteHexString);
							MST mst = eidmstmap.get(dstEidByteHexString);
							if(mst!=null&&mst.isfromdn==true) {
								deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, newmft, deviceIp, mst,devicemftList);
							}
							else
								deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, newmft, deviceIp, null,devicemftList);
						}
					}
				}
			}
		}

		private void seacastPeerGraftMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] peerinfo, String peerinfoByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			int ethTableId = deviceinfo.getFirstTableId();
			if (BN_RN_List.contains(deviceId.toString())) {
				MST mst = eidmstmap.get(dstEidByteHexString);
				//msib has not existed
				if (mst == null) {
					log.info("deviceid:{},eid:{},msib has not existed", deviceId, dstEidByteHexString);
					MST newmst = new MST(deviceId, dstEidByteHexString, srcIpv6AddressToString, System.currentTimeMillis() + sourceDueTime);
					eidmstmap.put(dstEidByteHexString, newmst);
					newmst.isfromdn = false;
					sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.REGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, RN_REGISTER);
				}
				else{
					mst.updateDue(System.currentTimeMillis() + sourceDueTime);

				}
				log.info("BN,forward graft to UE");
				IPv6 ipv6pkt = (IPv6) ethPkt.getPayload();
				deviceinfo.packetOut(deviceId, ethTableId , ByteBuffer.wrap(ethPkt.serialize()));
				//forwardPeerMsg(deviceId,deviceIp,ethPkt,ipv6pkt);//delete idp
				return;
			}
			log.info("forward graft to UE");
			//deviceinfo.packetOut(deviceId, Constants.forwardTableId_for_Ipv6 , ByteBuffer.wrap(ethPkt.serialize()));
			deviceinfo.packetOut(deviceId, ethTableId , ByteBuffer.wrap(ethPkt.serialize()));
		}


		private void seacastPeerPruneMsgHandler(int pktinTableId, Ethernet ethPkt, DeviceId deviceId, String deviceIp, byte[] dstEidByte, String dstEidByteHexString, byte[] peerinfo, String peerinfoByteHexString, byte[] srcIpv6Address, String srcIpv6AddressToString, byte[] dstIpv6Address, String dstIpv6AddressToString) {
			log.info("Recv 0x29 deviceId:{}",deviceId);
			DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
			if(deviceinfo==null){
				log.info("no such device({})",deviceId);
				return ;
			}
			if (DN_RN_List.contains(deviceId.toString())==false && BN_RN_List.contains(deviceId.toString())==false && dstIpv6AddressToString.equals(deviceIp)==false) {
				log.info("this isn't BN or DN or dstip,forward");
				deviceinfo.packetOut(deviceId, deviceinfo.getFIBTableId() , ByteBuffer.wrap(ethPkt.serialize()));
			}
			if (BN_RN_List.contains(deviceId.toString())) {
				log.info("Recv 0x29 forward prune");
				IPv6 ipv6pkt = (IPv6) ethPkt.getPayload();
				forwardPeerMsg(deviceId,deviceIp,ethPkt,ipv6pkt);
				return;
			}
			if (DN_RN_List.contains(deviceId.toString())) {
				log.info("DN_RN Recv 0x29");
				boolean needs_source = false;
				int forwardTableId = deviceinfo.getFirstTableId();
				Set<MFT> mftlist = eidmftmap.get(dstEidByteHexString);
				Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
				MST mst = eidmstmap.get(dstEidByteHexString);

				if(mftlist == null){
					return;
				}
				Iterator<MFT> it = mftlist.iterator();
				while (it.hasNext()) {
					MFT mftinfo = it.next();
					if (mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == true) {
						int UElistsize = mftinfo.addOrRemoveUeinfo(2, srcIpv6AddressToString, 0L);
						if (UElistsize == 0 ) {
							log.info("Recv 0x29，delete Seacast Data Entry");
							if(mst!=null&&mst.isfromdn==true) {
								deviceinfo.removeSeacastDataEntry(deviceId, mftinfo, deviceIp,mst);
							}
							else{
								deviceinfo.removeSeacastDataEntry(deviceId, mftinfo, deviceIp,null);
							}
							it.remove();
							if (mftlist == null || mftlist.size() == 0) {
								eidmftmap.remove(dstEidByteHexString);
								//eidmstmap.remove(dstEidByteHexString);
								//sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
							}

							if(devicemftlist == null){
								return;
							}
							Iterator<MFT> devicemftit = devicemftlist.iterator();
							while (devicemftit.hasNext()) {
								MFT devicemftinfo = devicemftit.next();
								if (mftinfo.equals(devicemftinfo)) {
									devicemftit.remove();
								}
								if(devicemftlist == null || devicemftlist.size() ==0){
									deviceidmftmap.remove(deviceId);
								}
							}
						}
						log.info("check and build entry.");
						if(mst!=null&&mst.isfromdn==true) {
							deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, mftinfo, deviceIp, mst,mftlist);
						}
						else
							deviceinfo.addSeacastDataEntry(deviceId, dstEidByteHexString, mftinfo, deviceIp, null,mftlist);
					}
					if(mftinfo.getDeviceId().equals(deviceId) && mftinfo.ifpeerRN() == false){
						needs_source = true;
					}
				}
				if(needs_source == false){
					eidmstmap.remove(dstEidByteHexString);
					sendSEAEPMsg(deviceId, deviceIp, SEAEPMessage.DEREGISTER_TLV, dstEidByteHexString, deviceIp, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);
				}
			}
		}

		private void UE2DNHelloMsgHandler(DeviceId deviceId, String srcIpv6AddressToString, String dstIpv6AddressToString) {
			log.info("Recv UE2DNHello deviceId:{}", deviceId);
			String deviceIp = deviceipmap.get(deviceId);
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
			byte[] data = new byte[1];
			data[0] = 0x31;
			createUE2DNHelloMsg(deviceId,deviceIp,srcIpv6AddressToString,data);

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

		//int tableid = Constants.forwardTableId_for_Ipv6;
		//////log.info("deviceId:{},tableid:{},srcIp:{},dstIp:{}",deviceId,tableid,HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp));
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		if(deviceinfo==null){
			log.info("no such device({})",deviceId);
			return ;
		}
		deviceinfo.packetOut(deviceId, forwardTableId, ByteBuffer.wrap(eth.serialize()));
		//deviceinfo.packetOut(deviceId,forwardTableId_for_Vlan,ByteBuffer.wrap(eth.serialize()));
		//deviceinfo.packetOut(deviceId,forwardTableId_for_Qinq,ByteBuffer.wrap(eth.serialize()));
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
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		if(deviceinfo==null){
			log.info("no such device({})",deviceId);
			return ;
		}
		deviceinfo.packetOut(deviceId, tableid, ByteBuffer.wrap(eth.serialize()));

		//deviceinfo.packetOut(eth, outport.connectPoint());
	}

	private void createUE2DNHelloMsg(DeviceId deviceId, String localIP, String dstIP, byte[] payload) {
		////log.info("localIP:{},dstIP:{}", localIP, dstIP);
		UDP udpmsg = new UDP();

		udpmsg.setSourcePort(Constants.UE2DN_HELLO_PORT);
		udpmsg.setDestinationPort(Constants.UE2DN_HELLO_PORT);
		udpmsg.resetChecksum();

		udpmsg.setPayload(new Data(payload));

		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		int ethTableId = deviceinfo.getFirstTableId();
		sendUDPPacketOutMsgToTable(deviceId, ethTableId, null, HexUtil.hexStringToBytes(localIP), null, HexUtil.hexStringToBytes(dstIP), (byte) 255, (short) -1, udpmsg);
	}

	private void createSeacastPeerControlMsg(DeviceId deviceId,int forwardTableId,byte[] mcastEid,byte[] srcIp,byte[] dstIp,byte[] peerIp,byte ControlType) {
		log.info("eid:{},srcIp:{},dstIp:{},ControlType:{}",HexUtil.bytesToHexString(mcastEid),HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp),Integer.toHexString(ControlType));
		byte[] dstseadpdata = new byte[EID_HEADER_LEN+SEACAST_LEN+16];
		dstseadpdata[0] = EIDPROTO_SEADP;
		dstseadpdata[1] = (byte)EID_HEADER_LEN;
		System.arraycopy(mcastEid,0,dstseadpdata,24,20);
		dstseadpdata[EID_HEADER_LEN] = ControlType;
		System.arraycopy(peerIp, 0, dstseadpdata, EID_HEADER_LEN+SEACAST_LEN,  16);
		//if(SeacastTableType == OFTableType.OF_MM_TABLE)
		//sendPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,IPPROTO_EID,dstseadpdata);
		//else
		sendPacketOutMsgToTable(deviceId,forwardTableId,srcIp,dstIp,IPPROTO_EID,dstseadpdata);
		//sendPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,IPPROTO_EID,dstseadpdata);
		//////////log.info("eid:{},ControlType:{},dstseadpdata:{}",mcastEid,ControlType,dstseadpdata);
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

	private byte[] serializeRegisterSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level,boolean usecid, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
		int totalLen = SEAEPMessage.TYPE_LEN + SEAEPMessage.REQUESTID_LEN + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN + SEAEPMessage.LEVEL_LEN + SEAEPMessage.TTL_LEN + SEAEPMessage.FLAG_LEN + SEAEPMessage.TIMESTAMP_LEN + SEAEPMessage.TLV_LEN + tlv_value_len;
		ByteArrayOutputStream baos = new ByteArrayOutputStream(totalLen);
		try {
			baos.write(type);
			baos.write(requestIDBytes);
			baos.write(HexUtil.hexStringToBytes(eid));
			if (usecid) {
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

	private byte[] serializeUnRegisterSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level, boolean usecid,byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
		int totalLen = SEAEPMessage.TYPE_LEN + SEAEPMessage.FLAG_LEN + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN + SEAEPMessage.TIMESTAMP_LEN;
		ByteArrayOutputStream baos = new ByteArrayOutputStream(totalLen);
		try {
			baos.write(type);
			baos.write(requestIDBytes);

			if (usecid) {
				baos.write(SEAEPMessage.PAD_EIDCIDNA);
			} else {
				baos.write(moveFlag);
			}
			baos.write(HexUtil.hexStringToBytes(eid));
			if (usecid) {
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


	private byte[] serializeUnRegisterSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
		int totalLen = SEAEPMessage.TYPE_LEN + SEAEPMessage.FLAG_LEN + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN + SEAEPMessage.TIMESTAMP_LEN;
		ByteArrayOutputStream baos = new ByteArrayOutputStream(totalLen);
		try {
			baos.write(type);
			baos.write(requestIDBytes);

			if (SEAEP_useCID) {
				baos.write(SEAEPMessage.PAD_EIDCIDNA);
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

	private byte[] serializeUnRegisterEIDNAsSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level, boolean usecid, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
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

	private byte[] serializeResolveSEAEP(byte type, byte[] requestIDBytes, String eid, String na, byte level,boolean usecid, byte ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
		int totalLen = SEAEPMessage.TYPE_LEN + SEAEPMessage.REQUESTID_LEN + SEAEPMessage.EID_LEN + SEAEPMessage.NA_LEN + SEAEPMessage.LEVEL_LEN + SEAEPMessage.TTL_LEN + SEAEPMessage.FLAG_LEN + SEAEPMessage.TIMESTAMP_LEN + SEAEPMessage.TLV_LEN + tlv_value_len;
		ByteArrayOutputStream baos = new ByteArrayOutputStream(totalLen);
		try {
			baos.write(type);
			baos.write((byte) 0);
			if (usecid) {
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

	private void createSEAEPMsg(DeviceId deviceId, byte[] srcIp, byte[] dstIp, int src_port, int dst_port, byte type, byte[] requestIDBytes, String eid, String na, int level, boolean usecid,int ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
		////log.info("requestIDBytes:{},type:{},eid:{},srcIp:{},dstIp:{},srcport:{},dstport:{},level:{},na:{}",HexUtil.bytesToHexString(requestIDBytes),type,eid,HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp),src_port,dst_port,level,na);
		UDP udpmsg = new UDP();

		udpmsg.setSourcePort​(src_port);
		udpmsg.setDestinationPort​(dst_port);
		udpmsg.resetChecksum();

		//int level = getSEAEPDelayParameterToLevel(delayParameter);
		byte[] seaepdata = null;
		if (type == SEAEPMessage.RESOLVE_TLV) {
			seaepdata = serializeResolveSEAEP(type, requestIDBytes, eid, na, (byte) level, usecid,(byte) SEAEP_TTL, moveFlag, tlv_value_len, tlv_value);
		} else if (type == SEAEPMessage.REGISTER_TLV)
			seaepdata = serializeRegisterSEAEP(type, requestIDBytes, eid, na, (byte) level, usecid, (byte) SEAEP_TTL, moveFlag, tlv_value_len, tlv_value);
		else if (type == SEAEPMessage.DEREGISTER_TLV)
			seaepdata = serializeUnRegisterSEAEP(type, requestIDBytes, eid, na, (byte) level, usecid, (byte) SEAEP_TTL, moveFlag, tlv_value_len, tlv_value);
			//byte[] seaepdata = serializeRegisterSEAEP(type,requestIDBytes,eid,HexUtil.ipv62HexString(na).substring(0, 32),(byte)level,(byte)SEAEP_TTL,moveFlag,tlv_value_len,tlv_value);
		else if (type == (byte) 119)
			seaepdata = serializeUnRegisterEIDNAsSEAEP(type, requestIDBytes, eid, na, (byte) level, usecid, (byte) SEAEP_TTL, moveFlag, tlv_value_len, tlv_value);
		udpmsg.setPayload(new Data(seaepdata));
		//sendUDPPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,udpmsg);
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		int ethTableId = deviceinfo.getFirstTableId();
		sendUDPPacketOutMsgToTable(deviceId, ethTableId, null, srcIp, null, dstIp, (byte) 255, (short) -1, udpmsg);
		//sendUDPPacketOutMsgToTable(deviceId,forwardTableId_for_Vlan,null,srcIp,null,dstIp,(byte) 255,(short)-1,udpmsg);
		//sendUDPPacketOutMsgToTable(deviceId,forwardTableId_for_Qinq,null,srcIp,null,dstIp,(byte) 255,(short)-1,udpmsg);
	}

	private void createSEAEPMsg(DeviceId deviceId, byte[] srcIp, byte[] dstIp, int src_port, int dst_port, byte type, byte[] requestIDBytes, String eid, String na, int level, int ttl, byte moveFlag, byte tlv_value_len, byte tlv_value) {
		////log.info("requestIDBytes:{},type:{},eid:{},srcIp:{},dstIp:{},srcport:{},dstport:{},level:{},na:{}",HexUtil.bytesToHexString(requestIDBytes),type,eid,HexUtil.bytesToHexString(srcIp),HexUtil.bytesToHexString(dstIp),src_port,dst_port,level,na);
		UDP udpmsg = new UDP();

		udpmsg.setSourcePort(src_port);
		udpmsg.setDestinationPort(dst_port);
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
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		int ethTableId = deviceinfo.getFirstTableId();
		sendUDPPacketOutMsgToTable(deviceId, ethTableId, null, srcIp, null, dstIp, (byte) 255, (short) -1, udpmsg);
		//sendUDPPacketOutMsgToTable(deviceId,forwardTableId_for_Vlan,null,srcIp,null,dstIp,(byte) 255,(short)-1,udpmsg);
		//sendUDPPacketOutMsgToTable(deviceId,forwardTableId_for_Qinq,null,srcIp,null,dstIp,(byte) 255,(short)-1,udpmsg);
	}

	private void sendSEAEPMsg(DeviceId deviceId, String localIP, byte type, byte level, String eid, String na, byte tlv_value_len, byte tlv_value) {
		//log.info("deviceId:{},localIP:{},type:{}",deviceId,localIP,type);
		if (ifsendseaepmsg == false)
			return;
		if (na == null || localIP == null)
			return;

		String seaepnodena = seaepGlobalNA;
		int seaepnodeport = seaepGlobalPort;
		boolean seaepusecid = seaepGlobalUseCID;
		log.info("seaepGlobalNA:{}",seaepGlobalNA);

		switch (level) {
			case 1: {
				seaepnodena = seaepLevel1NA;
				seaepnodeport = seaepLevel1Port;
				seaepusecid = seaepLevel1UseCID;
			}
			break;
			case 2: {
				seaepnodena = seaepLevel2NA;
				seaepnodeport = seaepLevel2Port;
				seaepusecid = seaepLevel2UseCID;
			}
			break;
			case 3: {
				seaepnodena = seaepLevel3NA;
				seaepnodeport = seaepLevel3Port;
				seaepusecid = seaepLevel3UseCID;
			}
			break;
			default: {
				seaepnodena = seaepGlobalNA;
				seaepnodeport = seaepGlobalPort;
				seaepusecid = seaepGlobalUseCID;
			}
			break;
		}
		byte[] requestID = getSEAEPRequestID();
		if (type == SEAEPMessage.REGISTER_TLV) {
			nnnmc.seanet.multicast4.SEAEPRegisterTLV newregister = new nnnmc.seanet.multicast4.SEAEPRegisterTLV(deviceId, requestID, eid, na, level, SEAEP_TTL, (byte) SEAEP_MOVEFLAG, tlv_value_len, tlv_value);
			registerwaitingmap.put(HexUtil.bytesToHexString(requestID), newregister);
		}
		if (type == SEAEPMessage.DEREGISTER_TLV) {
			nnnmc.seanet.multicast4.SEAEPUnRegisterTLV newunregister = new nnnmc.seanet.multicast4.SEAEPUnRegisterTLV(deviceId, requestID, (byte) 0, eid, na);
			unregisterwaitingmap.put(HexUtil.bytesToHexString(requestID), newunregister);
		}

		createSEAEPMsg(deviceId, HexUtil.hexStringToBytes(localIP), HexUtil.hexStringToBytes(seaepnodena), Constants.SEAEP_SRCPORT, seaepnodeport, type, requestID, eid, na, level, seaepusecid,SEAEP_TTL, (byte) SEAEP_MOVEFLAG, tlv_value_len, tlv_value);
	}

	private void sendSEAEPMsg(DeviceId deviceId, String localIP, byte type, String eid, String na, byte tlv_value_len, byte tlv_value) {
		//log.info("deviceId:{},localIP:{},type:{}",deviceId,localIP,type);
		if (ifsendseaepmsg == false)
			return;
		if (na == null || localIP == null)
			return;

		String seaepnodena = seaepGlobalNA;
		int seaepnodeport = seaepGlobalPort;
		boolean seaepusecid = seaepGlobalUseCID;
		//log.info("seaepnodena:{},seaepBeginLevel:{},seaepEndLevel:{}",seaepnodena,seaepBeginLevel,seaepEndLevel);

		for (int i = seaepBeginLevel; i <= seaepEndLevel; i++) {
			//log.info("i:{},seaepnodena:{},seaepnodeport:{}",i,seaepnodena,seaepnodeport);
			switch (i) {
				case 1: {
					seaepnodena = seaepLevel1NA;
					seaepnodeport = seaepLevel1Port;
					seaepusecid = seaepLevel1UseCID;
				}
				break;
				case 2: {
					seaepnodena = seaepLevel2NA;
					seaepnodeport = seaepLevel2Port;
					seaepusecid = seaepLevel2UseCID;
				}
				break;
				case 3: {
					seaepnodena = seaepLevel3NA;
					seaepnodeport = seaepLevel3Port;
					seaepusecid = seaepLevel3UseCID;
				}
				break;
				default: {
					seaepnodena = seaepGlobalNA;
					seaepnodeport = seaepGlobalPort;
					seaepusecid = seaepGlobalUseCID;
				}
				break;
			}
			log.info("seaepBeginLevel:{},seaepEndLevel:{},type:{},na:{},i:{},seaepnodena:{},seaepnodeport:{},type:{}",seaepBeginLevel,seaepEndLevel,type,na,i,seaepnodena,seaepnodeport,type);
			byte[] requestID = getSEAEPRequestID();
			if (type == SEAEPMessage.REGISTER_TLV) {
				nnnmc.seanet.multicast4.SEAEPRegisterTLV newregister = new nnnmc.seanet.multicast4.SEAEPRegisterTLV(deviceId, requestID, eid, na, (byte)i, SEAEP_TTL, (byte) SEAEP_MOVEFLAG, tlv_value_len, tlv_value);
				registerwaitingmap.put(HexUtil.bytesToHexString(requestID), newregister);
			}
			if (type == SEAEPMessage.DEREGISTER_TLV) {
				nnnmc.seanet.multicast4.SEAEPUnRegisterTLV newunregister = new nnnmc.seanet.multicast4.SEAEPUnRegisterTLV(deviceId, requestID, (byte) 0, eid, na);
				unregisterwaitingmap.put(HexUtil.bytesToHexString(requestID), newunregister);
			}

			createSEAEPMsg(deviceId, HexUtil.hexStringToBytes(localIP), HexUtil.hexStringToBytes(seaepnodena), Constants.SEAEP_SRCPORT, seaepnodeport, type, requestID, eid, na, i, seaepusecid,SEAEP_TTL, (byte) SEAEP_MOVEFLAG, tlv_value_len, tlv_value);
			//log.info("i:{},seaepnodena:{},seaepnodeport:{}",i,seaepnodena,seaepnodeport);
		}
	}

	private void sendSEAEPMsg(DeviceId deviceId, String localIP, byte type, String eid, String na,byte[] requestID, byte tlv_value_len, byte tlv_value) {
		if (ifsendseaepmsg == false)
			return;
		if (na == null || localIP == null)
			return;

		String seaepnodena = seaepGlobalNA;
		int seaepnodeport = seaepGlobalPort;
		boolean seaepusecid = seaepGlobalUseCID;
		//log.info("seaepnodena:{},seaepBeginLevel:{},seaepEndLevel:{}",seaepnodena,seaepBeginLevel,seaepEndLevel);

		for (int i = seaepBeginLevel; i <= seaepEndLevel; i++) {
			//log.info("i:{},seaepnodena:{},seaepnodeport:{}",i,seaepnodena,seaepnodeport);
			switch (i) {
				case 1: {
					seaepnodena = seaepLevel1NA;
					seaepnodeport = seaepLevel1Port;
					seaepusecid = seaepLevel1UseCID;
				}
				break;
				case 2: {
					seaepnodena = seaepLevel2NA;
					seaepnodeport = seaepLevel2Port;
					seaepusecid = seaepLevel2UseCID;
				}
				break;
				case 3: {
					seaepnodena = seaepLevel3NA;
					seaepnodeport = seaepLevel3Port;
					seaepusecid = seaepLevel3UseCID;
				}
				break;
				default: {
					seaepnodena = seaepGlobalNA;
					seaepnodeport = seaepGlobalPort;
					seaepusecid = seaepGlobalUseCID;
				}
				break;
			}
			log.info("seaepBeginLevel:{},seaepEndLevel:{},i:{},seaepnodena:{},seaepnodeport:{}",seaepBeginLevel,seaepEndLevel,i,seaepnodena,seaepnodeport);

			createSEAEPMsg(deviceId, HexUtil.hexStringToBytes(localIP), HexUtil.hexStringToBytes(seaepnodena), Constants.SEAEP_SRCPORT, seaepnodeport, type, requestID, eid, na, i, seaepusecid,SEAEP_TTL, (byte) SEAEP_MOVEFLAG, tlv_value_len, tlv_value);
			//log.info("i:{},seaepnodena:{},seaepnodeport:{}",i,seaepnodena,seaepnodeport);
		}
	}

	private void createSEASWInfoMsg(DeviceId deviceId, String localIP, String dstIP, byte[] payload) {
		////log.info("localIP:{},dstIP:{}", localIP, dstIP);
		UDP udpmsg = new UDP();

		udpmsg.setSourcePort(Constants.SEASWINFO_COLLECTION_PORT);
		udpmsg.setDestinationPort(Constants.SEASWINFO_COLLECTION_PORT);
		udpmsg.resetChecksum();

		udpmsg.setPayload(new Data(payload));

		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		int ethTableId = deviceinfo.getFirstTableId();
		sendUDPPacketOutMsgToTable(deviceId, ethTableId, null, HexUtil.hexStringToBytes(localIP), null, HexUtil.hexStringToBytes(dstIP), (byte) 255, (short) -1, udpmsg);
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
				DeviceInfo deviceinfo = deviceinfomap.get(deviceid);
				if(deviceinfo!=null){
					swnum = deviceinfo.getFlowRuleNum();
				}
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
					log.info("deviceId:{},naeid:{},swentrynum:{}",deviceId,naeid,swentrynum);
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
			createNeighborSEASWMsg(deviceId, HexUtil.hexStringToBytes(deviceIp), HexUtil.hexStringToBytes(SEASWINFO_ADVERTISE_IP_ENTRY), Constants.SEASWINFO_COLLECTION_PORT, Constants.SEASWINFO_COLLECTION_PORT, seaswdata);
		} catch (Exception e) {
			////log.info("error {}",e);
			return;
		}

	}

	private void forwardPeerMsg(DeviceId deviceId,String deviceIp, Ethernet orgethPkt,IPv6 orgipv6Pkt) {
		byte[] ethPkttoByte = orgethPkt.serialize();
		log.info("deviceid:{},deviceIp:{},forward join or prune msg,ethPkttoByte:{}", deviceId, deviceIp, HexUtil.bytesToHexString(ethPkttoByte));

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

		log.info("ipv6payloadlen:{},new_ethPkt:{}",ipv6payloadlen,HexUtil.bytesToHexString(new_ethPkt));

		//modify ipv6 payload len
		new_ethPkt[ether_hdr_len+4+0] = (byte) ((ipv6payloadlen >> 8) & 0xFF);
		new_ethPkt[ether_hdr_len+4+1] = (byte) (ipv6payloadlen & 0xFF);

		//modify ipv6 nxt header=0x11
		new_ethPkt[ether_hdr_len+6] = (byte) (0x11);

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
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		int ethTableId = deviceinfo.getFirstTableId();
		//deviceinfo.packetOut(deviceId, Constants.forwardTableId_for_Ipv6, ByteBuffer.wrap(new_ethPkt));//Constants.forwardTableId_for_Ipv6
		deviceinfo.packetOut(deviceId, ethTableId, ByteBuffer.wrap(new_ethPkt));//Constants.forwardTableId_for_Ipv6
	}


	private void createNeighborSEASWMsg(DeviceId deviceId, byte[] srcIp, byte[] dstIp, int src_port, int dst_port, byte[] seaswdata) {
		////log.info("srcIp:{},dstIp:{},srcport:{},dstport:{}",HexUtil.bytesToHexString(srcIp),dstIp,src_port,dst_port);
		UDP udpmsg = new UDP();

		udpmsg.setSourcePort(src_port);
		udpmsg.setDestinationPort(dst_port);
		udpmsg.resetChecksum();

		udpmsg.setPayload(new Data(seaswdata));
		//sendUDPPacketOutMsg(deviceId,null,srcIp,null,dstIp,(short)-1,udpmsg);
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		int forwardTableId = deviceinfo.getFIBTableId();
		sendUDPPacketOutMsgToTable(deviceId, forwardTableId, null, srcIp, null, dstIp, (byte) 2, (short) -1, udpmsg);
	}

	private void deleteEntriesInMFIBByDevice(DeviceId deviceId, String deviceip, String eid) {
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		if(deviceinfo==null)
			return;
		boolean ifrn = false;
		MST mst = eidmstmap.get(eid);
		if (mst != null && deviceId.equals(mst.getDeviceId()))
			ifrn = true;
		Set<MFT> eidmftlist = eidmftmap.get(eid);
		if (eidmftlist != null) {
			Iterator<MFT> it = eidmftlist.iterator();
			while (it.hasNext()) {
				MFT mftinfo = it.next();
				if (deviceId.equals(mftinfo.getDeviceId()) && mftinfo.ifpeerRN() == false) {
					log.info("deleteEntriesInMFIBByDevice(eid:{},deviceid:{})",eid,mftinfo.getDeviceId());
					if(mst!=null&&mst.isfromdn==true) {
						deviceinfo.removeSeacastDataEntry(mftinfo.getDeviceId(), mftinfo, deviceip,mst);
					}
					else{
						deviceinfo.removeSeacastDataEntry(mftinfo.getDeviceId(), mftinfo, deviceip,null);
					}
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
	private void deleteEntriesInMFIBByDevice(DeviceId deviceId, String deviceip, String eid, boolean is_peer){
		DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
		if(deviceinfo==null)
			return;
		Set<MFT> eidmftlist = eidmftmap.get(eid);
		if(eidmftlist != null){
			Iterator<MFT> it = eidmftlist.iterator();
			while(it.hasNext()){
				MFT mftinfo = it.next();

				if(deviceId.equals(mftinfo.getDeviceId()) && is_peer == mftinfo.ifpeerRN()){
					MST mst = eidmstmap.get(eid);
					if(mst!=null&&mst.isfromdn==true) {
						deviceinfo.removeSeacastDataEntry(mftinfo.getDeviceId(), mftinfo, deviceip,mst);
					}
					else{
						deviceinfo.removeSeacastDataEntry(mftinfo.getDeviceId(), mftinfo, deviceip,null);
					}
					mftinfo.getOrSetTime(2, 1, 0L);//JoinTime
					mftinfo.getOrSetTime(2, 2, 0L);//GraftACKTime
					mftinfo.getOrSetTime(2, 3, 0L);//FlowmodTime
					it.remove();
				}
			}
		}
		if(eidmftlist == null || eidmftlist.size() == 0){
			MFT tem_mft = new MFT(deviceId,eid,null,null,null,0L);
			MST mst = eidmstmap.get(eid);
			if(mst!=null&&mst.isfromdn==true) {
				deviceinfo.removeSeacastDataEntry(deviceId, tem_mft, deviceip,mst);
			}
			else{
				deviceinfo.removeSeacastDataEntry(deviceId, tem_mft, deviceip,null);
			}

		}
	}

	private void deleteEntriesInMFIB(String eid) {
		MST mst = eidmstmap.get(eid);
		Set<MFT> eidmftlist = eidmftmap.get(eid);
		if (eidmftlist != null) {
			////log.info("msib(eid:{}) register timeout,delete msib,eidmftlist size:{}",eid,eidmftlist.size());
			Iterator<MFT> it = eidmftlist.iterator();
			while (it.hasNext()) {
				MFT mftinfo = it.next();
				String deviceip = deviceipmap.get(mftinfo.getDeviceId());
				////log.info("msib register delete entries(eid:{},deviceid:{})",eid,mftinfo.getDeviceId());
				DeviceInfo deviceinfo = deviceinfomap.get(mftinfo.getDeviceId());
				if(deviceinfo==null)
					continue;

				if(mst!=null&&mst.isfromdn==true) {
					deviceinfo.removeSeacastDataEntry(mftinfo.getDeviceId(), mftinfo, deviceip,mst);
				}
				else{
					deviceinfo.removeSeacastDataEntry(mftinfo.getDeviceId(), mftinfo, deviceip,null);
				}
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

	private void deleteEntriesByDevice(DeviceId deviceId) {
		String deviceip = deviceipmap.get(deviceId);
		Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
		if (devicemftlist == null) {
			//////log.info("deviceid:{} hasn't mftlist",deviceId);
			return;
		}
		//////log.info(" deviceid:{} devicemftlist.size():{}",deviceId,devicemftlist.size());
		Iterator<MFT> it = devicemftlist.iterator();
		while (it.hasNext()) {
			MFT mftinfo = it.next();
			MST mst = eidmstmap.get(mftinfo.getEid());
			if (mst != null && deviceId.equals(mst.getDeviceId()))
				eidmstmap.remove(mftinfo.getEid());
			Set<MFT> eidmftlist = eidmftmap.get(mftinfo.getEid());
			if(eidmftlist!=null)
				eidmftlist.remove(mftinfo);
			it.remove();
		}
		deviceidmftmap.remove(deviceId);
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
			log.info("[multicast][checkMSTDue]to remove data entries,deviceid:{},mcastEid:{}\n",mst.getDeviceId(),mst.getEid());
			Long mstdue = mst.due;
			////log.info("msib(eid:{},deviceid:{}) due:{},now:{}",eid,mst.deviceid,mstdue,System.currentTimeMillis());
			//msib register timeout,delete msib
			if (mstdue < System.currentTimeMillis()) {
				//unregister to seaep
				String rndeviceip = deviceipmap.get(mst.deviceid);
				log.info("msib(eid:{},deviceid:{},deviceip:{}) register timeout,delete msib",eid,mst.deviceid,rndeviceip);
				sendSEAEPMsg(mst.deviceid, rndeviceip, SEAEPMessage.DEREGISTER_TLV, eid, rndeviceip, RNLN_SEAEP_TLV_VALUE_LEN, LN_REGISTER);

				//delete this eid's mfib
				deleteEntriesInMFIB(eid);

				eidmstmap.remove(eid);
			}
		}
	}

	public void checkMFTDue(DeviceId deviceId) {
		boolean peer_mft = false;
		MFT tem_mft = null;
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
				MST mst = eidmstmap.get(mftinfo.getEid());
				if(mftinfo.ifpeerRN() == false) {
					Map<String, Long> nxtipList = mftinfo.getNxtIPList();
					//////log.info("deviceid:{},deviceip:{},eid:{}",deviceId,deviceip,mftinfo.getEid());

					boolean ifrn = false;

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
				if(Constants.ifusedeviceip==true){
					////log.info("remove data entries,deviceid:{},mcastEid:{},deviceipstr:{}\n",deviceId,mftinfo.getEid(),deviceip);
					if(useallseacasttables==1||useallseacasttables==4)
						removeSeacastDataEntry(deviceId, Constants.SeacastTableID_for_Ipv6, mftinfo.getEid(), deviceip);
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
									DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
									if(deviceinfo==null){
										log.info("no such device({})",deviceId);
										return ;
									}
									if(mst!=null&&mst.isfromdn==true) {
										deviceinfo.addSeacastDataEntry(deviceId, mftinfo.getEid(), mftinfo, deviceip, mst,devicemftlist);
									}
									else
										deviceinfo.addSeacastDataEntry(deviceId, mftinfo.getEid(), mftinfo, deviceip, null,devicemftlist);

								}
							}

							//////log.info("[multicast][CheckMFTDueTimeTask]remove data entries,deviceid:{},mcastEid:{},deviceipstr:{} over\n",deviceId,mftinfo.getEid(),nxtip);
						}
					}
					//////log.info("remove data entries,deviceid:{},mcastEid:{}\n",deviceId,mftinfo.getEid());
					if (ifdeleteentry) {
						log.info("deviceid:{},eid:{},delete entry", deviceId, mftinfo.getEid());
						deleteEntriesInMFIBByDevice(deviceId, deviceip, mftinfo.getEid());
						try {
							it.remove();
						} catch (Exception e) {
							////log.info("remove error:"+e);
							return;
						}
					}
				}
				if(mftinfo.ifpeerRN() == true){
					peer_mft = true;
					tem_mft = mftinfo;
					DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
					if(deviceinfo==null){
						log.info("no such device({})",deviceId);
						return ;
					}
					if(mst!=null&&mst.isfromdn==true) {
						deviceinfo.addSeacastDataEntry(deviceId, mftinfo.getEid(), mftinfo, deviceip, mst,devicemftlist);
					}
					else
						deviceinfo.addSeacastDataEntry(deviceId, mftinfo.getEid(), mftinfo, deviceip, null,devicemftlist);
				}
			}
			////log.info(" deviceid:{} devicemftlist.size():{}",deviceId,devicemftlist.size());
		} catch (Exception e) {
			////log.info("while error:"+e);
			return;
		}
	}

	private void checkRegisterDue() {
		for (Map.Entry<String, nnnmc.seanet.multicast4.SEAEPRegisterTLV> entry : registerwaitingmap.entrySet()) {
			nnnmc.seanet.multicast4.SEAEPRegisterTLV registerinfo = entry.getValue();
			if (registerinfo.getOrSetRegisterTime(1) + SEAEP_REGISTER_TIMEOUT < System.currentTimeMillis()) {
				log.info("register timeout,key:{},trynum:{}",entry.getKey(),registerinfo.trynum);
				if(registerinfo.trynum>=SEAEPRegisterTLV.MAX_TRY_NUM) {
					log.info("register timeout and trynum > {},delete ",SEAEPRegisterTLV.MAX_TRY_NUM);
					registerwaitingmap.remove(entry.getKey());
					break;
				}
				registerinfo.getOrSetRegisterTime(2);
				sendSEAEPMsg(registerinfo.deviceId, registerinfo.na, SEAEPMessage.REGISTER_TLV, registerinfo.eid, registerinfo.na,registerinfo.requestIDBytes, registerinfo.tlv_value_len, registerinfo.tlv_value);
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
				DeviceInfo deviceinfo = deviceinfomap.get(graftsendmft.getDeviceId());
				int ethTableId = deviceinfo.getFirstTableId();
				createSeacastControlMsg(graftsendmft.getDeviceId(), ethTableId, HexUtil.hexStringToBytes(graftsendmft.getEid()), HexUtil.hexStringToBytes(deviceip), HexUtil.hexStringToBytes(dstip), (byte) 0x24);
			}
			if (jointime + stopSendGraftTime < nowtime) {
				graftSentmap.remove(graftsendmft);
			}
		}
	}

	private void checkPeerJoinDue(DeviceId deviceId) {
		Long nowtime = System.currentTimeMillis();
		String tem_Eid = null;
		Set<MFT> devicemftlist = deviceidmftmap.get(deviceId);
		if (devicemftlist == null) {
			return;
		}
		Iterator<MFT> devicemftit = devicemftlist.iterator();
		while (devicemftit.hasNext()) {
			MFT mft = devicemftit.next();
			MST mst = eidmstmap.get(mft.getEid());
			if (mft.ifpeerRN() == true) {
				String dstIpv6Address = mft.getFirstUeinfo();
				Long UeDueTime = mft.getUeDueTime(dstIpv6Address);
				String deviceIp = deviceipmap.get(deviceId);
				String dstEid = mft.getEid();
				Set<MFT> eidmftlist = eidmftmap.get(dstEid);
				if (UeDueTime < nowtime) {
					log.info("UE_List size is:{},Peer Join from :{} has [expired],pick second UE or delete entry.",mft.getUeinfoNum(),dstIpv6Address);
					int UEList_size = mft.addOrRemoveUeinfo(2,dstIpv6Address,0L);
					log.info("Now the UE_List size is:{}",UEList_size);
					if (UEList_size > 0) {
						if(eidmftlist.contains(mft)){eidmftlist.remove(mft);}
						log.info("First UE join has time out,now pick the second UE");
						eidmftlist.add(mft);
						DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
						if(deviceinfo==null){
							log.info("no such device({})",deviceId);
							return ;
						}
						if(mst!=null&&mst.isfromdn==true) {
							deviceinfo.addSeacastDataEntry(deviceId, mft.getEid(), mft, deviceIp, mst,devicemftlist);
						}
						else
							deviceinfo.addSeacastDataEntry(deviceId, mft.getEid(), mft, deviceIp, null,devicemftlist);

					} else {
						log.info("peer_join has time out,delete this mft and Entries.");
						deleteEntriesInMFIBByDevice(deviceId, deviceIp,mft.getEid(),true);
						devicemftit.remove();
						if(devicemftlist.size() == 0 || devicemftlist ==null){deviceidmftmap.remove(deviceId);}
						if(eidmftlist.contains(mft)){
							eidmftlist.remove(mft);
							if(eidmftlist.size() == 0 || eidmftlist == null){
								eidmftmap.remove(dstEid);
							}
						}
					}
				}
				if(UeDueTime > nowtime){
					log.info("Peer Join Not expired.current is:{},This peer join last until:{}.",System.currentTimeMillis(),UeDueTime);
				}
				else{return;}
			}
		}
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
						if (CheckDevice.checkP4(device.id())||CheckDevice.checkPof(device.id())) {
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
				//int tableId = Constants.SeacastTableID_for_Ipv6;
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
					if (CheckDevice.checkP4(device.id())||CheckDevice.checkPof(device.id())) {

						DeviceId deviceId = device.id();
						NodeId master = mastershipService.getMasterFor(deviceId);
						if (Objects.equals(local, master)) {
							DeviceInfo deviceinfo = deviceinfomap.get(deviceId);
							if(deviceinfo!=null){
								multicastentriesnum = deviceinfo.getFlowRuleNum();
							}

							mftinfonum = 1;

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
