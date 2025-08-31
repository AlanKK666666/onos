package nnnmc.seanet.multicast.bean;

import org.onosproject.net.Device;
import org.onosproject.net.Province;

import java.util.Objects;

/**
 * @author : heyishuai
 * @since : 2024/7/15 17:09
 */
public class DefaultNodeInfo {
    public static float PACKET_LOSS_RATE_UNDEFINE = Float.NaN;
    public static Province PROVINCE_DEFAULT = Province.UNKNOWN;

    protected Device.ISPType ispType;
    protected float upBandwidthLoadRate;
    protected float downBandwidthLoadRate;
    protected Province province = PROVINCE_DEFAULT;
    protected float packetLossRate = PACKET_LOSS_RATE_UNDEFINE;
    protected AppConfig.LoadLevel loadLevel;

    protected DefaultNodeInfo() {
    }

    public Device.ISPType getIspType() {
        return ispType;
    }

    public float getUpBandwidthLoadRate() {
        return upBandwidthLoadRate;
    }

    public float getDownBandwidthLoadRate() {
        return downBandwidthLoadRate;
    }

    public Province getProvince() {
        return province;
    }

    public float getPacketLossRate() {
        return packetLossRate;
    }

    public AppConfig.LoadLevel getLoadLevel() {
        return loadLevel;
    }

    public boolean isProvinceValid() {
        return !Objects.equals(province, PROVINCE_DEFAULT);
    }

    public boolean isLossRateValid() {
        return !Float.isNaN(packetLossRate);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        DefaultNodeInfo that = (DefaultNodeInfo) o;
        return Float.compare(that.upBandwidthLoadRate, upBandwidthLoadRate) == 0
                && Float.compare(that.packetLossRate, packetLossRate) == 0
                && ispType == that.ispType && Objects.equals(province, that.province);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ispType, upBandwidthLoadRate, province, packetLossRate);
    }

    public static Builder builder() {
        return new Builder();
    }



    @Override
    public String toString() {
        return ispType +
                ", " + province +
                ", " + loadLevel +
                "(" + upBandwidthLoadRate + ")" +
                ", lossRate=" + packetLossRate;
    }

    public final static class Builder {
        private Device.ISPType ispType;
        private float upBandwidthLoadRate;
        private float downBandwidthLoadRate;
        private Province province = PROVINCE_DEFAULT;
        private float packetLossRate;

        private Builder() {
        }

        public Builder ispType(Device.ISPType ispType) {
            this.ispType = ispType;
            return this;
        }

        public Builder upBandwidthLoadRate(float upBandwidthLoadRate) {
            this.upBandwidthLoadRate = upBandwidthLoadRate;
            return this;
        }
        public Builder downBandwidthLoadRate(float downBandwidthLoadRate) {
            this.downBandwidthLoadRate = downBandwidthLoadRate;
            return this;
        }

        public Builder province(Province province) {
            this.province = province;
            return this;
        }

        public Builder packetLossRate(float packetLossRate) {
            this.packetLossRate = packetLossRate;
            return this;
        }

        public DefaultNodeInfo build() {
            DefaultNodeInfo defaultNodeInfo = new DefaultNodeInfo();
            defaultNodeInfo.upBandwidthLoadRate = this.upBandwidthLoadRate;
            defaultNodeInfo.downBandwidthLoadRate = this.downBandwidthLoadRate;
            defaultNodeInfo.packetLossRate = this.packetLossRate;
            defaultNodeInfo.ispType = this.ispType;
            defaultNodeInfo.province = this.province;
            defaultNodeInfo.loadLevel = AppConfig.getLoadLevel(upBandwidthLoadRate);
            return defaultNodeInfo;
        }
    }
}
