package nnnmc.seanet.common.util;

import nnnmc.seanet.common.bean.PPPoES;
import org.onlab.packet.BasePacket;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.HostLocation;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2023/11/14 16:06
 * IpNetUtil
 */
public class IpNetUtil {

    public static String getIpv4Netmask(int prefixLength) {
        return CommonUtil.intToHex((0x0FFFFFFFF * 1L) << (32 - prefixLength));
    }

    /**
     * 是否属于某个接口中的子网
     *
     * @param interfaceList interfaceList
     * @param ipAddress     ipAddress
     * @return true:属于/false:不属于
     */
    public static boolean subnetContains(Collection<Interface> interfaceList, IpAddress ipAddress) {
        return interfaceList.stream().
                anyMatch(intf -> intf.ipAddressesList().stream()
                        .anyMatch(ipAddr -> ipAddr.subnetAddress().contains(ipAddress))
                );
    }

    public static String getIpv6Netmask(int prefixLength) {
        StringBuffer sb = new StringBuffer();

        if (prefixLength <= 32) {
            sb.append(CommonUtil.intToHex((0x0FFFFFFFF * 1L) << (32 - prefixLength)));
            sb.append("00000000");
            sb.append("00000000");
            sb.append("00000000");
        } else if (prefixLength <= 64) {
            sb.append("ffffffff");
            sb.append(CommonUtil.intToHex((0x0FFFFFFFF * 1L) << (64 - prefixLength)));
            sb.append("00000000");
            sb.append("00000000");
        } else if (prefixLength <= 96) {
            sb.append("ffffffff");
            sb.append("ffffffff");
            sb.append(CommonUtil.intToHex((0x0FFFFFFFF * 1L) << (96 - prefixLength)));
            sb.append("00000000");
        } else {
            sb.append("ffffffff");
            sb.append("ffffffff");
            sb.append("ffffffff");
            sb.append(CommonUtil.intToHex((0x0FFFFFFFF * 1L) << (128 - prefixLength)));
        }
        return sb.toString();
    }

    /**
     * 获取与deviceId直连的host
     *
     * @param hosts    hosts
     * @param deviceId deviceId
     * @return the first connected host
     */
    public static Host directConnectedHost(Set<Host> hosts, DeviceId deviceId) {
        return hosts.stream()
                .filter(host -> host.locations().stream()
                        .anyMatch(loc -> loc.deviceId().equals(deviceId)))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断是否为icmp的包<br>
     * icmpV4/icmpV6
     *
     * @param eth eth
     * @return true/false
     */
    public static boolean isIcmpPacket(Ethernet eth) {
        if (eth.getEtherType() == Ethernet.TYPE_IPV4) {
            IPv4 ipv4Packet = (IPv4) eth.getPayload();
            return ipv4Packet.getProtocol() == IPv4.PROTOCOL_ICMP;
        } else if (eth.getEtherType() == Ethernet.TYPE_IPV6) {
            IPv6 ipv6Packet = (IPv6) eth.getPayload();
            return ipv6Packet.getNextHeader() == IPv6.PROTOCOL_ICMP6;
        }
        return false;
    }


    /**
     * 判断是否为ppoe的包<br>
     *
     * @param eth eth
     * @return true/false
     */
    public static boolean isPppoePacket(Ethernet eth) {
        return eth.getEtherType() == PPPoES.ETH_TYPE_PPPOES;
    }

    /**
     * 根据设备和ip地址获取出直连的接口<br>
     * 某个设备的接口
     *
     * @param interfaces interface列表
     * @param deviceId   设备ID
     * @param ipAddress  ip地址
     * @return Interface
     */
    public static Interface directConnectedInterface(Set<Interface> interfaces, DeviceId deviceId, IpAddress ipAddress) {
        return interfaces.stream()
                .filter(item -> (
                                item.connectPoint().deviceId().equals(deviceId) &&
                                        item.ipAddressesList().stream().anyMatch(ia -> (ia.subnetAddress().contains(ipAddress)))
                        )
                ).findFirst().orElse(null);
    }

    /**
     * 获取到第一个ipv6地址
     *
     * @param intf intf
     * @return IpAddress
     */
    public static IpAddress getFirstIpv6Addr(Interface intf) {
        List<InterfaceIpAddress> ipAddresses = intf.ipAddressesList();
        for (InterfaceIpAddress ipItem : ipAddresses) {
            if (ipItem.ipAddress().isIp6()) {
                return ipItem.ipAddress();
            }
        }
        return null;
    }

    /**
     * 生成组播ip地址
     *
     * @param addressArray ipAddr
     * @return FF02::1:FF开头的ip地址
     */
    public static byte[] getMulticastIp(byte[] addressArray) {
        byte[] address = new byte[16];
        address[0] = (byte) 0xFF;
        address[1] = 0x02;
        address[2] = 0x00;
        address[3] = 0x00;
        address[4] = 0x00;
        address[5] = 0x00;
        address[6] = 0x00;
        address[7] = 0x00;
        address[8] = 0x00;
        address[9] = 0x00;
        address[10] = 0x00;
        address[11] = 0x01;
        address[12] = (byte) 0xFF;
        address[13] = addressArray[addressArray.length - 3];
        address[14] = addressArray[addressArray.length - 2];
        address[15] = addressArray[addressArray.length - 1];

        return address;
    }

    /**
     * 提取出icmp包中的seqNumber
     *
     * @param iPacket ICMP/ICMP6
     * @return seqNumber
     */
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

    /**
     * 从host中获取出与设备直连deviceId的口
     *
     * @param host     host
     * @param deviceId deviceId
     * @return
     */
    public static HostLocation directConnectedLocation(Host host, DeviceId deviceId) {
        return host.locations()
                .stream()
                .filter(loc -> loc.deviceId().equals(deviceId))
                .findFirst()
                .orElse(null);
    }
}
