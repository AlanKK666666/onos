package nnnmc.seanet.resolving.bean;

import com.google.common.collect.ImmutableMap;
import org.onlab.packet.BasePacket;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Deserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Map;

import static org.onlab.packet.PacketUtils.checkInput;

/**
 * @author puhaiyang
 * @since 2022/12/5 23:06
 * resolvingRes
 */
public class ResolvingRes extends BasePacket {
    private static final Logger log = LoggerFactory.getLogger(ResolvingRes.class);
    public static final int MIN_HEADER_LENGTH = 10;

    /**
     * 注册:12
     */
    public static final byte RESOLVING_REGISTER_TYPE = 12;
    /**
     * 查询:15
     */
    public static final byte RESOLVING_QUERY_TYPE = 14;
    /**
     * 注销:16
     */
    public static final byte RESOLVING_LOGOFF_TYPE = 16;

    public static final Map<Byte, Deserializer<? extends ResolvingRes>> RES_DESERIALIZER_MAP =
            ImmutableMap.<Byte, Deserializer<? extends ResolvingRes>>builder()
                    .put(RESOLVING_REGISTER_TYPE, ResolvingRegisterRes.deserializer())
                    .put(RESOLVING_QUERY_TYPE, ResolvingQueryRes.deserializer())
                    .put(RESOLVING_LOGOFF_TYPE, ResolvingLogoffRes.deserializer())
                    .build();

    protected byte type;
    /**
     * 原始数据
     */
    protected byte[] rawData = null;


    /**
     * Returns a deserializer for ResolvingRes.
     *
     * @return the deserializer for ResolvingRes
     */
    public static Deserializer<ResolvingRes> deserializer() {
        return (data, offset, length) -> {
            checkInput(data, offset, length, MIN_HEADER_LENGTH);

            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);
            byte type = bb.get();
            Deserializer<? extends ResolvingRes> deserializer = RES_DESERIALIZER_MAP.get(type);
            if (deserializer == null) {
                throw new DeserializationException("Unsupported slow protocol subtype " + Byte.toString(type));
            }
            //进行解析
            ResolvingRes resolvingRes = deserializer.deserialize(data, 0, data.length);
            resolvingRes.setType(type);
            resolvingRes.setRawData(data);
            return resolvingRes;
        };
    }

    @Override
    public byte[] serialize() {
        return new byte[0];
    }

    public byte getType() {
        return type;
    }

    public void setType(byte type) {
        this.type = type;
    }

    public byte[] getRawData() {
        return rawData;
    }

    public void setRawData(byte[] rawData) {
        this.rawData = rawData;
    }
}
