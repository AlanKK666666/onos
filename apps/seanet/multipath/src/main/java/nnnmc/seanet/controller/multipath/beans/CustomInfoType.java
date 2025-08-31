package nnnmc.seanet.controller.multipath.beans;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/7/1
 * @since SeaCentralCtl 1.4.0
 **/
public enum CustomInfoType {
    NRS_IP_C1((short) 0x1, 16) {
        @Override
        public boolean valueValid(byte... value) {
            return dataLengthValid(value);
        }
    },

    NRS_IP_C2((short) 0x2, 16) {
        @Override
        public boolean valueValid(byte... value) {
            return dataLengthValid(value);
        }
    },

    TROUGH_PUT((short) 0x4, 4) {
        @Override
        public boolean valueValid(byte... value) {
            return dataLengthValid(value);
        }
    },

    RTT_TIME_STAMP((short) 0x5, 16) {
        @Override
        public boolean valueValid(byte... value) {
            return dataLengthValid(value);
        }

    },

    PKT_LOSS((short) 0x6, 28) {
        @Override
        public boolean valueValid(byte... value) {
            return dataLengthValid(value);
        }
    },
    UNDEFINE(Short.MAX_VALUE, 0) {
        @Override
        public boolean valueValid(byte... value) {
            return dataLengthValid(value);
        }
    };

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

    public abstract boolean valueValid(byte... value);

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

}
