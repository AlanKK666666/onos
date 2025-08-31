package org.onosproject.net.device;

import org.onosproject.net.DeviceId;
import org.onosproject.net.config.basics.DeviceInfoConfig;

import java.util.Map;
import java.util.Optional;

/**
 * @author puhaiyang
 * @since 2024/2/2 16:09
 * DeviceInfoService
 */
public interface DeviceInfoService {
    /**
     * Adds a new device info
     *
     * @param deviceId      deviceId
     * @param type          type
     * @param upBandwidth   upBandwidth
     * @param downBandwidth downBandwidth
     * @param province       province
     * @throws IllegalArgumentException when check arg fail
     */
    void add(DeviceId deviceId, Integer type, Integer upBandwidth, Integer downBandwidth, String province)
            throws IllegalArgumentException;

    /**
     * Removes a device info
     *
     * @param deviceId deviceId
     * @throws IllegalArgumentException when check arg fail
     */
    boolean remove(DeviceId deviceId) throws IllegalArgumentException;


    /**
     * get a device info
     *
     * @param deviceId deviceId
     * @return DeviceInfoConfig
     */
    Optional<DeviceInfoConfig> get(DeviceId deviceId);

    /**
     * getDeviceInfos
     *
     * @return Map<DeviceId, DeviceInfoConfig>
     */
    Map<DeviceId, DeviceInfoConfig> getDeviceInfos();
}
