package nnnmc.seanet.multicast.bean;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.SelectNodeStrategy;
import nnnmc.seanet.multicast.seaep.SeaepInfo;
import nnnmc.seanet.multicast.seaep.SeaepLevel;
import nnnmc.seanet.multicast.service.impl.MulticastFlowServiceImpl;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;
import nnnmc.seanet.multicast.utils.ShaUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static nnnmc.seanet.multicast.OsgiPropertyConstants.*;

/**
 * 组播应用配置
 */
public class AppConfig {
    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    private static RoutingPolicy routingPolicy = RoutingPolicy.COST_PERFORMANCE;
    private static int scmpResendTimes = SCMP_RESEND_TIMES_DEFAULT;
    private static int scmpResendInterval = SCMP_RESEND_INTERVAL_DEFAULT;
    private static int reselectNodeInterval = RESELECT_NODE_INTERVAL_DEFAULT;
    private static int checkSeaepTimeoutInterval = CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT;

    private static int seaepTimeout = SEAEP_TIMEOUT_DEFAULT;
    private static int seaepRetryTimes = SEAEP_RETRY_TIMES_DEFAULT;
    private static int seaepFailedMsgRetryInterval = SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT;

    private static int queryLittleNodeInterval = QUERY_LITTLE_NODE_INTERVAL;
    private static int calculateLittleNodeBandwidthInterval = CALCULATE_LITTLE_NODE_BANDWIDTH_INTERVAL;
    private static int heartbeatInterval = HEARTBEAT_INTERVAL;
    private static int heartbeatTimeout = HEARTBEAT_TIMEOUT;

    private static int srvManagerPort = SRC_MANAGER_PORT;
    private static int cltManagerPort = CLT_MANAGER_PORT;
    private static int littleNodePort = LITTLE_NODE_PORT;

    private static int mongodbBulkSubmitSize = MONGODB_BULK_SUBMIT_SIZE;
    private static int mongodbBulkSubmitInterval = MONGODB_BULK_SUBMIT_INTERVAL;

    private static int bitrateKbps = BITRATE_KBPS_DEFAULT;

    private static SeaId littleProviderSeaId = SeaId.valueOf(ShaUtil.getSha1Bytes(LITTLE_NODE_PROVIDER_NAME));
    private static Set<DeviceId> sourcePeSet;
    private static float directMaxLoad = 0.5f;
    private static float indirectMaxLoad = 0.7f;
    private static float littleNodeRequestRate = LITTLE_NODE_REQUEST_RATE_DEFAULT;

    private static int maxTreeLevel = MAX_TREE_LEVEL;
    private static int maxIndirectDownstreamNum = MAX_INDIRECT_DOWNSTREAM_NUM;
    private static float maxPacketLossRate = MAX_PACKET_LOSS_RATE * 1000;

    private static boolean checkSeqNum = CHECK_SEQNUM_DEFAULT;

    private final static Map<SeaepLevel, Set<SeaepInfo>> SEAEP_INFO_MAP = new ConcurrentHashMap<>();
    private final static Map<DeviceId, Map<SeaepLevel, Set<SeaepInfo>>> deviceSeaepInfoMap = new ConcurrentHashMap<>();
    private final static Map<SelectNodeStrategy, Integer> selectNodeStrategies = new LinkedHashMap<>();
    private final static Map<SelectNodeStrategy, Integer> littleNodeRequestStrategies = new LinkedHashMap<>();
    protected static final ObjectMapper objectMapper = new ObjectMapper();

    public enum LoadLevel {
        DIRECT(MulticastCtlMsgType.GRAFT_OK, MulticastCtlMsgType.JOIN_DIRECT),
        INDIRECT(MulticastCtlMsgType.GRAFT_INDIRECT, MulticastCtlMsgType.JOIN_INDIRECT),
        REJECT(MulticastCtlMsgType.GRAFT_FAILED, null);

        private final MulticastCtlMsgType replyGraftType;
        private final MulticastCtlMsgType sendJoinType;

        LoadLevel(MulticastCtlMsgType replyGraftType, MulticastCtlMsgType sendJoinType) {
            this.replyGraftType = replyGraftType;
            this.sendJoinType = sendJoinType;
        }

        public MulticastCtlMsgType getReplyGraftType(MulticastCtlMsgType joinType) {
            if (Objects.isNull(joinType) || this.equals(REJECT)) {
                return LoadLevel.REJECT.replyGraftType;
            }
            if (this.equals(DIRECT)) {
                return this.replyGraftType;
            }
            // 间接join 当前负载也是间接则ok
            if (Objects.equals(this.sendJoinType, joinType)) {
                return DIRECT.replyGraftType;
            }
            if (this.equals(INDIRECT) && joinType.isDirectJoin()) {
                return LoadLevel.REJECT.replyGraftType;
            }
            return this.replyGraftType;
        }

        public Optional<MulticastCtlMsgType> getSendJoinType() {
            return Optional.ofNullable(sendJoinType);
        }

        public boolean isLighterThan(LoadLevel needLevel) {
            return this.compareTo(needLevel) <= 0;
        }

        public float getLoadRate() {
            if (Objects.equals(this, DIRECT)) {
                return directMaxLoad;
            }
            return indirectMaxLoad;
        }
    }

    public enum RoutingPolicy {
        BASE_ROUTING,
        COST_PERFORMANCE;

        public static RoutingPolicy valueOf(int value) {
            return Arrays.stream(RoutingPolicy.values())
                    .filter(policy -> {
                        return policy.ordinal() == value;
                    })
                    .findFirst()
                    .orElse(COST_PERFORMANCE);
        }

        public boolean isCostPerfPolicy() {
            return Objects.equals(COST_PERFORMANCE, this);
        }

        public boolean isBaseRoutingPolicy() {
            return Objects.equals(BASE_ROUTING, this);
        }
    }

    public static void parseLittleProviderSeaId(String littleProviderName) {
        if (StringUtils.isBlank(littleProviderName)) {
            log.warn("littleProviderName empty");
            return;
        }
        littleProviderSeaId = SeaId.valueOf(ShaUtil.getSha1Bytes(littleProviderName));
    }

    public static void parseSourcePeIp(String sourcePe) {
        if (StringUtils.isBlank(sourcePe)) {
            log.warn("sourcePe is invalid");
            if (Objects.nonNull(sourcePeSet)) {
                sourcePeSet.clear();
            }
            return;
        }
        String[] devices = sourcePe.split(OsgiPropertyConstants.COMMA);
        sourcePeSet = Arrays.stream(devices)
                .map(deviceId -> {
                    try {
                        return DeviceId.deviceId(deviceId);
                    } catch (Exception e) {
                        log.warn("deviceId invalid {}", deviceId);
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    public static void parseRoutingPolicy(int value) {
        routingPolicy = RoutingPolicy.valueOf(value);
    }

    public static void parseIndirectRange(String indirectLoadRange) {
        if (StringUtils.isBlank(indirectLoadRange) || !indirectLoadRange.contains(OsgiPropertyConstants.COMMA)) {
            log.warn("indirectLoadRange is invalid");
            indirectLoadRange = INDIRECT_LOAD_RANGE_DEFAULT;
        }
        String[] ranges = indirectLoadRange.split(OsgiPropertyConstants.COMMA);
        if (ranges.length < 2) {
            log.warn("this indirectLoadRange invalid {}", indirectLoadRange);
            return;
        }
        float directMaxLoad = 0;
        float indirectMaxLoad = 0;
        try {
            directMaxLoad = Float.parseFloat(ranges[0]);
            indirectMaxLoad = Float.parseFloat(ranges[1]);
        } catch (NumberFormatException e) {
            log.warn("this indirectLoadRange invalid {}", indirectLoadRange);
            return;
        }
        if (directMaxLoad > indirectMaxLoad) {
            log.warn("this indirectLoadRange invalid {}", indirectLoadRange);
            return;
        }
        AppConfig.directMaxLoad = directMaxLoad;
        AppConfig.indirectMaxLoad = indirectMaxLoad;
    }

    public static void setLittleNodeRequestRate(Float maxRate) {
        if (Objects.isNull(maxRate)) {
            maxRate = LITTLE_NODE_REQUEST_RATE_DEFAULT;
        }
        AppConfig.littleNodeRequestRate = maxRate;
    }

    public static void setScmpResendTimes(int scmpResendTimes) {
        AppConfig.scmpResendTimes = scmpResendTimes;
    }

    public static void setScmpResendInterval(int scmpResendInterval) {
        if (scmpResendInterval > AppConfig.reselectNodeInterval) {
            log.warn("{}(scmpResendInterval) > {}(reselectNodeInterval), may cause some exception",
                    scmpResendInterval, AppConfig.reselectNodeInterval);
        }
        AppConfig.scmpResendInterval = scmpResendInterval;
    }

    public static void setReselectNodeInterval(int reselectNodeInterval) {
        AppConfig.reselectNodeInterval = reselectNodeInterval;
    }

    public static void setSeaepTimeoutInterval(int checkSeaepTimeoutInterval) {
        AppConfig.checkSeaepTimeoutInterval = checkSeaepTimeoutInterval;
    }

    public static void setSeaepTimeout(int seaepTimeout) {
        AppConfig.seaepTimeout = seaepTimeout;
    }

    public static void setSeaepRetryTimes(int seaepRetryTimes) {
        AppConfig.seaepRetryTimes = seaepRetryTimes;
    }

    public static void setSeaepFailedMsgRetryInterval(int seaepFailedMsgRetryInterval) {
        AppConfig.seaepFailedMsgRetryInterval = seaepFailedMsgRetryInterval;
    }

    public static void removeSeaepInfo(SeaepLevel level) {
        SEAEP_INFO_MAP.remove(level);
    }

    public static Optional<SeaepInfo> addSeaepInfo(SeaepLevel level, IpAddress na, int port) {
        if (na.isZero() || port == -1) {
            log.warn("na is emtry");
            return Optional.empty();
        }
        SeaepInfo seaepInfo = new SeaepInfo(na, port);
        SEAEP_INFO_MAP.computeIfAbsent(level, key -> new HashSet<>())
                .add(seaepInfo);
        return Optional.of(seaepInfo);
    }

    public static void setQueryLittleNodeInterval(int queryLittleNodeInterval) {
        AppConfig.queryLittleNodeInterval = queryLittleNodeInterval;
    }

    public static void setCalculateLittleNodeBandwidthInterval(int calculateLittleNodeBwInterval) {
        AppConfig.calculateLittleNodeBandwidthInterval = calculateLittleNodeBwInterval;
    }

    public static void setHeartbeatInterval(int heartbeatInterval) {
        AppConfig.heartbeatInterval = heartbeatInterval;
    }

    public static void setHeartbeatTimeout(int heartbeatTimeout) {
        AppConfig.heartbeatTimeout = heartbeatTimeout;
    }

    public static void setSrvManagerPort(int srvManagerPort) {
        AppConfig.srvManagerPort = srvManagerPort;
    }

    public static void setCltManagerPort(int cltManagerPort) {
        AppConfig.cltManagerPort = cltManagerPort;
    }

    public static void setLittleNodePort(int port) {
        AppConfig.littleNodePort = port;
    }

    public static void setMongodbBulkSubmitSize(int mongodbBulkSubmitSize) {
        AppConfig.mongodbBulkSubmitSize = mongodbBulkSubmitSize;
    }

    public static void setMongodbBulkSubmitInterval(int submitInterval) {
        AppConfig.mongodbBulkSubmitInterval = submitInterval;
    }

    public static void setBitrateKbps(int bitrateKbps) {
        AppConfig.bitrateKbps = bitrateKbps;
    }

    public static void setMaxTreeLevel(int maxTreeLevel) {
        AppConfig.maxTreeLevel = maxTreeLevel;
    }

    public static void setMaxIndirectDownstreamNum(int maxIndirectDownstreamNum) {
        AppConfig.maxIndirectDownstreamNum = maxIndirectDownstreamNum;
    }

    public static void setMaxPacketLossRate(Float maxPacketLossRate) {
        if (Objects.isNull(maxPacketLossRate)) {
            maxPacketLossRate = MAX_PACKET_LOSS_RATE;
        } else if (maxPacketLossRate > 1) {
            maxPacketLossRate = 1f;
        }
        AppConfig.maxPacketLossRate = maxPacketLossRate * 1000;
    }

    public static void setCheckSeqNum(boolean checkSeqNum) {
        AppConfig.checkSeqNum = checkSeqNum;
    }

    public static RoutingPolicy getRoutingPolicy() {
        return routingPolicy;
    }

    public static int getScmpResendTimes() {
        return scmpResendTimes;
    }

    public static int getScmpResendInterval() {
        return scmpResendInterval;
    }

    public static int getReselectNodeInterval() {
        return reselectNodeInterval;
    }

    public static int getCtlMsgTaskInterval() {
        return Math.min(getScmpResendInterval(), getReselectNodeInterval());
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

    public static int getSeaepFailedMsgRetryInterval() {
        return seaepFailedMsgRetryInterval;
    }

    public static int getQueryLittleNodeInterval() {
        return queryLittleNodeInterval;
    }

    public static int getCalculateLittleNodeBandwidthInterval() {
        return calculateLittleNodeBandwidthInterval;
    }

    public static int getHeartbeatInterval() {
        return heartbeatInterval;
    }

    public static int getHeartbeatTimeout() {
        return heartbeatTimeout;
    }

    public static Map<SeaepLevel,Set<SeaepInfo>> getSeaepLevel(DeviceId deviceId){
        return deviceSeaepInfoMap.get(deviceId);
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

    public static boolean isShm(long port) {
        return port == cltManagerPort || port == srvManagerPort;
    }

    public static boolean isSourcePe(DeviceId deviceId) {
        if (Objects.isNull(sourcePeSet)) {
            return false;
        }
        return sourcePeSet.contains(deviceId);
    }

    public static Optional<String> getSourcePeConfig() {
        if (Objects.isNull(sourcePeSet)) {
            return Optional.empty();
        }
        if (CollectionUtils.isEmpty(sourcePeSet)) {
            return Optional.of("");
        }
        return Optional.of(sourcePeSet.stream().map(DeviceId::toString).collect(Collectors.joining(",")));
    }

    public static ObjectNode getMulticastNode(String value) {
        ObjectNode sourcePeNode = objectMapper.createObjectNode();
        sourcePeNode.put(OsgiPropertyConstants.sourcePE, value);

        ObjectNode multicastNode = objectMapper.createObjectNode();
        multicastNode.set(MulticastConstant.CONFIG_KEY_MULTICAST, sourcePeNode);
        return multicastNode;
    }

    public static ObjectNode getCommonNode(JsonNode commonValue) {
        ObjectNode commonNode = objectMapper.createObjectNode();
        commonNode.set(CommonConstants.CONFIG_KEY_COMMON, commonValue);
        return commonNode;
    }

    public static int getSourcePort() {
        return srvManagerPort;
    }

    public static int getCltManagerPort() {
        return AppConfig.cltManagerPort;
    }

    public static SeaId getLittleProviderSeaId() {
        return littleProviderSeaId;
    }

    public static int getLittleSHMPort() {
        return littleNodePort;
    }

    public static int getMongodbBulkSubmitSize() {
        return mongodbBulkSubmitSize;
    }

    public static int getMongodbBulkSubmitInterval() {
        return mongodbBulkSubmitInterval;
    }

    public static int getBitrateKbps() {
        return AppConfig.bitrateKbps;
    }

    public static int getMaxTreeLevel() {
        return maxTreeLevel;
    }

    public static int getMaxIndirectDownstreamNum() {
        return maxIndirectDownstreamNum;
    }

    public static float getMaxPacketLossRate() {
        return AppConfig.maxPacketLossRate;
    }

    public static boolean getCheckSeqNum() { return AppConfig.checkSeqNum; }

    public static void parseRemoteConfig(ObjectNode config) {
        if (Objects.isNull(config)) {
            log.error("changeConfig is null");
            return;
        }
        parseCommonConfig(config);
        parseMulticastConfig(config);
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
        if (Objects.isNull(fieldsIterator) || !fieldsIterator.hasNext()) {
            log.warn("{} naNode {} invalid", seaepLevel, naNode);
            return;
        }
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
            if (CollectionUtils.isEmpty(deviceIds)) {
                continue;
            }

            Optional<SeaepInfo> seaepInfo = addSeaepInfo(seaepLevel, ipAddress, port);
            if (seaepInfo.isEmpty()) {
                continue;
            }
            log.info("seaepLevel:{},ip:{},port:{},devices:{}", seaepLevel, ip, port, devicesStr);
            deviceIds.forEach(deviceId -> {
                deviceSeaepInfoMap.computeIfAbsent(deviceId, k -> new HashMap<>())
                        .computeIfAbsent(seaepLevel, k -> new HashSet<>())
                        .add(seaepInfo.get());
            });
        }
    }

    private static Set<DeviceId> parseDevices(String devicesStr) {
        Set<DeviceId> deviceIds = new HashSet<>();
        if (StringUtils.isBlank(devicesStr)) {
            return deviceIds;
        }
        String[] pairs = devicesStr.split(OsgiPropertyConstants.COMMA);
        for (String pairStr : pairs) {
            if (StringUtils.isBlank(devicesStr)) {
                continue;
            }
            try {
                deviceIds.add(DeviceId.deviceId(pairStr.trim()));
            } catch (Exception e) {
                log.warn("deviceId invalid:{}", pairStr);
            }
        }
        return deviceIds;
    }

    public static void parseMulticastConfig(JsonNode configNode) {
        if (Objects.isNull(configNode)) {
            log.error("config is null");
            return;
        }
        String sourcePeStr = StringUtils.EMPTY;
        JsonNode multicastNode = configNode.get(MulticastConstant.CONFIG_KEY_MULTICAST);
        if (Objects.isNull(multicastNode)) {
            log.debug("{}", configNode);
            log.error("not exist key:{}", MulticastConstant.CONFIG_KEY_MULTICAST);
            AppConfig.parseSourcePeIp(sourcePeStr);
            return;
        }
        JsonNode sourcePeNode = multicastNode.get(OsgiPropertyConstants.sourcePE);
        if (Objects.isNull(sourcePeNode)) {
            log.debug("{}", configNode);
            log.error("not exist key:{}", OsgiPropertyConstants.sourcePE);
            AppConfig.parseSourcePeIp(sourcePeStr);
            return;
        }
        sourcePeStr = sourcePeNode.asText(StringUtils.EMPTY);
        log.info("sourcePe:{}", sourcePeStr);
        AppConfig.parseSourcePeIp(sourcePeStr);
    }

    /**
     * 获取组播控制消息PKTOUT的tableID
     *
     * @return tableId; 性价比路由PKTOUT到53表，基础路由PKTOUT到45表
     */
    public static int getPacketOutTable() {
        if (Objects.equals(routingPolicy, RoutingPolicy.COST_PERFORMANCE)) {
            return MulticastFlowServiceImpl.TABLE_53;
        }
        return MulticastFlowServiceImpl.TABLE_0;
    }

    public static AppConfig.LoadLevel getLoadLevel(float loadRate) {
        if (loadRate >= 1 || loadRate < 0) {
            return LoadLevel.REJECT;
        }
        if (loadRate < directMaxLoad) {
            return LoadLevel.DIRECT;
        }
        if (loadRate < indirectMaxLoad) {
            return LoadLevel.INDIRECT;
        }
        return LoadLevel.REJECT;
    }

    public static int getRetryTimes(CtlMsgTaskConsumer.Type consumerType) {
        if (consumerType == CtlMsgTaskConsumer.Type.RESEND
                || consumerType == CtlMsgTaskConsumer.Type.GRAFT_FAILED) {
            return getScmpResendTimes();
        }
        SelectNodeStrategy strategy = SelectNodeStrategy.getSelectNodeStrategy(consumerType);
        if (getRoutingPolicy().isCostPerfPolicy()) {
            return getMaxTryNum(strategy);
        }
        // 基础路由
        int defaultValue = 0;
        if (consumerType == CtlMsgTaskConsumer.Type.JOIN_DIRECT) {
            defaultValue = DIRECT_RESEND_TIMES_DEFAULT;
        } else if (consumerType == CtlMsgTaskConsumer.Type.JOIN_INDIRECT) {
            defaultValue = INDIRECT_RESEND_TIMES_DEFAULT;
        }
        return getMaxTryNum(strategy, defaultValue);
    }

    public static void parseSelectNodeStrategies(String selectNodeStrategies) {
        if (StringUtils.isBlank(selectNodeStrategies)) {
            selectNodeStrategies = SELECTNODES_STRATEGY_DEFAULT;
            log.warn("selectNodeStrategies empty,set default:{}", selectNodeStrategies);
        }
        clearSelectNodeStrategies();
        String[] pairs = selectNodeStrategies.split(OsgiPropertyConstants.COMMA);
        for (String pairStr : pairs) {
            String[] keyValue = pairStr.split(":");
            if (keyValue.length != 2) {
                continue;
            }

            int keyInt = 0;
            int value = 0;
            try{
                keyInt = Integer.parseInt(keyValue[0]);
            } catch (NumberFormatException e) {
                log.warn("this strategy's key invalid {}", keyValue[0]);
                continue;
            }
            SelectNodeStrategy key = SelectNodeStrategy.getSelectNodeStrategy(keyInt);
            if (key == SelectNodeStrategy.UNDEFINE) {
                log.warn("this strategy's key invalid {}", keyValue[0]);
                continue;
            }
            try{
                value = Integer.parseInt(keyValue[1]);
            } catch (NumberFormatException e) {
                log.warn("this strategy({})'s value invalid {}", keyValue[0],keyValue[1]);
                continue;
            }
            if(value<MIN_SELECTNODES_STRATEGY_TRYNUM) {
                log.warn("this strategy({})'s value({})<min try num,set to {}", keyValue[0],keyValue[1],MIN_SELECTNODES_STRATEGY_TRYNUM);
                value = MIN_SELECTNODES_STRATEGY_TRYNUM;
            }
            // 尝试次数为0时,不加入策略列表
            if (value == 0) {
                continue;
            }
            boolean keyExists = false;
            for (Map.Entry<SelectNodeStrategy, Integer> pair : AppConfig.selectNodeStrategies.entrySet()) {
                // 如果strategy相同则更新次数值为最新的参数
                if (pair.getKey().equals(key) && !pair.getKey().equals(SelectNodeStrategy.SOURCE)) {
                    pair.setValue(value);
                    keyExists = true;
                }
            }
            if (!keyExists) {
                AppConfig.selectNodeStrategies.put(key, value);
                log.info("selectNodeStrategies add:{},{}", key.toString(), value);
            }
        }
    }

    public static void parseLittleNodeReselectStrategies(int reselectNum) {
        AppConfig.littleNodeRequestStrategies.clear();
        if (reselectNum <= 0) {
            log.warn("{}({}) < {}", littleNodeReselectNum, reselectNum, MIN_SELECTNODES_STRATEGY_TRYNUM);
        } else {
            AppConfig.littleNodeRequestStrategies.put(SelectNodeStrategy.LITTLE_NODE_REQUEST, reselectNum);
        }
        AppConfig.littleNodeRequestStrategies.put(SelectNodeStrategy.SOURCE, 1);
    }

    public static float getLittleNodeRequestRate() {
        return AppConfig.littleNodeRequestRate;
    }

    public static void clearSelectNodeStrategies() {
        AppConfig.selectNodeStrategies.clear();
    }

    @Deprecated
    public static LinkedList<SelectNodeStrategy> getSelectNodeStrategies() {
        return getSelectNodeStrategies(false);
    }

    public static LinkedList<SelectNodeStrategy> getSelectNodeStrategies(boolean littleNode) {
        Map<SelectNodeStrategy, Integer> strategyMap = littleNode ? littleNodeRequestStrategies : selectNodeStrategies;
        return new LinkedList<>(strategyMap.keySet());
    }

    public static int getMaxTryNum(SelectNodeStrategy strategy) {
        return getMaxTryNum(strategy, 0);
    }

    private static int getMaxTryNum(SelectNodeStrategy strategy, int defaultNum) {
        return selectNodeStrategies.getOrDefault(strategy, littleNodeRequestStrategies.getOrDefault(strategy, defaultNum));
    }

}
