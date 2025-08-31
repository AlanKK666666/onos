package org.onosproject.floodlightpof.protocol;

import java.util.Map;
import java.util.Objects;

public interface OFModFlags {

    enum FlowModFlags implements OFModFlags {
        SEND_FLOW_REM(1 << 0, 0),
        CHECK_OVERLAP(1 << 1, 0),
        RESET_COUNTS(1 << 2, 0),
        NO_PKT_COUNTS(1 << 3, 0),
        NO_BYT_COUNTS(1 << 4, 1);

        private short flag;
        private byte enable;
        public static short defaultValue;
        public static int SIZE = FlowModFlags.values().length;

        FlowModFlags() {
        }

        FlowModFlags(int flag, int enable) {
            this.flag = (short) flag;
            this.enable = (byte) enable;
        }

        @Override
        public short getFlag() {
            return flag;
        }

        @Override
        public byte getEnable() {
            return enable;
        }

        public static short getDefaultValue() {
            short result = 0;
            for (FlowModFlags flag : FlowModFlags.values()) {
                result = flag.calculateValue(result, flag.getEnable());
            }
            return result;
        }

        public static short getValue(Map<FlowModFlags, Boolean> flags) {
            if (flags == null || flags.size() == 0) {
                return getDefaultValue();
            }
            short result = 0;
            for (FlowModFlags flag : FlowModFlags.values()) {
                byte bitFlag = flag.getBit(flags.get(flag));
                result = flag.calculateValue(result, bitFlag);
            }
            return result;
        }
    }


    enum TableModFlags implements OFModFlags {
        RESET_COUNTS(1 << 2, 0),
        NO_PKT_COUNTS(1 << 3, 0),
        NO_BYT_COUNTS(1 << 4, 1);

        private short flag;
        private byte enable;
        public static short defaultValue;
        public static int SIZE = TableModFlags.values().length;

        private TableModFlags() {
        }

        private TableModFlags(int flag, int enable) {
            this.flag = (short) flag;
            this.enable = (byte) enable;
        }

        @Override
        public short getFlag() {
            return flag;
        }

        @Override
        public byte getEnable() {
            return enable;
        }

        public static short getDefaultValue() {
            short result = 0;
            for (TableModFlags flag : TableModFlags.values()) {
                result = flag.calculateValue(result, flag.getEnable());
            }
            return result;
        }

        public static short getValue(Map<TableModFlags, Boolean> flags) {
            if (flags == null || flags.size() == 0) {
                return getDefaultValue();
            }
            short result = 0;
            for (TableModFlags flag : TableModFlags.values()) {
                byte bitFlag = flag.getBit(flags.get(flag));
                result = flag.calculateValue(result, bitFlag);
            }
            return result;
        }
    }

    short getFlag();
    byte getEnable();

    default byte getBit(Boolean enable) {
        if (Objects.isNull(enable)) {
            return this.getEnable();
        }
        return (byte) (enable ? 1 : 0);
    }


    default short calculateValue(short result, byte bitFlag) {
        return (short) (this.getFlag() * bitFlag | result);
    }
}
