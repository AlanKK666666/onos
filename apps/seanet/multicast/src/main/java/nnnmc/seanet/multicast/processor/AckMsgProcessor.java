package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.impl.MulticastFlowServiceImpl;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class AckMsgProcessor extends MulticastCtlMsgProcessor {

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.debug("ignore this {} when null, seaId:{}, deviceId:{}",
                msgContext.getMsg().getMsgType(), msgContext.getMsg().getDstSeaId(), msgContext.getDeviceId());
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleAck(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleAck(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleAck(msgContext, seaIdInfo);
    }

    private List<MsgContext> handleAck(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = msgContext.getMsg().getDstSeaId();
        if (seaIdInfo == null) {
            log.trace("deviceid:{},seaid:{},seaidinfo==null", deviceId, seaId);
            return Collections.emptyList();
        }
        MulticastNode receiveFrom = msgContext.receiveFrom();

        boolean finalAddr = MsgUtil.compareExtAddrWithDstIp(msgContext.getMsg());
        if (!finalAddr) {
            log.warn("{} {} ignore, this ack extAddress error, dstIp:{}, extAddr:{}", deviceId, seaId,
                    msgContext.getMsg().getDstIp(), msgContext.getMsg().getExtAddress());
            return Collections.emptyList();
        }
        MulticastCtlMsgType msgType = msgContext.getMsg().getMsgType();
        boolean stateValid = MsgUtil.checkState(msgType, seaIdInfo);
        if (!stateValid) {
            boolean containsDownStream = seaIdInfo.containsDownStream(receiveFrom);
            log.warn("{} {} process {} check state false, multicast state:{}, downStreamState:{}",
                    deviceId, seaId, msgType, seaIdInfo.getMulticastState(),
                    containsDownStream ? seaIdInfo.getDownStreamInfos().get(receiveFrom).getDownStreamState()
                            : MulticastState.DownStreamState.NULL);
            return Collections.emptyList();
        }
        boolean sourcePe = multicastService.isSourcePe(deviceId);
        if (sourcePe) {
            return sourcePeHandleAck(msgContext, seaIdInfo);
        }
        if (isGraftAck(msgContext)) {
            return handleGraftAck(msgContext, seaIdInfo);
        }
        log.debug("{} {} {} do nothing.", deviceId, seaId, msgType);
        return Collections.emptyList();
    }

    private List<MsgContext> sourcePeHandleAck(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (isRequestAck(msgContext)) {
            return sourcePeHandleRequestAck(msgContext, seaIdInfo);
        }
        if (isGraftAck(msgContext)) {
            return sourcePeHandleGraftAck(msgContext, seaIdInfo);
        }
        return null;
    }

    private List<MsgContext> sourcePeHandleGraftAck(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        handleGraftAck(msgContext, seaIdInfo);

        MulticastState multicastState = seaIdInfo.getMulticastState();
        if (!checkMulticastState(multicastState, MulticastState.IDLE)) {
            log.warn("{} {} sourcePe multicastState is not IDLE, ignore this graft-ack",
                    msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId());
            return Collections.emptyList();
        }
        // 向source发request
        MsgContext sendingCtx = buildRequestMsg(msgContext, seaIdInfo);
        multicastService.sendMulticastMsg(sendingCtx, seaIdInfo);
        return Collections.singletonList(sendingCtx);
    }

    private MsgContext buildRequestMsg(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        int sourcePort = AppConfig.getSourcePort();
        Ip6Address localIp = msgContext.getMsg().getDstIp();
        MulticastCtlMsg requestMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, seaIdInfo.getSeaId(),
                        localIp, localIp, localIp)
                .addCustomInfo(CustomInfoType.URL, seaIdInfo.getUrl())
                .addCustomInfo(CustomInfoType.ISP, (byte) seaIdInfo.getIsp().ordinal());

        MulticastNode sendTo = MulticastNode.valueOf(sourcePort);
        return MsgContext.createContext(seaIdInfo.getDeviceId(), requestMsg, sendTo);
    }

    private List<MsgContext> handleGraftAck(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        MulticastNode downStreamNode = msgContext.receiveFrom();
        MulticastDownStream currDownStream = seaIdInfo.getDownStream(downStreamNode);
        if (Objects.isNull(currDownStream)) {
            log.warn("{} {} dont have this downStream:{}", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId(),
                    downStreamNode);
            return Collections.emptyList();
        }
        log.trace("process graft-ack, current downStream:{}", currDownStream);
        if (currDownStream.getDownStreamState().isSendGraftOk()) {
            return handleGraftOkAck(msgContext, seaIdInfo);
        }
        return Collections.emptyList();

    }

    private List<MsgContext> handleGraftOkAck(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        recordMulticastTime(seaIdInfo);
        MulticastDownStream downStream = MulticastDownStream.valueOf(msgContext.receiveFrom(),
                MulticastState.DownStreamState.SUCCESSFUL);
        DeviceId deviceId = msgContext.getDeviceId();
        multicastService.updateDownStream(deviceId, seaIdInfo.getSeaId(), downStream);

        boolean sourcePe = multicastService.isSourcePe(deviceId);
        if (seaIdInfo.getMulticastState().isSuccess() || sourcePe) {
            multicastService.addOrRemoveData1Entry(MulticastFlowServiceImpl.Command.UPDATE, deviceId, seaIdInfo);
        }
        return Collections.emptyList();
    }

    private void recordMulticastTime(MulticastSeaIdInfo seaIdInfo) {
        if (!log.isInfoEnabled()) {
            return;
        }
        boolean edgeProvider = multicastService.isEdgeProvider(seaIdInfo);
        if (!edgeProvider) {
            return;
        }
        log.info("{} {} multicast tree success. cost time:{} ms",
                seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(),
                System.currentTimeMillis() - seaIdInfo.getCreateTime().getTime());
    }

    private List<MsgContext> sourcePeHandleRequestAck(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        MulticastState multicastState = seaIdInfo.getMulticastState();
        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();
        if (!checkMulticastState(multicastState, MulticastState.SEND_JOIN)) {
            log.warn("{} {} sourcePe multicastState is {}, ignore this request-ack",
                    deviceId, seaId, multicastState);
            return Collections.emptyList();
        }
        multicastService.updateMulticastState(deviceId, seaId, MulticastState.SUCCESSFUL, multicastState);
        if (multicastService.needUpdateResolve(deviceId, false)) {
            multicastService.registerSeaId(deviceId, seaId, msgContext.getMsg().getDstIp());
        }
        log.debug("{} {} update sourcePe multicastState to SUCCESSFUL", deviceId, seaId);
        return Collections.emptyList();
    }

    private boolean isRequestAck(MsgContext msgContext) {
        if (msgContext.getMsg().getMsgType().isJoinAck()) {
            return msgContext.receiveFrom().isPort();
        }
        return false;
    }

    private boolean isGraftAck(MsgContext msgContext) {
        return msgContext.getMsg().getMsgType().isGraftAck();
    }

    private static boolean checkMulticastState(MulticastState multicastState, MulticastState expectState) {
        return Objects.equals(multicastState, expectState);
    }
}
