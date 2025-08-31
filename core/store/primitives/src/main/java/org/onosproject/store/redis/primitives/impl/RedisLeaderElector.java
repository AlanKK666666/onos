package org.onosproject.store.redis.primitives.impl;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import io.atomix.core.election.LeadershipEventListener;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.Leader;
import org.onosproject.cluster.Leadership;
import org.onosproject.cluster.Node;
import org.onosproject.cluster.NodeId;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.event.Change;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.AsyncLeaderElector;
import org.onosproject.store.service.Serializer;
import org.onosproject.store.service.redis.RedisCodec;
import org.redisson.api.RLock;
import org.redisson.api.RMap;
import org.redisson.api.RMapCache;
import org.redisson.api.map.event.EntryCreatedListener;
import org.redisson.api.map.event.EntryEvent;
import org.redisson.api.map.event.EntryRemovedListener;
import org.redisson.api.map.event.EntryUpdatedListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Redis leader elector.
 * 参考atomix实现:
 * 1.每个topic有一个单独的term，当某个topic的leader发生改变时term+1
 * 2.删除topic时term不归零
 *
 * @author puhaiyang
 */
public class RedisLeaderElector implements AsyncLeaderElector {
    private final Logger log = LoggerFactory.getLogger(RedisLeaderElector.class);
    private final ClusterService clusterService;
    private final NodeId localNodeId;
    private final String leaderElectorName;
    private final RMapCache<String, Leadership> leadershipMap;
    private final Map<String, Leadership> localLeadershipMap = Maps.newConcurrentMap();
    private final RMap<String, Integer> termMap;
    private final RLock leaderElectorLock;
    private final Map<Consumer<Change<Leadership>>, LeadershipEventListener<NodeId>> listenerMap =
            Maps.newIdentityHashMap();
    private final Set<Consumer<Change<Leadership>>> listeners = Sets.newHashSet();

    public RedisLeaderElector(String leaderElectorName, ClusterService clusterService, IKeyValueStore keyValueStore, NodeId localNodeId) {
        this.leaderElectorName = leaderElectorName;
        this.clusterService = clusterService;
        this.localNodeId = localNodeId;
        this.leadershipMap = keyValueStore.getMapCache(leaderElectorName, new RedisCodec(Serializer.using(KryoNamespaces.API)));
        // init localLeaderShipMap
        initLocalLeadershipMap();
        this.termMap = keyValueStore.getMap(leaderElectorName + "-terms");
        this.leaderElectorLock = keyValueStore.getLock("leaderElectorLock:" + leaderElectorName);
        initListener();
    }

    private void initLocalLeadershipMap() {
        Set<String> topics = leadershipMap.keySet();
        for (String topic : topics) {
            localLeadershipMap.put(topic, leadershipMap.get(topic));
        }
    }

    private void initListener() {
        leadershipMap.addListener(new EntryCreatedListener<String, Leadership>() {
            @Override
            public void onCreated(EntryEvent<String, Leadership> entryEvent) {
                //put topic and value
                localLeadershipMap.put(entryEvent.getKey(),entryEvent.getValue());

                String topic = entryEvent.getKey();
                Change<Leadership> leadershipChange = new Change<>(new Leadership(topic, null, new ArrayList<>()),
                        entryEvent.getValue());
                listeners.forEach(changeConsumer -> {
                    log.info("onCreated changeConsumer={},leadershipChange={}", changeConsumer, leadershipChange);
                    changeConsumer.accept(leadershipChange);
                });
            }
        });
        leadershipMap.addListener(new EntryUpdatedListener<String, Leadership>() {
            @Override
            public void onUpdated(EntryEvent<String, Leadership> event) {
                //put topic and value
                localLeadershipMap.put(event.getKey(),event.getValue());

                if (Objects.equals(event.getOldValue(), event.getValue())) {
                    log.debug("onUpdated,leadershipChange equals,old={},new={}", event.getOldValue(), event.getValue());
                    return;
                }
                Change<Leadership> leadershipChange = new Change<>(event.getOldValue(), event.getValue());
                listeners.forEach(changeConsumer -> {
                    log.info("onUpdated changeConsumer={},leadershipChange={}", changeConsumer, leadershipChange);
                    changeConsumer.accept(leadershipChange);
                });
            }
        });
        leadershipMap.addListener(new EntryRemovedListener<String, Leadership>() {
            @Override
            public void onRemoved(EntryEvent<String, Leadership> entryEvent) {
                //put topic and value
                localLeadershipMap.remove(entryEvent.getKey());

                String topic = entryEvent.getKey();
                Change<Leadership> leadershipChange = new Change<>(entryEvent.getValue(),
                        new Leadership(topic, null, new ArrayList<>()));
                listeners.forEach(changeConsumer -> {
                    log.info("onRemoved changeConsumer={},leadershipChange={}", changeConsumer, leadershipChange);
                    changeConsumer.accept(leadershipChange);
                });
            }
        });
    }

    @Override
    public CompletableFuture<Leadership> run(String topic, NodeId nodeId) {
        try {
            //get lock
            leaderElectorLock.lock();
            Leadership leadership = leadershipMap.get(topic);
            if (leadership == null) {
                long term = addAndGetTerm(topic);
                log.info("run new leadership,topic={},term={}", topic, term);
                leadership = new Leadership(topic, new Leader(nodeId, term, System.currentTimeMillis()), currentCandidates());
                leadershipMap.put(topic, leadership);
                log.info("new leadership elected,leadership={}", leadership);
            } else if (Objects.isNull(leadership.leader())) {
                long term = addAndGetTerm(topic);
                log.info("none leader,run a new leadership,topic={},term={}", topic, term);
                leadership = new Leadership(topic, new Leader(nodeId, term, System.currentTimeMillis()), currentCandidates());
                leadershipMap.put(topic, leadership);
                log.info("a new leadership elected,leadership={}", leadership);
            } else if (!leadership.candidates().contains(nodeId)) {
                log.info("candidates not contains node={},add to candidates,topic={}", nodeId, topic);
                ArrayList<NodeId> nodeIds = Lists.newArrayList(leadership.candidates());
                nodeIds.add(nodeId);
                Leadership newLeadership = new Leadership(topic, leadership.leader(), nodeIds);
                leadershipMap.put(topic, newLeadership);
            } else {
                log.info("leader unchanged,current leadership={}", leadership);
            }
            CompletableFuture<Leadership> completableFuture = new CompletableFuture<>();
            completableFuture.complete(leadership);
            return completableFuture;
        } catch (Exception e) {
            log.error("run,err=", e);
        } finally {
            leaderElectorLock.unlock();
        }
        return null;
    }

    /**
     * 返回某个topic的新term<br>
     *
     * @param topic topic
     * @return term
     */
    private long addAndGetTerm(String topic) {
        //此方法返回的永远是Integer，即便修改为了Long
        return termMap.addAndGet(topic, 1).longValue();
    }

    private List<NodeId> currentCandidates() {
        //Leadership{leader=Leader{id=bbb, term=1, termStartTime=1716171053461}, candidates=[bbb]}
        return clusterService.getNodes().stream()
                .map(Node::id)
                .filter(id -> clusterService.getState(id).isActive())
                .collect(Collectors.toList());
    }

    @Override
    public CompletableFuture<Void> withdraw(String topic) {
        try {
            leaderElectorLock.lock();
            log.info("withdraw,topic={}", topic);
            Leadership leadership = leadershipMap.get(topic);
            if (leadership == null) {
                log.info("leadership already removed,topic={}", topic);
            } else {
                Leadership newLeadership;
                //just remove current nodeId`s member
                if (Objects.equals(leadership.leaderNodeId(), localNodeId)) {
                    log.info("withdraw leadershipMap,role=leader,topic={},localNode={}", topic, localNodeId);
                    List<NodeId> newCandidates = noneLocalNodeIdCandidates(leadership);
                    if (newCandidates.size() > 0) {
                        NodeId newLeaderNodeId = newCandidates.get(0);
                        long term = addAndGetTerm(topic);
                        log.info("get new leadership,topic={},term={}", topic, term);
                        newLeadership = new Leadership(topic, new Leader(newLeaderNodeId, term, System.currentTimeMillis()), newCandidates);
                    } else {
                        newLeadership = new Leadership(topic, null, newCandidates);
                    }
                } else if (leadership.candidates().contains(localNodeId)) {
                    log.info("withdraw leadershipMap,role=candidates,topic={},localNode={}", topic, localNodeId);
                    newLeadership = new Leadership(topic, leadership.leader(), noneLocalNodeIdCandidates(leadership));
                } else {
                    log.error("withdraw leadershipMap err,topic={},localNode={}", topic, localNodeId);
                    newLeadership = leadership;
                }
                leadershipMap.put(topic, newLeadership);
            }
            CompletableFuture<Void> future = new CompletableFuture<>();
            future.complete(null);
            return future;
        } catch (Exception e) {
            log.error("withdraw topic={},err=", topic, e);
        } finally {
            leaderElectorLock.unlock();
        }
        return null;
    }

    private List<NodeId> noneLocalNodeIdCandidates(Leadership leadership) {
        return leadership.candidates()
                .stream()
                .filter(nodeId -> !Objects.equals(nodeId, localNodeId))
                .collect(Collectors.toList());
    }

    @Override
    public CompletableFuture<Boolean> anoint(String topic, NodeId nodeId) {
        leadershipMap.compute(topic, (t, l) -> {
            if (l == null) {
                long term = addAndGetTerm(topic);
                log.info("new leader,anoint topic={},nodeId={},term={}", topic, nodeId, term);
                return new Leadership(topic, new Leader(nodeId, term, System.currentTimeMillis()),
                        currentCandidates());
            } else if (!Objects.equals(l.leaderNodeId(), nodeId)) {
                long term = addAndGetTerm(topic);
                log.info("update leader,anoint topic={},nodeId={},term={}", topic, nodeId, term);
                return new Leadership(topic, new Leader(nodeId, term, System.currentTimeMillis()),
                        currentCandidates());
            }
            log.info("anoint topic fail,topic={},nodeId={},leadership={}", topic, nodeId, l);
            return l;
        });
        CompletableFuture<Boolean> completableFuture = new CompletableFuture<>();
        completableFuture.complete(true);
        return completableFuture;
    }

    @Override
    public CompletableFuture<Void> evict(NodeId nodeId) {
        throw new UnsupportedOperationException("evict nodeId,nodeId=" + nodeId.toString());
    }

    @Override
    public CompletableFuture<Boolean> promote(String topic, NodeId nodeId) {
        log.info("promote topic={},nodeId={}", topic, nodeId);
        return anoint(topic, nodeId);
    }

    @Override
    public CompletableFuture<Leadership> getLeadership(String topic) {
        // 获取leadership时从本地map缓存中获取，提升查询速度
        Leadership leadership = localLeadershipMap.get(topic);
        if (leadership == null) {
            //adapt atomix Leadership{leader=null, candidates=[]}
            leadership = new Leadership(topic, null, new ArrayList<>());
        }
        CompletableFuture<Leadership> completableFuture = new CompletableFuture<>();
        completableFuture.complete(leadership);
        return completableFuture;
    }

    @Override
    public CompletableFuture<Map<String, Leadership>> getLeaderships() {
        Map<String, Leadership> leadershipMaps = Maps.newHashMap();
        Set<String> topics = leadershipMap.keySet();
        for (String topic : topics) {
            Optional.ofNullable(leadershipMap.get(topic))
                    .ifPresent(leadership -> {
                        leadershipMaps.put(topic, leadership);
                    });
        }
        CompletableFuture<Map<String, Leadership>> completableFuture = new CompletableFuture<>();
        completableFuture.complete(leadershipMaps);
        return completableFuture;
    }

    @Override
    public CompletableFuture<Void> addChangeListener(Consumer<Change<Leadership>> consumer) {
        listeners.add(consumer);
        CompletableFuture<Void> future = new CompletableFuture<>();
        future.complete(null);
        return future;
    }

    @Override
    public CompletableFuture<Void> removeChangeListener(Consumer<Change<Leadership>> consumer) {
        listeners.remove(consumer);
        CompletableFuture<Void> future = new CompletableFuture<>();
        future.complete(null);
        return future;
    }

    @Override
    public CompletableFuture<Void> remove(String topic) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        try {
            leaderElectorLock.lock();
            log.info("remove,topic={}", topic);
            Leadership leadership = leadershipMap.get(topic);
            if (leadership == null) {
                log.info("leadership already removed,topic={}", topic);
            } else {
                log.info("remove leadershipMap,leadership={}", leadership);
                leadershipMap.remove(topic);
            }
            future.complete(null);
            return future;
        } catch (Exception e) {
            log.error("withdraw topic={},err=", topic, e);
            future.completeExceptionally(e);
        } finally {
            leaderElectorLock.unlock();
        }
        return future;
    }

    @Override
    public String name() {
        return leaderElectorName;
    }

}
