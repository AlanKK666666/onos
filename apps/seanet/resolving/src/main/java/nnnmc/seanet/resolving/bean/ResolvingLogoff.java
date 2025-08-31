package nnnmc.seanet.resolving.bean;

import org.onlab.packet.BasePacket;

import java.nio.ByteBuffer;

/**
 * @author puhaiyang
 * @since 2022/12/5 15:35
 * resolvingLogoff
 */
public class ResolvingLogoff extends BasePacket {
    protected byte type = 15;
    protected int requestId;
    protected byte pad = 0;
    protected byte[] eidCidNa = new byte[78];
    protected int timestamp;

    @Override
    public byte[] serialize() {
        final byte[] data = new byte[82];
        final ByteBuffer bb = ByteBuffer.wrap(data);
        bb.put(type);
        bb.putInt(requestId);
        bb.put(pad);
        bb.put(eidCidNa);
        bb.putInt(timestamp);
        return data;
    }

    public byte getType() {
        return type;
    }

    public void setType(byte type) {
        this.type = type;
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public byte getPad() {
        return pad;
    }

    public void setPad(byte pad) {
        this.pad = pad;
    }

    public byte[] getEidCidNa() {
        return eidCidNa;
    }

    public void setEidCidNa(byte[] eidCidNa) {
        this.eidCidNa = eidCidNa;
    }

    public int getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(int timestamp) {
        this.timestamp = timestamp;
    }
}
