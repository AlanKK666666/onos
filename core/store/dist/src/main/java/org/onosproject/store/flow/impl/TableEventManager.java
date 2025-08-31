package org.onosproject.store.flow.impl;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowTableEventService;
import org.onosproject.store.flow.ReplicaInfo;
import org.onosproject.store.flow.ReplicaInfoEvent;
import org.onosproject.store.flow.ReplicaInfoEventListener;
import org.onosproject.store.flow.ReplicaInfoService;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * TableEventManager
 *
 * @author puhaiyang
 */
@Component(
        immediate = true,
        service = FlowTableEventService.class,
        enabled = true
)
public class TableEventManager implements FlowTableEventService, ReplicaInfoEventListener {
    private final Logger log = LoggerFactory.getLogger(TableEventManager.class);
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ReplicaInfoService replicaInfoManager;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;

    @Activate
    public void activate() {
        replicaInfoManager.addListener(this);
        log.info("stated");
    }

    @Deactivate
    public void deactivate() {
        log.info("stopped");
    }

    @Override
    public void event(ReplicaInfoEvent event) {
        log.info("ReplicaInfoEvent event={}", event);
        if (event.type() == ReplicaInfoEvent.Type.MASTER_CHANGED) {
            DeviceId deviceId = event.subject();
            onReplicaInfoChange(deviceId, event.replicaInfo());
        }
    }

    /**
     * Handles a replica info change event.
     *
     * @param replicaInfo the updated replica info
     */
    private synchronized void onReplicaInfoChange(DeviceId deviceId, ReplicaInfo replicaInfo) {
        if (replicaInfo.master().isPresent()) {
            log.info("replicaInfoChanged,deviceId={},newInfo={}", deviceId, replicaInfo);
            deviceFlowTableService.notify(new DeviceFlowTableEvent(DeviceFlowTableEvent.Type.ACTIVED, deviceId));
        }
    }
}
