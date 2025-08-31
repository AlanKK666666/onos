package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastAlarmType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.MulticastFlowService;
import nnnmc.seanet.multicast.service.impl.MulticastFlowServiceImpl;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class GraftMsgProcessor extends MulticastCtlMsgProcessor {

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.error("{} {} state is NULL,no action.", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId());
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.error("state is idle,no action.");
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.error("state is sendjoin,no action.");
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.error("state is whenSuccessful,no action.");
        return Collections.emptyList();
    }

    protected boolean checkCustomInfo(MsgContext msgContext){
        MulticastCtlMsg msg = msgContext.getMsg();
        //TODO CLUSTER_FLAG
        if (!msg.checkCustomInfo(CustomInfoType.JOIN_SRC_IP) ||
                !msg.checkCustomInfo(CustomInfoType.GRAFT_FLAG) ||
                !MsgUtil.checkSeqNum(msg) ||
                (msg.getMsgType().isGraftOk() && !msg.checkCustomInfo(CustomInfoType.TREE_LEVEL))) {
            log.error("custominfo is invalid.(JOIN_SRC_IP:{},TREE_LEVEL:{},GRAFT_FLAG:{},SEQ:{})",
                    msg.checkCustomInfo(CustomInfoType.JOIN_SRC_IP),
                    msg.checkCustomInfo(CustomInfoType.TREE_LEVEL),
                    msg.checkCustomInfo(CustomInfoType.GRAFT_FLAG),
                    msg.checkCustomInfo(CustomInfoType.SEQ));
            return false;
        }

        return true;
    }

    protected boolean checkJoinSrcIp(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (Objects.isNull(seaIdInfo) || Objects.isNull(msgContext)) {
            return false;
        }
        if (AppConfig.getRoutingPolicy().isCostPerfPolicy()) {
            // 性价比路由 判断srcIP
            return Objects.equals(seaIdInfo.getUpStreamNode(), msgContext.receiveFrom());
        }
        Optional<CustomInfo> joinSrcIpOpt = msgContext.getMsg().getCustomInfo(CustomInfoType.JOIN_SRC_IP);
        if (joinSrcIpOpt.isEmpty()) {
            log.warn("{} {} joinSrcIp in customInfo invalid", msgContext.getDeviceId(), seaIdInfo.getSeaId());
            return false;
        }
        Ip6Address joinSrcIp = null;
        try {
            joinSrcIp = Ip6Address.valueOf(joinSrcIpOpt.get().getValue());
        } catch (Exception e) {
            log.warn("{} {} joinSrcIp in customInfo invalid", msgContext.getDeviceId(), seaIdInfo.getSeaId());
            return false;
        }
        if (!multicastService.isLocalIp(msgContext.getDeviceId(), joinSrcIp)) {
            log.warn("{} {} joinSrcIp {} is not localIp", msgContext.getDeviceId(), seaIdInfo.getSeaId(), joinSrcIp);
            return false;
        }
        return true;
    }

    // graft ok
    public List<MsgContext> handleGraftOK(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        // dstip or port = downloadnode ip or port ,packetout graft-ok
        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();

        boolean fromLittleNode = multicastService.isLittleNode(deviceId, msgContext.getMsg().getSrcIp());
        boolean isLittleNode = multicastService.isLittleNode(deviceId);

        // 当前节点是小节点，或者上游节点是小节点
        boolean sendToGateway = isLittleNode || fromLittleNode;

        // add flowmod
        if (!fromLittleNode && multicastService.isEdgeProvider(seaIdInfo)) {
            // 边缘上游不是小节点，没有graft-ack，在graft-ok时下表项
            multicastService.addOrRemoveData1Entry(MulticastFlowService.Command.ADD, deviceId, seaIdInfo);
        }

        // set upstreamnode tree level
        int custominfoTreeLevel = MsgUtil.getTreeLevel(msgContext.getMsg());
        multicastService.updateTreeLevel(deviceId, seaId, custominfoTreeLevel);
        seaIdInfo.setTreeLevel(custominfoTreeLevel);
        multicastService.updateUpStream(deviceId, seaId, msgContext.receiveFrom());

        //set last success seq
        seaIdInfo.setSeqNum(MsgUtil.getSeqNum(msgContext.getMsg()));

        // packetout graft-ok for downloadnode
        // tree-level+1
        msgContext.getMsg().removeCustomInfo(CustomInfoType.TREE_LEVEL);
        msgContext.getMsg().addCustomInfo(CustomInfoType.TREE_LEVEL, (byte) (custominfoTreeLevel + 1));

        List<MsgContext> ret = sendCtrlMsgDownstreamNodes(deviceId, msgContext.getMsg(),
                seaIdInfo, MulticastState.DownStreamState.SUCCESSFUL, !sendToGateway);

        // 是小节点或者边缘在基础路由的时候 register to seaep
        if (multicastService.needUpdateResolve(deviceId, isLittleNode)) {
            multicastService.registerSeaId(deviceId, seaId, msgContext.getMsg().getDstIp());
        }
        return ret;
    }

    // 非边缘的graft failed处理,只透传
    public List<MsgContext> handleGraftFailed(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        List<MsgContext> ret = Collections.emptyList();
        boolean edgeProvider = multicastService.isEdgeProvider(seaIdInfo);

        // alarm
        if (edgeProvider) {
            log.error("{} {} receive GRAFT_FAILED when {} from {}", msgContext.getDeviceId(), seaIdInfo.getSeaId(),
                    seaIdInfo.getMulticastState(), msgContext.receiveFrom());
            String deviceDesc = multicastService.getDeviceDesc(msgContext.getDeviceId());
            multicastService.sendAlarm(MulticastAlarmType.JOIN_ERROR,
                    AlarmInfo.AlarmLevel.CRITICAL,
                    "deviceId=" + deviceDesc + ",seaId=" + seaIdInfo.getSeaId()
                            + " receive GRAFT_FAILED when " + seaIdInfo.getMulticastState() + " from " + msgContext.receiveFrom());
        }

        // set downstream timeout
        Map<MulticastNode, MulticastDownStream> downStreamInfos = seaIdInfo.getDownStreamInfos();
        for (Map.Entry<MulticastNode, MulticastDownStream> entry : downStreamInfos.entrySet()) {
            MulticastDownStream multicastDownStream = entry.getValue();
            multicastDownStream.setTimeout(new Date());
        }

        // send graft-fail to downstream
        MulticastCtlMsg newMsg = msgContext.getMsg().clone();
        newMsg.setMsgType(MulticastCtlMsgType.GRAFT_FAILED);
        // set graft flag
        newMsg.removeCustomInfo(CustomInfoType.GRAFT_FLAG);
        newMsg.addCustomInfo(MsgUtil.getCustomInfoFor(MulticastCtlMsgType.GRAFT_FAILED));

        // srcpip = localip
        Ip6Address localIp = multicastService.getLocalIp(msgContext.getDeviceId());
        newMsg.setSrcIp(localIp);

        // packetout graft-failed to ip downstream
        ret = sendCtrlMsgDownstreamNodes(msgContext.getDeviceId(), newMsg, seaIdInfo, MulticastState.DownStreamState.NULL, true);

        // delete entries
        multicastService.addOrRemoveData1Entry(MulticastFlowServiceImpl.Command.REMOVE, msgContext.getDeviceId(), seaIdInfo);

        // delete seaIdInfo
        multicastService.updateMulticastState(msgContext.getDeviceId(), seaIdInfo.getSeaId(), MulticastState.NULL, seaIdInfo.getMulticastState());
        multicastService.removeSeaIdInfo(msgContext.getDeviceId(), seaIdInfo.getSeaId());

        // unregister to seaep
        if (multicastService.needUpdateResolve(msgContext.getDeviceId(), !edgeProvider)) {
            multicastService.unregisterSeaId(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), msgContext.getMsg().getDstIp());
        }

        return ret;
    }

    private List<MsgContext> sendCtrlMsgDownstreamNodes(DeviceId deviceId, MulticastCtlMsg msg, MulticastSeaIdInfo seaIdInfo, MulticastState.DownStreamState downStreamState, boolean excludeEdge) {
        List<MsgContext> sentMsgList =  new ArrayList<>();

        Map<MulticastNode, MulticastDownStream>  downStreamInfos = seaIdInfo.getDownStreamInfos();
        for (Map.Entry<MulticastNode, MulticastDownStream> entry : downStreamInfos.entrySet()) {
            MulticastDownStream downStream = entry.getValue();
            MulticastNode sendTo = downStream.getDownStreamNode();
            MulticastCtlMsg newMsg = msg.clone();

            if (downStream.getDownStreamNode().isPort()) {
                // not send to port
                if (excludeEdge && !Objects.equals(downStreamState, MulticastState.DownStreamState.NULL)) {
                    // 更新下游状态
                    multicastService.updateDownStream(deviceId, seaIdInfo.getSeaId(),
                            MulticastDownStream.valueOf(downStream.getDownStreamNode(), downStreamState));
                    continue;
                }
                if (multicastService.isLittleNode(deviceId)) {
                    newMsg.setSrcIp(newMsg.getDstIp());
                }
                log.info("{} {} send to port,sendto:{},srcaddr:{},dstaddr:{}", deviceId, msg.getDstSeaId(),
                        sendTo.getPortValue(), newMsg.getSrcIp(), newMsg.getDstIp());
                // send to port,clear all custominfo
                newMsg.clearCustomInfo();
            } else {
                // 如果不是发给网关，需要修改源IP
                newMsg.setSrcIp(downStream.getLocalIp());
                // send to ip
                newMsg.setDstIp(sendTo.getIpValue());
                newMsg.setExtAddress(sendTo.getIpValue());
                newMsg.removeCustomInfo(CustomInfoType.JOIN_SRC_IP)
                        .removeCustomInfo(CustomInfoType.CLUSTER_FLAG)
                        .removeCustomInfo(CustomInfoType.SEQ)
                        .addCustomInfo(MsgUtil.CLUSTER_OUT);
                newMsg.addCustomInfo(CustomInfoType.JOIN_SRC_IP, sendTo.getIpValue().toOctets());
                if (!MsgUtil.isDefaultSeq(downStream.getSeqNum())) {
                    newMsg.addCustomInfo(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(downStream.getSeqNum()));
                }
                log.info("{} {} send to ip,srcaddr:{},dstaddr:{},download seqNum:{}", deviceId, msg.getDstSeaId(),
                        newMsg.getSrcIp(), newMsg.getDstIp(), downStream.getSeqNum());
            }
            MsgContext msgContext = MsgContext.createContext(deviceId, newMsg, sendTo);
            sentMsgList.add(msgContext);
            multicastService.sendMulticastMsg(msgContext, seaIdInfo);
        }
        return sentMsgList;
    }

}
