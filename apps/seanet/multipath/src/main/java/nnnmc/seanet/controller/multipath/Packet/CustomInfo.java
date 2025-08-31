package nnnmc.seanet.controller.multipath.Packet;
import nnnmc.seanet.controller.multipath.beans.CustomInfoType;
import nnnmc.seanet.controller.multipath.util.MultipathCommonUtil;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.BasePacket;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Deserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.stream.Collectors;

import static org.onlab.packet.PacketUtils.checkInput;
/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/7/1
 * @since SeaCentralCtl 1.4.0
 **/
public class CustomInfo extends BasePacket implements Cloneable{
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
        byte[] newValue = MultipathCommonUtil.requireNotNull(value);
        this.value = Arrays.copyOf(newValue,newValue.length);
        this.length = (short) this.value.length;
    }

    private CustomInfo(CustomInfoType type, byte... value) {
        if (type == null) {
            type = CustomInfoType.UNDEFINE;
        }
        byte[] newValue = MultipathCommonUtil.requireNotNull(value);
        this.value = Arrays.copyOf(newValue,newValue.length);
        this.type = type;
        this.typeValue = type.getType();
        this.length = (short) this.value.length;
    }

    public static CustomInfo valueOf(CustomInfoType type, byte... value) {
        value = MultipathCommonUtil.requireNotNull(value);
        if (type != null && !type.valueValid(value)) {
            return null;
        }
        return new CustomInfo(type, value);
    }

    public static CustomInfo valueOf(short typeValue, byte... value) {
        CustomInfoType type = CustomInfoType.getCustomInfoType(typeValue);
        value = MultipathCommonUtil.requireNotNull(value);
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
        return (short) (TLV_HEADER_LEN + MultipathCommonUtil.requireNotNull(this.value).length);
    }

    public byte[] getValue() {
        return value;
    }

    public void setValue(byte[] value) {
        this.value = MultipathCommonUtil.requireNotNull(value);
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
        return customInfos.stream()
                .filter(Objects::nonNull)
                .map(CustomInfo::serialize)
                .filter(bytes -> bytes != null && bytes.length > 0)
                .reduce((bytes, current) -> {
                    byte[] temp = new byte[bytes.length + current.length];
                    System.arraycopy(bytes, 0, temp, 0, bytes.length);
                    System.arraycopy(current, 0, temp, bytes.length, current.length);
                    return temp;
                }).orElse(new byte[0]);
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

    public static Set<CustomInfo> deserializeBatch(byte[] data, int offset, int length) {
        Set<CustomInfo> result = new CopyOnWriteArraySet<>();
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
                result.add(customInfo);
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
