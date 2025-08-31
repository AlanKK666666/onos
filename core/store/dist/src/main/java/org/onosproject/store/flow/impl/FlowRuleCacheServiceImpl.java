package org.onosproject.store.flow.impl;

/**
 * <pre>
 *  FlowRule缓存实现，参考{@link org.onosproject.store.flow.impl.MongodbFlowRuleStore}
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/9
 * @since SeaCentralCtl 1.4.0
 **/

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Maps;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.util.KryoNamespace;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.core.IdGenerator;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.CompletedBatchOperation;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleCacheDelegate;
import org.onosproject.net.flow.FlowRuleCacheService;
import org.onosproject.net.flow.FlowRuleDatabaseService;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.StoredFlowEntry;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.TableStatisticsEntry;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEntry;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEvent;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchOperation;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchRequest;
import org.onosproject.store.AbstractStore;
import org.onosproject.store.impl.MastershipBasedTimestamp;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.EventuallyConsistentMap;
import org.onosproject.store.service.EventuallyConsistentMapEvent;
import org.onosproject.store.service.EventuallyConsistentMapListener;
import org.onosproject.store.service.StorageService;
import org.onosproject.store.service.WallClockTimestamp;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

import static org.onlab.util.Tools.groupedThreads;
import static org.onosproject.net.flow.FlowRuleEvent.Type.RULE_REMOVE_REQUESTED;
import static org.onosproject.net.flow.FlowRuleEvent.Type.RULE_UPDATED;

@Component(
        immediate = true,
        service = {
                FlowRuleCacheService.class
        }
)
public class FlowRuleCacheServiceImpl extends AbstractStore<FlowRuleBatchEvent, FlowRuleCacheDelegate>
        implements FlowRuleCacheService {
    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(FlowRuleCacheServiceImpl.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleDatabaseService flowRuleDatabaseService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected StorageService storageService;

    /**
     * flowEntry缓存
     */
    private static Map<DeviceId, Map<FlowRuleCacheKey, FlowEntry>> flowCache = new ConcurrentHashMap<>();

    /**
     * 缓存设备对应的FlowEntry将要在数据库执行的动作，由定时任务取出并根据动作入库
     */
    private static Map<DeviceId, Queue<FlowRuleDbOperation>> flowEntryQueueMap = new ConcurrentHashMap<>();

    /**
     * 设备锁
     */
    private static Map<DeviceId, ReentrantLock> flowDeviceLock = new ConcurrentHashMap<>();
    /**
     * 缓存是否加载完成的标志
     */
    private static CompletableFuture<Boolean> flowCacheLoaded = new CompletableFuture<>();

    protected final KryoNamespace.Builder serializerBuilder = KryoNamespace.newBuilder()
            .register(KryoNamespaces.API)
            .register(BucketId.class)
            .register(MastershipBasedTimestamp.class);

    private final EventuallyConsistentMapListener<DeviceId, List<TableStatisticsEntry>> tableStatsListener =
            new InternalTableStatsListener();

    private final Map<Long, NodeId> pendingResponses = Maps.newConcurrentMap();
    private EventuallyConsistentMap<DeviceId, List<TableStatisticsEntry>> deviceTableStats;
    /**
     * 定时任务线程
     */
    private ScheduledExecutorService scheduler;
    private IdGenerator idGenerator;
    private NodeId local;

    @Activate
    public void activate() {
        local = clusterService.getLocalNode().id();
        idGenerator = coreService.getIdGenerator(FlowRuleService.FLOW_OP_TOPIC);
        scheduler = Executors.newSingleThreadScheduledExecutor(
                groupedThreads("onos/flowservice", "queue-scheduler-%d", LOGGER));

        deviceTableStats = storageService.<DeviceId, List<TableStatisticsEntry>>eventuallyConsistentMapBuilder()
                .withName("onos-flow-table-stats")
                .withSerializer(serializerBuilder)
                .withAntiEntropyPeriod(5, TimeUnit.SECONDS)
                .withTimestampProvider((k, v) -> new WallClockTimestamp())
                .withTombstonesDisabled()
                .build();
        deviceTableStats.addListener(tableStatsListener);
        scheduler.schedule(this::loadDB2Cache, 0, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(this::asyncWriteQueue2Db, 2, 2, TimeUnit.SECONDS);
    }

    @Deactivate
    public void deactivate() {
        scheduler.shutdown();
        scheduler = null;

        deviceTableStats.removeListener(tableStatsListener);
        deviceTableStats.destroy();
    }

    private void loadDB2Cache(){
        List<FlowEntry> entrys = flowRuleDatabaseService.getFlowEntrys();
        LOGGER.info("load flowRule from db, total size={}", entrys.size());
        if (CollectionUtils.isNotEmpty(entrys)) {
            entrys.forEach(this::putFlowEntry2Cache);
        }
        flowCacheLoaded.complete(true);
    }

    private void asyncWriteQueue2Db(){
        if (flowEntryQueueMap.isEmpty()) {
            return;
        }
        flowEntryQueueMap.forEach(this::asyncWriteQueue2Db);
    }

    private void asyncWriteQueue2Db(DeviceId deviceId, Queue<FlowRuleDbOperation> ops) {
        if (Objects.isNull(ops) || ops.isEmpty()) {
            return;
        }
        ReentrantLock lock = flowDeviceLock.computeIfAbsent(deviceId, k -> new ReentrantLock(true));
        try {
            lock.lock();
            int size = Math.min(ops.size(), 100);
            for (int i=0; i<size; i++) {
                FlowRuleDbOperation op = ops.poll();
                if (Objects.isNull(op)) {
                    continue;
                }
                executeDbOperation(deviceId, op);
            }
        } catch (Exception e) {
          LOGGER.error(e.getMessage(), e);
        } finally {
            lock.unlock();
        }
    }

    private void executeDbOperation(DeviceId deviceId, FlowRuleDbOperation operation) {
        FlowEntry entry = operation.getFlowEntry();
        switch (operation.getAction()) {
            case ADD:
                flowRuleDatabaseService.addFlowEntry(entry);
                break;
            case DELETE:
                flowRuleDatabaseService.removeFlowEntry(entry);
                break;
            case DELETE_BY_APPID:
                flowRuleDatabaseService.removeFlowEntryByAppid(deviceId, operation.getAppId());
                break;
            case UPDATE_STATE:
                flowRuleDatabaseService.updateFlowEntryState(deviceId, entry.table(), entry.id(), entry.state());
                break;
            case UPDATE_WITH_ERROR:
                flowRuleDatabaseService.updateFlowEntryStateWithErr(deviceId, entry.table(), entry.id(),
                        entry.state(), entry.errType(), entry.errCode());
                break;
            default:
                LOGGER.error("Unsupport cache to db queue action, action={}", operation.getAction());
        }
    }

    /**
     * 判断数据库是否加载完成，如果数据库的数据未完全加载到内存，获取flowrule的时后会阻塞
     * @return true
     */
    private boolean flowCacheLoaded() {
        try {
            return flowCacheLoaded.get();
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
        return false;
    }

    @Override
    public int getFlowRuleCount() {
        if (flowCache.isEmpty()) {
            return 0;
        }
        int count = 0;
        if (flowCacheLoaded()) {
            for (Map<FlowRuleCacheKey, FlowEntry> map : flowCache.values()) {
                count += map.size();
            }
        }
        return count;
    }

    @Override
    public int getFlowRuleCount(DeviceId deviceId) {
        Map<FlowRuleCacheKey, FlowEntry> deviceEntryMap = null;
        if (flowCacheLoaded()) {
            deviceEntryMap = flowCache.get(deviceId);
        }
        if (Objects.isNull(deviceEntryMap)) {
            return 0;
        }
        return deviceEntryMap.size();
    }

    @Override
    public int getFlowRuleCount(DeviceId deviceId, FlowEntry.FlowEntryState state) {
        Map<FlowRuleCacheKey, FlowEntry> deviceEntryMap = null;
        if (flowCacheLoaded()) {
            deviceEntryMap = flowCache.get(deviceId);
        }
        if (Objects.isNull(deviceEntryMap)) {
            return 0;
        } else {
            return (int) deviceEntryMap.values().stream().filter(entry -> entry.state() == state).count();
        }
    }

    @Override
    public FlowEntry getFlowEntry(FlowRule rule) {
        NodeId master = mastershipService.getMasterFor(rule.deviceId());
        if (master == null && deviceService.isAvailable(rule.deviceId())) {
            LOGGER.debug("Failed to getFlowEntry: No master for {}", rule.deviceId());
            return null;
        }
        if (Objects.equals(local, master) || master == null) {
            Map<FlowRuleCacheKey, FlowEntry> deviceEntries = getDeviceFlowEntry(rule.deviceId());
            if (Objects.nonNull(deviceEntries)) {
                return deviceEntries.get(newCacheKey(rule));
            }
        }
        LOGGER.warn("current node is not master, master={}, local={}", master, local);
        return null;
    }

    private FlowRuleCacheKey newCacheKey(FlowRule rule) {
        return newCacheKey(rule.deviceId(), rule.table(), rule.id());
    }

    private FlowRuleCacheKey newCacheKey(DeviceId deviceId, TableId tableId, FlowId flowId) {
        return new FlowRuleCacheKey(deviceId, tableId, flowId);
    }

    private Map<FlowRuleCacheKey, FlowEntry> getDeviceFlowEntry(DeviceId deviceId) {
        flowCacheLoaded();
        return flowCache.get(deviceId);
    }

    @Override
    public List<FlowEntry> getFlowEntries(DeviceId deviceId) {
        Map<FlowRuleCacheKey, FlowEntry> deviceEntryCache = getDeviceFlowEntry(deviceId);
        if (Objects.isNull(deviceEntryCache)) {
            return ImmutableList.of();
        } else {
            return ImmutableList.copyOf(deviceEntryCache.values());
        }
    }

    @Override
    public void storeBatch(FlowRuleBatchOperation operation) {
        if (operation.getOperations().isEmpty()) {
            notifyDelegate(FlowRuleBatchEvent.completed(
                    new FlowRuleBatchRequest(operation.id(), Collections.emptySet()),
                    new CompletedBatchOperation(true, Collections.emptySet(), operation.deviceId())));
            return;
        }
        DeviceId deviceId = operation.deviceId();
        NodeId master = mastershipService.getMasterFor(deviceId);
        if (master == null) {
            LOGGER.warn("No master for {} ", deviceId);
            Set<FlowRule> allFailures = operation.getOperations()
                    .stream()
                    .map(op -> op.target())
                    .collect(Collectors.toSet());
            notifyDelegate(FlowRuleBatchEvent.completed(
                    new FlowRuleBatchRequest(operation.id(), Collections.emptySet()),
                    new CompletedBatchOperation(false, allFailures, deviceId)));
            return;
        }
        if (Objects.equals(local, master)) {
            storeBatchInternal(operation);
            return;
        }
        LOGGER.warn("current node is not master, master={}, local={}", master, local);
    }

    private void storeBatchInternal(FlowRuleBatchOperation operation) {
        final DeviceId did = operation.deviceId();
        Set<FlowRuleBatchEntry> currentOps = updateStoreInternal(operation);
        if (currentOps.isEmpty()) {
            batchOperationComplete(FlowRuleBatchEvent.completed(
                    new FlowRuleBatchRequest(operation.id(), Collections.emptySet()),
                    new CompletedBatchOperation(true, Collections.emptySet(), did)));
            return;
        }
        notifyDelegate(FlowRuleBatchEvent.requested(new FlowRuleBatchRequest(operation.id(), currentOps),
                operation.deviceId()));
    }

    private Set<FlowRuleBatchEntry> updateStoreInternal(FlowRuleBatchOperation operation) {
        return operation.getOperations().stream().map(op -> {
            switch (op.operator()) {
                case ADD:
                    storeFlowRuleInternal(op.target());
                    return op;
                case MODIFY:
                    LOGGER.error("Unimplement cache batch operation type:{}", op.operator());
                    return op;
                case REMOVE:
                    StoredFlowEntry entry = (StoredFlowEntry) getFlowEntry(op.target());
                    if (Objects.isNull(entry)) {
                        LOGGER.warn("the flowrule to be removed is not in cache, flowId={}", op.target().id());
                        return op;
                    }
                    if (entry.state() != FlowEntry.FlowEntryState.PENDING_REMOVE) {
                        entry.setState(FlowEntry.FlowEntryState.PENDING_REMOVE);
                        putFlowEntry2Cache(entry);
                        updateFlowEntryState(entry.deviceId(), entry.table(), entry.id(), entry.state());
                    }
                    return op;
                default:
                    LOGGER.error("Unsupport cache batch operation type:{}", op.operator());
            }
            return null;
        }).collect(Collectors.toSet());
    }

    private void putFlowEntry2Cache(FlowEntry entry) {
        flowCache.computeIfAbsent(entry.deviceId(), k -> new ConcurrentHashMap<>())
                .put(newCacheKey(entry), entry);
    }

    private FlowEntry removeFlowRuleFromCache(FlowRule rule) {
        Map<FlowRuleCacheKey, FlowEntry> deviceRuleCache = flowCache.get(rule.deviceId());
        if (Objects.nonNull(deviceRuleCache)) {
            return deviceRuleCache.remove(newCacheKey(rule));
        }
        return null;
    }

    private void putOperation2Queue(DeviceId deviceId, FlowRuleDbOperation operation) {
        if (Objects.isNull(operation.getFlowEntry())) {
            LOGGER.warn("queued flow entry is null, deviceId={}, action={}", deviceId, operation.getAction());
            return;
        }
        flowEntryQueueMap.computeIfAbsent(deviceId, key -> new ConcurrentLinkedQueue<>())
                .offer(operation);
    }

    /**
     * 存储FlowRule，先存入缓存中，再异步存入db中
     *
     * @param rule  flowrule
     */
    private void storeFlowRuleInternal(FlowRule rule) {
        StoredFlowEntry entry = new DefaultFlowEntry(rule);   //tips：这句代码会把rule的状态改为PENDING_ADD
        putFlowEntry2Cache(entry);
        // 异步入库
        // storeExecutor.execute(()-> flowRuleDatabaseService.addFlowEntry(entry), entry.deviceId().hashCode());
        putOperation2Queue(rule.deviceId(), new FlowRuleDbOperation(entry, FlowRuleDbOperation.DBAction.ADD));
    }

    /**
     * 移除Flowule，先删除缓存，异步删除DB，返回 RULE_REMOVE_REQUESTED 事件
     *
     * @param rule  flowrule
     * @return  RULE_REMOVE_REQUESTED事件
     */
    private FlowRuleEvent removeFlowRuleInternal(FlowEntry rule) {
        FlowEntry removed = removeFlowRuleFromCache(rule);
//        storeExecutor.execute(()->flowRuleDatabaseService.removeFlowEntry(rule));
        putOperation2Queue(rule.deviceId(), new FlowRuleDbOperation(removed, FlowRuleDbOperation.DBAction.DELETE));
        return Objects.isNull(removed) ? null : new FlowRuleEvent(RULE_REMOVE_REQUESTED, removed);
    }

    @Override
    public void deleteFlowRule(FlowRule flowRule) {
        storeBatch(new FlowRuleBatchOperation(Collections.singletonList(
                new FlowRuleBatchEntry(FlowRuleBatchEntry.FlowRuleOperation.REMOVE, flowRule)),
                flowRule.deviceId(), idGenerator.getNewId()));
    }

    @Override
    public FlowRuleEvent pendingFlowRule(FlowEntry rule) {
        FlowEntry cacheEntry = getFlowEntry(rule);
        if (Objects.isNull(cacheEntry)) {
            storeFlowRuleInternal(rule);
            return null;
        } else {
            StoredFlowEntry storedEntry = (StoredFlowEntry) cacheEntry;
            storedEntry.setState(FlowEntry.FlowEntryState.PENDING_ADD);
            putFlowEntry2Cache(storedEntry);
            updateFlowEntryState(storedEntry.deviceId(), storedEntry.table(), storedEntry.id(),
                    FlowEntry.FlowEntryState.PENDING_ADD);
            return new FlowRuleEvent(RULE_UPDATED, storedEntry);
        }
    }

    @Override
    public Iterable<TableStatisticsEntry> getTableStatistics(DeviceId deviceId) {
        NodeId master = mastershipService.getMasterFor(deviceId);
        if (master == null && deviceService.isAvailable(deviceId)) {
            LOGGER.debug("Failed to getTableStats: No master for {}", deviceId);
            return Collections.emptyList();
        }
        List<TableStatisticsEntry> tableStats = deviceTableStats.get(deviceId);
        if (tableStats == null) {
            return Collections.emptyList();
        }
        return ImmutableList.copyOf(tableStats);
    }

    @Override
    public void updateTableStatistics(DeviceId deviceId, List<TableStatisticsEntry> tableStats) {
        deviceTableStats.put(deviceId, tableStats);
    }

    @Override
    public void batchOperationComplete(FlowRuleBatchEvent event) {
        //FIXME: need a per device pending response
        NodeId nodeId = pendingResponses.remove(event.subject().batchId());
        if (nodeId == null) {
            notifyDelegate(event);
        } else {
            // TODO check unicast return value
            //clusterCommunicator.unicast(event, REMOTE_APPLY_COMPLETED, serializer::encode, nodeId);
            //error log: log.warn("Failed to respond to peer for batch operation result");
        }
    }

    @Override
    public boolean removeFlowRule(FlowEntry flowEntry) {
        final DeviceId deviceId = flowEntry.deviceId();
        NodeId master = mastershipService.getMasterFor(deviceId);
        if (master == null) {
            LOGGER.warn("Failed to removeFlowRule: No master for {}", deviceId);
            // TODO: revisit if this should be null (="no-op") or Exception
            return false;
        }
        if (Objects.equals(local, master)) {
           removeFlowRuleInternal(flowEntry);
           return true;
        }
        LOGGER.warn("removeFlowRule failed, current node is not master. master={}, local={}", master, local);
        return false;
    }

    @Override
    public boolean purgeFlowRule(DeviceId deviceId) {
        // 清除缓存
        flowCache.remove(deviceId);
//        storeExecutor.execute(()->flowRuleDatabaseService.dropByDeviceId(deviceId), deviceId.hashCode());
        // 清除db入库队列的动作
        ReentrantLock lock = flowDeviceLock.computeIfAbsent(deviceId, k -> new ReentrantLock(true));
        try {
            lock.lock();
            flowEntryQueueMap.remove(deviceId);
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        } finally {
            lock.unlock();
        }
        flowDeviceLock.remove(deviceId);
        // 清除设备对应collection中的内容
        flowRuleDatabaseService.dropByDeviceId(deviceId);
        return true;
    }

    @Override
    public boolean purgeFlowRule(DeviceId deviceId, ApplicationId appId) {
        NodeId master = mastershipService.getMasterFor(deviceId);
        if (Objects.equals(local, master)) {
            Map<FlowRuleCacheKey, FlowEntry> deviceFlowCache = flowCache.get(deviceId);
            if (Objects.nonNull(deviceFlowCache) && !deviceFlowCache.isEmpty()) {
                deviceFlowCache.values().removeIf(entry -> entry.appId() == appId.id());
            }
//            storeExecutor.execute(() -> {
//                flowRuleDatabaseService.removeFlowEntryByAppid(deviceId, appId);
//            }, deviceId.hashCode());
            putOperation2Queue(deviceId, new FlowRuleDbOperation(appId, FlowRuleDbOperation.DBAction.DELETE_BY_APPID));
        }
        if (master == null) {
            LOGGER.warn("Failed to purgeFlowRules: No master for {}", deviceId);
            return false;
        }
        LOGGER.trace("current node is not master for {}, master={}",  deviceId, master);
        return false;
    }

    @Override
    public boolean updateFlowEntryState(DeviceId deviceId, TableId tableId, FlowId flowId, FlowEntry.FlowEntryState state) {
        Map<FlowRuleCacheKey, FlowEntry> deviceFlowCache = flowCache.get(deviceId);
        if (Objects.nonNull(deviceFlowCache)) {
            FlowEntry cacheEntry = deviceFlowCache.get(newCacheKey(deviceId, tableId, flowId));
            if (Objects.nonNull(cacheEntry)) {
                DefaultFlowEntry entry = (DefaultFlowEntry)cacheEntry;
                if (entry.state() == state) {
                    LOGGER.debug("cache entry state same with update state, cache state:{}, update state:{}",
                            cacheEntry.state(), state);
                    return true;
                } else {
                    entry.setState(state);
//                    storeExecutor.execute(()->flowRuleDatabaseService.updateFlowEntryState(deviceId, tableId,
//                            flowId, state), deviceId.hashCode());
                    putOperation2Queue(deviceId, new FlowRuleDbOperation(entry, FlowRuleDbOperation.DBAction.UPDATE_STATE));
                }
            }
        }
        return true;
    }

    @Override
    public boolean updateFlowEntryStateWithError(DeviceId deviceId, TableId tableId, FlowId flowId,
                                                 FlowEntry.FlowEntryState state, Integer errType, Integer errCode) {
        Map<FlowRuleCacheKey, FlowEntry> deviceFlowCache = flowCache.get(deviceId);
        if (Objects.nonNull(deviceFlowCache)) {
            FlowEntry cacheEntry = deviceFlowCache.get(newCacheKey(deviceId, tableId, flowId));
            if (Objects.nonNull(cacheEntry)) {
                DefaultFlowEntry entry = new DefaultFlowEntry(cacheEntry,errType, errCode);
                entry.setState(state);
                putFlowEntry2Cache(entry);
//                storeExecutor.execute(() -> flowRuleDatabaseService.updateFlowEntryStateWithErr(deviceId, tableId,
//                        flowId, state,errType, errCode), deviceId.hashCode());
                putOperation2Queue(deviceId, new FlowRuleDbOperation(entry, FlowRuleDbOperation.DBAction.UPDATE_WITH_ERROR));
            }
        }
        return true;
    }

    @Override
    public void addOrUpdateFlowRule(FlowEntry rule) {
        putFlowEntry2Cache(rule);
//        storeExecutor.execute(() -> flowRuleDatabaseService.addFlowEntry(rule), rule.deviceId().hashCode());
        putOperation2Queue(rule.deviceId(), new FlowRuleDbOperation(rule, FlowRuleDbOperation.DBAction.ADD));
    }

    // Inner class
    private class InternalTableStatsListener
            implements EventuallyConsistentMapListener<DeviceId, List<TableStatisticsEntry>> {
        @Override
        public void event(EventuallyConsistentMapEvent<DeviceId,
                List<TableStatisticsEntry>> event) {
            //TODO: Generate an event to listeners (do we need?)
        }
    }
}
