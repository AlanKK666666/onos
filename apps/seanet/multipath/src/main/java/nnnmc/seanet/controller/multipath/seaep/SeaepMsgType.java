package nnnmc.seanet.controller.multipath.seaep;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public enum SeaepMsgType {
    SEAEP_GLB_REG_REQ((short) 11),
    SEAEP_GLB_REG_ACK((short) 12),
    SEAEP_GLB_QRY_REQ((short) 13),
    SEAEP_GLB_QRY_ACK((short) 14),
    SEAEP_GLB_UNR_REQ((short) 15),
    SEAEP_GLB_UNR_ACK((short) 16),

    SEAEP_EHN_REG_REQ((short) 111),
    SEAEP_EHN_REG_ACK((short) 112),
    SEAEP_EHN_QRY_REQ((short) 113),
    SEAEP_EHN_QRY_ACK((short) 114),
    SEAEP_EHN_UNR_REQ((short) 115),
    SEAEP_EHN_UNR_ACK((short) 116),

    SEAEP_UNDEFINE(Short.MAX_VALUE);

    private final short type;

    SeaepMsgType(short type) {
        this.type = type;
    }

    protected static final Map<Short, SeaepMsgType> MSG_TYPE_MAP = new ConcurrentHashMap<>();

    static {
        for (SeaepMsgType seaepMsgType : SeaepMsgType.values()) {
            MSG_TYPE_MAP.put(seaepMsgType.getType(), seaepMsgType);
        }
    }

    public static SeaepMsgType getSeaepMsgType(short type) {
        return MSG_TYPE_MAP.getOrDefault(type, SEAEP_UNDEFINE);
    }

    public short getType() {
        return type;
    }
}
