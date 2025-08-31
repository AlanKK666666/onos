package nnnmc.seanet.controller.multipath.beans;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.controller.multipath.seaep.SeaepInfo;
import nnnmc.seanet.controller.multipath.seaep.SeaepLevel;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static nnnmc.seanet.controller.multipath.OsgiPropertyConstants.*;

public class AppConfig {
    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    private static int checkSeaepTimeoutInterval = CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT;
    private static int seaepTimeout = SEAEP_TIMEOUT_DEFAULT;
    private static int seaepRetryTimes = SEAEP_RETRY_TIMES_DEFAULT;
    private static int queryRelayNodeInterval = QUERY_RELAY_NODE_INTERVAL_DEFAULT;
    private static int seaepFailedMsgRetryInterval = SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT;
    private static int dynamicSelectInterval = DYNAMIC_SELECT_INTERVAL_DEFAULT;
    private static int rttStandard = RTT_STANDARD_DEFAULT;
    private static int lossRateStandard = LOSS_RATE_STANDARD_DEFAULT;
    private static int detectionInterval = DETECTION_INTERVAL_DEFAULT;

    private final static Map<SeaepLevel, Set<SeaepInfo>> SEAEP_INFO_MAP = new ConcurrentHashMap<>();
    private final static Map<DeviceId, Map<SeaepLevel,Set<SeaepInfo>>> deviceSeaepInfoMap = new ConcurrentHashMap<>();

    public static void setSeaepTimeoutInterval(int checkSeaepTimeoutInterval) {
        AppConfig.checkSeaepTimeoutInterval = checkSeaepTimeoutInterval;
    }

    public static void setSeaepTimeout(int seaepTimeout) {
        AppConfig.seaepTimeout = seaepTimeout;
    }

    public static void setSeaepRetryTimes(int seaepRetryTimes) {
        AppConfig.seaepRetryTimes = seaepRetryTimes;
    }

    public static void setQueryRelayNodeInterval(int queryRelayNodeInterval) {
        AppConfig.queryRelayNodeInterval = queryRelayNodeInterval;
    }

    public static void setSeaepFailedMsgRetryInterval(int seaepFailedMsgRetryInterval) {
        AppConfig.seaepFailedMsgRetryInterval = seaepFailedMsgRetryInterval;
    }

    public static void setDynamicSelectInterval(int dynamicSelectInterval) {
        AppConfig.dynamicSelectInterval = dynamicSelectInterval;
    }

    public static void setDetectionInterval(int detectionInterval) {
        AppConfig.detectionInterval = detectionInterval;
    }

    public static void removeSeaepInfo(SeaepLevel level) {
        SEAEP_INFO_MAP.remove(level);
    }

    public static SeaepInfo addSeaepInfo(SeaepLevel level, IpAddress na, int port) {
        if (na.isZero()||port==-1) {
            log.warn("na is emtry");
            return null;
        }
        SEAEP_INFO_MAP.putIfAbsent(level, new HashSet<>());

        Set<SeaepInfo> seaepInfoSet = SEAEP_INFO_MAP.get(level);

        SeaepInfo seaepInfo = new SeaepInfo(na, port);
        if (!seaepInfoSet.contains(seaepInfo)) {
            seaepInfoSet.add(seaepInfo);
        }
        return seaepInfo;
    }

    public static int getCheckSeaepTimeoutInterval() {
        return checkSeaepTimeoutInterval;
    }

    public static int getSeaepTimeout() {
        return seaepTimeout;
    }

    public static int getSeaepRetryTimes() {
        return seaepRetryTimes;
    }

    public static int getQueryRelayNodeInterval() {
        return queryRelayNodeInterval;
    }

    public static int getSeaepFailedMsgRetryInterval() {
        return seaepFailedMsgRetryInterval;
    }

    public static int getDynamicSelectInterval() {
        return dynamicSelectInterval;
    }

    public static int getRttStandard() {
        return rttStandard;
    }

    public static int getLossRateStandard() {
        return lossRateStandard;
    }

    public static int getDetectionInterval() {
        return detectionInterval;
    }

    public static Map<SeaepLevel,Set<SeaepInfo>> getSeaepLevel(DeviceId deviceId){
        return deviceSeaepInfoMap.getOrDefault(deviceId,new HashMap<>());
    }

    public static Map<SeaepLevel,Set<SeaepInfo>> getSeaepInfoMap() {
        return SEAEP_INFO_MAP;
    }

    public static Set<SeaepInfo> getSeaepInfo(SeaepLevel seaepLevel){
        return SEAEP_INFO_MAP.get(seaepLevel);
    }

    public static Set<SeaepInfo> getSeaepInfo(DeviceId deviceId, SeaepLevel seaepLevel){
        Optional<Set<SeaepInfo>> seaepInfoSetOpt = Optional.ofNullable(deviceSeaepInfoMap.get(deviceId))
                .map(innerMap -> innerMap.get(seaepLevel));

        return seaepInfoSetOpt.orElse(null);
    }

    public static Map<DeviceId, Map<SeaepLevel,Set<SeaepInfo>>> getDeviceSeaepInfoMap() {
        return deviceSeaepInfoMap;
    }

    public static void parseRemoteConfig(ObjectNode config) {
        if (Objects.isNull(config)) {
            log.error("remote config is null");
            return;
        }
        parseCommonConfig(config);
    }

    public static void parseCommonConfig(JsonNode configNode) {
        if (Objects.isNull(configNode)) {
            log.error("config is null");
            return;
        }
        JsonNode commonNode = configNode.get(CommonConstants.CONFIG_KEY_COMMON);
        if (Objects.isNull(commonNode)) {
            log.debug("{}", configNode);
            log.error("not exist key:{}", CommonConstants.CONFIG_KEY_COMMON);
            return;
        }
        JsonNode globalNaNode = commonNode.get(CommonConstants.CONFIG_KEY_SEAEP_GLOBAL_NA);
        JsonNode globalPortNode = commonNode.get(CommonConstants.CONFIG_KEY_SEAEP_GLOBAL_PORT);
        JsonNode level1NaNode = commonNode.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL1_NA);
        JsonNode level1PortNode = commonNode.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL1_PORT);
        JsonNode level2NaNode = commonNode.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL2_NA);
        JsonNode level2PortNode = commonNode.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL2_PORT);
        JsonNode level3NaNode = commonNode.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL3_NA);
        JsonNode level3PortNode = commonNode.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL3_PORT);

        deviceSeaepInfoMap.clear();
        SEAEP_INFO_MAP.clear();

        parseSeaepAddr(SeaepLevel.GLOBAL, globalNaNode, globalPortNode);
        parseSeaepAddr(SeaepLevel.ENHANCE_C1, level1NaNode, level1PortNode);
        parseSeaepAddr(SeaepLevel.ENHANCE_C2, level2NaNode, level2PortNode);
        parseSeaepAddr(SeaepLevel.ENHANCE_LOCAL, level3NaNode, level3PortNode);
    }

    public static void parseSeaepAddr(SeaepLevel seaepLevel, JsonNode naNode, JsonNode portNode) {
        if (Objects.isNull(seaepLevel)) {
            log.error("seaepLevel is null");
            return;
        }
        if (Objects.isNull(naNode) || Objects.isNull(portNode)) {
            log.error("na or port node is not exit for:{}", seaepLevel);
            return;
        }

        int port = portNode.asInt(0);
        if (port <= 0) {
            log.warn("port invalid:{}", port);
            return;
        }

        Iterator<Map.Entry<String, JsonNode>> fieldsIterator = naNode.fields();
        while (fieldsIterator.hasNext()) {
            Map.Entry<String, JsonNode> fieldEntry = fieldsIterator.next();

            String ip = fieldEntry.getKey();
            IpAddress ipAddress;
            try {
                ipAddress = IpAddress.valueOf(ip);
            } catch (Exception e) {
                log.warn("na invalid:{}", ip);
                continue;
            }

            String devicesStr = fieldEntry.getValue().textValue();
            Set<DeviceId> deviceIds = parseDevices(devicesStr);
            if (deviceIds.size() == 0) {
                continue;
            }

            SeaepInfo seaepInfo = addSeaepInfo(seaepLevel, ipAddress, port);
            if (Objects.isNull(seaepInfo)) {
                continue;
            }
            log.info("seaeplevel:{},ip:{},port:{},devices:{}",seaepLevel,ip,port,devicesStr);
            deviceIds.forEach(deviceId -> {
                deviceSeaepInfoMap.computeIfAbsent(deviceId, k -> new HashMap<>())
                        .computeIfAbsent(seaepLevel, k -> new HashSet<>())
                        .add(seaepInfo);
            });
        }
    }

    private static Set<DeviceId> parseDevices(String devicesStr){
        Set<DeviceId> deviceIds = new HashSet<>();
        String[] pairs = devicesStr.split(",");
        for (String pairStr : pairs) {
            deviceIds.add(DeviceId.deviceId(pairStr));
        }
        return deviceIds;
    }

}
