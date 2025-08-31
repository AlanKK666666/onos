package nnnmc.seanet.multicast.constant;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public enum MulticastCtlMsgType {
    JOIN_ACK((byte) 0x2, null, null, null),
    REQUEST((byte) 0x1, MulticastCtlMsgType.JOIN_ACK.msgFlag, null, null),
    JOIN_DIRECT((byte) 0x1, MulticastCtlMsgType.JOIN_ACK.msgFlag, CustomInfoType.DIRECT_FLAG, (short) CustomInfoType.JoinFlagType.DIRECT.ordinal()),
    JOIN_INDIRECT((byte) 0x1, MulticastCtlMsgType.JOIN_ACK.msgFlag, CustomInfoType.DIRECT_FLAG, (short) CustomInfoType.JoinFlagType.INDIRECT.ordinal()),

    GRAFT_ACK((byte) 0x4, null, null, null),
    GRAFT_OK((byte) 0x3, MulticastCtlMsgType.GRAFT_ACK.msgFlag, CustomInfoType.GRAFT_FLAG, (short) CustomInfoType.GraftFlagType.OK.ordinal()),
    GRAFT_INDIRECT((byte) 0x3, MulticastCtlMsgType.GRAFT_ACK.msgFlag, CustomInfoType.GRAFT_FLAG, (short) CustomInfoType.GraftFlagType.INDIRECT.ordinal()),
    GRAFT_FAILED((byte) 0x3, MulticastCtlMsgType.GRAFT_ACK.msgFlag, CustomInfoType.GRAFT_FLAG, (short) CustomInfoType.GraftFlagType.FAILED.ordinal()),

    PRUNE_ACK((byte) 0x6, null, null, null),
    PRUNE((byte) 0x5, MulticastCtlMsgType.PRUNE_ACK.msgFlag, null, null),

    HEARTBEAT((byte) 0x7, null, null, null),
    UPDATE_IP_ACK((byte) 0x9, null, null, null),
    UPDATE_IP((byte) 0x8, UPDATE_IP_ACK.msgFlag, null, null),

    BANDWIDTH_QUERY((byte) 0xa, null, null, null),
    BANDWIDTH_QUERY_ACK((byte) 0xb, null, null, null),

    UNDEFINED((byte) 0xff, null, null, null);

    private static final Map<Byte, List<MulticastCtlMsgType>> TYPE_MAP = new ConcurrentHashMap<>();
    private static final Map<Byte, List<MulticastCtlMsgType>> ACK_MAIN_MSG_MAP = new ConcurrentHashMap<>();
    private static final Set<MulticastCtlMsgType> NEED_ACK_MSG_TYPE = ConcurrentHashMap.newKeySet();
    private static final Set<Byte> NEED_ACK_MSG_FLAG = ConcurrentHashMap.newKeySet();

    static {
        for (MulticastCtlMsgType type : MulticastCtlMsgType.values()) {
            TYPE_MAP.computeIfAbsent(type.msgFlag, typeValue -> new CopyOnWriteArrayList<>())
                    .add(type);

            if (type.ackFlag != null) {
                ACK_MAIN_MSG_MAP.computeIfAbsent(type.ackFlag, typeValue -> new CopyOnWriteArrayList<>())
                        .add(type);
                NEED_ACK_MSG_TYPE.add(type);
                NEED_ACK_MSG_FLAG.add(type.msgFlag);
            }
        }
    }

    private final byte msgFlag;
    private final Byte ackFlag;

    private final CustomInfoType customInfoType;
    private final Short customInfoFlag;

    MulticastCtlMsgType(byte msgFlag, Byte ackFlag, CustomInfoType customInfoType, Short customInfoFlag) {
        this.msgFlag = msgFlag;
        this.ackFlag = ackFlag;
        this.customInfoType = customInfoType;
        this.customInfoFlag = customInfoFlag;
    }

    public byte getMsgFlag() {
        return msgFlag;
    }

    public Byte getAckFlag() {
        return ackFlag;
    }

    public MulticastCtlMsgType getAckMsgType() {
        Byte ackMsg = this.getAckFlag();
        if (Objects.isNull(ackMsg)) {
            return UNDEFINED;
        }
        List<MulticastCtlMsgType> types = TYPE_MAP.get(ackMsg);
        if (Objects.isNull(types) || types.isEmpty()) {
            return UNDEFINED;
        }
        return types.get(0);
    }

    public byte getMainMsgTypeByAck() {
        List<MulticastCtlMsgType> ackMsgTypes = ACK_MAIN_MSG_MAP.get(this.msgFlag);
        if (Objects.isNull(ackMsgTypes) || ackMsgTypes.isEmpty()) {
            return UNDEFINED.msgFlag;
        }
        return ackMsgTypes.get(0).getMsgFlag();
    }

    public CustomInfoType getCustomInfoType() {
        return customInfoType;
    }

    public Short getCustomInfoFlag() {
        return customInfoFlag;
    }

    public static List<MulticastCtlMsgType> getMsgType(byte msgFlag) {
        return TYPE_MAP.getOrDefault(msgFlag, Collections.emptyList());
    }

    public static Set<CustomInfoType> getCustomInfoTypes(byte msgFlag) {
        Set<CustomInfoType> result = new HashSet<>();
        for (MulticastCtlMsgType msgType : getMsgType(msgFlag)) {
            if (Objects.isNull(msgType.getCustomInfoType())) {
                continue;
            }
            result.add(msgType.getCustomInfoType());
        }
        return result;
    }

    public boolean isPrune() {
        return this.msgFlag == MulticastCtlMsgType.PRUNE.getMsgFlag();
    }

    public boolean isRequest() {
        return Objects.equals(REQUEST, this);
    }

    public boolean isJoin() {
        return this.msgFlag == MulticastCtlMsgType.REQUEST.getMsgFlag();
    }

    public boolean isDirectJoin() {
        return Objects.equals(JOIN_DIRECT, this);
    }

    public boolean isGraft() {
        return this.msgFlag == MulticastCtlMsgType.GRAFT_OK.getMsgFlag();
    }

    public boolean isGraftIndirect() {
        return this.equals(MulticastCtlMsgType.GRAFT_INDIRECT);
    }

    public boolean isGraftFailed() {
        return this.equals(MulticastCtlMsgType.GRAFT_FAILED);
    }

    public boolean isGraftOk() {
        return this.equals(MulticastCtlMsgType.GRAFT_OK);
    }


    public static MulticastCtlMsgType getMsgType(byte msgFlag, CustomInfoType customInfoType, Short customInfoValue) {
        List<MulticastCtlMsgType> types = TYPE_MAP.get(msgFlag);
        if (Objects.isNull(types) || types.isEmpty()) {
            return UNDEFINED;
        }
        return types.stream()
                .filter(msgType -> Objects.equals(customInfoType, msgType.customInfoType)
                        && Objects.equals(msgType.customInfoFlag, customInfoValue))
                .findFirst().orElse(UNDEFINED);
    }

    public boolean isAckMsg() {
        return ACK_MAIN_MSG_MAP.containsKey(msgFlag);
    }

    public boolean isGraftAck() {
        return msgFlag == GRAFT_ACK.getMsgFlag();
    }

    public boolean isJoinAck() {
        return msgFlag == JOIN_ACK.msgFlag;
    }

    public boolean needReplayAck() {
        return NEED_ACK_MSG_FLAG.contains(this.msgFlag);
    }

    public static Set<Byte> getNeedResendTypes() {
        return NEED_ACK_MSG_FLAG;
    }

    public boolean needReplayGraftFailed() {
        return !Objects.equals(this, MulticastCtlMsgType.GRAFT_FAILED)
                && !Objects.equals(this, MulticastCtlMsgType.GRAFT_INDIRECT)
                && !Objects.equals(this, MulticastCtlMsgType.HEARTBEAT)
                && !Objects.equals(this, MulticastCtlMsgType.UPDATE_IP)
                && !Objects.equals(this, MulticastCtlMsgType.PRUNE);
    }
}
