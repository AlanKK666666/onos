package nnnmc.seanet.multicast.packet;

import com.google.common.collect.ImmutableMap;
import org.onlab.packet.BasePacket;
import org.onlab.packet.Data;
import org.onlab.packet.Deserializer;
import org.onlab.packet.IPacket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Map;

import static org.onlab.packet.PacketUtils.checkInput;


public class ScmpHeader extends BasePacket {
    private static final Logger log = LoggerFactory.getLogger(ScmpHeader.class);

    public static final int SCMP_HEADER_LEN = 4;
    public static final byte SCMP_TYPE = 0x1;

    private byte type;
    private byte code;
    private int checksum;

    public static final Map<Byte, Deserializer<? extends IPacket>> SCMP_NEXT_PAYLOAD =
            ImmutableMap.<Byte, Deserializer<? extends IPacket>>builder()
                    .put(SCMP_TYPE, ScmpIdHeader.deserializer())
                    .build();

    private ScmpHeader() {
    }

    public ScmpHeader (byte type) {
        this.type = type;
    }

    public ScmpHeader (byte type, byte code) {
        this.type = type;
        this.code = code;
    }

    public byte getType() {
        return type;
    }

    public void setType(byte type) {
        this.type = type;
    }

    public byte getCode() {
        return code;
    }

    public void setCode(byte code) {
        this.code = code;
    }

    public int getChecksum() {
        return checksum;
    }

    public void setChecksum(int checksum) {
        this.checksum = checksum;
    }

    @Override
    public byte[] serialize() {
        byte[] data = new byte[SCMP_HEADER_LEN];
        final ByteBuffer bb = ByteBuffer.wrap(data);
        bb.put(this.type);
        bb.put(this.code);
        bb.putShort((short) this.checksum);
        return data;
    }

    public ScmpHeader deserialize(ByteBuffer byteBuffer) {
        int remainingLength = byteBuffer.limit() - byteBuffer.position();
        if (remainingLength < SCMP_HEADER_LEN) {
            log.warn("remain len {} less than {}", remainingLength, SCMP_HEADER_LEN);
            return this;
        }
        this.setType(byteBuffer.get());
        this.setCode(byteBuffer.get());
        this.setChecksum(byteBuffer.getShort());
        return this;
    }

    public static Deserializer<IPacket> deserializer() {
        return (data, offset, length) -> {
            try {
                checkInput(data, offset, length, SCMP_HEADER_LEN);
            } catch (Exception e) {
                log.error(e.getMessage());
            }
            byte type = data[0];
            if (SCMP_NEXT_PAYLOAD.containsKey(type)) {
                return SCMP_NEXT_PAYLOAD.get(type).deserialize(data, offset, length);
            }
            return Data.deserializer().deserialize(data, offset, length);
        };
    }
}
