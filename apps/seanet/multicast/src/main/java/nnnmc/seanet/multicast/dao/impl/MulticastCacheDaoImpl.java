package nnnmc.seanet.multicast.dao.impl;


import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.DeviceSeaId;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.constant.MulticastTable;
import nnnmc.seanet.multicast.dao.MulticastDao;
import nnnmc.seanet.multicast.listener.ConfigCreateListener;
import nnnmc.seanet.multicast.listener.ConfigUpdateListener;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.onlab.util.KryoNamespace;
import org.onosproject.db.IDatabase;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.net.DeviceId;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.Serializer;
import org.onosproject.store.service.redis.RedisCodec;
import org.redisson.api.RMapCache;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;


/**
 * 持久化层，提供数据的增删查改功能
 */
public class MulticastCacheDaoImpl implements MulticastDao {
    private static final Logger log = LoggerFactory.getLogger(MulticastCacheDaoImpl.class);

    protected IDatabase database;
    protected IKeyValueStore keyValueStore;
    protected Map<DeviceSeaId, MulticastSeaIdInfo> deviceSeaIdInfoMap = new ConcurrentHashMap<>();
    protected Map<String, String> multicastConfigMap = new ConcurrentHashMap<>();
    protected int createListenerId;
    protected int updateListenerId;

    private MulticastCacheDaoImpl() {
    }

    private static class SingleTonHolder {
        private static final MulticastCacheDaoImpl INSTANCE = new MulticastCacheDaoImpl();
    }

    public static MulticastCacheDaoImpl getInstance() {
        return MulticastCacheDaoImpl.SingleTonHolder.INSTANCE;
    }

    public static MulticastDao init(IDatabase database, IKeyValueStore keyValueStore) {
        MulticastCacheDaoImpl instance = getInstance();
        instance.database = database;
        instance.keyValueStore = keyValueStore;
        initConfigMap();
        return instance;
    }

    public static void destroy() {
        Map<String, String> configMap = getInstance().multicastConfigMap;
        if (configMap instanceof RMapCache) {
            log.info("remove listener:{} {}", getInstance().createListenerId, getInstance().updateListenerId);
            ((RMapCache<String, String>) configMap).removeListener(getInstance().createListenerId);
            ((RMapCache<String, String>) configMap).removeListener(getInstance().updateListenerId);
        }
    }

    private static void initConfigMap() {
        MulticastCacheDaoImpl instance = getInstance();

        if (Objects.isNull(instance.keyValueStore)) {
            log.warn("redisManager is null");
            return;
        }

        RedissonClient redissonClient = instance.keyValueStore;
        RMapCache<String, String> map = redissonClient.getMapCache(MulticastTable.MULTICAST_CONFIG_KEY,
                new RedisCodec(Serializer.using(KryoNamespaces.API)));
        instance.createListenerId = map.addListener(new ConfigCreateListener());
        instance.updateListenerId = map.addListener(new ConfigUpdateListener());
        instance.multicastConfigMap = map;
    }

    public void clearAllSeaIdInfo() {
        deviceSeaIdInfoMap.clear();
    }

    @Override
    public Collection<MulticastSeaIdInfo> queryAllSeaIdInfo() {
        return deviceSeaIdInfoMap.values();
    }

    @Override
    public Collection<MulticastSeaIdInfo> queryAllSeaIdInfo(DeviceId deviceId) {
        return queryAllSeaIdInfo()
                .stream().filter(Objects::nonNull)
                .filter(seaIdInfo -> seaIdInfo.getDeviceId().equals(deviceId))
                .collect(Collectors.toList());
    }

    @Override
    public MulticastSeaIdInfo querySeaIdInfo(DeviceId deviceId, SeaId seaId) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId)) {
            log.warn("param invalid");
            return null;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        return deviceSeaIdInfoMap.get(deviceSeaId);
    }


    @Override
    public boolean updateMulticastState(DeviceId deviceId, SeaId seaId, MulticastState newState, MulticastState originState) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(newState)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        final boolean[] result = {false};
        deviceSeaIdInfoMap.computeIfPresent(deviceSeaId, (deviceSeaIdKey, seaIdInfo) -> {
            MulticastState currentState = seaIdInfo.getMulticastState();
            if ((Objects.isNull(originState) && !Objects.equals(currentState, newState))
                    || (Objects.equals(originState, currentState) && !Objects.equals(newState, originState))) {
                result[0] = true;
                log.trace("update multicastState, deviceId:{}, seaId:{}, originState:{}, newState:{}",
                        deviceId, seaId, currentState, newState);
                seaIdInfo.setMulticastState(newState);
            }
            return seaIdInfo;
        });
        log.debug("update multicastState:{} {} newState:{}", result[0], deviceSeaId, newState);
        return result[0];
    }

    @Override
    public boolean updateTreeLevel(DeviceId deviceId, SeaId seaId, int treeLevel) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);

        final boolean[] result = {false};
        deviceSeaIdInfoMap.computeIfPresent(deviceSeaId, (deviceSeaIdKey, seaIdInfo) -> {
            if (seaIdInfo.getTreeLevel() != treeLevel) {
                result[0] = true;
                seaIdInfo.setTreeLevel(treeLevel);
            }
            return seaIdInfo;
        });
        return result[0];
    }

    @Override
    public boolean addSeaIdInfo(MulticastSeaIdInfo seaIdInfo) {
        if (!MsgUtil.checkSeaIdValid(seaIdInfo)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId());
        MulticastSeaIdInfo oldValue = deviceSeaIdInfoMap.putIfAbsent(deviceSeaId, seaIdInfo);

        boolean result = Objects.isNull(oldValue);
        if (Objects.nonNull(oldValue)) {
            log.warn("exist this seaIdInfo:{}", oldValue);
            return false;
        }
        log.debug("addSeaIdInfo:{} {}", result, seaIdInfo);
        return result;
    }


    @Override
    public boolean updateSeaIdInfo(MulticastSeaIdInfo seaIdInfo) {
        if (!MsgUtil.checkSeaIdValid(seaIdInfo)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId());
        deviceSeaIdInfoMap.put(deviceSeaId, seaIdInfo);
        return true;
    }

    @Override
    public boolean removeSeaIdInfo(DeviceId deviceId, SeaId seaId) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        MulticastSeaIdInfo oldValue = deviceSeaIdInfoMap.remove(deviceSeaId);
        return Objects.nonNull(oldValue);
    }

    @Override
    public void removeSeaIdInfoCache(DeviceId deviceId) {
        if (Objects.isNull(deviceId)) {
            log.warn("param invalid");
            return;
        }
        for (Map.Entry<DeviceSeaId, MulticastSeaIdInfo> seaIdInfoEntry : deviceSeaIdInfoMap.entrySet()) {
            DeviceSeaId deviceSeaId = seaIdInfoEntry.getKey();
            if (Objects.equals(deviceId, deviceSeaId.getDeviceId())) {
                deviceSeaIdInfoMap.remove(deviceSeaId);
            }
        }
    }

    @Override
    public boolean updateUpStream(DeviceId deviceId, SeaId seaId, MulticastNode upStream) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(upStream)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        final boolean[] result = {false};
        deviceSeaIdInfoMap.computeIfPresent(deviceSeaId, (currentDeviceSeaId, seaIdInfo) -> {
            if (!Objects.equals(seaIdInfo.getUpStreamNode(), upStream)) {
                seaIdInfo.setUpStreamNode(upStream);
                result[0] = true;
            }
            return seaIdInfo;
        });
        return result[0];
    }

    @Override
    public boolean addDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(downStream)
                || Objects.isNull(downStream.getDownStreamNode())) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        final boolean[] result = {false};
        deviceSeaIdInfoMap.computeIfPresent(deviceSeaId, (currentDeviceSeaId, seaIdInfo) -> {
            result[0] = seaIdInfo.addDownStream(downStream);
            return seaIdInfo;
        });
        log.debug("addDownStream:{} {} {}", result[0], deviceSeaId, downStream);
        return result[0];
    }

    @Override
    public boolean removeDownStream(DeviceId deviceId, SeaId seaId, MulticastNode downStreamNode) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(downStreamNode)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        final boolean[] result = {false};
        deviceSeaIdInfoMap.computeIfPresent(deviceSeaId, (currentDeviceSeaId, seaIdInfo) -> {
            result[0] = seaIdInfo.removeDownStream(downStreamNode);
            return seaIdInfo;
        });
        log.debug("removeDownStream:{} {} {}", result[0], deviceSeaId, downStreamNode);
        return result[0];
    }

    @Override
    public boolean updateDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(downStream)
                || Objects.isNull(downStream.getDownStreamNode())) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        final boolean[] result = {false};
        deviceSeaIdInfoMap.computeIfPresent(deviceSeaId, (currentDeviceSeaId, seaIdInfo) -> {
            result[0] = seaIdInfo.updateDownStream(downStream);
            return seaIdInfo;
        });
        return result[0];
    }

    @Override
    public boolean updateDownStreamTimeout(DeviceId deviceId, SeaId seaId, MulticastNode downStreamNode) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(downStreamNode)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        final boolean[] result = {false};
        deviceSeaIdInfoMap.computeIfPresent(deviceSeaId, (currentDeviceSeaId, seaIdInfo) -> {
            result[0] = seaIdInfo.updateDownStreamTimeout(downStreamNode);
            return seaIdInfo;
        });
        return result[0];
    }

    @Override
    public boolean updateHeartbeatSendTime(DeviceId deviceId, SeaId seaId) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId)) {
            log.warn("param invalid");
            return false;
        }
        DeviceSeaId deviceSeaId = DeviceSeaId.valueOf(deviceId, seaId);
        final boolean[] result = {false};

        deviceSeaIdInfoMap.computeIfPresent(deviceSeaId, (currentDeviceSeaId, seaIdInfo) -> {
            seaIdInfo.setHeartbeatSendTime(new Date());
            result[0] = true;
            return seaIdInfo;
        });

        return result[0];
    }

    @Override
    public void saveConfig(String key, String value) {
        multicastConfigMap.put(key, value);
    }

    @Override
    public void loadConfig() {
        loadMulticastConfig();
    }

    private void loadMulticastConfig() {
        if (Objects.isNull(keyValueStore)) {
            return;
        }
        String sourcePeConfig = multicastConfigMap.get(OsgiPropertyConstants.sourcePE);
        log.info("query source config:{}", sourcePeConfig);
        AppConfig.parseMulticastConfig(AppConfig.getMulticastNode(sourcePeConfig));
    }
}
