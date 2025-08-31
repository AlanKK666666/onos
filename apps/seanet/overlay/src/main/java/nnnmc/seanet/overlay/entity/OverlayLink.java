package nnnmc.seanet.overlay.entity;

import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;

import java.util.Objects;

/**
 * overlay 链路定义
 *
 * @author luliangwei
 * @date 2023年03月23日
 */
public class OverlayLink {
    public static double DEFAULT_COST = 1.0;

    /**
     * 链路唯一标识，格式：
     * <code>topoId_overlayId1_overlayNa1_overlayId2_overlayNa2</code>
     */
    private String linkKey;

    private DeviceId deviceId1;

    private OverlayIp deviceNa1;

    private DeviceId deviceId2;

    private OverlayIp deviceNa2;
    private long timeStamp = System.currentTimeMillis();

    private int topoId;

    private double cost;

    public OverlayLink() {
    }

    public OverlayLink(DeviceId oid1, DeviceId oid2, OverlayIp ona1, OverlayIp ona2, int topoId) {
        this(oid1, oid2, ona1, ona2, topoId, DEFAULT_COST);
    }

    public OverlayLink(DeviceId oid1, DeviceId oid2, OverlayIp ona1, OverlayIp ona2, int topoId, double cost) {
        super();
        this.topoId = topoId;
        this.deviceId1 = oid1;
        this.deviceId2 = oid2;
        this.deviceNa1 = ona1;
        this.deviceNa2 = ona2;
        this.cost = cost;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        OverlayLink that = (OverlayLink) o;

        if (topoId != that.topoId) {
            return false;
        }
        if (!Objects.equals(deviceId1, that.deviceId1)) {
            return false;
        }
        if (!Objects.equals(deviceNa1, that.deviceNa1)) {
            return false;
        }
        if (!Objects.equals(deviceId2, that.deviceId2)) {
            return false;
        }
        return Objects.equals(deviceNa2, that.deviceNa2);
    }

    @Override
    public int hashCode() {
        int result = deviceId1 != null ? deviceId1.hashCode() : 0;
        result = 31 * result + (deviceNa1 != null ? deviceNa1.hashCode() : 0);
        result = 31 * result + (deviceId2 != null ? deviceId2.hashCode() : 0);
        result = 31 * result + (deviceNa2 != null ? deviceNa2.hashCode() : 0);
        result = 31 * result + topoId;
        return result;
    }

    @Override
    public String toString() {
        return "OverlayLink{" +
                deviceId1 +
                ", " + deviceNa1 +
                ", " + deviceId2 +
                ", " + deviceNa2 +
                ", topoId=" + topoId +
                ", cost=" + cost +
                '}';
    }

    public static String linkKey(int topoId, DeviceId id1, OverlayIp na1, DeviceId id2, OverlayIp na2) {
        return String.format("%s_%s_%s_%s_%s", topoId, id1, na1, id2, na2);
    }

    public String getLinkKey() {
        return String.format("%s_%s_%s_%s_%s", topoId, deviceId1, deviceNa1, deviceId2, deviceNa2);
    }

    public DeviceId getDeviceId1() {
        return deviceId1;
    }

    public void setDeviceId1(DeviceId deviceId1) {
        this.deviceId1 = deviceId1;
    }

    public OverlayIp getDeviceNa1() {
        return deviceNa1;
    }

    public void setDeviceNa1(OverlayIp deviceNa1) {
        this.deviceNa1 = deviceNa1;
    }

    public DeviceId getDeviceId2() {
        return deviceId2;
    }

    public void setDeviceId2(DeviceId deviceId2) {
        this.deviceId2 = deviceId2;
    }

    public OverlayIp getDeviceNA2() {
        return deviceNa2;
    }

    public void setDeviceNA2(OverlayIp deviceNa2) {
        this.deviceNa2 = deviceNa2;
    }

    public int getTopoId() {
        return topoId;
    }

    public void setTopoId(int topoId) {
        this.topoId = topoId;
    }

    public double getCost() {
        return cost;
    }

    public void setCost(double cost) {
        this.cost = cost;
    }

    public long getTimeStamp() {
        return timeStamp;
    }

    public void setTimeStamp(long timeStamp) {
        this.timeStamp = timeStamp;
    }
}
