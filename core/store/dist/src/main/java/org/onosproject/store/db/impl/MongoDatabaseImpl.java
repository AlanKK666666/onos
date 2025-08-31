package org.onosproject.store.db.impl;

import com.google.common.base.Preconditions;
import com.google.common.collect.Maps;
import com.mongodb.MongoInterruptedException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.bulk.BulkWriteResult;
import com.mongodb.client.ChangeStreamIterable;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.ChangeStreamPreAndPostImagesOptions;
import com.mongodb.client.model.CreateCollectionOptions;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.client.model.WriteModel;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import com.mongodb.client.model.changestream.FullDocument;
import com.mongodb.client.model.changestream.FullDocumentBeforeChange;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.InsertOneResult;
import com.mongodb.client.result.UpdateResult;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.onosproject.db.IDatabase;
import org.onosproject.store.mongo.impl.MongodbManager;
import org.onosproject.store.mongo.primitives.impl.MongodbConstants;
import org.onosproject.store.service.mongo.DocumentEvent;
import org.onosproject.store.service.mongo.DocumentEventListener;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static com.mongodb.client.model.Filters.eq;

/**
 * MongoDatabaseImpl
 *
 * @author puhaiyang
 */
@Component(immediate = true, service = IDatabase.class)
public class MongoDatabaseImpl implements IDatabase {
    private final Logger log = LoggerFactory.getLogger(MongoDatabaseImpl.class);
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private MongodbManager mongodbManager;

    private MongoDatabase mongoDatabase;

    private final Map<String, Map<DocumentEventListener, Executor>> collectionListenerMap = Maps.newConcurrentMap();
    private ExecutorService eventListenerExecutorService;
    private ExecutorService mongoWatchExecutorService;
    private FutureTask<Void> mongodbRecordWatchTask;
    /**
     * 等待watch成功的信号量
     */
    private final Semaphore semaphore = new Semaphore(0);

    @Activate
    public void activate() {
        eventListenerExecutorService = Executors.newSingleThreadExecutor();
        mongoWatchExecutorService = Executors.newSingleThreadExecutor();
        mongoDatabase = mongodbManager.getMongoDatabase();
        //watch task
        restartMongodbRecordWatch();
        log.info("Started");
    }

    private FutureTask<Void> newMongodbRecordWatchTask() {
        return new FutureTask<>(() -> {
            mongodbRecordWatch();
            return null;
        });
    }

    /**
     * <a href="https://www.mongodb.com/docs/drivers/java/sync/v4.8/usage-examples/watch/">...</a>
     */
    private void mongodbRecordWatch() {
        log.info("mongodbRecordWatch start");
        if (collectionListenerMap.isEmpty()) {
            log.info("[mongodbRecordWatch] collectionListenerMap is empty.do nothing");
            releaseSemaphore();
            return;
        }
        if (log.isInfoEnabled()) {
            collectionListenerMap.forEach((k, v) -> {
                log.info("--> listener key:{}", k);
                v.forEach((k1, v1) -> log.info("------> listener info.k:{} l:{}", k, k1.getClass().getName()));
            });
        }
        ChangeStreamIterable<Document> changeStream;
        try {
            List<Bson> pipeline = List.of(
                    Aggregates.match(Filters.in("ns.coll", collectionListenerMap.keySet())),
                    Aggregates.match(Filters.in("operationType", Arrays.asList("insert", "update", "replace", "delete")))
            );
            changeStream = mongoDatabase.watch(pipeline)
                    .fullDocument(FullDocument.UPDATE_LOOKUP)
                    .fullDocumentBeforeChange(FullDocumentBeforeChange.WHEN_AVAILABLE);
        } catch (Exception e) {
            log.error("[mongodbRecordWatch] fail.err:", e);
            throw e;
        } finally {
            releaseSemaphore();
        }
        changeStreamWatchStart(changeStream);
    }

    private void changeStreamWatchStart(ChangeStreamIterable<Document> changeStream) {
        try {
            changeStream.forEach(event -> {
                log.debug("[mongodbRecordWatch] event:{}", event.toString());
                String collectionName = Objects.requireNonNull(event.getNamespace()).getCollectionName();
                Map<DocumentEventListener, Executor> eventListenerExecutorMap = collectionListenerMap.get(collectionName);
                if (MapUtils.isNotEmpty(eventListenerExecutorMap)) {
                    //event type
                    DocumentEvent.Type eventType = eventTypeConvert(event);
                    if (Objects.nonNull(eventType)) {
                        DocumentEvent docEvent = new DocumentEvent(eventType, collectionName, event.getFullDocument(), event.getFullDocumentBeforeChange());
                        //进行通知
                        eventListenerExecutorMap.forEach((k, v) -> v.execute(() -> k.event(docEvent)));
                    }
                }
            });
        } catch (MongoTimeoutException e) {
            log.warn("watch error cause mongo timeout,retry watch.e:", e);
            // using recursive call watch stream again
            changeStreamWatchStart(changeStream);
        } catch (MongoInterruptedException e) {
            log.warn("watch error cause mongo interrupted.err:", e);
        } catch (Exception e) {
            log.error("watch err.e:", e);
        }
    }

    private void releaseSemaphore() {
        //release latch
        log.info("semaphore prepare release");
        semaphore.release();
        log.info("semaphore released");
    }

    private DocumentEvent.Type eventTypeConvert(ChangeStreamDocument<Document> event) {
        DocumentEvent.Type eventType = null;
        switch (event.getOperationType()) {
            case INSERT:
                eventType = DocumentEvent.Type.INSERT;
                break;
            case UPDATE:
            case REPLACE:
                eventType = DocumentEvent.Type.UPDATE;
                break;
            case DELETE:
                eventType = DocumentEvent.Type.REMOVE;
                break;
            default:
                log.error("unknown type:{}", event.getOperationTypeString());
                break;
        }
        return eventType;
    }

    @Deactivate
    public void deactivate() {
        log.info("deactivate");
        eventListenerExecutorService.shutdown();
        mongoWatchExecutorService.shutdown();
        log.info("Stopped");
    }

    @Override
    public boolean insert(String collection, Map<String, Object> document) {
        Preconditions.checkNotNull(document);

        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(collection);
        Document mongoDocument = new Document(document);
        appendInitField(mongoDocument);
        InsertOneResult insertOneResult = mongoCollection.insertOne(mongoDocument);
        return insertOneResult.wasAcknowledged();
    }

    private void appendInitField(Document mongoDocument) {
        mongoDocument.put(MongodbConstants.CRT_TIME_FILED_NAME, new Date());
    }

    @Override
    public long delete(String collection, Map<String, Object> filter) {
        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(collection);
        Bson mongoFilter = newEqFilter(filter);
        DeleteResult deleteResult = mongoCollection.deleteMany(mongoFilter);
        return deleteResult.getDeletedCount();
    }

    private Document newDocument(Map<String, Object> map) {
        Document document = new Document(map);
        appendInitField(document);
        return document;
    }

    private Bson newEqFilter(Map<String, Object> map) {
        if (Objects.isNull(map)) {
            map = Maps.newHashMap();
        }
        List<Bson> filters = new ArrayList<>();
        //filter not be null
        map.forEach((k, v) -> filters.add(eq(k, v)));
        return Updates.combine(filters);
    }

    @Override
    public long update(String collection, Map<String, Object> filter, Map<String, Object> update) {
        Preconditions.checkNotNull(update);

        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(collection);
        //filter
        Bson mongoFilter = newEqFilter(filter);
        //new update
        List<Bson> mongoUpdates = new ArrayList<>();
        update.forEach((k, v) -> mongoUpdates.add(Updates.set(k, v)));
        //common update filed
        UpdateResult updateResult = mongoCollection.updateMany(mongoFilter, commonUpdateField(mongoUpdates));
        return updateResult.getModifiedCount();
    }

    @Override
    public long update(String collection, Bson filters, Bson update, UpdateOptions updateOptions) {
        Preconditions.checkNotNull(update);
        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(collection);
        UpdateResult updateResult = mongoCollection.updateMany(filters, update,
                Objects.isNull(updateOptions) ? new UpdateOptions() : updateOptions);
        return updateResult.getModifiedCount();
    }

    private static Bson commonUpdateField(List<Bson> mongoUpdates) {
        return Updates.combine(Updates.combine(mongoUpdates),
                Updates.currentDate(MongodbConstants.UPT_TIME_FIELD_NAME));
    }

    @Override
    public List<Map<String, Object>> query(String collection, Map<String, Object> filter, String... fieldNames) {
        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(collection);
        Bson mongoFilter = newEqFilter(filter);
        FindIterable<Document> findIterable = mongoCollection.find(mongoFilter);
        //判断是否需要返回指定字段
        Optional.ofNullable(fieldNames)
                .ifPresent(filedList -> findIterable.projection(Projections.fields(
                        Projections.include(fieldNames),
                        Projections.excludeId())));
        List<Document> documents = findIterable.into(new ArrayList<>());
        return new ArrayList<>(documents);
    }

    @Override
    public long batchInsert(String collection, List<Map<String, Object>> documents) {
        Preconditions.checkNotNull(documents);

        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(collection);
        //stream
        List<Document> mongoDocuments = documents
                .stream()
                .map(this::newDocument)
                .collect(Collectors.toList());
        //insert
        return mongoCollection.insertMany(mongoDocuments)
                .getInsertedIds().size();
    }

    @Override
    public long batchDelete(String collection, List<Map<String, Object>> filters) {
        Preconditions.checkNotNull(filters);
        //stream
        List<Document> mongoFilters = filters
                .stream()
                .map(Document::new)
                .collect(Collectors.toList());
        AtomicLong batchDeleteCount = new AtomicLong();
        //do delete
        mongoFilters.forEach(mongoFilter -> batchDeleteCount.addAndGet(delete(collection, mongoFilter)));
        return batchDeleteCount.intValue();
    }

    @Override
    public long batchDeleteByOrCondition(String collection, Map<String, List<Object>> orConditions) {
        Preconditions.checkNotNull(orConditions);
        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(collection);
        //or list
        List<Bson> orConditionList = new ArrayList<>();
        orConditions.forEach((k, v) -> orConditionList.add(Filters.in(k, v)));
        //do delete
        DeleteResult deleteResult = mongoCollection.deleteMany(Filters.or(orConditionList));
        return deleteResult.getDeletedCount();
    }

    @Override
    public BulkWriteResult bulkWrite(String collection, List<? extends WriteModel<Document>> writeModels) {
        if (CollectionUtils.isEmpty(writeModels)) {
            return BulkWriteResult.acknowledged(0, 0, 0, 0,
                    Collections.emptyList(), Collections.emptyList());
        }
        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(collection);
        return mongoCollection.bulkWrite(writeModels);
    }

    @Override
    public void addListener(String collection, DocumentEventListener listener, Executor executor) {
        //确保监听的collection已经开启了changeStreamPreAndPostImages
        createOrModCollection(collection, true);

        int beforeCollectionSize = collectionListenerMap.size();
        Map<DocumentEventListener, Executor> listenerExecutorMap = collectionListenerMap.get(collection);
        if (MapUtils.isEmpty(listenerExecutorMap)) {
            listenerExecutorMap = Maps.newConcurrentMap();
            collectionListenerMap.put(collection, listenerExecutorMap);
        }
        listenerExecutorMap.put(listener, executor);
        int currentCollectionSize = collectionListenerMap.size();
        //改变watch方法进行同步改变
        if (beforeCollectionSize != currentCollectionSize) {
            restartMongodbRecordWatch();
        }
    }

    private void restartMongodbRecordWatch() {
        log.info("[restartMongodbRecordWatch] pre restart");
        synchronized (MongoDatabaseImpl.class) {
            log.info("[restartMongodbRecordWatch] restart");
            //把以前的task先取消
            if (mongodbRecordWatchTask != null) {
                mongodbRecordWatchTask.cancel(true);
            }
            //TODO mongodb是否有运行时修改watch对象的方法，目前这种可能造成watch重新开启过程中消息丢失
            //task进行替换后再提交
            mongodbRecordWatchTask = newMongodbRecordWatchTask();
            mongoWatchExecutorService.submit(mongodbRecordWatchTask);
            try {
                // await watch success
                log.info("await watch success");
                boolean acquire = semaphore.tryAcquire(60, TimeUnit.SECONDS);
                log.info("await watch result={}", acquire);
            } catch (InterruptedException e) {
                log.error("await watch failed,e=", e);
            }
        }
    }

    @Override
    public void removeListener(String collection, DocumentEventListener listener) {
        int beforeCollectionSize = collectionListenerMap.size();
        Map<DocumentEventListener, Executor> listenerExecutorMap = collectionListenerMap.get(collection);
        if (MapUtils.isNotEmpty(listenerExecutorMap)) {
            listenerExecutorMap.remove(listener);
        }
        if (MapUtils.isEmpty(listenerExecutorMap)) {
            collectionListenerMap.remove(collection);
        }
        int currentCollectionSize = collectionListenerMap.size();
        //改变watch方法进行同步改变
        if (beforeCollectionSize != currentCollectionSize) {
            restartMongodbRecordWatch();
        }
    }

    @Override
    public void createOrModCollection(String collection, boolean changeStreamPreAndPostImages) {
        synchronized (MongoDatabaseImpl.class) {
            ArrayList<Document> existsDocuments = mongoDatabase.listCollections().into(new ArrayList<>());
            Optional<Document> existsCollInfoOpl = existsDocuments.stream().filter(doc -> StringUtils.equals(collection, doc.getString("name"))).findFirst();
            existsCollInfoOpl.ifPresent(collInfo -> {
                Document changeStreamPreAndPostImagesEnable = collInfo.get("options", Document.class).get("changeStreamPreAndPostImages", Document.class);
                if (changeStreamPreAndPostImagesEnable != null && changeStreamPreAndPostImagesEnable.getBoolean("enabled") == changeStreamPreAndPostImages) {
                    log.info("collection :{} changeStreamPreAndPostImages already is :{}.do nothing.", collection, changeStreamPreAndPostImages);
                } else {
                    modCollection(collection, changeStreamPreAndPostImages);
                }
            });
            if (existsCollInfoOpl.isEmpty()) {
                crtCollection(collection, changeStreamPreAndPostImages);
            }
        }
    }

    @Override
    public void createIndex(String collection, List<String> fieldNames) {
        createIndex(collection, fieldNames, false);
    }

    @Override
    public void createIndex(String collection, List<String> fieldNames, boolean unique) {
        synchronized (MongoDatabaseImpl.class) {
            createIndex(mongoDatabase.getCollection(collection), fieldNames, unique);
        }
    }

    private void createIndex(MongoCollection<Document> collection, List<String> fieldNames, boolean unique) {
        try {
            String resultCreateIndex = collection.createIndex(Indexes.ascending(fieldNames), new IndexOptions().unique(unique));
            log.info("coll name: {} index created: {}", collection.getNamespace().getCollectionName(), resultCreateIndex);
        } catch (Exception e) {
            log.error("[createIndex] e:", e);
        }
    }

    private void crtCollection(String collection, boolean changeStreamPreAndPostImages) {
        log.info("create coll.name:{}", collection);
        CreateCollectionOptions collectionOptions = new CreateCollectionOptions();
        //allow watch
        collectionOptions.changeStreamPreAndPostImagesOptions(new ChangeStreamPreAndPostImagesOptions(changeStreamPreAndPostImages));
        //do create coll
        mongoDatabase.createCollection(collection, collectionOptions);
        log.info("create coll.name:{} changeStreamPreAndPostImages:{}", collection, changeStreamPreAndPostImages);
    }

    /**
     * see <a href="https://www.mongodb.com/docs/manual/reference/command/collMod/#mongodb-dbcommand-dbcmd.collMod">collMod</a>
     */
    private void modCollection(String collection, boolean changeStreamPreAndPostImages) {
        log.info("[modCollection] collection:{} changeStreamPreAndPostImages:{}", collection, changeStreamPreAndPostImages);
        Document mod = new Document();
        mod.put("collMod", collection);
        mod.put("changeStreamPreAndPostImages", new Document("enabled", changeStreamPreAndPostImages));
        mongoDatabase.runCommand(mod);
    }
}
