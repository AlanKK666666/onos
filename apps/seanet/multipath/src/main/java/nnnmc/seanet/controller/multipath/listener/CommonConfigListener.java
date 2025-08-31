package nnnmc.seanet.controller.multipath.listener;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import nnnmc.seanet.controller.multipath.seaep.SeaepInfo;
import nnnmc.seanet.controller.multipath.seaep.SeaepLevel;
import nnnmc.seanet.controller.multipath.service.MultipathRelayNodeService;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author fany
 * @since 2024/06/05
 **/
public class CommonConfigListener implements ConfigListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(CommonConfigListener.class);

    private MultipathDbService multipathDbService;
    private MultipathRelayNodeService multipathRelayNodeService;

    public CommonConfigListener(MultipathDbService multipathDbService,
                                MultipathRelayNodeService multipathRelayNodeService) {
        this.multipathDbService = multipathDbService;
        this.multipathRelayNodeService = multipathRelayNodeService;
    }

    @Override
    public void onConfigChange(ObjectNode changeConfig) {
        LOGGER.info("common config change");

        Map<DeviceId, Map<SeaepLevel, Set<SeaepInfo>>> oldDeviceSeaepInfoMap = deepCopy(AppConfig.getDeviceSeaepInfoMap());

        AppConfig.parseCommonConfig(changeConfig);
        Map<DeviceId, Map<SeaepLevel, Set<SeaepInfo>>> newDeviceSeaepInfoMap = AppConfig.getDeviceSeaepInfoMap();

        Map<String, String> allRelayDevice = multipathDbService.getAllRelayDevice();
        for (Map.Entry<String, String> entry : allRelayDevice.entrySet()) {
            String deviceIdStr = entry.getKey();
            String seaIdStr = entry.getValue();
            DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
            SeaId auxSeaId = SeaId.valueOf(seaIdStr);

            Set<SeaepInfo> oldSeaepInfo = oldDeviceSeaepInfoMap.getOrDefault(deviceId, new HashMap<>()).getOrDefault(MultipathConsts.DEFAULT_SEAEP_LEVEL, new HashSet<>());
            Set<SeaepInfo> newSeaepInfo = newDeviceSeaepInfoMap.getOrDefault(deviceId, new HashMap<>()).getOrDefault(MultipathConsts.DEFAULT_SEAEP_LEVEL, new HashSet<>());
            if (oldSeaepInfo.equals(newSeaepInfo)) {
                continue;
            }
            LOGGER.info("seaep info update for device {}", deviceId);
            Map<SeaepLevel, Set<SeaepInfo>> oldSeaepLevel = oldDeviceSeaepInfoMap.getOrDefault(deviceId, new HashMap<>());
            multipathRelayNodeService.unRegisterRelayIp(deviceIdStr, auxSeaId, oldSeaepLevel);
            multipathRelayNodeService.removeResolveRelayNode(oldSeaepInfo);
            multipathRelayNodeService.registerRelayIp(deviceIdStr, auxSeaId); // register to new seaep
        }
    }

    private Map<DeviceId, Map<SeaepLevel, Set<SeaepInfo>>> deepCopy(Map<DeviceId, Map<SeaepLevel, Set<SeaepInfo>>> original) {
        Map<DeviceId, Map<SeaepLevel, Set<SeaepInfo>>> copy = new ConcurrentHashMap<>();
        for (Map.Entry<DeviceId, Map<SeaepLevel, Set<SeaepInfo>>> entry : original.entrySet()) {
            DeviceId deviceIdCopy = entry.getKey();

            Map<SeaepLevel, Set<SeaepInfo>> innerMapCopy = new HashMap<>();
            for (Map.Entry<SeaepLevel, Set<SeaepInfo>> innerEntry : entry.getValue().entrySet()) {
                SeaepLevel seaepLevelCopy = innerEntry.getKey();

                Set<SeaepInfo> infoSetCopy = new HashSet<>(innerEntry.getValue());
                innerMapCopy.put(seaepLevelCopy, infoSetCopy);
            }
            copy.put(deviceIdCopy, innerMapCopy);
        }
        return copy;
    }

}