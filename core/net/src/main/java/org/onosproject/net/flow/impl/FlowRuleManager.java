/*
 * Copyright 2014-present Open Networking Foundation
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
package org.onosproject.net.flow.impl;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import org.onlab.util.PredictableExecutor;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.core.IdGenerator;
import org.onosproject.db.IDatabase;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.config.NetworkConfigRegistry;
import org.onosproject.net.config.basics.BasicDeviceConfig;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.driver.DriverService;
import org.onosproject.net.flow.CompletedBatchOperation;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleOperation;
import org.onosproject.net.flow.FlowRuleOperations;
import org.onosproject.net.flow.FlowRuleProgrammable;
import org.onosproject.net.flow.FlowRuleProvider;
import org.onosproject.net.flow.FlowRuleProviderRegistry;
import org.onosproject.net.flow.FlowRuleProviderService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.FlowRuleStoreDelegate;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableStatisticsEntry;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEntry;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEvent;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchOperation;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchRequest;
import org.onosproject.net.provider.AbstractListenerProviderRegistry;
import org.onosproject.net.provider.AbstractProviderService;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.task.TaskExecuteService;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.StreamSupport;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Strings.isNullOrEmpty;
import static org.onlab.util.Tools.get;
import static org.onlab.util.Tools.groupedThreads;
import static org.onosproject.net.OsgiPropertyConstants.ALLOW_EXTRANEOUS_RULES;
import static org.onosproject.net.OsgiPropertyConstants.ALLOW_EXTRANEOUS_RULES_DEFAULT;
import static org.onosproject.net.OsgiPropertyConstants.DEVICE_INSTALLER_THREADS;
import static org.onosproject.net.OsgiPropertyConstants.DEVICE_INSTALLER_THREADS_DEFAULT;
import static org.onosproject.net.OsgiPropertyConstants.FLOW_RULE_OPERATION_THREADS;
import static org.onosproject.net.OsgiPropertyConstants.FLOW_RULE_OPERATION_THREADS_DEFAULT;
import static org.onosproject.net.OsgiPropertyConstants.IMPORT_EXTRANEOUS_RULES;
import static org.onosproject.net.OsgiPropertyConstants.IMPORT_EXTRANEOUS_RULES_DEFAULT;
import static org.onosproject.net.OsgiPropertyConstants.POLL_FREQUENCY;
import static org.onosproject.net.OsgiPropertyConstants.POLL_FREQUENCY_DEFAULT;
import static org.onosproject.net.OsgiPropertyConstants.PURGE_ON_DISCONNECTION;
import static org.onosproject.net.OsgiPropertyConstants.PURGE_ON_DISCONNECTION_DEFAULT;
import static org.onosproject.net.OsgiPropertyConstants.STATS_COUNT;
import static org.onosproject.net.OsgiPropertyConstants.STATS_COUNT_DEFAULT;
import static org.onosproject.net.flow.FlowRuleEvent.Type.RULE_ADDED;
import static org.onosproject.net.flow.FlowRuleEvent.Type.RULE_ADD_REQUESTED;
import static org.onosproject.net.flow.FlowRuleEvent.Type.RULE_FAILED;
import static org.onosproject.net.flow.FlowRuleEvent.Type.RULE_REMOVED;
import static org.onosproject.net.flow.FlowRuleEvent.Type.RULE_REMOVE_REQUESTED;
import static org.onosproject.security.AppGuard.checkPermission;
import static org.onosproject.security.AppPermission.Type.FLOWRULE_READ;
import static org.onosproject.security.AppPermission.Type.FLOWRULE_WRITE;
import static org.slf4j.LoggerFactory.getLogger;




/**
 * Provides implementation of the flow NB &amp; SB APIs.
 * @see FlowRuleManagerNew
 */
@Deprecated
@Component(
        immediate = true,
        service = {
                FlowRuleService.class,
                FlowRuleProviderRegistry.class,
                FlowTableIndexService.class
        },
        property = {
                ALLOW_EXTRANEOUS_RULES + ":Boolean=" + ALLOW_EXTRANEOUS_RULES_DEFAULT,
                IMPORT_EXTRANEOUS_RULES + ":Boolean=" + IMPORT_EXTRANEOUS_RULES_DEFAULT,
                PURGE_ON_DISCONNECTION + ":Boolean=" + PURGE_ON_DISCONNECTION_DEFAULT,
                POLL_FREQUENCY + ":Integer=" + POLL_FREQUENCY_DEFAULT,
                DEVICE_INSTALLER_THREADS + ":Integer=" + DEVICE_INSTALLER_THREADS_DEFAULT,
                FLOW_RULE_OPERATION_THREADS + ":Integer=" + FLOW_RULE_OPERATION_THREADS_DEFAULT,
                STATS_COUNT + ":Integer=" + STATS_COUNT_DEFAULT,
        },
        enabled = false
)
public class FlowRuleManager
        extends AbstractListenerProviderRegistry<FlowRuleEvent, FlowRuleListener,
        FlowRuleProvider, FlowRuleProviderService>
        implements FlowRuleService, FlowRuleProviderRegistry , FlowTableIndexService {

    private final Logger log = getLogger(getClass());

    private static final String DEVICE_ID_NULL = "Device ID cannot be null";
    private static final String FLOW_RULE_NULL = "FlowRule cannot be null";

    private static final String componentName = "org.onosproject.provider.pof.multipart.impl.PofMultipartProvider";
    private static final String attribute = "statsEnabled";

    /** Allow flow rules in switch not installed by ONOS. */
    private boolean allowExtraneousRules = ALLOW_EXTRANEOUS_RULES_DEFAULT;

    /** Allow to import flow rules in switch not installed by ONOS. */
    private boolean importExtraneousRules = IMPORT_EXTRANEOUS_RULES_DEFAULT;

    /** Purge entries associated with a device when the device goes offline. */
    private boolean purgeOnDisconnection = PURGE_ON_DISCONNECTION_DEFAULT;

    /** Frequency (in seconds) for polling flow statistics via fallback provider. */
    private int fallbackFlowPollFrequency = POLL_FREQUENCY_DEFAULT;


    private int deviceInstallerThreads = DEVICE_INSTALLER_THREADS_DEFAULT;
    private int flowRuleOperationThreads = FLOW_RULE_OPERATION_THREADS_DEFAULT;

    private int statsCount = STATS_COUNT_DEFAULT;

    private final FlowRuleStoreDelegate delegate = new InternalStoreDelegate();
    private final DeviceListener deviceListener = new InternalDeviceListener();

    private final FlowRuleDriverProvider driverProvider = new FlowRuleDriverProvider();

    protected PredictableExecutor deviceInstallers = null;

    protected PredictableExecutor operationsService = null;


    private IdGenerator idGenerator;

    private final Map<Long, FlowOperationsProcessor> pendingFlowOperations = new ConcurrentHashMap<>();

    private NodeId local;

    private  Map<DeviceId,Integer> statsMap = new ConcurrentHashMap<>();

    private FlowTableIndexServiceImpl flowTableIndexService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleStore store;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService cfgService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DriverService driverService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigRegistry netCfgService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService executeService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private IDatabase databaseApi;

    @Activate
    public void activate(ComponentContext context) {
        store.setDelegate(delegate);
        eventDispatcher.addSink(FlowRuleEvent.class, listenerRegistry);
        deviceService.addListener(deviceListener);
        cfgService.registerProperties(getClass());
        modified(context);
        idGenerator = coreService.getIdGenerator(FLOW_OP_TOPIC);
        local = clusterService.getLocalNode().id();
        flowTableIndexService = new FlowTableIndexServiceImpl(databaseApi);
        statsMap.clear();
        log.info("Started");
    }

    @Deactivate
    public void deactivate() {
        driverProvider.terminate();
        deviceService.removeListener(deviceListener);
        cfgService.unregisterProperties(getClass(), false);
        deviceInstallers.shutdownNow();
		deviceInstallers=null;
        operationsService.shutdownNow();
		operationsService=null;
        store.unsetDelegate(delegate);
        eventDispatcher.removeSink(FlowRuleEvent.class);
        statsMap.clear();
        log.info("Stopped");
    }

    @Modified
    public void modified(ComponentContext context) {
        if (context != null) {
            readComponentConfiguration(context);
        }
		if(deviceInstallers!=null){
            deviceInstallers.shutdownNow();
            deviceInstallers=null;
        }

        if(operationsService!=null){
            operationsService.shutdownNow();
            operationsService=null;
        }
        
        deviceInstallers =new PredictableExecutor(deviceInstallerThreads, groupedThreads("onos/flowservice", "device-installer-%d", log));
        operationsService =new PredictableExecutor(flowRuleOperationThreads, groupedThreads("onos/flowservice", "operations-%d", log));

        driverProvider.init(new InternalFlowRuleProviderService(driverProvider),
                            deviceService, mastershipService, fallbackFlowPollFrequency);
    }

    @Override
    protected FlowRuleProvider defaultProvider() {
        return driverProvider;
    }

    /**
     * Extracts properties from the component configuration context.
     *
     * @param context the component context
     */
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        Boolean flag;

        statsCount = Integer.parseInt(get(properties, STATS_COUNT));

        flag = Tools.isPropertyEnabled(properties, ALLOW_EXTRANEOUS_RULES);
        if (flag == null) {
            log.info("AllowExtraneousRules is not configured, " +
                             "using current value of {}", allowExtraneousRules);
        } else {
            allowExtraneousRules = flag;
            log.info("Configured. AllowExtraneousRules is {}",
                     allowExtraneousRules ? "enabled" : "disabled");
        }

        flag = Tools.isPropertyEnabled(properties, IMPORT_EXTRANEOUS_RULES);
        if (flag == null) {
            log.info("ImportExtraneousRules is not configured, " +
                             "using current value of {}", importExtraneousRules);
        } else {
            importExtraneousRules = flag;
            log.info("Configured. importExtraneousRules is {}",
                     importExtraneousRules ? "enabled" : "disabled");
        }

        flag = Tools.isPropertyEnabled(properties, PURGE_ON_DISCONNECTION);
        if (flag == null) {
            log.info("PurgeOnDisconnection is not configured, " +
                             "using current value of {}", purgeOnDisconnection);
        } else {
            purgeOnDisconnection = flag;
            log.info("Configured. PurgeOnDisconnection is {}",
                     purgeOnDisconnection ? "enabled" : "disabled");
        }

        String s = get(properties, POLL_FREQUENCY);
        if (isNullOrEmpty(s)) {
            log.info("fallbackFlowPollFrequency is not configured, " +
                             "using current value of {} seconds",
                     fallbackFlowPollFrequency);
        } else {
            try {
                fallbackFlowPollFrequency = Integer.parseInt(s);
                log.info("Configured. FallbackFlowPollFrequency is {} seconds",
                         fallbackFlowPollFrequency);
            } catch (NumberFormatException e) {
                log.warn("Configured fallbackFlowPollFrequency value '{}' " +
                                 "is not a number, using current value of {} seconds",
                         fallbackFlowPollFrequency);
            }
        }
		
		s = get(properties, DEVICE_INSTALLER_THREADS);
        if (isNullOrEmpty(s)) {
            log.info("deviceInstallerThreads is not configured, " +
                             "using current value of {} seconds",
                             deviceInstallerThreads);
        } else {
            try {
                deviceInstallerThreads = Integer.parseInt(s);
                log.info("Configured. deviceInstallerThreads is {}",
                deviceInstallerThreads);
            } catch (NumberFormatException e) {
                log.warn("Configured deviceInstallerThreads value '{}' " +
                                 "is not a number, using current value of {}",
                                 deviceInstallerThreads);
            }
        }

        s = get(properties, FLOW_RULE_OPERATION_THREADS);
        if (isNullOrEmpty(s)) {
            log.info("flowRuleOperationThreads is not configured, " +
                             "using current value of {} seconds",
                             flowRuleOperationThreads);
        } else {
            try {
                flowRuleOperationThreads = Integer.parseInt(s);
                log.info("Configured. flowRuleOperationThreads is {}",
                flowRuleOperationThreads);
            } catch (NumberFormatException e) {
                log.warn("Configured flowRuleOperationThreads value '{}' " +
                                 "is not a number, using current value of {}",
                                 flowRuleOperationThreads);
            }
        }
    }

    @Override
    public int getFlowRuleCount() {
        checkPermission(FLOWRULE_READ);
        return store.getFlowRuleCount();
    }

    @Override
    public int getFlowRuleCount(DeviceId deviceId) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        return store.getFlowRuleCount(deviceId);
    }

    @Override
    public int getFlowRuleCount(DeviceId deviceId, FlowEntry.FlowEntryState state) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(deviceId, "Device ID cannot be null");
        return store.getFlowRuleCount(deviceId, state);
    }

    @Override
    public FlowEntry getFlowEntry(FlowRule rule) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(rule, FLOW_RULE_NULL);
        return store.getFlowEntry(rule);
    }

    @Override
    public Iterable<FlowEntry> getFlowEntries(DeviceId deviceId) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        return store.getFlowEntries(deviceId);
    }

    @Override
    public void applyFlowRules(FlowRule... flowRules) {
        checkPermission(FLOWRULE_WRITE);

        //split flowRules by deviceId and stored
        Set<DeviceId> deviceIdSet=new HashSet<DeviceId>();
        for (FlowRule flowRule : flowRules) {
            log.debug("apply flow rule to sw. flowId={}",  flowRule.id().id());
        	deviceIdSet.add(flowRule.deviceId());
        }
        
        for (DeviceId deviceId : deviceIdSet) {
            FlowRuleOperations.Builder builder = FlowRuleOperations.builder();
            Boolean stored=null;
            int count=0;
            for (FlowRule flowRule : flowRules) {
            	if(!flowRule.deviceId().equals(deviceId)) {
            		continue;
            	}
            	if(stored==null) {
            		stored=flowRule.isStored();
            	}
        		if(stored==flowRule.isStored()) {
        			builder.add(flowRule);
        			count++;
        		}else {
        			if(stored) {
        				builder.makeStored(true);
        			}else {
        				builder.makeStored(false);
        			}
        			operationsService.execute(new FlowOperationsProcessor(builder.build()),deviceId.hashCode());
        			builder = FlowRuleOperations.builder();
        			count=0;
        			
        			builder.add(flowRule);
        			count++;
        			stored=flowRule.isStored();    			
        		}        	            
            }
    		
    		if(count>0) {
    			if(stored) {
    				builder.makeStored(true);
    			}else {
    				builder.makeStored(false);
    			}
    			operationsService.execute(new FlowOperationsProcessor(builder.build()),deviceId.hashCode());
    		}
        }        
    }


    @Override
    public void purgeFlowRules(DeviceId deviceId) {
        checkPermission(FLOWRULE_WRITE);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        store.purgeFlowRule(deviceId);
    }

    @Override
    public void purgeFlowRules(DeviceId deviceId, ApplicationId appId) {
        checkPermission(FLOWRULE_WRITE);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        checkNotNull(appId, "Application ID cannot be null!");

        store.purgeFlowRules(deviceId, appId);
    }

    @Override
    public void removeFlowRules(FlowRule... flowRules) {
        checkPermission(FLOWRULE_WRITE);
        
        //split flowRules by deviceId and stored
        Set<DeviceId> deviceIdSet=new HashSet<DeviceId>();
        for (FlowRule flowRule : flowRules) {
        	deviceIdSet.add(flowRule.deviceId());
        }
        
        for (DeviceId deviceId : deviceIdSet) {
            FlowRuleOperations.Builder builder = FlowRuleOperations.builder();
            Boolean stored=null;
            int count=0;
            for (FlowRule flowRule : flowRules) {
            	if(!flowRule.deviceId().equals(deviceId)) {
            		continue;
            	}
            	
            	if(stored==null) {
            		stored=flowRule.isStored();
            	}
        		if(stored==flowRule.isStored()) {
        			builder.remove(flowRule);
        			count++;
        		}else {
        			if(stored) {
        				builder.makeStored(true);
        			}else {
        				builder.makeStored(false);
        			}
        			operationsService.execute(new FlowOperationsProcessor(builder.build()),deviceId.hashCode());
        			builder = FlowRuleOperations.builder();
        			
        			count=0;
        			
        			builder.remove(flowRule);
        			count++;
        			stored=flowRule.isStored();    			
        		}        	            
            }
    		
    		if(count>0) {
    			if(stored) {
    				builder.makeStored(true);
    			}else {
    				builder.makeStored(false);
    			}
    			operationsService.execute(new FlowOperationsProcessor(builder.build()),deviceId.hashCode());
    		}
        }

		
    }

    @Override
    public void removeFlowRulesById(ApplicationId id) {
        checkPermission(FLOWRULE_WRITE);

        Set<FlowRule> flowEntries = Sets.newHashSet();
        for (Device d : deviceService.getDevices()) {
            for (FlowEntry flowEntry : store.getFlowEntries(d.id())) {
                if (flowEntry.appId() == id.id()) {
                    flowEntries.add(flowEntry);
                }
            }
        }
        removeFlowRules(Iterables.toArray(flowEntries, FlowRule.class));
    }

    @Override
    public Iterable<FlowEntry> getFlowEntriesById(ApplicationId id) {
        checkPermission(FLOWRULE_READ);

        Set<FlowEntry> flowEntries = Sets.newHashSet();
        for (Device d : deviceService.getDevices()) {
            for (FlowEntry flowEntry : store.getFlowEntries(d.id())) {
                if (flowEntry.appId() == id.id()) {
                    flowEntries.add(flowEntry);
                }
            }
        }
        return flowEntries;
    }

    @Override
    public Iterable<FlowRule> getFlowRulesByGroupId(ApplicationId appId, short groupId) {
        checkPermission(FLOWRULE_READ);

        Set<FlowRule> matches = Sets.newHashSet();
        long toLookUp = ((long) appId.id() << 16) | groupId;
        for (Device d : deviceService.getDevices()) {
            for (FlowEntry flowEntry : store.getFlowEntries(d.id())) {
                if ((flowEntry.id().value() >>> 32) == toLookUp) {
                    matches.add(flowEntry);
                }
            }
        }
        return matches;
    }

    @Override
    public void apply(FlowRuleOperations ops) {
        checkPermission(FLOWRULE_WRITE);
        
        for (Set<FlowRuleOperation> stage : ops.stages()) {
        	for (FlowRuleOperation op : stage) {
        		FlowRule flowRule=op.rule();
        		
        		FlowRuleOperations.Builder builder = FlowRuleOperations.builder();
        		builder.makeStored(flowRule.isStored());
        		builder.operation(op);
        		operationsService.execute(new FlowOperationsProcessor(builder.build()),flowRule.deviceId().hashCode());        		
        	}
        }
    }

    @Override
    protected FlowRuleProviderService createProviderService(
            FlowRuleProvider provider) {
        return new InternalFlowRuleProviderService(provider);
    }

    @Override
    protected synchronized FlowRuleProvider getProvider(ProviderId pid) {
        log.warn("should not be calling getProvider(ProviderId)");
        return super.getProvider(pid);
    }

    /**
     * {@inheritDoc}
     * if the Device does not support {@link FlowRuleProgrammable}.
     */
    @Override
    protected synchronized FlowRuleProvider getProvider(DeviceId deviceId) {
        checkNotNull(deviceId, DEVICE_ID_NULL);
        // if device supports FlowRuleProgrammable,
        // use FlowRuleProgrammable via FlowRuleDriverProvider
        return Optional.ofNullable(deviceService.getDevice(deviceId))
                .filter(dev -> dev.is(FlowRuleProgrammable.class))
                .<FlowRuleProvider>map(x -> driverProvider)
                .orElseGet(() -> super.getProvider(deviceId));
    }

    @Override
    public List<Long> getAvaliableIndexs(DeviceId deviceId, int tableId, int number) {
        return flowTableIndexService.getAvaliableIndexs(deviceId, tableId, number);
    }

    @Override
    public List<Long> getAvaliableIndexs(DeviceId deviceId, int tableId, int number, int minValue, int maxValue) {
        return flowTableIndexService.getAvaliableIndexs(deviceId, tableId, number, minValue, maxValue);
    }

    @Override
    public long getNextAvaliableIndex(DeviceId deviceId, int tableId) {
        return flowTableIndexService.getNextAvaliableIndex(deviceId, tableId);
    }

    @Override
    public long getNextAvaliableIndex(DeviceId deviceId, int tableId, int minValue, int maxValue) {
        return flowTableIndexService.getNextAvaliableIndex(deviceId, tableId, minValue, maxValue);
    }

    private class InternalFlowRuleProviderService
            extends AbstractProviderService<FlowRuleProvider>
            implements FlowRuleProviderService {

        final Map<FlowEntry, Long> firstSeen = Maps.newConcurrentMap();
        final Map<FlowEntry, Long> lastSeen = Maps.newConcurrentMap();


        protected InternalFlowRuleProviderService(FlowRuleProvider provider) {
            super(provider);
        }

        @Override
        public void flowAdded(FlowEntry flowEntry) {
            checkNotNull(flowEntry, FLOW_RULE_NULL);
            checkValidity();
            FlowRuleEvent event = null;
            FlowEntry flowEntryDB = store.getFlowEntry(flowEntry);
            if (Objects.isNull(flowEntryDB)) {
                log.debug("handle FLOW_ADDED message, the added entry not exist in DB, add it to DB, flowId={}",
                        flowEntry.id().value());
                event = store.addOrUpdateFlowRule(flowEntry);
            } else {
                log.debug("handle FLOW_ADDED message, update flow entry state in DB, deviceId={}, flowId={}, state={}",
                        flowEntry.deviceId(), flowEntry.id(), flowEntry.state().name());
                store.updateFlowEntryState(flowEntry.deviceId(),flowEntry.table(), flowEntry.id(), flowEntry.state());
                event = new FlowRuleEvent(RULE_ADDED, flowEntryDB);
            }
            if (Objects.isNull(event)) {
                event = new FlowRuleEvent(RULE_ADDED, flowEntry);
            }
            log.debug("post flow rule added event.");
            post(event);
        }

        @Override
        public void flowFailed(FlowEntry flowEntry) {
            checkNotNull(flowEntry, FLOW_RULE_NULL);
            checkValidity();
            FlowRuleEvent event = null;

            FlowEntry flowEntryDB = store.getFlowEntry(flowEntry);
            if (Objects.isNull(flowEntryDB)) {
                log.warn("handle FLOW_FAILED message, the added entry not exist in DB, add it to DB, flowId={}",
                        flowEntry.id());
                event = store.addOrUpdateFlowRule(flowEntry);
            } else {
                log.debug("handle FLOW_FAILED message, update flow entry state in DB, deviceId={}, flowId={}, state={}, errType={}, errCode={}",
                        flowEntry.deviceId(), flowEntry.id(), flowEntry.state().name(), flowEntry.errType(), flowEntry.errCode());
                store.updateFlowEntryStateWithError(flowEntry.deviceId(), flowEntry.table(), flowEntry.id(), flowEntry.state(),
                        flowEntry.errType(), flowEntry.errCode());
                flowEntryDB = new DefaultFlowEntry(flowEntryDB, flowEntry.errType(), flowEntry.errCode());
                event = new FlowRuleEvent(RULE_FAILED, flowEntryDB);
            }
            if (Objects.isNull(event)) {
                event = new FlowRuleEvent(RULE_FAILED, flowEntry);
            }
            log.debug("post flow rule add failed event");
            post(event);
        }

        @Override
        public void flowRemoved(FlowEntry flowEntry) {
            checkNotNull(flowEntry, FLOW_RULE_NULL);
            checkValidity();
			FlowRuleEvent event = null;
            flowTableIndexService.handleFlowRuleRemoved(flowEntry);
            lastSeen.remove(flowEntry);
            firstSeen.remove(flowEntry);
            FlowEntry stored = store.getFlowEntry(flowEntry);
			
            if (stored == null) {
            	event = new FlowRuleEvent(RULE_REMOVED, flowEntry);
            	if (event != null) {
                    log.debug("Flow {} removed", flowEntry);
                    post(event);
                }
                log.debug("Rule already evicted from store: {}", flowEntry);
                return;
            }
            if (flowEntry.reason() == FlowEntry.FlowRemoveReason.HARD_TIMEOUT ||
                flowEntry.reason() == FlowEntry.FlowRemoveReason.IDLE_TIMEOUT ||
                flowEntry.reason() == FlowEntry.FlowRemoveReason.DELETE) {
                // 如果收到flowRemove消息，但是此时数据库时pending_add状态，表示删除后，马上又添加了该表项，就不用删除了。
                if (stored.state() != FlowEntry.FlowEntryState.PENDING_ADD) {
                    ((DefaultFlowEntry) stored).setState(FlowEntry.FlowEntryState.REMOVED);
                } else {
                    log.info("db entry state={}, do not remove this flow entry", stored.state());
                }
            }
            FlowRuleProvider frp = getProvider(flowEntry.deviceId());
            
            switch (stored.state()) {
                case ADDED:
                case PENDING_ADD:
//                    frp.applyFlowRule(stored);
                    break;
                case PENDING_REMOVE:
					store.removeFlowRule(stored);
                    event = new FlowRuleEvent(RULE_REMOVE_REQUESTED, stored);
                    break;
                case REMOVED:
                    store.removeFlowRuleFromDb(stored);
                    event = new FlowRuleEvent(RULE_REMOVED, stored);
                    break;
                default:
                    break;

            }
            if (event != null) {
                log.debug("Flow {} removed", flowEntry);
                post(event);
            }
        }


        private void flowMissing(FlowEntry flowRule, boolean isFlowOnlyInStore) {
            checkNotNull(flowRule, FLOW_RULE_NULL);
            checkValidity();
            FlowRuleProvider frp = getProvider(flowRule.deviceId());
            FlowRuleEvent event = null;
            switch (flowRule.state()) {
                case PENDING_REMOVE:
                case REMOVED:
                    event = store.removeFlowRule(flowRule);
                    log.debug("Flow {} removed", flowRule);
                    break;
                case ADDED:
                case PENDING_ADD:
                    event = store.pendingFlowRule(flowRule);
                    if (isFlowOnlyInStore) {
                        // Publishing RULE_ADD_REQUESTED event facilitates
                        // preparation of statistics for the concerned rule
                        if (event == null) {
                            event = new FlowRuleEvent(FlowRuleEvent.Type.RULE_ADD_REQUESTED, flowRule);
                        }
                    }
                    try {
                        frp.applyFlowRule(flowRule);
                    } catch (UnsupportedOperationException e) {
                        log.warn("Unsupported operation", e);
                        if (flowRule instanceof DefaultFlowEntry) {
                            //FIXME modification of "stored" flow entry outside of store
                            ((DefaultFlowEntry) flowRule).setState(FlowEntry.FlowEntryState.FAILED);
                        }
                    }
                    break;
                default:
                    log.debug("Flow {} has not been installed.", flowRule);
            }

            if (event != null) {
                post(event);
            }
        }

        private void extraneousFlow(FlowRule flowRule) {
            checkNotNull(flowRule, FLOW_RULE_NULL);
            checkValidity();
            // getProvider is customized to favor driverProvider
            FlowRuleProvider frp = getProvider(flowRule.deviceId());
            frp.removeFlowRule(flowRule);
            log.debug("Flow {} is on switch but not in store.", flowRule);
        }

        private boolean handleExistingFlow(FlowEntry flowEntry) {
            checkNotNull(flowEntry, FLOW_RULE_NULL);
            checkValidity();
            FlowEntry storedEntry = store.getFlowEntry(flowEntry);
            if ((storedEntry != null && storedEntry.state() != FlowEntry.FlowEntryState.PENDING_REMOVE)) {
                FlowRuleEvent event = store.addOrUpdateFlowRule(flowEntry);
//                store.updateFlowEntryState(flowEntry.deviceId(), flowEntry.id(), flowEntry.state());
                if (event == null) {
                    log.debug("No flow store event generated.");
                    return false;
                } else {
                    log.trace("Flow {} {}", flowEntry, event.type());
//                    post(event);
                }
            } else {
                log.debug("Removing flow rules....");
                removeFlowRules(flowEntry);
            }
            return true;
        }

        private boolean checkRuleLiveness(FlowEntry swRule, FlowEntry storedRule) {
            if (storedRule == null) {
                return false;
            }
            if (storedRule.isPermanent()) {
                return true;
            }

            final long timeout = storedRule.timeout() * 1000L;
            final long currentTime = System.currentTimeMillis();

            // Checking flow with hardTimeout
            if (storedRule.hardTimeout() != 0) {
                if (!firstSeen.containsKey(storedRule)) {
                    // First time rule adding
                    firstSeen.put(storedRule, currentTime);
                } else {
                    Long first = firstSeen.get(storedRule);
                    final long hardTimeout = storedRule.hardTimeout() * 1000L;
                    if ((currentTime - first) > hardTimeout) {
                        return false;
                    }
                }
            }

            if (storedRule.packets() != swRule.packets() || storedRule.bytes() != swRule.bytes()) {
                lastSeen.put(storedRule, currentTime);
                return true;
            }
            if (!lastSeen.containsKey(storedRule)) {
                // checking for the first time
                lastSeen.put(storedRule, storedRule.lastSeen());
                // Use following if lastSeen attr. was removed.
                //lastSeen.put(storedRule, currentTime);
            }
            Long last = lastSeen.get(storedRule);

            // concurrently removed? let the liveness check fail
            return last != null && (currentTime - last) <= timeout;
        }

        @Override
        public void pushFlowMetrics(DeviceId deviceId, Iterable<FlowEntry> flowEntries) {
            pushFlowMetricsInternal(deviceId, flowEntries, true);
        }

        @Override
        public void pushFlowMetricsWithoutFlowMissing(DeviceId deviceId, Iterable<FlowEntry> flowEntries) {
            pushFlowMetricsInternal(deviceId, flowEntries, false);
        }

        private void pushFlowMetricsInternal(DeviceId deviceId, Iterable<FlowEntry> flowEntries,
                                             boolean useMissingFlow) {
            Map<FlowEntry, FlowEntry> storedRules = Maps.newHashMap();
            store.getFlowEntries(deviceId).forEach(f -> storedRules.put(f, f));
            NodeId master;
            boolean done;
            // Processing flow rules
            for (FlowEntry rule : flowEntries) {
                try {
//                    FlowEntry storedRule = storedRules.remove(rule);
                    FlowEntry storedRule = store.getFlowEntry(rule);
                    if (storedRule != null) {
                        FlowRuleProvider frp = getProvider(rule.deviceId());
//                        if (storedRule.exactMatch(rule)) {
                        if(frp.compare(storedRule,rule)){
                            // we both have the rule, let's update some info then.
                            done = handleExistingFlow(rule);
                            if (!done) {
                                // Mastership change can occur during this iteration
                                master = mastershipService.getMasterFor(deviceId);
                                if (!Objects.equals(local, master)) {
                                    log.warn("Tried to update the flow stats while the node was not the master");
                                    return;
                                }
                            }
                        } else {
                            // Mastership change can occur during this iteration
                            master = mastershipService.getMasterFor(deviceId);
                            if (!Objects.equals(local, master)) {
                                log.warn("Tried to update the flows while the node was not the master");
                                return;
                            }
                            // the two rules are not an exact match - remove the
                            // switch's rule and install our rule
                            extraneousFlow(rule);
                            flowMissing(storedRule, false);
                        }
                    } else {
                        // the device has a rule the store does not have
                        if (!allowExtraneousRules) {
                            // Mastership change can occur during this iteration
                            master = mastershipService.getMasterFor(deviceId);
                            if (!Objects.equals(local, master)) {
                                log.warn("Tried to remove flows while the node was not the master");
                                return;
                            }
                            extraneousFlow(rule);
                        } else if (importExtraneousRules) { // Stores the rule, if so is indicated
                            FlowRuleEvent flowRuleEvent = store.addOrUpdateFlowRule(rule);
                            if (flowRuleEvent == null) {
                                // Mastership change can occur during this iteration
                                master = mastershipService.getMasterFor(deviceId);
                                if (!Objects.equals(local, master)) {
                                    log.warn("Tried to import flows while the node was not the master");
                                    return;
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("Can't process added or extra rule {} for device {}:{}",
                             rule, deviceId, e);
                }
            }

            synchronized(statsMap){
                try{
                    statsMap.put(deviceId,statsMap.get(deviceId)+1);

                    if(statsMap.get(deviceId) == statsCount){

                        log.info("stats ready for device:{}",deviceId);
                        post(new FlowRuleEvent(FlowRuleEvent.Type.RULE_STATS_READY, new DefaultFlowRule(deviceId)));
                    }
                }catch (Exception e){
                    log.error("Can't process put for statsMap for device {}:{}",deviceId,e);
                }
            }



            // DO NOT reinstall
            if (useMissingFlow) {
                for (FlowEntry rule : storedRules.keySet()) {
                    // Mastership change can occur during this iteration
                    master = mastershipService.getMasterFor(deviceId);
                    if (!Objects.equals(local, master)) {
                        log.warn("Tried to install missing rules while the node was not the master");
                        return;
                    }
                    try {
                        // there are rules in the store that aren't on the switch
                        log.debug("Adding the rule that is present in store but not on switch : {}", rule);
                        flowMissing(rule, true);
                    } catch (Exception e) {
                        log.warn("Can't add missing flow rule:", e);
                    }
                }
            }
        }

        @Override
        public void batchOperationCompleted(long batchId, CompletedBatchOperation operation) {
            store.batchOperationComplete(FlowRuleBatchEvent.completed(
                    new FlowRuleBatchRequest(batchId, Collections.emptySet()),
                    operation
            ));
        }

        @Override
        public void pushTableStatistics(DeviceId deviceId,
                                        List<TableStatisticsEntry> tableStats) {
            store.updateTableStatistics(deviceId, tableStats);
        }
    }

    // Store delegate to re-post events emitted from the store.
    private class InternalStoreDelegate implements FlowRuleStoreDelegate {


        // TODO: Right now we only dispatch events at individual flowEntry level.
        // It may be more efficient for also dispatch events as a batch.
        @Override
        public void notify(FlowRuleBatchEvent event) {
            final FlowRuleBatchRequest request = event.subject();
            switch (event.type()) {
                case BATCH_OPERATION_REQUESTED:
                    // Request has been forwarded to MASTER Node, and was
                    request.ops().forEach(
                            op -> {
                                switch (op.operator()) {
                                    case ADD:
                                        post(new FlowRuleEvent(RULE_ADD_REQUESTED, op.target()));
                                        break;
                                    case REMOVE:
                                        post(new FlowRuleEvent(RULE_REMOVE_REQUESTED, op.target()));
                                        break;
                                    case MODIFY:
                                        //TODO: do something here when the time comes.
                                        break;
                                    default:
                                        log.warn("Unknown flow operation operator: {}", op.operator());
                                }
                            }
                    );

                    DeviceId deviceId = event.deviceId();
                    FlowRuleBatchOperation batchOperation = request.asBatchOperation(deviceId);
                    // getProvider is customized to favor driverProvider
                    FlowRuleProvider flowRuleProvider = getProvider(deviceId);
                    if (flowRuleProvider != null) {
                        log.trace("Sending {} flow rules to {}", batchOperation.size(), deviceId);
                        flowRuleProvider.executeBatch(batchOperation);
                    }

                    break;

                case BATCH_OPERATION_COMPLETED:
                    // Operation completed, let's retrieve the processor and trigger the callback
                    FlowOperationsProcessor fops = pendingFlowOperations.remove(
                            event.subject().batchId());
                    if (fops != null) {
                        if (event.result().isSuccess()) {
                            fops.satisfy(event.deviceId());
                        } else {
                            fops.fail(event.deviceId(), event.result().failedItems());
                        }
                    } else {
                        log.warn("Unable to find flow operations processor for batch: {}", event.subject().batchId());
                    }
                    break;

                default:
                    break;
            }
        }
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

    private class FlowOperationsProcessor implements Runnable {
        // Immutable
        private final FlowRuleOperations fops;

        // Mutable
        private final List<Set<FlowRuleOperation>> stages;
     //   private final Set<DeviceId> pendingDevices = new HashSet<>();
        private boolean hasFailed = false;

        FlowOperationsProcessor(FlowRuleOperations ops) {
            this.stages = Lists.newArrayList(ops.stages());
            this.fops = ops;
        }

        @Override
        public synchronized void run() {
            if (!stages.isEmpty()) {
                process(stages.remove(0));
            } else if (!hasFailed) {
                fops.callback().onSuccess(fops);
            }
        }

        private void process(Set<FlowRuleOperation> ops) {
            DeviceId deviceId=null;
            Set<FlowRuleBatchEntry> operations=new HashSet<FlowRuleBatchEntry>();
            for (FlowRuleOperation op : ops) {
            	if(deviceId==null) {
            		deviceId=op.rule().deviceId();            		
            	}else {
            		if(!deviceId.equals(op.rule().deviceId())) {
            			log.error("Don't allow ops of different devices {}", ops);
            		}
            	}
                // 数据库中如果存在该flowrule且不是FAILED状态时，并且当前是新增flowrule时，不用重复下发，直接跳过
                if(op.rule().isStored()){
                    FlowEntry dbEntry = store.getFlowEntry(op.rule(), false);
                    if (Objects.nonNull(dbEntry) && op.type() == FlowRuleOperation.Type.ADD) {
                        if (dbEntry.state() == FlowEntry.FlowEntryState.FAILED) {
                            // 之前下发失败的表项，如果应用重下，则需要重新下发，先删除数据库的记录后再下发
                            store.removeFlowRuleFromDb(dbEntry);
                        } else {
                            //数据库中存在但并不是同一个表项，如block_cookie不相同，则删除store里的表项，下发应用下发的表项
                            FlowRuleProvider frp = getProvider(op.rule().deviceId());
                            if(frp.compare(dbEntry,op.rule())){
                                if(dbEntry.state() == FlowEntry.FlowEntryState.PENDING_REMOVE){
                                    //store.addOrUpdateFlowRule(dbEntry);
                                    store.updateFlowEntryState(dbEntry.deviceId(), dbEntry.table(),
                                            dbEntry.id(), FlowEntry.FlowEntryState.PENDING_ADD);
                                } else if (dbEntry.state() == FlowEntry.FlowEntryState.ADDED) {
                                    log.warn("the flow rule to be added already exists in DB, ignore it. flowId={}， " +
                                            "db state={}", op.rule().id(), dbEntry.state().name());
                                    // 重复下的added状态的表项，直接post added事件给应用
                                    post(new FlowRuleEvent(RULE_ADDED, dbEntry));
                                    continue;
                                }
                            }else{
                                log.warn("dbEntry not equals opEntry,remove all.dbEntry={},opEntry={}", dbEntry, op.rule());
                                store.removeFlowRuleFromDb(dbEntry);
                                frp.removeFlowRule(dbEntry);
                            }
                        }
                    } else if (Objects.nonNull(dbEntry) && op.type() == FlowRuleOperation.Type.REMOVE) {
                        // 提前更新为PENDING_REMOVED，取消sotre里面改PENDING_REMOVED的逻辑
                        store.updateFlowEntryState(op.rule().deviceId(), op.rule().table(),
                                op.rule().id(), FlowEntry.FlowEntryState.PENDING_REMOVE);
                    }
                }

            	operations.add(new FlowRuleBatchEntry(mapOperationType(op.type()), op.rule()));
            }
            
            long id = idGenerator.getNewId();
            final FlowRuleBatchOperation b = new FlowRuleBatchOperation(operations,
                                                                        deviceId, id);
            pendingFlowOperations.put(id, this);
            
            if(fops.isStored()) {
            	deviceInstallers.execute(() -> store.storeBatch(b),deviceId.hashCode());
            }else {
            	delegate.notify(FlowRuleBatchEvent.requested(
            			new FlowRuleBatchRequest(id,operations), deviceId));

            }
        }

		synchronized void satisfy(DeviceId deviceId) {
            operationsService.execute(this,deviceId.hashCode());
        }

        synchronized void fail(DeviceId deviceId, Set<? extends FlowRule> failures) {
            hasFailed = true;            
            
            operationsService.execute(this,deviceId.hashCode());

            FlowRuleOperations.Builder failedOpsBuilder = FlowRuleOperations.builder();
            failures.forEach(failedOpsBuilder::add);

            fops.callback().onError(failedOpsBuilder.build());
        }
    }

    @Override
    public Iterable<TableStatisticsEntry> getFlowTableStatistics(DeviceId deviceId) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        return store.getTableStatistics(deviceId);
    }

    @Override
    public long getActiveFlowRuleCount(DeviceId deviceId) {
        checkNotNull(deviceId, DEVICE_ID_NULL);
        return store.getActiveFlowRuleCount(deviceId);
    }

    @Override
    public FlowEntry getFlowEntryByCookie(DeviceId deviceId, int tableId, long cookie) {
        Iterable<FlowEntry> entryList = store.getFlowEntries(deviceId);
        if (Objects.nonNull(entryList) && entryList.iterator().hasNext()) {
            return StreamSupport.stream(entryList.spliterator(), false)
                    .filter(entry -> entry.table().compareTo(IndexTableId.of(tableId)) == 0 && entry.id().id() == cookie)
                    .findFirst().orElse(null);
        }
        return null;
    }

    @Override
    public byte[] getFlowEntryMetadata(DeviceId deviceId, int tableId, long cookie) {
        Iterable<FlowEntry> entryList = store.getFlowEntries(deviceId);
        if (Objects.nonNull(entryList) && entryList.iterator().hasNext()) {
            FlowEntry flowEntry = StreamSupport.stream(entryList.spliterator(), false)
                    .filter(entry -> entry.table().compareTo(IndexTableId.of(tableId)) == 0 && entry.id().id() == cookie)
                    .findFirst().orElse(null);
            if (Objects.nonNull(flowEntry)) {
                FlowRuleProvider provider = getProvider(deviceId);
                return provider.parseFlowEntryMetadata(flowEntry);
            }
        }
        return ByteBuffer.allocate(0).array();
    }

    @Override
    public void applyFLowRuleWithoutDBCheck(FlowRule... flowRules) {
        log.info("this method implement by FlowRuleManaerNew");
    }

    @Override
    public void purgeFlowRuleAndIndex(DeviceId deviceId) {
        log.info("this method implement by FlowRuleManaerNew");
    }

    @Override
    public boolean getFlowStats(DeviceId deviceId){
        if(statsMap.containsKey(deviceId)){
            if(statsMap.get(deviceId) == statsCount){
                return true;
            }
            return false;
        }
        return false;
    }

    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
            DeviceId deviceId = event.subject().id();
            Boolean statsFlag = cfgService.getProperty(componentName,attribute).asBoolean();
            switch (event.type()) {
                case DEVICE_ADDED:
                    if(!statsFlag){
                        statsMap.put(deviceId,statsCount);
                        post(new FlowRuleEvent(FlowRuleEvent.Type.RULE_STATS_READY, new DefaultFlowRule(deviceId)));
                    }else{
                        statsMap.put(deviceId,0);
                    }
                    store.purgeFlowRule(deviceId);
                    break;
                case DEVICE_REMOVED:
                case DEVICE_AVAILABILITY_CHANGED:
                    executeService.schedule(() -> {
                        dealDeviceRemoveOrAvaliableChangeEvent(deviceId, statsFlag);
                    });
                    break;
                default:
                    break;
            }
        }

        /**
         * 处理设备移除或者可用状态变化的事件
         *
         * @param deviceId  设备ID
         * @param statsFlag 统计标志
         */
        private void dealDeviceRemoveOrAvaliableChangeEvent(DeviceId deviceId, Boolean statsFlag) {
            if (!deviceService.isAvailable(deviceId)) {
                if(statsMap.containsKey(deviceId)){
                    statsMap.put(deviceId,0);
                }
                BasicDeviceConfig cfg = netCfgService.getConfig(deviceId, BasicDeviceConfig.class);
                //if purgeOnDisconnection is set for the device or it's a global configuration
                // lets remove the flows. Priority is given to the per device flag
                boolean purge = cfg != null && cfg.isPurgeOnDisconnectionConfigured() ?
                        cfg.purgeOnDisconnection() : purgeOnDisconnection;
                if (purge) {
                    log.info("PurgeOnDisconnection is requested for device {}, " +
                            "removing flows", deviceId);
                    store.purgeFlowRule(deviceId);
                    flowTableIndexService.purgeDeviceTableIndex(deviceId);
                }
            }else{
                store.purgeFlowRule(deviceId);
                flowTableIndexService.purgeDeviceTableIndex(deviceId);
                if(!statsFlag){
                    statsMap.put(deviceId,statsCount);
                    post(new FlowRuleEvent(FlowRuleEvent.Type.RULE_STATS_READY, new DefaultFlowRule(deviceId)));
                }else{
                    statsMap.put(deviceId,0);
                }
            }
        }
    }
}
