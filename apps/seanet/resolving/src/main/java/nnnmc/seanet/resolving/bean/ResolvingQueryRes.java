package nnnmc.seanet.resolving.bean;

import org.onlab.packet.Deserializer;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.onlab.packet.PacketUtils.checkInput;

/**
 * @author puhaiyang
 * @since 2022/12/5 15:04
 * 查询应答消息，type=14
 */
public class ResolvingQueryRes extends ResolvingRes {
    public static final int MIN_HEADER_LENGTH = 15;
    /**
     * 1:成功(已查询)<br>
     * 0:失败(超时)
     */
    protected byte status;
    protected byte queryType;
    /**
     * 1:结果不含tag<br>
     * 2:结果含tag
     */
    protected byte format;
    /**
     * 对于该请求是否有更多应答包
     */
    protected byte more;
    /**
     * 请求id
     */
    protected int requestId;
    /**
     * 时间戳
     */
    protected int timestamp;
    /**
     * 返回名字数量
     */
    protected short num;
    /**
     * 根据queryType来进行确定,EID、CID、NA
     */
    protected List<EidNaEntry> eidNaEntryList = new ArrayList<>();

    @Override
    public byte[] serialize() {
        return new byte[0];
    }

    public static Deserializer<ResolvingRes> deserializer() {
        return (data, offset, length) -> {
            ResolvingQueryRes resolvingQueryRes = new ResolvingQueryRes();

            checkInput(data, offset, length, MIN_HEADER_LENGTH);

            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);
            resolvingQueryRes.rawData = Arrays.copyOfRange(data, offset, offset + length);


            resolvingQueryRes.type = bb.get();
            resolvingQueryRes.status = bb.get();
            resolvingQueryRes.queryType = bb.get();
            resolvingQueryRes.format = bb.get();
            resolvingQueryRes.more = bb.get();
            resolvingQueryRes.requestId = bb.getInt();
            resolvingQueryRes.timestamp = bb.getInt();
            resolvingQueryRes.num = bb.getShort();

            // read entries
            while (bb.hasRemaining() && (bb.remaining() >= EidNaEntry.ENTRY_LEN)) {
                byte[] rtData = new byte[EidNaEntry.ENTRY_LEN];
                bb.get(rtData);

                EidNaEntry eidNaEntry = EidNaEntry.deserializer().deserialize(rtData, 0, rtData.length);
                resolvingQueryRes.eidNaEntryList.add(eidNaEntry);
            }
            return resolvingQueryRes;
        };
    }


    public byte getStatus() {
        return status;
    }

    public void setStatus(byte status) {
        this.status = status;
    }

    public byte getQueryType() {
        return queryType;
    }

    public void setQueryType(byte queryType) {
        this.queryType = queryType;
    }

    public byte getFormat() {
        return format;
    }

    public void setFormat(byte format) {
        this.format = format;
    }

    public byte getMore() {
        return more;
    }

    public void setMore(byte more) {
        this.more = more;
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public int getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(int timestamp) {
        this.timestamp = timestamp;
    }

    public short getNum() {
        return num;
    }

    public void setNum(short num) {
        this.num = num;
    }

    public List<EidNaEntry> getEidNaEntryList() {
        return eidNaEntryList;
    }

    public void setEidNaEntryList(List<EidNaEntry> eidNaEntryList) {
        this.eidNaEntryList = eidNaEntryList;
    }
}
