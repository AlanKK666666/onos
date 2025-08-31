package nnnmc.seanet.controller.multipath.util;

import nnnmc.seanet.common.bean.PPPoES;
import nnnmc.seanet.common.util.IpNetUtil;
import nnnmc.seanet.controller.multipath.Packet.IdpHeader;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
import org.onosproject.net.packet.InboundPacket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * @author fany
 * @since 2024/06/17
 **/
public class MsgUtil {
    private static final Logger log = LoggerFactory.getLogger(MsgUtil.class);

    public static boolean isIdp(IPv6 ipv6) {
        boolean isIdp = ipv6.getNextHeader() == (byte) MultipathConsts.IPV6_NEXT_HEADER_IDP;
        if (!isIdp) {
            log.debug("ipv6 next header:{} is not {}", ipv6.getNextHeader(), MultipathConsts.IPV6_NEXT_HEADER_IDP);
            return false;
        }
        IPacket ipPayload = ipv6.getPayload();
        if (Objects.isNull(ipPayload)) {
            log.debug("ipPayload is null");
            return false;
        }
        byte[] data = ipPayload.serialize();
        if (Objects.isNull(data)) {
            log.debug("ip payload serialize fail");
            return false;
        }
        return data[0] == MultipathConsts.NLT_IDPV6;
    }
    public static boolean isMlp(IPv6 iPv6) {
        byte[] data = iPv6.getPayload().serialize();
        IdpHeader idp = null;
        try {
            idp = IdpHeader.deserializer().deserialize(data,0,data.length);
        } catch (DeserializationException e) {
            log.error("deserialize idp error. {}", e.getMessage());
        }
        return idp.getIraType() == MultipathConsts.MLP_IRA_TYPE;
    }
    public static boolean isScmpId(IPv6 ipv6) {
        if (!isIdp(ipv6)) {
            log.debug("ipv6 next header:{} is not {}", ipv6.getNextHeader(), IdpHeader.IPV6_NEXT_HEADER_IDP);
            return false;
        }
        IPacket ipPayload = ipv6.getPayload();
        if (Objects.isNull(ipPayload)) {
            log.debug("ipPayload is null");
            return false;
        }
        byte[] data = ipPayload.serialize();
        if (Objects.isNull(data) || data.length < IdpHeader.MIN_IDP_HEADER_LEN) {
            log.debug("data length:{} is too short", data == null ? 0 : data.length);
            return false;
        }
        byte idpV6Header = data[0];
        if (!isIdpV6(idpV6Header)) {
            log.debug(":{} is not idpV6 header", idpV6Header);
            return false;
        }
        return isScmpId(data[1]);
    }
    public static boolean isScmpId(InboundPacket pkt){
        Ethernet ether = pkt.parsed();
        if (Objects.isNull(ether)) {
            log.error("ether payload invalid");
            return false;
        }

        short etherType = ether.getEtherType();
        if (etherType != Ethernet.TYPE_IPV6 && etherType != PPPoES.ETH_TYPE_PPPOES) {
            log.error("ether type invalid: {}", etherType);
            return false;
        }

        IPacket ip = getEthPayload(ether);
        if (Objects.isNull(ip) || !(ip instanceof IPv6) || Objects.isNull(ip.getPayload())) {
            log.warn("ip payload invalid");
            return false;
        }
        IPv6 ipv6 = (IPv6) ip;
        return isScmpId(ipv6);
    }
    public static boolean isIdpV6(byte idpType) {
        return idpType == IdpHeader.NLT_IDPV6;
    }

    public static boolean isScmpId(byte pType) {
        return pType == IdpHeader.TLT_SCMP_ID;
    }

    public static IPacket getEthPayload(Ethernet ether) {
        IPacket payload = ether.getPayload();
        if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
            return payload;
        }
        PPPoES pppoes = null;
        if (IpNetUtil.isPppoePacket(ether)) {
            byte[] pppoesData = payload.serialize();
            if (Objects.isNull(pppoesData) || pppoesData.length == 0) {
                log.warn("payload data is empty, ethType:{}", ether.getEtherType());
                return payload;
            }
            try {
                pppoes = PPPoES.deserializer().deserialize(pppoesData, 0, pppoesData.length);
            } catch (DeserializationException e) {
                log.error("deserialize pppoes error. {}", e.getMessage());
            }
        }
        if (Objects.isNull(pppoes) || Objects.isNull(pppoes.getPayload())) {
            return payload;
        }
        return pppoes.getPayload();
    }
}
