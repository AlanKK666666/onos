package nnnmc.seanet.idp.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.idp.api.IdpConfigService;
import org.onlab.util.Tools;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.osgi.service.component.ComponentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.util.*;

import static nnnmc.seanet.idp.consts.PropertyConst.*;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpConfigServiceImpl implements IdpConfigService, ConfigListener {
    private final Logger log = LoggerFactory.getLogger(IdpConfigServiceImpl.class);

    private DeviceService deviceService;
    private MastershipService mastershipService;

    private String seaepNA = IDP_SEA_EP_NA_DEFAULT;
    private Integer seaepPort = IDP_SEA_EP_PORT_DEFAULT;
    private Integer seaepLevel1Port = IDP_SEA_EP_LEVEL1_PORT_DEFAULT;
    private String seaepLevel1NA = IDP_SEA_EP_LEVEL1_NA_DEFAULT;
    private Integer flowSoftTimeOut = IDP_FLOW_SOFT_TIMEOUT_DEFAULT;
    private Integer cacheTimeOut = IDP_CACHE_TIMEOUT_DEFAULT;
    private Integer cacheUpdateIntv = IDP_CACHE_UPDATE_INTV_DEFAULT;
    private Integer seaepTryMax = IDP_SEA_EP_TRY_MAX_DEFAULT;
    private Integer cacheHitCountAlert = IDP_CACHE_HIT_COUNT_ALERT_DEFAULT;
    private Integer seaepTryIntv = IDP_SEA_EP_TRY_INTV_DEFAULT;
    private Integer seaepLevel = IDP_SEA_EP_LEVEL_DEFAULT;



    private IdpConfigServiceImpl() {
    }

    private static class SingletonInstance {

        private static final IdpConfigServiceImpl INSTANCE = new IdpConfigServiceImpl();
    }

    public static IdpConfigServiceImpl getInstance() {
        return SingletonInstance.INSTANCE;
    }

    public void init(DeviceService deviceService,MastershipService mastershipService){
        this.deviceService = deviceService;
        this.mastershipService = mastershipService;
    }

    @Override
    public String getSeaepNA(){
        if (seaepLevel==1){
            return seaepLevel1NA;
        }
        return seaepNA;
    }
    @Override
    public Integer getSeaepPort()
    {
        if (seaepLevel==1){
            return seaepLevel1Port;
        }
        return seaepPort;
    }
    @Override
    public Integer getFlowSoftTimeOut(){
        return flowSoftTimeOut;
    }
    @Override
    public Integer getCacheTimeOut(){
        return cacheTimeOut;
    }
    @Override
    public Integer getCacheUpdateIntv(){
        return cacheUpdateIntv;
    }
    @Override
    public Integer getSeaepTryMax(){
        return seaepTryMax;
    }
    @Override
    public Integer getCacheHitCountAlert(){
        return cacheHitCountAlert;
    }
    @Override
    public Integer getSeaepTryIntv(){
        return seaepTryIntv;
    }

    @Override
    public Integer getSeaepLevel(){
        return seaepLevel;
    }

    private static boolean isValidIp(String ipAddress) {
        try {
            InetAddress inetAddress = InetAddress.getByName(ipAddress);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    public boolean isValidIP(String ipAddress) {
        try {
            InetAddress inetAddress = InetAddress.getByName(ipAddress);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public  void onConfigChange(ObjectNode changeConfig){
        log.info("common config change :{}",changeConfig);
        handleConfig(changeConfig);
    };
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
        if (seaepGlobalPortJsonNode==null || !seaepGlobalPortJsonNode.isNumber()){
            log.info("seaepGlobalPort is null or not number");
            return;
        }
        Integer seaepGlobalPort = seaepGlobalPortJsonNode.asInt(IDP_SEA_EP_PORT_DEFAULT);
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
        if (seaepLevel1NaJsonNode==null || !seaepLevel1NaJsonNode.isObject() || !seaepLevel1NaJsonNode.fieldNames().hasNext()){
            log.error("seaepLevel1Na is null or not string");
            return;
        }
        String seaepLevel1NaTmp  =  (seaepLevel1NaJsonNode.fieldNames().next()).trim();
        if ("".equals(seaepLevel1NaTmp) || !isValidIP(seaepLevel1NaTmp)){
            log.info("seaepLevel1Na：{} incorrect", seaepLevel1NaTmp);
            return;
        }
        JsonNode seaepLevel1PortJsonNode = commonConfig.get(CommonConstants.CONFIG_KEY_SEAEP_LEVEL1_PORT);
        if (seaepLevel1PortJsonNode==null || !seaepLevel1PortJsonNode.isNumber()){
            log.info("eaepLevel1Port is null or not number");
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
    public void handleConfig(JsonNode commonConfigObj){
        if (commonConfigObj == null || commonConfigObj.isNull() || commonConfigObj.isEmpty()){
            log.info("common config is null");
            return;
        }
        JsonNode commonConfig = commonConfigObj.get(COMMON_CONFIG_KEY);
        log.info("common config info:{}",commonConfig);
        if (commonConfig == null || commonConfig.isNull() || commonConfig.isEmpty()){
            log.info("common config is null");
            return;
        }
        parseGlobalNa(commonConfig);
        parseLevel1Na(commonConfig);
    }

    @Override
    public void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        int flowSoftTimeOutTmp  = Tools.getIntegerProperty(properties, IDP_FLOW_SOFT_TIMEOUT,   IDP_FLOW_SOFT_TIMEOUT_DEFAULT);
        if (flowSoftTimeOutTmp <0){
            log.error("flowSoftTimeOut can not lee than 0.");
        }else {
            flowSoftTimeOut = flowSoftTimeOutTmp;
        }
        int seaepTryMaxTmp = Tools.getIntegerProperty(properties, IDP_SEA_EP_TRY_MAX,   IDP_SEA_EP_TRY_MAX_DEFAULT);
        if (seaepTryMaxTmp <0){
            log.error("seaepTryMax can not lee than 0.");
        }else {
            seaepTryMax = seaepTryMaxTmp;
        }
        int seaepTryIntvTmp = Tools.getIntegerProperty(properties, IDP_SEA_EP_TRY_INTV,   IDP_SEA_EP_TRY_INTV_DEFAULT);
        if (seaepTryIntvTmp <0){
            log.error("seaepTryIntv can not lee than 0.");
        }else {
            seaepTryIntv = seaepTryIntvTmp;
        }
        int seaepLevelTmp = Tools.getIntegerProperty(properties, IDP_SEA_EP_LEVEL,   IDP_SEA_EP_LEVEL_DEFAULT);
        if (seaepLevelTmp>3 || seaepLevelTmp<0){
            log.error("seaepLevel only be between 0 to 3");
        }else {
            log.info("update seaepLevel :{} to {}", seaepLevel, seaepLevelTmp);
            seaepLevel = seaepLevelTmp;
        }
    }
    @Override
    public Set<DeviceId> getPofDevices(){
        Set<DeviceId> result =  new HashSet<>();
        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            if  (mastershipService.isLocalMaster(deviceId)){
                if (DeviceUtil.isPof(deviceId) && deviceService.isAvailable(deviceId)) {
                    result.add(deviceId);
                }
            }
        }
        return result;
    }

}
