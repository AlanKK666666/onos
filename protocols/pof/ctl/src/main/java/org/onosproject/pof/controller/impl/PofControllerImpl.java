/*
 * Copyright 2015-present Open Networking Laboratory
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
package org.onosproject.pof.controller.impl;


import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.common.base.Strings;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Multimap;
import org.onlab.util.KryoNamespace;
import org.onlab.util.PredictableExecutor;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.alarm.CoreAlarmType;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.core.CoreService;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockMod;
import org.onosproject.floodlightpof.protocol.OFMatch;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFMultipartReply;
import org.onosproject.floodlightpof.protocol.OFPacketIn;
import org.onosproject.floodlightpof.protocol.OFPortStatus;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionAddField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionApplyActions;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionBranch;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateCheckSum;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCompare;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionConditionJmp;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCounter;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDeleteField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDrop;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDup;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionExperimenter;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoDirectTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGroup;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionModifyField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMovePacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionNull;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionRelativeJump;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetFieldFromMetadata;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetPacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionWriteMetadata;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionWriteMetadataFromPacket;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.floodlightpof.protocol.table.OFFlowTableResource;
import org.onosproject.net.DeviceId;
import org.onosproject.net.driver.DefaultDriverProviderService;
import org.onosproject.net.driver.DriverService;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.Extension;
import org.onosproject.net.flow.FlowRuleDatabaseService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.criteria.Criterion;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.criteria.ExtensionSelector;
import org.onosproject.net.flow.criteria.ExtensionSelectorType;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.pof.AbstractExtensionTreatment;
import org.onosproject.pof.AsmTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRemovedTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.controller.DefaultPofPacketContext;
import org.onosproject.pof.controller.Dpid;
import org.onosproject.pof.controller.PacketListener;
import org.onosproject.pof.controller.PofController;
import org.onosproject.pof.controller.PofEventListener;
import org.onosproject.pof.controller.PofPacketContext;
import org.onosproject.pof.controller.PofSwitch;
import org.onosproject.pof.controller.PofSwitchListener;
import org.onosproject.pof.controller.RoleState;
import org.onosproject.pof.controller.driver.PofAgent;
import org.onosproject.pof.controller.impl.netty.NettyController;
import org.onosproject.pof.controller.impl.proxy.PofProxyController;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.Serializer;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMoveGlbMetadataOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetGlbMetadataOffset;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import static org.onlab.util.Tools.get;
import static org.onlab.util.Tools.groupedThreads;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.DEFAULT_ENABLE_PROXY;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.DEFAULT_POF_PORTS;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.DEFAULT_PROXY_IO_THREADS;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.DEFAULT_PROXY_MAX_SEGMENT_SIZE;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.DEFAULT_PROXY_QUEUE_START;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.DEFAULT_PROXY_WORKER_THREADS;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.DEFAULT_WORKER_THREADS;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.ENABLE_PROXY;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.POF_PORTS;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.PROXY_IO_THREADS;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.PROXY_MAX_SEGMENT_SIZE;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.PROXY_QUEUE_START;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.PROXY_WORKER_THREADS;
import static org.onosproject.pof.controller.impl.OsgiPropertyConstants.WORKER_THREADS;

@Component(
		immediate = true,
		service = PofController.class,
		property = {
				POF_PORTS + "=" + DEFAULT_POF_PORTS,
				WORKER_THREADS + ":Integer=" + DEFAULT_WORKER_THREADS,
				ENABLE_PROXY + ":Boolean=" + DEFAULT_ENABLE_PROXY,
				PROXY_WORKER_THREADS + ":Integer=" + DEFAULT_PROXY_WORKER_THREADS,
				PROXY_IO_THREADS + ":Integer=" + DEFAULT_PROXY_IO_THREADS,				
				PROXY_QUEUE_START + "=" + DEFAULT_PROXY_QUEUE_START,				
				PROXY_MAX_SEGMENT_SIZE + ":Integer=" + DEFAULT_PROXY_MAX_SEGMENT_SIZE
				}
)
public class PofControllerImpl implements PofController {
    private static final String APP_ID = "org.onosproject.pof-base";

    private static final Logger log =
            LoggerFactory.getLogger(PofControllerImpl.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DriverService driverService;

    // References exists merely for sequencing purpose to assure drivers are loaded
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DefaultDriverProviderService defaultDriverProviderService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService cfgService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleDatabaseService flowRuleDatabaseService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService appAlarmService;

    /**
     * 用于标记重复DPID的交换机已经被清除过
     * KEY-DPID
     * VALUE-相同DPID的交换机，旧的，已离线的连接信息channelId
     */
    protected ConcurrentMap<Dpid, String> clearedDuplicateDpid =
            new ConcurrentHashMap<>();
    protected ConcurrentMap<Dpid, PofSwitch> connectedSwitches =
            new ConcurrentHashMap<>();
    protected ConcurrentMap<Dpid, PofSwitch> activeMasterSwitches =
            new ConcurrentHashMap<>();
    protected ConcurrentMap<Dpid, PofSwitch> activeEqualSwitches =
            new ConcurrentHashMap<>();

    protected Multimap<Dpid, OFStatistics> fullQueueStats =
            ArrayListMultimap.create();
    protected Multimap<Dpid, OFStatistics> fullFlowStats =
            ArrayListMultimap.create();
    protected Multimap<Dpid, OFStatistics> fullTableStats =
            ArrayListMultimap.create();
    protected Multimap<Dpid, OFStatistics> fullBlockStats =
            ArrayListMultimap.create();
    protected Multimap<Dpid, OFStatistics> fullPortStats =
            ArrayListMultimap.create();

    protected PofSwitchAgent agent = new PofSwitchAgent();
    protected Set<PofSwitchListener> ofSwitchListener = new CopyOnWriteArraySet<>();

    protected Multimap<Integer, PacketListener> ofPacketListener =
            ArrayListMultimap.create();

    protected Set<PofEventListener> ofEventListener = new CopyOnWriteArraySet<>();

    protected boolean monitorAllEvents = false;


    private IController nettyController=new NettyController();
//    private IController proxyController=new PofProxyController();
    
    private final List<IController> ctrlList = new ArrayList<IController>();

    private String pofPorts=DEFAULT_POF_PORTS;
    private int workerThreads=DEFAULT_WORKER_THREADS;
    
    
    private boolean enableProxy=DEFAULT_ENABLE_PROXY;
    private String proxyQueueStart=DEFAULT_PROXY_QUEUE_START;
    private int proxyWorkerThreads=DEFAULT_PROXY_WORKER_THREADS;
    private int proxyIoThreads=DEFAULT_PROXY_IO_THREADS;
    private int proxyMaxSegmentSize=DEFAULT_PROXY_MAX_SEGMENT_SIZE;

    protected PredictableExecutor executorMsgs = new PredictableExecutor(4, groupedThreads("onos/pof", "msg-handle-%d", log));;

    private static final Serializer serializer = Serializer.using(new KryoNamespace.Builder()
            .register(KryoNamespaces.API)
            .register(OFMatchXSelector.class)
            .register(OFMatchX.class)
            .register(DefaultTrafficSelector.class)
            .register(Criterion.class)
            .register(Criterion.Type.class)
            .register(ExtensionCriterion.class)
            .register(Extension.class)
            .register(ExtensionSelector.class)
            .register(ExtensionSelectorType.class)
            .register(ExtensionSelectorType.ExtensionSelectorTypes.class)
            .register(OFMatch20Selector.class)
            .register(TrafficSelector.class)
            .register(TrafficSelector.Builder.class)
            .register(DefaultTrafficSelector.Builder.class)
            .register(DeviceId.class)
            .register(TreeSet.class)
            .register(Collection.class)
            .register(AsmTreatment.class)
            .register(FlowModTreatment.class)
            .register(AbstractExtensionTreatment.class)
            .register(ExtensionTreatment.class)
            .register(InstructionBlockModTreatment.class)
            .register(OFInstructionBlockMod.class)
            .register(OFInstructionBranch.class)
            .register(OFInstructionMovePacketOffset.class)
            .register(OFInstructionGotoTable.class)
            .register(OFInstructionDrop.class)
            .register(TableModTreatment.class)
            .register(FlowRemovedTreatment.class)
            .register(OFInstruction.class)
            .register(OFInstructionAddField.class)
            .register(OFInstructionApplyActions.class)
            .register(OFInstructionBranch.class)
            .register(OFInstructionCalculateCheckSum.class)
            .register(OFInstructionCalculateField.class)
            .register(OFInstructionCompare.class)
            .register(OFInstructionConditionJmp.class)
            .register(OFInstructionCounter.class)
            .register(OFInstructionDeleteField.class)
            .register(OFInstructionDrop.class)
            .register(OFInstructionDup.class)
            .register(OFInstructionExperimenter.class)
            .register(OFInstructionGotoDirectTable.class)
            .register(OFInstructionGotoTable.class)
            .register(OFInstructionGroup.class)
            .register(OFInstructionModifyField.class)
            .register(OFInstructionMovePacketOffset.class)
            .register(OFInstructionNull.class)
            .register(OFInstructionOutput.class)
            .register(OFInstructionPacketIn.class)
            .register(OFInstructionRelativeJump.class)
            .register(OFInstructionSetField.class)
            .register(OFInstructionSetFieldFromMetadata.class)
            .register(OFInstructionSetPacketOffset.class)
            .register(OFInstructionWriteMetadata.class)
            .register(OFInstructionWriteMetadataFromPacket.class)
            .register(OFMatch.class)
            .register(OFMatch20.class)
            .register(OFInstructionType.class)
            .register(byte[].class)
            .register(MetadataType.class)
            .register(OutPutType.class)
            .register(OFInstructionCalculateField.OFCalcType.class)
            .register(OFInstructionMoveGlbMetadataOffset.class)
            .register(OFInstructionSetGlbMetadataOffset.class)
            .register(List.class)
            .register(ArrayList.class)
            .register(Map.class)
            .register(HashMap.class)
            .register(Set.class)
            .register(ImmutableSet.class)
            .build());

    @Activate
    public void activate(ComponentContext context) {
        log.info("begin");

        coreService.registerApplication(APP_ID, this::preDeactivate);
        cfgService.registerProperties(getClass());
        
        ctrlList.add(nettyController);        
        modified(context);
        for(IController ctrl:ctrlList){
            ctrl.start(agent, driverService);
    	}
        //注册序列化器
        flowRuleDatabaseService.registerEncoder(serializer::encode);
        flowRuleDatabaseService.registerDecoder(serializer::decode);
        log.info("end");
    }

    private void preDeactivate() {

        // Close listening channel and all OF channels before deactivating
        for(IController ctrl:ctrlList){
        	ctrl.stop();
        }
        


        connectedSwitches.values().forEach(PofSwitch::disconnectSwitch);


    }

    @Deactivate
    public void deactivate() {

        log.info("begin");
        preDeactivate();
        cfgService.unregisterProperties(getClass(), false);
        
        connectedSwitches.clear();
        activeMasterSwitches.clear();
        activeEqualSwitches.clear();

        log.info("end");

    }

    @Modified
    public void modified(ComponentContext context) {
//        String enableProxyString = get(context.getProperties(),ENABLE_PROXY);
//        if (!Strings.isNullOrEmpty(enableProxyString)) {
//        	if(Boolean.parseBoolean(enableProxyString)){
//        		if(!ctrlList.contains(proxyController)){
//        			ctrlList.add(proxyController);
//        		}
//        	}else{
//        		if(ctrlList.contains(proxyController)){
//        			ctrlList.remove(proxyController);
//        		}
//        	}
//        }
    	
    	for(IController ctrl:ctrlList){
            ctrl.setConfigParams(context.getProperties());
    	}
    	
    }

    @Override
    public Iterable<PofSwitch> getSwitches() {
        return connectedSwitches.values();
    }

    @Override
    public Iterable<PofSwitch> getMasterSwitches() {
        return activeMasterSwitches.values();
    }

    @Override
    public Iterable<PofSwitch> getEqualSwitches() {
        return activeEqualSwitches.values();
    }

    @Override
    public PofSwitch getSwitch(Dpid dpid) {
        return connectedSwitches.get(dpid);
    }

    @Override
    public PofSwitch getMasterSwitch(Dpid dpid) {
        return activeMasterSwitches.get(dpid);
    }

    @Override
    public PofSwitch getEqualSwitch(Dpid dpid) {
        return activeEqualSwitches.get(dpid);
    }

    @Override
    public void monitorAllEvents(boolean monitor) {
        this.monitorAllEvents = monitor;
    }

    @Override
    public void addListener(PofSwitchListener listener) {
        if (!ofSwitchListener.contains(listener)) {
            this.ofSwitchListener.add(listener);
        }
    }

    @Override
    public void removeListener(PofSwitchListener listener) {
        this.ofSwitchListener.remove(listener);
    }

    @Override
    public void addPacketListener(int priority, PacketListener listener) {
        ofPacketListener.put(priority, listener);
    }

    @Override
    public void removePacketListener(PacketListener listener) {
        ofPacketListener.values().remove(listener);
    }

    @Override
    public void addEventListener(PofEventListener listener) {
        ofEventListener.add(listener);
    }

    @Override
    public void removeEventListener(PofEventListener listener) {
        ofEventListener.remove(listener);
    }

    @Override
    public void write(Dpid dpid, OFMessage msg) {
        this.getSwitch(dpid).sendMsg(msg);
    }

    @Override
    public void processPacket(Dpid dpid, OFMessage msg) {
        PofSwitch sw = this.getSwitch(dpid);
        switch (msg.getType()) {
            case PORT_STATUS:
                for (PofSwitchListener l : ofSwitchListener) {
                    l.portChanged(dpid, (OFPortStatus) msg);
                }
                break;
            case FEATURES_REPLY:
                for (PofSwitchListener l : ofSwitchListener) {
                    l.switchChanged(dpid);
                }
                break;
            case PACKET_IN:
                if (sw == null) {
                    log.debug("Ignoring PACKET_IN, switch {} is not found", dpid);
                    break;
                }
                PofPacketContext pktCtx = DefaultPofPacketContext
                        .packetContextFromPacketIn(this.getSwitch(dpid),
                                (OFPacketIn) msg);
                for (PacketListener p : ofPacketListener.values()) {
                    p.handlePacket(pktCtx);
                }
                break;
            case RESOURCE_REPORT:
                for (PofSwitchListener l : ofSwitchListener) {
                    l.setTableResource(dpid, (OFFlowTableResource) msg);
                }
                break;
            case MULTIPART_REPLY:
                //processMultipartReply中根据dpid把相同dpid的包放在同一线程中进行处理，做消息保序
                processMultipartReply(dpid, (OFMultipartReply) msg);
                break;
            case FLOW_REMOVED:
            case FLOW_ADDED:
            case FLOW_FAILED:
            case PORT_IP_UPDATE:
            case ERROR:
                executorMsgs.execute(new OFMessageHandler(dpid, msg), dpid.hashCode());
                break;

            default:
                log.warn("Handling message type {} not yet implemented {}",
                        msg.getType(), msg);
        }
    }    

    private void processMultipartReply(Dpid dpid, OFMultipartReply reply) {
        switch (reply.getStatisticType()) {
            case QUEUE:
                Collection<OFStatistics> queueStatsEntries = publishQueueStats(dpid, reply);
                if (queueStatsEntries != null) {
                    reply.setStatistics(ImmutableList.copyOf(queueStatsEntries));
                }
                break;
            case FLOW:
                Collection<OFStatistics> flowStatsEntries = publishFlowStats(dpid, reply);
                if (flowStatsEntries != null) {
                    reply.setStatistics(ImmutableList.copyOf(flowStatsEntries));
                }
                break;
            case TABLE:
                Collection<OFStatistics> tableStatsEntries = publishTableStats(dpid, reply);
                if (tableStatsEntries != null) {
                    reply.setStatistics(ImmutableList.copyOf(tableStatsEntries));
                }
                break;
            case BLOCK:
                Collection<OFStatistics> blockStatsEntries = publishBlockStats(dpid, reply);
                if (blockStatsEntries != null) {
                    reply.setStatistics(ImmutableList.copyOf(blockStatsEntries));
                }
                break;
            case PORT:
                Collection<OFStatistics> portStatsEntries = publishPortStats(dpid, reply);
                if (portStatsEntries != null) {
                    reply.setStatistics(ImmutableList.copyOf(portStatsEntries));
                }
                break;
            default:
                log.warn("Handling message multipart type {} not yet implemented {}", reply.getStatisticType());
                break;
        }
        executorMsgs.execute(new OFMessageHandler(dpid, reply), dpid.hashCode());
    }

    private Collection<OFStatistics> publishQueueStats(Dpid dpid, OFMultipartReply reply) {
        fullQueueStats.putAll(dpid, reply.getStatistics());
        if (reply.getFlags() == OFMultipartReply.OFStatisticsReplyFlags.REPLY_ONE.getTypeValue()) {
            return fullQueueStats.removeAll(dpid);
        }
        return null;
    }

    private Collection<OFStatistics> publishFlowStats(Dpid dpid, OFMultipartReply reply) {
        fullFlowStats.putAll(dpid, reply.getStatistics());
        if (reply.getFlags() == OFMultipartReply.OFStatisticsReplyFlags.REPLY_ONE.getTypeValue()) {
            return fullFlowStats.removeAll(dpid);
        }
        return null;
    }

    private Collection<OFStatistics> publishTableStats(Dpid dpid, OFMultipartReply reply) {
        fullTableStats.putAll(dpid, reply.getStatistics());
        if (reply.getFlags() == OFMultipartReply.OFStatisticsReplyFlags.REPLY_ONE.getTypeValue()) {
            return fullTableStats.removeAll(dpid);
        }
        return null;
    }

    private Collection<OFStatistics> publishBlockStats(Dpid dpid, OFMultipartReply reply) {
        fullBlockStats.putAll(dpid, reply.getStatistics());
        if (reply.getFlags() == OFMultipartReply.OFStatisticsReplyFlags.REPLY_ONE.getTypeValue()) {
            return fullBlockStats.removeAll(dpid);
        }
        return null;
    }

    private Collection<OFStatistics> publishPortStats(Dpid dpid, OFMultipartReply reply) {
        fullPortStats.putAll(dpid, reply.getStatistics());
        if (reply.getFlags() == OFMultipartReply.OFStatisticsReplyFlags.REPLY_ONE.getTypeValue()) {
            return fullPortStats.removeAll(dpid);
        }
        return null;
    }

    @Override
    public void setRole(Dpid dpid, RoleState role) {
        final PofSwitch sw = getSwitch(dpid);
        if (sw == null) {
            log.debug("Switch not connected. Ignoring setRole({}, {})", dpid, role);
            return;
        }
        sw.setRole(role);
    }

    /**
     * Implementation of an OpenFlow Agent which is responsible for
     * keeping track of connected switches and the state in which
     * they are.
     */
    public class PofSwitchAgent implements PofAgent {

        private final Logger log = LoggerFactory.getLogger(PofSwitchAgent.class);
        private final Lock switchLock = new ReentrantLock();
        /**
         * 3min同一个设备的dpid冲突告警只允许发一次
         */
        private final Cache<Long, Boolean> dpidConflictAlarmCache = Caffeine.newBuilder()
                .maximumSize(1_000)
                .expireAfterWrite(Duration.ofMinutes(3))
                .build();

        @Override
        public boolean addConnectedSwitch(Dpid dpid, PofSwitch sw) {

            PofSwitch oldSw = connectedSwitches.get(dpid);
            if (oldSw != null) {
                if (!oldSw.isChannelConnected()) {
                    log.warn("dpid[{}] duplicate, but old sw:{} is not connected, remove old and let new sw:{} online." +
                            " thread={}", dpid, oldSw.channelId(), sw.getStringId(), Thread.currentThread().getName());
                    removeConnectedSwitch(Dpid.dpid(Dpid.uri(oldSw.getId())), oldSw.channelId());
                    clearedDuplicateDpid.put(dpid, oldSw.channelId());
                    connectedSwitches.put(dpid, sw);
                    for (PofSwitchListener l : ofSwitchListener) {
                        l.switchAdded(dpid);
                    }
                    return true;
                }
                // send alarm
                sendAlarmIfNeed(dpid);
                return false;
            } else {
                log.info("Added switch {}", dpid);
                connectedSwitches.put(dpid, sw);
                for (PofSwitchListener l : ofSwitchListener) {
                    l.switchAdded(dpid);
                }
                return true;
            }
        }

        private void sendAlarmIfNeed(Dpid dpid) {
            log.warn("Trying to add connectedSwitch buts found a previous value for dpid: {}", dpid);
            if (Boolean.TRUE.equals(dpidConflictAlarmCache.getIfPresent(dpid.value()))) {
                //重复请求，不处理
                log.debug("duplicate dpid conflict,dpid={}.dont send same alarm.", dpid);
            } else {
                //未处理过，添加到缓存中
                dpidConflictAlarmCache.put(dpid.value(), true);
                String alarmContent = "dpid conflict,dpid=" + dpid;
                appAlarmService.sendAlarm(new AlarmInfo(CoreAlarmType.CTL_DPID_CONFLICT,
                        AlarmInfo.AlarmLevel.MAJOR, alarmContent));
            }
        }

        @Override
        public void handleConnectionUp(Dpid dpid, PofSwitch sw) {
            for (PofSwitchListener l : ofSwitchListener) {
                l.handleConnectionUp(dpid);
            }
        }
        @Override
        public boolean validActivation(Dpid dpid) {
            if (connectedSwitches.get(dpid) == null) {
                log.error("Trying to activate switch but is not in "
                        + "connected switches: dpid {}. Aborting ..",
                        dpid);
                return false;
            }
            if (activeMasterSwitches.get(dpid) != null ||
                    activeEqualSwitches.get(dpid) != null) {
                log.error("Trying to activate switch but it is already "
                        + "activated: dpid {}. Found in activeMaster: {} "
                        + "Found in activeEqual: {}. Aborting ..",
                          dpid,
                          (activeMasterSwitches.get(dpid) == null) ? 'N' : 'Y',
                          (activeEqualSwitches.get(dpid) == null) ? 'N' : 'Y');
                return false;
            }
            return true;
        }


        @Override
        public boolean addActivatedMasterSwitch(Dpid dpid, PofSwitch sw) {
            switchLock.lock();
            try {
                if (!validActivation(dpid)) {
                    return false;
                }
                activeMasterSwitches.put(dpid, sw);
                return true;
            } finally {
                switchLock.unlock();
            }
        }

        @Override
        public boolean addActivatedEqualSwitch(Dpid dpid, PofSwitch sw) {
            switchLock.lock();
            try {
                if (!validActivation(dpid)) {
                    return false;
                }
                activeEqualSwitches.put(dpid, sw);
                log.info("Added Activated EQUAL Switch {}", dpid);
                return true;
            } finally {
                switchLock.unlock();
            }
        }

        @Override
        public void transitionToMasterSwitch(Dpid dpid) {
            switchLock.lock();
            try {
                if (activeMasterSwitches.containsKey(dpid)) {
                    return;
                }
                PofSwitch sw = activeEqualSwitches.remove(dpid);
                if (sw == null) {
                    sw = getSwitch(dpid);
                    if (sw == null) {
                        log.error("Transition to master called on sw {}, but switch "
                                + "was not found in controller-cache", dpid);
                        return;
                    }
                }
                log.info("Transitioned switch {} to MASTER", dpid);
                activeMasterSwitches.put(dpid, sw);
            } finally {
                switchLock.unlock();
            }
        }


        @Override
        public void transitionToEqualSwitch(Dpid dpid) {
            switchLock.lock();
            try {
                if (activeEqualSwitches.containsKey(dpid)) {
                    return;
                }
                PofSwitch sw = activeMasterSwitches.remove(dpid);
                if (sw == null) {
                    sw = getSwitch(dpid);
                    if (sw == null) {
                        log.error("Transition to equal called on sw {}, but switch "
                                + "was not found in controller-cache", dpid);
                        return;
                    }
                }
                log.info("Transitioned switch {} to EQUAL", dpid);
                activeEqualSwitches.put(dpid, sw);
            } finally {
                switchLock.unlock();
            }

        }

        @Override
        public void removeConnectedSwitch(Dpid dpid, String channelId) {
            log.info("remove sw {} when channel disconnect.channelId={} thread={}",
                    dpid, channelId, Thread.currentThread().getName());
            String oldChannelId = clearedDuplicateDpid.get(dpid);
            if (Objects.nonNull(oldChannelId) && oldChannelId.equalsIgnoreCase(channelId)) {
                log.info("dpid :{} with old channel {} has beed cleared.", dpid, oldChannelId);
                clearedDuplicateDpid.remove(dpid);
                return;
            }
            connectedSwitches.remove(dpid);
            PofSwitch sw = activeMasterSwitches.remove(dpid);
            if (sw == null) {
                log.debug("sw was null for {}", dpid);
                sw = activeEqualSwitches.remove(dpid);
            }
            for (PofSwitchListener l : ofSwitchListener) {
                l.switchRemoved(dpid);
            }
        }

        @Override
        public void processMessage(Dpid dpid, OFMessage m) {
            processPacket(dpid, m);
        }

        @Override
        public void returnRoleReply(Dpid dpid, RoleState requested, RoleState response) {
            for (PofSwitchListener l : ofSwitchListener) {
                l.receivedRoleReply(dpid, requested, response);
            }
        }
    }

    /**
     * pof message handler.
     */
    protected final class OFMessageHandler implements Runnable {

        protected final OFMessage msg;
        protected final Dpid dpid;

        public OFMessageHandler(Dpid dpid, OFMessage msg) {
            this.msg = msg;
            this.dpid = dpid;
        }

        @Override
        public void run() {
            for (PofEventListener listener : ofEventListener) {
                listener.handleMessage(dpid, msg);
            }
        }
    }
}
