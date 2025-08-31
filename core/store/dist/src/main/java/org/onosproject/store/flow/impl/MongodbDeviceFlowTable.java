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
package org.onosproject.store.flow.impl;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import org.onlab.util.KryoNamespace;
import org.onlab.util.Tools;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleDatabaseService;
import org.onosproject.net.flow.StoredFlowEntry;
import org.onosproject.store.LogicalTimestamp;
import org.onosproject.store.cluster.messaging.ClusterCommunicationService;
import org.onosproject.store.cluster.messaging.MessageSubject;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.Serializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * Flow table for all flows associated with a specific device.
 * <p>
 * Flows in the table are stored in buckets. Each bucket is mutated and replicated as a single unit. The device flow
 * table performs communication independent of other device flow tables for more parallelism.
 * <p>
 * This implementation uses several different replication protocols. Changes that occur on the device master are
 * replicated to the backups provided in the {@link DeviceReplicaInfo} for the master's term. Additionally, a periodic
 * anti-entropy protocol is used to detect missing flows on backups (e.g. due to a node restart). Finally, when a
 * device mastership change occurs, the new master synchronizes flows with the prior master and/or backups for the
 * device, allowing mastership to be reassigned to non-backup nodes.
 */
public class MongodbDeviceFlowTable {
    private static final Serializer SERIALIZER = Serializer.using(KryoNamespace.newBuilder()
            .register(KryoNamespaces.API)
            .register(BucketId.class)
            .register(FlowBucket.class)
            .register(FlowBucketDigest.class)
            .register(LogicalTimestamp.class)
            .register(Timestamped.class)
            .build());
    private static final int GET_FLOW_ENTRIES_TIMEOUT = 15; // seconds

    private final Logger log = LoggerFactory.getLogger(getClass());

    private final MessageSubject getDigestsSubject;
    private final MessageSubject getBucketSubject;
    private final MessageSubject backupSubject;
    private final MessageSubject getFlowsSubject;

    private final DeviceId deviceId;
    private final ClusterCommunicationService clusterCommunicator;
    private final ClusterService clusterService;
    private final DeviceService deviceService;
    private final LifecycleManager lifecycleManager;
    private final DeviceFlowTableService deviceFlowTableService;
    private final ScheduledExecutorService scheduler;
    private final Executor executor;
    private final NodeId localNodeId;

    private volatile DeviceReplicaInfo replicaInfo;
    private volatile long activeTerm;

    private final FlowRuleDatabaseService flowRuleDatabaseService;

    private final LifecycleEventListener lifecycleEventListener = new LifecycleEventListener() {
        @Override
        public void event(LifecycleEvent event) {
            executor.execute(() -> onLifecycleEvent(event));
        }
    };

    private final Map<Integer, Queue<Runnable>> flowTasks = Maps.newConcurrentMap();
    private final Map<BackupOperation, LogicalTimestamp> lastBackupTimes = Maps.newConcurrentMap();
    private final Set<BackupOperation> inFlightUpdates = Sets.newConcurrentHashSet();

    MongodbDeviceFlowTable(
            DeviceId deviceId,
            ClusterService clusterService,
            ClusterCommunicationService clusterCommunicator,
            DeviceFlowTableService deviceFlowTableService,
            LifecycleManager lifecycleManager,
            DeviceService deviceService,
            ScheduledExecutorService scheduler,
            FlowRuleDatabaseService flowRuleDatabaseService,
            Executor executor,
            long backupPeriod,
            long antiEntropyPeriod) {
        this.deviceId = deviceId;
        this.clusterCommunicator = clusterCommunicator;
        this.clusterService = clusterService;
        this.deviceFlowTableService = deviceFlowTableService;
        this.lifecycleManager = lifecycleManager;
        this.deviceService = deviceService;
        this.scheduler = scheduler;
        this.flowRuleDatabaseService = flowRuleDatabaseService;
        this.executor = executor;
        this.localNodeId = clusterService.getLocalNode().id();
        this.replicaInfo = lifecycleManager.getReplicaInfo();

        getDigestsSubject = new MessageSubject(String.format("flow-store-%s-digests", deviceId));
        getBucketSubject = new MessageSubject(String.format("flow-store-%s-bucket", deviceId));
        backupSubject = new MessageSubject(String.format("flow-store-%s-backup", deviceId));
        getFlowsSubject = new MessageSubject(String.format("flow-store-%s-flows", deviceId));

        addListeners();

        activateMaster(replicaInfo);
    }

    /**
     * Counts the flows in the table.
     *
     * @return the total number of flows in the table
     */
    public int count() {
        return Long.valueOf(flowRuleDatabaseService.countByDeviceId(deviceId)).intValue();
    }

    /**
     * Returns the flow entry for the given rule.
     *
     * @param rule the rule for which to lookup the flow entry
     * @return the flow entry for the given rule
     */
    public StoredFlowEntry getFlowEntry(FlowRule rule) {
        return (StoredFlowEntry) flowRuleDatabaseService.getFlowEntry(rule.deviceId(), rule.table(), rule.id());
    }

    /**
     * Returns the set of flow entries in the table.
     *
     * @return the set of flow entries in the table
     */
    public CompletableFuture<Iterable<FlowEntry>> getFlowEntries() {
        List<FlowEntry> flowEntries = flowRuleDatabaseService.getFlowEntries(deviceId);
        return CompletableFuture.completedFuture(Iterables.concat(flowEntries));
    }


    /**
     * Adds an entry to the table.
     *
     * @param rule the rule to add
     * @return a future to be completed once the rule has been added
     */
    public CompletableFuture<Void> add(FlowEntry rule) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        future.completeAsync(() -> {
            flowRuleDatabaseService.addFlowEntry(rule);
            return null;
        });
        return future;
    }

    /**
     * Updates an entry in the table.
     *
     * @param rule the rule to update
     * @return a future to be completed once the rule has been updated
     */
    public CompletableFuture<Void> update(FlowEntry rule) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        future.completeAsync(() -> {
            flowRuleDatabaseService.updateFlowEntryState(deviceId, rule.table(), rule.id(), rule.state());
            return null;
        });
        return future;
    }

    /**
     * Applies the given update function to the rule.
     *
     * @param rule     the rule to update
     * @param function the update function to apply
     * @param <T>      the result type
     * @return a future to be completed with the update result or {@code null} if the rule was not updated
     */
    public <T> CompletableFuture<T> update(FlowRule rule, Function<StoredFlowEntry, T> function) {
        CompletableFuture<T> future = new CompletableFuture<>();
        AtomicReference<T> resultRef = new AtomicReference<>();

        DefaultFlowEntry flowEntry = new DefaultFlowEntry(rule);
        if (flowRuleDatabaseService.updateFlowEntryState(deviceId, rule.table(), rule.id(), flowEntry.state()) > 0) {
            FlowEntry.FlowEntryState oldState = flowEntry.state();
            //callback apply
            T result = function.apply(flowEntry);
            FlowEntry.FlowEntryState newState = flowEntry.state();
            if (!Objects.equals(newState, oldState)) {
                //apply之后状态变化了，将新的状态刷新到数据库
                flowRuleDatabaseService.updateFlowEntryState(deviceId, rule.table(), rule.id(), newState);
            }
            if (result != null) {
                resultRef.set(result);
            }
        }
        future.complete(resultRef.get());
        return future;
    }

    /**
     * Removes an entry from the table.
     *
     * @param rule the rule to remove
     * @return a future to be completed once the rule has been removed
     */
    public CompletableFuture<FlowEntry> remove(FlowEntry rule) {
        CompletableFuture<FlowEntry> future = new CompletableFuture<>();
        future.complete(flowRuleDatabaseService.removeFlowEntry(rule));
        return future;
    }


    /**
     * Synchronizes flows from the previous master or backups.
     *
     * @param prevReplicaInfo the previous replica info
     * @param newReplicaInfo  the new replica info
     */
    private void syncFlows(DeviceReplicaInfo prevReplicaInfo, DeviceReplicaInfo newReplicaInfo) {
        activateMaster(newReplicaInfo);

    }


    /**
     * Activates the new master term.
     *
     * @param replicaInfo the new replica info
     */
    private void activateMaster(DeviceReplicaInfo replicaInfo) {
        if (replicaInfo.isMaster(localNodeId)) {
            log.debug("Activating term {} for device {}", replicaInfo.term(), deviceId);
            lifecycleManager.activate(replicaInfo.term());
            activeTerm = replicaInfo.term();
        }
    }


    /**
     * Handles a lifecycle event.
     */
    private void onLifecycleEvent(LifecycleEvent event) {
        log.debug("Received lifecycle event for device {}: {}", deviceId, event);
        switch (event.type()) {
            case TERM_START:
                startTerm(event.subject());
                break;
            case TERM_ACTIVE:
                activateTerm(event.subject());
                deviceFlowTableService.notify(new DeviceFlowTableEvent(DeviceFlowTableEvent.Type.ACTIVED, deviceId));
                break;
            case TERM_UPDATE:
                updateTerm(event.subject());
                break;
            default:
                break;
        }
    }

    /**
     * Handles a replica change at the start of a new term.
     */
    private void startTerm(DeviceReplicaInfo replicaInfo) {
        DeviceReplicaInfo oldReplicaInfo = this.replicaInfo;
        this.replicaInfo = replicaInfo;
        if (replicaInfo.isMaster(localNodeId)) {
            log.info("Synchronizing device {} flows for term {}", deviceId, replicaInfo.term());
            syncFlows(oldReplicaInfo, replicaInfo);
        }
    }

    /**
     * Handles the activation of a term.
     */
    private void activateTerm(DeviceReplicaInfo replicaInfo) {
        if (replicaInfo.term() < this.replicaInfo.term()) {
            return;
        }
        if (replicaInfo.term() > this.replicaInfo.term()) {
            this.replicaInfo = replicaInfo;
        }

        activeTerm = replicaInfo.term();
    }

    /**
     * Handles an update to a term.
     */
    private void updateTerm(DeviceReplicaInfo replicaInfo) {
        DeviceReplicaInfo oldReplicaInfo = this.replicaInfo;
        if (oldReplicaInfo != null && replicaInfo.term() == oldReplicaInfo.term()) {
            this.replicaInfo = replicaInfo;
        }
    }

    /**
     * Adds internal event listeners.
     */
    private void addListeners() {
        lifecycleManager.addListener(lifecycleEventListener);
    }

    /**
     * Removes internal event listeners.
     */
    private void removeListeners() {
        lifecycleManager.removeListener(lifecycleEventListener);
    }

    /**
     * Purges the flow table.
     */
    public void purge() {
        flowTasks.clear();
        flowRuleDatabaseService.dropByDeviceId(deviceId);
        lastBackupTimes.clear();
        inFlightUpdates.clear();
    }

    /**
     * Purges the flows with the given application id.
     *
     * @param appId the application id
     * @return a future to be completed once flow rules with given application
     * id have been purged on all buckets
     */
    public CompletableFuture<Void> purge(ApplicationId appId) {
        DeviceReplicaInfo replicaInfo = lifecycleManager.getReplicaInfo();
        if (!replicaInfo.isMaster(localNodeId)) {
            return Tools.exceptionalFuture(new IllegalStateException());
        }

        // If the master's term is not currently active (has not been synchronized
        // with prior replicas), enqueue the changes to be executed once the master
        // has been synchronized.
        final long term = replicaInfo.term();
        List<CompletableFuture<Void>> completablePurges = Lists.newArrayList();
        if (activeTerm < term) {
            log.debug("Enqueueing operations for device {}", deviceId);
        } else {
            CompletableFuture<Void> future = new CompletableFuture<>();
            completablePurges.add(future);
            future.complete(flowRuleDatabaseService.removeFlowEntryByAppid(deviceId, appId));
        }
        return CompletableFuture.allOf(completablePurges.toArray(new CompletableFuture[0]));
    }

    /**
     * Closes the device flow table.
     */
    public void close() {
        removeListeners();
        lifecycleManager.close();
    }
}
