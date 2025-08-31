package nnnmc.seanet.controller.idprouting.impl;

import java.nio.ByteBuffer;

import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onlab.packet.UDP;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.criteria.PiCriterion;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiActionParamId;
import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.net.pi.model.PiTableId;

// 4)收到pktin的包判断tableid是否为UDP表(table11),如果是,则下发ID解析表(table35)的表项,
// 获取seaid对应的na地址放入flowmetadata中,
// 指令块为依据flowmetadata写入packetmetadata中ext-na位置;判断direct-fib，为1跳转goto OFIB Step1表,
// 否则goto至FIB表,匹配域为目的seaid;

// 5)下发表项后随即将1)中收到的seadp报文重走pipeline;

public class UdpPktinMsgProcess implements PacketProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final SeadpPacketInfoCache seadpPacketInfoCache;
    private final PacketService packetService;
    private final FlowRuleService flowRuleService;
    private final String resolver_ipv6_addr;
    private final int local_udp_dst_port;
    private final ApplicationId appId;

    public UdpPktinMsgProcess(SeadpPacketInfoCache seadpPacketInfoCache, PacketService packetService,
            FlowRuleService flowRuleService, String resolver_ipv6_addr, int local_udp_dst_port, ApplicationId appId) {
        this.seadpPacketInfoCache = seadpPacketInfoCache;
        this.packetService = packetService;
        this.flowRuleService = flowRuleService;
        this.resolver_ipv6_addr = resolver_ipv6_addr;
        this.local_udp_dst_port = local_udp_dst_port;
        this.appId = appId;
    }

    private static final int NA_INDEX_IN_RES_PACKET = 15;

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
        IpAddress srcIpAddress = null;

        if (ether.getEtherType() == Ethernet.TYPE_IPV4) {
            // nothing to do
            return;
        } else if (ether.getEtherType() == Ethernet.TYPE_IPV6) {
            IPv6 ipv6Packet = (IPv6) ip;
            srcIpAddress = Ip6Address.valueOf(ipv6Packet.getSourceAddress());

            if ((!resolver_ipv6_addr.isEmpty()) && (IpAddress.valueOf(resolver_ipv6_addr).equals(srcIpAddress))) {
                if (ipv6Packet.getNextHeader() == IPv6.PROTOCOL_UDP) {
                    UDP udpPacket = (UDP) ipv6Packet.getPayload();
                    int udpDstPort = udpPacket.getDestinationPort();

                    if ((udpDstPort == local_udp_dst_port)) {
                        // 获取seaid对应的na地址;!!!!默认为1组eid+cid+na，不支持多个!!!!
                        IPacket resolveResPacket = udpPacket.getPayload();
                        byte[] resolveRes = resolveResPacket.serialize();

                        byte type = resolveRes[0];
                        byte status = resolveRes[1];
                        log.info("{} recv resolver response: type is {}, status is {} ", ingressDeviceId.toString(),
                                type, status);

                        if ((type == Global.RESOLVE_RES) && (status == Global.RESPONSE_SUCCESS)) {
                            byte[] na = new byte[Global.NA_LEN];
                            System.arraycopy(resolveRes, NA_INDEX_IN_RES_PACKET + Global.EID_LEN + Global.CID_LEN, na,
                                    0, Global.NA_LEN);

                            byte[] requestIdByte = new byte[4];
                            System.arraycopy(resolveRes, 5, requestIdByte, 0, 4);
                            int requestId = byteArray2Int(requestIdByte);
                            SeadpPacketInfo seadpPacketInfo = new SeadpPacketInfo();
                            seadpPacketInfo = seadpPacketInfoCache.getSeadpPacketInfoByRequestId(ingressDeviceId,
                                    requestId);

                            if (seadpPacketInfo.getIsUsed() == SeadpPacketInfo.IS_USED) {

                                // 根据seaid和na的对应关系下发ID流表表项
                                FlowRule flowRule = buildP4IDFlowEntry(ingressDeviceId, na, seadpPacketInfo.getEid());
                                flowRuleService.applyFlowRules(flowRule);

                                // 将pktin上来的seadp报文封装pktout,重走pipeline
                                packetService.emit(new DefaultOutboundPacket(ingressDeviceId,
                                        (DefaultTrafficTreatment.builder()).setOutputByIngress().build(),
                                        ByteBuffer.wrap(seadpPacketInfo.getPkt().parsed().serialize())));

                                seadpPacketInfoCache.remove(seadpPacketInfo);
                            }
                        }
                    }
                }
            }

        } else {
            // drop none ip
            context.block();
            return;
        }
    }

    /**
     * byte数组转short
     * 
     * @param data
     * @return
     */
    public static short byte2short(byte[] b) {
        short l = 0;
        for (int i = 0; i < 2; i++) {
            l <<= 8;
            l |= (b[i] & 0xff);
        }
        return l;
    }

    /**
     * byte[]转int
     * 
     * @param bytes
     * @return
     */
    public static int byteArray2Int(byte[] bytes) {
        int value = 0;
        // 由高位到低位
        for (int i = 0; i < 4; i++) {
            int shift = (4 - 1 - i) * 8;
            value += (bytes[i] & 0x000000FF) << shift;// 往高位游
        }
        return value;
    }

    private static final PiTableId P4_ID_TABLE = PiTableId.of("SwitchIngress.next.dst_seaid");
    private static final PiActionId P4_SEAID_NA = PiActionId.of("SwitchIngress.next.hit_dst_seaid");

    private FlowRule buildP4IDFlowEntry(DeviceId deviceId, byte[] na, byte[] eid) {
        // 获取seaid对应的na地址放入flowmetadata中,
        // 指令块为依据flowmetadata写入packetmetadata中ext-na位置;
        // 判断direct-fib,为1跳转goto OFIB Step1表,
        // 否则goto至FIB表,匹配域为目的seaid;
        // 以上对于P4设备来说指令块在底层封装好，只需要传参即可

        log.info("buildP4IDFlowEntry start {} !!!", deviceId);

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder();
        piCriterionBuilder.matchExact(PiMatchFieldId.of("idp.dst_eid"), eid);
        PiAction.Builder piTableActionBuilder = PiAction.builder();
        piTableActionBuilder.withId(P4_SEAID_NA)
                .withParameter(new PiActionParam(PiActionParamId.of("ipv6_addr"), na));

        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceId)
                .forTable(P4_ID_TABLE)
                .fromApp(appId)
                .withPriority(1000)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
                .makePermanent()
                .build();

        log.info("{} buildP4IDFlowEntry flowRule {} end", deviceId, flowRule);
        return flowRule;
    }

}
