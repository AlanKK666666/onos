package nnnmc.seanet.multicast.task.consumer;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.MulticastAlarmType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.TaskKey;
import org.onosproject.alarm.AlarmInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class ResendConsumer implements CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle> {
    private static final Logger log = LoggerFactory.getLogger(ResendConsumer.class);
    private final AtomicBoolean validFlag = new AtomicBoolean(true);
    private final AtomicInteger tryNum = new AtomicInteger();

    private MulticastCtlMsgType msgType;

    @Override
    public boolean accept(MulticastService multicastService, MulticastCtlTaskEle taskEle) {
        if (Objects.isNull(msgType)) {
            msgType = taskEle.getMsg().getMsgType();
        }
        TaskKey taskKey = taskEle.getTaskKey();
        if (msgType.isPrune() && this.tryNum.get() >= AppConfig.getScmpResendTimes()) {
            log.warn("{} abnormal, {}", msgType, taskKey);
            this.tryNum.incrementAndGet();
            invalidConsumer();
            String deviceDesc = multicastService.getDeviceDesc(taskKey.getDeviceId());
            String upstreamDesc = multicastService.getDeviceDesc(taskKey.getDstNode());
            multicastService.sendAlarm(MulticastAlarmType.PRUNE_ABNORMAL, AlarmInfo.AlarmLevel.CRITICAL,
                    "deviceId=" + deviceDesc + ", seaId=" + taskKey.getSeaId().toString()
                            + " not receive prune ack from "
                            + "upStream=" + upstreamDesc);
            return false;
        }
        MsgContext msgContext = taskEle.buildMsgContext();
        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(taskKey.getDeviceId(), taskKey.getSeaId());
        boolean stateValid = checkCurrentState(msgContext, seaIdInfo);
        if (!stateValid || !consumerValid()) {
            log.warn("current state invalid: {} {}", taskKey,
                    Objects.isNull(seaIdInfo) ? MulticastState.NULL : seaIdInfo.getMulticastState());
            invalidConsumer();
            return false;
        }
        int num = this.tryNum.incrementAndGet();
        if (num <= AppConfig.getScmpResendTimes()) {
            multicastService.sendMulticastMsg(msgContext, seaIdInfo);
            log.warn("{} retry {} the {} times for {}", getConsumerType(), msgType, num, taskKey);
        }
        return true;
    }

    private boolean checkCurrentState(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (Objects.isNull(msgType)) {
            log.info("msgType is null, {}", getConsumerType());
            return false;
        }
        if (msgType.isPrune()) {
            return Objects.isNull(seaIdInfo) || Objects.equals(seaIdInfo.getMulticastState(), MulticastState.NULL);
        }
        if (msgType.isJoin()) {
            return Objects.nonNull(seaIdInfo) && seaIdInfo.getMulticastState().isSentJoin();
        }
        MulticastNode dstNode = msgContext.sendTo();
        if (msgType.isGraftFailed()) {
            if (Objects.isNull(seaIdInfo) || Objects.equals(seaIdInfo.getMulticastState(), MulticastState.NULL)) {
                return true;
            }
            // 没有该下游 或者 下游状态为 send-graft-failed
            MulticastDownStream downStream = seaIdInfo.getDownStream(dstNode);
            if (Objects.isNull(downStream)) {
                return true;
            }
            return false;
        }
        if (msgType.isGraftIndirect()) {
            return Objects.isNull(seaIdInfo) || Objects.isNull(seaIdInfo.getDownStream(dstNode));
        }
        if (Objects.isNull(seaIdInfo) || Objects.equals(seaIdInfo.getMulticastState(), MulticastState.NULL)) {
            return false;
        }
        MulticastDownStream downStream = seaIdInfo.getDownStream(dstNode);
        if (msgType.isGraftOk()) {
            return Objects.nonNull(downStream) && downStream.getDownStreamState().isSendGraftOk();
        }

        return true;
    }

    @Override
    public boolean consumerValid() {
        return validFlag.get() && !isTryMaxTimes();
    }

    public int getMaxTryTimes() {
        int resendTimes = AppConfig.getScmpResendTimes();
        if (Objects.nonNull(msgType) && msgType.isPrune()) {
            resendTimes = resendTimes + 1;
        }
        return resendTimes;
    }

    @Override
    public boolean isTryMaxTimes() {
        return Objects.nonNull(msgType) && tryNum.get() >= getMaxTryTimes();
    }

    @Override
    public void invalidConsumer() {
        validFlag.set(false);
    }

    @Override
    public Type getConsumerType() {
        return Type.RESEND;
    }

    @Override
    public void changeTryNum(int tryNum) {
        if (tryNum > 0) {
            this.tryNum.set(tryNum);
        }
    }
}