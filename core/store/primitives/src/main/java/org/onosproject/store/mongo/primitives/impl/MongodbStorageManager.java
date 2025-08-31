package org.onosproject.store.mongo.primitives.impl;

import com.mongodb.client.MongoDatabase;
import org.onosproject.store.mongo.impl.MongodbManager;
import org.onosproject.store.mongo.primitives.impl.builder.MongodbAtomicCounterBuilder;
import org.onosproject.store.mongo.primitives.impl.builder.MongodbConsistentMapBuilder;
import org.onosproject.store.service.*;
import org.onosproject.store.service.mongo.MongodbStorageService;
import org.osgi.service.component.annotations.*;
import org.slf4j.Logger;

import static org.onosproject.security.AppGuard.checkPermission;
import static org.onosproject.security.AppPermission.Type.STORAGE_WRITE;
import static org.slf4j.LoggerFactory.getLogger;

/**
 * MongodbStorageManager<br>
 * <a href="https://docs.osgi.org/javadoc/r2/org/osgi/framework/Constants.html#SERVICE_RANKING">SERVICE_RANKING</a><br>
 * 优先级-100，让其小于默认的0，不影响现有版本的StorageService
 */
@Component(immediate = true, service = {MongodbStorageService.class})
public class MongodbStorageManager implements MongodbStorageService {
    private final Logger log = getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MongodbManager mongodbManager;

    private MongoDatabase mongoDatabase;

    @Activate
    public void activate() {
        mongoDatabase = mongodbManager.getMongoDatabase();
        log.info("Started");
    }

    @Deactivate
    public void deactivate() {
        log.info("Stopped");
    }

    @Override
    public <K, V> EventuallyConsistentMapBuilder<K, V> eventuallyConsistentMapBuilder() {
        return null;
    }

    @Override
    public <V> DocumentTreeBuilder<V> documentTreeBuilder() {
        return null;
    }

    @Override
    public <V> ConsistentTreeMapBuilder<V> consistentTreeMapBuilder() {
        return null;
    }

    @Override
    public <K, V> ConsistentMultimapBuilder<K, V> consistentMultimapBuilder() {
        return null;
    }

    @Override
    public <K> AtomicCounterMapBuilder<K> atomicCounterMapBuilder() {
        return null;
    }

    @Override
    public <E> DistributedSetBuilder<E> setBuilder() {
        return null;
    }

    @Override
    public AtomicIdGeneratorBuilder atomicIdGeneratorBuilder() {
        return null;
    }

    @Override
    public <V> AtomicValueBuilder<V> atomicValueBuilder() {
        return null;
    }

    @Override
    public LeaderElectorBuilder leaderElectorBuilder() {
        return null;
    }

    @Override
    public <T> TopicBuilder<T> topicBuilder() {
        return null;
    }

    @Override
    public <E> WorkQueueBuilder<E> workQueueBuilder() {
        return null;
    }

    @Override
    public TransactionContextBuilder transactionContextBuilder() {
        return null;
    }

    @Override
    public <E> WorkQueue<E> getWorkQueue(String name, Serializer serializer) {
        return null;
    }

    @Override
    public <V> AsyncDocumentTree<V> getDocumentTree(String name, Serializer serializer) {
        return null;
    }

    @Override
    public <K, V> AsyncConsistentMultimap<K, V> getAsyncSetMultimap(String name, Serializer serializer) {
        return null;
    }

    @Override
    public <V> AsyncConsistentTreeMap<V> getAsyncTreeMap(String name, Serializer serializer) {
        return null;
    }

    @Override
    public <T> Topic<T> getTopic(String name, Serializer serializer) {
        return null;
    }

    @Override
    public <K, V> ConsistentMapBuilder<K, V> consistentMapBuilder() {
        checkPermission(STORAGE_WRITE);
        return new MongodbConsistentMapBuilder<>(mongoDatabase);
    }

    @Override
    public AtomicCounterBuilder atomicCounterBuilder() {
        checkPermission(STORAGE_WRITE);
        return new MongodbAtomicCounterBuilder(mongoDatabase);
    }
}
