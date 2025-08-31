package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastAlarmType;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.net.Device;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class JoinMsgProcessor extends MulticastCtlMsgProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        MulticastCtlMsg msg = msgContext.getMsg();
        if (Objects.isNull(seaIdInfo)) {
            seaIdInfo = new MulticastSeaIdInfo(msgContext.getDeviceId(), msg.getDstSeaId());
        }
        return processJoin(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenQuerying(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return processJoin(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenQueried(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return processJoin(msgContext, seaIdInfo);
    }


    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return processJoin(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return processJoin(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return processJoin(msgContext, seaIdInfo);
    }

    private List<MsgContext> processJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkMsg(msgContext, seaIdInfo)) {
            return Collections.emptyList();
        }
        if (!Objects.equals(seaIdInfo.getMulticastState(), MulticastState.NULL)
                && MapUtils.isEmpty(seaIdInfo.getDownStreamInfos())) {
            log.warn("{} {} dont have any downStream, process this msg as null", msgContext.getDeviceId(), seaIdInfo.getSeaId());
            return whenNull(msgContext, null);
        }
        boolean haveStream = haveStream(seaIdInfo);
        MulticastState multicastState = seaIdInfo.getMulticastState();
        MsgContext newCtx = getNewCtx(msgContext, seaIdInfo, haveStream);
        boolean isNewCtxNull = Objects.isNull(newCtx);
        log.info("{} {} receive {}, get new msg:{}, when:{}, dstIp:{}, seqNum:{}",
                seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), msgContext.getMsg().getMsgType(),
                isNewCtxNull ? "null" : newCtx.getMsg().getMsgType(), multicastState,
                isNewCtxNull ? "null" : newCtx.getMsg().getDstIp(),
                MsgUtil.getSeqNum(newCtx.getMsg()));

        if (isNewCtxNull) {
            return Collections.emptyList();
        }
        addDownstream(seaIdInfo, msgContext, newCtx);

        boolean sendMsg = canSendMsg(seaIdInfo, newCtx);
        if (sendMsg) {
            multicastService.sendMulticastMsg(newCtx, seaIdInfo);
            return Collections.singletonList(newCtx);
        }
        return Collections.emptyList();
    }

    private boolean canSendMsg(MulticastSeaIdInfo seaIdInfo, MsgContext newCtx) {
        if (Objects.isNull(newCtx)) {
            return false;
        }
        boolean isSourcePe = multicastService.isSourcePe(newCtx.getDeviceId());
        MulticastState multicastState = seaIdInfo.getMulticastState();
        if (isSourcePe || multicastState.isSuccess()
                || Objects.equals(multicastState, MulticastState.NULL)) {
            return true;
        }
        // 不是源PE 或没有newCtx 非success状态下 不用回graft-ok join消息
        if (newCtx.getMsg().getMsgType().isGraftOk() || newCtx.getMsg().getMsgType().isJoin()) {
            log.info("{} {} current state {}, wait graft", seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), multicastState);
            return false;
        }
        return true;
    }

    private boolean haveStream(MulticastSeaIdInfo seaIdInfo) {
        if (Objects.isNull(seaIdInfo)) {
            return false;
        }
        MulticastState multicastState = seaIdInfo.getMulticastState();
        if (Objects.equals(multicastState, MulticastState.NULL) || Objects.equals(multicastState, MulticastState.Querying)
                || Objects.equals(multicastState, MulticastState.Queried)) {
            return false;
        }
        return true;
    }

    private MsgContext getNewCtx(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo, boolean haveStream) {
        boolean isDirectJoin = msgContext.getMsg().getMsgType().isDirectJoin();
        boolean finalAddr = MsgUtil.compareExtAddrWithDstIp(msgContext.getMsg());
        boolean isSourcePe = multicastService.isSourcePe(msgContext.getDeviceId());
        int downStreamTreeLevel = (Objects.isNull(seaIdInfo) || seaIdInfo.getMulticastState() == MulticastState.NULL)
                ? 2 : seaIdInfo.getTreeLevel() + 1;

        boolean isLittleNode = multicastService.isLittleNode(msgContext.getDeviceId());

        if (!support(seaIdInfo.getSeaId(), msgContext.getMsg().getDstIp(), isLittleNode, haveStream, isSourcePe, finalAddr, isDirectJoin)) {
            log.warn("{} {} current not support this msg, current state:{}, isSourcePe:{}, isDirectJoin: {}, finalAddr: {}",
                    seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), seaIdInfo.getMulticastState(), isSourcePe, isDirectJoin, finalAddr);
            if (!haveStream && finalAddr) {
                String deviceDesc = multicastService.getDeviceDesc(seaIdInfo.getDeviceId());
                multicastService.sendAlarm(MulticastAlarmType.FLOW_RESIDUAL_IP_ABNORMAL, AlarmInfo.AlarmLevel.NOTICE,
                        "deviceId=" + deviceDesc + ", seaId=" + seaIdInfo.getSeaId() + ", ip=" + msgContext.getMsg().getDstIp()
                                + " not have this stream.");
                multicastService.unregisterSeaId(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), msgContext.getMsg().getDstIp());
            }
            return getGraftContext(msgContext, MulticastCtlMsgType.GRAFT_FAILED, downStreamTreeLevel);
        }
        if (!MsgUtil.checkDownstreamNum(seaIdInfo)) {
            log.warn("{} {} receive {}, but current current downstream num {} exceed :{}",
                    seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), msgContext.getMsg().getMsgType(),
                    seaIdInfo.getDownStreamInfos().size(), MulticastConstant.MULTICAST_MAX_DOWNSTREAM_NUM);
            return getGraftContext(msgContext, MulticastCtlMsgType.GRAFT_FAILED, downStreamTreeLevel);
        }
        MsgContext newCtx;

        boolean treeLevelValid = checkMulticastTree(msgContext, seaIdInfo, isLittleNode);

        if (!treeLevelValid) {
            // 向下回graft-failed
            newCtx = getGraftContext(msgContext, MulticastCtlMsgType.GRAFT_FAILED, downStreamTreeLevel);
            return newCtx;
        }

        if (!isLittleNode && replayGraftOk(haveStream, msgContext)) {
            // 向下回graft-ok
            newCtx = getGraftContext(msgContext, MulticastCtlMsgType.GRAFT_OK, downStreamTreeLevel);
            return newCtx;
        }

        if (replayGraftFailed(haveStream, msgContext)) {
            newCtx = getGraftContext(msgContext, MulticastCtlMsgType.GRAFT_FAILED, downStreamTreeLevel);
            return newCtx;
        }

        if (isLittleNode) {
            newCtx = littleNodeProcessJoin(msgContext, downStreamTreeLevel, haveStream, finalAddr, seaIdInfo.getMulticastState());
            return newCtx;
        }

        if (needForwardJoin(haveStream, finalAddr)) {
            // forward this join
            newCtx = msgContext.forwardToExtAddr();
            return newCtx;
        }
        newCtx = getGraftContext(msgContext, MulticastCtlMsgType.GRAFT_OK, downStreamTreeLevel);
        return newCtx;
    }

    private boolean checkMulticastTree(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo, boolean isLittleNode) {
        boolean isDirectJoin = msgContext.getMsg().getMsgType().isDirectJoin();
        boolean finalAddr = MsgUtil.compareExtAddrWithDstIp(msgContext.getMsg());
        int downStreamTreeLevel = (Objects.isNull(seaIdInfo) || seaIdInfo.getMulticastState() == MulticastState.NULL)
                ? 2 : seaIdInfo.getTreeLevel() + 1;

        boolean treeLevel = checkTreeLevel(isDirectJoin, finalAddr, downStreamTreeLevel);
        if (!treeLevel) {
            log.warn("{} {} receive {}(finalAddr:{}) current treeLevel invalid:{}", seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(),
                    msgContext.getMsg().getMsgType(), finalAddr, seaIdInfo.getTreeLevel());
            return false;
        }
        // 小节点 间接嫁接join
        if (isLittleNode && !isDirectJoin && finalAddr) {
            return checkIndirectDownstream(seaIdInfo);
        }
        return true;
    }

    private boolean checkIndirectDownstream(MulticastSeaIdInfo seaIdInfo) {
        Map<MulticastNode, MulticastDownStream> downStreamInfos = seaIdInfo.getDownStreamInfos();
        int maxIndirectDownstreamNum = AppConfig.getMaxIndirectDownstreamNum();
        int downstreamNum = Objects.isNull(downStreamInfos) ? 0 : downStreamInfos.size();
        if (downstreamNum < maxIndirectDownstreamNum) {
            return true;
        }
        long indirectDownstreamNum = downStreamInfos.values().stream()
                .filter(downStream -> Objects.equals(downStream.getType(), MulticastDownStream.Type.INDIRECT))
                .count();
        boolean result = indirectDownstreamNum < maxIndirectDownstreamNum;
        if (!result) {
            log.warn("{} {} current indirect downstream num:{}, total downstream num:{}",
                    seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), indirectDownstreamNum, downstreamNum);
        }
        return result;
    }

    private boolean checkTreeLevel(boolean isDirectJoin, boolean finalAddr, int downStreamTreeLevel) {
        int maxTreeLevel = AppConfig.getMaxTreeLevel();
        // 直接join
        if (isDirectJoin) {
            return downStreamTreeLevel <= maxTreeLevel;
        }
        // 间接join
        if (finalAddr) {
            return downStreamTreeLevel < maxTreeLevel;
        }
        return true;
    }

    private static MsgContext getGraftContext(MsgContext oriContext, MulticastCtlMsgType graftType, int downStreamTreeLevel) {
        MsgContext newCtx = oriContext.reverseContext(graftType);
        newCtx.getMsg().clearCustomInfo()
                .addCustomInfo(CustomInfoType.JOIN_SRC_IP,
                        oriContext.receiveFrom().getIpValue().toOctets())
                .addCustomInfo(MsgUtil.CLUSTER_OUT);
        int seqNum = MsgUtil.getSeqNum(oriContext.getMsg());
        if (!MsgUtil.isDefaultSeq(seqNum)) {
            newCtx.getMsg().addCustomInfo(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(seqNum));
        }
        if (graftType.isGraftOk()) {
            newCtx.getMsg().addCustomInfo(CustomInfoType.TREE_LEVEL, (byte) downStreamTreeLevel);
        }
        return newCtx;
    }

    private MsgContext littleNodeProcessJoin(MsgContext msgContext, int downStreamTreeLevel,
                                             boolean haveStream, boolean finalAddr, MulticastState multicastState) {
        Optional<Pair<AppConfig.LoadLevel, Float>> loadLevelOpt = multicastService.getLoadLevel(msgContext.getDeviceId());
        if (loadLevelOpt.isEmpty()) {
            log.warn("not find littleNode Load for {} {} {}",
                    msgContext.getMsg().getMsgType(), msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId());
            return null;
        }
        AppConfig.LoadLevel loadLevel = loadLevelOpt.get().getKey();

        MsgContext newCtx;
        if (!multicastState.isSentJoin() && needForwardJoin(haveStream, finalAddr)
                && !loadLevel.equals(AppConfig.LoadLevel.REJECT)) {
            // forward this join
            log.debug("forward this join to {}", msgContext.getMsg().getExtAddress());
            newCtx = msgContext.forwardToExtAddr();
            return newCtx;
        }
        MulticastCtlMsgType graftType = loadLevel.getReplyGraftType(msgContext.getMsg().getMsgType());
        if (graftType.isGraftFailed()) {
            log.warn("{} {} {}, littleNode Load:{}, graftType:{}", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId(),
                    msgContext.getMsg().getMsgType(), loadLevelOpt.get().getValue(), graftType);
        } else {
            log.debug("{} {} {}, littleNode Load:{}, graftType:{}", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId(),
                    msgContext.getMsg().getMsgType(), loadLevelOpt.get().getValue(), graftType);
        }

        newCtx = getGraftContext(msgContext, graftType, downStreamTreeLevel);
        return newCtx;
    }

    private boolean needForwardJoin(boolean haveStream, boolean finalAddr) {
        return !haveStream && !finalAddr;
    }

    private boolean replayGraftFailed(boolean haveStream, MsgContext msgContext) {
        boolean finalAddr = MsgUtil.compareExtAddrWithDstIp(msgContext.getMsg());
        boolean isSourcePe = multicastService.isSourcePe(msgContext.getDeviceId());
        if (isSourcePe) {
            return !checkIsp(msgContext.getMsg());
        }
        // 没流 dstIp == extAddr 非源PE
        return !haveStream && finalAddr;
    }

    private boolean replayGraftOk(boolean haveStream, MsgContext msgContext) {
        boolean finalAddr = MsgUtil.compareExtAddrWithDstIp(msgContext.getMsg());
        boolean isSourcePe = multicastService.isSourcePe(msgContext.getDeviceId());
        boolean isLittleNode = multicastService.isLittleNode(msgContext.getDeviceId());
        if (isSourcePe) {
            return checkIsp(msgContext.getMsg());
        }
        if (haveStream && !isLittleNode) {
            return true;
        }
        return haveStream && !finalAddr;
    }

    private boolean checkIsp(MulticastCtlMsg msg) {
        byte isp = MsgUtil.getIsp(msg);
        Device.ISPType dstIsp = multicastService.getIsp(msg.getDstIp());
        if (Objects.isNull(dstIsp)) {
            log.warn("{}, this ip {} dont have isp, please check config", msg.getDstSeaId(), msg.getDstIp());
            return false;
        }
        if (isp != dstIsp.typeCode()) {
            log.warn("{}, isp in customInfo:{}, not match the ip {} isp {}", msg.getDstSeaId(), isp, msg.getDstIp(), dstIsp);
            return false;
        }
        return true;
    }

    private static boolean needAddDownStream(MsgContext newCtx) {
        return Objects.nonNull(newCtx) && Objects.nonNull(newCtx.getMsg())
                && !newCtx.getMsg().getMsgType().isGraftFailed()
                && !newCtx.getMsg().getMsgType().isGraftIndirect();
    }

    private boolean support(SeaId seaId, Ip6Address dstIp, boolean littleNode, boolean haveStream, boolean sourcePe, boolean finalAddr, boolean joinDirect) {
        if (Objects.isNull(dstIp)) {
            return false;
        }
        // 性价比优先下，非小节点、非源PE（即边缘）不处理join
        if (!littleNode && !sourcePe && AppConfig.getRoutingPolicy().isCostPerfPolicy()) {
            log.warn("edge not support join in COST_PERFORMANCE");
            return false;
        }
        // 非小节点、非源PE（即边缘）不处理join-indirect
        if (!littleNode && !sourcePe && !joinDirect) {
            log.warn("edge not support join-indirect");
            return false;
        }
        // 边缘没流时不处理join-direct(嫁接)
        if (!haveStream && !littleNode && !sourcePe && finalAddr) {
            log.warn("edge not support join-direct when finalAddr:{}, haveStream:{}", true, haveStream);
            return false;
        }

        // 小节点 没有流 嫁接 直接join (错误状态)
        if (littleNode && !haveStream && joinDirect && finalAddr) {
            log.warn("littleNode not support join-direct when finalAddr:{}, haveStream:{}", finalAddr, haveStream);
            return false;
        }

        // 小节点 没有流 间接join 嫁接 (错误状态)
        if (littleNode && !haveStream && !joinDirect && finalAddr) {
            log.warn("littleNode not support join-indirect when finalAddr:{}, haveStream:{}", finalAddr, haveStream);
            return false;
        }

        /*
        // 小节点 没有流 过路 直接join (基础路由时？)
        if (littleNode && !haveStream && joinDirect && !finalAddr) {
            log.info("littleNode not support join-direct when finalAddr:{}, haveStream:{}", finalAddr, haveStream);
            return false;
        }
        // 小节点 有流 过路 直接join
        if (littleNode && haveStream && !finalAddr) {
            log.info("littleNode not support when finalAddr:{}, haveStream:{}", finalAddr, haveStream);
            return false;
        }

         */
        return true;
    }

    private boolean checkMsg(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkParamValid(msgContext, seaIdInfo)) {
            log.error("param invalid.");
            return false;
        }
        if (seaIdInfo.containsDownStream(msgContext.receiveFrom())) {
            MulticastDownStream downloadNode = seaIdInfo.getDownStream(msgContext.receiveFrom());
            int seqNum = MsgUtil.getSeqNum(msgContext.getMsg());
            log.warn("{} {} has this downStream:{}, ignore, update download seqNum:{} to {}",
                    seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), msgContext.receiveFrom(), downloadNode.getSeqNum(), seqNum);
            downloadNode.setSeqNum(seqNum);
            return false;
        }
        MulticastCtlMsg msg = msgContext.getMsg();
        if (!msg.checkCustomInfo(CustomInfoType.ISP)) {
            log.error("{} {} isp in customInfos invalid, ignore", seaIdInfo.getDeviceId(), seaIdInfo.getSeaId());
            return false;
        }
        if (!MsgUtil.checkSeqNum(msg)) {
            log.error("{} {} seq num in customInfos invalid, ignore", seaIdInfo.getDeviceId(), seaIdInfo.getSeaId());
            return false;
        }
        return true;
    }

    private void addDownstream(MulticastSeaIdInfo seaIdInfo, MsgContext msgContext, MsgContext newCtx) {
        if (!needAddDownStream(newCtx)) {
            return;
        }
        MulticastCtlMsg msg = msgContext.getMsg();

        MulticastDownStream downStream = getDownStream(msgContext, msg);

        if (Objects.equals(seaIdInfo.getMulticastState(), MulticastState.NULL)) {
            // 添加seaIdInfo
            byte[] url = MsgUtil.getUrl(msg);
            Ip6Address sourcePeIp = msg.getCustomInfo(CustomInfoType.SOURCE_PE_IP).map(CustomInfo::getValue)
                    .map(Ip6Address::valueOf).orElse(Ip6Address.ZERO);
            byte isp = MsgUtil.getIsp(msg);
            MulticastSeaIdInfo newSeaIdInfo = MsgUtil.getNewSeaIdInfo(newCtx, url, sourcePeIp, isp, downStream);

            multicastService.addSeaIdInfo(newSeaIdInfo);
            seaIdInfo.setMulticastState(MulticastState.NULL);
            return;
        }
        // 添加下游
        multicastService.addDownStream(msgContext.getDeviceId(), msg.getDstSeaId(), downStream);
    }

    private static MulticastDownStream getDownStream(MsgContext msgContext, MulticastCtlMsg msg) {
        MulticastState.DownStreamState downStreamState = MulticastState.DownStreamState.IDLE;
        MulticastDownStream downStream = MulticastDownStream.valueOf(msgContext.receiveFrom(), downStreamState);
        downStream.setLocalIp(msg.getDstIp());

        int seqNum = MsgUtil.getSeqNum(msg);
        downStream.setSeqNum(seqNum);

        MulticastDownStream.Type type = getDownstreamType(msgContext);
        downStream.setType(type);
        return downStream;
    }

    private static MulticastDownStream.Type getDownstreamType(MsgContext msgContext) {
        if (AppConfig.isSourcePe(msgContext.getDeviceId())) {
            return MulticastDownStream.Type.DIRECT;
        }
        boolean isDirectJoin = msgContext.getMsg().getMsgType().isDirectJoin();
        boolean finalAddr = MsgUtil.compareExtAddrWithDstIp(msgContext.getMsg());
        return (!isDirectJoin && finalAddr) ? MulticastDownStream.Type.INDIRECT : MulticastDownStream.Type.DIRECT;
    }
}
