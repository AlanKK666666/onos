package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.handler.MulticastStateHandler;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public abstract class MulticastCtlMsgProcessor implements MulticastStateHandler {
    private final Logger log = LoggerFactory.getLogger(getClass());

    protected MulticastService multicastService;

    final public void process(MsgContext msgContext) {
        MulticastCtlMsg msg;
        if (Objects.isNull(msgContext) || !MsgUtil.checkMsgType(msg = msgContext.getMsg())) {
            log.error("param invalid, msgContext is null ? {}", Objects.isNull(msgContext));
            return;
        }
        MulticastNode receiveFrom = msgContext.receiveFrom();
        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = msg.getDstSeaId();
        MulticastCtlMsgType msgType = msg.getMsgType();

        if (msgType.isRequest() && !receiveFrom.isPort()) {
            log.warn("join msg CustomInfo invalid or request msg shm port invalid, msgType:{}, receive from :{}",
                    msgType, receiveFrom);
            log.info("cltPort:{}, sourcePort:{}", AppConfig.getCltManagerPort(), AppConfig.getSourcePort());
            return;
        }
        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(deviceId, seaId);
        MulticastState multicastState = seaIdInfo == null ? MulticastState.NULL : seaIdInfo.getMulticastState();

        log.info("{} {} receive msg {} from {} when {} (seqNum:{})", deviceId, seaId, msgType, receiveFrom, multicastState, MsgUtil.getSeqNum(msg));

        boolean continueProcess = beforeProcess(msgContext, seaIdInfo);
        if(!continueProcess){
            return;
        }
        List<MsgContext> newCtx = dispatchHandler(msgContext, seaIdInfo);
        afterProcess(newCtx, msgContext);
    }

    //返回值：是否继续处理
    private boolean beforeProcess(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        // 移除定时任务
        Optional<TaskKey> taskKey = multicastService.updateCtlMsgTask(msgContext, seaIdInfo);
        //未找到taskkey<device,seaid,seqnum>且需要校验SEQ,则不处理
        if (!MsgUtil.checkSeqValid(msgContext, seaIdInfo, taskKey.isPresent())) {
            log.error("no taskKey({},{},{},seqNum:{})", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId(),
                    msgContext.getMsg().getMsgType(), MsgUtil.getSeqNum(msgContext.getMsg()));
            return false;
        }

        // 回复ack
        if (!needReplayAck(msgContext, seaIdInfo)) {
            return true;
        }
        multicastService.replayAck(msgContext);
        return true;
    }

    private boolean needReplayAck(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        MulticastCtlMsg msg = msgContext.getMsg();
        MulticastCtlMsgType msgType = msg.getMsgType();

        if (Objects.equals(msgType, MulticastCtlMsgType.HEARTBEAT) || msgType.isAckMsg()) {
            return false;
        }
        // 收到GRAFT-OK，但seaidinfo不存在，则不回复graft-ack
        if (msgType.isGraftOk() && Objects.isNull(seaIdInfo)) {
            return false;
        }
        // 收到request时，判断是否有该下游
        if (msgType.isRequest()) {
            return !Objects.nonNull(seaIdInfo) || !seaIdInfo.containsDownStream(msgContext.receiveFrom());
        }
        if (!msgType.needReplayAck()) {
            return false;
        }
        return true;
    }

    private void afterProcess(List<MsgContext> newCtx, MsgContext receiveContext) {
        if (CollectionUtils.isEmpty(newCtx)) {
            return;
        }
        multicastService.addCtlMsgTask(newCtx, receiveContext);
    }

    protected List<MsgContext> dispatchHandler(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (seaIdInfo == null || seaIdInfo.getSeaId() == null) {
            return whenNull(msgContext, seaIdInfo);
        }
        switch (seaIdInfo.getMulticastState()) {
            case NULL:
                return whenNull(msgContext, seaIdInfo);
            case Querying:
                return whenQuerying(msgContext, seaIdInfo);
            case Queried:
                return whenQueried(msgContext, seaIdInfo);
            case IDLE:
                return whenIdle(msgContext, seaIdInfo);
            case SEND_JOIN:
                return whenSendJoin(msgContext, seaIdInfo);
            case SUCCESSFUL:
                return whenSuccessful(msgContext, seaIdInfo);
            default:
                log.warn("current state:{} not support yet.", seaIdInfo.getMulticastState());
                break;
        }
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenQuerying(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.info("ignore this {} from {} when {}, deviceId:{}, seaId:{}, ",
                msgContext.getMsg().getMsgType(), msgContext.receiveFrom(), seaIdInfo.getMulticastState(),
                msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId());
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenQueried(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.info("ignore this {} from {} when {}, deviceId:{}, seaId:{}, ",
                msgContext.getMsg().getMsgType(), msgContext.receiveFrom(), seaIdInfo.getMulticastState(),
                msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId());
        return Collections.emptyList();
    }

    protected boolean checkParamValid(MsgContext msgContext) {
        return Objects.nonNull(msgContext) && MsgUtil.checkMsgType(msgContext.getMsg());
    }

    protected boolean checkParamValid(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return Objects.nonNull(msgContext) && MsgUtil.checkMsgType(msgContext.getMsg())
                && Objects.nonNull(seaIdInfo) && MsgUtil.checkSeaIdValid(seaIdInfo);
    }

    final public void setMulticastService(MulticastService multicastService) {
        this.multicastService = multicastService;
    }
}
