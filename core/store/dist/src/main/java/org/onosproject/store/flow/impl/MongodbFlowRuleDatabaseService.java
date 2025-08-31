package org.onosproject.store.flow.impl;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.DeleteOneModel;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.Updates;
import com.mongodb.client.model.WriteModel;
import org.apache.commons.lang3.math.NumberUtils;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.Binary;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleDatabaseService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.pi.model.PiTableId;
import org.onosproject.store.mongo.impl.MongodbManager;
import org.onosproject.store.mongo.primitives.impl.MongodbConstants;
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

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Dictionary;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static com.google.common.base.Strings.isNullOrEmpty;
import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static org.onlab.util.Tools.get;
import static org.onlab.util.Tools.groupedThreads;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_ASYNC_ENABLE;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_ASYNC_ENABLE_DEFAULT;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_BULK_SUBMIT_PERIOD;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_BULK_SUBMIT_PERIOD_DEFAULT;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_BULK_SUBMIT_SIZE;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_BULK_SUBMIT_SIZE_DEFAULT;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_CACHE_ENABLE;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_CACHE_ENABLE_DEFAULT;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_CACHE_EXPIRE_SECONDS;
import static org.onosproject.store.OsgiPropertyConstants.MONGODB_CACHE_EXPIRE_SECONDS_DEFAULT;
import static org.slf4j.LoggerFactory.getLogger;

/**
 * MongodbFlowRuleDatabaseService
 *
 * @author puhaiyang
 */
@Component(
        immediate = true,
        property = {MONGODB_CACHE_ENABLE + ":Boolean=" + MONGODB_CACHE_ENABLE_DEFAULT,
                MONGODB_CACHE_EXPIRE_SECONDS + ":Integer=" + MONGODB_CACHE_EXPIRE_SECONDS_DEFAULT,
                MONGODB_BULK_SUBMIT_SIZE + ":Integer=" + MONGODB_BULK_SUBMIT_SIZE_DEFAULT,
                MONGODB_BULK_SUBMIT_PERIOD + ":Integer=" + MONGODB_BULK_SUBMIT_PERIOD_DEFAULT,
                MONGODB_ASYNC_ENABLE + ":Boolean=" + MONGODB_ASYNC_ENABLE_DEFAULT,
        },
        service = FlowRuleDatabaseService.class,
        enabled = true
)
public class MongodbFlowRuleDatabaseService implements FlowRuleDatabaseService {
    private final Logger log = getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MongodbManager mongodbManager;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService configService;

    private MongoDatabase mongoDatabase;
    private ExecutorService executor = Executors.newFixedThreadPool(
            max(min(Runtime.getRuntime().availableProcessors(), 8), 2),
            groupedThreads("onos/store/flow-rule/mongodb", "build-%d", log));
    private ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(
            groupedThreads("onos/store/flow-rule/mongodb", "scheduler", log));
    private final String DEVICE_FLOW_RULE_COLL_PREFIX = "flow-rule-";
    private final Map<String, MongoCollection<Document>> deviceFlowRuleCollectionMap = Maps.newConcurrentMap();
    private final String OBJECT_ID = "_id";
    private final String FIELD_ID_NAME = "flowId";
    private final String TABLE_ID_NAME = "tableId";
    private volatile Serializer serializer = Serializer.using(KryoNamespaces.API);
    private LoadingCache<FlowRuleCacheKey, FlowEntry> flowRuleCache;
    private boolean mongodbCacheEnable = MONGODB_CACHE_ENABLE_DEFAULT;
    private Integer mongodbCacheExpireSeconds = MONGODB_CACHE_EXPIRE_SECONDS_DEFAULT;
    private boolean mongodbAsyncEnable = MONGODB_ASYNC_ENABLE_DEFAULT;
    private Integer mongodbBulkSubmitSize = MONGODB_BULK_SUBMIT_SIZE_DEFAULT;
    private Integer mongodbBulkSubmitPeriod = MONGODB_BULK_SUBMIT_PERIOD_DEFAULT;
    private final Map<MongoCollection<Document>, LinkedList<WriteModel<Document>>> collectionModelListMap = Maps.newConcurrentMap();
    private ScheduledFuture<?> scheduledFuture;
    private volatile Function<Object, byte[]>  encodeFunction = serializer::encode;
    private volatile Function<byte[], Object> decodeFunction = serializer::decode;
    private final CountDownLatch serializerRegistered = new CountDownLatch(1);
    /**
     * 集合写操作的锁集合
     */
    private final Map<MongoCollection<Document>, Lock> collectionLockMutex = Maps.newConcurrentMap();

    @Activate
    public void activate(ComponentContext context) {
        configService.registerProperties(getClass());
        mongoDatabase = mongodbManager.getMongoDatabase();
        logConfig("Started");
        modified(context);
        log.info("activate");
        log.info("decodeFunction={}", decodeFunction);
    }

    @SuppressWarnings("rawtypes")
    @Modified
    public void modified(ComponentContext context) {
        if (context == null) {
            logConfig("Default config");
            return;
        }
        Dictionary properties = context.getProperties();
        try {
            String s = get(properties, "mongodbCacheEnable");
            mongodbCacheEnable = isNullOrEmpty(s) ? mongodbCacheEnable : Boolean.parseBoolean(s.trim());
            s = get(properties, "mongodbCacheExpireSeconds");
            mongodbCacheExpireSeconds = isNullOrEmpty(s) ? mongodbCacheExpireSeconds : Integer.parseInt(s.trim());
            s = get(properties, "mongodbAsyncEnable");
            mongodbAsyncEnable = isNullOrEmpty(s) ? mongodbAsyncEnable : Boolean.parseBoolean(s.trim());
            s = get(properties, "mongodbBulkSubmitSize");
            mongodbBulkSubmitSize = isNullOrEmpty(s) ? mongodbBulkSubmitSize : Integer.parseInt(s.trim());
            s = get(properties, "mongodbBulkSubmitPeriod");
            mongodbBulkSubmitPeriod = isNullOrEmpty(s) ? mongodbBulkSubmitPeriod : Integer.parseInt(s.trim());
        } catch (Exception e) {
            mongodbCacheEnable = MONGODB_CACHE_ENABLE_DEFAULT;
            mongodbCacheExpireSeconds = MONGODB_CACHE_EXPIRE_SECONDS_DEFAULT;
            mongodbAsyncEnable = MONGODB_ASYNC_ENABLE_DEFAULT;
            mongodbBulkSubmitSize = MONGODB_BULK_SUBMIT_SIZE_DEFAULT;
            mongodbBulkSubmitPeriod = MONGODB_BULK_SUBMIT_PERIOD_DEFAULT;
        }
        initCache();
        setSchedulerPeriod(mongodbBulkSubmitPeriod);
        logConfig("Reconfigured");
    }

    synchronized void setSchedulerPeriod(Integer bulkSubmitPeriod) {
        log.info("setSchedulerPeriod.bulkSubmitPeriod:{}", bulkSubmitPeriod);
        ScheduledFuture<?> scheduledFuture = this.scheduledFuture;
        if (scheduledFuture != null) {
            scheduledFuture.cancel(false);
        }
        this.scheduledFuture = scheduler.scheduleAtFixedRate(
                () -> executor.execute(this::asyncRunBulkWrite),
                bulkSubmitPeriod,
                bulkSubmitPeriod,
                TimeUnit.SECONDS);
    }

    private void asyncRunBulkWrite() {
        if (collectionModelListMap.isEmpty()) {
            return;
        }
        collectionModelListMap.forEach(this::asyncRunBulkWrite);
    }


    private void initCache() {
        if (mongodbCacheEnable) {
            log.info("initCache");
            flowRuleCache = Caffeine.newBuilder()
                    .maximumSize(100_0000)
                    .expireAfterWrite(Duration.ofSeconds(mongodbCacheExpireSeconds))
                    .build(key -> getFlowEntryFromDb(key.getDeviceId(), key.getTableId(), key.getFlowId()));
        }
    }


    private void logConfig(String prefix) {
        log.info("{} with  mongodbCacheEnable = {} mongodbCacheExpireSeconds = {} mongodbAsyncEnable = {} mongodbBulkSubmitSize ={} mongodbBulkSubmitPeriod = {}",
                prefix, mongodbCacheEnable, mongodbCacheExpireSeconds, mongodbAsyncEnable, mongodbBulkSubmitSize, mongodbBulkSubmitPeriod);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        executor.shutdown();
        scheduler.shutdown();
        executor = null;
        scheduler = null;
        log.info("deactivate");
    }

    private String getDeviceIdStr(FlowEntry rule) {
        return rule.deviceId().uri().toString();
    }

    private MongoCollection<Document> getCollection(FlowEntry rule) {
        String deviceIdStr = getDeviceIdStr(rule);
        return getDocumentMongoCollection(deviceIdStr);
    }

    /**
     * getDocumentMongoCollection
     *
     * @param deviceIdStr deviceIdStr
     * @return MongoCollection<Document>
     */
    private MongoCollection<Document> getDocumentMongoCollection(String deviceIdStr) {
        //get coll from cache
        MongoCollection<Document> collection = deviceFlowRuleCollectionMap.get(deviceIdStr);
        if (collection == null) {
            String collName = DEVICE_FLOW_RULE_COLL_PREFIX + deviceIdStr;
            //init collection
            collection = createOrGetColl(mongoDatabase, collName);
            //cache collection
            deviceFlowRuleCollectionMap.put(deviceIdStr, collection);
        }
        return collection;
    }

    private MongoCollection<Document> getCollectionByDeviceId(DeviceId deviceId) {
        String deviceIdStr = deviceId.toString();
        //get coll from cache
        return getDocumentMongoCollection(deviceIdStr);
    }

    private MongoCollection<Document> createOrGetColl(MongoDatabase mongoDatabase, String collName) {
        synchronized (MongodbFlowRuleDatabaseService.class) {
            List<String> collNameList = new ArrayList<>();
            mongoDatabase.listCollectionNames().forEach(collNameList::add);
            if (!collNameList.contains(collName)) {
                log.info("create flow-rule coll.name:{}", collName);
                //do create coll
                mongoDatabase.createCollection(collName);
            }
            return mongoDatabase.getCollection(collName);
        }
    }

    @Override
    public void addFlowEntry(FlowEntry rule) {
        MongoCollection<Document> collection = getCollection(rule);
        waitSerializerRegistered();
        Document document = flowEntry2doc(rule);
        appendInitField(document);
        ReplaceOptions replaceOptions = new ReplaceOptions().upsert(true);
        ReplaceOneModel<Document> replaceOneModel = new ReplaceOneModel<>(filterByTableIdAndFlowId(rule.id(),
                rule.table()), document, replaceOptions);
        if (mongodbCacheEnable) {
            //写入缓存
            flowRuleCache.put(newCacheKey(rule.deviceId(), rule.table(), rule.id()), rule);
            //同步提交到task中
            synSubmitTask(collection, () -> {
                return null;
            }, replaceOneModel);
        } else {
            //无需异步，直接同步一条一条写
            collection.bulkWrite(Lists.newArrayList(replaceOneModel));
        }
    }

    /**
     * 异步执行批量写
     *
     * @param collection     collection
     * @param writeModelList writeModelList
     */
    private void asyncRunBulkWrite(MongoCollection<Document> collection, LinkedList<WriteModel<Document>> writeModelList) {
        executor.submit(() -> {
            List<WriteModel<Document>> batchList;
            synchronized (writeModelList) {
                if (writeModelList.isEmpty()) {
                    return;
                }
                int batchSize = Math.min(mongodbBulkSubmitSize, writeModelList.size());
                batchList = new ArrayList<>(batchSize);
                for (int i = 0; i < batchSize; i++) {
                    //将删除的值放到list中批量操作
                    batchList.add(writeModelList.removeFirst());
                }
            }
            try {
                //写的操作比较耗时，放在锁的外面
                collection.bulkWrite(batchList);
            } catch (Exception e) {
                e.printStackTrace();
                log.error("runBulkWrite err.batchList:{} err:", Arrays.toString(writeModelList.toArray()), e);
            }
        });
    }

    private void appendInitField(Document mongoDocument) {
        mongoDocument.put(MongodbConstants.CRT_TIME_FILED_NAME, new Date());
    }

    private static Bson commonUpdateField(List<Bson> mongoUpdates) {
        return Updates.combine(Updates.combine(mongoUpdates),
                Updates.currentDate(MongodbConstants.UPT_TIME_FIELD_NAME));
    }

    private Document flowEntry2doc(FlowEntry rule) {
        Document document = new Document();
        // 取消指定_id字段，由系统生成
        //document.put(OBJECT_ID, String.format("%s_%s", rule.id(), rule.table()));
        document.put(FIELD_ID_NAME, rule.id().value());
        document.put("state", rule.state().toString());
        document.put("type", rule.type());
        document.put("priority", rule.priority());
        document.put("tableId", rule.table().toString());
        document.put("appId", rule.appId());
        try {
            document.put("selector", new Binary(encodeFunction.apply(rule.selector())));
            document.put("treatment", new Binary(encodeFunction.apply(rule.treatment())));
            document.put("selector_str", rule.selector().toString());
            document.put("treatment_str", rule.treatment().toString());
        } catch (Exception e) {
            e.printStackTrace();
            log.error("[treatment write err] ruleId:{} msg:{} rule:{} err:", rule.id(), e.getMessage(), rule, e);
        }
        return document;
    }


    private FlowEntry doc2flowEntry(DeviceId deviceId, Document document) {
        if (Objects.isNull(deviceId) || Objects.isNull(document)) {
            return null;
        }
        try {
            Long flowRuleId = document.getLong(FIELD_ID_NAME);
            Integer priority = document.getInteger("priority");
            String stateStr = document.getString("state");
            String tableIdStr = document.getString("tableId");
            Integer appId = document.getInteger("appId");
            Integer type = document.getInteger("type");
            //selector/treatment
            Binary selectorBin = document.get("selector", Binary.class);
            Binary treatmentBin = document.get("treatment", Binary.class);
            TrafficSelector selector = null;
            TrafficTreatment treatment = null;
            Object selectorObj = decodeFunction.apply(selectorBin.getData());
            if (treatmentBin != null) {
                Object treatmentObj = decodeFunction.apply(treatmentBin.getData());
                if (treatmentObj != null) {
                    treatment = (TrafficTreatment) treatmentObj;
                }
            }
            if (selectorObj != null) {
                selector = (TrafficSelector) selectorObj;
            }
            //tableId
            TableId tableId = NumberUtils.isDigits(tableIdStr) ? IndexTableId.of(Integer.parseInt(tableIdStr)) : PiTableId.of(tableIdStr);
            FlowRule.Builder flowRuleBuilder = DefaultFlowRule.builder();
            flowRuleBuilder.makePermanent();
            flowRuleBuilder.forDevice(deviceId);
            flowRuleBuilder.forTable(tableId);
            flowRuleBuilder.fromApp(new DefaultApplicationId(appId, "from db"));
            flowRuleBuilder.withPriority(priority);
            flowRuleBuilder.withSelector(selector);
            if (Objects.nonNull(treatment)) {
                flowRuleBuilder.withTreatment(treatment);
            }
            FlowEntry.FlowEntryState flowEntryState = FlowEntry.FlowEntryState.valueOf(stateStr);
            return new DefaultFlowEntry(flowRuleBuilder.buildWithFlowId(FlowId.valueOf(flowRuleId), type), flowEntryState);
        } catch (Exception e) {
            log.error("[doc2flowEntry] doc:{} err:", document.toString(), e);
            throw e;
        }
    }

    private Bson filterById(FlowId flowId) {
        return eq(FIELD_ID_NAME, flowId.id());
    }

    private Bson filterByTableIdAndFlowId(FlowId flowId, TableId tableId) {
        return and(eq(FIELD_ID_NAME, flowId.id()), eq(TABLE_ID_NAME, tableId.toString()));
    }

    private Bson filterByAppid(short appId) {
        return eq("appId", appId);
    }

    @Override
    public FlowEntry removeFlowEntry(FlowEntry rule) {
        MongoCollection<Document> collection = getCollection(rule);
        DeleteOneModel<Document> deleteOneModel = new DeleteOneModel<>(filterByTableIdAndFlowId(rule.id(), rule.table()));
        if (mongodbCacheEnable) {
            flowRuleCache.invalidate(newCacheKey(rule));
            synSubmitTask(collection, () -> {
                return null;
            }, deleteOneModel);
        } else {
            collection.bulkWrite(Lists.newArrayList(deleteOneModel));
        }
        return rule;
    }

    private FlowRuleCacheKey newCacheKey(FlowRule rule) {
        return newCacheKey(rule.deviceId(), rule.table(), rule.id());
    }

    private FlowRuleCacheKey newCacheKey(DeviceId deviceId, TableId tableId, FlowId flowId) {
        return new FlowRuleCacheKey(deviceId, tableId, flowId);
    }

    @Override
    public FlowEntry getFlowEntry(DeviceId deviceId, TableId tableId, FlowId flowId) {
        if (mongodbCacheEnable) {
            return flowRuleCache.get(newCacheKey(deviceId, tableId, flowId));
        }
        return getFlowEntryFromDb(deviceId, tableId, flowId);
    }

    /**
     * 根据设备ID，tableID，flowId查找唯一的flowentry
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @param flowId        flowID
     * @return  entry
     */
    private FlowEntry getFlowEntryFromDb(DeviceId deviceId, TableId tableId, FlowId flowId) {
        MongoCollection<Document> collection = getCollectionByDeviceId(deviceId);
        Document document = collection.find(filterByTableIdAndFlowId(flowId, tableId)).first();
        return doc2flowEntry(deviceId, document);
    }

    @Override
    public long updateFlowEntryState(DeviceId deviceId, TableId tableId, FlowId flowId, FlowEntry.FlowEntryState state) {
        return updateFlowEntryStateWithErr(deviceId, tableId, flowId, state, null, null);
    }

    @Override
    public long updateFlowEntryStateWithErr(DeviceId deviceId, TableId tableId, FlowId flowId,
                                            FlowEntry.FlowEntryState state, Integer errType, Integer errCode) {
        MongoCollection<Document> collection = getCollectionByDeviceId(deviceId);
        List<Bson> mongoUpdates = new ArrayList<>();
        mongoUpdates.add(Updates.set("state", state.toString()));
        if (errType != null) {
            mongoUpdates.add(Updates.set("errType", errType));
        }
        if (errCode != null) {
            mongoUpdates.add(Updates.set("errCode", errCode));
        }
        UpdateOneModel<Document> updateOneModel = new UpdateOneModel<>(filterByTableIdAndFlowId(flowId, tableId), commonUpdateField(mongoUpdates));
        if (mongodbCacheEnable) {
            FlowRuleCacheKey cacheKey = newCacheKey(deviceId, tableId, flowId);
            FlowEntry cacheFlowEntry = flowRuleCache.get(cacheKey);
            if (cacheFlowEntry == null) {
                //数据库和缓存中都没有这条流表，不允许更新
                log.debug("updateFlowEntryStateWithErr not exist in DB,ignore.flowId:{}", flowId.id());
                return 0;
            }
            DefaultFlowEntry dbEntry = (DefaultFlowEntry) cacheFlowEntry;
            if(dbEntry.state().equals(state)){
                //数据库和缓存中的状态一致，无需更新
                log.debug("updateFlowEntryStateWithErr state not change,ignore.flowId:{} state:{}", flowId.id(), state);
                return 0;
            }
            //更新state
            ((DefaultFlowEntry) cacheFlowEntry).setState(state);
            //更新缓存
            flowRuleCache.put(cacheKey, cacheFlowEntry);
            synSubmitTask(collection, () -> {
                return null;
            }, updateOneModel);
        } else {
            collection.bulkWrite(Lists.newArrayList(updateOneModel));
        }
        return 1;
    }

    /**
     * 同步提交到task中
     *
     * @param collection collection lock
     * @param writeModel writeModel
     */
    private void synSubmitTask(MongoCollection<Document> collection, Supplier<Void> cacheSupplier, WriteModel<Document> writeModel) {
        //使用ReentrantLock锁，以支持超时与公平锁
        Lock mutex;
        synchronized (collectionLockMutex) {
            mutex = collectionLockMutex.get(collection);
            if (mutex == null) {
                //公平锁
                mutex = new ReentrantLock(true);
                collectionLockMutex.put(collection, mutex);
            }
        }
        mutex.lock();
        try {
            //执行缓存操作
            Void cacheExecutedResult = cacheSupplier.get();
            //add to list
            LinkedList<WriteModel<Document>> writeModelList = collectionModelListMap.computeIfAbsent(collection, k -> new LinkedList<>());
            //添加到集合中
            writeModelList.add(writeModel);
            if (writeModelList.size() >= mongodbBulkSubmitSize) {
                //达到阈值，写提交
                asyncRunBulkWrite(collection, writeModelList);
            }
        } finally {
            mutex.unlock();
        }
    }

    @Override
    public long countByDeviceId(DeviceId deviceId) {
        MongoCollection<Document> collection = getCollectionByDeviceId(deviceId);
        return collection.countDocuments();
    }

    @Override
    public List<FlowEntry> getFlowEntries(DeviceId deviceId) {
        MongoCollection<Document> collection = getCollectionByDeviceId(deviceId);
        ArrayList<Document> documents = collection.find().into(new ArrayList<>());
        List<FlowEntry> flowEntries = new ArrayList<>();
        documents.forEach(document -> flowEntries.add(doc2flowEntry(deviceId, document)));
        return flowEntries;
    }

    @Override
    public Void removeFlowEntryByAppid(DeviceId deviceId, ApplicationId appId) {
        MongoCollection<Document> collection = getCollectionByDeviceId(deviceId);
        collection.deleteMany(Objects.requireNonNull(filterByAppid(appId.id())));
        if (mongodbCacheEnable) {
            flowRuleCache.invalidateAll();
        }
        return null;
    }

    @Override
    public void dropByDeviceId(DeviceId deviceId) {
        MongoCollection<Document> collection = getCollectionByDeviceId(deviceId);
        if (mongodbCacheEnable) {
            flowRuleCache.invalidateAll();
        }
        log.info("dropByDeviceId,deviceId={}", deviceId);
//        collection.drop();
        collection.deleteMany(new Document());
    }


    @Override
    public long countByDeviceidTableid(DeviceId deviceId, TableId tableId) {
        MongoCollection<Document> collection = getCollectionByDeviceId(deviceId);
        return collection.countDocuments(eq("tableId", tableId.toString()));
    }

    @Override
    public void registerEncoder(Function<Object, byte[]> function) {
        log.info("registerEncoder.info:{}", function.toString());
        this.encodeFunction = function;
    }

    @Override
    public void registerDecoder(Function<byte[], Object> function) {
        log.info("registerDecoder.info:{}", function.toString());
        this.decodeFunction = function;
        serializerRegistered.countDown();
    }

    @Override
    public List<FlowEntry> getFlowEntrys() {
        waitSerializerRegistered();
        List<String> collNameList = new ArrayList<>();
        mongoDatabase.listCollectionNames()
                .forEach(collNameList::add);
        List<String> deviceCollNames = collNameList.stream()
                .filter(coll -> coll.startsWith(DEVICE_FLOW_RULE_COLL_PREFIX))
                .collect(Collectors.toList());
        List<FlowEntry> flowEntries = new ArrayList<>();
        for (String deviceColl : deviceCollNames) {
            MongoCollection<Document> flowColl = mongoDatabase.getCollection(deviceColl);
            ArrayList<Document> documents = flowColl.find().into(new ArrayList<>());
            DeviceId deviceId = DeviceId.deviceId(deviceColl.replaceFirst(DEVICE_FLOW_RULE_COLL_PREFIX, ""));
            documents.forEach(document -> flowEntries.add(doc2flowEntry(deviceId, document)));
        }
        return flowEntries;
    }

    /**
     * 判断序列化类是否已经注册过了，如果未注册，则会阻塞。
     * @return  true；false
     */
    private void waitSerializerRegistered() {
        try {
            serializerRegistered.await();
        } catch (InterruptedException  e) {
            log.error(e.getMessage(), e);
        }
    }
}
