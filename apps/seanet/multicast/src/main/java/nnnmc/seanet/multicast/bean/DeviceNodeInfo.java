package nnnmc.seanet.multicast.bean;

import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Province;

import java.util.Objects;

/**
 *
 *
 * @author : heyishuai
 * @since : 2024/7/15 14:54
 */
public class DeviceNodeInfo extends DefaultNodeInfo {
    protected DeviceId deviceId;
    protected Ip6Address ip6Address;
    protected long upBandwidth;

    private DeviceNodeInfo() {
        super();
    }

    public DeviceNodeInfo setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
        return this;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public Ip6Address getIp6Address() {
        return ip6Address;
    }

    public long getUpBandwidth() {
        return upBandwidth;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        DeviceNodeInfo that = (DeviceNodeInfo) o;
        return Objects.equals(deviceId, that.deviceId) && Objects.equals(ip6Address, that.ip6Address);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId, ip6Address);
    }

    @Override
    public String toString() {
        return "{" +
                deviceId +
                "(" + ip6Address + ")" +
                ", " +
                super.toString() +
                ", upBandwidth=" + upBandwidth +
                '}';
    }

    public static InfoBuilder infoBuilder() {
        return new InfoBuilder();
    }

    public static final class InfoBuilder {
        private Device.ISPType ispType;
        private float upBandwidthLoadRate;
        private float downBandwidthLoadRate;
        private Province province = PROVINCE_DEFAULT;
        private float packetLossRate;
        private DeviceId deviceId;
        private Ip6Address ip6Address;
        private long upBandwidth;

        private InfoBuilder() {
        }

        public InfoBuilder ispType(Device.ISPType ispType) {
            this.ispType = ispType;
            return this;
        }

        public InfoBuilder upBandwidthLoadRate(float upBandwidthLoadRate) {
            this.upBandwidthLoadRate = upBandwidthLoadRate;
            return this;
        }

        public InfoBuilder downBandwidthLoadRate(float downBandwidthLoadRate) {
            this.downBandwidthLoadRate = downBandwidthLoadRate;
            return this;
        }

        public InfoBuilder province(Province province) {
            this.province = province;
            return this;
        }

        public InfoBuilder packetLossRate(float packetLossRate) {
            this.packetLossRate = packetLossRate;
            return this;
        }

        public InfoBuilder deviceId(DeviceId deviceId) {
            this.deviceId = deviceId;
            return this;
        }

        public InfoBuilder ip6Address(Ip6Address ip6Address) {
            this.ip6Address = ip6Address;
            return this;
        }

        public InfoBuilder upBandwidth(long upBandwidth) {
            this.upBandwidth = upBandwidth;
            return this;
        }

        public DeviceNodeInfo build() {
            DeviceNodeInfo deviceNodeInfo = new DeviceNodeInfo();
            deviceNodeInfo.upBandwidthLoadRate = this.upBandwidthLoadRate;
            deviceNodeInfo.downBandwidthLoadRate = this.downBandwidthLoadRate;
            deviceNodeInfo.packetLossRate = this.packetLossRate;
            deviceNodeInfo.ispType = this.ispType;
            deviceNodeInfo.province = this.province;

            deviceNodeInfo.deviceId = this.deviceId;
            deviceNodeInfo.ip6Address = this.ip6Address;
            deviceNodeInfo.upBandwidth = this.upBandwidth;
            deviceNodeInfo.loadLevel = AppConfig.getLoadLevel(upBandwidthLoadRate);
            return deviceNodeInfo;
        }
    }
}
