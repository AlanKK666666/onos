package nnnmc.seanet.multicast.bean;

import org.onosproject.net.DeviceId;

import java.util.Objects;

public class DeviceSeaId {
    private DeviceId deviceId;
    private SeaId seaId;

    private DeviceSeaId(){
    }

    public static DeviceSeaId valueOf(DeviceId deviceId, SeaId seaId) {
        Objects.requireNonNull(deviceId);
        Objects.requireNonNull(seaId);
        DeviceSeaId seaIdInfoKey = new DeviceSeaId();
        return seaIdInfoKey.setDeviceId(deviceId).setSeaId(seaId);
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public SeaId getSeaId() {
        return seaId;
    }

    public DeviceSeaId setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
        return this;
    }

    public DeviceSeaId setSeaId(SeaId seaId) {
        this.seaId = seaId;
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        DeviceSeaId that = (DeviceSeaId) o;
        return Objects.equals(deviceId, that.deviceId) && Objects.equals(seaId, that.seaId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId, seaId);
    }

    @Override
    public String toString() {
        return "deviceId=" + deviceId +
                ", seaId=" + seaId;
    }
}
