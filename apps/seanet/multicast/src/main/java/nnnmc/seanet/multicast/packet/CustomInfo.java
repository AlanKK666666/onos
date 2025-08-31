package nnnmc.seanet.multicast.packet;

import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.utils.CommonUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.onlab.packet.BasePacket;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Deserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.stream.Collectors;

import static org.onlab.packet.PacketUtils.checkInput;

public class CustomInfo extends BasePacket implements Cloneable {
    private static final Logger log = LoggerFactory.getLogger(CustomInfo.class);

    public static final int TLV_HEADER_LEN = 4;

    private CustomInfoType type;
    private short typeValue;
    private short length;
    private byte[] value;

    private CustomInfo() {
    }

    private CustomInfo(short typeValue, byte... value) {
        this.type = CustomInfoType.getCustomInfoType(typeValue);
        this.typeValue = typeValue;

        this.value = CommonUtil.requireNotNull(value);
        this.length = (short) this.value.length;
    }

    private CustomInfo(CustomInfoType type, byte... value) {
        if (type == null) {
            type = CustomInfoType.UNDEFINE;
        }
        this.value = CommonUtil.requireNotNull(value);
        this.type = type;
        this.typeValue = type.getType();
        this.length = (short) this.value.length;
    }

    public static CustomInfo valueOf(CustomInfoType type, byte... value) {
        value = CommonUtil.requireNotNull(value);
        if (type != null && !type.valueValid(value)) {
            return null;
        }
        return new CustomInfo(type, value);
    }

    public static CustomInfo valueOf(short typeValue, byte... value) {
        CustomInfoType type = CustomInfoType.getCustomInfoType(typeValue);
        value = CommonUtil.requireNotNull(value);
        if (type != null && !type.valueValid(value)) {
            return null;
        }
        return new CustomInfo(typeValue, value);
    }

    public CustomInfoType getType() {
        return type;
    }

    public short getTypeValue() {
        return typeValue;
    }

    public short getLength() {
        return length;
    }

    public short getTotalLength() {
        return (short) (TLV_HEADER_LEN + CommonUtil.requireNotNull(this.value).length);
    }

    public byte[] getValue() {
        return value;
    }

    public void setValue(byte[] value) {
        this.value = CommonUtil.requireNotNull(value);
        this.length = (short) this.value.length;
    }

    @Override
    public CustomInfo clone() {
        CustomInfo customInfo = CustomInfo.valueOf(this.type, this.value);
        if (customInfo != null) {
            customInfo.typeValue = this.typeValue;
        }
        return customInfo;
    }

    public static Set<CustomInfo> clone(Collection<CustomInfo> customInfos) {
        if (CollectionUtils.isNotEmpty(customInfos)) {
            return customInfos.stream()
                    .filter(Objects::nonNull)
                    .map(CustomInfo::clone)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(CopyOnWriteArraySet::new));
        }
        return new CopyOnWriteArraySet<>();
    }

    public static Map<CustomInfoType, Set<CustomInfo>> clone(Map<CustomInfoType, Set<CustomInfo>> customInfos) {
        ConcurrentHashMap<CustomInfoType, Set<CustomInfo>> result = new ConcurrentHashMap<>();
        if (MapUtils.isEmpty(customInfos)) {
            return result;
        }
        for (Map.Entry<CustomInfoType, Set<CustomInfo>> entry : customInfos.entrySet()) {
            Set<CustomInfo> set = ConcurrentHashMap.newKeySet();
            set.addAll(entry.getValue());
            result.put(entry.getKey(), set);
        }
        return result;
    }

    @Override
    public byte[] serialize() {
        this.length = (short) this.value.length;

        final byte[] data = new byte[4 + this.length];
        final ByteBuffer bb = ByteBuffer.wrap(data);

        bb.putShort(this.typeValue);
        bb.putShort(this.length);
        bb.put(value);

        return data;
    }

    public static byte[] serializeCustomInfos(Collection<CustomInfo> customInfos) {
        if (CollectionUtils.isEmpty(customInfos)) {
            return new byte[0];
        }
        ByteBuffer byteBuffer = ByteBuffer.allocate(1400);
        for (CustomInfo customInfo : customInfos) {
            if (customInfo == null) {
                continue;
            }
            byteBuffer.put(customInfo.serialize());
        }
        byteBuffer.flip();

        byte[] result = new byte[byteBuffer.remaining()];
        byteBuffer.get(result);
        return result;
    }

    public static Deserializer<CustomInfo> deserializer() {
        return (data, offset, length) -> {
            try {
                checkInput(data, offset, length, TLV_HEADER_LEN);
            } catch (DeserializationException | NullPointerException e) {
                log.error(e.getMessage());
                return null;
            }

            CustomInfo customInfo = new CustomInfo();
            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);

            short typeValue = bb.getShort();
            customInfo.typeValue = typeValue;
            customInfo.type = CustomInfoType.getCustomInfoType(typeValue);
            customInfo.length = bb.getShort();

            int remainingLength = bb.limit() - bb.position();
            int valueLen = customInfo.length > remainingLength ? remainingLength : customInfo.length;
            customInfo.value = new byte[valueLen];
            if (customInfo.length > 0) {
                bb.get(customInfo.value);
            }
            return customInfo;
        };
    }

    public static Map<CustomInfoType, Set<CustomInfo>> deserializeBatch(byte[] data, int offset, int length) {
        Map<CustomInfoType, Set<CustomInfo>> result = new ConcurrentHashMap<>();
        CustomInfo customInfo;
        Deserializer<CustomInfo> deserializer = CustomInfo.deserializer();
        do {
            try {
                customInfo = deserializer.deserialize(data, offset, length);
                if (Objects.nonNull(customInfo)) {
                    offset = offset + customInfo.getTotalLength();
                    length = length - customInfo.getTotalLength();
                }
            } catch (DeserializationException | NullPointerException e) {
                customInfo = null;
            }
            if (Objects.nonNull(customInfo) && Objects.nonNull(customInfo.getType())
                    && !Objects.equals(customInfo.getType(), CustomInfoType.UNDEFINE)) {
                result.computeIfAbsent(customInfo.getType(), key -> ConcurrentHashMap.newKeySet())
                        .add(customInfo);
            }
        } while (customInfo != null && length > 0);
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        if (!super.equals(o)) {
            return false;
        }
        CustomInfo that = (CustomInfo) o;
        return typeValue == that.typeValue
                && length == that.length
                && Arrays.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(super.hashCode(), typeValue, length);
        result = 31 * result + Arrays.hashCode(value);
        return result;
    }

    @Override
    public String toString() {
        String sb = "CustomInfo{" + "type=" + type +
                ", typeValue=" + typeValue +
                ", length=" + length +
                ", value=" + Arrays.toString(value) +
                '}';
        return sb;
    }
}
