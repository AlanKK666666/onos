package nnnmc.seanet.multicast.constant;

import nnnmc.seanet.multicast.utils.CommonUtil;
import org.onlab.packet.Ip6Address;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public enum CustomInfoType {
    PORT((short) 0xffff, 1),

    SOURCE_PE_IP((short) 0x0, 16),

    CLUSTER_FLAG((short) 0x1, 1) {
        @Override
        public boolean valueValid(byte... value) {
            if (!dataLengthValid(value)) {
                return false;
            }
            return ClusterFlagType.valueOf(value[this.getDataLen() - 1]) != null;
        }
    },

    URL((short) 0x2, 0) {
        @Override
        public boolean valueValid(byte... value) {
            value = CommonUtil.requireNotNull(value);
            return value.length > 0;
        }
    },

    TREE_LEVEL((short) 0x3, 1),

    GRAFT_FLAG((short) 0x4, 1) {
        @Override
        public boolean valueValid(byte... value) {
            if (!dataLengthValid(value)) {
                return false;
            }
            return GraftFlagType.valueOf(value[this.getDataLen() - 1]) != null;
        }
    },

    DIRECT_FLAG((short) 0x5, 1) {
        @Override
        public boolean valueValid(byte... value) {
            if (!dataLengthValid(value)) {
                return false;
            }
            return JoinFlagType.valueOf(value[this.getDataLen() - 1]) != null;
        }
    },

    ISP((short) 0x6, 1),

    HEARTBEAT_INFO((short) 0x7, 0),

    UPDATE_INFO((short) 0x8, Ip6Address.BYTE_LENGTH * 2),

    PPP_CLUSTER_ID((short) 0x9, 4),

    JOIN_SRC_IP((short) 0xa, Ip6Address.BYTE_LENGTH),

    BANDWIDTH((short) 0xb, 16),

    SEQ((short) 0xc, 2),

    PROVINCE((short) 0xd, 1),

    LOSS_RATE((short) 0xe, 2),

    UNDEFINE(Short.MAX_VALUE, 0);

    private final static Map<Short, CustomInfoType> TYPE_MAP = new ConcurrentHashMap<>();

    static {
        for (CustomInfoType customInfoType : CustomInfoType.values()) {
            if (customInfoType != UNDEFINE) {
                TYPE_MAP.put(customInfoType.type, customInfoType);
            }
        }
    }

    private final short type;
    private final int dataLen;

    public boolean valueValid(byte... value) {
        return dataLengthValid(value);
    }

    CustomInfoType(short type, int dataLen) {
        this.type = type;
        this.dataLen = dataLen;
    }

    public static CustomInfoType getCustomInfoType(short type) {
        return TYPE_MAP.getOrDefault(type, UNDEFINE);
    }

    public short getType() {
        return type;
    }

    public int getDataLen() {
        return dataLen;
    }

    public boolean dataLengthValid(byte... value) {
        if (this.getDataLen() <= 0) {
            return true;
        }
        if (value == null || value.length == 0) {
            return false;
        }
        return this.getDataLen() == value.length;
    }

    public enum ClusterFlagType {
        CLUSTER_OUT,
        CLUSTER_IN;

        public static int[] getValueArray() {
            return Arrays.stream(ClusterFlagType.values()).mapToInt(Enum::ordinal).toArray();
        }

        public static ClusterFlagType valueOf(int value) {
            return Arrays.stream(ClusterFlagType.values())
                    .filter(type -> type.ordinal() == value)
                    .findAny().orElse(null);
        }
    }

    public enum GraftFlagType {
        OK,
        INDIRECT,
        FAILED;

        public static int[] getValueArray() {
            return Arrays.stream(GraftFlagType.values()).mapToInt(Enum::ordinal).toArray();
        }

        public static GraftFlagType valueOf(int value) {
            return Arrays.stream(GraftFlagType.values())
                    .filter(type -> type.ordinal() == value)
                    .findAny().orElse(null);
        }
    }

    public enum JoinFlagType {
        DIRECT,
        INDIRECT;

        public static int[] getValueArray() {
            return Arrays.stream(JoinFlagType.values()).mapToInt(Enum::ordinal).toArray();
        }

        public static JoinFlagType valueOf(int value) {
            return Arrays.stream(JoinFlagType.values())
                    .filter(type -> type.ordinal() == value)
                    .findAny().orElse(null);
        }
    }

    public static final int SEQ_DEFAULT_VALUE = -1;
}
