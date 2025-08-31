package nnnmc.seanet.resolving.bean;

import org.onlab.packet.BasePacket;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Deserializer;

import java.nio.ByteBuffer;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * @author puhaiyang
 * @since 2022/12/5 21:25
 * EidCidNa
 */
public class EidNaEntry extends BasePacket {
    public static final int ENTRY_LEN = 36;
    /**
     * eid:20
     */
    protected byte[] eid = new byte[20];
    /**
     * network address:16
     */
    protected byte[] na = new byte[16];

    public static Deserializer<EidNaEntry> deserializer() {
        return (data, offset, length) -> {
            EidNaEntry eidNaEntry = new EidNaEntry();

            checkNotNull(data);

            if (offset < 0 || length < 0 ||
                    length > data.length || offset >= data.length ||
                    offset + length > data.length) {
                throw new DeserializationException("Illegal offset or length");
            }
            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);
            if (bb.remaining() < ENTRY_LEN) {
                throw new DeserializationException(
                        "Buffer underflow while reading RIP entry");
            }
            bb.get(eidNaEntry.eid);
            bb.get(eidNaEntry.na);
            return eidNaEntry;
        };
    }

    @Override
    public byte[] serialize() {
        return new byte[0];
    }

    public byte[] getEid() {
        return eid;
    }

    public void setEid(byte[] eid) {
        this.eid = eid;
    }

    public byte[] getNa() {
        return na;
    }

    public void setNa(byte[] na) {
        this.na = na;
    }
}
