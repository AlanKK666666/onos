package nnnmc.seanet.controller.multipath.Packet;

import nnnmc.seanet.controller.multipath.beans.CustomInfoType;
import nnnmc.seanet.controller.multipath.beans.MultipathCtlPktType;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.BasePacket;
import org.onlab.packet.Deserializer;
import org.onlab.packet.Ip6Address;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.stream.Collectors;

import static nnnmc.seanet.controller.multipath.beans.MultipathConsts.IPV6_LEN;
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
public class ScmpIdHeader  extends BasePacket implements Cloneable {
    private static final Logger log = LoggerFactory.getLogger(ScmpIdHeader.class);
    public static final int SCMPID_HEADER_LEN = 40;
    public static final byte SCMPID_TYPE = 0x2;

    private byte type = 0x02;
    private byte code;
    private int checksum;
    private short sequenceNumber;
    private Ip6Address mtpSrc;
    private Ip6Address mtpDst;
    private MultipathCtlPktType mucmpType;
    private Set<CustomInfo> customInfos = new CopyOnWriteArraySet<>();

    private ScmpIdHeader(MultipathCtlPktType msgType, short sequenceNumber, Ip6Address mtpSrc, Ip6Address mtpDst, Set<CustomInfo> customInfos) {
        if (Objects.isNull(msgType)) {
            msgType = MultipathCtlPktType.UNDEFINED;
        }
        this.mucmpType = msgType;
        this.code = msgType.getCode();
        this.mtpSrc = mtpSrc;
        this.mtpDst = mtpDst;
        this.sequenceNumber = sequenceNumber;
        this.customInfos.addAll(customInfos);
    }

    private ScmpIdHeader(MultipathCtlPktType msgType, short sequenceNumber, Ip6Address mtpSrc, Ip6Address mtpDst) {
        if (Objects.isNull(msgType)) {
            msgType = MultipathCtlPktType.UNDEFINED;
        }
        this.mucmpType = msgType;
        this.code = msgType.getCode();
        this.mtpSrc = mtpSrc;
        this.mtpDst = mtpDst;
        this.sequenceNumber = sequenceNumber;
    }

    private ScmpIdHeader() {}

    public static ScmpIdHeader buildScmpIdHeader(MultipathCtlPktType msgType, short sequenceNumber, Ip6Address mtpSrc, Ip6Address mtpDst, Set<CustomInfo> customInfos) {
        return new ScmpIdHeader(msgType, sequenceNumber, mtpSrc, mtpDst, customInfos);
    }
    public static ScmpIdHeader buildScmpIdHeader(MultipathCtlPktType msgType, short sequenceNumber, Ip6Address mtpSrc, Ip6Address mtpDst) {
        return new ScmpIdHeader(msgType, sequenceNumber, mtpSrc, mtpDst);
    }

    public MultipathCtlPktType getMucmpType() {
        return mucmpType;
    }

    public byte getCode() {
        return code;
    }

    public Ip6Address getMtpDst() {
        return mtpDst;
    }

    public Ip6Address getMtpSrc() {
        return mtpSrc;
    }

    public short getSequenceNumber() {
        return sequenceNumber;
    }

    public ScmpIdHeader setMucmpType(MultipathCtlPktType mucmpType) {
        this.mucmpType = Objects.isNull(mucmpType) ? MultipathCtlPktType.UNDEFINED : mucmpType;
        this.code = mucmpType.getCode();
        return this;
    }

    public Set<CustomInfo> getCustomInfos() {
        return Objects.isNull(customInfos) ? new CopyOnWriteArraySet<>() : this.customInfos;
    }

    public boolean checkCustomInfo(CustomInfoType... customInfoType) {
        boolean checkEmpty = Objects.isNull(customInfoType) || customInfoType.length == 0;
        if (CollectionUtils.isEmpty(customInfos) && !checkEmpty) {
            return false;
        }

        // 判断是否包含要检查的类型
        boolean containsType = true;
        if (!checkEmpty) {
            Set<CustomInfoType> allTypes = customInfos.stream()
                    .map(CustomInfo::getType).collect(Collectors.toSet());
            containsType = Arrays.stream(customInfoType)
                    .allMatch(checkType -> containsCustomInfo(allTypes, checkType));
        }
        if (!containsType) {
            return false;
        }

        return customInfos.stream()
                .filter(customInfo -> Objects.nonNull(customInfo) && Objects.nonNull(customInfo.getType()))
                .filter(customInfo -> checkEmpty || containsCustomInfo(Set.of(customInfoType), customInfo.getType()))
                .allMatch(customInfo -> customInfo.getType().valueValid(customInfo.getValue()));
    }

    private boolean containsCustomInfo(Set<CustomInfoType> customInfoTypes, CustomInfoType customInfoType) {
        if (CollectionUtils.isEmpty(customInfoTypes)) {
            return false;
        }
        return customInfoTypes.contains(customInfoType);
    }

    public Optional<CustomInfo> getCustomInfo(CustomInfoType customInfoType) {
        if (Objects.isNull(customInfoType)) {
            return Optional.empty();
        }
        return getCustomInfos().stream()
                .filter(Objects::nonNull)
                .filter(customInfo -> Objects.equals(customInfo.getType(), customInfoType))
                .findFirst();
    }

    public ScmpIdHeader setCustomInfos(Set<CustomInfo> customInfos) {
        if (Objects.nonNull(customInfos)) {
            this.customInfos = customInfos;
        }
        return this;
    }

    public ScmpIdHeader addCustomInfo(CustomInfo customInfo) {
        if (Objects.isNull(this.customInfos)) {
            this.customInfos = new CopyOnWriteArraySet<>();
        }
        if (Objects.isNull(customInfo) || this.customInfos.contains(customInfo)) {
            return this;
        }
        this.customInfos.add(customInfo);
        return this;
    }

    public ScmpIdHeader removeCustomInfo(CustomInfo customInfo) {
        if (Objects.isNull(customInfo) || CollectionUtils.isEmpty(this.customInfos)) {
            return this;
        }
        this.customInfos.remove(customInfo);
        return this;
    }

    public ScmpIdHeader removeCustomInfo(CustomInfoType customInfoType) {
        if (Objects.isNull(customInfoType) || CollectionUtils.isEmpty(this.customInfos)) {
            return this;
        }
        this.customInfos = this.customInfos.stream()
                .filter(Objects::nonNull)
                .filter(customInfo -> customInfo.getTypeValue() != customInfoType.getType())
                .collect(Collectors.toCollection(CopyOnWriteArraySet::new));
        return this;
    }

    public ScmpIdHeader clearCustomInfo(CustomInfoType... excludeType) {
        if (CollectionUtils.isEmpty(this.customInfos)) {
            return this;
        }
        if (Objects.isNull(excludeType) || excludeType.length == 0) {
            this.customInfos.clear();
        } else {
            this.customInfos = this.customInfos.stream()
                    .filter(customInfo -> Objects.nonNull(customInfo)
                            && containsCustomInfo(Set.of(excludeType), customInfo.getType()))
                    .collect(Collectors.toCollection(CopyOnWriteArraySet::new));
        }
        return this;
    }

    /**
     * 深拷贝
     *
     * @return 拷贝的对象
     */
    @Override
    public ScmpIdHeader clone() {
        ScmpIdHeader scmp = buildScmpIdHeader(this.mucmpType, this.sequenceNumber, this.mtpSrc, this.mtpDst);
        scmp.customInfos = CustomInfo.clone(this.customInfos);
        return scmp;
    }

    @Override
    public byte[] serialize() {
        byte[] customInfo = CustomInfo.serializeCustomInfos(this.customInfos);
        final ByteBuffer bb = ByteBuffer.allocate(SCMPID_HEADER_LEN+customInfo.length);
        bb.put(this.type);
        bb.put(this.code);
        bb.putShort((short) this.checksum);
        bb.putShort(this.sequenceNumber);
        bb.putShort((short)this.customInfos.size());
        bb.put(this.mtpSrc.toOctets());
        bb.put(this.mtpDst.toOctets());
        if (customInfo.length > 0) {
            bb.put(customInfo);
        }
        return bb.array();
    }

    public static Deserializer<ScmpIdHeader> deserializer() {
        return (data, offset, length) -> {
            checkInput(data, offset, length, SCMPID_HEADER_LEN);

            ScmpIdHeader scmpId = new ScmpIdHeader();
            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);
            scmpId.type = bb.get();
            scmpId.code = bb.get();
            scmpId.checksum = bb.getShort();
            scmpId.sequenceNumber = bb.getShort();
            short TlvNum = bb.getShort();
            byte[] ip = new byte[IPV6_LEN];
            bb.get(ip);
            scmpId.mtpSrc = Ip6Address.valueOf(ip);
            bb.get(ip);
            scmpId.mtpDst = Ip6Address.valueOf(ip);
            int remainingLength = bb.limit() - bb.position();

            if (remainingLength <= 0) {
                scmpId.customInfos = new CopyOnWriteArraySet<>();
            } else {
                scmpId.customInfos = CustomInfo.deserializeBatch(data, bb.position(), remainingLength);
            }
            scmpId.mucmpType = parseMultiPathCtlMsgType(scmpId.code);
            return scmpId;
        };
    }

    public static MultipathCtlPktType parseMultiPathCtlMsgType(byte mucmpType) {
        return MultipathCtlPktType.getMsgType(mucmpType);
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
        ScmpIdHeader that = (ScmpIdHeader) o;
        return type == that.type
                && code == that.code
                && checksum == that.checksum
                && sequenceNumber == that.sequenceNumber
                && Objects.equals(mtpSrc, that.mtpSrc)
                && Objects.equals(mtpDst, that.mtpDst)
                && mucmpType == that.mucmpType
                && Objects.equals(customInfos, that.customInfos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, code, checksum, sequenceNumber, mtpSrc, mtpDst, mucmpType, customInfos);
    }
}
