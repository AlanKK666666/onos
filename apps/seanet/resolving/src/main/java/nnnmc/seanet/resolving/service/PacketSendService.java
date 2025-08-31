package nnnmc.seanet.resolving.service;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.resolving.util.AppConfig;
import nnnmc.seanet.resolving.util.DeviceUtil;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.UDP;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.pof.InstructionTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;

/**
 * 数据包发送服务
 */
public class PacketSendService {

    /**
     * 日志
     */
    private final Logger log  = LoggerFactory.getLogger(getClass());

    /**
     * 数据包处理接口
     */
    private final PacketService packetService;

    /**
     * 构造方法
     *
     * @param packetService     数据包处理接口
     */
    public PacketSendService(PacketService packetService) {
        this.packetService = packetService;
    }

    /**
     * 发送UDP包packet_out
     *
     * @param deviceId      发包的设备
     * @param interf        发包的源接口
     * @param dataPacket    发送的包内容
     */
    public void doUdpPacketOut(DeviceId deviceId, Interface interf, IPacket dataPacket) {
        IpAddress ipAddress = DeviceUtil.getIpv6Addr(interf);
        UDP udp = new UDP();
        udp.setSourcePort(AppConfig.resolvingClientPort);
        udp.setDestinationPort(AppConfig.resolvingServerPort);
        udp.resetChecksum();
        udp.setPayload(dataPacket);
        IPv6 ipv6 = new IPv6();
        //源地址，写为此接口的地址，即数据包发送给解析服务器后，解析服务器回包的接收地址
        ipv6.setSourceAddress(ipAddress.getIp6Address().toOctets());
        //目的地址，写为解析服务的ip地址
        ipv6.setDestinationAddress(Ip6Address.valueOf(AppConfig.resolvingServerIp).toOctets());
        ipv6.setHopLimit((byte) 255);
        ipv6.setNextHeader(IPv6.PROTOCOL_UDP);
        //设置包内容
        ipv6.setPayload(udp);
        log.debug("debug--------->des:{} udp:{} payload:{} ip:{} paket:{}", Ip6Address.valueOf(ipv6.getDestinationAddress()), udp, udp.getPayload().toString(), ipAddress, dataPacket.serialize());
        Ethernet eth = new Ethernet();
        MacAddress srcMac = MacAddress.ZERO;
        MacAddress dstMac = MacAddress.ZERO;
        eth.setDestinationMACAddress(dstMac);
        eth.setSourceMACAddress(srcMac);
        eth.setEtherType(Ethernet.TYPE_IPV6);
        //设置以太网包内容
        eth.setPayload(ipv6);
        //封包,使用流水线的方式发送
        if (CheckDevice.checkP4(deviceId)) {
            packetService.emit(new DefaultOutboundPacket(deviceId,
                    DefaultTrafficTreatment.builder().setOutputByIngress().build(),
                    ByteBuffer.wrap(eth.serialize())));
        } else if (CheckDevice.checkPof(deviceId)) {
            TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
            InstructionTreatment treatment = new InstructionTreatment();
            treatment.addInstruction(new OFInstructionGotoTable(0));
            builder.extension(treatment, deviceId);
            //重走pipeline，不能再指定出端口，否则会指令冲突，因为已经加了gototable的指令
            //builder.setOutput(interf.connectPoint().port());
            packetService.emit(new DefaultOutboundPacket(deviceId,
                    builder.build(), ByteBuffer.wrap(eth.serialize())));
        }
    }
}
