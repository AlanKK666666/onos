package nnnmc.seanet.multicast.utils;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.IdpHeader;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.packet.PPPoES;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class MsgUtil {
    private static final Logger log = LoggerFactory.getLogger(MsgUtil.class);

    public static final CustomInfo CLUSTER_OUT = CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
            (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal());

    private static final AtomicInteger ctlMsgSEQ = new AtomicInteger(0);

    /**
     * 校验msg与msgType
     *
     * @param ctlMsg
     * @return true: msg与msgType合法;<br><br/>
     * false: msg或msgType非法
     */
    public static boolean checkMsgType(MulticastCtlMsg ctlMsg) {
        if (Objects.isNull(ctlMsg)) {
            log.warn("the multicastMsg is null.");
            return false;
        }
        if (Objects.isNull(ctlMsg.getMsgType())
                || Objects.equals(ctlMsg.getMsgType(), MulticastCtlMsgType.UNDEFINED)) {
            log.warn("the msgType invalid.");
            return false;
        }
        return Objects.nonNull(ctlMsg.getDstIp()) && Objects.nonNull(ctlMsg.getDstSeaId());
    }

    public static boolean checkMsgContext(MsgContext msgContext) {
        if (Objects.isNull(msgContext) || !MsgUtil.checkMsgType(msgContext.getMsg())
                || Objects.isNull(msgContext.receiveFrom())) {
            log.error("param invalid");
            return false;
        }
        return checkMsgType(msgContext.getMsg());
    }

    public static boolean checkState(MulticastCtlMsgType msgType, final MulticastSeaIdInfo seaIdInfo) {
        if (msgType.isAckMsg()) {
            return checkAckMsgType(msgType, seaIdInfo);
        }
        // TODO 校验其他消息
        return true;
    }

    private static boolean checkAckMsgType(MulticastCtlMsgType msgType, MulticastSeaIdInfo seaIdInfo) {
        MulticastState multicastState = seaIdInfo.getMulticastState();
        switch (msgType) {
            case JOIN_ACK:
                return multicastState.isSentJoin();
            case GRAFT_ACK:
                return seaIdInfo.containsDownStream(MulticastState.DownStreamState.SEND_GRAFT_OK.getMsgType().getMsgFlag());
            case PRUNE_ACK:
                return Objects.equals(seaIdInfo.getMulticastState(), MulticastState.NULL);
            case UPDATE_IP_ACK:
                return true;
            default:
                log.warn("unknown msgType:{}", msgType);
                return false;
        }
    }

    public static boolean checkSeqNum(MulticastCtlMsg msg){
        return !AppConfig.getCheckSeqNum() ||
                (AppConfig.getCheckSeqNum() && msg.checkCustomInfo(CustomInfoType.SEQ));
    }

    public static boolean needGenSEQ(MulticastCtlMsgType msgType) {
        return AppConfig.getCheckSeqNum() && ((msgType.isJoin() && !msgType.isRequest()) ||
                msgType.isPrune() ||
                msgType == MulticastCtlMsgType.UPDATE_IP);
    }

    public static boolean needAddSEQ(MulticastCtlMsgType msgType) {
        return  msgType!=MulticastCtlMsgType.HEARTBEAT &&
                msgType!=MulticastCtlMsgType.BANDWIDTH_QUERY &&
                msgType!=MulticastCtlMsgType.BANDWIDTH_QUERY_ACK &&
                msgType!=MulticastCtlMsgType.REQUEST;
    }

    public static boolean needCheckSEQ(MulticastCtlMsgType msgType, boolean fromPort) {
        return AppConfig.getCheckSeqNum() && (msgType.isGraft() ||
                msgType.isGraftFailed() ||
                msgType == MulticastCtlMsgType.JOIN_ACK ||
                (msgType == MulticastCtlMsgType.GRAFT_ACK && !fromPort) ||
                msgType == MulticastCtlMsgType.PRUNE_ACK ||
                msgType == MulticastCtlMsgType.UPDATE_IP_ACK);
    }

    public static boolean checkSeqValid(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo, boolean containTaskKey) {
        MulticastCtlMsgType msgType = msgContext.getMsg().getMsgType();
        if (!needCheckSEQ(msgType, msgContext.receiveFrom().isPort())) {
            return true;
        }
        if (!containTaskKey
                && (Objects.nonNull(seaIdInfo)
                && (!seaIdInfo.getMulticastState().isSuccess() || (seaIdInfo.getSeqNum() != MsgUtil.getSeqNum(msgContext.getMsg()))))) {
            return false;
        }
        return true;
    }

    public static boolean checkSeaIdValid(MulticastSeaIdInfo seaIdInfo) {
        return Objects.nonNull(seaIdInfo)
                && Objects.nonNull(seaIdInfo.getSeaId())
                && Objects.nonNull(seaIdInfo.getDeviceId());
    }

    public static boolean hasGatewayDownstream(MulticastSeaIdInfo seaIdInfo) {
        return Objects.nonNull(seaIdInfo)
                && seaIdInfo.containsDownStream(MulticastConstant.TargetType.PORT);
    }

    public static boolean isFromGateway(MsgContext receiveContext) {
        return Objects.nonNull(receiveContext) && Objects.nonNull(receiveContext.receiveFrom())
                && receiveContext.receiveFrom().isPort();
    }

    public static boolean checkDownstreamNum(MulticastSeaIdInfo seaIdInfo) {
        if (Objects.isNull(seaIdInfo)) {
            return true;
        }
        int downstreamNum = seaIdInfo.getDownStreamInfos().size();
        boolean sourcePe = AppConfig.isSourcePe(seaIdInfo.getDeviceId());
        int maxDownstreamNum = MulticastConstant.MULTICAST_MAX_DOWNSTREAM_NUM;
        boolean haveGatewayDownstream = MsgUtil.hasGatewayDownstream(seaIdInfo);
        if (!haveGatewayDownstream && !sourcePe) {
            // 小节点需要转给网关
            downstreamNum += 1;
        }
        return downstreamNum < maxDownstreamNum;
    }

    public static boolean compareExtAddrWithDstIp(Ip6Address dstIp, Ip6Address extAddr) {
        if (Objects.isNull(dstIp)) {
            return Objects.isNull(extAddr);
        }
        return dstIp.equals(extAddr);
    }

    public static boolean compareExtAddrWithDstIp(MulticastCtlMsg ctlMsg) {
        if (Objects.isNull(ctlMsg)) {
            log.error("msg is null");
            return false;
        }
        return compareExtAddrWithDstIp(ctlMsg.getDstIp(), ctlMsg.getExtAddress());
    }

    /**
     * 判断以太类型是否是ipv6
     *
     * @param etherType 以太类型值
     * @return true: 是ipv6类型;<br><br/>
     * false: 不是ipv6类型
     */
    public static boolean isIpv6(short etherType) {
        return etherType == Ethernet.TYPE_IPV6 || etherType == PPPoES.ETH_TYPE_PPPOES;
    }

    public static boolean isScmp(IPv6 ipv6) {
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

    public static boolean isIdp(IPv6 ipv6) {
        return ipv6.getNextHeader() == (byte) IdpHeader.IPV6_NEXT_HEADER_IDP;
    }

    public static boolean isIdpV6(byte idpType) {
        return idpType == IdpHeader.NLT_IDPV6;
    }

    public static boolean isScmpId(byte pType) {
        return pType == IdpHeader.TLT_SCMP_ID;
    }

    public static int getTreeLevel(MulticastCtlMsg msg) {
        int treeLevel = 0;
        return msg.getCustomInfo(CustomInfoType.TREE_LEVEL)
                .map(customInfo -> {
                    byte[] value = customInfo.getValue();
                    return CommonUtil.requireNotNull(value).length == 0 ? 0 : value[0];
                }).orElse((byte) treeLevel);
    }

    public static byte[] getUrl(MulticastCtlMsg msg) {
        byte[] url = new byte[0];
        return msg.getCustomInfo(CustomInfoType.URL)
                .map(customInfo -> CommonUtil.requireNotNull(customInfo.getValue()))
                .orElse(url);
    }

    public static byte getIsp(MulticastCtlMsg msg) {
        return msg.getCustomInfo(CustomInfoType.ISP)
                .map(CustomInfo::getValue)
                .map(bytes -> bytes[0])
                .orElse((byte) Device.ISPType.CHINA_DEFAULT.ordinal());
    }

    public static int getSeqNum(MulticastCtlMsg msg) {
        Optional<CustomInfo> seqNumOpt = msg.getCustomInfo(CustomInfoType.SEQ);
        return seqNumOpt.map(info -> CommonUtil.toUnsignedShort(seqNumOpt.get().getValue()))
                .orElse(CustomInfoType.SEQ_DEFAULT_VALUE);
    }

    public static boolean isDefaultSeq(int seqNum) {
        return seqNum == CustomInfoType.SEQ_DEFAULT_VALUE;
    }

    public static byte[] getCustomInfo(MulticastCtlMsg msg, CustomInfoType customInfoType) {
        byte[] ret = new byte[0];
        return msg.getCustomInfo(customInfoType)
                .map(customInfo -> CommonUtil.requireNotNull(customInfo.getValue()))
                .orElse(ret);
    }

    /**
     * 获取指定的数值类型的customInfo
     *
     * @param msg  组播控制消息
     * @param type 要获取的类型。必须value是数值类型的（byte short int）
     * @return customInfo的值
     */
    public static int getCustomInfoIntValue(MulticastCtlMsg msg, CustomInfoType type) {
        byte[] ret = new byte[0];
        if (Objects.isNull(msg)) {
            return 0;
        }
        ret = msg.getCustomInfo(type)
                .map(customInfo -> CommonUtil.requireNotNull(customInfo.getValue()))
                .orElse(ret);
        if (ret.length == 0) {
            return 0;
        }
        int dataLen = type.getDataLen();
        if (dataLen == 1) {
            return ret[0];
        }
        ByteBuffer wrap = ByteBuffer.wrap(ret);
        if (dataLen == Short.BYTES) {
            return wrap.getShort();
        }
        if (dataLen == Integer.BYTES) {
            return wrap.getInt();
        }
        return 0;
    }

    public static boolean isFromOtherCluster(MulticastCtlMsg msg) {
        if (Objects.isNull(msg)) {
            return false;
        }
        return getCustomInfoIntValue(msg, CustomInfoType.CLUSTER_FLAG)
                == CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal();
    }

    public static boolean needForwardGraftFailed(MulticastState multicastState, MulticastDownStream downStream) {
        if (Objects.isNull(multicastState) || Objects.isNull(downStream)
                || Objects.isNull(downStream.getDownStreamNode())) {
            return false;
        }
        if (multicastState.isSuccess()) {
            return !downStream.getDownStreamState().isSuccess();
        }
        return true;
    }

    public static MulticastSeaIdInfo getNewSeaIdInfo(MsgContext newCtx, byte[] url, Ip6Address sourcePeIp, byte isp,
                                               MulticastDownStream downStream) {
        DeviceId deviceId = newCtx.getDeviceId();
        MulticastCtlMsgType msgType = newCtx.getMsg().getMsgType();
        Optional<MulticastState> newState = MulticastState.afterMsg(deviceId, msgType, MulticastState.NULL);
        boolean sourcePe = AppConfig.isSourcePe(deviceId);
        MulticastNode upStream = null;
        if (sourcePe) {
            upStream = MulticastNode.valueOf(AppConfig.getSourcePort());
        } else if (msgType.isJoin()) {
            upStream = newCtx.sendTo();
        }
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(deviceId, newCtx.getMsg().getDstSeaId());
        seaIdInfo.setSourcePeIp(sourcePeIp)
                .setMulticastState(newState.orElse(MulticastState.IDLE))
                .setUrl(url)
                .setIsp(isp)
                .setTreeLevel(sourcePe ? 1 : 0)
                .setUpStreamNode(upStream)
                .addDownStream(downStream);
        return seaIdInfo;
    }

    public static CustomInfo getCustomInfoFor(MulticastCtlMsgType msgType) {
        CustomInfoType customInfoType = msgType.getCustomInfoType();
        if (Objects.isNull(customInfoType) || Objects.isNull(msgType.getCustomInfoFlag())) {
            return null;
        }
        return CustomInfo.valueOf(customInfoType, msgType.getCustomInfoFlag().byteValue());
    }

    public static int getNewSeq() {
        int maxSEQ = CommonUtil.getMaxUnsignedValueForBytes(CustomInfoType.SEQ.getDataLen());
        int newValue = ctlMsgSEQ.updateAndGet(current -> current == maxSEQ ? 1 : current + 1);
        return newValue & 0xFFFF;
    }

    public static byte[] getNewSeqBytes() {
        return CommonUtil.unsignedShortToBytes(MsgUtil.getNewSeq());
    }

    public static int getLastSeq() {
        return ctlMsgSEQ.get();
    }

    public static void resetSeq() {
        ctlMsgSEQ.set(0);
    }
}
