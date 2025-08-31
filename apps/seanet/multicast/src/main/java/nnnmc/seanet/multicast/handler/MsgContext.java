package nnnmc.seanet.multicast.handler;

import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import org.onosproject.net.DeviceId;

import java.util.Objects;

public class MsgContext {
    private DeviceId deviceId;
    private MulticastNode receiveFrom;
    private MulticastCtlMsg msg;
    private MulticastNode msgNextHop;

    private MsgContext() {
    }

    public static MsgContext createContext(DeviceId deviceId, MulticastNode receiveFrom, MulticastCtlMsg msg) {
        MsgContext msgContext = new MsgContext();
        msgContext.deviceId = deviceId;
        msgContext.receiveFrom = receiveFrom;
        msgContext.msg = msg;
        return msgContext;
    }

    public static MsgContext createContext(DeviceId deviceId, MulticastCtlMsg msg, MulticastNode sendTo) {
        MsgContext msgContext = new MsgContext();
        msgContext.deviceId = deviceId;
        msgContext.msgNextHop = sendTo;
        msgContext.msg = msg;
        return msgContext;
    }

    public MsgContext reverseContext() {
        MsgContext msgContext = new MsgContext();
        msgContext.deviceId = DeviceId.deviceId(this.deviceId.uri());
        msgContext.receiveFrom = this.receiveFrom;
        msgContext.msgNextHop = this.receiveFrom;
        msgContext.msg = Objects.isNull(this.msg) ? null : msg.reverseMsg();

        return msgContext;
    }

    public MsgContext reverseContext(MulticastCtlMsgType newMsgType) {
        MsgContext msgContext = new MsgContext();
        msgContext.deviceId = this.deviceId;
        msgContext.receiveFrom = this.receiveFrom;
        msgContext.msgNextHop = this.receiveFrom;
        msgContext.msg = Objects.isNull(this.msg) ? null : msg.reverseMsg(newMsgType);

        return msgContext;
    }

    public MsgContext forwardToExtAddr() {
        MsgContext msgContext = new MsgContext();
        msgContext.deviceId = this.deviceId;
        msgContext.receiveFrom = this.receiveFrom;
        msgContext.msgNextHop = MulticastNode.valueOf(this.msg.getExtAddress());

        msgContext.msg = Objects.isNull(this.msg) ? null : msg.forwardToExtAddr();

        return msgContext;
    }

    public DeviceId getDeviceId() {
        return this.deviceId;
    }

    public MulticastNode receiveFrom() {
        return this.receiveFrom;
    }

    public MulticastNode sendTo() {
        return this.msgNextHop;
    }

    public MulticastCtlMsg getMsg() {
        return this.msg;
    }

    void setMsgNextHop(MulticastNode dstNode) {
        this.msgNextHop = dstNode;
    }
}
