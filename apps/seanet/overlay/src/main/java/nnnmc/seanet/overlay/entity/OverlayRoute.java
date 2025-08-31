package nnnmc.seanet.overlay.entity;

import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;

/**
 * Overlay路由信息定义
 *
 * @author luliangwei
 * @date 2023年03月23日
 */
public class OverlayRoute {
    public static final int DEFAULT_PREFERENCE = 1000;

    /**
     * 路由所在拓扑
     */
    private int topoId;
    /**
     * 路由所在节点的唯一标识
     */
    private DeviceId deviceId;
    /**
     * 目的地址对应的overlay标识
     */
    private OverlayIp dstNa;
    /**
     * 下一跳地址对应的overlay标识
     */
    private OverlayIp nextHopNa;


    public OverlayRoute (int topoId, DeviceId deviceId, OverlayIp dstNa, OverlayIp nextHopNa) {
        this.topoId = topoId;
        this.deviceId = deviceId;
        this.dstNa = dstNa;
        this.nextHopNa = nextHopNa;
    }

    private OverlayRoute () {}

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OverlayRoute that = (OverlayRoute) o;

        if (topoId != that.topoId) {
            return false;
        }
        if (!deviceId.equals(that.deviceId)) {
            return false;
        }
        if (!dstNa.equals(that.dstNa)) {
            return false;
        }
        if (!nextHopNa.equals(that.nextHopNa)) {
            return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        int result = topoId;
        result = 31 * result + deviceId.hashCode();
        result = 31 * result + dstNa.hashCode();
        result = 31 * result + nextHopNa.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "OverlayRoute{" +
                "topoId=" + topoId +
                ", deviceId=" + deviceId +
                ", dstNa=" + dstNa +
                ", nextHopNa=" + nextHopNa +
                '}';
    }

    public int getTopoId() {
        return topoId;
    }

    public void setTopoId(int topoId) {
        this.topoId = topoId;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
    }

    public OverlayIp getDstOverlayNa() {
        return dstNa;
    }

    public void setDstOverlayNa(OverlayIp dstNa) {
        this.dstNa = dstNa;
    }

    public OverlayIp getNextHopNa() {
        return nextHopNa;
    }

    public void setNextHopNa(OverlayIp nextHopNa) {
        this.nextHopNa = nextHopNa;
    }

}
