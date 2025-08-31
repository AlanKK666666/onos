package nnnmc.seanet.overlay.linkmonitor;

import nnnmc.seanet.overlay.OverlayUtil;
import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.entity.OverlayLink;
import nnnmc.seanet.overlay.flowrulesender.OverlayRuleSender;
import nnnmc.seanet.common.util.DeviceUtil;


import org.onlab.packet.*;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.packet.*;
import org.onosproject.pof.InstructionTreatment;
import org.onosproject.floodlightpof.protocol.instruction.*;


import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Optional;


/**
 * 发送链路探测消息
 *
 *
 * @author xiewei
 * @date 2023/11/25
 * @since SeaCentralCtl 1.4.0
 **/
public class Prober implements PacketProcessor {
    private static final Logger log = LoggerFactory.getLogger(Prober.class);

    protected  PacketService packetService;
    protected  InterfaceService interfaceService;
    protected  DeviceService deviceService;
    public static final int IPV6_HOST_TABLE_ID = 53;
    public static final short IDENTIFIER = 0x0100;

    private static final MacAddress zero_mac = MacAddress.valueOf("00:00:00:00:00:00");


    public Prober(PacketService packetService, InterfaceService interfaceService, DeviceService deviceService){
        this.packetService = packetService;
        this.interfaceService = interfaceService;
        this.deviceService = deviceService;
    }

    /**
     * 发送icmpv6探测包，identifier字段使用0x0100
     *
     * @param link
     */
    public void sendProb(OverlayLink link){
        Ethernet pkt = null;
        Ip6Address srcIpAddress = OverlayUtil.getInstance().getIpByOverlayIp(link.getDeviceNa1());
        Ip6Address targetIpAddress = OverlayUtil.getInstance().getIpByOverlayIp(link.getDeviceNA2());
        if(srcIpAddress == null || targetIpAddress == null){
            return;
        }
        if (targetIpAddress.isIp6()) {
            ICMP6 icmpv6Request = new ICMP6();
            icmpv6Request.setIcmpType(ICMP6.ECHO_REQUEST);
            icmpv6Request.setIcmpCode((byte) 0);
            byte[] icmpPayload = new byte[56];
            ByteBuffer bb = ByteBuffer.wrap(icmpPayload);
            bb.putShort(IDENTIFIER);
            icmpv6Request.setPayload(new Data(icmpPayload));
            IPv6 ipv6Request = new IPv6();
            ipv6Request.setDestinationAddress(targetIpAddress.toOctets());
            ipv6Request.setSourceAddress(srcIpAddress.toOctets());
            ipv6Request.setHopLimit((byte) 128);
            ipv6Request.setNextHeader(IPv6.PROTOCOL_ICMP6);
            ipv6Request.setPayload(icmpv6Request);

            pkt = new Ethernet();
            pkt.setEtherType(Ethernet.TYPE_IPV6);
            pkt.setDestinationMACAddress(zero_mac);
            pkt.setSourceMACAddress(zero_mac);
            pkt.setPayload(ipv6Request);

        }else{
            log.error("wrong na formate! na:{}",targetIpAddress);
            return;
        }
        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();

        InstructionTreatment treatment = new InstructionTreatment();
        treatment.addInstruction(new OFInstructionGotoTable(IPV6_HOST_TABLE_ID));
        builder.extension(treatment, link.getDeviceId1());

        packetService.emit(new DefaultOutboundPacket(link.getDeviceId1(), builder.build(), ByteBuffer.wrap(pkt.serialize())));
    }
    /**
     * 获取OverlayIp实际指向的ip，若获取到多个则取第一个
     * 若非Ipv6Id也非ipv6，或无法找到ipv6Id对应的地址则返回null
     * @param overlayIp overlayIp
     * @return Ip6Address/null
     */
    public Ip6Address getIpByOverlayIp(OverlayIp overlayIp){
        DeviceId deviceId = OverlayIp.getDeviceIdFromIpv6Id(overlayIp);
        if(deviceId == null){
            log.info("{} not a Ipv6Id", overlayIp);
            return overlayIp.toIpv6();
        }
        Optional<Interface> intfaceOp = interfaceService.getInterfacesByDeviceId(deviceId).stream().findFirst();
        if(intfaceOp.isEmpty()){
            log.info("{} corresponding interface not found", overlayIp);
            return null;
        }
        InterfaceIpAddress interfaceIp = intfaceOp.get().ipAddressesList().stream().filter(intfIp -> intfIp.ipAddress().isIp6()).findFirst().orElse(null);
        if(interfaceIp == null){
            log.info("{} corresponding interface has no wanted Ip", overlayIp);
            return null;
        }
        log.info("overlayIp {} mapped to ip {}", overlayIp.toString(),interfaceIp.ipAddress().getIp6Address().toString());
        return interfaceIp.ipAddress().getIp6Address();
    }
    /**
     * 过滤出需要处理的packetin的icmpv6包，并处理
     * @param context pktin的包信息
     */
    @Override
    public void process(PacketContext context) {
        InboundPacket pkt = context.inPacket();

        Ethernet ether = pkt.parsed();
        ConnectPoint ingressPort=pkt.receivedFrom();
        short vlanId = ether.getVlanID();
        DeviceId deviceId = ingressPort.deviceId();

        log.debug("pktin ingressPort = +++++++++"+ingressPort+"----ether ethType= "+ether.getEtherType()+"----ether sourceMAC= "
                +ether.getSourceMAC().toString()+"----ether destinationMAC= "+ether.getDestinationMAC().toString()+"----"+ether.toString());

        IPacket ip=ether.getPayload();
        Ip6Address srcIpAddress = null;
        Ip6Address dstIpAddress = null;
        OverlayIp srcIp = null;
        OverlayIp dstIp = null;
        IPv6 ipv6Packet = null;

        if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
            ipv6Packet = (IPv6) ip;
            srcIpAddress = Ip6Address.valueOf(ipv6Packet.getSourceAddress());
            dstIpAddress = Ip6Address.valueOf(ipv6Packet.getDestinationAddress());
            if(DeviceUtil.isLittleNode(deviceService.getDevice(deviceId))){
                dstIp=new OverlayIp(deviceId.toString());
            }else{
                dstIp=new OverlayIp(dstIpAddress.toString());
            }
            Interface srcIntf = interfaceService.getInterfacesByIp(srcIpAddress).stream().findFirst().orElse(null);
            if(srcIntf != null){
                if(DeviceUtil.isLittleNode(deviceService.getDevice(srcIntf.connectPoint().deviceId()))){
                    srcIp = new OverlayIp(srcIntf.connectPoint().deviceId().toString());
                }else{
                    srcIp = new OverlayIp(srcIpAddress.toString());
                }
            }else{//unknown srcIp
                return;
            }
        }else {
            return;
        }

        //判断是icmp包再执行icmpHandler
        if(ipv6Packet.getNextHeader()==IPv6.PROTOCOL_ICMP6) {
            ICMP6 icmpv6 = (ICMP6) ipv6Packet.getPayload();
            if (icmpv6.getIcmpType() == ICMP6.ECHO_REPLY){
                ByteBuffer payload = ByteBuffer.wrap(((Data)icmpv6.getPayload()).getData());
                short identifier = payload.getShort();
                if(identifier == IDENTIFIER){
                    log.info("link timestamp updated, identifier {}", identifier);
                    LinkMonitor.overlayMongoService.updateOverlayLinkTimeStamp(deviceId,dstIp,srcIp,System.currentTimeMillis());
                }
            }
        }
    }
}

