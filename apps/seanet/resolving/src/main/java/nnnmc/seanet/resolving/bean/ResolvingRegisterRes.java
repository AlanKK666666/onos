package nnnmc.seanet.resolving.bean;

import org.onlab.packet.Deserializer;

import java.nio.ByteBuffer;
import java.util.Arrays;

import static org.onlab.packet.PacketUtils.checkInput;

/**
 * @author puhaiyang
 * @since 2022/12/5 20:53
 * 注册应答消息,type=12
 */
public class ResolvingRegisterRes extends ResolvingRes {
    public static final int MIN_HEADER_LENGTH = 10;

    protected int requestId;
    /**
     * 1：注册成功<br>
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
            ResolvingRegisterRes resolvingRegisterRes = new ResolvingRegisterRes();

            checkInput(data, offset, length, MIN_HEADER_LENGTH);

            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);
            resolvingRegisterRes.rawData = Arrays.copyOfRange(data, offset, offset + length);

            resolvingRegisterRes.type = bb.get();
            resolvingRegisterRes.requestId = bb.getInt();
            resolvingRegisterRes.status = bb.get();
            resolvingRegisterRes.timestamp = bb.getInt();

            return resolvingRegisterRes;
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
