package nnnmc.seanet.multicast.seaep;

import java.nio.ByteBuffer;
import java.util.Random;

import nnnmc.seanet.multicast.utils.CommonUtil;
import org.onlab.packet.BasePacket;
import org.onlab.packet.Deserializer;
import org.onlab.packet.Ip6Address;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.multicast.bean.SeaId;

public class SeaepMsg extends BasePacket implements Cloneable {
    private static final Logger log = LoggerFactory.getLogger(SeaepMsg.class);

    private static final byte[] cidAllZero = new byte[32];
    private static byte latency = 0x01;
    private static byte mflag = 0x00;
    private static byte remote = 0x00;
    private static byte queryType = 0x00;
    private static byte pad = 0x00;

    private SeaepMsgType type;
    private int requestId;
    private SeaId seaId;
    private Ip6Address na;
    private byte ttl;
    private ByteBuffer msgBuf;

    private String requestIdStr;

    private SeaepMsg() {
    }

    public static SeaepMsg createMsg(SeaepMsgType type, SeaId seaId, Ip6Address na, byte ttl) {
        SeaepMsg seaepMsg = new SeaepMsg();
        Random random = new Random();
        seaepMsg.type = type;
        seaepMsg.requestId = random.nextInt();
        seaepMsg.requestIdStr = CommonUtil.toHexString(seaepMsg.requestId);
        seaepMsg.seaId = seaId;
        seaepMsg.na = na;
        seaepMsg.ttl = ttl;
        seaepMsg.genBuffer();
        return seaepMsg;
    }

    public SeaepMsgType getType() {
        return this.type;
    }

    public int getRequestId() {
        return this.requestId;
    }

    public String getRequestIdStr() {
        return requestIdStr;
    }

    public SeaId getSeaId() {
        return this.seaId;
    }

    public Ip6Address getNa() {
        return this.na;
    }

    public byte getTTL() {
        return this.ttl;
    }

    public ByteBuffer getmsgBuf() {
        return this.msgBuf;
    }

    public void setType(SeaepMsgType type) {
        this.type = type;
    }

    public void setSeaId(SeaId seaId) {
        this.seaId = seaId;
    }

    public void setNa(Ip6Address na) {
        this.na = na;
    }

    public void setTTL(byte ttl) {
        this.ttl = ttl;
    }

    public ByteBuffer genBuffer() {
        ByteBuffer buffer = ByteBuffer.allocate(1400);
        if (isRegisterMsg()) {
            genRegisterBuf(buffer);
        } else if (isQueryMsg()) {
            genQueryBuf(buffer);
        } else if (isUnRegisterMsg()) {
            genUnregisterBuf(buffer);
        } else {
            log.error("CANNOT genarate {} msg.", this.type);
        }
        msgBuf = buffer.flip();
        return msgBuf;
    }

    private void genRegisterBuf(ByteBuffer regBuf) {
        try {
            //type
            regBuf.put((byte) type.getType());
            //requestId
            regBuf.putInt(requestId);
            //seaid
            regBuf.put(seaId.getSeaId());
            //cid
            regBuf.put(cidAllZero);
            //na
            regBuf.put(na.toOctets());
            //latency
            regBuf.put(latency);
            //ttl
            regBuf.put(ttl);
            //mflag
            regBuf.put(mflag);
            //timestamp
            regBuf.putInt((int) System.currentTimeMillis() / 1000);
            //tlv_len
            regBuf.putShort((short) 0);
        } catch(Exception e) {
            log.error("genMsg ERROR: {}", e.getStackTrace()[0]);
            regBuf.clear();
        }
    }

    private void genQueryBuf(ByteBuffer qryBuf) {
        try {
            //type
            qryBuf.put((byte) type.getType());
            //remote
            qryBuf.put(remote);
            //queryType
            qryBuf.put(queryType);
            //tlv_len
            qryBuf.putShort((short) 0);
            //requestId
            qryBuf.putInt(requestId);
            //seaid
            qryBuf.put(seaId.getSeaId());
            //cid
            qryBuf.put(cidAllZero);
            //timestamp
            qryBuf.putInt((int) System.currentTimeMillis() / 1000);
        } catch(Exception e) {
            log.error("genMsg ERROR: {}", e.getStackTrace()[0]);
            qryBuf.clear();
        }
    }

    private void genUnregisterBuf(ByteBuffer unrBuf) {
        try {
            //type
            unrBuf.put((byte) type.getType());
            //requestId
            unrBuf.putInt(requestId);
            //pad
            unrBuf.put(pad);
            //seaid
            unrBuf.put(seaId.getSeaId());
            //cid
            unrBuf.put(cidAllZero);
            //na
            unrBuf.put(na.toOctets());
            //timestamp
            unrBuf.putInt((int) System.currentTimeMillis() / 1000);
        } catch(Exception e) {
            log.error("genMsg ERROR: {}", e.getStackTrace()[0]);
            unrBuf.clear();
        }
    }

    public boolean isRegisterMsg() {
        return this.type == SeaepMsgType.SEAEP_EHN_REG_REQ || this.type == SeaepMsgType.SEAEP_GLB_REG_REQ;
    }

    public boolean isQueryMsg() {
        return this.type == SeaepMsgType.SEAEP_EHN_QRY_REQ || this.type == SeaepMsgType.SEAEP_GLB_QRY_REQ;
    }

    public boolean isUnRegisterMsg() {
        return this.type == SeaepMsgType.SEAEP_EHN_UNR_REQ || this.type == SeaepMsgType.SEAEP_GLB_UNR_REQ;
    }

    @Override
    public byte[] serialize() {
        //TODO
        return null;
    }

    public static Deserializer<SeaepMsg> deserializer() {
        //TODO
        return null;
    }
}
