package org.onosproject.store.mongo.primitives.impl;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.google.common.collect.Maps;
import com.mongodb.MongoInterruptedException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.ChangeStreamIterable;
import com.mongodb.client.DistinctIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import com.mongodb.client.gridfs.GridFSDownloadStream;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.ChangeStreamPreAndPostImagesOptions;
import com.mongodb.client.model.CreateCollectionOptions;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import com.mongodb.client.model.changestream.FullDocument;
import com.mongodb.client.model.changestream.FullDocumentBeforeChange;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.InsertOneResult;
import com.mongodb.client.result.UpdateResult;
import org.apache.commons.collections.CollectionUtils;
import org.bson.BsonObjectId;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.Binary;
import org.bson.types.ObjectId;
import org.onosproject.store.primitives.ConsistentMapBackedJavaMap;
import org.onosproject.store.service.ConsistentMap;
import org.onosproject.store.service.MapEvent;
import org.onosproject.store.service.MapEventListener;
import org.onosproject.store.service.Serializer;
import org.onosproject.store.service.Versioned;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static com.mongodb.client.model.Filters.eq;

public class MongodbConsistentMap<K, V> implements ConsistentMap<K, V> {
    private final Logger logger = LoggerFactory.getLogger(MongodbConsistentMap.class);
    private final Serializer serializer;
    private final MongoCollection<Document> collection;
    private final GridFSBucket gridFSBucket;
    private final long version = 1;
    private final Map<MapEventListener<K, V>, Executor> listenerExecutorMap = Maps.newConcurrentMap();
    private final String K_NAME = "k";
    private final String V_NAME = "v";
    private final String USE_GRID_FS_NAME = "useGridFs";
    private final String V_INFO_NAME = "vInfo";
    private final String GRID_FS_FILE_ID_NAME = "gridFsFileId";
    private final boolean visualValue;
    private final String collName;
    private Map<K, V> javaMap;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);

    private final DelayQueue<DeleteFileDelayTask> deleteFileDelayQueue = new DelayQueue<>();

    private static class DeleteFileDelayTask implements Delayed {
        /**
         * 要删除的fileId
         */
        private final ObjectId fileId;
        /**
         * 期望执行的时间
         */
        private final long delayTime;

        public ObjectId getFileId() {
            return fileId;
        }

        public DeleteFileDelayTask(ObjectId fileId) {
            this.fileId = fileId;
            //延迟1分钟
            this.delayTime = System.currentTimeMillis() + 60_000;
        }

        @Override
        public long getDelay(TimeUnit timeUnit) {
            return timeUnit.convert(delayTime - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
        }

        @Override
        public int compareTo(Delayed delayed) {
            return Long.compare(delayTime, ((DeleteFileDelayTask) delayed).delayTime);
        }
    }

    /**
     * @param visualValue 对于largeValue的value不适用
     */
    public MongodbConsistentMap(Serializer serializer, MongoDatabase mongoDatabase, String collName, boolean visualValue) {
        this.serializer = serializer;
        this.collName = collName;
        this.collection = createOrGetColl(mongoDatabase, collName);
        this.createIndexIfNeed(this.collection);
        this.gridFSBucket = GridFSBuckets.create(mongoDatabase);
        this.visualValue = visualValue;
        //watch
        Executors.newSingleThreadExecutor().execute(this::mongodbRecordWatch);
        //delay delete
        Executors.newSingleThreadExecutor().execute(() -> {
            //noinspection InfiniteLoopStatement
            for (; ; ) {
                try {
                    DeleteFileDelayTask take = deleteFileDelayQueue.take();
                    ObjectId fileId = take.getFileId();
                    logger.info("execute delete fileId:{} deleteFileDelayQueue.size:{}", fileId, deleteFileDelayQueue.size());
                    //do del
                    gridFSBucket.delete(fileId);
                } catch (Exception e) {
                    e.printStackTrace();
                    logger.error("delete err.info", e);
                }
            }
        });
    }

    private void createIndexIfNeed(MongoCollection<Document> collection) {
        try {
            if (collection.countDocuments() > 0) {
                Set<String> indexNameList = new HashSet<>();
                collection.listIndexes().forEach(indexItem -> Optional.of(indexItem.get("key", Document.class))
                        .ifPresent(keyItem -> indexNameList.addAll(keyItem.keySet())));
                //create index
                if (!indexNameList.contains(K_NAME)) {
                    String resultCreateIndex = collection.createIndex(Indexes.descending(K_NAME), new IndexOptions().unique(true));
                    logger.info("coll name: {} index created: {}", collection.getNamespace().getCollectionName(), resultCreateIndex);
                }
            }
        } catch (Exception e) {
            logger.error("[createIndexIfNeed] collectionName={} e:", collection.getNamespace(), e);
        }
    }
    private void modCollection(MongoDatabase mongoDatabase,String collection, boolean changeStreamPreAndPostImages) {
        logger.info("[modCollection] collection:{} changeStreamPreAndPostImages:{}", collection, changeStreamPreAndPostImages);
        Document mod = new Document();
        mod.put("collMod", collection);
        mod.put("changeStreamPreAndPostImages", new Document("enabled", changeStreamPreAndPostImages));
        mongoDatabase.runCommand(mod);
    }
    private MongoCollection<Document> createOrGetColl(MongoDatabase mongoDatabase, String collName) {
        List<String> collNameList = new ArrayList<>();
        mongoDatabase.listCollectionNames().forEach(collNameList::add);
        if (!collNameList.contains(collName)) {
            logger.info("create coll.name:{}", collName);
            CreateCollectionOptions collectionOptions = new CreateCollectionOptions();
            //allow watch
            collectionOptions.changeStreamPreAndPostImagesOptions(new ChangeStreamPreAndPostImagesOptions(true));
            //do create coll
            mongoDatabase.createCollection(collName, collectionOptions);
        }
        modCollection(mongoDatabase,collName,true);
        return mongoDatabase.getCollection(collName);
    }

    /**
     * <a href="https://www.mongodb.com/docs/drivers/java/sync/v4.8/usage-examples/watch/">...</a>
     */
    private void mongodbRecordWatch() {
        ChangeStreamIterable<Document> changeStream;
        try {
            List<Bson> pipeline = List.of(Aggregates.match(Filters.in("operationType", Arrays.asList("insert", "update", "replace", "delete", "drop"))));
            changeStream = collection.watch(pipeline)
                    .fullDocument(FullDocument.UPDATE_LOOKUP)
                    .fullDocumentBeforeChange(FullDocumentBeforeChange.REQUIRED);
        } catch (Exception e) {
            e.printStackTrace();
            logger.error("[mongodbRecordWatch] fail.err:", e);
            throw e;
        }
        changeStreamWatchStart(changeStream);
    }

    private void changeStreamWatchStart(ChangeStreamIterable<Document> changeStream) {
        try {
            // variables referenced in a lambda must be final; final array gives us a mutable integer
            changeStream.forEach(event -> {
                try {
                    int eventLength = event.toString().length();
                    if (event.toString().length() < 5000) {
                        logger.info("Received a change to the collection:{} eventLength:{}", event, eventLength);
                    } else {
                        logger.info("Received a large info.change to the namespace:{} type:{} docKey:{} clusterTime:{} eventLength:{}", event.getNamespace(),
                                event.getOperationTypeString(), event.getDocumentKey(), event.getClusterTime(), eventLength);
                    }
                    Document fullDocument = event.getFullDocument();
                    Document fullDocumentBeforeChange = event.getFullDocumentBeforeChange();

                    K newKey = getSerializerObjectByField(fullDocument, K_NAME);
                    K oldKey = getSerializerObjectByField(fullDocumentBeforeChange, K_NAME);
                    if (newKey == null) {
                        newKey = oldKey;
                    }
                    V newValue;
                    V oldValue;
                    if (useGridFs(newKey)) {
                        newValue = getGridFsSerializerObjectByField(fullDocument, GRID_FS_FILE_ID_NAME);
                        oldValue = getGridFsSerializerObjectByField(fullDocumentBeforeChange, GRID_FS_FILE_ID_NAME);
                    } else {
                        newValue = getSerializerObjectByField(fullDocument, V_NAME);
                        oldValue = getSerializerObjectByField(fullDocumentBeforeChange, V_NAME);
                    }
                    MapEvent.Type mapEventType = mapEventConvert(event);
                    if (mapEventType != null) {
                        MapEvent<K, V> mapEvent = new MapEvent<K, V>(mapEventType, collection.getNamespace().getCollectionName(),
                                newKey, new Versioned<V>(newValue, version), new Versioned<V>(oldValue, version));
                        listenerExecutorMap.forEach((k, v) -> v.execute(() -> k.event(mapEvent)));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    logger.error("watch err.info:", e);
                }
            });
        } catch (MongoTimeoutException e) {
            logger.warn("watch error cause mongo timeout,retry watch.e:", e);
            // using recursive call watch stream again
            changeStreamWatchStart(changeStream);
        } catch (MongoInterruptedException e) {
            logger.warn("watch error cause mongo interrupted.err:", e);
        } catch (Exception e) {
            logger.error("watch err.e:", e);
        }
    }

    private MapEvent.Type mapEventConvert(ChangeStreamDocument<Document> event) {
        MapEvent.Type mapEventType = null;
        switch (event.getOperationType()) {
            case INSERT:
                mapEventType = MapEvent.Type.INSERT;
                break;
            case UPDATE:
            case REPLACE:
                mapEventType = MapEvent.Type.UPDATE;
                break;
            case DELETE:
                mapEventType = MapEvent.Type.REMOVE;
                break;
            default:
                logger.error("unknown type:{}", event.getOperationTypeString());
                break;
        }
        return mapEventType;
    }

    private V getGridFsSerializerObjectByField(Document document, String field) {
        if (document == null) {
            return null;
        }
        ObjectId fileId = document.getObjectId(field);
        if (fileId != null) {
            return getGridFsValue(fileId);
        }
        return null;
    }

    /**
     * getGridFsValue
     *
     * @param fileId fileId
     * @return 反序列化好后的对象
     */
    private V getGridFsValue(ObjectId fileId) {
        try (GridFSDownloadStream downloadStream = gridFSBucket.openDownloadStream(fileId)) {
            int fileLength = (int) downloadStream.getGridFSFile().getLength();
            byte[] bytesToWriteTo = new byte[fileLength];
            downloadStream.read(bytesToWriteTo);
            return serializer.decode(bytesToWriteTo);
        }
    }

    private <T> T getSerializerObjectByField(Document document, String field) {
        if (document == null) {
            return null;
        }
        Object docObject = document.get(field);
        if (docObject != null) {
            Binary binary = (Binary) docObject;
            return serializer.decode(binary.getData());
        }
        return null;
    }

    @Override
    public Versioned<V> put(K key, V value) {
        //get old value
        Versioned<V> vVersioned = get(key);
        putAndGet(key, value);
        return vVersioned;
    }

    private Bson queryByKey(K key) {
        Binary keyBinary = new Binary(serializer.encode(key));
        return eq(K_NAME, keyBinary);
    }

    @Override
    public Versioned<V> putAndGet(K key, V value) {
        //get old value
        Versioned<V> vVersioned = get(key);
        if (Objects.isNull(vVersioned) || Objects.isNull(vVersioned.value())) {
            //new key
            return doPut(key, value);
        } else {
            return doUpdate(key, value);
        }
    }

    private Versioned<V> doUpdate(K key, V value) {
        byte[] valueBytes = serializer.encode(value);
        UpdateOptions options = new UpdateOptions().upsert(false);
        Bson updates = Updates.combine(
                Updates.currentDate(MongodbConstants.UPT_TIME_FIELD_NAME),
                Updates.set("lastOperator", "system")
        );
        if (useGridFs(key)) {
            //do lazy delete
            gridFsLazyDelete(key);
            //do upload
            updates = Updates.combine(updates, Updates.set(GRID_FS_FILE_ID_NAME, gridFsUpload(valueBytes)));
        } else {
            updates = Updates.combine(updates, Updates.set(V_NAME, new Binary(valueBytes)));
            updates = updateVisualValue(key, value, updates);
        }
        try {
            UpdateResult result = collection.updateOne(queryByKey(key), updates, options);
            // TODO: 控制台cli偶现会打印该日志，未找到原因，怀疑是karaf shell打印问题，先改为debug规避
            logger.debug("Modified document count: {}. Upserted id: {}", result.getModifiedCount(), result.getUpsertedId());
        } catch (Exception e) {
            logger.error("k:{} Unable to update due to an error: ", key.toString(), e);
        }
        return new Versioned<V>(value, version);
    }


    /**
     * gridFsLazyDelete
     *
     * @param key key
     */
    private void gridFsLazyDelete(K key) {
        Optional.of(getDocumentByKey(key))
                .ifPresent(oldDoc -> {
                    ObjectId oldFileId = oldDoc.getObjectId(GRID_FS_FILE_ID_NAME);
                    if (oldFileId != null) {
                        logger.info("submit delete key:{} fileId:{}", key.toString(), oldFileId.toString());
                        submitGridFsLazyDelete(oldFileId);
                    } else {
                        logger.error("old file id is miss.key:{}", key.toString());
                    }
                });
    }

    private void submitGridFsLazyDelete(ObjectId oldFileId) {
        logger.info("submit delete fileId:{}", oldFileId.toString());
        deleteFileDelayQueue.add(new DeleteFileDelayTask(oldFileId));
    }


    private Bson updateVisualValue(K key, V value, Bson updates) {
        try {
            if (visualValue) {
                //value convert to visual
                updates = Updates.combine(updates,
                        Updates.set(V_INFO_NAME, objectMapper.writeValueAsString(value)));
            }
        } catch (Exception e) {
            logger.error("visualValue err.key:{} err:", key.toString(), e);
        }
        return updates;
    }

    private Versioned<V> doPut(K key, V value) {
        byte[] keyBytes = serializer.encode(key);
        byte[] valueBytes = serializer.encode(value);
        Binary keyBinary = new Binary(keyBytes);
        boolean useGridFsFlag = useGridFs(key);

        Document insertDocument = new Document();
        try {
            insertDocument.put(K_NAME, keyBinary);
            //key convert to visual
            insertDocument.put("kInfo", objectMapper.writeValueAsString(key));

            insertDocument.put(USE_GRID_FS_NAME, useGridFsFlag);
            if (useGridFsFlag) {
                //do upload
                insertDocument.put(GRID_FS_FILE_ID_NAME, gridFsUpload(valueBytes));
            } else {
                insertDocument.put(V_NAME, new Binary(valueBytes));
                if (visualValue) {
                    //value convert to visual
                    insertDocument.put(V_INFO_NAME, objectMapper.writeValueAsString(value));
                }
            }
        } catch (Exception e) {
            insertDocument.put("kInfo", key.toString());
            logger.error("json err.k:{} Unable to update due to an error: ", key.toString(), e);
        }
        insertDocument.put(MongodbConstants.CRT_TIME_FILED_NAME, new Date());
        insertDocument.put("lastOperator", "system");
        insertDocument.put("note", "");
        try {
            InsertOneResult insertResult = collection.insertOne(insertDocument);
            logger.debug("insert document id: {}", insertResult.getInsertedId());
        } catch (Exception e) {
            logger.error("k:{} Unable to update due to an error: ", key.toString(), e);
        }
        return new Versioned<V>(value, version);
    }

    /**
     * gridFsUpload
     *
     * @return fileId gridFs id
     */
    private BsonObjectId gridFsUpload(byte[] valueBytes) {
        BsonObjectId fileId = new BsonObjectId();
        gridFSBucket.uploadFromStream(fileId, fileId.getValue().toString(), new ByteArrayInputStream(valueBytes));
        return fileId;
    }

    private Document getDocumentByKey(K key) {
        return collection.find(queryByKey(key)).first();
    }


    @Override
    public int size() {
        return 0;
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    @Override
    public boolean containsKey(K key) {
        Versioned<V> vVersioned = get(key);
        return vVersioned != null && vVersioned.value() != null;
    }

    @Override
    public boolean containsValue(V value) {
        return false;
    }

    @Override
    public Versioned<V> get(K key) {
        Document firstDocument = collection.find(queryByKey(key)).first();
        if (firstDocument == null) {
            return null;
        }
        if (useGridFs(key)) {
            ObjectId fileId = firstDocument.getObjectId(GRID_FS_FILE_ID_NAME);
            if (fileId == null) {
                logger.error("fileId is null,key:{}", key.toString());
                return null;
            }
            try (GridFSDownloadStream downloadStream = gridFSBucket.openDownloadStream(fileId)) {
                int fileLength = (int) downloadStream.getGridFSFile().getLength();
                byte[] bytesToWriteTo = new byte[fileLength];
                downloadStream.read(bytesToWriteTo);
                V v = serializer.decode(bytesToWriteTo);
                return new Versioned<>(v, version);
            }
        } else {
            Binary binary = firstDocument.get(V_NAME, Binary.class);
            V v = serializer.decode(binary.getData());
            return new Versioned<>(v, version);
        }
    }

    /**
     * 是否启用gridFs方式存储value数据
     *
     * @param k key
     */
    boolean useGridFs(K k) {
        if (k instanceof ConfigKey) {
            ConfigKey key = (ConfigKey) k;
            return key.isLargeValueStore();
        }
        return false;
    }

    @Override
    public Versioned<V> getOrDefault(K key, V defaultValue) {
        return null;
    }

    @Override
    public Versioned<V> computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
        Versioned<V> oldV = get(key);
        if (oldV == null) {
            return putAndGet(key, mappingFunction.apply(key));
        } else {
            return oldV;
        }
    }

    @Override
    public Versioned<V> compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        Objects.requireNonNull(remappingFunction);
        Versioned<V> oldValueVersion = get(key);
        V oldValue = null;
        if (oldValueVersion != null && oldValueVersion.value() != null) {
            oldValue = oldValueVersion.value();
        }
        V newValue = remappingFunction.apply(key, oldValue);
        if (newValue == null) {
            // delete mapping
            if (oldValue != null || containsKey(key)) {
                // something to remove
                remove(key);
            }
            return null;
        } else {
            // add or replace old mapping
            put(key, newValue);
            return new Versioned<>(newValue, version);
        }
    }

    @Override
    public Versioned<V> computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        return null;
    }

    @Override
    public Versioned<V> computeIf(K key, Predicate<? super V> condition, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        return null;
    }

    @Override
    public Versioned<V> remove(K key) {
        Document oldDocument = collection.findOneAndDelete(queryByKey(key));
        if (oldDocument != null) {
            //如果使用gridFs存储，要进行延迟删除
            V oldValue;
            if (useGridFs(key)) {
                oldValue = deleteGridFsReturnValue(key, oldDocument);
            } else {
                Binary value = oldDocument.get(V_NAME, Binary.class);
                oldValue = serializer.decode(value.getData());
            }
            return new Versioned<V>(oldValue, version);
        }
        return null;
    }

    private V deleteGridFsReturnValue(K key, Document oldDocument) {
        ObjectId fileId = getGridFsFileId(oldDocument);
        logger.info("deleteGridFsReturnValue key:{} fileId:{}", key, fileId);
        if (fileId != null) {
            //lazeDelete
            submitGridFsLazyDelete(fileId);
            //get old value
            return getGridFsValue(fileId);
        }
        return null;
    }

    private ObjectId getGridFsFileId(Document document) {
        if (document == null) {
            return null;
        }
        return document.getObjectId(GRID_FS_FILE_ID_NAME);
    }

    @Override
    public void clear() {
        DeleteResult deleteResult = collection.deleteMany(new Document());
        logger.warn("clear.result:{} collName:{}", deleteResult.getDeletedCount(), collName);
    }

    @Override
    public Set<K> keySet() {
        Set<K> kSet = new HashSet<>();
        DistinctIterable<Binary> iterable = collection.distinct(K_NAME, Binary.class);
        iterable.forEach(keyBin -> {
            K k = serializer.decode(keyBin.getData());
            kSet.add(k);
        });
        return kSet;
    }


    @Override
    public Collection<Versioned<V>> values() {
        ArrayList<Document> documents = collection.find()
                .projection(Projections.fields(Projections.include(V_NAME)))
                .into(new ArrayList<>());
        if (CollectionUtils.isEmpty(documents)) {
            return Collections.emptyList();
        }
        return documents.stream().map(document -> {
            Binary binary = document.get(V_NAME, Binary.class);
            V v = serializer.decode(binary.getData());
            return new Versioned<>(v, version);
        }).collect(Collectors.toList());
    }

    @Override
    public Set<Map.Entry<K, Versioned<V>>> entrySet() {
        Set<Map.Entry<K, Versioned<V>>> entrySet = new HashSet<>();
        ArrayList<Document> documents = collection.find()
                .projection(Projections.fields(Projections.include(K_NAME, V_NAME)))
                .into(new ArrayList<>());
        if (CollectionUtils.isEmpty(documents)) {
            return entrySet;
        }
        Set<Map.Entry<K, Versioned<V>>> entrySets = new HashSet<>();
        documents.forEach(doc -> {
            Binary keyBin = doc.get(K_NAME, Binary.class);
            Binary valueBin = doc.get(V_NAME, Binary.class);
            K k = serializer.decode(keyBin.getData());
            V v = serializer.decode(valueBin.getData());
            entrySets.add(new Entry<>(k, new Versioned<>(v, version)));
        });
        return entrySets;
    }

    @Override
    public Versioned<V> putIfAbsent(K key, V value) {
        //return old value
        Versioned<V> vVersioned = get(key);
        if (Objects.isNull(vVersioned) || Objects.isNull(vVersioned.value())) {
            doPut(key, value);
        }
        return vVersioned;
    }

    @Override
    public boolean remove(K key, V value) {
        return false;
    }

    @Override
    public boolean remove(K key, long version) {
        return false;
    }

    @Override
    public Versioned<V> replace(K key, V value) {
        return null;
    }

    @Override
    public boolean replace(K key, V oldValue, V newValue) {
        return false;
    }

    @Override
    public boolean replace(K key, long oldVersion, V newValue) {
        return false;
    }


    @Override
    public void addListener(MapEventListener<K, V> listener, Executor executor) {
        listenerExecutorMap.put(listener, executor);
    }

    @Override
    public void removeListener(MapEventListener<K, V> listener) {
        logger.info("removeListener,listener={}", listener.getClass().getName());
        listenerExecutorMap.remove(listener);
    }

    @Override
    public Map<K, V> asJavaMap() {
        synchronized (this) {
            if (javaMap == null) {
                javaMap = new ConsistentMapBackedJavaMap<>(this);
            }
        }
        return javaMap;
    }

    @Override
    public Iterator<Map.Entry<K, Versioned<V>>> iterator() {
        return null;
    }

    @Override
    public String name() {
        return collName;
    }

    @Override
    public Type primitiveType() {
        return null;
    }

    /**
     * implements of Map.Entry
     *
     * @param <K> key
     * @param <V> value
     */
    static class Entry<K, V> implements Map.Entry<K, Versioned<V>> {
        final K key;
        Versioned<V> value;

        Entry(K k, Versioned<V> v) {
            this.key = k;
            this.value = v;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Entry<?, ?> entry = (Entry<?, ?>) o;
            return Objects.equals(key, entry.key) && Objects.equals(value, entry.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(key, value);
        }

        @Override
        public K getKey() {
            return key;
        }

        @Override
        public Versioned<V> getValue() {
            return value;
        }

        @Override
        public Versioned<V> setValue(Versioned<V> vVersioned) {
            this.value = vVersioned;
            return value;
        }
    }
}
