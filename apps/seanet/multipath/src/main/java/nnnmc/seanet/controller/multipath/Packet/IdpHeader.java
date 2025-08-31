package nnnmc.seanet.controller.multipath.Packet;

import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.util.MultipathCommonUtil;
import org.onlab.packet.BasePacket;

import com.google.common.collect.ImmutableMap;
import org.onlab.packet.Data;
import org.onlab.packet.Deserializer;
import org.onlab.packet.IPacket;
import org.onlab.packet.Ip6Address;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import static nnnmc.seanet.controller.multipath.beans.MultipathConsts.SEAID_LEN;
import static org.onlab.packet.PacketUtils.checkInput;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/7/1
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpHeader extends BasePacket implements Cloneable{
    public static final byte D_SEAID_TYPE = 0x2;
    public static final byte S_SEAID_TYPE = 0x2;
    public static final byte IDP_FLAG_SCMP = 0x3;
    public static final int PREF_LEN = 7;
    public static final short FIX_IDP_HEADER_LEN = 8;
    public static final short MIN_IDP_HEADER_LEN = (short) (FIX_IDP_HEADER_LEN + SeaId.MIN_SEAID_LEN);
    public static final int IPV6_NEXT_HEADER_IDP = 0x92;
    public static final byte NLT_IDPV6 = 0x0;
    public static final byte TLT_SCMP_ID = 0x0;
    public static final int MAX_AU_NUM = 7;

    private byte nextHeader = NLT_IDPV6; // 2bits
    private byte version = 0x0; // 6bits
    // PType 1Byte
    private byte tlt;
    private short headerLen;

    // IDP_Flags 1Byte
    private boolean iraFlag; // bit7
    private boolean eaFlag = true; // bit6
    private byte auNum; // bit5-bit3
    private byte reserved; // bit2-bit0

    // seaIdType 1Byte
    private byte dstSeaIdType = D_SEAID_TYPE;
    private byte srcSeaIdType = S_SEAID_TYPE;
    // seaIdLength 1Byte
    private SeaId.SeaIdLength seaIdLen = SeaId.SeaIdLength.TWENTY_BYTE;
    private byte srvType; // 6bits
    private byte rost; // 2bits
    private byte qp; // 1Byte

    // variable length
    private SeaId dstSeaId;
    // optional, variable length, exist value when (srcSeaIdType != 0)
    private SeaId srcSeaId;
    // optional, exist value when (iraFlag == 1)
    private byte iraTc; // 1Byte
    private byte iraAs; // 1Byte
    private byte iraType; // 4bits
    private short iraPara; // 12bits
    // optional, exist value when (eaFlag == 1)
    private Ip6Address extAddress;
    private final List<SeaId> auxSeaIds = new CopyOnWriteArrayList<>();

    private IdpHeader() {
    }

    public static final Map<Integer, Deserializer<? extends IPacket>> IDP_NEXT_PAYLOAD =
            ImmutableMap.<Integer, Deserializer<? extends IPacket>>builder()
                    .put((int) IdpHeader.TLT_SCMP_ID, ScmpIdHeader.deserializer())
                    .build();

    public static IdpHeader buildIdpHeader(byte tlt, SeaId dstSeaId, int mIra, int uIra, int emi, Ip6Address extAddress, SeaId auxId, List<Ip6Address> path) {
        IdpHeader idpHeader = new IdpHeader();
        idpHeader.tlt = tlt;
        idpHeader.iraFlag = true;
        idpHeader.iraType = 0x1;
        idpHeader.iraTc = (byte) ((mIra << (MultipathConsts.IRATC_LEN - MultipathConsts.MIRA_LEN)) + (uIra << (MultipathConsts.IRATC_LEN - MultipathConsts.MIRA_LEN- MultipathConsts.UIRA_LEN)));
        idpHeader.iraPara = (short)(emi<<8);
        idpHeader.dstSeaId = dstSeaId;
        idpHeader.srcSeaId = SeaId.ZERO_SEAID;
        idpHeader.extAddress = extAddress;
        idpHeader.auNum = (byte) (path.size()+1);
        idpHeader.auxSeaIds.add(auxId);
        for(Ip6Address ip : path){
            ByteBuffer auxIp = ByteBuffer.allocate(SEAID_LEN);
            auxIp.putInt(0);
            auxIp.put(ip.toOctets());
            idpHeader.auxSeaIds.add(SeaId.valueOf(auxIp.array()));
        }
        return idpHeader;
    }
    public static IdpHeader buildIdpHeader(byte tlt, SeaId dstSeaId, Ip6Address extAddress, List<SeaId> auxSeaIds) {
        IdpHeader idpHeader = new IdpHeader();
        idpHeader.tlt = tlt;
        idpHeader.dstSeaId = dstSeaId;
        idpHeader.srcSeaId = SeaId.ZERO_SEAID;
        idpHeader.extAddress = extAddress;
        idpHeader.auNum = (byte) (auxSeaIds.size());
        idpHeader.auxSeaIds.addAll(auxSeaIds);
        return idpHeader;
    }
    @Override
    public byte[] serialize() {
        this.auNum = (byte) Math.min(auxSeaIds.size(), MAX_AU_NUM);
        this.headerLen = calculateHeaderLen();


        final byte[] data = new byte[this.headerLen];
        final ByteBuffer bb = ByteBuffer.wrap(data);

        bb.put(MultipathCommonUtil.combineBytes(nextHeader, version, 2, 6));
        bb.put(this.tlt);
        bb.put((byte) this.headerLen);
        byte[] flags = {getIraFlagByte(), getEaFlagByte(), auNum, reserved};
        byte idpFlags = MultipathCommonUtil.combineBytes(flags, 7, 6, 3, 0);
        bb.put(idpFlags);

        bb.put((byte) (this.dstSeaIdType << 4 | this.srcSeaIdType));
        bb.put(this.seaIdLen.getFlag());
        bb.put(MultipathCommonUtil.combineBytes(this.srvType, this.rost, 6, 2));
        bb.put(this.qp);

        bb.put(Objects.isNull(dstSeaId) ? SeaId.ZERO_SEAID.getSeaId() : dstSeaId.getSeaId());
        if (haveSrcSeaId()) {
            bb.put(Objects.isNull(srcSeaId) ? SeaId.ZERO_SEAID.getSeaId() : srcSeaId.getSeaId());
        }
        if (iraFlag) {
            bb.put(this.iraTc);
            bb.put(this.iraAs);
            short combinedValue = (short) ((this.iraType << 12) | (this.iraPara & 0xFFF));
            bb.putShort(combinedValue);
        }
        if (eaFlag) {
            bb.put(Objects.isNull(extAddress) ? Ip6Address.ZERO.toOctets() : extAddress.toOctets());
        }
        for (int i = 0; i < this.auNum; i++) {
            bb.put(auxSeaIds.get(i).getSeaId());
        }
        return data;
    }

    private short calculateHeaderLen() {
        int seaIdLenLen = this.seaIdLen.getLen();
        int result = FIX_IDP_HEADER_LEN + seaIdLenLen;
        if (haveSrcSeaId()) {
            result += seaIdLenLen;
        }
        if (iraFlag) {
            result += 4;
        }
        if (eaFlag) {
            result += Ip6Address.BYTE_LENGTH;
        }
        if (auNum > 0) {
            result += seaIdLenLen * auNum;
        }
        return (short) result;
    }

    private boolean haveSrcSeaId() {
        return srcSeaIdType != 0x0;
    }

    private byte getIraFlagByte() {
        return (byte) (this.iraFlag ? 0x1 : 0x0);
    }

    private byte getEaFlagByte() {
        return (byte) (this.eaFlag ? 0x1 : 0x0);
    }

    private static byte[] getSeaIdBytes(ByteBuffer bb, SeaId.SeaIdLength seaIdLength) {
        byte[] srcSeaIdBytes = new byte[seaIdLength.getLen()];
        bb.get(srcSeaIdBytes);
        return srcSeaIdBytes;
    }

    public static Deserializer<IdpHeader> deserializer() throws RuntimeException {
        return (data, offset, length) -> {
            checkInput(data, offset, length, MIN_IDP_HEADER_LEN);

            IdpHeader idpHeader = new IdpHeader();
            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);
            byte versionByte = bb.get();
            idpHeader.nextHeader = (byte) MultipathCommonUtil.getBitRange(versionByte, 6, 2);
            idpHeader.version = (byte) MultipathCommonUtil.getBitRange(versionByte, 0, 6);
            idpHeader.tlt = bb.get();
            idpHeader.headerLen = bb.get();

            byte idpFlags = bb.get();
            idpHeader.iraFlag = MultipathCommonUtil.getBitRange(idpFlags, 7, 1) == 1;
            idpHeader.eaFlag = MultipathCommonUtil.getBitRange(idpFlags, 6, 1) == 1;
            idpHeader.auNum = (byte) MultipathCommonUtil.getBitRange(idpFlags, 3, 3);
            idpHeader.reserved = (byte) MultipathCommonUtil.getBitRange(idpFlags, 0, 3);

            byte seaIdType = bb.get();
            idpHeader.dstSeaIdType = (byte) MultipathCommonUtil.getBitRange(seaIdType, 4, 4);
            idpHeader.srcSeaIdType = (byte) MultipathCommonUtil.getBitRange(seaIdType, 0, 4);

            byte seaIdLen = bb.get();
            SeaId.SeaIdLength seaIdLength = SeaId.SeaIdLength.valueOf(seaIdLen)
                    .orElseThrow(() -> new RuntimeException(String.format("not support seaIdLength for 0x%x", seaIdLen)));
            idpHeader.seaIdLen = seaIdLength;

            byte srvTypeAndRost = bb.get();
            idpHeader.srvType = (byte) MultipathCommonUtil.getBitRange(srvTypeAndRost, 2, 6);
            idpHeader.rost = (byte) MultipathCommonUtil.getBitRange(srvTypeAndRost, 0, 2);
            idpHeader.qp = bb.get();
            idpHeader.dstSeaId = SeaId.valueOf(getSeaIdBytes(bb, seaIdLength), seaIdLength);

            if (idpHeader.haveSrcSeaId()) {
                idpHeader.srcSeaId = SeaId.valueOf(getSeaIdBytes(bb, seaIdLength), seaIdLength);
            }
            if (idpHeader.iraFlag) {
                idpHeader.iraTc = bb.get();
                idpHeader.iraAs = bb.get();
                short iraTypeAndParam = bb.getShort();
                idpHeader.iraType = (byte) MultipathCommonUtil.getBitRange(iraTypeAndParam, 12, 4);
                idpHeader.iraPara = (short) MultipathCommonUtil.getBitRange(iraTypeAndParam, 0, 12);
            }
            if (idpHeader.eaFlag) {
                byte[] extAddr = new byte[Ip6Address.BYTE_LENGTH];
                bb.get(extAddr);
                idpHeader.extAddress = Ip6Address.valueOf(extAddr);
            }
            for (byte i = 0; i < idpHeader.auNum; i++) {
                SeaId auxSeaId = SeaId.valueOf(getSeaIdBytes(bb, seaIdLength), seaIdLength);
                idpHeader.auxSeaIds.add(auxSeaId);
            }

            int remainingLength = bb.limit() - bb.position();
            if (remainingLength <= 0) {
                return idpHeader;
            }

            Deserializer<? extends IPacket> deserializer;
            if (IdpHeader.IDP_NEXT_PAYLOAD.containsKey((int) idpHeader.tlt)) {
                deserializer = IdpHeader.IDP_NEXT_PAYLOAD.get((int) idpHeader.tlt);
            } else {
                deserializer = Data.deserializer();
            }

            idpHeader.payload = deserializer.deserialize(data, bb.position(), remainingLength);
            idpHeader.payload.setParent(idpHeader);
            return idpHeader;
        };
    }

    @Override
    public IdpHeader clone() {
        IdpHeader idpHeaderBack = buildIdpHeader(this.tlt, this.dstSeaId, this.extAddress, this.auxSeaIds);
        copyProperties(idpHeaderBack);

        return idpHeaderBack;
    }

    private void copyProperties(IdpHeader target) {
        target.nextHeader = this.nextHeader;
        target.version = this.version;
        target.tlt = this.tlt;
        target.headerLen = this.headerLen;
        target.iraFlag = this.iraFlag;
        target.eaFlag = this.eaFlag;
        target.auNum = this.auNum;
        target.reserved = this.reserved;

        target.dstSeaIdType = this.dstSeaIdType;
        target.srcSeaIdType = this.srcSeaIdType;
        target.seaIdLen = this.seaIdLen;

        target.srvType = this.srvType;
        target.rost = this.rost;
        target.qp = this.qp;

        target.dstSeaId = Objects.isNull(dstSeaId) ? SeaId.zeroSeaId(target.seaIdLen) : dstSeaId;
        if (target.haveSrcSeaId()) {
            target.srcSeaId = Objects.isNull(srcSeaId) ? SeaId.zeroSeaId(target.seaIdLen) : srcSeaId;
        }
        if (target.iraFlag) {
            target.iraTc = this.iraTc;
            target.iraAs = this.iraAs;
            target.iraType = this.iraType;
            target.iraPara = this.iraPara;
        }
        if (target.eaFlag) {
            target.extAddress = Objects.isNull(this.extAddress) ? Ip6Address.ZERO : this.extAddress;
        }
        if (target.auNum > 0) {
            target.auxSeaIds.addAll(this.auxSeaIds);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        if (!super.equals(o)) {
            return false;
        }
        IdpHeader idpHeader = (IdpHeader) o;
        return nextHeader == idpHeader.nextHeader && version == idpHeader.version && tlt == idpHeader.tlt && headerLen == idpHeader.headerLen
                && iraFlag == idpHeader.iraFlag && eaFlag == idpHeader.eaFlag && auNum == idpHeader.auNum && reserved == idpHeader.reserved
                && dstSeaIdType == idpHeader.dstSeaIdType && srcSeaIdType == idpHeader.srcSeaIdType
                && srvType == idpHeader.srvType && rost == idpHeader.rost && qp == idpHeader.qp
                && iraTc == idpHeader.iraTc && iraAs == idpHeader.iraAs && iraType == idpHeader.iraType && iraPara == idpHeader.iraPara
                && seaIdLen == idpHeader.seaIdLen
                && Objects.equals(dstSeaId, idpHeader.dstSeaId) && Objects.equals(srcSeaId, idpHeader.srcSeaId)
                && Objects.equals(extAddress, idpHeader.extAddress) && Objects.equals(auxSeaIds, idpHeader.auxSeaIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), nextHeader, version, tlt, headerLen, iraFlag, eaFlag, auNum, reserved,
                dstSeaIdType, srcSeaIdType, seaIdLen, srvType, rost, qp,
                dstSeaId, srcSeaId, iraTc, iraAs, iraType, iraPara, extAddress, auxSeaIds);
    }

    @Override
    public String toString() {
        return "IdpHeader{" +
                "nextHeader=" + nextHeader +
                ", version=" + version +
                ", tlt=" + tlt +
                ", headerLen=" + headerLen +
                ", iraFlag=" + iraFlag +
                ", eaFlag=" + eaFlag +
                ", auNum=" + auNum +
                ", reserved=" + reserved +
                ", dstSeaIdType=" + dstSeaIdType +
                ", srcSeaIdType=" + srcSeaIdType +
                ", dstSeaIdLen=" + seaIdLen +
                ", srvType=" + srvType +
                ", rost=" + rost +
                ", qp=" + qp +
                ", dstSeaId=" + dstSeaId +
                ", srcSeaId=" + srcSeaId +
                ", iraTc=" + iraTc +
                ", iraAs=" + iraAs +
                ", iraType=" + iraType +
                ", iraPara=" + iraPara +
                ", extAddress=" + extAddress +
                ", auxSeaIds=" + auxSeaIds +
                '}';
    }

    public byte getNextHeader() {
        return nextHeader;
    }

    public byte getIraType(){
        return iraType;
    }

    public List<SeaId> getAuxSeaIds() {
        return auxSeaIds;
    }
    public int getMIrA(){
        return (iraTc >> 5) & 0x07;
    }

    public int getEmi(){
        return (iraPara & 0x0f00)>>8;
    }
    public IdpHeader setNextHeader(byte nextHeader) {
        this.nextHeader = nextHeader;
        return this;
    }

    public byte getTlt() {
        return tlt;
    }

    public IdpHeader setTlt(byte tlt) {
        this.tlt = tlt;
        return this;
    }

    public short getHeaderLen() {
        if (headerLen <= 0) {
            headerLen = calculateHeaderLen();
        }
        return headerLen;
    }

    public IdpHeader setHeaderLen(short headerLen) {
        this.headerLen = headerLen;
        return this;
    }

    public byte getDstSeaIdType() {
        return dstSeaIdType;
    }

    public IdpHeader setDstSeaIdType(byte dstSeaIdType) {
        this.dstSeaIdType = dstSeaIdType;
        return this;
    }

    public byte getSrcSeaIdType() {
        return srcSeaIdType;
    }

    public IdpHeader setSrcSeaIdType(byte srcSeaIdType) {
        this.srcSeaIdType = srcSeaIdType;
        return this;
    }

    public byte getSeaIdLen() {
        return (byte) seaIdLen.getLen();
    }

    public IdpHeader setSeaIdLen(SeaId.SeaIdLength seaIdLen) {
        this.seaIdLen = seaIdLen;
        return this;
    }

    public byte getSrvType() {
        return srvType;
    }

    public IdpHeader setSrvType(byte srvType) {
        this.srvType = srvType;
        return this;
    }

    public byte getReserved() {
        return reserved;
    }

    public IdpHeader setReserved(byte reserved) {
        this.reserved = reserved;
        return this;
    }

    public SeaId getDstSeaId() {
        return dstSeaId;
    }

    public IdpHeader setDstSeaId(SeaId dstSeaId) {
        this.dstSeaId = Objects.isNull(dstSeaId) ? SeaId.ZERO_SEAID : dstSeaId;
        return this;
    }

    public SeaId getSrcSeaId() {
        return srcSeaId;
    }

    public IdpHeader setSrcSeaId(SeaId srcSeaId) {
        this.srcSeaId = Objects.isNull(srcSeaId) ? SeaId.ZERO_SEAID : srcSeaId;
        return this;
    }

    public Ip6Address getExtAddress() {
        return extAddress;
    }

    public IdpHeader setExtAddress(Ip6Address extAddress) {
        this.extAddress = Objects.isNull(extAddress) ? Ip6Address.ZERO : extAddress;
        return this;
    }
}
