package nnnmc.seanet.controller.iproute.bean;

import nnnmc.seanet.common.util.CommonUtil;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.HashMap;
import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/12/06 20:38
 * SystemEnv
 */
public class SystemEnv {
    /**
     * deviceId
     */
    private final DeviceId deviceId;
    /**
     * type
     */
    private final Integer type;
    /**
     * 主机地址/下一跳主机地址
     */
    private final IpAddress hostIpAddr;

    public SystemEnv(DeviceId deviceId, Integer type, IpAddress hostIpAddr) {
        this.deviceId = deviceId;
        this.type = type;
        this.hostIpAddr = hostIpAddr;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public Integer getType() {
        return type;
    }

    public IpAddress getHostIpAddr() {
        return hostIpAddr;
    }

    public static SystemEnv valueOf(Map<String, Object> objectMap) {
        if (objectMap == null) {
            return null;
        }
        String deviceIdStr = CommonUtil.getValue("deviceId", objectMap, String.class);
        Integer type = CommonUtil.getValue("type", objectMap, Integer.class);
        String ipAddressStr = CommonUtil.getValue("ipAddress", objectMap, String.class);
        if (StringUtils.isBlank(deviceIdStr)) {
            throw new IllegalArgumentException("deviceId is null,map=" + objectMap.toString());
        }
        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpAddress ipAddress = IpAddress.valueOf(ipAddressStr);
        return new SystemEnv(deviceId, type, ipAddress);
    }

    public Map<String, Object> identitiyMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("type", type);
        map.put("ipAddress", hostIpAddr.toString());
        return map;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("type", type);
        map.put("ipAddress", hostIpAddr.toString());
        return map;
    }

    @Override
    public String toString() {
        return "SystemEnv{" +
                "deviceId=" + deviceId +
                ", type=" + type +
                ", hostIpAddr=" + hostIpAddr +
                '}';
    }

    public Map<String, Object> toSelectiveMap() {
        Map<String, Object> map = new HashMap<>(16);
        if (deviceId != null) {
            map.put("deviceId", deviceId.toString());
        }
        if (type != null) {
            map.put("type", type);
        }
        if (hostIpAddr != null) {
            map.put("ipAddress", hostIpAddr.toString());
        }
        return map;
    }
}
