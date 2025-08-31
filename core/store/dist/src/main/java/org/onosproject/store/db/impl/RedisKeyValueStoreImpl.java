package org.onosproject.store.db.impl;

import org.onosproject.db.IKeyValueStore;
import org.onosproject.store.redis.impl.RedisManager;
import org.osgi.service.component.annotations.*;
import org.redisson.api.ExecutorOptions;
import org.redisson.api.LocalCachedMapOptions;
import org.redisson.api.MapCacheOptions;
import org.redisson.api.MapOptions;
import org.redisson.api.*;
import org.redisson.api.options.*;
import org.redisson.api.redisnode.BaseRedisNodes;
import org.redisson.api.redisnode.RedisNodes;
import org.redisson.client.codec.Codec;
import org.redisson.codec.JsonCodec;
import org.redisson.config.Config;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

/**
 * RedisKeyValueStoreImpl
 *
 * @author puhaiyang
 */
@Component(immediate = true, service = IKeyValueStore.class)
public class RedisKeyValueStoreImpl implements IKeyValueStore {
    private final Logger log = LoggerFactory.getLogger(RedisKeyValueStoreImpl.class);
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private RedisManager redisManager;

    private RedissonClient redissonClient;

    @Activate
    public void activate() {
        log.info("Started");
        redissonClient = redisManager.getRedissonClient();
    }

    @Deactivate
    public void deactivate() {
        log.info("deactivate");
        log.info("Stopped");
    }

    @Override
    public <V, L> RTimeSeries<V, L> getTimeSeries(String s) {
        return redissonClient.getTimeSeries(s);
    }

    @Override
    public <V, L> RTimeSeries<V, L> getTimeSeries(String s, Codec codec) {
        return redissonClient.getTimeSeries(s, codec);
    }

    @Override
    public <V, L> RTimeSeries<V, L> getTimeSeries(PlainOptions plainOptions) {
        return redissonClient.getTimeSeries(plainOptions);
    }

    @Override
    public <K, V> RStream<K, V> getStream(String s) {
        return redissonClient.getStream(s);
    }

    @Override
    public <K, V> RStream<K, V> getStream(String s, Codec codec) {
        return redissonClient.getStream(s, codec);
    }

    @Override
    public <K, V> RStream<K, V> getStream(PlainOptions plainOptions) {
        return redissonClient.getStream(plainOptions);
    }

    @Override
    public RSearch getSearch() {
        return redissonClient.getSearch();
    }

    @Override
    public RSearch getSearch(Codec codec) {
        return redissonClient.getSearch(codec);
    }

    @Override
    public RSearch getSearch(OptionalOptions optionalOptions) {
        return redissonClient.getSearch(optionalOptions);
    }

    @Override
    public RRateLimiter getRateLimiter(String s) {
        return redissonClient.getRateLimiter(s);
    }

    @Override
    public RRateLimiter getRateLimiter(CommonOptions commonOptions) {
        return redissonClient.getRateLimiter(commonOptions);
    }

    @Override
    public RBinaryStream getBinaryStream(String s) {
        return redissonClient.getBinaryStream(s);
    }

    @Override
    public RBinaryStream getBinaryStream(CommonOptions commonOptions) {
        return redissonClient.getBinaryStream(commonOptions);
    }

    @Override
    public <V> RGeo<V> getGeo(String s) {
        return redissonClient.getGeo(s);
    }

    @Override
    public <V> RGeo<V> getGeo(String s, Codec codec) {
        return redissonClient.getGeo(s, codec);
    }

    @Override
    public <V> RGeo<V> getGeo(PlainOptions plainOptions) {
        return redissonClient.getGeo(plainOptions);
    }

    @Override
    public <V> RSetCache<V> getSetCache(String s) {
        return redissonClient.getSetCache(s);
    }

    @Override
    public <V> RSetCache<V> getSetCache(String s, Codec codec) {
        return redissonClient.getSetCache(s, codec);
    }

    @Override
    public <V> RSetCache<V> getSetCache(PlainOptions plainOptions) {
        return redissonClient.getSetCache(plainOptions);
    }

    @Override
    public <K, V> RMapCache<K, V> getMapCache(String s, Codec codec) {
        return redissonClient.getMapCache(s, codec);
    }

    @Deprecated
    @Override
    public <K, V> RMapCache<K, V> getMapCache(String s, Codec codec, MapCacheOptions<K, V> mapCacheOptions) {
        return redissonClient.getMapCache(s, codec, mapCacheOptions);
    }

    @Override
    public <K, V> RMapCache<K, V> getMapCache(org.redisson.api.options.MapCacheOptions<K, V> mapCacheOptions) {
        return redissonClient.getMapCache(mapCacheOptions);
    }

    @Override
    public <K, V> RMapCache<K, V> getMapCache(String s) {
        return redissonClient.getMapCache(s);
    }

    @Deprecated
    @Override
    public <K, V> RMapCache<K, V> getMapCache(String s, MapCacheOptions<K, V> mapCacheOptions) {
        return redissonClient.getMapCache(s, mapCacheOptions);
    }

    @Override
    public <V> RBucket<V> getBucket(String s) {
        return redissonClient.getBucket(s);
    }

    @Override
    public <V> RBucket<V> getBucket(String s, Codec codec) {
        return redissonClient.getBucket(s, codec);
    }

    @Override
    public <V> RBucket<V> getBucket(PlainOptions plainOptions) {
        return redissonClient.getBucket(plainOptions);
    }

    @Override
    public RBuckets getBuckets() {
        return redissonClient.getBuckets();
    }

    @Override
    public RBuckets getBuckets(Codec codec) {
        return redissonClient.getBuckets(codec);
    }

    @Override
    public RBuckets getBuckets(OptionalOptions optionalOptions) {
        return redissonClient.getBuckets(optionalOptions);
    }

    @Override
    public <V> RJsonBucket<V> getJsonBucket(String s, JsonCodec<V> jsonCodec) {
        return redissonClient.getJsonBucket(s, jsonCodec);
    }

    @Override
    public <V> RJsonBucket<V> getJsonBucket(JsonBucketOptions<V> jsonBucketOptions) {
        return redissonClient.getJsonBucket(jsonBucketOptions);
    }

    @Override
    public <V> RHyperLogLog<V> getHyperLogLog(String s) {
        return redissonClient.getHyperLogLog(s);
    }

    @Override
    public <V> RHyperLogLog<V> getHyperLogLog(String s, Codec codec) {
        return redissonClient.getHyperLogLog(s, codec);
    }

    @Override
    public <V> RHyperLogLog<V> getHyperLogLog(PlainOptions plainOptions) {
        return redissonClient.getHyperLogLog(plainOptions);
    }

    @Override
    public <V> RList<V> getList(String s) {
        return redissonClient.getList(s);
    }

    @Override
    public <V> RList<V> getList(String s, Codec codec) {
        return redissonClient.getList(s, codec);
    }

    @Override
    public <V> RList<V> getList(PlainOptions plainOptions) {
        return redissonClient.getList(plainOptions);
    }

    @Override
    public <K, V> RListMultimap<K, V> getListMultimap(String s) {
        return redissonClient.getListMultimap(s);
    }

    @Override
    public <K, V> RListMultimap<K, V> getListMultimap(String s, Codec codec) {
        return redissonClient.getListMultimap(s, codec);
    }

    @Override
    public <K, V> RListMultimap<K, V> getListMultimap(PlainOptions plainOptions) {
        return redissonClient.getListMultimap(plainOptions);
    }

    @Override
    public <K, V> RListMultimapCache<K, V> getListMultimapCache(String s) {
        return redissonClient.getListMultimapCache(s);
    }

    @Override
    public <K, V> RListMultimapCache<K, V> getListMultimapCache(String s, Codec codec) {
        return redissonClient.getListMultimapCache(s, codec);
    }

    @Override
    public <K, V> RListMultimapCache<K, V> getListMultimapCache(PlainOptions plainOptions) {
        return redissonClient.getListMultimapCache(plainOptions);
    }

    @Deprecated
    @Override
    public <K, V> RLocalCachedMap<K, V> getLocalCachedMap(String s, LocalCachedMapOptions<K, V> localCachedMapOptions) {
        return redissonClient.getLocalCachedMap(s, localCachedMapOptions);
    }

    @Deprecated
    @Override
    public <K, V> RLocalCachedMap<K, V> getLocalCachedMap(String s, Codec codec, LocalCachedMapOptions<K, V> localCachedMapOptions) {
        return redissonClient.getLocalCachedMap(s, codec, localCachedMapOptions);
    }

    @Override
    public <K, V> RLocalCachedMap<K, V> getLocalCachedMap(org.redisson.api.options.LocalCachedMapOptions<K, V> localCachedMapOptions) {
        return redissonClient.getLocalCachedMap(localCachedMapOptions);
    }

    @Override
    public <K, V> RMap<K, V> getMap(String s) {
        return redissonClient.getMap(s);
    }

    @Deprecated
    @Override
    public <K, V> RMap<K, V> getMap(String s, MapOptions<K, V> mapOptions) {
        return redissonClient.getMap(s, mapOptions);
    }

    @Override
    public <K, V> RMap<K, V> getMap(String s, Codec codec) {
        return redissonClient.getMap(s, codec);
    }

    @Deprecated
    @Override
    public <K, V> RMap<K, V> getMap(String s, Codec codec, MapOptions<K, V> mapOptions) {
        return redissonClient.getMap(s, codec, mapOptions);
    }

    @Override
    public <K, V> RMap<K, V> getMap(org.redisson.api.options.MapOptions<K, V> mapOptions) {
        return redissonClient.getMap(mapOptions);
    }

    @Override
    public <K, V> RSetMultimap<K, V> getSetMultimap(String s) {
        return redissonClient.getSetMultimap(s);
    }

    @Override
    public <K, V> RSetMultimap<K, V> getSetMultimap(String s, Codec codec) {
        return redissonClient.getSetMultimap(s, codec);
    }

    @Override
    public <K, V> RSetMultimap<K, V> getSetMultimap(PlainOptions plainOptions) {
        return redissonClient.getSetMultimap(plainOptions);
    }

    @Override
    public <K, V> RSetMultimapCache<K, V> getSetMultimapCache(String s) {
        return redissonClient.getSetMultimapCache(s);
    }

    @Override
    public <K, V> RSetMultimapCache<K, V> getSetMultimapCache(String s, Codec codec) {
        return redissonClient.getSetMultimapCache(s, codec);
    }

    @Override
    public <K, V> RSetMultimapCache<K, V> getSetMultimapCache(PlainOptions plainOptions) {
        return redissonClient.getSetMultimapCache(plainOptions);
    }

    @Override
    public RSemaphore getSemaphore(String s) {
        return redissonClient.getSemaphore(s);
    }

    @Override
    public RSemaphore getSemaphore(CommonOptions commonOptions) {
        return redissonClient.getSemaphore(commonOptions);
    }

    @Override
    public RPermitExpirableSemaphore getPermitExpirableSemaphore(String s) {
        return redissonClient.getPermitExpirableSemaphore(s);
    }

    @Override
    public RPermitExpirableSemaphore getPermitExpirableSemaphore(CommonOptions commonOptions) {
        return redissonClient.getPermitExpirableSemaphore(commonOptions);
    }

    @Override
    public RLock getLock(String s) {
        return redissonClient.getLock(s);
    }

    @Override
    public RLock getLock(CommonOptions commonOptions) {
        return redissonClient.getLock(commonOptions);
    }

    @Override
    public RLock getSpinLock(String s) {
        return redissonClient.getSpinLock(s);
    }

    @Override
    public RLock getSpinLock(String s, LockOptions.BackOff backOff) {
        return redissonClient.getSpinLock(s, backOff);
    }

    @Override
    public RFencedLock getFencedLock(String s) {
        return redissonClient.getFencedLock(s);
    }

    @Override
    public RFencedLock getFencedLock(CommonOptions commonOptions) {
        return redissonClient.getFencedLock(commonOptions);
    }

    @Override
    public RLock getMultiLock(RLock... rLocks) {
        return redissonClient.getMultiLock(rLocks);
    }

    @Deprecated
    @Override
    public RLock getRedLock(RLock... rLocks) {
        return redissonClient.getRedLock(rLocks);
    }

    @Override
    public RLock getFairLock(String s) {
        return redissonClient.getFairLock(s);
    }

    @Override
    public RLock getFairLock(CommonOptions commonOptions) {
        return redissonClient.getFairLock(commonOptions);
    }

    @Override
    public RReadWriteLock getReadWriteLock(String s) {
        return redissonClient.getReadWriteLock(s);
    }

    @Override
    public RReadWriteLock getReadWriteLock(CommonOptions commonOptions) {
        return redissonClient.getReadWriteLock(commonOptions);
    }

    @Override
    public <V> RSet<V> getSet(String s) {
        return redissonClient.getSet(s);
    }

    @Override
    public <V> RSet<V> getSet(String s, Codec codec) {
        return redissonClient.getSet(s, codec);
    }

    @Override
    public <V> RSet<V> getSet(PlainOptions plainOptions) {
        return redissonClient.getSet(plainOptions);
    }

    @Override
    public <V> RSortedSet<V> getSortedSet(String s) {
        return redissonClient.getSortedSet(s);
    }

    @Override
    public <V> RSortedSet<V> getSortedSet(String s, Codec codec) {
        return redissonClient.getSortedSet(s, codec);
    }

    @Override
    public <V> RSortedSet<V> getSortedSet(PlainOptions plainOptions) {
        return redissonClient.getSortedSet(plainOptions);
    }

    @Override
    public <V> RScoredSortedSet<V> getScoredSortedSet(String s) {
        return redissonClient.getScoredSortedSet(s);
    }

    @Override
    public <V> RScoredSortedSet<V> getScoredSortedSet(String s, Codec codec) {
        return redissonClient.getScoredSortedSet(s, codec);
    }

    @Override
    public <V> RScoredSortedSet<V> getScoredSortedSet(PlainOptions plainOptions) {
        return redissonClient.getScoredSortedSet(plainOptions);
    }

    @Override
    public RLexSortedSet getLexSortedSet(String s) {
        return redissonClient.getLexSortedSet(s);
    }

    @Override
    public RLexSortedSet getLexSortedSet(CommonOptions commonOptions) {
        return redissonClient.getLexSortedSet(commonOptions);
    }

    @Override
    public RShardedTopic getShardedTopic(String s) {
        return redissonClient.getShardedTopic(s);
    }

    @Override
    public RShardedTopic getShardedTopic(String s, Codec codec) {
        return redissonClient.getShardedTopic(s, codec);
    }

    @Override
    public RShardedTopic getShardedTopic(PlainOptions plainOptions) {
        return redissonClient.getShardedTopic(plainOptions);
    }

    @Override
    public RTopic getTopic(String s) {
        return redissonClient.getTopic(s);
    }

    @Override
    public RTopic getTopic(String s, Codec codec) {
        return redissonClient.getTopic(s, codec);
    }

    @Override
    public RTopic getTopic(PlainOptions plainOptions) {
        return redissonClient.getTopic(plainOptions);
    }

    @Override
    public RReliableTopic getReliableTopic(String s) {
        return redissonClient.getReliableTopic(s);
    }

    @Override
    public RReliableTopic getReliableTopic(String s, Codec codec) {
        return redissonClient.getReliableTopic(s, codec);
    }

    @Override
    public RReliableTopic getReliableTopic(PlainOptions plainOptions) {
        return redissonClient.getReliableTopic(plainOptions);
    }

    @Override
    public RPatternTopic getPatternTopic(String s) {
        return redissonClient.getPatternTopic(s);
    }

    @Override
    public RPatternTopic getPatternTopic(String s, Codec codec) {
        return redissonClient.getPatternTopic(s, codec);
    }

    @Override
    public RPatternTopic getPatternTopic(PatternTopicOptions patternTopicOptions) {
        return redissonClient.getPatternTopic(patternTopicOptions);
    }

    @Override
    public <V> RQueue<V> getQueue(String s) {
        return redissonClient.getQueue(s);
    }

    @Override
    public <V> RTransferQueue<V> getTransferQueue(String s) {
        return redissonClient.getTransferQueue(s);
    }

    @Override
    public <V> RTransferQueue<V> getTransferQueue(String s, Codec codec) {
        return redissonClient.getTransferQueue(s, codec);
    }

    @Override
    public <V> RTransferQueue<V> getTransferQueue(PlainOptions plainOptions) {
        return redissonClient.getTransferQueue(plainOptions);
    }

    @Override
    public <V> RDelayedQueue<V> getDelayedQueue(RQueue<V> rQueue) {
        return redissonClient.getDelayedQueue(rQueue);
    }

    @Override
    public <V> RQueue<V> getQueue(String s, Codec codec) {
        return redissonClient.getQueue(s, codec);
    }

    @Override
    public <V> RQueue<V> getQueue(PlainOptions plainOptions) {
        return redissonClient.getQueue(plainOptions);
    }

    @Override
    public <V> RRingBuffer<V> getRingBuffer(String s) {
        return redissonClient.getRingBuffer(s);
    }

    @Override
    public <V> RRingBuffer<V> getRingBuffer(String s, Codec codec) {
        return redissonClient.getRingBuffer(s, codec);
    }

    @Override
    public <V> RRingBuffer<V> getRingBuffer(PlainOptions plainOptions) {
        return redissonClient.getRingBuffer(plainOptions);
    }

    @Override
    public <V> RPriorityQueue<V> getPriorityQueue(String s) {
        return redissonClient.getPriorityQueue(s);
    }

    @Override
    public <V> RPriorityQueue<V> getPriorityQueue(String s, Codec codec) {
        return redissonClient.getPriorityQueue(s, codec);
    }

    @Override
    public <V> RPriorityQueue<V> getPriorityQueue(PlainOptions plainOptions) {
        return redissonClient.getPriorityQueue(plainOptions);
    }

    @Override
    public <V> RPriorityBlockingQueue<V> getPriorityBlockingQueue(String s) {
        return redissonClient.getPriorityBlockingQueue(s);
    }

    @Override
    public <V> RPriorityBlockingQueue<V> getPriorityBlockingQueue(String s, Codec codec) {
        return redissonClient.getPriorityBlockingQueue(s, codec);
    }

    @Override
    public <V> RPriorityBlockingQueue<V> getPriorityBlockingQueue(PlainOptions plainOptions) {
        return redissonClient.getPriorityBlockingQueue(plainOptions);
    }

    @Override
    public <V> RPriorityBlockingDeque<V> getPriorityBlockingDeque(String s) {
        return redissonClient.getPriorityBlockingDeque(s);
    }

    @Override
    public <V> RPriorityBlockingDeque<V> getPriorityBlockingDeque(String s, Codec codec) {
        return redissonClient.getPriorityBlockingDeque(s, codec);
    }

    @Override
    public <V> RPriorityBlockingDeque<V> getPriorityBlockingDeque(PlainOptions plainOptions) {
        return redissonClient.getPriorityBlockingDeque(plainOptions);
    }

    @Override
    public <V> RPriorityDeque<V> getPriorityDeque(String s) {
        return redissonClient.getPriorityDeque(s);
    }

    @Override
    public <V> RPriorityDeque<V> getPriorityDeque(String s, Codec codec) {
        return redissonClient.getPriorityDeque(s, codec);
    }

    @Override
    public <V> RPriorityDeque<V> getPriorityDeque(PlainOptions plainOptions) {
        return redissonClient.getPriorityDeque(plainOptions);
    }

    @Override
    public <V> RBlockingQueue<V> getBlockingQueue(String s) {
        return redissonClient.getBlockingQueue(s);
    }

    @Override
    public <V> RBlockingQueue<V> getBlockingQueue(String s, Codec codec) {
        return redissonClient.getBlockingQueue(s, codec);
    }

    @Override
    public <V> RBlockingQueue<V> getBlockingQueue(PlainOptions plainOptions) {
        return redissonClient.getBlockingQueue(plainOptions);
    }

    @Override
    public <V> RBoundedBlockingQueue<V> getBoundedBlockingQueue(String s) {
        return redissonClient.getBoundedBlockingQueue(s);
    }

    @Override
    public <V> RBoundedBlockingQueue<V> getBoundedBlockingQueue(String s, Codec codec) {
        return redissonClient.getBoundedBlockingQueue(s, codec);
    }

    @Override
    public <V> RBoundedBlockingQueue<V> getBoundedBlockingQueue(PlainOptions plainOptions) {
        return redissonClient.getBoundedBlockingQueue(plainOptions);
    }

    @Override
    public <V> RDeque<V> getDeque(String s) {
        return redissonClient.getDeque(s);
    }

    @Override
    public <V> RDeque<V> getDeque(String s, Codec codec) {
        return redissonClient.getDeque(s, codec);
    }

    @Override
    public <V> RDeque<V> getDeque(PlainOptions plainOptions) {
        return redissonClient.getDeque(plainOptions);
    }

    @Override
    public <V> RBlockingDeque<V> getBlockingDeque(String s) {
        return redissonClient.getBlockingDeque(s);
    }

    @Override
    public <V> RBlockingDeque<V> getBlockingDeque(String s, Codec codec) {
        return redissonClient.getBlockingDeque(s, codec);
    }

    @Override
    public <V> RBlockingDeque<V> getBlockingDeque(PlainOptions plainOptions) {
        return redissonClient.getBlockingDeque(plainOptions);
    }

    @Override
    public RAtomicLong getAtomicLong(String s) {
        return redissonClient.getAtomicLong(s);
    }

    @Override
    public RAtomicLong getAtomicLong(CommonOptions commonOptions) {
        return redissonClient.getAtomicLong(commonOptions);
    }

    @Override
    public RAtomicDouble getAtomicDouble(String s) {
        return redissonClient.getAtomicDouble(s);
    }

    @Override
    public RAtomicDouble getAtomicDouble(CommonOptions commonOptions) {
        return redissonClient.getAtomicDouble(commonOptions);
    }

    @Override
    public RLongAdder getLongAdder(String s) {
        return redissonClient.getLongAdder(s);
    }

    @Override
    public RLongAdder getLongAdder(CommonOptions commonOptions) {
        return redissonClient.getLongAdder(commonOptions);
    }

    @Override
    public RDoubleAdder getDoubleAdder(String s) {
        return redissonClient.getDoubleAdder(s);
    }

    @Override
    public RDoubleAdder getDoubleAdder(CommonOptions commonOptions) {
        return redissonClient.getDoubleAdder(commonOptions);
    }

    @Override
    public RCountDownLatch getCountDownLatch(String s) {
        return redissonClient.getCountDownLatch(s);
    }

    @Override
    public RCountDownLatch getCountDownLatch(CommonOptions commonOptions) {
        return redissonClient.getCountDownLatch(commonOptions);
    }

    @Override
    public RBitSet getBitSet(String s) {
        return redissonClient.getBitSet(s);
    }

    @Override
    public RBitSet getBitSet(CommonOptions commonOptions) {
        return redissonClient.getBitSet(commonOptions);
    }

    @Override
    public <V> RBloomFilter<V> getBloomFilter(String s) {
        return redissonClient.getBloomFilter(s);
    }

    @Override
    public <V> RBloomFilter<V> getBloomFilter(String s, Codec codec) {
        return redissonClient.getBloomFilter(s, codec);
    }

    @Override
    public <V> RBloomFilter<V> getBloomFilter(PlainOptions plainOptions) {
        return redissonClient.getBloomFilter(plainOptions);
    }

    @Override
    public RIdGenerator getIdGenerator(String s) {
        return redissonClient.getIdGenerator(s);
    }

    @Override
    public RIdGenerator getIdGenerator(CommonOptions commonOptions) {
        return redissonClient.getIdGenerator(commonOptions);
    }

    @Override
    public RFunction getFunction() {
        return redissonClient.getFunction();
    }

    @Override
    public RFunction getFunction(Codec codec) {
        return redissonClient.getFunction(codec);
    }

    @Override
    public RFunction getFunction(OptionalOptions optionalOptions) {
        return redissonClient.getFunction(optionalOptions);
    }

    @Override
    public RScript getScript() {
        return redissonClient.getScript();
    }

    @Override
    public RScript getScript(Codec codec) {
        return redissonClient.getScript(codec);
    }

    @Override
    public RScript getScript(OptionalOptions optionalOptions) {
        return redissonClient.getScript(optionalOptions);
    }

    @Override
    public RScheduledExecutorService getExecutorService(String s) {
        return redissonClient.getExecutorService(s);
    }

    @Deprecated
    @Override
    public RScheduledExecutorService getExecutorService(String s, ExecutorOptions executorOptions) {
        return redissonClient.getExecutorService(s, executorOptions);
    }

    @Override
    public RScheduledExecutorService getExecutorService(String s, Codec codec) {
        return redissonClient.getExecutorService(s, codec);
    }

    @Deprecated
    @Override
    public RScheduledExecutorService getExecutorService(String s, Codec codec, ExecutorOptions executorOptions) {
        return redissonClient.getExecutorService(s, codec, executorOptions);
    }

    @Override
    public RScheduledExecutorService getExecutorService(org.redisson.api.options.ExecutorOptions executorOptions) {
        return redissonClient.getExecutorService(executorOptions);
    }

    @Deprecated
    @Override
    public RRemoteService getRemoteService() {
        return redissonClient.getRemoteService();
    }

    @Deprecated
    @Override
    public RRemoteService getRemoteService(Codec codec) {
        return redissonClient.getRemoteService(codec);
    }

    @Override
    public RRemoteService getRemoteService(String s) {
        return redissonClient.getRemoteService(s);
    }

    @Override
    public RRemoteService getRemoteService(String s, Codec codec) {
        return redissonClient.getRemoteService(s, codec);
    }

    @Override
    public RRemoteService getRemoteService(PlainOptions plainOptions) {
        return redissonClient.getRemoteService(plainOptions);
    }

    @Override
    public RTransaction createTransaction(TransactionOptions transactionOptions) {
        return redissonClient.createTransaction(transactionOptions);
    }

    @Override
    public RBatch createBatch(BatchOptions batchOptions) {
        return redissonClient.createBatch(batchOptions);
    }

    @Override
    public RBatch createBatch() {
        return redissonClient.createBatch();
    }

    @Override
    public RKeys getKeys() {
        return redissonClient.getKeys();
    }

    @Override
    public RKeys getKeys(KeysOptions keysOptions) {
        return redissonClient.getKeys(keysOptions);
    }

    @Override
    public RLiveObjectService getLiveObjectService() {
        return redissonClient.getLiveObjectService();
    }

    @Override
    public RLiveObjectService getLiveObjectService(LiveObjectOptions liveObjectOptions) {
        return redissonClient.getLiveObjectService(liveObjectOptions);
    }

    @Override
    public RedissonRxClient rxJava() {
        return redissonClient.rxJava();
    }

    @Override
    public RedissonReactiveClient reactive() {
        return redissonClient.reactive();
    }

    @Override
    public void shutdown() {
        redissonClient.shutdown();
    }

    @Override
    public void shutdown(long l, long l1, TimeUnit timeUnit) {
        redissonClient.shutdown(l, l1, timeUnit);
    }

    @Override
    public Config getConfig() {
        return redissonClient.getConfig();
    }

    @Override
    public <T extends BaseRedisNodes> T getRedisNodes(RedisNodes<T> redisNodes) {
        return redissonClient.getRedisNodes(redisNodes);
    }

    @Deprecated
    @Override
    public NodesGroup<Node> getNodesGroup() {
        return redissonClient.getNodesGroup();
    }

    @Deprecated
    @Override
    public ClusterNodesGroup getClusterNodesGroup() {
        return redissonClient.getClusterNodesGroup();
    }

    @Override
    public boolean isShutdown() {
        return redissonClient.isShutdown();
    }

    @Override
    public boolean isShuttingDown() {
        return redissonClient.isShuttingDown();
    }

    @Override
    public String getId() {
        return redissonClient.getId();
    }
}
