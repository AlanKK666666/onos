package org.onosproject.store.region.impl;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.util.Identifier;
import org.onosproject.cluster.NodeId;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.net.Annotations;
import org.onosproject.net.DeviceId;
import org.onosproject.net.region.DefaultRegion;
import org.onosproject.net.region.Region;
import org.onosproject.net.region.RegionEvent;
import org.onosproject.net.region.RegionId;
import org.onosproject.net.region.RegionStore;
import org.onosproject.net.region.RegionStoreDelegate;
import org.onosproject.store.AbstractStore;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.Serializer;
import org.onosproject.store.service.StorageService;
import org.onosproject.store.service.redis.RedisCodec;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.redisson.api.RMapCache;
import org.redisson.api.map.event.EntryCreatedListener;
import org.redisson.api.map.event.EntryEvent;
import org.redisson.api.map.event.EntryRemovedListener;
import org.redisson.api.map.event.EntryUpdatedListener;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static com.google.common.base.Preconditions.checkArgument;
import static org.onlab.util.Tools.nullIsNotFound;
import static org.onosproject.net.region.RegionEvent.Type.REGION_ADDED;
import static org.onosproject.net.region.RegionEvent.Type.REGION_MEMBERSHIP_CHANGED;
import static org.onosproject.net.region.RegionEvent.Type.REGION_REMOVED;
import static org.onosproject.net.region.RegionEvent.Type.REGION_UPDATED;
import static org.slf4j.LoggerFactory.getLogger;

/**
 * <pre>
 * 区域信息存储到redis中
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
@Component(immediate = true, service = RegionStore.class)
public class RedisRegionStore extends AbstractStore<RegionEvent, RegionStoreDelegate> implements RegionStore{


    private static final String NO_REGION = "Region does not exist";
    private static final String DUPLICATE_REGION = "Region already exists";

    private final Logger log = getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected StorageService storageService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IKeyValueStore keyValueStore;

    private RMapCache<RegionId, Region> regionsRepo;
    private Map<RegionId, Region> regionsById;

    private RMapCache<RegionId, Set<DeviceId>> membershipRepo;
    private Map<RegionId, Set<DeviceId>> regionDevices;

    private Map<DeviceId, Region> regionsByDevice = new HashMap<>();

    @Activate
    protected void activate() {
        Serializer serializer =
                Serializer.using(Arrays.asList(KryoNamespaces.API),
                        Identifier.class);

        regionsRepo = keyValueStore.getMapCache("core:onos-region", new RedisCodec(serializer));
        membershipRepo = keyValueStore.getMapCache("core:onos-region-devices", new RedisCodec(serializer));
        addListeners();
        loadRegionsAndMembership();
        log.info("Started");
    }

    @Deactivate
    protected void deactivate() {
        regionsByDevice.clear();
        log.info("Stopped");
    }

    private void loadRegionsAndMembership() {
        regionsById = new ConcurrentHashMap<>();
        regionsById.putAll(regionsRepo);
        regionDevices = new HashMap<>();
        regionDevices.putAll(membershipRepo);

        regionDevices.forEach((regionId, devs) -> {
            Region region = regionsById.get(regionId);
            if (CollectionUtils.isNotEmpty(devs)) {
                devs.forEach(deviceId -> {
                    regionsByDevice.put(deviceId, region);
                });
            }
        });
    }

    @Override
    public Set<Region> getRegions() {
        return ImmutableSet.copyOf(regionsById.values());
    }

    @Override
    public Region getRegion(RegionId regionId) {
        return nullIsNotFound(regionsById.get(regionId), NO_REGION);
    }

    @Override
    public Region getRegionForDevice(DeviceId deviceId) {
        return regionsByDevice.get(deviceId);
    }

    @Override
    public Set<DeviceId> getRegionDevices(RegionId regionId) {
        Set<DeviceId> deviceIds = regionDevices.get(regionId);
        return deviceIds != null ? ImmutableSet.copyOf(deviceIds) : ImmutableSet.of();
    }

    @Override
    public Region createRegion(RegionId regionId, String name, Region.Type type,
                               Annotations annots, List<Set<NodeId>> masterNodeIds) {
        Region oldRegion = regionsRepo.get(regionId);
        checkArgument(oldRegion == null, DUPLICATE_REGION);
        Region region = new DefaultRegion(regionId, name, type, annots, masterNodeIds);
        regionsRepo.put(regionId, region);
        regionsById.put(regionId, region);
        return region;
    }

    @Override
    public Region updateRegion(RegionId regionId, String name, Region.Type type,
                               Annotations annots, List<Set<NodeId>> masterNodeIds) {
        Region region = regionsRepo.get(regionId);
        nullIsNotFound(region, NO_REGION);
        region = new DefaultRegion(regionId, name, type, annots, masterNodeIds);
        regionsRepo.put(regionId, region);
        regionsById.put(regionId, region);
        return region;
    }

    @Override
    public void removeRegion(RegionId regionId) {
        regionsRepo.remove(regionId);
        regionsById.remove(regionId);
        membershipRepo.remove(regionId);
        Set<DeviceId> devs = regionDevices.remove(regionId);
        if (CollectionUtils.isNotEmpty(devs)) {
            devs.forEach(deviceId -> {
                regionsByDevice.remove(deviceId);
            });
        }
    }

    @Override
    public void addDevices(RegionId regionId, Collection<DeviceId> deviceIds) {
        // Devices can only be a member in one region.  Remove the device if it
        // belongs to a different region than the region for which we are
        // attempting to add it.
        for (DeviceId deviceId : deviceIds) {
            Region region = getRegionForDevice(deviceId);
            if ((region != null) && (!regionId.id().equals(region.id().id()))) {
                Set<DeviceId> deviceIdSet1 = ImmutableSet.of(deviceId);
                removeDevices(region.id(), deviceIdSet1);
            }
        }

        membershipRepo.compute(regionId, (id, existingDevices) -> {
            if (existingDevices == null) {
                return ImmutableSet.copyOf(deviceIds);
            } else if (!existingDevices.containsAll(deviceIds)) {
                return ImmutableSet.<DeviceId>builder()
                        .addAll(existingDevices)
                        .addAll(deviceIds)
                        .build();
            } else {
                return existingDevices;
            }
        });

        regionDevices.compute(regionId, (id, existingDevices) -> {
            if (existingDevices == null) {
                return ImmutableSet.copyOf(deviceIds);
            } else if (!existingDevices.containsAll(deviceIds)) {
                return ImmutableSet.<DeviceId>builder()
                        .addAll(existingDevices)
                        .addAll(deviceIds)
                        .build();
            } else {
                return existingDevices;
            }
        });

        Region region = regionsById.get(regionId);
        deviceIds.forEach(deviceId -> regionsByDevice.put(deviceId, region));
    }

    @Override
    public void removeDevices(RegionId regionId, Collection<DeviceId> deviceIds) {
        membershipRepo.compute(regionId, (id, existingDevices) -> {
            if (existingDevices == null || existingDevices.isEmpty()) {
                return ImmutableSet.of();
            } else {
                return ImmutableSet.<DeviceId>builder()
                        .addAll(Sets.difference(existingDevices,
                                ImmutableSet.copyOf(deviceIds)))
                        .build();
            }
        });

        regionDevices.compute(regionId, (id, existingDevices) -> {
            if (existingDevices == null || existingDevices.isEmpty()) {
                return ImmutableSet.of();
            } else {
                return ImmutableSet.<DeviceId>builder()
                        .addAll(Sets.difference(existingDevices,
                                ImmutableSet.copyOf(deviceIds)))
                        .build();
            }
        });

        deviceIds.forEach(deviceId -> regionsByDevice.remove(deviceId));
    }

    private void addListeners() {
        regionsRepo.addListener(new EntryCreatedListener<RegionId, Region>() {
            @Override
            public void onCreated(EntryEvent<RegionId, Region> entryEvent) {
                notifyDelegate(new RegionEvent(REGION_ADDED, entryEvent.getValue()));
            }
        });
        regionsRepo.addListener(new EntryUpdatedListener<RegionId, Region>() {
            @Override
            public void onUpdated(EntryEvent<RegionId, Region> entryEvent) {
                notifyDelegate(new RegionEvent(REGION_UPDATED, entryEvent.getValue()));
            }
        });
        regionsRepo.addListener(new EntryRemovedListener<RegionId, Region>() {
            @Override
            public void onRemoved(EntryEvent<RegionId, Region> entryEvent) {
                notifyDelegate(new RegionEvent(REGION_REMOVED, entryEvent.getValue()));
            }
        });

        membershipRepo.addListener(new EntryCreatedListener<RegionId, Set<DeviceId>>() {
            @Override
            public void onCreated(EntryEvent<RegionId, Set<DeviceId>> entryEvent) {
                Region region = regionsById.get(entryEvent.getKey());
                notifyDelegate(new RegionEvent(REGION_MEMBERSHIP_CHANGED, region, entryEvent.getValue()));
            }
        });
        membershipRepo.addListener(new EntryUpdatedListener<RegionId, Set<DeviceId>>() {
            @Override
            public void onUpdated(EntryEvent<RegionId, Set<DeviceId>> entryEvent) {
                Region region = regionsById.get(entryEvent.getKey());
                notifyDelegate(new RegionEvent(REGION_MEMBERSHIP_CHANGED, region, entryEvent.getValue()));
            }
        });
    }
}
