package nnnmc.seanet.resolving.bean;

import org.onlab.packet.BasePacket;

import java.nio.ByteBuffer;

/**
 * @author puhaiyang
 * @since 2022/12/5 15:35
 * resolvingRegister
 */
public class ResolvingRegister extends BasePacket {
    protected byte type = 11;
    protected int requestId;
    protected byte[] eid = new byte[20];
    protected byte[] cid = new byte[32];
    protected byte[] na = new byte[16];
    protected byte latency = 1;
    protected byte ttl = 1;
    protected byte mfalg = 1;
    protected int timestamp;
    protected short len = 0;


    @Override
    public byte[] serialize() {
        final byte[] data = new byte[82];
        final ByteBuffer bb = ByteBuffer.wrap(data);
        bb.put(type);
        bb.putInt(requestId);
        bb.put(eid);
        bb.put(cid);
        bb.put(na);
        bb.put(latency);
        bb.put(ttl);
        bb.put(mfalg);
        bb.putInt(timestamp);
        bb.putShort(len);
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

    public byte[] getEid() {
        return eid;
    }

    public void setEid(byte[] eid) {
        this.eid = eid;
    }

    public byte[] getCid() {
        return cid;
    }

    public void setCid(byte[] cid) {
        this.cid = cid;
    }

    public byte[] getNa() {
        return na;
    }

    public void setNa(byte[] na) {
        this.na = na;
    }

    public byte getLatency() {
        return latency;
    }

    public void setLatency(byte latency) {
        this.latency = latency;
    }

    public byte getTtl() {
        return ttl;
    }

    public void setTtl(byte ttl) {
        this.ttl = ttl;
    }

    public byte getMfalg() {
        return mfalg;
    }

    public void setMfalg(byte mfalg) {
        this.mfalg = mfalg;
    }

    public int getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(int timestamp) {
        this.timestamp = timestamp;
    }

    public short getLen() {
        return len;
    }

    public void setLen(short len) {
        this.len = len;
    }
}
