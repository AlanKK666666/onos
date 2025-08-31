package nnnmc.seanet.controller.multipath.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import nnnmc.seanet.controller.multipath.cache.MultipathCacheService;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import nnnmc.seanet.controller.multipath.service.MultipathConfigService;
import nnnmc.seanet.controller.multipath.service.MultipathFlowRuleService;
import nnnmc.seanet.controller.multipath.service.MultipathMetadataService;
import org.apache.commons.lang3.StringUtils;
import org.onosproject.cfg.ConfigService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * 多路径设备上下线监听器
 *
 */
public class MultipathDeviceListener implements DeviceListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathDeviceListener.class);

    private final MultipathFlowRuleService multipathFlowRuleService;
    private final MultipathCacheService cacheService;
    private final ConfigService configService;
    private final MultipathConfigService multipathConfigService;
    private final MultipathDbService multipathDbService;
    private final DeviceService deviceService;
    private final MastershipService mastershipService;
    private final MultipathMetadataService multipathMetadataService;

    public MultipathDeviceListener(MultipathFlowRuleService multipathFlowRuleService,
                                   MultipathCacheService cacheService,
                                   ConfigService configService,
                                   MultipathConfigService multipathConfigService,
                                   MultipathDbService multipathDbService,
                                   DeviceService deviceService,
                                   MastershipService mastershipService,
                                   MultipathMetadataService multipathMetadataService) {
        this.multipathFlowRuleService = multipathFlowRuleService;
        this.cacheService = cacheService;
        this.configService = configService;
        this.multipathConfigService = multipathConfigService;
        this.multipathDbService = multipathDbService;
        this.deviceService = deviceService;
        this.mastershipService = mastershipService;
        this.multipathMetadataService = multipathMetadataService;
    }

    @Override
    public void event(DeviceEvent event) {
        DeviceId deviceId = event.subject().id();

        // mastershipService.isLocalMaster(deviceId)
        if (!DeviceUtil.isPof(deviceId)) {
            LOGGER.info("multipath reveive device event, but not pof device or not master node {}", deviceId.toString());
            return;
        }

        // 设备就绪，下发多路径表项
        if (event.type() == DeviceEvent.Type.DEVICE_TABLE_READY) {
            cacheService.cleanTimeoutCacheByDevice(deviceId);
            LOGGER.info("multipath reveive DEVICE_TABLE_READY event, device is {}", deviceId.toString());

            ObjectNode configObjectNode = configService.getConfig(MultipathConsts.MULTIPATH_CONFIG_KEY);
            JsonNode multipathJsonNode = configObjectNode.get(MultipathConsts.MULTIPATH_CONFIG);
            Map<String, String> configRelayDevice = multipathConfigService.getRelayNodeConfigInfo(multipathJsonNode);
            List<RelayNextHop> relayNextHopList = multipathFlowRuleService.getDeviceUsedRelayNextHopList(deviceId);
            multipathFlowRuleService.removeFlowRuleForDevice(deviceId);

            String seaIdInfo = configRelayDevice.get(deviceId.toString());
            if (StringUtils.isNotEmpty(seaIdInfo)) { // 上线的是个中继节点
                multipathDbService.addRelayDevice(deviceId.toString(), seaIdInfo);
                multipathFlowRuleService.registerRelaySeaid(deviceId.toString(), seaIdInfo);
                multipathFlowRuleService.updateEntryAfterResolve();
            } else {
                relayNextHopList.forEach(relayNextHop -> multipathFlowRuleService.applyFlowRuleForDevice(deviceId, relayNextHop));
                multipathMetadataService.applyDeviceGlobalMetaData(deviceId);
            }
            multipathFlowRuleService.applyAlgFlowRuleForDevice(deviceId);
        } else if (event.type() == DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED && !deviceService.isAvailable(deviceId)) {
            LOGGER.info("the device {} status becomes unavailable", deviceId);
            if (multipathConfigService.configContainDevice(deviceId.toString())) {
                multipathFlowRuleService.unRegisterRelaySeaid(deviceId.toString(), multipathDbService.getRelayDeviceSeaIdInfo(deviceId.toString()));
                multipathFlowRuleService.updateEntryAfterResolve(); // update entry now
                multipathDbService.deleteRelayDevice(deviceId);
            }
        }
    }

}
