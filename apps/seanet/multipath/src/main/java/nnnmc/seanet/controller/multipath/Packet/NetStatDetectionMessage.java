package nnnmc.seanet.controller.multipath.Packet;

import com.google.common.collect.ImmutableMap;
import nnnmc.seanet.controller.multipath.beans.CustomInfoType;
import nnnmc.seanet.controller.multipath.beans.MultipathCtlPktType;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import org.onlab.packet.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

import static nnnmc.seanet.controller.multipath.beans.MultipathConsts.MLP_DEFAULT_TOPO;
import static org.onlab.packet.PacketUtils.checkInput;

/**
 * <pre>
 * 网络状态探测报文
 * <pre/>
 *
 * @author xiewei
 * @date 2024/7/1
 * @since SeaCentralCtl 1.4.0
 **/
public class NetStatDetectionMessage extends BasePacket implements Cloneable{
    private static final Logger log = LoggerFactory.getLogger(NetStatDetectionMessage.class);

    private Ip6Address srcIp;
    private Ip6Address dstIp;
    private IdpHeader idpHeader;
    private ScmpIdHeader scmpIdHeader;

    public static final Map<Integer, Deserializer<? extends IPacket>> NEXT_PAYLOAD =
            ImmutableMap.<Integer, Deserializer<? extends IPacket>>builder()
                    .put((int) IdpHeader.NLT_IDPV6, IdpHeader.deserializer())
                    .build();


    public static NetStatDetectionMessage buildMsg(MultipathCtlPktType msgType, SeaId seaId, Ip6Address srcIp,
                                                   Ip6Address dstIp,int mIra, int uIra, int emi, Ip6Address extAddr, SeaId auxId, List<Ip6Address> path, Ip6Address mtpSrc, Ip6Address mtpDst, Set<CustomInfo> customInfos, short sequenceNumber) {
        NetStatDetectionMessage msg = new NetStatDetectionMessage();

        msg.srcIp = srcIp;
        msg.dstIp = dstIp;
        msg.idpHeader = IdpHeader.buildIdpHeader(IdpHeader.TLT_SCMP_ID, seaId, mIra, uIra, emi, extAddr, auxId, path);
        msg.idpHeader.setSrvType((byte) MLP_DEFAULT_TOPO);
        msg.scmpIdHeader = ScmpIdHeader.buildScmpIdHeader(msgType, sequenceNumber, mtpSrc, mtpDst, customInfos);
        return msg;
    }

    public static Ethernet buildPacket(MultipathCtlPktType msgType, SeaId seaId, Ip6Address srcIp,
                                    Ip6Address dstIp, int mIra, int uIra, int emi, Ip6Address extAddr, SeaId auxId, List<Ip6Address> path, Ip6Address mtpSrc, Ip6Address mtpDst,Set<CustomInfo> customInfos, short sequenceNumber) {

        NetStatDetectionMessage msg = buildMsg(msgType,seaId,srcIp,dstIp,mIra,uIra,emi,extAddr,auxId,path,mtpSrc,mtpDst,customInfos,sequenceNumber);
        Ethernet ethernet = new Ethernet();
        MacAddress srcMac = MacAddress.ZERO;
        MacAddress dstMac = MacAddress.ZERO;
        ethernet.setDestinationMACAddress(dstMac);
        ethernet.setSourceMACAddress(srcMac);
        ethernet.setEtherType(Ethernet.TYPE_IPV6);

        IPv6 ipv6 = new IPv6();
        ipv6.setSourceAddress(srcIp.toOctets());
        ipv6.setDestinationAddress(dstIp.toOctets());
        ipv6.setHopLimit((byte) 255);
        ipv6.setNextHeader((byte) IdpHeader.IPV6_NEXT_HEADER_IDP);
        ipv6.setPayload(msg);

        ethernet.setPayload(ipv6);
        return ethernet;
    }

    public static Ethernet buildPacket(NetStatDetectionMessage msg) {

        Ethernet ethernet = new Ethernet();
        MacAddress srcMac = MacAddress.ZERO;
        MacAddress dstMac = MacAddress.ZERO;
        ethernet.setDestinationMACAddress(dstMac);
        ethernet.setSourceMACAddress(srcMac);
        ethernet.setEtherType(Ethernet.TYPE_IPV6);

        IPv6 ipv6 = new IPv6();
        ipv6.setSourceAddress(msg.getSrcIp().toOctets());
        ipv6.setDestinationAddress(msg.getDstIp().toOctets());
        ipv6.setHopLimit((byte) 255);
        ipv6.setNextHeader((byte) IdpHeader.IPV6_NEXT_HEADER_IDP);
        ipv6.setPayload(msg);

        ethernet.setPayload(ipv6);
        return ethernet;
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

    public ScmpIdHeader getScmpIdHeader() {
        return scmpIdHeader;
    }

    public NetStatDetectionMessage setSrcIp(Ip6Address srcIp) {
        this.srcIp = srcIp;
        return this;
    }

    public NetStatDetectionMessage setDstIp(Ip6Address dstIp) {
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

    public MultipathCtlPktType getMsgType() {
        if (this.scmpIdHeader == null) {
            return MultipathCtlPktType.UNDEFINED;
        }
        return scmpIdHeader.getMucmpType();
    }

    public NetStatDetectionMessage setMsgType(MultipathCtlPktType msgType) {
        if (this.scmpIdHeader == null) {
            return this;
        }
        this.scmpIdHeader.setMucmpType(msgType);
        return this;
    }

    public Ip6Address getExtAddress() {
        if (idpHeader == null) {
            return Ip6Address.ZERO;
        }
        return this.idpHeader.getExtAddress();
    }

    public NetStatDetectionMessage setExtAddress(Ip6Address extAddr) {
        if (idpHeader == null) {
            log.warn("current idpHeader is null");
            return this;
        }
        this.idpHeader.setExtAddress(extAddr);
        return this;
    }

    public Set<CustomInfo> getCustomInfos() {
        if (scmpIdHeader == null) {
            log.warn("current scmpIdHeader is null");
            return new HashSet<>();
        }
        return this.scmpIdHeader.getCustomInfos();
    }

    public Optional<CustomInfo> getCustomInfo(CustomInfoType customInfoType) {
        if (Objects.isNull(customInfoType) || scmpIdHeader == null) {
            return Optional.empty();
        }
        return this.scmpIdHeader.getCustomInfo(customInfoType);
    }

    public boolean checkCustomInfo(CustomInfoType customInfoType) {
        if (Objects.isNull(customInfoType) || scmpIdHeader == null) {
            return false;
        }
        return this.scmpIdHeader.checkCustomInfo(customInfoType);
    }

    public boolean checkCustomInfo(CustomInfoType... customInfoType) {
        if (Objects.isNull(customInfoType) || customInfoType.length == 0 || scmpIdHeader == null) {
            return true;
        }
        return this.scmpIdHeader.checkCustomInfo(customInfoType);
    }

    public NetStatDetectionMessage setCustomInfos(Set<CustomInfo> customInfos) {
        if (scmpIdHeader == null) {
            log.warn("current scmpIdHeader is null");
            return this;
        }
        this.scmpIdHeader.setCustomInfos(customInfos);
        return this;
    }

    public NetStatDetectionMessage addCustomInfo(CustomInfo customInfo) {
        if (scmpIdHeader == null) {
            log.warn("current scmpIdHeader is null");
            return this;
        }
        this.scmpIdHeader.addCustomInfo(customInfo);
        return this;
    }

    public NetStatDetectionMessage removeCustomInfo(CustomInfo customInfo) {
        if (scmpIdHeader == null) {
            log.warn("current scmpIdHeader is null");
            return this;
        }
        this.scmpIdHeader.removeCustomInfo(customInfo);
        return this;
    }

    public NetStatDetectionMessage removeCustomInfo(CustomInfoType customInfoType) {
        if (scmpIdHeader == null) {
            log.warn("current scmpIdHeader is null");
            return this;
        }
        this.scmpIdHeader.removeCustomInfo(customInfoType);
        return this;
    }

    public NetStatDetectionMessage clearCustomInfo(CustomInfoType... excludeType) {
        if (scmpIdHeader == null) {
            log.warn("current scmpIdHeader is null");
            return this;
        }
        if (excludeType == null) {
            this.scmpIdHeader.clearCustomInfo();
        } else {
            this.scmpIdHeader.clearCustomInfo(excludeType);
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

        if (this.scmpIdHeader == null) {
            return idpHeader;
        }
        byte[] scmpWithCustomInfo = this.scmpIdHeader.serialize();
        if (scmpWithCustomInfo == null || scmpWithCustomInfo.length == 0) {
            return idpHeader;
        }

        byte[] result = new byte[idpHeader.length + scmpWithCustomInfo.length];

        System.arraycopy(idpHeader, 0, result, 0, idpHeader.length);
        System.arraycopy(scmpWithCustomInfo, 0, result, idpHeader.length, scmpWithCustomInfo.length);

        return result;
    }

    public static Deserializer<NetStatDetectionMessage> deserializer() {
        return (data, offset, length) -> {
            NetStatDetectionMessage msg = new NetStatDetectionMessage();

            try {
                checkInput(data, offset, length, IdpHeader.FIX_IDP_HEADER_LEN + SeaId.SeaIdLength.TWO_BYTE.getLen() + ScmpIdHeader.SCMPID_HEADER_LEN);
                IdpHeader idp = IdpHeader.deserializer().deserialize(data, offset, length);
                if (Objects.nonNull(idp)) {
                    IPacket scmp = idp.getPayload();
                    if (scmp instanceof ScmpIdHeader) {
                        msg.scmpIdHeader = (ScmpIdHeader) scmp;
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
    public NetStatDetectionMessage clone() {
        NetStatDetectionMessage clone = new NetStatDetectionMessage();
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
        clone.scmpIdHeader = this.scmpIdHeader.clone();
        return clone;
    }
}
