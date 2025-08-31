package nnnmc.seanet.multicast.constant;

import nnnmc.seanet.multicast.bean.AppConfig;
import org.onosproject.net.DeviceId;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

public enum MulticastState {
    NULL(null),
    Querying(null),
    Queried(null),
    IDLE(null),
    SEND_JOIN(MulticastCtlMsgType.JOIN_DIRECT),
    SUCCESSFUL(MulticastCtlMsgType.GRAFT_OK);

    private MulticastCtlMsgType msgType;

    MulticastState(MulticastCtlMsgType msgFlag) {
        if (msgFlag == null) {
            this.msgType = MulticastCtlMsgType.UNDEFINED;
        }
        this.msgType = msgFlag;
    }

    public boolean isSentJoin() {
        if (Objects.isNull(this.msgType)) {
            return false;
        }
        return this.msgType.getMsgFlag() == MulticastCtlMsgType.JOIN_DIRECT.getMsgFlag() ||
                this.msgType.getMsgFlag() == MulticastCtlMsgType.JOIN_INDIRECT.getMsgFlag();
    }

    public boolean isResolve() {
        return this == Querying || this == Queried;
    }

    public boolean isSuccess() {
        return this == SUCCESSFUL;
    }

    public MulticastCtlMsgType getSentMsgType() {
        if (Objects.isNull(this.msgType)) {
            return MulticastCtlMsgType.UNDEFINED;
        }
        return this.msgType;
    }

    /**
     *  下游状态
     */
    public enum DownStreamState {
        NULL(null),
        IDLE(null),
        SEND_GRAFT_OK(MulticastCtlMsgType.GRAFT_OK),
        SUCCESSFUL(null);

        private MulticastCtlMsgType msgType;

        DownStreamState(MulticastCtlMsgType msgFlag) {
            if (msgFlag == null) {
                this.msgType = MulticastCtlMsgType.UNDEFINED;
            }
            this.msgType = msgFlag;
        }

        public MulticastCtlMsgType getMsgType() {
            if (Objects.isNull(this.msgType)) {
                return MulticastCtlMsgType.UNDEFINED;
            }
            return msgType;
        }

        public boolean isSuccess() {
            return this == SUCCESSFUL;
        }

        public boolean isSendGraftOk() {
            return this == SEND_GRAFT_OK;
        }
    }

    public static Optional<MulticastState> afterMsg(DeviceId deviceId, MulticastCtlMsgType msgType, MulticastState originState) {
        if (msgType == null) {
            return Optional.empty();
        }
        // 源PE发graft-ok不改组播树状态
        boolean sourcePe = AppConfig.isSourcePe(deviceId);
        if (sourcePe && msgType.isGraftOk()) {
            return Optional.empty();
        }
        if (sourcePe && msgType.isRequest()) {
            return Optional.of(SEND_JOIN);
        }
        if (msgType.isJoin()) {
            return Optional.of(SEND_JOIN);
        }

        return Arrays.stream(MulticastState.values())
                .filter(state -> Objects.equals(state.msgType, msgType))
                .findFirst();
    }

    public static Optional<MulticastState.DownStreamState> getDownStreamState(MulticastCtlMsgType msgType) {
        if (msgType == null) {
            return Optional.empty();
        }
        return Arrays.stream(MulticastState.DownStreamState.values())
                .filter(state -> Objects.equals(state.msgType, msgType))
                .findFirst();
    }

    public static boolean canMatch(byte[] state, byte msgType) {
        boolean match = false;
        for (byte b : state) {
            match = (msgType == b);
            if (match) {
                break;
            }
        }
        return match;
    }

}
