/*
 * Copyright 2014-present Open Networking Laboratory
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
package org.onosproject.provider.pof.flow.impl;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.RemovalNotification;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.core.IdGenerator;
import org.onosproject.floodlightpof.protocol.OFAsmMod;
import org.onosproject.floodlightpof.protocol.OFError;
import org.onosproject.floodlightpof.protocol.OFFlowAdded;
import org.onosproject.floodlightpof.protocol.OFFlowFailed;
import org.onosproject.floodlightpof.protocol.OFFlowMod;
import org.onosproject.floodlightpof.protocol.OFFlowRemoved;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockMod;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFMultipartReply;
import org.onosproject.floodlightpof.protocol.OFPortStatus;
import org.onosproject.floodlightpof.protocol.statistics.OFBlockStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFFlowStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.floodlightpof.protocol.statistics.OFStatisticsType;
import org.onosproject.floodlightpof.protocol.statistics.OFTableStatisticsReply;
import org.onosproject.floodlightpof.protocol.table.OFFlowTableResource;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;
import org.onosproject.net.DeviceId;
import org.onosproject.net.driver.DriverService;
import org.onosproject.net.flow.CompletedBatchOperation;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleOperation;
import org.onosproject.net.flow.FlowRuleProvider;
import org.onosproject.net.flow.FlowRuleProviderRegistry;
import org.onosproject.net.flow.FlowRuleProviderService;
import org.onosproject.net.flow.FlowTableEventService;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.Criterion.Type;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.net.flow.instructions.Instructions.ExtensionInstructionWrapper;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEntry;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchOperation;
import org.onosproject.net.provider.AbstractProvider;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.pof.AsmTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.controller.Dpid;
import org.onosproject.pof.controller.PofController;
import org.onosproject.pof.controller.PofEventListener;
import org.onosproject.pof.controller.PofSwitch;
import org.onosproject.pof.controller.PofSwitchListener;
import org.onosproject.pof.controller.RoleState;
import org.onosproject.provider.pof.flow.util.FlowEntryBuilder;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;

import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.Dictionary;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.Arrays;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Strings.isNullOrEmpty;
import static java.util.concurrent.Executors.newScheduledThreadPool;
import static org.onlab.util.Tools.get;
import static org.onlab.util.Tools.groupedThreads;
import static org.onosproject.provider.pof.flow.impl.OsgiPropertyConstants.*;
import static org.slf4j.LoggerFactory.getLogger;



/**
 * Provider which uses an OpenFlow controller to detect network end-station
 * hosts.
 */
@Component(immediate = true,
            property = {
                    flowPollFrequency + ":Integer=" + DEFAULT_POLL_FREQUENCY,
                    adaptiveFlowSampling + ":Boolean=" + DEFAULT_ADAPTIVE_FLOW_SAMPLING,
                    enableFlowPoll + ":Boolean=" + DEFAULT_ENABLE_FLOW_POLL,
            })
public class PofRuleProvider extends AbstractProvider
        implements FlowRuleProvider {

    private final Logger log = getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleProviderRegistry providerRegistry;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PofController controller;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService cfgService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DriverService driverService;
    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowTableEventService tableEventService;

    private int flowPollFrequency = DEFAULT_POLL_FREQUENCY;

    private boolean adaptiveFlowSampling = DEFAULT_ADAPTIVE_FLOW_SAMPLING;

    private boolean enableFlowPoll = DEFAULT_ENABLE_FLOW_POLL;

    private FlowRuleProviderService providerService;

    private final InternalFlowProvider listener = new InternalFlowProvider();

    private Cache<Long, InternalCacheEntry> pendingBatches;

    private ScheduledExecutorService executorService = newScheduledThreadPool(1,
            groupedThreads("onos/pof", "collector-%d", log));

    private IdGenerator idGenerator;

    private final HashMap<Dpid, FlowStatisticsCollector> flowStatsCollectors = Maps.newHashMap();


    /**
     * Creates an OpenFlow host provider.
     */
    public PofRuleProvider() {
        super(new ProviderId("pof", "org.onosproject.provider.pof.flow"));
    }

    @Activate
    public void activate(ComponentContext context) {

        cfgService.registerProperties(getClass());
        providerService = providerRegistry.register(this);
        controller.addListener(listener);
        controller.addEventListener(listener);
        modified(context);
        pendingBatches = createBatchCache();

        log.info("Started");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        cfgService.unregisterProperties(getClass(), false);
        
        providerRegistry.unregister(this);
        if(enableFlowPoll){
            flowStatsCollectors.values().forEach(FlowStatisticsCollector::stop);
        }
        flowStatsCollectors.clear();
        providerService = null;

        log.info("Stopped");
    }

    @Modified
    public void modified(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        {
            boolean newEable = false;
            String s = get(properties, "enableFlowPoll");
            newEable = isNullOrEmpty(s) ? enableFlowPoll : Boolean.parseBoolean(s.trim());

            if (newEable != enableFlowPoll) {
                enableFlowPoll = newEable;
                if(enableFlowPoll){
                    log.info("-------------- enableFlowPoll is true --------------");
                    createCollectors();
                }else{
                    flowStatsCollectors.values().forEach(FlowStatisticsCollector::stop);
                }
            }
        }


        int newFlowPollFrequency;
        try {
            String s = get(properties, "flowPollFrequency");
            newFlowPollFrequency = isNullOrEmpty(s) ? flowPollFrequency : Integer.parseInt(s.trim());

        } catch (NumberFormatException | ClassCastException e) {
            newFlowPollFrequency = flowPollFrequency;
        }

        if (newFlowPollFrequency != flowPollFrequency) {
            flowPollFrequency = newFlowPollFrequency;
            flowStatsCollectors.values().forEach(fsc -> fsc.adjustPollInterval(flowPollFrequency));
        }

        log.info("Settings: flowPollFrequency={}", flowPollFrequency);

        boolean newAdaptiveFlowSampling;
        String s = get(properties, "adaptiveFlowSampling");
        newAdaptiveFlowSampling = isNullOrEmpty(s) ? adaptiveFlowSampling : Boolean.parseBoolean(s.trim());

        if (newAdaptiveFlowSampling != adaptiveFlowSampling) {
          
            adaptiveFlowSampling = newAdaptiveFlowSampling;
  
        }

        log.info("Settings: adaptiveFlowSampling={}", adaptiveFlowSampling);
    }

    private void createCollectors() {
        controller.getSwitches().forEach(this::createCollector);
    }

    private void createCollector(PofSwitch sw) {
        if (sw == null) {
            return;
        }
        FlowStatisticsCollector fsc = new FlowStatisticsCollector(sw, flowPollFrequency);
        fsc.start();
        flowStatsCollectors.put(new Dpid(sw.getId()), fsc);
    }

    private Cache<Long, InternalCacheEntry> createBatchCache() {
        return CacheBuilder.newBuilder()
                .expireAfterWrite(10, TimeUnit.SECONDS)
                .removalListener((RemovalNotification<Long, InternalCacheEntry> notification) -> {
                 
                }).build();
    }


    private static FlowRuleBatchEntry.FlowRuleOperation mapOperationType(FlowRuleOperation.Type input) {
        switch (input) {
            case ADD:
                return FlowRuleBatchEntry.FlowRuleOperation.ADD;
            case MODIFY:
                return FlowRuleBatchEntry.FlowRuleOperation.MODIFY;
            case REMOVE:
                return FlowRuleBatchEntry.FlowRuleOperation.REMOVE;
            default:
                throw new UnsupportedOperationException("Unknown flow rule type " + input);
        }
    }
    
    
    @Override
    public void applyFlowRule(FlowRule... flowRules) {
        for (FlowRule flowRule : flowRules) {
            applyRule(flowRule);
        }
    }


    private void applyRule(FlowRule flowRule) {
        Dpid dpid = Dpid.dpid(flowRule.deviceId().uri());
        PofSwitch sw = controller.getSwitch(dpid);
        log.info("++++ sqy applyRule");
        if (sw == null) {
            return;
        }

        TrafficTreatment treatment = flowRule.treatment();
        for(Instruction ins:((DefaultTrafficTreatment) treatment).allInstructions()) {
            if(ins instanceof ExtensionInstructionWrapper) {
                ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();

                if(extensionTreatment instanceof AsmTreatment) {

                    AsmModBuilder builder = AsmModBuilder.builder(flowRule, sw.factory(),
                            Optional.empty(), Optional.of(driverService),FlowRuleBatchEntry.FlowRuleOperation.ADD);
                    OFAsmMod mod = builder.buildAsmMod();
                    sw.sendMsg(mod);

                }else if(extensionTreatment instanceof FlowModTreatment) {
                    FlowModBuilder builder = FlowModBuilder.builder(flowRule, sw.factory(),
                            Optional.empty(), Optional.of(driverService),FlowRuleBatchEntry.FlowRuleOperation.ADD);
                    OFFlowMod mod = builder.buildFlowMod();
                    sw.sendMsg(mod);

                }else if(extensionTreatment instanceof InstructionBlockModTreatment) {


                    InstructionBlockModBuilder builder = InstructionBlockModBuilder.builder(flowRule, sw.factory(),
                            Optional.empty(), Optional.of(driverService),FlowRuleBatchEntry.FlowRuleOperation.ADD);
                    OFInstructionBlockMod mod = builder.buildInstructionMod();
                    sw.sendMsg(mod);

                }else if(extensionTreatment instanceof TableModTreatment) {
                    TableModBuilder builder = TableModBuilder.builder(flowRule, sw.factory(),
                            Optional.empty(), Optional.of(driverService),FlowRuleBatchEntry.FlowRuleOperation.ADD);
                    OFTableMod mod = builder.buildTableMod();
                    sw.sendMsg(mod);

                }

            }
        }

    }

    @Override
    public void removeFlowRule(FlowRule... flowRules) {
        for (FlowRule flowRule : flowRules) {
           
            removeRule(flowRule);
        }
    }

    private void removeRule(FlowRule flowRule) {
        Dpid dpid = Dpid.dpid(flowRule.deviceId().uri());
        PofSwitch sw = controller.getSwitch(dpid);

        if (sw == null) {
            return;
        }

        log.info("delFlowEntry : {}", flowRule.id().toString());

        TrafficTreatment treatment = flowRule.treatment();
        for(Instruction ins:((DefaultTrafficTreatment) treatment).allInstructions()) {
            if(ins instanceof ExtensionInstructionWrapper) {
                ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();

                if(extensionTreatment instanceof AsmTreatment) {

                    AsmModBuilder builder = AsmModBuilder.builder(flowRule, sw.factory(),
                            Optional.empty(), Optional.of(driverService),FlowRuleBatchEntry.FlowRuleOperation.REMOVE);
                    OFAsmMod mod = builder.buildAsmMod();
                    sw.sendMsg(mod);

                }else if(extensionTreatment instanceof FlowModTreatment) {
                    FlowModBuilder builder = FlowModBuilder.builder(flowRule, sw.factory(),
                            Optional.empty(), Optional.of(driverService),FlowRuleBatchEntry.FlowRuleOperation.REMOVE);
                    OFFlowMod mod = builder.buildFlowMod();
                    sw.sendMsg(mod);

                }else if(extensionTreatment instanceof InstructionBlockModTreatment) {


                    InstructionBlockModBuilder builder = InstructionBlockModBuilder.builder(flowRule, sw.factory(),
                            Optional.empty(), Optional.of(driverService),FlowRuleBatchEntry.FlowRuleOperation.REMOVE);
                    OFInstructionBlockMod mod = builder.buildInstructionMod();
                    sw.sendMsg(mod);

                }else if(extensionTreatment instanceof TableModTreatment) {
                    TableModBuilder builder = TableModBuilder.builder(flowRule, sw.factory(),
                            Optional.empty(), Optional.of(driverService),FlowRuleBatchEntry.FlowRuleOperation.REMOVE);
                    OFTableMod mod = builder.buildTableMod();
                    sw.sendMsg(mod);

                }

            }
        }

    }

    
    public void removeRulesById(ApplicationId id, FlowRule... flowRules) {
        // TODO: optimize using the ApplicationId
        removeFlowRule(flowRules);
    }

    @Override
    public void executeBatch(FlowRuleBatchOperation batch) {
        checkNotNull(batch);
        
        pendingBatches.put(batch.id(), new InternalCacheEntry(batch));

     
        Dpid dpid = Dpid.dpid(batch.deviceId().uri());

        //TODO !NULL
        PofSwitch sw = controller.getSwitch(dpid);
        if(sw == null) {
            log.error("sw is null!");
        }else {
            for (FlowRuleBatchEntry fbe : batch.getOperations()) {
                TrafficTreatment treatment = fbe.target().treatment();
           
                for(Instruction ins:((DefaultTrafficTreatment) treatment).allInstructions()) {
                    if(ins instanceof ExtensionInstructionWrapper) {
                        ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();

                        if(extensionTreatment instanceof AsmTreatment) {

                            AsmModBuilder builder = AsmModBuilder.builder(fbe.target(), sw.factory(),
                                    Optional.empty(), Optional.of(driverService),fbe.operator());
                            OFAsmMod mod = builder.buildAsmMod();
                            sw.sendMsg(mod);

                        }else if(extensionTreatment instanceof FlowModTreatment) {
                            FlowModBuilder builder = FlowModBuilder.builder(fbe.target(), sw.factory(),
                                            Optional.empty(), Optional.of(driverService),fbe.operator());
                            OFFlowMod mod = builder.buildFlowMod();
                            sw.sendMsg(mod);
                          
                        }else if(extensionTreatment instanceof InstructionBlockModTreatment) {


                            InstructionBlockModBuilder builder = InstructionBlockModBuilder.builder(fbe.target(), sw.factory(),
                                    Optional.empty(), Optional.of(driverService),fbe.operator());
                            OFInstructionBlockMod mod = builder.buildInstructionMod();
                            sw.sendMsg(mod);

                        }else if(extensionTreatment instanceof TableModTreatment) {
                            TableModBuilder builder = TableModBuilder.builder(fbe.target(), sw.factory(),
                                    Optional.empty(), Optional.of(driverService),fbe.operator());
                            OFTableMod mod = builder.buildTableMod();
                            sw.sendMsg(mod);

                        }

                    }
                }

            
            }
        }
        
       



        //In pof, no BARRIER_REPLY yet
        CompletedBatchOperation op =
                new CompletedBatchOperation(true, Collections.emptySet(),
                                            batch.deviceId());
        providerService.batchOperationCompleted(batch.id(), op);

    }

    private class InternalFlowProvider
            implements PofSwitchListener, PofEventListener {

        @Override
        public void switchAdded(Dpid dpid) {

            PofSwitch sw = controller.getSwitch(dpid);
            createCollector(sw);

            //createCollector(controller.getSwitch(dpid));
        }

        @Override
        public void handleConnectionUp(Dpid dpid){

        }

        @Override
        public void switchRemoved(Dpid dpid) {
            FlowStatisticsCollector collector = flowStatsCollectors.remove(dpid);
            if (collector != null) {
                collector.stop();
            }
        }

        @Override
        public void switchChanged(Dpid dpid) {
        }

        @Override
        public void portChanged(Dpid dpid, OFPortStatus status) {
            // TODO: Decide whether to evict flows internal store.
        }

        @Override
        public void setTableResource(Dpid dpid, OFFlowTableResource msg) {
            // TODO: Decide whether to evict flows internal store.
        }

        @Override
        public void handleMessage(Dpid dpid, OFMessage msg) {
            if (providerService == null) {
                // We are shutting down, nothing to be done
                return;
            }
            DeviceId deviceId = DeviceId.deviceId(Dpid.uri(dpid));
            switch (msg.getType()) {
                case FLOW_ADDED:
                    OFFlowAdded added = (OFFlowAdded) msg;
                    FlowEntry addedEntry = new FlowEntryBuilder(deviceId, added.getFlowType())
                            .withData(added.getData())
                            .withState(FlowEntry.FlowEntryState.ADDED)
                            .build();
                    log.debug("convert sw feedback added message to flow entry, flowId={}", addedEntry.id().id());
                    providerService.flowAdded(addedEntry);
                    break;
                case FLOW_FAILED:
                    OFFlowFailed failed = (OFFlowFailed) msg;
                    FlowEntry failedEntry = new FlowEntryBuilder(deviceId, failed.getFlowType())
                            .withCode(failed.getCode())
                            .withData(failed.getData())
                            .withState(FlowEntry.FlowEntryState.FAILED)
                            .build();
                    providerService.flowFailed(failedEntry);
                    log.warn("convert sw feedback failed message to flow entry. flowId={},flowType={}, code={}",
                            failedEntry.id().id(), failed.getFlowType(), failed.getCode());
                    break;

                case FLOW_REMOVED:
                    OFFlowRemoved removed = (OFFlowRemoved) msg;
                    FlowEntry fr = new FlowEntryBuilder(deviceId, removed).build();
                    providerService.flowRemoved(fr);

                    break;
                  
                case MULTIPART_REPLY:
                    OFMultipartReply replies = (OFMultipartReply) msg;
                    List<OFStatistics> statistics = replies.getStatistics();
                    DeviceId did = DeviceId.deviceId(Dpid.uri(dpid));
                    Set<FlowEntry> flowEntries = new HashSet<FlowEntry>();

                    if (replies.getStatisticType() == OFStatisticsType.FLOW) {
                        flowEntries = statistics.stream()
                                .map(statistic -> new FlowEntryBuilder(did, (OFFlowStatisticsReply)statistic).build())
                                .collect(Collectors.toSet());
                    } else if (replies.getStatisticType() == OFStatisticsType.TABLE) {
                        flowEntries = statistics.stream()
                                .map(statistic -> new FlowEntryBuilder(did, (OFTableStatisticsReply)statistic).build())
                                .collect(Collectors.toSet());
                    } else if (replies.getStatisticType() == OFStatisticsType.BLOCK) {
                        flowEntries = statistics.stream()
                                .map(statistic -> new FlowEntryBuilder(did, (OFBlockStatisticsReply)statistic).build())
                                .collect(Collectors.toSet());

                    }

                    providerService.pushFlowMetricsWithoutFlowMissing(did, flowEntries);

                    break;
              
                case ERROR:
                  
                    OFError error = (OFError) msg;
                    if (error.getErrorType() == OFError.OFErrorType.OFPET_FLOW_MOD_FAILED.getValue()) {
                      
                        log.error("FLOW_MOD_FAILED");
                    }
                    break;
                default:
                    log.debug("Unhandled message type: {}", msg.getType());
            }
        }

        @Override
        public void receivedRoleReply(Dpid dpid, RoleState requested,
                                      RoleState response) {
            // Do nothing here for now.
        }

    }

    /**
     * The internal cache entry holding the original request as well as
     * accumulating the any failures along the way.
     * <p/>
     * If this entry is evicted from the cache then the entire operation is
     * considered failed. Otherwise, only the failures reported by the device
     * will be propagated up.
     */
    private class InternalCacheEntry {

        private final FlowRuleBatchOperation operation;
        private final Set<FlowRule> failures = Sets.newConcurrentHashSet();

        public InternalCacheEntry(FlowRuleBatchOperation operation) {
            this.operation = operation;
        }

        /**
         * Appends a failed rule to the set of failed items.
         *
         * @param rule the failed rule
         */
        public void appendFailure(FlowRule rule) {
            failures.add(rule);
        }

        /**
         * Fails the entire batch and returns the failed operation.
         *
         * @return the failed operation
         */
        public CompletedBatchOperation failedCompletion() {
            Set<FlowRule> fails = operation.getOperations().stream()
                    .map(op -> op.target()).collect(Collectors.toSet());
            return new CompletedBatchOperation(false,
                    Collections
                            .unmodifiableSet(fails),
                    operation.deviceId());
        }

        /**
         * Returns the completed operation and whether the batch suceeded.
         *
         * @return the completed operation
         */
        public CompletedBatchOperation completed() {
            return new CompletedBatchOperation(
                    failures.isEmpty(),
                    Collections
                            .unmodifiableSet(failures),
                    operation.deviceId());
        }
    }

    @Override
    public boolean compare(FlowRule stored, FlowRule flowRule) {
        long storedBlockCookie = 0L;
        long flowRuleBlockCookie = 0L;

        for(Instruction ins:((DefaultTrafficTreatment) stored.treatment()).allInstructions()) {
            if(ins instanceof ExtensionInstructionWrapper) {
                ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();
                ExtensionCriterion extensionSelector=(ExtensionCriterion)((DefaultTrafficSelector)(stored.selector())).getCriterion(Type.EXTENSION);

                if(extensionTreatment instanceof FlowModTreatment) {
                    FlowModTreatment flowTreatment = (FlowModTreatment)extensionTreatment;
                    storedBlockCookie = flowTreatment.getInstructionBlockCookie();

                }else if(extensionTreatment instanceof TableModTreatment) {
                    TableModTreatment tableTreatment = (TableModTreatment)extensionTreatment;
                    storedBlockCookie = tableTreatment.getDefaultIblockCookie();

                }

            }
        }

        for(Instruction ins:((DefaultTrafficTreatment) flowRule.treatment()).allInstructions()) {
            if(ins instanceof ExtensionInstructionWrapper) {
                ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();
                ExtensionCriterion extensionSelector=(ExtensionCriterion)((DefaultTrafficSelector)(flowRule.selector())).getCriterion(Type.EXTENSION);

                if(extensionTreatment instanceof FlowModTreatment) {
                    FlowModTreatment flowTreatment = (FlowModTreatment)extensionTreatment;
                    flowRuleBlockCookie = flowTreatment.getInstructionBlockCookie();

                }else if(extensionTreatment instanceof TableModTreatment) {
                    TableModTreatment tableTreatment = (TableModTreatment)extensionTreatment;
                    flowRuleBlockCookie = tableTreatment.getDefaultIblockCookie();

                }

            }
        }
        byte[] storedMetadata = parseFlowEntryMetadata(stored);
        byte[] flowRuleMetadata = parseFlowEntryMetadata(flowRule);

        // 设备ID，cookie，tableId相等才认为是同一个flowrule
        if(stored.deviceId().equals(flowRule.deviceId()) &&
                stored.table().compareTo(flowRule.table()) == 0 &&
                storedBlockCookie == flowRuleBlockCookie && Arrays.equals(storedMetadata, flowRuleMetadata)){
            return true;
        }
        return false;
    }

    @Override
    public  byte[] parseFlowEntryMetadata(FlowRule entry) {
        if (Objects.nonNull(entry)) {
            for (Instruction instruction : entry.treatment().allInstructions()) {
                if (instruction instanceof Instructions.ExtensionInstructionWrapper) {
                    ExtensionTreatment extensionTreatment = ((Instructions.ExtensionInstructionWrapper) instruction)
                            .extensionInstruction();
                    if (extensionTreatment instanceof FlowModTreatment) {
                        FlowModTreatment flowTreatment = (FlowModTreatment) extensionTreatment;
                        return flowTreatment.getFlowMetadata();
                    }
                }
            }
        }
        return ByteBuffer.allocate(0).array();
    }

}
