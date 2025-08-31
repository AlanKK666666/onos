package nnnmc.seanet.controller.iproute.bean;

import nnnmc.seanet.common.util.CommonUtil;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/12/01 09:33
 * GatewayProbe
 */
public class GatewayProbe {
    public GatewayProbe() {
    }

    public GatewayProbe(DeviceId deviceId, IpAddress ipAddress) {
        this.deviceId = deviceId;
        this.ipAddress = ipAddress;
    }

    public GatewayProbe(DeviceId deviceId, IpAddress ipAddress, Date probeTime, Integer state) {
        this.probeTime = probeTime;
        this.state = state;
        this.deviceId = deviceId;
        this.ipAddress = ipAddress;
    }

    /**
     * 探测时间，最后发包时间
     */
    private Date probeTime;
    /**
     * 状态值，每次发包值增加一次，收到回包值修改为0
     */
    private Integer state;
    /**
     * deviceId
     */
    private DeviceId deviceId;
    /**
     * 网关IP地址
     */
    private IpAddress ipAddress;

    public static GatewayProbe valueOf(Map<String, Object> objectMap) {
        if (objectMap == null) {
            return null;
        }
        String deviceIdStr = CommonUtil.getValue("deviceId", objectMap, String.class);
        Date probeTime = CommonUtil.getValue("probeTime", objectMap, Date.class);
        Integer state = CommonUtil.getValue("state", objectMap, Integer.class);
        String ipAddressStr = CommonUtil.getValue("ipAddress", objectMap, String.class);
        if (StringUtils.isBlank(deviceIdStr)) {
            throw new IllegalArgumentException("deviceId is null,map=" + objectMap.toString());
        }
        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpAddress ipAddress = IpAddress.valueOf(ipAddressStr);
        return new GatewayProbe(deviceId, ipAddress, probeTime, state);
    }

    public Date getProbeTime() {
        return probeTime;
    }

    public void setProbeTime(Date probeTime) {
        this.probeTime = probeTime;
    }

    public Integer getState() {
        return state;
    }

    public void setState(Integer state) {
        this.state = state;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
    }

    public IpAddress getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(IpAddress ipAddress) {
        this.ipAddress = ipAddress;
    }

    @Override
    public String toString() {
        return "GatewayProbe{" +
                "probeTime=" + probeTime +
                ", state=" + state +
                ", deviceId=" + deviceId +
                ", ipAddress=" + ipAddress +
                '}';
    }

    public Map<String, Object> toIdentitiyMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("ipAddress", ipAddress.toString());
        return map;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("ipAddress", ipAddress.toString());
        map.put("state", state);
        map.put("probeTime", probeTime);
        return map;
    }
}
