package nnnmc.seanet.controller.multipath.processor;

import nnnmc.seanet.common.bean.PPPoES;
import nnnmc.seanet.controller.multipath.Packet.NetStatDetectionMessage;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.MultipathCtlPktType;
import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.service.MultipathFlowRuleService;
import nnnmc.seanet.controller.multipath.service.MultipathMetadataService;
import nnnmc.seanet.controller.multipath.service.MultipathNetStatsCollectingService;
import nnnmc.seanet.controller.multipath.service.MultipathService;
import nnnmc.seanet.controller.multipath.util.MsgUtil;
import org.onlab.packet.*;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @author fany
 * @since 2024/06/15
 **/
public class MultipathProcessor implements PacketProcessor {
    private final Logger logger = LoggerFactory.getLogger(MultipathProcessor.class);

    private final MultipathFlowRuleService multipathFlowRuleService;
    private final MultipathService multipathService;
    private final MultipathNetStatsCollectingService netStatsCollectingService;
    private final MultipathMetadataService multipathMetadataService;

    public MultipathProcessor(MultipathFlowRuleService multipathFlowRuleService,
                              MultipathService multipathService,
                              MultipathNetStatsCollectingService netStatsCollectingService,
                              MultipathMetadataService multipathMetadataService) {
        this.multipathFlowRuleService = multipathFlowRuleService;
        this.multipathService = multipathService;
        this.netStatsCollectingService = netStatsCollectingService;
        this.multipathMetadataService = multipathMetadataService;
    }

    @Override
    public void process(PacketContext context) {
        if (context.isHandled()) { // TODO PKTIN上来的相同包，去重处理
            // 已经被处理过，就不再进行处理了
            logger.debug("Packet is Handled");
            return;
        }
        InboundPacket pkt = context.inPacket();
        Optional<TableId> tableIdOptional = pkt.table();
        if (tableIdOptional.isPresent() && supportMultipath(pkt, tableIdOptional.get())) {
            logger.info("deviceId: {}", context.inPacket().receivedFrom().deviceId());
            if(MsgUtil.isScmpId(pkt)){
                context.block();
                try {
                    processCtlMsg(pkt);
                } catch (DeserializationException e) {
                    throw new RuntimeException(e);
                }
            }else {
                TableId tableId = tableIdOptional.get();
                boolean tableMatch = tableId instanceof IndexTableId && (((IndexTableId) tableId).id() == MultipathConsts.SEA_ID_TABLE_ID);
                if (tableMatch) {
                    processPkt(pkt);
                }
            }
        }
    }

    private void processPkt(InboundPacket pkt) {
        ConnectPoint connectPoint = pkt.receivedFrom();
        DeviceId deviceId = connectPoint.deviceId();
        PortNumber port = connectPoint.port();
        // 二层
        Ethernet ethernet = pkt.parsed();
        // 三层
        IPacket ip = MsgUtil.getEthPayload(ethernet);
        if (Objects.isNull(ip.getPayload())) {
            logger.error("ip payload is empty");
            return;
        }
        IPv6 ipv6 = (IPv6) ip;
        Ip6Address dstIp = Ip6Address.valueOf(ipv6.getDestinationAddress());
        // idp
        byte[] idpData = ip.getPayload().serialize();

        byte idpFlag = idpData[3];
        if (!idpFlagCheck(idpFlag)) {
            logger.info("idp flag is invalid");
            return;
        }
        int auNum = idpFlag & 0x38;

        byte iraTc = idpData[48];
        int mIra = (iraTc >> 5) & 0x07;
        int uIra = (iraTc >> 2) & 0x07;

        if (uIra > 2) {
            logger.error("uIra: {} is invalid", uIra);
            return;
        }

        byte iraType = idpData[50]; // high 4 bits
        if (!iraTypeCheck(iraType)) {
            logger.error("ira type is invalid");
            return;
        }
        int emi = iraType & 0x0f;

        Ip6Address extAddr = Ip6Address.valueOf(Arrays.copyOfRange(idpData, 52, 52 + 16));
        if (extAddr.isZero() || !extAddr.isIp6()) {
            logger.error("extAddr: {} is invalid", extAddr);
            return;
        }
        SeaId auxSeaId = SeaId.valueOf(Arrays.copyOfRange(idpData, 68, 68 + 20));

        List<RelayNextHop> relayNextHopList = multipathFlowRuleService.getAllNextHopList();
        Optional<RelayNextHop> relayNextHopOptional = relayNextHopList.stream()
                .filter(rnh -> rnh.getAuxSeaId().equals(auxSeaId) && rnh.getmIra() == mIra && rnh.getEmi() == emi)
                .filter(rnh -> rnh.getExtAddr().equals(extAddr))
                .findAny();
        if (relayNextHopOptional.isEmpty()) {
            logger.error("this auxSeaId: {} or mIra: {} or emi: {} invalid", auxSeaId, mIra, emi);
            return;
        }
        RelayNextHop relayNextHop = relayNextHopOptional.get();
        RelayNextHop realayToUse = new RelayNextHop(extAddr,auxSeaId,mIra,emi,relayNextHop.getNextHop());

        logger.info(realayToUse.toString());
        multipathMetadataService.applyAllDeviceGlobalMetaData(extAddr);
        // 添加网络状态查询任务
        netStatsCollectingService.addNetStatsTarget(deviceId, dstIp, realayToUse);
        multipathFlowRuleService.addDeviceRelayNextHop(deviceId, realayToUse);//TODO 重复pktin时可能重复添加
        // apply flow rules
        multipathFlowRuleService.updateMultipathFlowRule(realayToUse);
    }

    private boolean supportMultipath(InboundPacket pkt, TableId tableId) {
        boolean tableMatch = tableId instanceof IndexTableId && (((IndexTableId) tableId).id() == MultipathConsts.SEA_ID_TABLE_ID || ((IndexTableId) tableId).id() == MultipathConsts.OFIB1_TABLE_ID);
        if (!tableMatch) {
            logger.info("dont pkt in from SEAID or Ofib1 table");
            return false;
        }

        Ethernet ether = pkt.parsed();
        if (Objects.isNull(ether)) {
            logger.error("ether payload invalid");
            return false;
        }

        short etherType = ether.getEtherType();
        if (etherType != Ethernet.TYPE_IPV6 && etherType != PPPoES.ETH_TYPE_PPPOES) {
            logger.error("ether type invalid: {}", etherType);
            return false;
        }

        IPacket ip = MsgUtil.getEthPayload(ether);
        if (Objects.isNull(ip) || !(ip instanceof IPv6) || Objects.isNull(ip.getPayload())) {
            logger.warn("ip payload invalid");
            return false;
        }
        IPv6 ipv6 = (IPv6) ip;

        boolean idp = MsgUtil.isIdp(ipv6);
        if (!idp) {
            logger.debug("ipv6 nextHeader:{}", ipv6.getNextHeader());
            return false;
        }
        if(!MsgUtil.isMlp(ipv6)){
            logger.debug("not multipath pkt");
            return false;
        }
        DeviceId deviceId = pkt.receivedFrom().deviceId();
        Ip6Address dstIp = Ip6Address.valueOf(ipv6.getDestinationAddress());
        boolean isLocalIp = multipathService.isLocalIp(deviceId, dstIp);
        if (!isLocalIp) {
            logger.warn("this pkt dstIp invalid, deviceId:{} dstIp:{}", deviceId, dstIp);
            return false;
        }

        return true;
    }

    private boolean idpFlagCheck(byte idpFlag) {
        int irAFlag = idpFlag & 0x80;
        if (irAFlag != 0x80) {
            logger.debug("IrA flag is invalid");
            return false;
        }

        int eaFlag = idpFlag & 0x40;
        if (eaFlag != 0x40) {
            logger.debug("ea flag is invalid");
            return false;
        }

        int auNum = idpFlag & 0x38;
        if (auNum == 0x00) {
            logger.debug("auNum is invalid");
            return false;
        }

        return true;
    }

    private boolean iraTypeCheck(byte iraType) {
        return (iraType & 0x10) == 0x10;
    }

    private void processCtlMsg(InboundPacket pkt) throws DeserializationException {
        TableId tableId = pkt.table().get();
        boolean tableMatch = tableId instanceof IndexTableId && (((IndexTableId) tableId).id() == MultipathConsts.OFIB1_TABLE_ID);
        if (!tableMatch) {
            logger.info("dont pkt in from Ofib1 table");
            return ;
        }
        ConnectPoint connectPoint = pkt.receivedFrom();
        DeviceId deviceId = connectPoint.deviceId();
        PortNumber port = connectPoint.port();
        // 二层
        Ethernet ethernet = pkt.parsed();
        // 三层
        IPacket ip = MsgUtil.getEthPayload(ethernet);
        if (Objects.isNull(ip.getPayload())) {
            logger.error("ip payload is empty");
            return;
        }
        // idp
        byte[] idpData = ip.getPayload().serialize();
        NetStatDetectionMessage ctlMsg = NetStatDetectionMessage.deserializer().deserialize(idpData,0, idpData.length);
        MultipathCtlPktType msgType = ctlMsg.getScmpIdHeader().getMucmpType();
        if( msgType == MultipathCtlPktType.REPLY){
            logger.info("mtp reply");
            netStatsCollectingService.updateNetStatsFromMsg(deviceId, ctlMsg);
        }else if(msgType == MultipathCtlPktType.REQUEST){
            IPv6 ipv6 = (IPv6) ip;
            logger.info("mtp request");
            netStatsCollectingService.replyCtlMessage(deviceId,ctlMsg,Ip6Address.valueOf(ipv6.getSourceAddress()),Ip6Address.valueOf(ipv6.getDestinationAddress()));
        }
    }
}
