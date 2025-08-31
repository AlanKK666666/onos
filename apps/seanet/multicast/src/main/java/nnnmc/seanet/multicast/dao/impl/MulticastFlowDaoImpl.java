package nnnmc.seanet.multicast.dao.impl;


import nnnmc.seanet.multicast.bean.DeviceSeaId;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.MulticastTable;
import nnnmc.seanet.multicast.dao.MulticastFlowDao;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ip6Address;
import org.onlab.util.KryoNamespace;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.Serializer;
import org.onosproject.store.service.redis.RedisCodec;
import org.redisson.api.RLocalCachedMap;
import org.redisson.api.RedissonClient;
import org.redisson.api.options.LocalCachedMapOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class MulticastFlowDaoImpl implements MulticastFlowDao {
    private static final Logger log = LoggerFactory.getLogger(MulticastFlowDaoImpl.class);
    protected IKeyValueStore keyValueStore;

    // index,isp int
    private Map<DeviceId, Map<Ip6Address, Pair<Long, Integer>>> table2IndexMap = new ConcurrentHashMap<>();


    private MulticastFlowDaoImpl() {
    }

    private static class SingleTonHolder {
        private static final MulticastFlowDaoImpl INSTANCE = new MulticastFlowDaoImpl();
    }

    public static MulticastFlowDaoImpl getInstance() {
        return MulticastFlowDaoImpl.SingleTonHolder.INSTANCE;
    }

    public static MulticastFlowDao init(IKeyValueStore keyValueStore) {
        MulticastFlowDaoImpl instance = getInstance();
        instance.keyValueStore = keyValueStore;
        initCacheMap();
        return instance;
    }

    private static void initCacheMap() {
        MulticastFlowDaoImpl instance = getInstance();

        if (Objects.isNull(instance.keyValueStore)) {
            log.warn("redisManager is null");
            return;
        }

        RedissonClient redissonClient = instance.keyValueStore;

        String flowIndexKey = MulticastTable.MULTICAST_FLOW_INDEX_KEY;

        KryoNamespace.Builder serializerBuilder = KryoNamespace.newBuilder().register(KryoNamespaces.API)
                .register(DeviceId.class)
                .register(Ip6Address.class)
                .register(Pair.class)
                .register(ImmutablePair.class);
        Serializer serializer = Serializer.using(serializerBuilder.build());

        LocalCachedMapOptions<DeviceId, Map<Ip6Address, Pair<Long, Integer>>> options = LocalCachedMapOptions.name(flowIndexKey);
        options.codec(new RedisCodec(serializer));

        instance.table2IndexMap = redissonClient.getLocalCachedMap(options);

        log.info("init table2IndexMap with redissonMap");
    }

    @Override
    public Optional<Pair<Long, Integer>> getTable2Index(DeviceId deviceId, Ip6Address ip) {
        Map<Ip6Address, Pair<Long, Integer>> indexMap = getIpIndexMap(deviceId);
        if (MapUtils.isEmpty(indexMap)) {
            return Optional.empty();
        }
        return Optional.ofNullable(indexMap.get(ip));
    }

    private Map<Ip6Address, Pair<Long, Integer>> getIpIndexMap(DeviceId deviceId) {
        Map<Ip6Address, Pair<Long, Integer>> indexMap = null;
        if (table2IndexMap instanceof RLocalCachedMap) {
            RLocalCachedMap<DeviceId, Map<Ip6Address, Pair<Long, Integer>>> redissonCacheMap
                    = (RLocalCachedMap<DeviceId, Map<Ip6Address, Pair<Long, Integer>>>) table2IndexMap;

            Map<DeviceId, Map<Ip6Address, Pair<Long, Integer>>> cachedMap = redissonCacheMap.getCachedMap();
            indexMap = cachedMap.get(deviceId);
        } else {
            indexMap = table2IndexMap.get(deviceId);
        }
        return indexMap;
    }

    @Override
    public long addTable2Index(long index, DeviceId deviceId, Ip6Address ip, Device.ISPType ispType) {
        addTable2Index(index, deviceId, ip, ispType.typeCode());
        return index;
    }

    @Override
    public long addTable2Index(long index, DeviceId deviceId, Ip6Address ip, int ispType) {
        if (Objects.nonNull(keyValueStore)) {
            table2IndexMap.compute(deviceId, (key, value) -> {
                if (Objects.isNull(value)) {
                    Map<Ip6Address, Pair<Long, Integer>> ipIndexMap = new ConcurrentHashMap<>();
                    ipIndexMap.put(ip, Pair.of(index, ispType));
                    return ipIndexMap;
                }
                value.put(ip, Pair.of(index, ispType));
                return value;
            });
        } else {
            table2IndexMap.computeIfAbsent(deviceId, key -> new ConcurrentHashMap<>())
                    .put(ip, Pair.of(index, ispType));
        }
        return index;
    }

    @Override
    public void removeTable2Ip(DeviceId deviceId) {
        table2IndexMap.remove(deviceId);
    }

    @Override
    public Optional<Pair<Long, Integer>> removeTable2Ip(DeviceId deviceId, Ip6Address ip) {
        final Pair<Long, Integer>[] result = new ImmutablePair[]{null};
        if (table2IndexMap instanceof RLocalCachedMap) {
            table2IndexMap.computeIfPresent(deviceId, (key, map) -> {
                result[0] = map.remove(ip);
                return map;
            });
        } else {
            Map<Ip6Address, Pair<Long, Integer>> ipIndexMap = table2IndexMap.get(deviceId);
            if (MapUtils.isEmpty(ipIndexMap)) {
                return Optional.empty();
            }
            result[0] = ipIndexMap.remove(ip);
        }
        return Optional.ofNullable(result[0]);
    }
}
