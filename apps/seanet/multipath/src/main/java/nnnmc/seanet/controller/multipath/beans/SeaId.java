package nnnmc.seanet.controller.multipath.beans;

import nnnmc.seanet.controller.multipath.util.MultipathCommonUtil;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SeaId {
    public enum SeaIdLength {
        ONE_BYTE((byte) 0x1, 1),
        TWO_BYTE((byte) 0x2, 2),
        FOUR_BYTE((byte) 0x3, 4),
        EIGHT_BYTE((byte) 0x4, 8),
        SIXTEEN_BYTE((byte) 0x5, 16),
        TWENTY_BYTE((byte) 0x6, 20),
        THIRTY_TWO_BYTE((byte) 0x7, 32),
        ;

        // flag in protocol
        private final byte flag;

        // length of bytes
        private final int len;

        private static final Map<Byte, SeaIdLength> SEA_ID_LENGTH_MAP = new ConcurrentHashMap<>();

        static {
            for (SeaIdLength value : SeaIdLength.values()) {
                SEA_ID_LENGTH_MAP.put(value.flag, value);
            }
        }

        SeaIdLength(byte flag, int len) {
            this.flag = flag;
            this.len = len;
        }

        public byte getFlag() {
            return flag;
        }

        public int getLen() {
            return len;
        }

        public static Optional<SeaIdLength> valueOf(byte flag) {
            return Optional.ofNullable(SEA_ID_LENGTH_MAP.get(flag));
        }
    }
    private static final Logger log = LoggerFactory.getLogger(SeaId.class);

    private static final byte[] ZERO_BYTES = new byte[20];
    public static final SeaId ZERO_SEAID = SeaId.valueOf(ZERO_BYTES);
    public static SeaId MULTIPATH_RELAY_SEAID;
    public static final int MIN_SEAID_LEN = SeaIdLength.ONE_BYTE.getLen();

    private String seaIdStr;
    private byte[] seaId;
    private SeaIdLength seaIdLength = SeaIdLength.TWENTY_BYTE;

    private SeaId(byte[] seaId) {
        this.seaId = seaId;
        this.seaIdStr = MultipathCommonUtil.toHexString(seaId);
    }
    private SeaId(byte[] seaId, SeaIdLength seaIdLength) {
        this.seaId = seaId;
        this.seaIdStr = MultipathCommonUtil.toHexString(seaId);
        this.seaIdLength = seaIdLength;
    }
    private SeaId(String seaIdStr) {
        this.seaIdStr = seaIdStr;
        this.seaId = MultipathCommonUtil.toByteArray(seaIdStr);
    }

    private SeaId() {
    }

    public static SeaId valueOf(byte[] seaIdArr) {
        if (seaIdArr == null || seaIdArr.length < MultipathConsts.SEAID_LEN) {
            log.warn("seaId array len {} invalid.", seaIdArr == null ? 0 : seaIdArr.length);
        }
        return new SeaId(seaIdArr);
    }
    public static SeaId valueOf(byte[] seaIdArr, SeaIdLength seaIdLength) {
        if (seaIdArr == null || seaIdArr.length < seaIdLength.getLen()) {
            log.warn("seaId array len {} invalid.", seaIdArr == null ? 0 : seaIdArr.length);
        }
        return new SeaId(seaIdArr, seaIdLength);
    }
    public static SeaId valueOf(String seaIdStr) {
        if (StringUtils.isBlank(seaIdStr)) {
            log.warn("seaIdStr is empty.");
            return SeaId.ZERO_SEAID;
        }
        if (seaIdStr.trim().length() != MultipathConsts.SEAID_LEN * 2) {
            log.warn("seaIdStr len invalid. len:{}", seaIdStr.length());
            return SeaId.ZERO_SEAID;
        }
        return new SeaId(seaIdStr);
    }

    public String getSeaIdStr() {
        return seaIdStr;
    }

    public byte[] getSeaId() {
        return seaId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SeaId seaId1 = (SeaId) o;
        return Arrays.equals(seaId, seaId1.seaId);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(seaId);
    }

    @Override
    public String toString() {
        return this.seaIdStr;
    }

    @Override
    public SeaId clone() {
        return SeaId.valueOf(this.seaId);
    }

    public static SeaId zeroSeaId(SeaIdLength seaIdLength) {
        if (Objects.equals(SeaIdLength.TWENTY_BYTE, seaIdLength)) {
            return ZERO_SEAID;
        }
        byte[] bytes = new byte[seaIdLength.getLen()];
        return new SeaId(bytes, seaIdLength);
    }
}
