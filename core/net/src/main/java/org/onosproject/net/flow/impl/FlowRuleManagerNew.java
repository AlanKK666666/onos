package org.onosproject.net.flow.impl;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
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
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleCacheDelegate;
import org.onosproject.net.flow.FlowRuleCacheService;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleOperation;
import org.onosproject.net.flow.FlowRuleOperations;
import org.onosproject.net.flow.FlowRuleProgrammable;
import org.onosproject.net.flow.FlowRuleProvider;
import org.onosproject.net.flow.FlowRuleProviderRegistry;
import org.onosproject.net.flow.FlowRuleProviderService;
import org.onosproject.net.flow.FlowRuleService;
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
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collections;
import java.util.Dictionary;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static com.google.common.base.Preconditions.checkNotNull;
import static org.onosproject.net.OsgiPropertyConstants.ALLOW_EXTRANEOUS_RULES;
import static org.onosproject.net.OsgiPropertyConstants.ALLOW_EXTRANEOUS_RULES_DEFAULT;
import static org.onosproject.net.OsgiPropertyConstants.IMPORT_EXTRANEOUS_RULES;
import static org.onosproject.net.OsgiPropertyConstants.IMPORT_EXTRANEOUS_RULES_DEFAULT;
import static org.onosproject.net.OsgiPropertyConstants.PURGE_ON_DISCONNECTION;
import static org.onosproject.net.OsgiPropertyConstants.PURGE_ON_DISCONNECTION_DEFAULT;
import static org.onosproject.net.flow.FlowRuleEvent.Type.*;
import static org.onosproject.security.AppGuard.checkPermission;
import static org.onosproject.security.AppPermission.Type.FLOWRULE_READ;
import static org.onosproject.security.AppPermission.Type.FLOWRULE_WRITE;

/**
 * <pre>
 *  新增的FlowRuleManager实现，替换原来的FlowRuleManager
 *
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/9
 * @since SeaCentralCtl 2.2.2
 **/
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
                PURGE_ON_DISCONNECTION + ":Boolean=" + PURGE_ON_DISCONNECTION_DEFAULT
        }
)
public class FlowRuleManagerNew extends AbstractListenerProviderRegistry<FlowRuleEvent, FlowRuleListener,
        FlowRuleProvider, FlowRuleProviderService>
        implements FlowRuleService, FlowRuleProviderRegistry, FlowTableIndexService {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(FlowRuleManagerNew.class);

    private static final String DEVICE_ID_NULL = "Device ID cannot be null";
    private static final String FLOW_RULE_NULL = "FlowRule cannot be null";

    /** Purge entries associated with a device when the device goes offline. */
    private boolean purgeOnDisconnection = PURGE_ON_DISCONNECTION_DEFAULT;
    /** Allow flow rules in switch not installed by ONOS. */
    private boolean allowExtraneousRules = ALLOW_EXTRANEOUS_RULES_DEFAULT;
    /** Allow to import flow rules in switch not installed by ONOS. */
    private boolean importExtraneousRules = IMPORT_EXTRANEOUS_RULES_DEFAULT;

    /**
     * flowrule分组key的格式
     */
    private static final String GROUP_KEY_FMT = "%s_%s";

    private final FlowRuleDriverProvider driverProvider = new FlowRuleDriverProvider();
    private final FlowRuleCacheDelegate delegate = new InternalCacheDelegate();
    private final DeviceListener deviceListener = new InternalDeviceListener();
    private final Map<Long, FlowOperationsProcessor> pendingFlowOperations = new ConcurrentHashMap<>();

    private FlowTableIndexServiceImpl flowTableIndexService;
    private NodeId local;
    private IdGenerator idGenerator;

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
    protected IDatabase databaseApi;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService executeService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleCacheService flowRuleCacheService;

    @Activate
    public void activate(ComponentContext context){
        eventDispatcher.addSink(FlowRuleEvent.class, listenerRegistry);
        deviceService.addListener(deviceListener);
        flowRuleCacheService.setDelegate(delegate);
        cfgService.registerProperties(getClass());

        idGenerator = coreService.getIdGenerator(FLOW_OP_TOPIC);
        local = clusterService.getLocalNode().id();
        flowTableIndexService = new FlowTableIndexServiceImpl(databaseApi);

        driverProvider.init(new InternalFlowRuleProviderService(driverProvider),
                deviceService, mastershipService, 30);
        LOGGER.info("FlowRuleManager started");
    }

    @Deactivate
    public void deactivate() {
        driverProvider.terminate();
        deviceService.removeListener(deviceListener);
        cfgService.unregisterProperties(getClass(), false);
        eventDispatcher.removeSink(FlowRuleEvent.class);
        flowRuleCacheService.unsetDelegate(delegate);
        LOGGER.info("FlowRuleManager stoped");
    }

    @Modified
    public void modified(ComponentContext context){
        if (context != null) {
            readComponentConfiguration(context);
        }
    }

    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        Boolean flag = Tools.isPropertyEnabled(properties, PURGE_ON_DISCONNECTION);
        if (flag == null) {
            LOGGER.info("PurgeOnDisconnection is not configured, using current value of {}", purgeOnDisconnection);
        } else {
            purgeOnDisconnection = flag;
            LOGGER.info("Configured. PurgeOnDisconnection is {}", purgeOnDisconnection ? "enabled" : "disabled");
        }
        flag = Tools.isPropertyEnabled(properties, ALLOW_EXTRANEOUS_RULES);
        if (flag == null) {
            LOGGER.info("AllowExtraneousRules is not configured, using current value of {}", allowExtraneousRules);
        } else {
            allowExtraneousRules = flag;
            LOGGER.info("Configured. AllowExtraneousRules is {}", allowExtraneousRules ? "enabled" : "disabled");
        }

        flag = Tools.isPropertyEnabled(properties, IMPORT_EXTRANEOUS_RULES);
        if (flag == null) {
            LOGGER.info("ImportExtraneousRules is not configured, using current value of {}", importExtraneousRules);
        } else {
            importExtraneousRules = flag;
            LOGGER.info("Configured. importExtraneousRules is {}", importExtraneousRules ? "enabled" : "disabled");
        }
    }

    @Override
    protected FlowRuleProvider defaultProvider() {
        return driverProvider;
    }

    @Override
    public int getFlowRuleCount() {
        checkPermission(FLOWRULE_READ);
        return flowRuleCacheService.getFlowRuleCount();
    }

    @Override
    public int getFlowRuleCount(DeviceId deviceId) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        return flowRuleCacheService.getFlowRuleCount(deviceId);
    }

    @Override
    public int getFlowRuleCount(DeviceId deviceId, FlowEntry.FlowEntryState state) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        return flowRuleCacheService.getFlowRuleCount(deviceId, state);
    }

    @Override
    public FlowEntry getFlowEntry(FlowRule rule) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(rule, FLOW_RULE_NULL);
        return flowRuleCacheService.getFlowEntry(rule);
    }

    @Override
    public Iterable<FlowEntry> getFlowEntries(DeviceId deviceId) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        return flowRuleCacheService.getFlowEntries(deviceId);
    }

    @Override
    public void applyFlowRules(FlowRule... flowRules) {
        checkPermission(FLOWRULE_WRITE);
        checkNotNull(flowRules, "flowRules can't be null");
        try {
            // 将FlowRule列表进行分组，按照deviceId_isStored的key进行分组，根据设备ID和是否存储进行批量操作
            Map<String, List<FlowRule>> group = Arrays.stream(flowRules)
                    .collect(Collectors.groupingBy(rule -> String.format(GROUP_KEY_FMT,
                            rule.deviceId().toString(), rule.isStored())));
            for (List<FlowRule> flowRuleList : group.values()) {
                FlowRuleOperations.Builder builder = FlowRuleOperations.builder();
                flowRuleList.forEach(builder::add);
                // 同一个列表中的store状态一定是一样的，取第一个即可
                builder.makeStored(flowRuleList.get(0).isStored());
                new FlowOperationsProcessor(builder.build()).process();
            }
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    @Override
    public void purgeFlowRules(DeviceId deviceId) {
        checkPermission(FLOWRULE_WRITE);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        flowRuleCacheService.purgeFlowRule(deviceId);
    }

    @Override
    public void purgeFlowRules(DeviceId deviceId, ApplicationId appId) {
        checkPermission(FLOWRULE_WRITE);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        checkNotNull(appId, "Application ID cannot be null!");
        flowRuleCacheService.purgeFlowRule(deviceId, appId);
    }

    @Override
    public void removeFlowRules(FlowRule... flowRules) {
        checkPermission(FLOWRULE_WRITE);
        checkNotNull(flowRules, "flowRules can't be null");
        try {
            // 将FlowRule列表进行分组，按照deviceId_isStored的key进行分组，根据设备ID和是否存储进行批量操作
            Map<String, List<FlowRule>> group = Arrays.stream(flowRules)
                    .collect(Collectors.groupingBy(rule -> String.format(GROUP_KEY_FMT,rule.deviceId().toString(), rule.isStored())));
            for (List<FlowRule> flowRuleList : group.values()) {
                FlowRuleOperations.Builder builder = FlowRuleOperations.builder();
                flowRuleList.forEach(builder::remove);
                // 同一个列表中的store状态一定是一样的，取第一个即可
                builder.makeStored(flowRuleList.get(0).isStored());
                new FlowOperationsProcessor(builder.build()).process();
            }
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    @Override
    public void removeFlowRulesById(ApplicationId appId) {
        checkPermission(FLOWRULE_WRITE);
        Set<FlowRule> flowEntries = Sets.newHashSet();
        for (Device d : deviceService.getDevices()) {
            for (FlowEntry entry : flowRuleCacheService.getFlowEntries(d.id())) {
                if (appId.equals(entry.appId())) {
                    flowEntries.add(entry);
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
            for (FlowEntry entry : flowRuleCacheService.getFlowEntries(d.id())) {
                if (id.id() == entry.appId()) {
                    flowEntries.add(entry);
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
            for (FlowEntry flowEntry : flowRuleCacheService.getFlowEntries(d.id())) {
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
                new FlowOperationsProcessor(builder.build()).process();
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
        LOGGER.warn("should not be calling getProvider(ProviderId)");
        return super.getProvider(pid);
    }

    /**
     * {@inheritDoc}
     * if the Device does not support {@link FlowRuleProgrammable}.
     */
    @Override
    protected synchronized FlowRuleProvider getProvider(DeviceId deviceId) {
        checkNotNull(deviceId, DEVICE_ID_NULL);
        // if device supports FlowRuleProgrammable,use FlowRuleProgrammable via FlowRuleDriverProvider
        return Optional.ofNullable(deviceService.getDevice(deviceId))
                .filter(dev -> dev.is(FlowRuleProgrammable.class))
                .<FlowRuleProvider>map(x -> driverProvider)
                .orElseGet(() -> super.getProvider(deviceId));
    }

    @Override
    public Iterable<TableStatisticsEntry> getFlowTableStatistics(DeviceId deviceId) {
        checkPermission(FLOWRULE_READ);
        checkNotNull(deviceId, DEVICE_ID_NULL);
        return flowRuleCacheService.getTableStatistics(deviceId);
    }

    @Override
    public boolean getFlowStats(DeviceId deviceId) {
        // tips: deprecated method, nobody use this method now.
        return false;
    }

    @Override
    public FlowEntry getFlowEntryByCookie(DeviceId deviceId, int tableId, long cookie) {
        Iterable<FlowEntry> entryList = flowRuleCacheService.getFlowEntries(deviceId);
        if (Objects.nonNull(entryList) && entryList.iterator().hasNext()) {
            return StreamSupport.stream(entryList.spliterator(), false)
                    .filter(entry -> entry.table().compareTo(IndexTableId.of(tableId)) == 0 && entry.id().id() == cookie)
                    .findFirst().orElse(null);
        }
        return null;
    }

    @Override
    public byte[] getFlowEntryMetadata(DeviceId deviceId, int tableId, long cookie) {
        Iterable<FlowEntry> entryList = flowRuleCacheService.getFlowEntries(deviceId);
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
        checkPermission(FLOWRULE_WRITE);
        Map<DeviceId, List<FlowRule>> groups = Arrays.stream(flowRules)
                .collect(Collectors.groupingBy(FlowRule::deviceId));
        for (List<FlowRule> flows : groups.values()) {
            Set<FlowRuleBatchEntry> operations= new HashSet<>();
            flows.forEach(flowrule -> {
                operations.add(new FlowRuleBatchEntry(mapOperationType(FlowRuleOperation.Type.ADD), flowrule));
            });
            long id = idGenerator.getNewId();
            DeviceId deviceId = flows.get(0).deviceId();
            //不存入DB，直接下发到交换机，交换机返回后，不论是否DB中有该记录，都会更新到DB中
            delegate.notify(FlowRuleBatchEvent.requested(
                    new FlowRuleBatchRequest(id,operations), deviceId));
        }
    }

    @Override
    public void purgeFlowRuleAndIndex(DeviceId deviceId) {
        flowRuleCacheService.purgeFlowRule(deviceId);
        flowTableIndexService.purgeDeviceTableIndex(deviceId);
    }

    @Override
    public List<Long> getAvaliableIndexs(DeviceId deviceId, int tableId, int number) {
        return flowTableIndexService.getAvaliableIndexs(deviceId, tableId,number);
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
//--------Internal class-----------------------------------------------------------------------------

    private class FlowOperationsProcessor{
        // Immutable
        private final FlowRuleOperations fops;

        // Mutable
        private final List<Set<FlowRuleOperation>> stages;
        private boolean hasFailed = false;

        FlowOperationsProcessor(FlowRuleOperations ops) {
            this.stages = Lists.newArrayList(ops.stages());
            this.fops = ops;
        }

        public void process() {
            if (!stages.isEmpty()) {
                process(stages.remove(0));
            } else if (!hasFailed) {
                fops.callback().onSuccess(fops);
            }
        }

        /**
         * 处理FlowRule，下发或者删除
         * @param ops   FlowRule操作
         */
        private void process(Set<FlowRuleOperation> ops) {
            DeviceId deviceId=null;
            Set<FlowRuleBatchEntry> operations=new HashSet<FlowRuleBatchEntry>();
            for (FlowRuleOperation op : ops) {
                if(deviceId==null) {
                    deviceId=op.rule().deviceId();
                }else if(!deviceId.equals(op.rule().deviceId())){
                    LOGGER.error("Don't allow ops of different devices {}", ops);
                }
                // 需要存储，则查询缓存进行判断；不需要存储，则直接加入批量操作列表
                if (op.rule().isStored()) {
                    FlowEntry cacheFlowRule = flowRuleCacheService.getFlowEntry(op.rule());
                    if (Objects.nonNull(cacheFlowRule)) {
                        if (op.type() == FlowRuleOperation.Type.ADD) {
                            if (cacheFlowRule.state() == FlowEntry.FlowEntryState.FAILED) {
                                // 之前下发失败的表项，如果应用重下，则需要重新下发，先删除数据库的记录后再下发
                                flowRuleCacheService.removeFlowRule(cacheFlowRule);
                            } else {
                                //数据库中存在但并不是同一个表项，如block_cookie不相同，则删除store里的表项，下发应用下发的表项
                                FlowRuleProvider frp = getProvider(op.rule().deviceId());
                                if (frp.compare(cacheFlowRule, op.rule())) {
                                    if (cacheFlowRule.state() == FlowEntry.FlowEntryState.PENDING_REMOVE) {
                                        flowRuleCacheService.updateFlowEntryState(cacheFlowRule.deviceId(), cacheFlowRule.table(),
                                                cacheFlowRule.id(), FlowEntry.FlowEntryState.PENDING_ADD);
                                    } else if (cacheFlowRule.state() == FlowEntry.FlowEntryState.ADDED){
                                        // 2024-7-29修改：去掉允许软超时和硬超时的表项重新下发的逻辑
                                        LOGGER.warn("the flow rule to be added already exists in DB, ignore it. " +
                                                "flowId={}， db state={}, app={}", op.rule().id(),
                                                cacheFlowRule.state().name(), op.rule().appId());
                                        // 重复下的added状态的表项，直接post added事件给应用
                                        post(new FlowRuleEvent(RULE_ADDED, new DefaultFlowEntry(op.rule())));
                                        continue;
                                    } else {
                                        LOGGER.warn("other state.flowId={}，db state={}", op.rule().id(), cacheFlowRule.state().name());
                                    }
                                } else {
                                    LOGGER.warn("cacheEntry not equals opEntry,remove cacheEntry from device." +
                                            "cacheEntry={},opEntry={}", cacheFlowRule, op.rule());
                                    flowRuleCacheService.removeFlowRule(cacheFlowRule);
                                    // fixbug:2898，删除交换机flowid相同，但内容不同的表项，会导致组播index分配错误
                                    // 此处先注释真实删除交换机表项的逻辑，flowid相同的表项交换机会直接覆盖，不用删除，
                                    // 但是p4表项的情况不会被覆盖，作此注释
                                    //frp.removeFlowRule(cacheFlowRule);
                                }
                            }
                        } else if (op.type() == FlowRuleOperation.Type.REMOVE){
                            flowRuleCacheService.updateFlowEntryState(op.rule().deviceId(), op.rule().table(),
                                    op.rule().id(), FlowEntry.FlowEntryState.PENDING_REMOVE);
                        } else {
                            LOGGER.warn("other opType={}, flowId={}", op.type(), op.rule().id());
                        }
                    }
                }
                operations.add(new FlowRuleBatchEntry(mapOperationType(op.type()), op.rule()));
            }
            long id = idGenerator.getNewId();
            final FlowRuleBatchOperation b = new FlowRuleBatchOperation(operations, deviceId, id);
            pendingFlowOperations.put(id, this);
            // FlowRule需要持久化
            if (fops.isStored()) {
                flowRuleCacheService.storeBatch(b);
            } else {
                // 无需持化，直接发送REQUESTED事件
                delegate.notify(FlowRuleBatchEvent.requested(
                        new FlowRuleBatchRequest(id,operations), deviceId));
            }
        }

        synchronized void satisfy(DeviceId deviceId) {
            this.process();
        }

        synchronized void fail(DeviceId deviceId, Set<? extends FlowRule> failures) {
            hasFailed = true;
            this.process();
            FlowRuleOperations.Builder failedOpsBuilder = FlowRuleOperations.builder();
            failures.forEach(failedOpsBuilder::add);
            fops.callback().onError(failedOpsBuilder.build());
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

    // manager<-->cache delegate
    private class InternalCacheDelegate implements FlowRuleCacheDelegate {
        @Override
        public void notify(FlowRuleBatchEvent event) {
            final FlowRuleBatchRequest request = event.subject();
            switch (event.type()) {
                case BATCH_OPERATION_REQUESTED:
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
                                        LOGGER.warn("Unknown flow operation operator: {}", op.operator());
                                }
                            }
                    );
                    // 下发FlowRule到交换机
                    DeviceId deviceId = event.deviceId();
                    FlowRuleBatchOperation batchOperation = request.asBatchOperation(deviceId);
                    FlowRuleProvider flowRuleProvider = getProvider(deviceId);
                    if (flowRuleProvider != null) {
                        LOGGER.trace("Sending {} flow rules to {}", batchOperation.size(), deviceId);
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
                        LOGGER.warn("Unable to find flow operations processor for batch: {}", event.subject().batchId());
                    }
                    break;
                default:
                    break;
            }
        }
    }


    // provider
    private class InternalFlowRuleProviderService
            extends AbstractProviderService<FlowRuleProvider>
            implements FlowRuleProviderService {

        final Map<FlowEntry, Long> firstSeen = Maps.newConcurrentMap();
        final Map<FlowEntry, Long> lastSeen = Maps.newConcurrentMap();


        protected InternalFlowRuleProviderService(FlowRuleProvider provider) {
            super(provider);
        }

        @Override
        public void pushFlowMetrics(DeviceId deviceId, Iterable<FlowEntry> flowEntries) {
            pushFlowMetricsInternal(deviceId, flowEntries, true);
        }

        @Override
        public void pushFlowMetricsWithoutFlowMissing(DeviceId deviceId, Iterable<FlowEntry> flowEntries) {
            // OpenFlowRuleProvider  call this method
//            pushFlowMetricsInternal(deviceId, flowEntries, false);
             pushFlowUpdate(deviceId, flowEntries);
        }

        private void pushFlowUpdate(DeviceId deviceId, Iterable<FlowEntry> flowEntries){
            for (FlowEntry rule : flowEntries){
                FlowRuleEvent event = new FlowRuleEvent(RULE_UPDATED, rule);
                post(event);
            }
        }

        private void pushFlowMetricsInternal(DeviceId deviceId, Iterable<FlowEntry> flowEntries, boolean useMissingFlow){
            Map<FlowEntry, FlowEntry> storedRules = Maps.newHashMap();
            flowRuleCacheService.getFlowEntries(deviceId).forEach(f -> storedRules.put(f, f));
            NodeId master;
            boolean done;
            // Processing flow rules
            for (FlowEntry rule : flowEntries) {
                try {
                    FlowEntry storedRule = storedRules.remove(rule);
                    if (storedRule != null) {
                        FlowRuleProvider frp = getProvider(rule.deviceId());
//                        if (storedRule.exactMatch(rule)) {
                        if (frp.compare(storedRule, rule)) {
                            // we both have the rule, let's update some info then.
                            done = handleExistingFlow(rule);
                            if (!done) {
                                // Mastership change can occur during this iteration
                                master = mastershipService.getMasterFor(deviceId);
                                if (!Objects.equals(local, master)) {
                                    LOGGER.warn("Tried to update the flow stats while the node was not the master");
                                    return;
                                }
                            }
                        } else {
                            // Mastership change can occur during this iteration
                            master = mastershipService.getMasterFor(deviceId);
                            if (!Objects.equals(local, master)) {
                                LOGGER.warn("Tried to update the flows while the node was not the master");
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
                                LOGGER.warn("Tried to remove flows while the node was not the master");
                                return;
                            }
                            extraneousFlow(rule);
                        } else if (importExtraneousRules) { // Stores the rule, if so is indicated
                            flowRuleCacheService.addOrUpdateFlowRule(rule);
                            master = mastershipService.getMasterFor(deviceId);
                            if (!Objects.equals(local, master)) {
                                LOGGER.warn("Tried to import flows while the node was not the master");
                                return;
                            }
                        }
                    }
                } catch (Exception e) {
                    LOGGER.warn("Can't process added or extra rule {} for device {}:{}",
                            rule, deviceId, e);
                }
            }
            // DO NOT reinstall
            if (useMissingFlow) {
                for (FlowEntry rule : storedRules.keySet()) {
                    // Mastership change can occur during this iteration
                    master = mastershipService.getMasterFor(deviceId);
                    if (!Objects.equals(local, master)) {
                        LOGGER.warn("Tried to install missing rules while the node was not the master");
                        return;
                    }
                    try {
                        // there are rules in the store that aren't on the switch
                        LOGGER.debug("Adding the rule that is present in store but not on switch : {}", rule);
                        flowMissing(rule, true);
                    } catch (Exception e) {
                        LOGGER.warn("Can't add missing flow rule:", e);
                    }
                }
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
                    flowRuleCacheService.removeFlowRule(flowRule);
                    event = new FlowRuleEvent(RULE_REMOVED, flowRule);
                    LOGGER.debug("Flow {} removed", flowRule);
                    break;
                case ADDED:
                case PENDING_ADD:
                    event = flowRuleCacheService.pendingFlowRule(flowRule);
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
                        LOGGER.warn("Unsupported operation", e);
                        if (flowRule instanceof DefaultFlowEntry) {
                            //FIXME modification of "stored" flow entry outside of store
                            ((DefaultFlowEntry) flowRule).setState(FlowEntry.FlowEntryState.FAILED);
                        }
                    }
                    break;
                default:
                    LOGGER.debug("Flow {} has not been installed.", flowRule);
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
            LOGGER.debug("Flow {} is on switch but not in store.", flowRule);
        }

        private boolean handleExistingFlow(FlowEntry flowEntry) {
            checkNotNull(flowEntry, FLOW_RULE_NULL);
            checkValidity();
            FlowEntry storedEntry = flowRuleCacheService.getFlowEntry(flowEntry);
            if ((storedEntry != null && storedEntry.state() != FlowEntry.FlowEntryState.PENDING_REMOVE)) {
                flowRuleCacheService.addOrUpdateFlowRule(flowEntry);
                // rule added or update,then send RULE_ADDED事件
                FlowRuleEvent event = new FlowRuleEvent(RULE_ADDED, flowEntry);;
//                store.updateFlowEntryState(flowEntry.deviceId(), flowEntry.id(), flowEntry.state());
                if (event == null) {
                    LOGGER.debug("No flow store event generated.");
                    return false;
                } else {
                    LOGGER.trace("Flow {} {}", flowEntry, event.type());
//                    post(event);
                }
            } else {
                LOGGER.debug("Removing flow rules....");
                removeFlowRules(flowEntry);
            }
            return true;
        }

        @Override
        public void pushTableStatistics(DeviceId deviceId, List<TableStatisticsEntry> tableStats) {
            // used by OpenFlowRuleProvider and FlowRuleDriverProvider
            flowRuleCacheService.updateTableStatistics(deviceId, tableStats);
        }

        @Override
        public void batchOperationCompleted(long batchId, CompletedBatchOperation operation) {
            flowRuleCacheService.batchOperationComplete(FlowRuleBatchEvent.completed(
                    new FlowRuleBatchRequest(batchId, Collections.emptySet()),
                    operation
            ));
        }

        @Override
        public void flowAdded(FlowEntry flowEntry) {
            checkNotNull(flowEntry, FLOW_RULE_NULL);
            checkValidity();
            FlowRuleEvent event = null;
            FlowEntry cacheEntry = flowRuleCacheService.getFlowEntry(flowEntry);
            if (Objects.isNull(cacheEntry)) {
                LOGGER.debug("handle FLOW_ADDED message, the added entry not exist in DB, add it to DB, flowId={}",
                        flowEntry.id().value());
                flowRuleCacheService.addOrUpdateFlowRule(flowEntry);
                event = new FlowRuleEvent(RULE_ADDED, flowEntry);
            } else {
                LOGGER.debug("handle FLOW_ADDED message, update flow entry state in DB, deviceId={}, flowId={}, state={}",
                        flowEntry.deviceId(), flowEntry.id(), flowEntry.state().name());
                flowRuleCacheService.updateFlowEntryState(flowEntry.deviceId(),flowEntry.table(), flowEntry.id(), flowEntry.state());
                event = new FlowRuleEvent(RULE_ADDED, cacheEntry);
            }
            LOGGER.debug("post flow rule added event.");
            post(event);
        }

        @Override
        public void flowFailed(FlowEntry flowEntry) {
            checkNotNull(flowEntry, FLOW_RULE_NULL);
            checkValidity();
            FlowRuleEvent event = null;

            FlowEntry flowEntryDB = flowRuleCacheService.getFlowEntry(flowEntry);
            if (Objects.isNull(flowEntryDB)) {
                LOGGER.warn("handle FLOW_FAILED message, the added entry not exist in DB, add it to DB, flowId={}",
                        flowEntry.id());
                flowRuleCacheService.addOrUpdateFlowRule(flowEntry);
                event = new FlowRuleEvent(RULE_FAILED , flowEntry);
            } else {
                // 数据库是ADDED/PENDING_ADD状态，但是此时收到了code=1，table下发失败的情况，此时过滤这个错误，直接返回added消息
                // 同时更新数据库状态为added，fixbug：http://211.89.230.148:8183/bug-view-2850.html
                if ((flowEntryDB.state() == FlowEntry.FlowEntryState.ADDED || flowEntryDB.state() == FlowEntry.FlowEntryState.PENDING_ADD)
                        && flowEntry.errCode() == 1 && flowEntry.errType() == 1) {
                    LOGGER.warn("flowId={}, db entry state={}, but receive FLOW_FAILED message, errorType={}, errorCode={}, ignore it.",
                            flowEntry.id().value(), flowEntryDB.state(), flowEntry.errType(), flowEntry.errCode());
                    event = new FlowRuleEvent(RULE_ADDED , flowEntryDB);
                    flowRuleCacheService.updateFlowEntryState(flowEntry.deviceId(),flowEntry.table(), flowEntry.id(), FlowEntry.FlowEntryState.ADDED);
                } else {
                    LOGGER.debug("handle FLOW_FAILED message, update flow entry state in DB, deviceId={}, flowId={}, table={}, state={}, errType={}, errCode={}",
                            flowEntry.deviceId(), flowEntry.id(), flowEntry.table(), flowEntry.state().name(), flowEntry.errType(), flowEntry.errCode());
                    flowRuleCacheService.updateFlowEntryStateWithError(flowEntry.deviceId(), flowEntry.table(), flowEntry.id(), flowEntry.state(),
                            flowEntry.errType(), flowEntry.errCode());
                    flowEntryDB = new DefaultFlowEntry(flowEntryDB, flowEntry.errType(), flowEntry.errCode());
                    event = new FlowRuleEvent(RULE_FAILED , flowEntryDB);
                }
            }

            LOGGER.debug("post flow rule add failed event");
            post(event);
        }

        @Override
        public void flowRemoved(FlowEntry flowEntry) {
            checkNotNull(flowEntry, FLOW_RULE_NULL);
            checkValidity();
            FlowRuleEvent event;
            flowTableIndexService.handleFlowRuleRemoved(flowEntry);
            lastSeen.remove(flowEntry);
            firstSeen.remove(flowEntry);
            FlowEntry cacheEntry = flowRuleCacheService.getFlowEntry(flowEntry);
            if (Objects.isNull(cacheEntry)) {
                event = new FlowRuleEvent(RULE_REMOVED, flowEntry);
                post(event);
                LOGGER.debug("Rule already evicted from store: {}", flowEntry);
                return;
            }
            // 只要不是PENDING_ADD ,全部删除;是PENDING_ADD则不处理
            if (cacheEntry.state() != FlowEntry.FlowEntryState.PENDING_ADD) {
                if (cacheEntry.state() == FlowEntry.FlowEntryState.ADDED) {
                    LOGGER.warn("receive FLOW_REMOVED message, but cache entry state is ADDED, remove it angway." +
                            "flowId={}, tableId={},deviceId={}", cacheEntry.id(), cacheEntry.table(),cacheEntry.deviceId());
                }
                flowRuleCacheService.removeFlowRule(cacheEntry);
                DefaultFlowEntry entry = (DefaultFlowEntry) cacheEntry;
                entry.setState(FlowEntry.FlowEntryState.REMOVED);
                event = new FlowRuleEvent(RULE_REMOVED, entry);
            }else{
                event = new FlowRuleEvent(RULE_REMOVED, (DefaultFlowEntry) cacheEntry);
            }
            post(event);
        }
    }


    // 监听设备事件
    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
            DeviceId deviceId = event.subject().id();
            /**
            switch (event.type()) {
                case DEVICE_ADDED:
                    flowRuleCacheService.purgeFlowRule(deviceId);
                    break;
                case DEVICE_REMOVED:
                case DEVICE_AVAILABILITY_CHANGED:
                    executeService.schedule(() -> {
                        dealDeviceRemoveOrAvaliableChangeEvent(deviceId);
                    });
                    break;
                default:
                    break;
            }
             */
        }

        /**
         * 处理设备移除或者可用状态变化的事件
         *
         * @param deviceId  设备ID
         */
        private void dealDeviceRemoveOrAvaliableChangeEvent(DeviceId deviceId) {
            if (!deviceService.isAvailable(deviceId)) {
                BasicDeviceConfig cfg = netCfgService.getConfig(deviceId, BasicDeviceConfig.class);
                //if purgeOnDisconnection is set for the device or it's a global configuration
                // lets remove the flows. Priority is given to the per device flag
                boolean purge = cfg != null && cfg.isPurgeOnDisconnectionConfigured() ?
                        cfg.purgeOnDisconnection() : purgeOnDisconnection;
                if (purge) {
                    LOGGER.info("PurgeOnDisconnection is requested for device {},removing flows", deviceId);
                    flowRuleCacheService.purgeFlowRule(deviceId);
                    flowTableIndexService.purgeDeviceTableIndex(deviceId);
                }
            }else{
                flowRuleCacheService.purgeFlowRule(deviceId);
                flowTableIndexService.purgeDeviceTableIndex(deviceId);
            }
        }
    }
}
