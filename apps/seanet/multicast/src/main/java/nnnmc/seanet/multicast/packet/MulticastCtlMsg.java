package nnnmc.seanet.multicast.packet;

import com.google.common.collect.ImmutableMap;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import org.onlab.packet.BasePacket;
import org.onlab.packet.Data;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Deserializer;
import org.onlab.packet.IPacket;
import org.onlab.packet.Ip6Address;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static org.onlab.packet.PacketUtils.checkInput;

public class MulticastCtlMsg extends BasePacket implements Cloneable {
    private static final Logger log = LoggerFactory.getLogger(MulticastCtlMsg.class);

    private Ip6Address srcIp;
    private Ip6Address dstIp;
    private IdpHeader idpHeader;
    private ScmpIdHeader scmpHeader;

    public static final Map<Integer, Deserializer<? extends IPacket>> NEXT_PAYLOAD =
            ImmutableMap.<Integer, Deserializer<? extends IPacket>>builder()
                    .put((int) IdpHeader.NLT_IDPV6, IdpHeader.deserializer())
                    .build();


    public static MulticastCtlMsg buildMsg(MulticastCtlMsgType msgType, SeaId seaId, Ip6Address srcIp,
                                           Ip6Address dstIp, Ip6Address extAddr) {
        MulticastCtlMsg msg = new MulticastCtlMsg();

        msg.srcIp = srcIp;
        msg.dstIp = dstIp;
        msg.idpHeader = IdpHeader.buildIdpHeader(IdpHeader.TLT_SCMP_ID, seaId, extAddr);
        msg.idpHeader.setSrvType((byte) MulticastConstant.MULTICAST_TOPO_DEFAULT);
        // msg.idpHeader.setFlag(IdpHeader.IDP_FLAG_SCMP);
        msg.scmpHeader = ScmpIdHeader.buildScmpHeader(msgType);
        return msg;
    }

    public MulticastCtlMsg reverseMsg() {
        MulticastCtlMsg bakMsg = this.clone();
        Ip6Address originSrcIp = this.getSrcIp();

        bakMsg.setSrcIp(this.getDstIp());
        if (Ip6Address.ZERO.equals(originSrcIp)) {
            bakMsg.setExtAddress(this.getDstIp());
        } else {
            bakMsg.setExtAddress(originSrcIp);
            bakMsg.setDstIp(originSrcIp);
        }
        return bakMsg;
    }

    //TODO:是否要根据newMsgType修改custominfo,比如从JOIN_DIRECT改为JOIN_INDIRECT
    public MulticastCtlMsg reverseMsg(MulticastCtlMsgType newMsgType) {
        return this.reverseMsg().setMsgType(newMsgType);
    }

    public MulticastCtlMsg reverseMsg(MulticastCtlMsgType newMsgType, Ip6Address extAddr) {
        return this.reverseMsg().setMsgType(newMsgType).setExtAddress(extAddr);
    }

    public MulticastCtlMsg forwardToExtAddr() {
        MulticastCtlMsg bakMsg = this.clone();
        return bakMsg.setSrcIp(this.getDstIp())
                .setDstIp(this.getExtAddress());
    }

    private MulticastCtlMsg() {
    }

    public IdpHeader getIdpHeader() {
        return idpHeader;
    }

    public Ip6Address getSrcIp() {
        return this.srcIp;
    }

    public Ip6Address getDstIp() {
        return this.dstIp;
    }

    public MulticastCtlMsg setSrcIp(Ip6Address srcIp) {
        this.srcIp = srcIp;
        return this;
    }

    public MulticastCtlMsg setDstIp(Ip6Address dstIp) {
        this.dstIp = dstIp;
        return this;
    }

    public SeaId getSrcSeaId() {
        if (idpHeader == null) {
            return SeaId.ZERO_SEAID;
        }
        return idpHeader.getSrcSeaId();
    }

    public SeaId getDstSeaId() {
        if (idpHeader == null) {
            return SeaId.ZERO_SEAID;
        }
        return idpHeader.getDstSeaId();
    }

    public MulticastCtlMsgType getMsgType() {
        if (this.scmpHeader == null) {
            return MulticastCtlMsgType.UNDEFINED;
        }
        return scmpHeader.getMucmpType();
    }

    public MulticastCtlMsg setMsgType(MulticastCtlMsgType msgType) {
        if (this.scmpHeader == null) {
            return this;
        }
        this.scmpHeader.setMucmpType(msgType);
        return this;
    }

    public Ip6Address getExtAddress() {
        if (idpHeader == null) {
            return Ip6Address.ZERO;
        }
        return this.idpHeader.getExtAddress();
    }

    public MulticastCtlMsg setExtAddress(Ip6Address extAddr) {
        if (idpHeader == null) {
            log.warn("current idpHeader is null");
            return this;
        }
        this.idpHeader.setExtAddress(extAddr);
        return this;
    }

    public Collection<CustomInfo> getCustomInfos() {
        if (scmpHeader == null) {
            log.warn("current scmpHeader is null");
            return Collections.emptyList();
        }
        return this.scmpHeader.getCustomInfos();
    }

    public Optional<CustomInfo> getCustomInfo(CustomInfoType customInfoType) {
        if (Objects.isNull(customInfoType) || scmpHeader == null) {
            return Optional.empty();
        }
        return this.scmpHeader.getCustomInfo(customInfoType);
    }


    public boolean checkCustomInfo(CustomInfoType customInfoType) {
        if (Objects.isNull(customInfoType) || scmpHeader == null) {
            return false;
        }
        return this.scmpHeader.checkCustomInfo(customInfoType);
    }

    public boolean checkCustomInfo(CustomInfoType... customInfoType) {
        if (Objects.isNull(customInfoType) || customInfoType.length == 0 || scmpHeader == null) {
            return true;
        }
        return this.scmpHeader.checkCustomInfo(customInfoType);
    }

    public MulticastCtlMsg setCustomInfos(Set<CustomInfo> customInfos) {
        if (scmpHeader == null) {
            log.warn("current scmpHeader is null");
            return this;
        }
        this.scmpHeader.setCustomInfos(customInfos);
        return this;
    }

    public MulticastCtlMsg addCustomInfo(CustomInfoType type, byte... value) {
        if (scmpHeader == null) {
            log.warn("current scmpHeader is null");
            return this;
        }

        this.scmpHeader.addCustomInfo(CustomInfo.valueOf(type, value));
        return this;
    }

    public MulticastCtlMsg addCustomInfo(CustomInfo customInfo) {
        if (scmpHeader == null) {
            log.warn("current scmpHeader is null");
            return this;
        }
        this.scmpHeader.addCustomInfo(customInfo);
        return this;
    }

    public MulticastCtlMsg removeCustomInfo(CustomInfo customInfo) {
        if (scmpHeader == null) {
            log.warn("current scmpHeader is null");
            return this;
        }
        this.scmpHeader.removeCustomInfo(customInfo);
        return this;
    }

    public MulticastCtlMsg removeCustomInfo(CustomInfoType customInfoType) {
        if (scmpHeader == null) {
            log.warn("current scmpHeader is null");
            return this;
        }
        this.scmpHeader.removeCustomInfo(customInfoType);
        return this;
    }

    public MulticastCtlMsg clearCustomInfo(CustomInfoType... excludeType) {
        if (scmpHeader == null) {
            log.warn("current scmpHeader is null");
            return this;
        }
        if (excludeType == null) {
            this.scmpHeader.clearCustomInfo();
        } else {
            this.scmpHeader.clearCustomInfo(excludeType);
        }
        return this;
    }
    
    @Override
    public byte[] serialize() {
        if (this.idpHeader == null) {
            return new byte[0];
        }
        byte[] idpHeader = this.idpHeader.serialize();
        if (idpHeader == null || idpHeader.length == 0) {
            return new byte[0];
        }

        if (this.scmpHeader == null) {
            return idpHeader;
        }
        byte[] scmpWithCustomInfo = this.scmpHeader.serialize();
        if (scmpWithCustomInfo == null || scmpWithCustomInfo.length == 0) {
            return idpHeader;
        }

        byte[] result = new byte[idpHeader.length + scmpWithCustomInfo.length];

        System.arraycopy(idpHeader, 0, result, 0, idpHeader.length);
        System.arraycopy(scmpWithCustomInfo, 0, result, idpHeader.length, scmpWithCustomInfo.length);

        return result;
    }

    public static Deserializer<MulticastCtlMsg> deserializer() {
        return (data, offset, length) -> {
            MulticastCtlMsg msg = new MulticastCtlMsg();

            try {
                checkInput(data, offset, length, IdpHeader.FIX_IDP_HEADER_LEN + SeaId.SeaIdLength.TWO_BYTE.getLen() + ScmpHeader.SCMP_HEADER_LEN);
                IdpHeader idp = IdpHeader.deserializer().deserialize(data, offset, length);
                if (Objects.nonNull(idp)) {
                    boolean isMulticast = idp.getIraType()
                            .map(iraType -> Objects.equals(iraType, IdpHeader.IraType.MULTICAST))
                            .orElse(true);
                    if (!isMulticast) {
                        log.debug("this packet is not multicast, ignore. iraType:{}", idp.getIraType());
                        return null;
                    }
                    IPacket scmp = idp.getPayload();
                    if (scmp instanceof ScmpIdHeader) {
                        msg.scmpHeader = (ScmpIdHeader) scmp;
                    }
                    idp.getPayload().setParent(null);
                    idp.setPayload(new Data());
                    msg.idpHeader = idp;
                } else {
                    log.warn("deserialize idp failed");
                    return msg;
                }
            } catch (DeserializationException | NullPointerException e) {
                log.error(e.getMessage(), e);
                return msg;
            }
            return msg;
        };
    }

    @Override
    public MulticastCtlMsg clone() {
        MulticastCtlMsg clone = new MulticastCtlMsg();
        if (Objects.isNull(this.srcIp)) {
            clone.srcIp = Ip6Address.ZERO;
        } else {
            clone.srcIp = Ip6Address.valueOf(this.srcIp.toOctets());
        }
        if (Objects.isNull(this.dstIp)) {
            clone.dstIp = Ip6Address.ZERO;
        } else {
            clone.dstIp = Ip6Address.valueOf(this.dstIp.toOctets());
        }
        clone.idpHeader = this.idpHeader.clone();
        clone.scmpHeader = this.scmpHeader.clone();
        return clone;
    }
}
