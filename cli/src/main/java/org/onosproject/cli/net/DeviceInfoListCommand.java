package org.onosproject.cli.net;


import org.apache.commons.lang3.StringUtils;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.config.basics.DeviceInfoConfig;
import org.onosproject.net.device.DeviceInfoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2023/11/15 10:40
 * DeviceInfoListCommand
 */
@Service
@Command(scope = "onos", name = "device-info-list",
        description = "List device infos. For example: device-info-list")
public class DeviceInfoListCommand extends AbstractShellCommand {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private static final String DEVICE_ID = "DeviceId";
    private static final String FORMAT = "%s nodeType=[%s] upBandwidth=[%s] downBandwidth=[%s] province=[%s, %d]";

    @Argument(index = 0, name = "uri", description = "Device ID",
            required = false, multiValued = false)
    private String uri = null;

    @Override
    protected void doExecute() {
        DeviceId deviceId;
        if (StringUtils.isNotBlank(uri)) {
            deviceId = DeviceId.deviceId(uri);
        } else {
            deviceId = null;
        }
        DeviceInfoService deviceInfoService = get(DeviceInfoService.class);
        //根据device的uri进行排序
        Map<DeviceId, DeviceInfoConfig> deviceInfoMap = new TreeMap<>(Comparator.comparing(DeviceId::uri));
        if (Objects.nonNull(deviceId)) {
            Optional<DeviceInfoConfig> devInfOptional = deviceInfoService.get(deviceId);
            if (devInfOptional.isPresent()) {
                deviceInfoMap.put(deviceId, devInfOptional.get());
            }
        } else {
            deviceInfoMap = deviceInfoService.getDeviceInfos();
        }
        printDeviceInfo(deviceInfoMap);
    }

    private void printDeviceInfo(Map<DeviceId, DeviceInfoConfig> deviceInfoMap) {
        //print device info
        deviceInfoMap.forEach(this::printDeviceInfoFromConfig);
        //print stat count
        printCount(deviceInfoMap);
    }

    private void printCount(Map<DeviceId, DeviceInfoConfig> deviceInfoMap) {
        print("");
        Map<Device.NodeType, List<DeviceInfoConfig>> nodeTypeListMap = deviceInfoMap.values().stream().collect(Collectors.groupingBy(DeviceInfoConfig::getNodeType));
        nodeTypeListMap.forEach((k, v) -> {
            print("nodeType=%s,count=%d", k.name(), v.size());
            print("");
        });
    }

    private void printDeviceInfoFromConfig(DeviceId did, DeviceInfoConfig devInfoCfg) {
        print(FORMAT, did, devInfoCfg.getNodeType(), devInfoCfg.getUpBandwidth(), devInfoCfg.getDownBandwidth(),
                devInfoCfg.getProvince(), devInfoCfg.getProvince().provinceCode());
    }
}