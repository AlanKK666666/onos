package nnnmc.seanet.stealth.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.stealth.api.ConfigUpdateFunction;
import nnnmc.seanet.stealth.api.StealthFlowRuleService;
import nnnmc.seanet.stealth.consts.StealthPropertyConst;
import nnnmc.seanet.stealth.resolve.StealthResolveContext;
import nnnmc.seanet.stealth.resolve.StealthResolveMsgHelper;
import nnnmc.seanet.stealth.resolve.StealthResolveTask;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.IpAddress;
import org.onlab.util.Tools;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import nnnmc.seanet.stealth.api.StealthConfigService;
import static nnnmc.seanet.stealth.consts.StealthPropertyConst.*;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthConfigServerImpl implements StealthConfigService {

    public final Logger log = LoggerFactory.getLogger(getClass());

    private static StealthConfigServerImpl instance;

    private static final Map<String,StealthConfigObject> SEA_ID_MAP =  new ConcurrentHashMap<>();
    private final InterfaceService interfaceService;
    private final DeviceService deviceService;
    private final TaskExecuteService taskExecuteService;
    private final ApplicationAlarmService applicationAlarmService;
    private final SocketService socketService;
    private final StealthFlowRuleService stealthFlowRuleService;
    private final ClusterService clusterService;
    private String seaepNA = STEALTH_SEA_EP_NA_DEFAULT;
    private int seaepPort = STEALTH_SEA_EP_PORT_DEFAULT;

    private int seaepTTL = STEALTH_SEA_EP_TTL_DEFAULT;
    private int seaepTryMax = STEALTH_SEA_EP_TRY_MAX_DEFAULT;
    private int seaepTryIntv = STEALTH_SEA_EP_INTV_DEFAULT;


    private int nextNodeUpdateIntv = STEALTH_NEXT_NODE_UPDATE_INTV_DEFAULT;
    private int seaepLevel = STEALTH_SEA_EP_LEVEL_DEFAULT;
    private final int probDenominatorDefault = STEALTH_PROB_DENOMINATOR_DEFAULT;
    private final int probNumeratorDefault = STEALTH_PROB_NUMERATOR_DEFAULT;
    private final int nextNodeNumDefault = STEALTH_NEXT_NODE_NUM_DEFAULT;
    private int seaepLevel1Port =STEALTH_CONFIG_SEAEP_LEVEL1_PORT_DEFAULT;
    private String seaepLevel1NA =STEALTH_CONFIG_SEAEP_LEVEL1_NA_DEFAULT;

    private  StealthConfigServerImpl(
            InterfaceService interfaceService,
            DeviceService deviceService,
            TaskExecuteService taskExecuteService,
            ApplicationAlarmService applicationAlarmService,
            SocketService socketService,
            StealthFlowRuleService stealthFlowRuleService,
            ClusterService clusterService,
            ConfigService configService
    ){
        this.interfaceService = interfaceService;
        this.deviceService = deviceService;
        this.taskExecuteService = taskExecuteService;
        this.applicationAlarmService = applicationAlarmService;
        this.socketService = socketService;
        this.stealthFlowRuleService = stealthFlowRuleService;
        this.clusterService = clusterService;

        // common 是可以在所有节点拿到的
        handleCommon(configService.getConfig(STEALTH_CONFIG_COMMON_KEY));
        // 初始化配置
        // 如果是区域的netconf连接节点可以拿到配置，不然拿不到配置
        // 不是区域的配置需要从库里面去拿
        // 如果数据库里面也没有则说明当前节点不是netconf连接中心的节点，需要等到
        ObjectNode objectNode = configService.getConfig(STEALTH_CONFIG_KEY);
        log.info("get stealth config from configService:{}",objectNode);
        handleStealConfNode(objectNode);
    }
    public static synchronized StealthConfigServerImpl getStealthConfigServer(
            InterfaceService interfaceService,
            DeviceService deviceService,
            TaskExecuteService taskExecuteService,
            ApplicationAlarmService applicationAlarmService,
            SocketService socketService,
            StealthFlowRuleService stealthFlowRuleService,
            ClusterService clusterService,
            ConfigService configService
    ){
        if (instance == null){
            instance = new StealthConfigServerImpl(
                    interfaceService,
                    deviceService,
                    taskExecuteService,
                    applicationAlarmService,
                    socketService,
                    stealthFlowRuleService,
                    clusterService,
                    configService);
        }
        return instance;
    }

    public boolean isValidIP(String ipAddress) {
        try {
            InetAddress inetAddress = InetAddress.getByName(ipAddress);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     *  处理配置删除seaId
     * @param oldSeaId 需要删除的seaId
     */
    private void deleteSeaId(String oldSeaId, Set<IpAddress> ipAddressSet) {
        if (!clusterService.isLocalLeader()){
            log.debug("local is not leader do not delete seaId:{}.", oldSeaId);
            return;
        }
        // 如果内存有数据直接走内存
        for (IpAddress ipAddress:ipAddressSet) {
            log.info("delete seaId:{} unReg ip:{}", oldSeaId, ipAddress);
            taskExecuteService.schedule(new StealthResolveTask(
                    taskExecuteService,
                    applicationAlarmService,
                    socketService,
                    this,
                    new StealthResolveContext(
                            seaepLevel == 1 ? StealthResolveMsgHelper.ResolveEnhance1TypeUnReg : StealthResolveMsgHelper.ResolveTypeUnReg,
                            oldSeaId, ipAddress)
            ));
        }
    }

    /**
     * 获取设备的Na
     */
    @Override
    public IpAddress getDeviceIp(DeviceId deviceId){
        return interfaceService.getInterfacesByDeviceId(deviceId).stream()
                .map(Interface::ipAddressesList)
                .filter((checkInterface)->!checkInterface.isEmpty())
                .flatMap(Collection::stream)
                .filter(intfIp -> intfIp.ipAddress().isIp6())
                .map(intfIp -> intfIp.ipAddress().getIp6Address())
                .findFirst().orElse(null);
    }

    @Override
    public void readComponentConfiguration(Dictionary<String, String> properties , ConfigUpdateFunction callback){

        //        Dictionary<?, ?> properties = context.getProperties();
        int seaepLevelTmp = Tools.getIntegerProperty(properties, STEALTH_SEA_EP_LEVEL,   STEALTH_SEA_EP_LEVEL_DEFAULT);
        if (seaepLevelTmp<0 || seaepLevelTmp>3){
            log.error("seaepLevel Can only be between 0 and 3");
        }else {
            if (seaepLevel != seaepLevelTmp){
                log.info("update seaepLevel old:{} new:{}",seaepLevel, seaepLevelTmp);
                seaepLevel = seaepLevelTmp;
            }
        }

        int seaepTTLTmp = Tools.getIntegerProperty(properties, STEALTH_SEA_EP_TTL,   STEALTH_SEA_EP_TTL_DEFAULT);
        if (seaepTTLTmp!=seaepTTL){
            if ( seaepTTLTmp< 256 && seaepTTLTmp>0){
                log.info("update seaepTTL old:{} new:{}",seaepTTL, seaepTTLTmp);
                seaepTTL = seaepTTLTmp;
            }else {
                log.error("seaepTTL:{} must  less than 256 greater than 0.", seaepTTLTmp);
            }
        }
        int seaepTryMaxTmp = Tools.getIntegerProperty(properties, STEALTH_SEA_EP_TRY_MAX,   STEALTH_SEA_EP_TRY_MAX_DEFAULT);
        if (seaepTryMaxTmp != seaepTryMax){
            if ( seaepTryMaxTmp<10 && seaepTryMaxTmp>0) {
                log.info("update seaepTryMax old:{} new:{}",seaepTryMax, seaepTryMaxTmp);
                seaepTryMax = seaepTryMaxTmp;
            }else {
                log.error("seaepTryMax:{} must  less than 10 greater than 0.", seaepTryMaxTmp);
            }
        }
        int seaepTryIntvTmp = Tools.getIntegerProperty(properties, STEALTH_SEA_EP_INTV,   STEALTH_SEA_EP_INTV_DEFAULT);
        if (seaepTryIntvTmp != seaepTryIntv) {
            if (seaepTryIntvTmp<10000 && seaepTryIntvTmp>1000){
                log.info("update seaepTryIntvTmp old:{} new:{}",seaepTryIntv, seaepTryIntvTmp);
                seaepTryIntv = seaepTryIntvTmp;
            }else {
                log.error("seaepTryIntvTmp:{} must  less than 10000(10s) greater than 1000(1s).", seaepTryIntvTmp);
            }
        }
        int nextNodeUpdateIntvTmp = Tools.getIntegerProperty(properties, STEALTH_NEXT_NODE_UPDATE_INTV,   STEALTH_NEXT_NODE_UPDATE_INTV_DEFAULT);
        if (nextNodeUpdateIntvTmp != nextNodeUpdateIntv){
            if ( nextNodeUpdateIntvTmp > 30000){
                log.info("update nextNodeUpdateIntv old:{} new:{}",nextNodeUpdateIntv, nextNodeUpdateIntvTmp);
                nextNodeUpdateIntv = nextNodeUpdateIntvTmp;
                // 定时触发解析下次任务通过获取配置自动更新
                callback.nextNodeUpdateIntvUpdate(nextNodeUpdateIntvTmp);
            }else {
                log.error("nextNodeUpdateIntv:{} not less than 30000(30 seconds)",nextNodeUpdateIntvTmp);
            }
        }
    }


    @Override
    public void flushSeaIdToIp(String seaId, Set<IpAddress> ipAddresses) {
        log.info("flush seaId:{} to ips:{}",  seaId, ipAddresses);
        StealthConfigObject configObject = getStealthConfigBySeaId(seaId);
        if (Objects.isNull(configObject)) {
            log.error("seaIDMap not contains seaId:{}", seaId);
            return;
        }
        if (ipAddresses == null) {
            log.warn("ips is null.");
        }
        configObject.setDeviceIps(ipAddresses);
    }

    @Override
    public String getSeaIdByDeviceId(DeviceId deviceId){
        for (Map.Entry<String, StealthConfigObject> entry : SEA_ID_MAP.entrySet()) {
            Set<DeviceId>  deviceIdSet = entry.getValue().getDeviceIds();
            if (deviceIdSet.contains(deviceId)){
                return entry.getKey();
            }
        }
        log.error("not get seaId by deviceId:{}", deviceId);
        return null;
    }

    @Override
    public  Set<String> getSeaIds(){
        // 这里直接返回keySet会有问题
        return new HashSet<>(SEA_ID_MAP.keySet());
    }

    @Override
    public Set<IpAddress> getDeviceIps(DeviceId deviceId){
        return interfaceService.getInterfacesByDeviceId(deviceId)
                .stream()
                .map(Interface::ipAddressesList)
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(Collection::stream)
                .filter(intfIp -> intfIp.ipAddress().isIp6())
                .map(intfIp -> intfIp.ipAddress().getIp6Address())
                .collect(Collectors.toSet());
    }

    @Override
    public Set<DeviceId> getAvailablePofDevices(){
        Set<DeviceId> deviceSet = new HashSet<>();
        for (Device device : deviceService.getAvailableDevices()) {
            // 获取可用设备
            if (device.isTableReady() && DeviceUtil.isPof(device.id())){
                deviceSet.add(device.id());
            }
        }
        return deviceSet;
    }
    @Override
    public Set<DeviceId> getStealthConfDevices(String seaId){
        StealthConfigObject configObject = getStealthConfigBySeaId(seaId);
        if (Objects.nonNull(configObject)) {
            // 需要过滤可用的被管理的设备
            //            tmp.retainAll(getStealthDevices());
            return new HashSet<>(configObject.getDeviceIds());
        }
        log.warn("unknown seaId:{} return empty",seaId);
        return new HashSet<>();
    }

    @Override
    public StealthConfigObject getStealthConfigBySeaId(String seaId) {
        return SEA_ID_MAP.get(seaId);
    }

    /**
     * 将配置序列化到对应的seaId
     */
    private StealthConfigObject getStealthNodeByJsonNode(JsonNode stealthNode,Set<DeviceId> currentDevices, Set<String> currentSeaIds){
        /*
        "stealth": {
            "stealthIds": [
            {
                "deviceIds": "pof:000000000000000a,pof:000000000000000b",
                "stealthId": "11223344556677889900",
                "probNumerator": 40,
                "probDenominator": 100,
                "nextNodeNum": 8
            }
            ]
        }
        */
        log.info("handle stealth node:{}",stealthNode);
        // 获取隐匿id
        JsonNode seaIdJsonNode = stealthNode.get(STEALTH_CONFIG_STEALTH_ID_KEY);
        log.info("seaId info:{}",seaIdJsonNode);
        if (seaIdJsonNode == null || !seaIdJsonNode.isTextual()){
            log.error("not get stealthId by key:{}.",STEALTH_CONFIG_STEALTH_ID_KEY);
            return null;
        }
        String seaId = (seaIdJsonNode.asText()).trim();
        if (seaId.length() != STEALTH_ID_MAX_LENGTH || !Pattern.matches("^[a-fA-F0-9]+$", seaId)){
            log.error("seaId:{}  length must equal 40 and can only be hex string", seaId);
            return null;
        }
        // 判断seaId是否重复
        if (currentSeaIds.contains(seaId)){
            log.error("seaId:{} config repeat error", seaId);
            return null;
        }
        // 获取设备
        JsonNode devicesJsonNode = stealthNode.get(STEALTH_CONFIG_DEVICE_ID_KEY);
        if (devicesJsonNode == null || !devicesJsonNode.isTextual()){
            log.error("not get devices by key:{}.",STEALTH_CONFIG_DEVICE_ID_KEY);
            return null;
        }
        String  devices = (devicesJsonNode.asText()).trim();
        if ("".equals(devices)){
            log.error("deviceIds:{} is null or is empty ", devices);
            return null;
        }
        // 用于保存当前seaId对应的所有的设备
        Set<DeviceId> deviceIdSet = new HashSet<>();
        for (String str : devices.split(",")) {
            String deviceStr = str.trim();
            // 如果传入的dpid非法
            if (!DeviceUtil.isDeviceIdValid(deviceStr)){
                log.error("deviceId:{} not valid",deviceStr);
                return null;
            }
            // 判断重复
            if (currentDevices.contains(DeviceId.deviceId(deviceStr))){
                log.error("deviceId:{} repeat",deviceStr);
                return null;
            }

            currentDevices.add(DeviceId.deviceId(deviceStr));
            deviceIdSet.add(DeviceId.deviceId(deviceStr));
        }
        currentSeaIds.add(seaId);
        log.info("read config seaId:{} deviceId:{}", seaId, deviceIdSet);
        // 处理概率
        int probNumerator = probNumeratorDefault;
        int probDenominator = probDenominatorDefault;
        int nextNodeNum = nextNodeNumDefault;

        // 获取概率分母
        JsonNode jsonNodeProDeno = stealthNode.get(STEALTH_CONFIG_STEALTH_PROB_DENOMINATOR_KEY);
        if (jsonNodeProDeno==null || !jsonNodeProDeno.isNumber()){
            log.warn("probDenominator is null or not int so use default:{}", probDenominatorDefault);
        }else {
            probDenominator = Optional.of(jsonNodeProDeno.asInt()).
                    filter(v->v>0).
                    filter(v->v<=STEALTH_PROB_MAX_VALUE).orElse(probDenominatorDefault);
        }
        // 获取概率分子
        JsonNode jsonNodeProNum = stealthNode.get(STEALTH_CONFIG_STEALTH_PROB_NUMERATOR_KEY);
        if (jsonNodeProNum==null || !jsonNodeProNum.isNumber()){
            log.warn("probNumerator is null or not int  so use default value:{}",probNumeratorDefault);
        }else {
            probNumerator = Optional.of(jsonNodeProNum.asInt()).
                    filter(v->v>0).
                    filter(v->v<=STEALTH_PROB_MAX_VALUE).orElse(probNumeratorDefault);
        }
        // 获取下一跳数transfer json config
        JsonNode jsonNextNodeNum = stealthNode.get(STEALTH_CONFIG_STEALTH_NEXT_NODE_NUM_KEY);
        if (jsonNextNodeNum==null || !jsonNextNodeNum.isNumber()){
            log.warn("nextNodeNum is null  or not int use default value:{}", nextNodeNumDefault);
        }else {
            nextNodeNum = Optional.of(jsonNextNodeNum.asInt()).
                    filter(v->v>0).
                    filter(v->v<=STEALTH_MAX_NEXT_NUM).orElse(nextNodeNumDefault);
        }
        // 判断删除在后面，新增不用管
        // 但是更新需要处理
        StealthConfigObject cfg = new StealthConfigObject(seaId, probNumerator, probDenominator, nextNodeNum);
        cfg.setDeviceIds(deviceIdSet);
        return cfg;
    }
    @Override
    public void handleStealConf(JsonNode stealthConfig){
        // 如果是common配置变化则直接处理，如果不是则需要存库
        log.info("get config info:{}",stealthConfig);
        JsonNode commonNode = stealthConfig.get(StealthPropertyConst.STEALTH_CONFIG_COMMON_KEY);
        if (commonNode != null){
            handleCommon(stealthConfig);
        }
        JsonNode objectNode = stealthConfig.get(StealthPropertyConst.STEALTH_CONFIG_KEY);
        if (objectNode != null) {
            handleStealConfNode(stealthConfig);
        }
    }

    public void handleStealConfNode(JsonNode stealthConfigAll){
        JsonNode stealthConfig = stealthConfigAll.get(StealthPropertyConst.STEALTH_CONFIG_KEY);
        log.info("stealth config info:{}",stealthConfig);
        if (stealthConfig == null || stealthConfig.isNull() || stealthConfig.isEmpty()){
            log.info("stealth config is null clear local map：{}",SEA_ID_MAP);
            if (!SEA_ID_MAP.isEmpty()) {
                for (Map.Entry<String, StealthConfigObject> entry: SEA_ID_MAP.entrySet()) {
                    deleteSeaId(entry.getKey(), entry.getValue().getIps());
                }
            }
            SEA_ID_MAP.clear();
            return;
        }
        // 处理有单独配置隐匿的配置情况
        JsonNode stealthConf = stealthConfig.get(STEALTH_CONFIG_STEALTH_IDS_KEY);
        if (stealthConf==null || !stealthConf.isArray()){
            log.error("{} config must be array.", STEALTH_CONFIG_STEALTH_IDS_KEY);
            return;
        }
        Set<DeviceId> historyDevices = new HashSet<>();
        for (Map.Entry<String, StealthConfigObject> entry : SEA_ID_MAP.entrySet()) {
            StealthConfigObject value = entry.getValue();
            historyDevices.addAll(value.getDeviceIds());
        }
        // 用于判断是否有删除的seaId
        Set<String> currentSeaIds = new HashSet<>();
        // 用于判断device是否配置重复了，当前不支持重复配置
        Set<DeviceId> currentDevices = new HashSet<>();
        for (JsonNode stealthNode : stealthConf) {
            StealthConfigObject cfg = getStealthNodeByJsonNode(stealthNode, currentDevices, currentSeaIds);
            if (cfg==null){
                log.warn("config:{} get stealthCfg seaId is null", stealthNode);
                continue;
            }
            log.info("get stealthConfigObj:{}",cfg);
            String seaId = cfg.getSeaId();
            // 执行更新动作
            StealthConfigObject oldCfg = SEA_ID_MAP.get(seaId);
            if (oldCfg != null){
                SEA_ID_MAP.computeIfPresent(seaId, (key, val) -> {
                    cfg.setDeviceIps(oldCfg.getIps());
                    return cfg;
                });
            }else {
                SEA_ID_MAP.put(seaId, cfg);
            }
            if (oldCfg == null || !cfg.getDeviceIds().equals(oldCfg.getDeviceIds()) || oldCfg.isUpdateProb(cfg)){
                stealthFlowRuleService.configUpdate(cfg, oldCfg == null || oldCfg.isUpdateNextNodeNum(cfg));
            }
        }
        historyDevices.removeAll(currentDevices);
        log.info("remove devices:{}",historyDevices);
        historyDevices.forEach(stealthFlowRuleService::offlineDevice);
        // 删除已经删除的
        // 如果是存在新增的话会在定时任务中看到
        Set<String> tmpRemove = new HashSet<>();
        log.info("currentSeaIds:{}", currentSeaIds);
        for (Map.Entry<String, StealthConfigObject> entry : SEA_ID_MAP.entrySet()) {
            String key = entry.getKey();
            StealthConfigObject value = entry.getValue();
            // 进行相应的操作
            if (!currentSeaIds.contains(key)){
                log.info("seaId:{} has removed", key);
                // 这里要过滤一下设备，因为有可能这个设备从seaId:A换到了B
                value.getDeviceIds()
                        .stream()
                        .filter(deviceId -> !currentDevices.contains(deviceId))
                        .forEach(stealthFlowRuleService::offlineDevice);
                tmpRemove.add(key);
                deleteSeaId(key,getStealthConfigBySeaId(key).getIps());
            }
        }
        log.info("remove seaId:{}", tmpRemove);
        tmpRemove.forEach(SEA_ID_MAP::remove);
    }
    private void parseGlobalNa(JsonNode commonConfig){
        JsonNode seaepGlobalNaJsonNode = commonConfig.get(CommonConstants.CONFIG_KEY_SEAEP_GLOBAL_NA);
        if (seaepGlobalNaJsonNode==null || !seaepGlobalNaJsonNode.isObject() || !seaepGlobalNaJsonNode.fieldNames().hasNext()){
            log.error("seaepGlobalNa is null or not string");
            return;
        }
        String seaepGlobalNa  =  (seaepGlobalNaJsonNode.fieldNames().next()).trim();
        if ("".equals(seaepGlobalNa) || !isValidIP(seaepGlobalNa)){
            log.info("seaepGlobalNa：{} incorrect", seaepGlobalNa);
            return;
        }
        JsonNode seaepGlobalPortJsonNode = commonConfig.get(CommonConstants.CONFIG_KEY_SEAEP_GLOBAL_PORT);
        if (seaepGlobalPortJsonNode==null || !seaepGlobalPortJsonNode.isInt()){
            log.info("seaepGlobalPort is null or not int");
            return;
        }
        Integer seaepGlobalPort = seaepGlobalPortJsonNode.asInt(STEALTH_SEA_EP_PORT_DEFAULT);
        if (seaepGlobalPort.equals(0) || seaepGlobalPort > SERVER_PORT_MAX || seaepGlobalPort < 0){
            log.info("seaepGlobalPort：{} incorrect", seaepGlobalPort);
            return;
        }
        if (!Objects.equals(seaepGlobalNa, seaepNA)){
            log.info("update seaepNA old:{} new:{}",seaepNA, seaepGlobalNa);
            seaepNA = seaepGlobalNa;
        }
        if (!Objects.equals(seaepGlobalPort, seaepPort)){
            log.info("update seaepPort old:{} new:{}",seaepPort, seaepGlobalPort);
            seaepPort = seaepGlobalPort;
        }
    }
    private void parseLevel1Na(JsonNode commonConfig){
        // 增强解析
        JsonNode seaepLevel1NaJsonNode = commonConfig.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL1_NA);
        if (seaepLevel1NaJsonNode==null || !seaepLevel1NaJsonNode.isObject()|| !seaepLevel1NaJsonNode.fieldNames().hasNext()){
            log.error("seaepLevel1Na is null or not string");
            return;
        }
        String seaepLevel1NaTmp  =  (seaepLevel1NaJsonNode.fieldNames().next()).trim();
        if ("".equals(seaepLevel1NaTmp) || !isValidIP(seaepLevel1NaTmp)){
            log.info("seaepLevel1Na：{} incorrect", seaepLevel1NaTmp);
            return;
        }
        JsonNode seaepLevel1PortJsonNode = commonConfig.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL1_PORT);
        if (seaepLevel1PortJsonNode==null || !seaepLevel1PortJsonNode.isInt()){
            log.info("eaepLevel1Port is null or not int");
            return;
        }
        Integer seaepLevel1PortTmp = seaepLevel1PortJsonNode.asInt();
        if (seaepLevel1PortTmp.equals(0) || seaepLevel1PortTmp > SERVER_PORT_MAX || seaepLevel1PortTmp < 0){
            log.info("eaepLevel1Port：{} incorrect", seaepLevel1PortTmp);
            return;
        }
        if (!Objects.equals(seaepLevel1NA, seaepLevel1NaTmp)){
            log.info("update seaepLevel1NA old:{} new:{}",seaepLevel1NA, seaepLevel1NaTmp);
            seaepLevel1NA = seaepLevel1NaTmp;
        }
        if (!Objects.equals(seaepLevel1Port, seaepLevel1PortTmp)){
            log.info("update seaepLevel1Port old:{} new:{}",seaepLevel1Port, seaepLevel1PortTmp);
            seaepLevel1Port = seaepLevel1PortTmp;
        }
    }
    public void handleCommon(JsonNode commonConfigObj){
        if (commonConfigObj == null || commonConfigObj.isNull() || commonConfigObj.isEmpty()){
            log.info("common config is null");
            return;
        }
        JsonNode commonConfig = commonConfigObj.get(StealthPropertyConst.STEALTH_CONFIG_COMMON_KEY);
        log.info("common config info:{}",commonConfig);
        if (commonConfig == null || commonConfig.isNull() || commonConfig.isEmpty()){
            log.info("common config is null");
            return;
        }
        parseGlobalNa(commonConfig);
        parseLevel1Na(commonConfig);
    }
    @Override
    public Integer getSeaepLevel(){
        return seaepLevel;
    }
    @Override
    public Integer getNodeUpdateIntv(){
        return nextNodeUpdateIntv;
    }
    @Override
    public Integer getSeaepTryIntv(){
        return seaepTryIntv;
    }

    @Override
    public Integer getSeaepTryMax(){
        return seaepTryMax;
    }

    @Override
    public Integer getSeaepTTL(){
        return seaepTTL;
    }

    @Override
    public Integer getSeaepPort(){
        if (seaepLevel==1){
            return seaepLevel1Port;
        }
        return seaepPort;
    }
    @Override
    public String getSeaepNa(){
        if (seaepLevel==1){
            return seaepLevel1NA;
        }
        return seaepNA;
    }
}