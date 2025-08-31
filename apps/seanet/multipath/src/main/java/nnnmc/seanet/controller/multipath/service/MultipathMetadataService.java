package nnnmc.seanet.controller.multipath.service;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.metadata.MetadataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashSet;

/**
 * @author fany
 * @since 2024/06/27
 **/
public class MultipathMetadataService {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());

    private final Map<Ip6Address, Integer> globalIndexMap = new ConcurrentHashMap<>();
    private static final int MAX_GLOBAL_INDEX = 1000;

    private MetadataService metadataService;
    private DeviceService deviceService;

    private MultipathMetadataService() {}

    private static class SingletonHolder {
        public static final MultipathMetadataService INSTANCE = new MultipathMetadataService();
    }

    public static MultipathMetadataService getInstance() {
        return SingletonHolder.INSTANCE;
    }

    public static MultipathMetadataService init(MetadataService metadataService,
                                                DeviceService deviceService) {
        MultipathMetadataService instance = getInstance();
        instance.metadataService = metadataService;
        instance.deviceService = deviceService;
        return instance;
    }

    /**
     * 给所有节点下发指定IP的glbMeta
     *
     * @param ip6Address
     */
    public void applyAllDeviceGlobalMetaData(Ip6Address ip6Address) {
        for (Device device : deviceService.getAvailableDevices()) {
            if (DeviceUtil.isPof(device.id())) {
                applyGlobalMetaData(device.id(), ip6Address);
            }
        }
    }

    /**
     * 给指定设备下发所有的glbMeta
     *
     * @param deviceId
     */
    public void applyDeviceGlobalMetaData(DeviceId deviceId) {
        for (Map.Entry<Ip6Address, Integer> entry : globalIndexMap.entrySet()) {
            Ip6Address ip6Address = entry.getKey();
            Integer value = entry.getValue();
            metadataService.applyMetadata(deviceId, MultipathConsts.PKT_NUM_LEN_GLB_METADATA + value * 16, ip6Address.toOctets());
            LOGGER.info("global index is: {}, ip is {}, apply global metadata for {}", value, ip6Address, deviceId);
        }
    }

    public synchronized void applyGlobalMetaData(DeviceId deviceId, Ip6Address ip6Address) {
        int globalIndex = getUnusedGlobalIndex(ip6Address);
        if (globalIndex != -1) {
            globalIndexMap.put(ip6Address, globalIndex);
            metadataService.applyMetadata(deviceId, MultipathConsts.PKT_NUM_LEN_GLB_METADATA + globalIndex * 16, ip6Address.toOctets());
            LOGGER.info("global index is: {}, ip is {}, apply global metadata for {}", globalIndex, ip6Address, deviceId);
        } else {
            LOGGER.error("No available index found");
        }
    }

    /**
     * 更新所有设备所有IP的glbMeta
     */
    public void updateGlobalMetaData(Set<Ip6Address> oldIp6AddressSet , Set<Ip6Address> newIp6AddressSet) {
        Set<Ip6Address> toRemove = new HashSet<>(oldIp6AddressSet);
        Set<Ip6Address> toAdd = new HashSet<>(newIp6AddressSet);

        toRemove.removeAll(newIp6AddressSet);
        toAdd.removeAll(oldIp6AddressSet);

        for (Ip6Address ip6Address : toRemove) {
            removeGlobalIndex(ip6Address);
        }
        for (Ip6Address ip6Address : toAdd) {
            applyAllDeviceGlobalMetaData(ip6Address);
        }
    }

    public int removeGlobalIndex(Ip6Address ip6Address) {
        Integer removeIndex = globalIndexMap.remove(ip6Address);
        if (removeIndex == null) {
            LOGGER.error("Ip6Address {} not found in global index map", ip6Address);
            return -1;
        }
        return removeIndex;
    }

    public int getGlobalIndex(Ip6Address ip6Address) {
        Integer index = globalIndexMap.get(ip6Address);
        if (index == null) {
            LOGGER.error("Ip6Address {} not found in global index map", ip6Address);
            return -1;
        }
        return index;
    }

    private int getUnusedGlobalIndex(Ip6Address ip6Address) {
        if (globalIndexMap.containsKey(ip6Address)) {
            return globalIndexMap.get(ip6Address);
        }

        for (int i = 0; i < MAX_GLOBAL_INDEX; i++) {
            if (!globalIndexMap.containsValue(i)) {
                return i;
            }
        }
        LOGGER.error("No available global index for Ip6Address {}", ip6Address);
        return -1;
    }

}
