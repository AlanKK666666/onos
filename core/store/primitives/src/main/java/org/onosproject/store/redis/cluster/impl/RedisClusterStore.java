/*
 * Copyright 2018-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.onosproject.store.redis.cluster.impl;

import com.google.common.collect.Maps;
import org.onlab.packet.IpAddress;
import org.onosproject.cluster.ClusterEvent;
import org.onosproject.cluster.ClusterStore;
import org.onosproject.cluster.ClusterStoreDelegate;
import org.onosproject.cluster.ControllerNode;
import org.onosproject.cluster.DefaultControllerNode;
import org.onosproject.cluster.Node;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.Version;
import org.onosproject.core.VersionService;
import org.onosproject.store.AbstractStore;
import org.onosproject.store.redis.impl.RedisManager;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.redisson.api.map.event.EntryCreatedListener;
import org.redisson.api.map.event.EntryEvent;
import org.redisson.api.map.event.EntryExpiredListener;
import org.redisson.api.map.event.EntryRemovedListener;
import org.redisson.api.map.event.EntryUpdatedListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import static org.onlab.util.Tools.groupedThreads;
import static org.onlab.util.Tools.minPriority;

/**
 * @author puhaiyang
 * Redis cluster store.
 */
@Component(immediate = true, service = ClusterStore.class, enabled = true)
public class RedisClusterStore extends AbstractStore<ClusterEvent, ClusterStoreDelegate> implements ClusterStore {
    private static final String INSTANCE_ID_NULL = "Instance ID cannot be null";

    private static final String STATE_KEY = "state";
    private static final String VERSION_KEY = "version";
    private static final String TYPE_KEY = "type";
    private static final String TYPE_ONOS = "onos";

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RedisManager redisManager;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected VersionService versionService;

    private ScheduledExecutorService backgroundExecutor;

    private ControllerNode localNode;
    private final Map<NodeId, ControllerNode> nodes = Maps.newConcurrentMap();
    private final Map<NodeId, ControllerNode.State> states = Maps.newConcurrentMap();
    private final Map<NodeId, Version> versions = Maps.newConcurrentMap();
    private final Map<NodeId, String> seanetVersions = Maps.newConcurrentMap();
    private final Map<NodeId, Instant> updates = Maps.newConcurrentMap();

    @Activate
    public void activate() {
        backgroundExecutor = newSingleThreadScheduledExecutor(minPriority(groupedThreads("onos/member/cluster", "bg-%d", log)));
        loadAliveNodes();
        localNode = toControllerNode(redisManager.getLocalMember());
        versions.put(localNode.id(), versionService.version());
        seanetVersions.put(localNode.id(), versionService.seanetVersion());
        states.put(localNode.id(), ControllerNode.State.ACTIVE);
        initListener();
        //delay reload nodes,避免同时启动同时注册，无法加载到全部节点
        //避免redis挂掉导致本节点丢失
        backgroundExecutor.scheduleAtFixedRate(this::loadAliveNodes,60,60, TimeUnit.SECONDS);
        log.info("Started");
    }

    private void loadAliveNodes() {
        log.debug("loadAliveNodes");
        Set<Node> aliveNodes = redisManager.getNodes();
        if (localNode != null && !aliveNodes.contains(localNode)) {
            //本节点被移除，再次注册
            log.warn("localNode removed,join again,localNode={}",localNode);
            redisManager.join(localNode);
        }
        aliveNodes.forEach(member -> {
            ControllerNode node = toControllerNode(member);
            if (nodes.get(node.id()) == null) {
                log.info("new node detected,node={}", node);
                nodes.put(node.id(), node);
                updateState(node);
                updateVersion(node);
                updateSeanetVersion(node);
            }
        });
    }

    private void initListener() {
        redisManager.getMemberInfoMap().addListener(new EntryCreatedListener<String, Node>() {
            @Override
            public void onCreated(EntryEvent<String, Node> entryEvent) {
                Node node = entryEvent.getValue();
                log.info("INSTANCE_ADDED,node={}", node);
                changeMembership(MembershipEventType.MEMBER_ADDED, node);
            }
        });
        redisManager.getMemberInfoMap().addListener(new EntryUpdatedListener<String, Node>() {
            @Override
            public void onUpdated(EntryEvent<String, Node> entryEvent) {
                Node node = entryEvent.getValue();
                log.info("onUpdated,INSTANCE_ADDED,node={}", node);
                changeMembership(MembershipEventType.MEMBER_ADDED, node);
            }
        });
        redisManager.getMemberInfoMap().addListener(new EntryRemovedListener<String, Node>() {
            @Override
            public void onRemoved(EntryEvent<String, Node> entryEvent) {
                Node node = entryEvent.getValue();
                log.info("MEMBER_REMOVED,node={}", node);
                changeMembership(MembershipEventType.MEMBER_REMOVED, node);
            }
        });
        redisManager.getMemberInfoMap().addListener(new EntryExpiredListener<String, Node>() {
            @Override
            public void onExpired(EntryEvent<String, Node> entryEvent) {
                Node node = entryEvent.getValue();
                log.info("MEMBER_REMOVED,cause=expired,node={}", node);
                changeMembership(MembershipEventType.MEMBER_REMOVED, node);
            }
        });
    }

    @Deactivate
    public void deactivate() {
        log.info("Stopped");
    }

    private void changeMembership(MembershipEventType eventType, Node memberNode) {
        log.debug("Received a membership event={},node={}", eventType, memberNode);
        ControllerNode node = null;
        if (memberNode != null) {
            node = toControllerNode(memberNode);
        }
        switch (eventType) {
            case MEMBER_ADDED:
                if (node != null) {
                    nodes.put(node.id(), node);
                    notifyDelegate(clusterEvent(ClusterEvent.Type.INSTANCE_ADDED, node));
                    updateVersion(node);
                    updateSeanetVersion(node);
                    updateState(node);
                }
                break;
            case MEMBER_REMOVED:
                if (node != null && states.put(node.id(), ControllerNode.State.INACTIVE) != ControllerNode.State.INACTIVE) {
                    notifyDelegate(clusterEvent(ClusterEvent.Type.INSTANCE_DEACTIVATED, node));
                    notifyDelegate(clusterEvent(ClusterEvent.Type.INSTANCE_REMOVED, node));
                }
                break;
            default:
                break;
        }
    }

    private void updateState(ControllerNode node) {
        log.info("Updated node {} state to {}", node.id(), ControllerNode.State.READY);
        states.put(node.id(), ControllerNode.State.READY);
        markUpdated(node.id());
        notifyDelegate(clusterEvent(ClusterEvent.Type.INSTANCE_READY, node));
    }

    private void updateVersion(ControllerNode node) {
        //TODO fixme use real version
        String versionString = "2.7.0";
        if (versionString != null) {
            Version version = Version.version(versionString);
            if (!Objects.equals(versions.put(node.id(), version), version)) {
                log.info("Updated node {} version to {}", node.id(), version);
            }
        }
    }

    private void updateSeanetVersion(ControllerNode node) {
        String seanetVersion = node.seanetVersion();
        if (!Objects.equals(seanetVersions.put(node.id(), seanetVersion), seanetVersion)) {
            log.info("Updated node {} version to {}", node.id(), seanetVersion);
        }
    }

    private void markUpdated(NodeId nodeId) {
        updates.put(nodeId, Instant.now());
    }

    private ControllerNode toControllerNode(Node node) {
        return new DefaultControllerNode(
                NodeId.nodeId(node.id().id()),
                node.host(),
                node.tcpPort(),
                node.seanetVersion());
    }

    @Override
    public ControllerNode getLocalNode() {
        return localNode;
    }

    @Override
    public Set<Node> getStorageNodes() {
        return new HashSet<>(redisManager.getNodes());
    }

    @Override
    public Set<ControllerNode> getNodes() {
        return new HashSet<>(nodes.values());
    }

    @Override
    public ControllerNode getNode(NodeId nodeId) {
        Node node = redisManager.findNodeByNodeIdName(nodeId.id());
        return node != null ? toControllerNode(node) : null;
    }

    @Override
    public ControllerNode.State getState(NodeId nodeId) {
        checkNotNull(nodeId, INSTANCE_ID_NULL);
        return states.get(nodeId);
    }

    @Override
    public Version getVersion(NodeId nodeId) {
        checkNotNull(nodeId, INSTANCE_ID_NULL);
        return versions.get(nodeId);
    }

    @Override
    public String getSeanetVersion(NodeId nodeId) {
        checkNotNull(nodeId, INSTANCE_ID_NULL);
        return seanetVersions.get(nodeId);
    }

    @Override
    public Instant getLastUpdatedInstant(NodeId nodeId) {
        checkNotNull(nodeId, INSTANCE_ID_NULL);
        return updates.get(nodeId);
    }

    @Override
    public void markFullyStarted(boolean started) {
        throw new UnsupportedOperationException("markFullyStarted unSupported");
    }

    @Override
    public ControllerNode addNode(NodeId nodeId, IpAddress ip, int tcpPort) {
        throw new UnsupportedOperationException("addNode unSupported");
    }

    @Override
    public void removeNode(NodeId nodeId) {
        checkNotNull(nodeId, INSTANCE_ID_NULL);
        ControllerNode node = nodes.remove(nodeId);
        if (node != null) {
            states.remove(nodeId);
            notifyDelegate(clusterEvent(ClusterEvent.Type.INSTANCE_REMOVED, node));
        }
    }

    private ClusterEvent clusterEvent(ClusterEvent.Type type, ControllerNode node) {
        return new ClusterEvent(type, node, ClusterEvent.InstanceType.ONOS);
    }

    public enum MembershipEventType {
        /**
         * MEMBER_ADDED
         */
        MEMBER_ADDED,
        /**
         * MEMBER_REMOVED
         */
        MEMBER_REMOVED;

        MembershipEventType() {
        }
    }
}
