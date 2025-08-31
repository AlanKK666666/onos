package nnnmc.seanet.controller.idprouting.impl;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;

import org.onlab.packet.Data;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.MacAddress;
import org.onlab.packet.UDP;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.PacketService;

//1)收到pktin的包判断tableid是否为ID解析表(table35),如果是,则进一步解包判断是否为seadp包(0x92),如果是则封装ipv6的udp报文去全局解析查询,
//pktgoto形式goto至table0,offset设为0,重走pipeline,由于P4没有offset所以用其相应的接口即可
//udp报文源ip为收到该pktin报文的端口所在的设备上的任一个intf的ipv6地址,源端口和目的端口以及解析的ipv6地址都是通过应用上setting配置获得;
//
//封装的查询解析的ipv6的udp报文时,一定要计算checksum;

public class IdpPktinMsgProcess implements PacketProcessor {

    private final Logger log = LoggerFactory.getLogger(getClass());
    private static AtomicInteger reqIdGen = new AtomicInteger(0);

    private static final int GLOBAL_REVOLVE_REQ_PACKET_LEN = 9 + Global.EID_LEN + Global.CID_LEN + 4; // byte
    private static final int DST_SEAID_INDEX_IN_REQ_PACKET = 9;

    private final SeadpPacketInfoCache seadpPacketInfoCache;
    private final InterfaceService interfaceService;
    private final PacketService packetService;
    private final String resolver_ipv6_addr;
    private final int resolver_udp_dst_port;
    private final int local_udp_dst_port;

    public IdpPktinMsgProcess(SeadpPacketInfoCache seadpPacketInfoCache, InterfaceService interfaceService,
            PacketService packetService, String resolver_ipv6_addr, int resolver_udp_dst_port, int local_udp_dst_port) {
        this.seadpPacketInfoCache = seadpPacketInfoCache;
        this.interfaceService = interfaceService;
        this.packetService = packetService;
        this.resolver_ipv6_addr = resolver_ipv6_addr;
        this.resolver_udp_dst_port = resolver_udp_dst_port;
        this.local_udp_dst_port = local_udp_dst_port;
    }

    @Override
    public void process(PacketContext context) {
        if (context.isHandled()) {
            return;
        }

        InboundPacket pkt = context.inPacket();
        Ethernet ether = pkt.parsed();
        ConnectPoint ingressPort = pkt.receivedFrom();
        DeviceId ingressDeviceId = ingressPort.deviceId();

        if (ether == null) {
            return;
        }

        IPacket ip = ether.getPayload();
        if (ether.getEtherType() == Ethernet.TYPE_IPV4) {
            // IPv4 ipv4Packet = (IPv4) ip;
            return;
        } else if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
            IPv6 ipv6Packet = (IPv6) ip;

            if (ipv6Packet.getNextHeader() == Global.PROTOCOL_SEADP) {

                // TODO 解idp报文获取带查询的seaid.不支持变长,暂时seaid默认20byte
                IPacket seadp = ipv6Packet.getPayload();
                byte[] seadpPacket = seadp.serialize();
                // byte dstSeaidLen = seadpPacket[3];
                // int seaidLen = getHeight4(dstSeaidLen);
                // log.info("IdpPktinMsgProcess : get dst seaidLen = +++++++++" + seaidLen +
                // "\n");

                byte[] dstSeaid = new byte[Global.EID_LEN];
                System.arraycopy(seadpPacket, 12, dstSeaid, 0, Global.EID_LEN);

                String dstSeaidStr = new String(dstSeaid);
                log.info("IdpPktinMsgProcess : get dst seaid = " + dstSeaidStr + "\n");

                // 构造全局解析查询数据包作为udp的payload
                byte[] data = new byte[GLOBAL_REVOLVE_REQ_PACKET_LEN];
                data[0] = Global.RESOLVE_REQ;
                System.arraycopy(dstSeaid, 0, data, DST_SEAID_INDEX_IN_REQ_PACKET, Global.EID_LEN);
                int requestId = reqIdGen.getAndIncrement();
                System.arraycopy(int2Bytes(requestId), 0, data, 5, 4);

                Interface intf = interfaceService.getInterfacesByDeviceId(ingressDeviceId).stream().findFirst()
                        .orElse(null);
                InterfaceIpAddress intfIpAddr = intf.ipAddressesList().stream().findFirst().orElse(null);
                Ip6Address srcIp6Addr = intfIpAddr.ipAddress().getIp6Address();

                pktoutUdpResolveEidMsg(ingressDeviceId, srcIp6Addr, data); // 重走pipeline

                // seadp pkt信息记录
                SeadpPacketInfo seadpPacketInfo = new SeadpPacketInfo();
                seadpPacketInfo.setDeviceId(ingressDeviceId);
                seadpPacketInfo.setEid(dstSeaid);
                seadpPacketInfo.setIsUsed(SeadpPacketInfo.IS_USED);
                seadpPacketInfo.setPkt(pkt);
                seadpPacketInfo.setRequestId(requestId);
                seadpPacketInfoCache.add(seadpPacketInfo);
            }

        } else {
            // drop none ip
            context.block();
            return;
        }
    }

    // public static int getHeight4(byte data) {// 获取高四位
    // int height;
    // height = ((data & 0xf0) >> 4);
    // return height;
    // }

    private void pktoutUdpResolveEidMsg(DeviceId deviceId, Ip6Address srcIp6Addr, byte[] payload) {

        Ethernet ether = new Ethernet();
        IPv6 ipv6Packet = new IPv6();
        UDP udpPacket = new UDP();

        // ether header
        MacAddress srcMac = MacAddress.ZERO;
        MacAddress dstMac = MacAddress.ZERO;
        ether.setDestinationMACAddress(dstMac);
        ether.setSourceMACAddress(srcMac);
        ether.setEtherType(Ethernet.TYPE_IPV6);
        ether.setVlanID(Ethernet.VLAN_UNTAGGED);

        // ip header
        ipv6Packet.setNextHeader(IPv6.PROTOCOL_UDP);
        ipv6Packet.setHopLimit((byte) 255);
        ipv6Packet.setSourceAddress(srcIp6Addr.toOctets());
        ipv6Packet.setDestinationAddress(Ip6Address.valueOf(resolver_ipv6_addr).toOctets());

        // udp header
        udpPacket.setDestinationPort(resolver_udp_dst_port);
        udpPacket.setSourcePort(local_udp_dst_port);
        udpPacket.setPayload(new Data(payload));
        udpPacket.resetChecksum();

        ipv6Packet.setPayload(udpPacket);
        ether.setPayload(ipv6Packet);

        // 重走pipeline,通过fib时贴srcmac,dstmac和vlan
        packetService.emit(new DefaultOutboundPacket(deviceId,
                (DefaultTrafficTreatment.builder()).setOutputByIngress().build(),
                ByteBuffer.wrap(ether.serialize())));

        log.info("++++++++++++++++ emit pkgoto table0: deviceId is {} +++++++++++++", deviceId.toString());
    }

    // int转byte
    public static byte[] int2Bytes(int i) {
        byte[] result = new byte[4];
        result[0] = (byte) ((i >> 24) & 0xFF);
        result[1] = (byte) ((i >> 16) & 0xFF);
        result[2] = (byte) ((i >> 8) & 0xFF);
        result[3] = (byte) (i & 0xFF);
        return result;
    }

}
