package nnnmc.seanet.controller.multipath.dao;

import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.MiddleNodeResolve;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.seaep.SeaepInfo;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 多路径数据库接口，查询设备配置的权重信息
 *
 * @author fany
 * @since 2024/05/21
 **/
public class MultipathDbService {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathDbService.class);

    private IDatabase databaseApi;

    // relay node table info
    private static final String DEVICE_RELAY_TABLE = "multipath_relay_device";

    private static final String TABLE_FIELD_DEVICE_ID = "deviceId";
    private static final String TABLE_FIELD_SEAID = "SEAID";

    // middle node resolve config
    private static final String TABLE_MIDDLE_NODE_RESOLVE = "multipath_middle_node_resolve";

    private static final String TABLE_FIELD_SOURCE_DST_PE = "sourceDstPe";
    private static final String TABLE_FIELD_SEAEP_LEVEL1_NA = "seaepLevel1Na";
    private static final String TABLE_FIELD_SEAEP_LEVEL1_PORT = "seaepLevel1Port";

    // cli (rtt, loss rate) config
    private static final String TABLE_CLI_CONFIG = "multipath_cli_config";

    private static final String TABLE_FIELD_RTT = "rtt";
    private static final String TABLE_FIELD_LOSS_RATE = "lossRate";

    /**
     * 数据库接口单例
     * @param database  数据库接口
     * @return  实例
     */
    public static MultipathDbService init(IDatabase database) {
        MultipathDbService instance = getInstance();
        instance.databaseApi = database;
        return instance;
    }

    private static class MultipathDbServiceHolder {
        private static final MultipathDbService INSTANCE = new MultipathDbService();
    }

    public static MultipathDbService getInstance() {
        return MultipathDbServiceHolder.INSTANCE;
    }

    /**
     * 持久化存储中继节点信息
     *
     * @param deviceIdStr   设备ID
     * @param seaId         一组辅助seaId
     * @return  true-存储成功；false-存储失败
     */
    public boolean addRelayDevice(String deviceIdStr, String seaId) {
        if (StringUtils.isEmpty(seaId) || StringUtils.isEmpty(deviceIdStr)) {
            LOGGER.error("seaId or deviceId is empty when add relay device");
            return false;
        }
        String seaIdStr = getRelayDeviceSeaIdInfo(deviceIdStr);
        if (StringUtils.isNotEmpty(seaIdStr)) {
            return updateRelayDevice(deviceIdStr, seaId);
        }
        Map<String, Object> insert = new HashMap<>();
        insert.put(TABLE_FIELD_DEVICE_ID, deviceIdStr);
        insert.put(TABLE_FIELD_SEAID, seaId);
        return databaseApi.insert(DEVICE_RELAY_TABLE, insert);
    }

    /**
     * 更新中继设备信息
     *
     * @param deviceIdStr  设备Id字符串
     * @param seaId        辅助seaId
     * @return  更新结果
     */
    public boolean updateRelayDevice(String deviceIdStr, String seaId) {
        if (StringUtils.isEmpty(seaId) || StringUtils.isEmpty(deviceIdStr)) {
            LOGGER.error("seaId or deviceId is empty when update relay device");
            return false;
        }
        Map<String, Object> filter = new HashMap<>();
        filter.put(TABLE_FIELD_DEVICE_ID, deviceIdStr);
        Map<String, Object> update = new HashMap<>();
        update.put(TABLE_FIELD_SEAID, seaId);
        long ret = databaseApi.update(DEVICE_RELAY_TABLE, filter, update);
        return ret > 0;
    }

    /**
     * 获取所有中继设备信息
     *
     * @return  返回K-V结构，K-DeviceId；V-一组SeaId字符串
     */
    public Map<String, String> getAllRelayDevice() {
        Map<String, String> result = new ConcurrentHashMap<>();
        List<Map<String, Object>> ret = databaseApi.query(DEVICE_RELAY_TABLE, null);
        if (CollectionUtils.isNotEmpty(ret)) {
            for (Map<String, Object> collection : ret) {
                result.put(String.valueOf(collection.get(TABLE_FIELD_DEVICE_ID)),
                        String.valueOf(collection.get(TABLE_FIELD_SEAID)));
            }
        }
        return result;
    }

    public long deleteAllRelayDevice() {
        Map<String, Object> filter = new HashMap<>();
        return databaseApi.delete(DEVICE_RELAY_TABLE, filter);
    }

    /**
     * 删除指定设备的中继节点信息
     *
     * @param deviceId 设备ID
     * @return 删除的数量
     */
    public long deleteRelayDevice(DeviceId deviceId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(TABLE_FIELD_DEVICE_ID, deviceId.toString());
        return databaseApi.delete(DEVICE_RELAY_TABLE, filter);
    }

    /**
     * 获取中继设备SeaId信息，如果不存在，则返回空字符
     *
     * @return  设备配置的中继信息，如果不存在就返回空字符串
     */
    public String getRelayDeviceSeaIdInfo(String deviceId) {
        Map<String, Object> query = new HashMap<>();
        query.put(TABLE_FIELD_DEVICE_ID, deviceId);
        List<Map<String, Object>> result = databaseApi.query(DEVICE_RELAY_TABLE, query);
        if (CollectionUtils.isNotEmpty(result)) {
            Map<String, Object> retMap = result.get(0);
            return String.valueOf(retMap.get(TABLE_FIELD_SEAID));
        }
        return "";
    }

    /**
     * 添加多路径源目的PE间解析配置
     *
     * @param sourceDstPe         逗号分割的源目的PE
     * @param seaepLevel1NaStr    C1解析地址
     * @param seaepLevel1PortStr  C1解析端口
     */
    public boolean addMiddleNodeResolveConfig(String sourceDstPe, String seaepLevel1NaStr, String seaepLevel1PortStr) {
        if (StringUtils.isEmpty(sourceDstPe)
                || StringUtils.isEmpty(seaepLevel1NaStr)
                || StringUtils.isEmpty(seaepLevel1PortStr)) {
            LOGGER.error("add resolve config para is null");
            return false;
        }

        MiddleNodeResolve middleNodeResolve = getMiddleNodeResolveConfig(sourceDstPe);
        if (!Objects.isNull(middleNodeResolve) && !Objects.isNull(middleNodeResolve.getSourceDstPe())) {
            return updateMiddleNodeResolveConfig(sourceDstPe, seaepLevel1NaStr, seaepLevel1PortStr);
        }

        Map<String, Object> insert = new HashMap<>();
        insert.put(TABLE_FIELD_SOURCE_DST_PE, sourceDstPe);
        insert.put(TABLE_FIELD_SEAEP_LEVEL1_NA, seaepLevel1NaStr);
        insert.put(TABLE_FIELD_SEAEP_LEVEL1_PORT, seaepLevel1PortStr);
        return databaseApi.insert(TABLE_MIDDLE_NODE_RESOLVE, insert);
    }

    public MiddleNodeResolve getMiddleNodeResolveConfig(String sourceDstPe) {
        if (StringUtils.isEmpty(sourceDstPe)) {
            LOGGER.error("get resolve config para is null");
            return null;
        }

        MiddleNodeResolve middleNodeResolve = new MiddleNodeResolve();

        Map<String, Object> query = new HashMap<>();
        query.put(TABLE_FIELD_SOURCE_DST_PE, sourceDstPe);
        List<Map<String, Object>> result = databaseApi.query(TABLE_MIDDLE_NODE_RESOLVE, query);
        if (CollectionUtils.isNotEmpty(result)) {
            Map<String, Object> resultMap = result.get(0);
            middleNodeResolve.setSourceDstPe(String.valueOf(resultMap.get(TABLE_FIELD_SOURCE_DST_PE)));
            middleNodeResolve.setSeaepLevel1Na(String.valueOf(resultMap.get(TABLE_FIELD_SEAEP_LEVEL1_NA)));
            middleNodeResolve.setSeaepLevel1Port(String.valueOf(resultMap.get(TABLE_FIELD_SEAEP_LEVEL1_PORT)));
        }
        return middleNodeResolve;
    }

    public boolean updateMiddleNodeResolveConfig(String sourceDstPe, String seaepLevel1NaStr, String seaepLevel1PortStr) {
        if (StringUtils.isEmpty(sourceDstPe)
                || StringUtils.isEmpty(seaepLevel1NaStr)
                || StringUtils.isEmpty(seaepLevel1PortStr)) {
            LOGGER.error("update resolve config para is null");
            return false;
        }
        Map<String, Object> filter = new HashMap<>();
        filter.put(TABLE_FIELD_SOURCE_DST_PE, sourceDstPe);
        Map<String, Object> update = new HashMap<>();
        update.put(TABLE_FIELD_SEAEP_LEVEL1_NA, seaepLevel1NaStr);
        update.put(TABLE_FIELD_SEAEP_LEVEL1_PORT, seaepLevel1PortStr);
        long result = databaseApi.update(TABLE_MIDDLE_NODE_RESOLVE, filter, update);
        return result > 0;
    }

    public Set<MiddleNodeResolve> getAllMiddleNodeResolve() {
        Set<MiddleNodeResolve> middleNodeResolveSet = new HashSet<>();
        List<Map<String, Object>> result = databaseApi.query(TABLE_MIDDLE_NODE_RESOLVE, null);
        if (CollectionUtils.isNotEmpty(result)) {
            result.forEach(res -> {
                MiddleNodeResolve middleNodeResolve = new MiddleNodeResolve(
                        String.valueOf(res.get(TABLE_FIELD_SOURCE_DST_PE)),
                        String.valueOf(res.get(TABLE_FIELD_SEAEP_LEVEL1_NA)),
                        String.valueOf(res.get(TABLE_FIELD_SEAEP_LEVEL1_PORT)));
                middleNodeResolveSet.add(middleNodeResolve);
            });
        }
        return middleNodeResolveSet;
    }

    public boolean isMiddleSeaep(IpAddress resolveIp) {
        Set<MiddleNodeResolve> allMiddleNodeResolve = getAllMiddleNodeResolve();
        return allMiddleNodeResolve.stream()
                .map(MiddleNodeResolve::getSeaepLevel1Na)
                .map(IpAddress::valueOf)
                .anyMatch(res -> res.equals(resolveIp));
    }

    public boolean isSourceSeaep(IpAddress resolveIp) {
        Set<MiddleNodeResolve> allMiddleNodeResolve = getAllMiddleNodeResolve();
        Set<String> sourcePeStrSet = allMiddleNodeResolve.stream()
                .map(MiddleNodeResolve::getSourceDstPe)
                .map(sourceDstPe -> sourceDstPe.split(MultipathConsts.COMMA)[0].trim())
                .collect(Collectors.toSet());

        return sourcePeStrSet.stream()
                .map(DeviceId::deviceId)
                .map(AppConfig::getSeaepLevel)
                .flatMap(seaepLevelMap -> seaepLevelMap.values().stream().filter(Objects::nonNull))
                .flatMap(Set::stream)
                .map(SeaepInfo::getIp)
                .anyMatch(res -> res.equals(resolveIp));
    }

    public boolean isDstSeaep(IpAddress resolveIp) {
        Set<MiddleNodeResolve> allMiddleNodeResolve = getAllMiddleNodeResolve();
        Set<String> dstPeStrSet = allMiddleNodeResolve.stream()
                .map(MiddleNodeResolve::getSourceDstPe)
                .map(sourceDstPe -> sourceDstPe.split(MultipathConsts.COMMA)[1].trim())
                .collect(Collectors.toSet());

        return dstPeStrSet.stream()
                .map(DeviceId::deviceId)
                .map(AppConfig::getSeaepLevel)
                .flatMap(seaepLevelMap -> seaepLevelMap.values().stream().filter(Objects::nonNull))
                .flatMap(Set::stream)
                .map(SeaepInfo::getIp)
                .anyMatch(res -> res.equals(resolveIp));
    }

    public Set<String> getSrcPeDevice() {
        Set<MiddleNodeResolve> allMiddleNodeResolve = getAllMiddleNodeResolve();
        return allMiddleNodeResolve.stream()
                .map(MiddleNodeResolve::getSourceDstPe)
                .map(srcDstPe -> srcDstPe.split(MultipathConsts.COMMA)[0].trim())
                .collect(Collectors.toSet());
    }

    public Set<String> getDstPeDevice() {
        Set<MiddleNodeResolve> allMiddleNodeResolve = getAllMiddleNodeResolve();
        return allMiddleNodeResolve.stream()
                .map(MiddleNodeResolve::getSourceDstPe)
                .map(srcDstPe -> srcDstPe.split(MultipathConsts.COMMA)[1].trim())
                .collect(Collectors.toSet());
    }

    public long deleteMiddleNodeResolve(String sourceDstPe) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(TABLE_FIELD_SOURCE_DST_PE, sourceDstPe);
        return databaseApi.delete(TABLE_MIDDLE_NODE_RESOLVE, filter);
    }

    public Integer getRtt() {
        Map<String, Object> query = new HashMap<>();
        List<Map<String, Object>> result = databaseApi.query(TABLE_CLI_CONFIG, query);
        if (CollectionUtils.isNotEmpty(result)) {
            for (Map<String, Object> collection : result) {
                if (!Objects.isNull(collection.get(TABLE_FIELD_RTT))) {
                    return Integer.parseInt(String.valueOf(collection.get(TABLE_FIELD_RTT)));
                }
            }
        }
        return -1;
    }

    public boolean setRtt(int rtt) {
        Integer oldRttConfig = getRtt();
        if (oldRttConfig >= 0) {
            return updateRtt(oldRttConfig, rtt);
        }
        Map<String, Object> insert = new HashMap<>();
        insert.put(TABLE_FIELD_RTT, rtt);
        return databaseApi.insert(TABLE_CLI_CONFIG, insert);
    }

    public boolean updateRtt(int oldRttConfig, int rtt) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(TABLE_FIELD_RTT, oldRttConfig);
        Map<String, Object> update = new HashMap<>();
        update.put(TABLE_FIELD_RTT, rtt);
        long ret = databaseApi.update(TABLE_CLI_CONFIG, filter, update);
        return ret > 0;
    }

    public Integer getLossRate() {
        Map<String, Object> query = new HashMap<>();
        List<Map<String, Object>> result = databaseApi.query(TABLE_CLI_CONFIG, query);
        if (CollectionUtils.isNotEmpty(result)) {
            for (Map<String, Object> collection : result) {
                if (!Objects.isNull(collection.get(TABLE_FIELD_LOSS_RATE))) {
                    return Integer.parseInt(String.valueOf(collection.get(TABLE_FIELD_LOSS_RATE)));
                }
            }
        }
        return -1;
    }

    public boolean setLossRate(int lossRate) {
        Integer oldLossRateConfig = getLossRate();
        if (oldLossRateConfig >= 0) {
            return updateLossRate(oldLossRateConfig, lossRate);
        }
        Map<String, Object> insert = new HashMap<>();
        insert.put(TABLE_FIELD_LOSS_RATE, lossRate);
        return databaseApi.insert(TABLE_CLI_CONFIG, insert);
    }

    public boolean updateLossRate(int oldLossRateConfig, int lossRate) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(TABLE_FIELD_LOSS_RATE, oldLossRateConfig);
        Map<String, Object> update = new HashMap<>();
        update.put(TABLE_FIELD_LOSS_RATE, lossRate);
        long ret = databaseApi.update(TABLE_CLI_CONFIG, filter, update);
        return ret > 0;
    }

}
