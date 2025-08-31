package nnnmc.seanet.controller.multipath.service;

import com.google.common.hash.Hashing;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import nnnmc.seanet.controller.multipath.util.AppContextUtil;
import nnnmc.seanet.controller.multipath.util.MultipathCommonUtil;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <pre>
 *  该类仅用于构造flowrule信息，不做任何其他动作
 *  表项和指令块的下发动作在{@link MultipathFlowRuleService}
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/5
 * @since SeaCentralCtl 1.4.0
 **/
public class MultipathFlowBuildService {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathFlowBuildService.class);

    // tableId
    private static final int OFIB1_TABLE_ID = 45;
    private static final int SRC_TABLE_ID = 48;
    private static final int EXT_ADDR_TABLE_ID = 20;
    private static final int MLP_SEA_ID_TABLE_ID = 21;
    private static final int ALG1_TABLE_ID = 26;
    private static final int ALG2_TABLE_ID = 27;
    private static final int IP_CHANGE_TABLE_ID = 30;

    // FlowMetadata
    private static final int FLOW_META_DATA_CMP_RESULT_OFFSET = 1 * 8;
    private static final int FLOW_META_DATA_PKT_NUM_OFFSET = 4 * 8;
    private static final int FLOW_META_DATA_WEIGHT_NODE_NUM = 6 * 8;
    private static final int FLOW_META_DATA_CWS_LIST_OFFSET = 8 * 8;
    private static final int FLOW_META_DATA_NODE_LIST_OFFSET = 8 * 8 + 2 * 8;

    // pktMeta
    private static final int PKT_META_DATA_SEQUENCE_NUM_IP_OFFSET = 32 + 32 + 32 + 32 + 24;
    private static final int PKT_META_DATA_IRA_TYPE_OFFSET = 24;
    private static final int PKT_META_DATA_HASH_MATCH_OFFSET = 896;

    // IDP
    private static final int IDP_MIRA_OFFSET = 40 * 8 + 32 + 32 + 40 * 8;
    private static final int IDP_UIRA_OFFSET = 40 * 8 + 32 + 32 + 40 * 8 + 3;
    private static final int IDP_AUXSEAID_OFFSET = 40 * 8 + 32 + 32 + 40 * 8 + 32 + 16 * 8;

    private static final String SEAID_FULL_MASK = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
    private static final int MTP_ALG2_TABLE_MIN_INDEX = 0;


    private final InterfaceService interfaceService;
    private final MultipathRelayNodeService multipathRelayNodeService;
    private final MultipathMetadataService multipathMetadataService;

    public MultipathFlowBuildService(InterfaceService interfaceService,
                                     MultipathRelayNodeService multipathRelayNodeService,
                                     MultipathMetadataService multipathMetadataService) {
        this.interfaceService = interfaceService;
        this.multipathRelayNodeService = multipathRelayNodeService;
        this.multipathMetadataService = multipathMetadataService;
    }

    public FlowRule buildMultipathSeaIdFlowRule(DeviceId deviceId,
                                                RelayNextHop relayNextHop,
                                                boolean isPe) {
        if (Objects.isNull(relayNextHop.getExtAddr())
                || Objects.isNull(relayNextHop.getNextHop())
                || CollectionUtils.isEmpty(relayNextHop.getNextHop())) {
            LOGGER.warn("build seaId entry failed");
            return null;
        }

        List<List<Ip6Address>> nextHop = relayNextHop.getNextHop();
        List<Ip6Address> relayNodeIpList = new ArrayList<>(multipathRelayNodeService.getRelayNodeIpList(relayNextHop.getAuxSeaId()));
        int ipNum = relayNodeIpList.size();

        String sha1HashCode = MultipathCommonUtil.getHashCode(Hashing.sha1(), relayNextHop);

        short weightPathNum = 0;
        short[] gIndex = new short[MultipathConsts.MAX_RELAY_NUM];
        byte[] cwsList = new byte[MultipathConsts.MAX_RELAY_NUM + 4];

        int i;
        if (relayNextHop.getmIra() == 1) {
            i = 0;
        } else if (relayNextHop.getmIra() == 2) {
            i = 8;
        } else {
            LOGGER.error("relay node mira error");
            return null;
        }
        int j = 0;
        // dstPE
        weightPathNum += 1;
        cwsList[i++] = (byte) (1);
        gIndex[j++] = (short) (MultipathConsts.PKT_NUM_LEN_GLB_METADATA + multipathMetadataService.getGlobalIndex(relayNextHop.getExtAddr()) * 16);

        for (List<Ip6Address> nextHopList : nextHop) {
            if(nextHopList == null){
                continue;
            }
            for (Ip6Address nextHopIp : nextHopList) {
                gIndex[j++] = (short) (MultipathConsts.PKT_NUM_LEN_GLB_METADATA + multipathMetadataService.getGlobalIndex(nextHopIp) * 16);
            }
            weightPathNum += 1;
            cwsList[i] = (byte) (i == 0 ? 1 : cwsList[i - 1] + 1);
            i++;
        }

        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("SeaId_Hash", FieldId.PACKET_METADATA, PKT_META_DATA_HASH_MATCH_OFFSET, 20 * 8, sha1HashCode, SEAID_FULL_MASK);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector, deviceId);

        long seaIdInsblock = isPe ? CommonConstants.MLPSEAID_INSBLOCK : CommonConstants.MLPSEAID_ELSE_INSBLOCK;

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(seaIdInsblock);
        flowModTreatment.setFlowmetadaLen(33);
        // flowModTreatment.putByte2FlowMetadata(0, (byte) CommonConstants.SEAID_TABLE_MULTIPATH_INS_OFFSET); // action_offset       1 byte
        flowModTreatment.putBytes2FlowMetadata(0, new byte[2]);                                     // pkt num             2 bytes
        flowModTreatment.putByte2FlowMetadata(2, (byte)ipNum);                                      // ip num              1 bytes
        flowModTreatment.putBytes2FlowMetadata(3, CommonUtil.shorts2bytes(gIndex));                 // gIndex              2*8 bytes
        flowModTreatment.putBytes2FlowMetadata(19, CommonUtil.shortToBytesArray(weightPathNum));    // wp num              2 bytes
        flowModTreatment.putBytes2FlowMetadata(21, cwsList);                                        // cws list            1*12 bytes
        trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(MLP_SEA_ID_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(3000)
                .makePermanent()
                .build();
        return flowRule;
    }

    public FlowRule buildMultipathAlg1FlowRule(DeviceId deviceId) {
        byte[] pathList = new byte[MultipathConsts.MAX_RELAY_NUM + 4];

        for (int i = 0; i < MultipathConsts.MAX_RELAY_NUM + 4; i++) {
            pathList[i] = (byte) i;
        }

        byte value = 0x01;
        byte mask = (byte) 0xff;

        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IrA_Type", FieldId.PACKET_METADATA, PKT_META_DATA_IRA_TYPE_OFFSET, 4,
                CommonUtil.byteToHex(value), CommonUtil.byteToHex(mask));

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector, deviceId);

        long alg1Insblock = CommonConstants.ALG1_INSBLOCK;

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(alg1Insblock);
        flowModTreatment.setFlowmetadaLen(12);
        // flowModTreatment.putByte2FlowMetadata(0, (byte) CommonConstants.ALG1_TABLE_MULTIPATH_INS_OFFSET); // action_offset  1 byte
        flowModTreatment.putBytes2FlowMetadata(0, pathList);                          // path list      1*12 byte
        trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ALG1_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(3000)
                .makePermanent()
                .build();
        return flowRule;
    }

    public List<FlowRule> buildMultipathAlg2FlowRule(DeviceId deviceId) {
        List<FlowRule> ipFlowRule = new ArrayList<>();
        long alg2Insblock = CommonConstants.ALG2_INSBLOCK;

        FlowRule flowRule;

        // single underlay entry
        {
            FlowModTreatment flowModTreatment = new FlowModTreatment(alg2Insblock, MTP_ALG2_TABLE_MIN_INDEX);
            flowModTreatment.setFlowmetadaLen(1);
            flowModTreatment.putByte2FlowMetadata(0, (byte) (1 + 32 + 18 + 2));  // action offset

            OFMatchXSelector selector = new OFMatchXSelector();
            TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
            TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

            flowRule = new PofFlowRuleBuilder()
                    .withCookie(MTP_ALG2_TABLE_MIN_INDEX)
                    .fromApp(AppContextUtil.getAppId())
                    .forDevice(deviceId)
                    .forTable(ALG2_TABLE_ID)
                    .withTreatment(trafficTreatmentBuilder.build())
                    .withSelector(trafficSelectorBuilder.build())
                    .withPriority(3000)
                    .makePermanent()
                    .build();

            ipFlowRule.add(flowRule);
        }

        // single relay node entry
        for (int i = 1; i < MultipathConsts.MAX_RELAY_NUM; i++) {
            FlowModTreatment flowModTreatment = new FlowModTreatment(alg2Insblock, MTP_ALG2_TABLE_MIN_INDEX + i);
            flowModTreatment.setFlowmetadaLen(1);
            flowModTreatment.putByte2FlowMetadata(0, (byte) (1 + i * 4));  // action offset

            OFMatchXSelector selector = new OFMatchXSelector();
            TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
            TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

            flowRule = new PofFlowRuleBuilder()
                    .withCookie(MTP_ALG2_TABLE_MIN_INDEX + i)
                    .fromApp(AppContextUtil.getAppId())
                    .forDevice(deviceId)
                    .forTable(ALG2_TABLE_ID)
                    .withTreatment(trafficTreatmentBuilder.build())
                    .withSelector(trafficSelectorBuilder.build())
                    .withPriority(3000)
                    .makePermanent()
                    .build();

            ipFlowRule.add(flowRule);
        }

        // double underlay entry
        {
            FlowModTreatment flowModTreatment = new FlowModTreatment(alg2Insblock, MTP_ALG2_TABLE_MIN_INDEX + 8);
            flowModTreatment.setFlowmetadaLen(1);
            flowModTreatment.putByte2FlowMetadata(0, (byte) (1 + 32 + 18 + 2));  // action offset

            OFMatchXSelector selector = new OFMatchXSelector();
            TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
            TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

            flowRule = new PofFlowRuleBuilder()
                    .withCookie(MTP_ALG2_TABLE_MIN_INDEX + 8)
                    .fromApp(AppContextUtil.getAppId())
                    .forDevice(deviceId)
                    .forTable(ALG2_TABLE_ID)
                    .withTreatment(trafficTreatmentBuilder.build())
                    .withSelector(trafficSelectorBuilder.build())
                    .withPriority(3000)
                    .makePermanent()
                    .build();

            ipFlowRule.add(flowRule);
        }

        // double relay node entry
        for (int i = 2, j = 1; i < MultipathConsts.MAX_RELAY_NUM; i += 2, j++) {
            FlowModTreatment flowModTreatment = new FlowModTreatment(alg2Insblock, MTP_ALG2_TABLE_MIN_INDEX + 8 + j);
            flowModTreatment.setFlowmetadaLen(1);
            flowModTreatment.putByte2FlowMetadata(0, (byte) (1 + 4 * 8 + (j-1) * 6));  // action offset

            OFMatchXSelector selector = new OFMatchXSelector();
            TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
            TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

            flowRule = new PofFlowRuleBuilder()
                    .withCookie(MTP_ALG2_TABLE_MIN_INDEX + 8 + j)
                    .fromApp(AppContextUtil.getAppId())
                    .forDevice(deviceId)
                    .forTable(ALG2_TABLE_ID)
                    .withTreatment(trafficTreatmentBuilder.build())
                    .withSelector(trafficSelectorBuilder.build())
                    .withPriority(3000)
                    .makePermanent()
                    .build();

            ipFlowRule.add(flowRule);
        }

        // other relay node entry
        FlowModTreatment flowModTreatment = new FlowModTreatment(alg2Insblock, MTP_ALG2_TABLE_MIN_INDEX + 8 + 4);
        flowModTreatment.setFlowmetadaLen(1);
        flowModTreatment.putByte2FlowMetadata(0, (byte) (1 + 32 + 18));  // action offset

        OFMatchXSelector selector = new OFMatchXSelector();
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

        flowRule = new PofFlowRuleBuilder()
                .withCookie(MTP_ALG2_TABLE_MIN_INDEX + 8 + 4)
                .fromApp(AppContextUtil.getAppId())
                .forDevice(deviceId)
                .forTable(ALG2_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(3000)
                .makePermanent()
                .build();

        ipFlowRule.add(flowRule);

        return ipFlowRule;
    }

    private short getIspByIp(Ip6Address ip6Address) {
        Interface matchingInterface = interfaceService.getMatchingInterface(ip6Address);
        if (Objects.isNull(matchingInterface)) {
            LOGGER.warn("interface dont contain this ip {}", ip6Address.toString());
            return 0;
        }
        return matchingInterface.ispType().shortValue();
    }

    private boolean isDeviceContainIsp(DeviceId deviceId, int isp) {
        return interfaceService.getInterfacesByDeviceId(deviceId)
                .stream().map(Interface::ispType).anyMatch(i -> i == isp);
    }

}
