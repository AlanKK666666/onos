package org.onosproject.store.mongo.primitives.impl.builder;

import com.mongodb.client.MongoDatabase;
import org.onosproject.store.mongo.primitives.impl.MongodbConsistentMap;
import org.onosproject.store.mongo.primitives.impl.async.AsyncMongodbConsistentMap;
import org.onosproject.store.service.AsyncConsistentMap;
import org.onosproject.store.service.ConsistentMap;
import org.onosproject.store.service.ConsistentMapBuilder;

/**
 * @author puhaiyang
 * MongodbConsistentMapBuilder
 */
public class MongodbConsistentMapBuilder<K, V> extends ConsistentMapBuilder<K, V> {
    private final MongoDatabase mongoDatabase;

    public MongodbConsistentMapBuilder(MongoDatabase mongoDatabase) {
        this.mongoDatabase = mongoDatabase;
    }

    @Override
    public ConsistentMap<K, V> build() {
        return new MongodbConsistentMap<>(serializer(), mongoDatabase, name(), true);
    }

    @Override
    public AsyncConsistentMap<K, V> buildAsyncMap() {
        return new AsyncMongodbConsistentMap<>(new MongodbConsistentMap<>(serializer(), mongoDatabase, name(), true));
    }
}
