package nnnmc.seanet.highrel.processor;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.controller.util.GetHexStr;
import nnnmc.seanet.highrel.bean.AppConfig;
import nnnmc.seanet.highrel.util.AppContextUtil;
import nnnmc.seanet.highrel.util.ByteUtil;
import org.onlab.packet.Ethernet;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Optional;

import static nnnmc.seanet.highrel.util.HighRelCommon.*;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.net.flow.instructions.ExtensionTreatment;

/**
 * @author fany
 * @since 2023/11/21
 *
 * 处理高可靠应用的包
 */
public class HighRelProcessor implements PacketProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final FlowRuleService flowRuleService;
    public HighRelProcessor(FlowRuleService flowRuleService) {
        this.flowRuleService = flowRuleService;
    }

    /**
     * 存储包里的dstIP和Rsip
     */
    public static class PacketInfo {
        private byte[] dstIP;
        private byte[] packetRsip;
        private boolean rflag;

        public PacketInfo(byte[] dstIP, byte[] packetRsip, boolean rflag) {
            this.dstIP = dstIP;
            this.packetRsip = packetRsip;
            this.rflag = rflag;
        }

        public byte[] getDstIP() {
            return dstIP;
        }

        public byte[] getPacketRsip() {
            return packetRsip;
        }

        public boolean isRflag() {
            return rflag;
        }
    }

    @Override
    public void process(PacketContext context) {
        if (context.isHandled()) {
            // 已经被处理过，就不再进行处理了
            log.info("Packet is Handled");
            return;
        }
        InboundPacket pkt = context.inPacket();
        processPkt(pkt);
    }

    private void processPkt(InboundPacket pkt) {
         try {
            Optional<TableId> tableIdOptional = pkt.table();
            if (tableIdOptional.isPresent()) {
                TableId tableId = tableIdOptional.get();
                if (tableId instanceof IndexTableId) {
                    IndexTableId indextableId = (IndexTableId) tableId;
                    int tid = indextableId.id().intValue();
                    if (tid != HRL_RECEIVE_TABLE_ID && tid != HRL_SEND_TABLE_ID) {
                        log.debug("packetIn process: packet from table={}, no need to handle.", tid);
                        return;
                    }

                    // 仅仅从收端表或发端表pktin的包，才去获取Rsip和DstIp
                    PacketInfo packetInfo = getRsipAndDstIp(pkt, tid);
                    if(packetInfo.isRflag()) {
                        ConnectPoint ingressPort = pkt.receivedFrom();
                        DeviceId deviceId = ingressPort.deviceId();
                        applyHighRelFlowRule(deviceId, tid, packetInfo);
                    }
                }
            }

        } catch (Exception e) {
            log.error("[processPkt][err] e:", e);
        }
    }

    private void applyHighRelFlowRule(DeviceId deviceId, int tableId, PacketInfo packetInfo) {
        OFMatchXSelector selector = new OFMatchXSelector();
        int flowMetaDataLenTmp;

        long hrlIns;
        if(tableId == HRL_SEND_TABLE_ID) {
            hrlIns = CommonConstants.HIGH_REL_ENG_INSBLOCK;
            flowMetaDataLenTmp = HRL_SEND_FLOW_META_DATA_LEN;

            selector.addOFMatchX("RSIP", FieldId.PACKET_METADATA, HRL_PACKET_METADATA_LOCAL_IP, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(packetInfo.getPacketRsip()), V6_FULL_MASK);
            selector.addOFMatchX("dstIp", FieldId.PACKET_METADATA, HRL_PACKET_METADATA_NEXT_IP, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(packetInfo.getDstIP()), V6_FULL_MASK);
        } else if (tableId == HRL_RECEIVE_TABLE_ID) {
            hrlIns = CommonConstants.HIGH_REL_ING_INSBLOCK;
            flowMetaDataLenTmp = HRL_RECEIVE_FLOW_META_DATA_LEN;

            selector.addOFMatchX("RSIP", FieldId.PACKET_METADATA, HRL_PACKET_METADATA_LOCAL_IP, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(packetInfo.getPacketRsip()), V6_FULL_MASK);
            selector.addOFMatchX("dstIp", FieldId.PACKET, HRL_DST_IP_OFFSET, HRL_IPV6_BIT_LEN, GetHexStr.bytesToHex(packetInfo.getDstIP()), V6_FULL_MASK);
        } else {
            log.error("table id is not send_table and also not receive_table, that is = {}", tableId);
            return;
        }

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector, deviceId);

        // construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(hrlIns);
        flowModTreatment.setFlowmetadaLen(flowMetaDataLenTmp);
        byte[] flowMetaDataTmp = new byte[flowMetaDataLenTmp];
        flowModTreatment.putBytes2FlowMetadata(0, flowMetaDataTmp);
        enableBytesCount(flowModTreatment);
        trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

        int idleTime = AppConfig.getHighRelIdleTime();

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .withIdleTimeout(idleTime)
                .withPriority(3000)
                .build();

         FlowEntry flowEntryByCookie = flowRuleService.getFlowEntryByCookie(deviceId, tableId, flowRule.id().value());
         if (flowEntryByCookie == null || flowEntryByCookie.state() != FlowEntry.FlowEntryState.ADDED) {
             flowRuleService.applyFlowRules(flowRule);
             log.debug("flow rule apply, deviceId = {}, tableId = {}, cookies = {}", deviceId, tableId, flowRule.id().value());
         }
       //  } else {
       //      log.info("flow rule exist, dont apply");
       // }
    }
    private void enableBytesCount(ExtensionTreatment extensionTreatment) {
        if (extensionTreatment instanceof FlowModTreatment) {
            FlowModTreatment treatment = ((FlowModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.FlowModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.FlowModFlags.SEND_FLOW_REM)
                    .disableFlag(OFModFlags.FlowModFlags.NO_BYT_COUNTS);
            return;
        }
        if (extensionTreatment instanceof TableModTreatment) {
            TableModTreatment treatment = ((TableModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.TableModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.TableModFlags.NO_BYT_COUNTS);
        }
    }
    /**
     * 获取包里面的dstIp和Rsip
     *
     * @param pkt pktIn上来的包
     * @return 是否高可靠包
     */
    private PacketInfo getRsipAndDstIp(InboundPacket pkt, int tid) {
        byte[] dstIPLocal = new byte[HRL_IPV6_LEN];
        byte[] packetRsipLocal = new byte[HRL_IPV6_LEN];

        byte[] etherType = new byte[2];
        byte[] vlanNextType = new byte[2];

        short pppoeHeaderLen = 0;
        short ethHeaderLen = 14;

        ByteBuffer byteBuffer = pkt.unparsed();

        byteBuffer.position(12);
        byteBuffer.get(etherType);

        short etherTypeShort = (short) ((etherType[0] << 8) | (etherType[1] & 0xFF));
        if (etherTypeShort == Ethernet.TYPE_VLAN) {
            ethHeaderLen = 18;

            byteBuffer.position(16);
            byteBuffer.get(vlanNextType);
            short vlanNextTypeShort = (short) ((vlanNextType[0] << 8) | (vlanNextType[1] & 0xFF));
            if(vlanNextTypeShort == PPPOE_TYPE) {
                pppoeHeaderLen = 8;
            }
        } else if (etherTypeShort == PPPOE_TYPE) {
            pppoeHeaderLen = 8;
        }

        // v6
        int isV6 = byteBuffer.get(ethHeaderLen + pppoeHeaderLen) & 0x60;
        if (isV6 != 0x60) {
            log.error("highRel receive the pkt is not v6 pkt");
            return new PacketInfo(dstIPLocal, packetRsipLocal, false);
        }

        // idp
        int isIdp = byteBuffer.get(ethHeaderLen + pppoeHeaderLen + 6) & 0xff;
        if (isIdp != 0x92) {
            log.error("highRel receive the pkt is not idp pkt");
            return new PacketInfo(dstIPLocal, packetRsipLocal, false);
        }

        int dstIpOffset = ethHeaderLen + pppoeHeaderLen + V6_DST_IP_OFFSET;
        int idpHeaderOffset = ethHeaderLen + pppoeHeaderLen + V6_HEADER_LEN;

        // SEADP, SEAUP, SEASP
        int pType = byteBuffer.get(idpHeaderOffset + 1);
        if (pType != 0x01 && pType != 0x02 && pType != 0x03) {
            log.error("highRel receive the pkt is not SEADP or SEAUP or SEASP pkt");
            return new PacketInfo(dstIPLocal, packetRsipLocal, false);
        }

        byteBuffer.position(dstIpOffset);
        byteBuffer.get(dstIPLocal);
        log.info("pkt dst ip = {}", ByteUtil.formatIPv6Address(dstIPLocal));

        int idpHeaderLen = byteBuffer.get(idpHeaderOffset + 2) & 0xff;

        int rFlag = byteBuffer.get(idpHeaderOffset + idpHeaderLen + 4) & 0x80; // 到高可靠标识位
        if(rFlag == 0x80) {
            byteBuffer.position(idpHeaderOffset + idpHeaderLen + 4 + 1 + 1); // 到rsip
            byteBuffer.get(packetRsipLocal);
            log.info("deviceid = {}, tid = {}, pkt rsip = {}, dst ip = {}", pkt.receivedFrom().deviceId().toString(), tid, ByteUtil.formatIPv6Address(packetRsipLocal), ByteUtil.formatIPv6Address(dstIPLocal));
            return new PacketInfo(dstIPLocal, packetRsipLocal, true);
        } else {
            log.error("pkt is not rFlag packet");
            return new PacketInfo(dstIPLocal, packetRsipLocal, false);
        }
    }

}
