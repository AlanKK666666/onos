package nnnmc.seanet.multicast.processor;


import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class LeaveMsgProcessor extends MulticastCtlMsgProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return pruneHandler(msgContext,seaIdInfo, false);
    }

    @Override
    public List<MsgContext> whenQuerying(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo){
        return whenNull(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenQueried(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo){
        return whenNull(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return pruneHandler(msgContext, seaIdInfo, true);
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return whenIdle(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return whenIdle(msgContext, seaIdInfo);
    }

    private List<MsgContext> pruneHandler(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo, boolean updateFlowEntries) {
        if (!checkParamValid(msgContext, seaIdInfo)) {
            log.error("{} {} param is invalid.", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId());
            return Collections.emptyList();
        }
        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();
        MulticastNode downstreamNode = msgContext.receiveFrom();

        // delete downstream in seaidinfo
        MulticastDownStream downStream = seaIdInfo.getDownStream(downstreamNode);
        boolean hasDownStream = Objects.nonNull(downStream);

        if (!hasDownStream) {
            log.warn("{} {} received prune, but hasn't this downstream:{}", deviceId, seaId, msgContext.receiveFrom());
            return Collections.emptyList();
        }

        int oriDownstreamNum = seaIdInfo.getDownStreamInfos().size();
        // 1.remove flow entries
        // 2.delete seaid
        // 3.unregister to seaep
        // unregister to seaep in removeDownStreamAndUpdateFlowEntry
        if (updateFlowEntries) {
            multicastService.removeDownStreamAndUpdateFlowEntry(deviceId, seaId, downStream);
        } else {
            multicastService.removeSeaIdInfo(deviceId, seaId);
            multicastService.removeDownStream(deviceId, seaId, downstreamNode);
        }

        // still has downStream,just update flow entries or deletedownstream
        if (oriDownstreamNum > 1) {
            log.info("{} {} remove downstream({}), still has downStream({}), only update flow entries",
                    deviceId, seaId, msgContext.receiveFrom(), oriDownstreamNum - 1);
            return Collections.emptyList();
        }
        log.info("{} {}, del {}, downstream is empty, send prune to {}",
                deviceId, seaId, downstreamNode, seaIdInfo.getUpStreamNode());
        // no downStream,delete
        Optional<MsgContext> pruneCtx = getPruneCtx(msgContext, seaIdInfo, downStream);
        if (pruneCtx.isPresent()) {
            MsgContext newMsgContext = pruneCtx.get();
            multicastService.sendMulticastMsg(newMsgContext, seaIdInfo);
            return Collections.singletonList(newMsgContext);
        }
        return Collections.emptyList();
    }

    private Optional<MsgContext> getPruneCtx(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo, MulticastDownStream downStream) {
        MulticastNode upstreamNode = seaIdInfo.getUpStreamNode();
        if (Objects.isNull(upstreamNode)) {
            log.error("{} {} when {} upstreamNode is null", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId(),
                    seaIdInfo.getMulticastState());
            return Optional.empty();
        }

        DeviceId deviceId = msgContext.getDeviceId();
        Ip6Address localIp = downStream.getLocalIp();

        localIp = Objects.nonNull(localIp) ? localIp :
                multicastService.getLocalIp(deviceId, seaIdInfo.getIsp())
                        .orElseGet(() -> {
                            log.warn("cannot find ip for {} {}, use dstIp", deviceId, seaIdInfo.getIsp());
                            return msgContext.getMsg().getDstIp();
                        });

        // 4.send prune upstream or sourcepe
        MulticastCtlMsg newMsg = msgContext.getMsg().clone()
                .setSrcIp(localIp)
                .setMsgType(MulticastCtlMsgType.PRUNE);

        // send to shm port,dstIP=extAddr=local IP
        if (upstreamNode.isPort()) {
            newMsg.setDstIp(localIp)
                    .setExtAddress(localIp);
            // remove cluster falg
            newMsg.removeCustomInfo(CustomInfoType.CLUSTER_FLAG)
                    .removeCustomInfo(CustomInfoType.SEQ);
        } else {
            // send prune,dstIP=extAddr=upstreamnode IP
            Ip6Address dstIP = seaIdInfo.getUpStreamNode().getIpValue();
            newMsg.setDstIp(dstIP)
                    .setExtAddress(dstIP);

            // add cluster flag,leave msg from port doesn't have cluster flag
            newMsg.addCustomInfo(MsgUtil.CLUSTER_OUT);
            if (MsgUtil.isDefaultSeq(MsgUtil.getSeqNum(newMsg))) {
                newMsg.addCustomInfo(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes());
            }
        }
        MsgContext newMsgContext = MsgContext.createContext(deviceId, newMsg, upstreamNode);
        return Optional.of(newMsgContext);
    }

}
