package nnnmc.seanet.controller.multipath.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Sets;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.MiddleNodeResolve;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.cfg.ConfigService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 处理网管下发的配置
 *
 * @author fany
 * @since 2024/02/06
 **/
public class MultipathConfigService {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathConfigService.class);

    private final String configRelayNodeStr = "relayNode";
    private final String configSeaIdStr = "SEAID";
    private final String configDeviceIdStr = "deviceId";

    private final String configMiddleNodeResolveStr = "NRSConf";
    private final String configSourceDstPeStr = "sourceDstPe";
    private final String configSeaepLevel1NaStr = "seaepLevel1Na";
    private final String configSeaepLevel1PortStr = "seaepLevel1Port";

    private final ConfigService configService;
    private final MultipathRelayNodeService multipathRelayNodeService;
    private final MultipathDbService multipathDbService;
    private final DeviceService deviceService;

    public MultipathConfigService(ConfigService configService,
                                  MultipathRelayNodeService multipathRelayNodeService,
                                  MultipathDbService multipathDbService,
                                  DeviceService deviceService) {
        this.configService = configService;
        this.multipathRelayNodeService = multipathRelayNodeService;
        this.multipathDbService = multipathDbService;
        this.deviceService = deviceService;
        initConfig();
    }

    public void initConfig() {
        ObjectNode commonConfigObjectNode = configService.getConfig(CommonConstants.CONFIG_KEY_COMMON);
        AppConfig.parseRemoteConfig(commonConfigObjectNode); // common config

        ObjectNode configObjectNode = configService.getConfig(MultipathConsts.MULTIPATH_CONFIG_KEY);
        dealConfigInfo(configObjectNode);
    }

    private void dealConfigInfo(JsonNode configObjectNode) {
        if (Objects.isNull(configObjectNode)) {
            LOGGER.error("get multipath config key is null");
            initRelayInfo();
            return;
        }
        JsonNode multipathJsonNode = configObjectNode.get(MultipathConsts.MULTIPATH_CONFIG);
        if (Objects.isNull(multipathJsonNode)) {
            LOGGER.error("get multipath json is null");
            initRelayInfo();
            return;
        }
        JsonNode relayNodeJsonNode = multipathJsonNode.get(configRelayNodeStr);
        if (Objects.isNull(relayNodeJsonNode)) {
            LOGGER.error("get relay node json is null");
            initRelayInfo();
            return;
        }
        multipathDbService.deleteAllRelayDevice();

        dealMultipathResolveConfig(multipathJsonNode.get(configMiddleNodeResolveStr));

        for (Iterator<JsonNode> it = relayNodeJsonNode.elements(); it.hasNext(); ) {
            JsonNode node = it.next();
            String deviceIdStr = node.get(configDeviceIdStr).asText();
            String seaIdStr = node.get(configSeaIdStr).asText();

            if (StringUtils.isEmpty(deviceIdStr) || StringUtils.isEmpty(seaIdStr)) {
                LOGGER.warn("relay node seaid or deviceId is null");
                continue;
            }
            if (!deviceService.isAvailable(DeviceId.deviceId(deviceIdStr))) {
                LOGGER.warn("this config device {} is not available, dont register ip to resolve", deviceIdStr);
                continue;
            }

            String[] seaIdStrArr = seaIdStr.split(MultipathConsts.COMMA);
            for (String seaId : seaIdStrArr) {
                LOGGER.debug("device {} is relay device, register relay ip", deviceIdStr);
                multipathRelayNodeService.registerRelayIp(deviceIdStr, SeaId.valueOf(seaId));
            }

            multipathDbService.addRelayDevice(deviceIdStr, seaIdStr);
        }
    }

    private void dealMultipathResolveConfig(JsonNode resolveJsonNode) {
        if (Objects.isNull(resolveJsonNode)) {
            LOGGER.error("get resolve node json is null");
            return;
        }

        for (Iterator<JsonNode> it = resolveJsonNode.elements(); it.hasNext(); ) {
            JsonNode node = it.next();
            Iterator<JsonNode> srcDstPeElement = node.get(configSourceDstPeStr).elements();
            String seaepLevel1NaStr = node.get(configSeaepLevel1NaStr).asText();
            String seaepLevel1PortStr = node.get(configSeaepLevel1PortStr).asText();

            if (!srcDstPeElement.hasNext() || StringUtils.isEmpty(seaepLevel1NaStr) || StringUtils.isEmpty(seaepLevel1PortStr)) {
                LOGGER.warn("resolve config is null");
                continue;
            }

            while (srcDstPeElement.hasNext()) {
                String srcDstPeStr = srcDstPeElement.next().asText();
                multipathDbService.addMiddleNodeResolveConfig(srcDstPeStr, seaepLevel1NaStr, seaepLevel1PortStr);
            }
        }
    }

    public Set<MiddleNodeResolve> getMiddleNodeResolveConfigInfo(JsonNode multipathJsonNode) {
        Set<MiddleNodeResolve> middleNodeResolveSet = new HashSet<>();

        if (Objects.isNull(multipathJsonNode)) {
            LOGGER.error("get resolve node json is null");
            return middleNodeResolveSet;
        }

        JsonNode resolveJsonNode = multipathJsonNode.get(configMiddleNodeResolveStr);
        if (Objects.isNull(resolveJsonNode)) {
            LOGGER.error("get resolve node json is null");
            return middleNodeResolveSet;
        }

        for (Iterator<JsonNode> it = resolveJsonNode.elements(); it.hasNext();) {
            JsonNode node = it.next();
            Iterator<JsonNode> srcDstPeElement = node.get(configSourceDstPeStr).elements();
            String seaepLevel1NaStr = node.get(configSeaepLevel1NaStr).asText();
            String seaepLevel1PortStr = node.get(configSeaepLevel1PortStr).asText();

            if (!srcDstPeElement.hasNext() || StringUtils.isEmpty(seaepLevel1NaStr) || StringUtils.isEmpty(seaepLevel1PortStr)) {
                LOGGER.warn("resolve config is null");
                continue;
            }

            while (srcDstPeElement.hasNext()) {
                String srcDstPe = srcDstPeElement.next().asText();
                MiddleNodeResolve middleNodeResolve = new MiddleNodeResolve(srcDstPe, seaepLevel1NaStr, seaepLevel1PortStr);
                middleNodeResolveSet.add(middleNodeResolve);
            }
        }

        return middleNodeResolveSet;
    }

    public void updateMultipathResolveConfig(Set<MiddleNodeResolve> newMiddleNodeResolve) {
        Set<MiddleNodeResolve> oldMiddleNodeResolve = multipathDbService.getAllMiddleNodeResolve();

        Sets.SetView<MiddleNodeResolve> intersection = Sets.intersection(oldMiddleNodeResolve, newMiddleNodeResolve);
        intersection.forEach(middleNodeResolve -> {
            multipathDbService.updateMiddleNodeResolveConfig(
                    middleNodeResolve.getSourceDstPe(),
                    middleNodeResolve.getSeaepLevel1Na(),
                    middleNodeResolve.getSeaepLevel1Port());
            LOGGER.info("update multipath resolve config, sourceDstPe {}", middleNodeResolve.getSourceDstPe());
        });

        Sets.SetView<MiddleNodeResolve> removeInfo = Sets.difference(oldMiddleNodeResolve, newMiddleNodeResolve);
        removeInfo.forEach(middleNodeResolve -> {
            multipathDbService.deleteMiddleNodeResolve(middleNodeResolve.getSourceDstPe());
            LOGGER.info("remove multipath resolve config, sourceDstPe {}", middleNodeResolve.getSourceDstPe());
        });

        Sets.SetView<MiddleNodeResolve> addInfo = Sets.difference(newMiddleNodeResolve, oldMiddleNodeResolve);
        addInfo.forEach(middleNodeResolve -> {
            multipathDbService.addMiddleNodeResolveConfig(
                            middleNodeResolve.getSourceDstPe(),
                            middleNodeResolve.getSeaepLevel1Na(),
                            middleNodeResolve.getSeaepLevel1Port());
            LOGGER.info("add multipath resolve config, sourceDstPe {}", middleNodeResolve.getSourceDstPe());
        });
    }

    private void initRelayInfo() {
        Map<String, String> relayDeviceInfo = multipathDbService.getAllRelayDevice();

        for (Map.Entry<String, String> entry : relayDeviceInfo.entrySet()) {
            String deviceId = entry.getKey();
            String[] seaIdStrArr = entry.getValue().split(MultipathConsts.COMMA);

            if (deviceService.isAvailable(DeviceId.deviceId(deviceId))) {
                for (String seaId : seaIdStrArr) {
                    multipathRelayNodeService.registerRelayIp(deviceId, SeaId.valueOf(seaId));
                }
            }
        }
    }

    public Map<String, String> getRelayNodeConfigInfo(JsonNode multipathJsonNode) {
        // deviceId, seaId
        Map<String, String> configRelayDeviceInfo = new HashMap<>();

        Map<String, String> oldRelayDevice = multipathDbService.getAllRelayDevice();

        if (Objects.isNull(multipathJsonNode)) {
            LOGGER.error("get multipath json is null");
            return oldRelayDevice;
        }
        JsonNode relayNodeJsonNode = multipathJsonNode.get(configRelayNodeStr);
        if (relayNodeJsonNode == null) {
            LOGGER.warn("get relay node json is null");
            return oldRelayDevice;
        }

        for (Iterator<JsonNode> it = relayNodeJsonNode.elements(); it.hasNext(); ) {
            JsonNode node = it.next();
            String deviceIdStr = node.get(configDeviceIdStr).asText();
            String seaIdStr = node.get(configSeaIdStr).asText();

            if (Objects.isNull(seaIdStr) || Objects.isNull(deviceIdStr)) {
                LOGGER.warn("update failed, deviceId or seaId must no null.");
                return oldRelayDevice;
            }

            configRelayDeviceInfo.put(deviceIdStr, seaIdStr);
        }

        return configRelayDeviceInfo;
    }

    public boolean configContainDevice(String deviceId) {
        Set<String> deviceSet = getConfigDevice();
        return deviceSet.contains(deviceId);
    }

    public Set<String> getConfigDevice() {
        return multipathDbService.getAllRelayDevice().keySet();
    }

    public Map<String, String> getConfigDeviceIdSeaId() {
        return multipathDbService.getAllRelayDevice();
    }

    public Map<String, Set<String>> getConfigSeaIdDeviceId() {
        Map<String, String> allRelayDevice = multipathDbService.getAllRelayDevice();
        Map<String, Set<String>> seaIdDeviceId = allRelayDevice.entrySet().stream()
                .flatMap(entry -> Arrays.stream(entry.getValue().split(MultipathConsts.COMMA))
                        .map(seaId -> new AbstractMap.SimpleEntry<>(seaId, entry.getKey())))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())
                ));
        return seaIdDeviceId;
    }

}
