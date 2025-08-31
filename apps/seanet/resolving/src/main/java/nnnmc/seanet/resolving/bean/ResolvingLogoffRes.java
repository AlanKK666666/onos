package nnnmc.seanet.resolving.bean;

import org.onlab.packet.Deserializer;

import java.nio.ByteBuffer;
import java.util.Arrays;

import static org.onlab.packet.PacketUtils.checkInput;

/**
 * @author puhaiyang
 * @since 2022/12/5 15:35
 * 注销应答消息,type=16
 */
public class ResolvingLogoffRes extends ResolvingRes {
    public static final int MIN_HEADER_LENGTH = 10;

    protected int requestId;
    /**
     * 1：删除成功<br>
     * 2.参数错误<br>
     * 3.内部错误<br>
     * 4.存储已满<br>
     * 5.其他错误
     */
    protected byte status;
    protected int timestamp;

    @Override
    public byte[] serialize() {
        return new byte[0];
    }

    public static Deserializer<ResolvingRes> deserializer() {
        return (data, offset, length) -> {
            ResolvingLogoffRes resolvingLogoffRes = new ResolvingLogoffRes();

            checkInput(data, offset, length, MIN_HEADER_LENGTH);

            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);
            resolvingLogoffRes.rawData = Arrays.copyOfRange(data, offset, offset + length);

            resolvingLogoffRes.type = bb.get();
            resolvingLogoffRes.requestId = bb.getInt();
            resolvingLogoffRes.status = bb.get();
            resolvingLogoffRes.timestamp = bb.getInt();

            return resolvingLogoffRes;
        };
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public byte getStatus() {
        return status;
    }

    public void setStatus(byte status) {
        this.status = status;
    }

    public int getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(int timestamp) {
        this.timestamp = timestamp;
    }
}
