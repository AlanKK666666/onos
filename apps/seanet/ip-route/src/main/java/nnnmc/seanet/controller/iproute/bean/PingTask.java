package nnnmc.seanet.controller.iproute.bean;

import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.Objects;

/**
 * @author puhaiyang
 * @since 2023/11/13 21:43
 * PingTask
 */
public class PingTask implements Comparable {
    private DeviceId deviceId;
    private IpAddress src;
    private IpAddress dst;
    private Short seqNum;

    public PingTask(DeviceId deviceId, IpAddress src, IpAddress dst, Short seqNum) {
        this.deviceId = deviceId;
        this.src = src;
        this.dst = dst;
        this.seqNum = seqNum;
    }

    public PingTask(DeviceId deviceId, IpAddress src, IpAddress dst) {
        this.deviceId = deviceId;
        this.src = src;
        this.dst = dst;
    }

    public PingTask(IpAddress src, IpAddress dst, Short seqNum) {
        this.src = src;
        this.dst = dst;
        this.seqNum = seqNum;
    }

    public PingTask(IpAddress src, IpAddress dst) {
        this.src = src;
        this.dst = dst;
    }


    public static PingTask valueOf(DeviceId deviceId, IpAddress srcIpAddress, IpAddress targetIpAddress) {
        return new PingTask(deviceId, srcIpAddress, targetIpAddress);
    }

    public Short getSeqNum() {
        return seqNum;
    }

    public void setSeqNum(Short seqNum) {
        this.seqNum = seqNum;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public IpAddress getSrc() {
        return src;
    }

    public IpAddress getDst() {
        return dst;
    }

    @Override
    public int compareTo(Object o) {
        if (o instanceof PingTask) {
            PingTask other = (PingTask) o;
            return this.toString().compareTo(other.toString());
        }
        return -1;

    }


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PingTask pingTask = (PingTask) o;
        return Objects.equals(deviceId, pingTask.deviceId) && Objects.equals(src, pingTask.src) && Objects.equals(dst, pingTask.dst) && Objects.equals(seqNum, pingTask.seqNum);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId, src, dst, seqNum);
    }

    /**
     * packetEquals
     *
     * @param o object
     * @return src&&dst
     */
    public boolean packetEquals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PingTask pingTask = (PingTask) o;
        return (Objects.equals(src, pingTask.src) && Objects.equals(dst, pingTask.dst));
    }

    /**
     * deviceDstIpMatch
     * @param pingTask pingTask
     * @return true/false
     */
    public boolean deviceDstIpMatch(PingTask pingTask) {
        if (pingTask == null) {
            return false;
        }
        return Objects.equals(deviceId, pingTask.getDeviceId()) && Objects.equals(dst, pingTask.getDst());
    }

    @Override
    public String toString() {
        return "PingTask [deviceId=" + deviceId + ", src=" + src + ", dst=" + dst + "]";
    }
}
