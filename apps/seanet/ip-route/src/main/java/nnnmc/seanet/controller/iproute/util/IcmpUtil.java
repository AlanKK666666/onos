package nnnmc.seanet.controller.iproute.util;

import org.onlab.packet.BasePacket;
import org.onlab.packet.ICMP;
import org.onlab.packet.ICMP6;

public class IcmpUtil {

    /**
     * 提取出icmp包中的seqNumber
     *
     * @param iPacket ICMP/ICMP6
     * @return seqNumber
     * @see nnnmc.seanet.common.util.IpNetUtil#extractICMPSequenceNumber(org.onlab.packet.BasePacket)
     */
    @Deprecated
    public static Short extractICMPSequenceNumber(BasePacket iPacket) {
        if (iPacket instanceof ICMP) {
            // 获取 ICMP 包
            ICMP icmpPacket = (ICMP) iPacket;
            // 手动解包获取 Sequence Number
            byte[] icmpData = icmpPacket.serialize();
            return (short) (((icmpData[6] & 0xFF) << 8) | (icmpData[7] & 0xFF));
        } else if (iPacket instanceof ICMP6) {
            // 获取 ICMPv6 包
            ICMP6 icmpv6Packet = (ICMP6) iPacket;
            // 手动解包获取 Sequence Number
            byte[] icmpv6Data = icmpv6Packet.serialize();
            return (short) (((icmpv6Data[6] & 0xFF) << 8) | (icmpv6Data[7] & 0xFF));
        }
        // 如果不是ICMP数据包，返回一个无效值或抛出异常，根据需求而定
        return null;
    }

}
