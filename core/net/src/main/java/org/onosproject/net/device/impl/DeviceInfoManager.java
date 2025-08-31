package org.onosproject.net.device.impl;

import org.apache.commons.collections.MapUtils;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Province;
import org.onosproject.net.config.NetworkConfigService;
import org.onosproject.net.config.basics.DeviceAnnotationConfig;
import org.onosproject.net.config.basics.DeviceInfoConfig;
import org.onosproject.net.device.DeviceInfoService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * @author puhaiyang
 * @since 2024/2/2 16:17
 * DeviceInfoManager
 */
@Component(immediate = true,
        service = {DeviceInfoService.class})
public class DeviceInfoManager implements DeviceInfoService {

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigService netcfgService;
    private static final Class<DeviceId> SUBJECT_CLASS = DeviceId.class;
    private static final Class<DeviceAnnotationConfig> CONFIG_CLASS = DeviceAnnotationConfig.class;

    @Override
    public void add(DeviceId deviceId, Integer type, Integer upBandwidth, Integer downBandwidth, String province)
            throws IllegalArgumentException {
        DeviceAnnotationConfig cfg = netcfgService.getConfig(deviceId, DeviceAnnotationConfig.class);
        if (cfg == null) {
            cfg = new DeviceAnnotationConfig(deviceId);
        }

        if (upBandwidth < 0 || downBandwidth < 0) {
            throw new IllegalArgumentException("bandwidth must can`t be less than 0");
        }

        Device.NodeType nodeType;
        if (Objects.nonNull(type)) {
            if (Device.NodeType.contains(type)) {
                nodeType = Device.NodeType.typeOf(type);
                cfg.annotation(DeviceInfoConfig.NODE_TYPE, nodeType.typeCode().toString());
            } else {
                throw new IllegalArgumentException("device type can`t be " + type);
            }
            Province provinceType;
            if (Objects.nonNull(province)) {
                provinceType = Province.getProvinceByName(province);
                if (provinceType != Province.UNKNOWN) {
                    cfg.annotation(DeviceInfoConfig.PROVINCE, provinceType.name());
                } else {
                    throw new IllegalArgumentException("province not exist: " + province);
                }
                cfg.annotation(DeviceInfoConfig.UP_BANDWIDTH, upBandwidth.toString());
                cfg.annotation(DeviceInfoConfig.DOWN_BANDWIDTH, downBandwidth.toString());

                //apply to config
                netcfgService.applyConfig(deviceId, DeviceAnnotationConfig.class, cfg.node());
            }
        }
    }

    @Override
    public boolean remove(DeviceId deviceId) throws IllegalArgumentException {
        final String fmt = "%s device-info-remove ";
        final String alreadyClearMsg = String.format(fmt + "already clear", deviceId.toString());
        DeviceAnnotationConfig cfg = netcfgService.getConfig(deviceId, DeviceAnnotationConfig.class);
        if (cfg == null) {
            throw new IllegalArgumentException(alreadyClearMsg);
        }
        if (MapUtils.isNotEmpty(cfg.annotations())) {
            DeviceInfoConfig deviceInfoConfig = DeviceInfoConfig.valueOf(cfg.annotations());
            if (deviceInfoConfig != null) {
                cfg.annotation(DeviceInfoConfig.NODE_TYPE);
                cfg.annotation(DeviceInfoConfig.PROVINCE);
                cfg.annotation(DeviceInfoConfig.UP_BANDWIDTH);
                cfg.annotation(DeviceInfoConfig.DOWN_BANDWIDTH);
                //apply to config
                netcfgService.applyConfig(deviceId, DeviceAnnotationConfig.class, cfg.node());
                return true;
            } else {
                throw new IllegalArgumentException(alreadyClearMsg);
            }
        } else {
            throw new IllegalArgumentException(alreadyClearMsg);
        }
    }

    @Override
    public Optional<DeviceInfoConfig> get(DeviceId deviceId) {
        return getDeviceInfo(netcfgService, deviceId);
    }

    @Override
    public Map<DeviceId, DeviceInfoConfig> getDeviceInfos() {
        //根据device的uri进行排序
        Map<DeviceId, DeviceInfoConfig> deviceInfoMap = new TreeMap<>(Comparator.comparing(DeviceId::uri));
        for (DeviceId subject : netcfgService.getSubjects(SUBJECT_CLASS, CONFIG_CLASS)) {
            Optional<DeviceInfoConfig> devInfOptional = getDeviceInfo(netcfgService, subject);
            devInfOptional.ifPresent(devInfCfg -> deviceInfoMap.put(subject, devInfCfg));
        }
        return deviceInfoMap;
    }

    private Optional<DeviceInfoConfig> getDeviceInfo(NetworkConfigService configService, DeviceId subject) {
        DeviceAnnotationConfig deviceAnnotationConfig = configService.getConfig(subject, CONFIG_CLASS);
        if (Objects.nonNull(deviceAnnotationConfig) && MapUtils.isNotEmpty(deviceAnnotationConfig.annotations())) {
            //print info
            return Optional.ofNullable(DeviceInfoConfig.valueOf(deviceAnnotationConfig.annotations()));
        }
        return Optional.empty();
    }

}
