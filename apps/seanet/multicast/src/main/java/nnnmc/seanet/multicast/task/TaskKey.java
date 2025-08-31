package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import org.onosproject.net.DeviceId;

import java.util.Objects;

public class TaskKey {
    private DeviceId deviceId;
    private SeaId seaId;
    private byte msgType;
    private int seqNum;
    private MulticastNode dstNode;

    private TaskKey() {
    }

    public static TaskKey valueOf(MulticastCtlMsgType msgType, DeviceId deviceId, SeaId seaId, MulticastNode dstNode, int seqNum) {
        if (Objects.isNull(msgType)) {
            return null;
        }
        return valueOf(msgType.getMsgFlag(), deviceId, seaId, dstNode, seqNum);
    }

    public static TaskKey valueOf(byte msgType, DeviceId deviceId, SeaId seaId, MulticastNode dstNode, int seqNum) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(dstNode)) {
            return null;
        }
        TaskKey taskKey = new TaskKey();
        taskKey.deviceId = deviceId;
        taskKey.msgType = msgType;
        taskKey.seaId = seaId;
        taskKey.dstNode = dstNode;
        taskKey.seqNum = seqNum;
        return taskKey;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public SeaId getSeaId() {
        return seaId;
    }

    public byte getMsgType() {
        return msgType;
    }

    public MulticastNode getDstNode() {
        return dstNode;
    }

    public int getSeqNum(){ return seqNum; }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TaskKey taskKey = (TaskKey) o;
        return Objects.equals(deviceId, taskKey.deviceId) && Objects.equals(seaId, taskKey.seaId)
                && msgType == taskKey.msgType && Objects.equals(dstNode, taskKey.dstNode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId, seaId, msgType, dstNode);
    }

    @Override
    public String toString() {
        return "TaskKey{" + "deviceId=" + deviceId +
                ", seaId=" + seaId +
                ", msgType=" + msgType +
                ", seqNum=" + seqNum +
                ", dstNode=" + dstNode +
                '}';
    }
}
