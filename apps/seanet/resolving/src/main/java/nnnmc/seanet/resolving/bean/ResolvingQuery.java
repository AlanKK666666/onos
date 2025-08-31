package nnnmc.seanet.resolving.bean;

import org.onlab.packet.BasePacket;

import java.nio.ByteBuffer;

/**
 * @author puhaiyang
 * @since 2022/12/5 15:04
 * 查询请求消息
 */
public class ResolvingQuery extends BasePacket {
    protected byte type = 13;
    protected byte remote = 0;
    protected byte queryType = 0;
    protected short length = 0;
    protected int requestId;
    protected byte[] eid = new byte[20];
    protected byte[] cid = new byte[32];
    protected int timestamp;

    @Override
    public byte[] serialize() {
        final byte[] data = new byte[65];
        final ByteBuffer bb = ByteBuffer.wrap(data);
        bb.put(type);
        bb.put(remote);
        bb.put(queryType);
        bb.putShort(length);
        bb.putInt(requestId);
        bb.put(eid);
        bb.put(cid);
        bb.putInt(timestamp);
        return data;
    }

    public byte getType() {
        return type;
    }

    public void setType(byte type) {
        this.type = type;
    }

    public byte getRemote() {
        return remote;
    }

    public void setRemote(byte remote) {
        this.remote = remote;
    }

    public byte getQueryType() {
        return queryType;
    }

    public void setQueryType(byte queryType) {
        this.queryType = queryType;
    }

    public short getLength() {
        return length;
    }

    public void setLength(short length) {
        this.length = length;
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

    public int getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(int timestamp) {
        this.timestamp = timestamp;
    }
}
