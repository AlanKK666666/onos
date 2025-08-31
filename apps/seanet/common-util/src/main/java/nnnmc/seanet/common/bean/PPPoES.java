package nnnmc.seanet.common.bean;

import com.google.common.collect.ImmutableMap;
import org.onlab.packet.BasePacket;
import org.onlab.packet.Data;
import org.onlab.packet.Deserializer;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;

import java.nio.ByteBuffer;
import java.util.Map;

import static org.onlab.packet.PacketUtils.checkInput;

/**
 * @author heyishuai
 * @since 2023/12/07 16:23
 * PPPoES
 */
public class PPPoES extends BasePacket {

    public static final int HEADER_LENGTH = 6;
    public static final int PPPOE_PROTOCOL_LENGTH = 2;
    public static final short ETH_TYPE_PPPOES = (short) 0x8864;

    protected byte version;
    protected byte type;
    protected byte code;
    protected short sessionId;
    protected short payloadLength;
    protected short protocol;

    public enum Protocol {
        Ipv4(0x0021),
        Ipv6(0x0057),
        IPCP(0x8021),
        LCP(0xc021),
        CHAP(0xc223);

        private final short value;

        Protocol(int value) {
            this.value = (short) (value & 0xFFFF);
        }

        public short getValue() {
            return value;
        }
    }

    public static final Map<Short, Deserializer<? extends IPacket>> PPPOE_NEXT_PAYLOAD =
            ImmutableMap.<Short, Deserializer<? extends IPacket>>builder()
                    .put(Protocol.Ipv6.value, IPv6.deserializer())
                    .put(Protocol.Ipv4.value, IPv4.deserializer())
                    .build();

    private PPPoES() {
    }

    public PPPoES(Protocol protocol) {
        this.version = 0x1;
        this.type = 0x1;
        this.code = 0x00;
        this.protocol = protocol.value;
    }

    public byte getVersion() {
        return version;
    }

    public PPPoES setVersion(byte version) {
        this.version = version;
        return this;
    }

    public byte getType() {
        return type;
    }

    public PPPoES setType(byte type) {
        this.type = type;
        return this;
    }

    public byte getCode() {
        return code;
    }

    public PPPoES setCode(byte code) {
        this.code = code;
        return this;
    }

    public short getSessionId() {
        return sessionId;
    }

    public PPPoES setSessionId(short sessionId) {
        this.sessionId = sessionId;
        return this;
    }

    public short getPayloadLength() {
        return payloadLength;
    }

    public PPPoES setPayloadLength(short payloadLength) {
        this.payloadLength = payloadLength;
        return this;
    }

    public short getProtocol() {
        return protocol;
    }

    public PPPoES setProtocol(short protocol) {
        this.protocol = protocol;
        return this;
    }

    @Override
    public byte[] serialize() {
        byte[] payloadData = null;
        if (this.payload != null) {
            this.payload.setParent(this);
            payloadData = this.payload.serialize();
        }

        this.payloadLength = PPPOE_PROTOCOL_LENGTH;
        if (payloadData != null) {
            this.payloadLength = (short) (payloadData.length);
        }

        final byte[] data = new byte[this.payloadLength + HEADER_LENGTH];
        final ByteBuffer bb = ByteBuffer.wrap(data);
        bb.put((byte) ((this.version & 0xf) << 4 | this.type & 0xf));
        bb.put(this.code);
        bb.putShort(this.sessionId);
        bb.putShort(this.payloadLength);
        bb.putShort(this.protocol);

        if (payloadData != null) {
            bb.put(payloadData);
        }

        return data;
    }

    public static Deserializer<PPPoES> deserializer() {
        return (data, offset, length) -> {
            checkInput(data, offset, length, HEADER_LENGTH);

            PPPoES pppoes = new PPPoES();
            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);

            byte versionAndType = bb.get();
            pppoes.version = (byte) ((versionAndType & 0xf0) >> 4);
            pppoes.type = (byte) (versionAndType & 0x0f);
            pppoes.code = bb.get();
            pppoes.sessionId = bb.getShort();
            pppoes.payloadLength = bb.getShort();
            pppoes.protocol = bb.getShort();

            int remainingLength = bb.limit() - bb.position();
            if (remainingLength <= 0) {
                return pppoes;
            }

            Deserializer<? extends IPacket> deserializer;
            if (PPPoES.PPPOE_NEXT_PAYLOAD.containsKey(pppoes.protocol)) {
                deserializer = PPPoES.PPPOE_NEXT_PAYLOAD.get(pppoes.protocol);
            } else {
                deserializer = Data.deserializer();
            }

            pppoes.payload = deserializer.deserialize(data, bb.position(), remainingLength);
            pppoes.payload.setParent(pppoes);

            return pppoes;
        };
    }
}
