package nnnmc.seanet.controller.iproute.bean;

import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.Objects;

/**
 * DeviceAddrFlood
 *
 * @author puhaiyang
 * @date 2023/12/18 10:37
 * @since SeaCentralCtl 1.4.0
 */
public class DeviceAddrFlood {
    /**
     * deviceId
     */
    private final DeviceId deviceId;
    /**
     * targetIp
     */
    private final IpAddress targetIp;

    public DeviceAddrFlood(DeviceId deviceId, IpAddress targetIp) {
        this.deviceId = deviceId;
        this.targetIp = targetIp;
    }

    public static DeviceAddrFlood valueOf(DeviceId deviceId, IpAddress targetIp) {
        return new DeviceAddrFlood(deviceId, targetIp);
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public IpAddress getTargetIp() {
        return targetIp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DeviceAddrFlood that = (DeviceAddrFlood) o;
        return Objects.equals(deviceId, that.deviceId) && Objects.equals(targetIp, that.targetIp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId, targetIp);
    }

    @Override
    public String toString() {
        return "DeviceAddrFlood{" +
                "deviceId=" + deviceId +
                ", targetIp=" + targetIp +
                '}';
    }
}
