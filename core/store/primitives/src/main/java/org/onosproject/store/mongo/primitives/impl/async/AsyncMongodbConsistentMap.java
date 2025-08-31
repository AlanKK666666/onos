package org.onosproject.store.mongo.primitives.impl.async;

import org.onosproject.store.mongo.primitives.impl.MongodbConsistentMap;
import org.onosproject.store.primitives.MapUpdate;
import org.onosproject.store.primitives.TransactionId;
import org.onosproject.store.service.*;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import static org.onosproject.store.mongo.primitives.impl.MongodbFutures.adaptFuture;

/**
 * TODO IMPL
 * @param <K>
 * @param <V>
 */
public class AsyncMongodbConsistentMap<K, V> implements AsyncConsistentMap<K, V> {
    private final MongodbConsistentMap<K, V> mongodbMap;


    public AsyncMongodbConsistentMap(MongodbConsistentMap<K, V> mongodbMap) {
        this.mongodbMap = mongodbMap;
    }

    @Override
    public String name() {
        return mongodbMap.name();
    }

    @Override
    public CompletableFuture<Integer> size() {
        return adaptFuture(CompletableFuture.completedFuture(mongodbMap.size()));
    }

    @Override
    public CompletableFuture<Boolean> containsKey(K key) {
        return adaptFuture(CompletableFuture.completedFuture(mongodbMap.containsKey(key)));
    }

    @Override
    public CompletableFuture<Boolean> containsValue(V value) {
        return null;
    }

    @Override
    public CompletableFuture<Versioned<V>> get(K key) {
        return null;
    }

    @Override
    public CompletableFuture<Versioned<V>> getOrDefault(K key, V defaultValue) {
        return null;
    }

    @Override
    public CompletableFuture<Versioned<V>> computeIf(K key, Predicate<? super V> condition, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        return null;
    }

    @Override
    public CompletableFuture<Versioned<V>> put(K key, V value) {
        return null;
    }

    @Override
    public CompletableFuture<Versioned<V>> putAndGet(K key, V value) {
        return null;
    }

    @Override
    public CompletableFuture<Versioned<V>> remove(K key) {
        return null;
    }

    @Override
    public CompletableFuture<Void> clear() {
        return null;
    }

    @Override
    public CompletableFuture<Set<K>> keySet() {
        return null;
    }

    @Override
    public CompletableFuture<Collection<Versioned<V>>> values() {
        return null;
    }

    @Override
    public CompletableFuture<Set<Map.Entry<K, Versioned<V>>>> entrySet() {
        return null;
    }

    @Override
    public CompletableFuture<Versioned<V>> putIfAbsent(K key, V value) {
        return null;
    }

    @Override
    public CompletableFuture<Boolean> remove(K key, V value) {
        return null;
    }

    @Override
    public CompletableFuture<Boolean> remove(K key, long version) {
        return null;
    }

    @Override
    public CompletableFuture<Versioned<V>> replace(K key, V value) {
        return null;
    }

    @Override
    public CompletableFuture<Boolean> replace(K key, V oldValue, V newValue) {
        return null;
    }

    @Override
    public CompletableFuture<Boolean> replace(K key, long oldVersion, V newValue) {
        return null;
    }

    @Override
    public CompletableFuture<Void> addListener(MapEventListener<K, V> listener, Executor executor) {
        return null;
    }

    @Override
    public CompletableFuture<Void> removeListener(MapEventListener<K, V> listener) {
        return null;
    }

    @Override
    public CompletableFuture<AsyncIterator<Map.Entry<K, Versioned<V>>>> iterator() {
        return null;
    }

    @Override
    public CompletableFuture<Version> begin(TransactionId transactionId) {
        return null;
    }

    @Override
    public CompletableFuture<Boolean> prepare(TransactionLog<MapUpdate<K, V>> transactionLog) {
        return null;
    }

    @Override
    public CompletableFuture<Boolean> prepareAndCommit(TransactionLog<MapUpdate<K, V>> transactionLog) {
        return null;
    }

    @Override
    public CompletableFuture<Void> commit(TransactionId transactionId) {
        return null;
    }

    @Override
    public CompletableFuture<Void> rollback(TransactionId transactionId) {
        return null;
    }
}
