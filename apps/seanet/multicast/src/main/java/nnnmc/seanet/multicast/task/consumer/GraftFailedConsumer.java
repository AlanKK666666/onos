package nnnmc.seanet.multicast.task.consumer;

import nnnmc.seanet.multicast.bean.*;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.MapUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class GraftFailedConsumer implements CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle> {
    private static final Logger log = LoggerFactory.getLogger(GraftFailedConsumer.class);

    private final AtomicBoolean validFlag = new AtomicBoolean(true);
    private final AtomicInteger tryNum = new AtomicInteger();
    private final MulticastCtlMsgType msgType = MulticastCtlMsgType.GRAFT_FAILED;

    @Override
    public boolean accept(MulticastService multicastService, MulticastCtlTaskEle taskEle) {
        log.debug("start to process:{}, {}, processed times:{}", taskEle.getTaskKey(), getConsumerType(), tryNum.get());
        MulticastCtlMsg originMsg = taskEle.getMsg();
        originMsg.setMsgType(msgType);

        DeviceId deviceId = taskEle.getTaskKey().getDeviceId();
        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(deviceId, originMsg.getDstSeaId());
        if (Objects.isNull(seaIdInfo)) {
            log.info("cannot find current stream {} {} info, ignore",
                    deviceId, taskEle.getTaskKey().getSeaId());
            this.invalidConsumer();
            multicastService.invalidTask(taskEle.getTaskKey());
            return false;
        }

        if (!checkCurrentState(seaIdInfo)) {
            log.warn("the {} times state invalid: {} {}, downstream size:{}", tryNum.get(), taskEle.getTaskKey(),
                    seaIdInfo.getMulticastState(), seaIdInfo.getDownStreamInfos().size());
            this.invalidConsumer();
            multicastService.invalidTask(taskEle.getTaskKey());
            return false;
        }

        MulticastState multicastState = seaIdInfo.getMulticastState();
        Map<MulticastNode, MulticastDownStream> downStreamInfos = seaIdInfo.getDownStreamInfos();
        if (Objects.isNull(downStreamInfos) || downStreamInfos.size() == 0) {
            log.info("current seaId dont have any downStream, ignore");
            this.invalidConsumer();
            return false;
        }
        int num = tryNum.incrementAndGet();
        if (num > getMaxTryTimes()) {
            return false;
        }
        log.warn("{} retry {} times", taskEle.getTaskKey(), num);

        MulticastCtlMsg newMsg = originMsg.clone().setMsgType(msgType)
                .clearCustomInfo()
                .addCustomInfo(MsgUtil.CLUSTER_OUT);
        newMsg.removeCustomInfo(CustomInfoType.SEQ);

        final Ip6Address[] localIp = {Ip6Address.ZERO};
        downStreamInfos.values().stream()
                .filter(downStream -> Objects.nonNull(downStream) && Objects.nonNull(downStream.getDownStreamNode()))
                .filter(downStream -> MsgUtil.needForwardGraftFailed(multicastState, downStream))
                .forEach(downStream -> {
                    MulticastNode downStreamNode = downStream.getDownStreamNode();
                    MsgContext context = MsgContext.createContext(deviceId, newMsg, downStreamNode);
                    localIp[0] = downStream.getLocalIp();
                    Ip6Address dstIp = downStreamNode.isIP() ? downStreamNode.getIpValue() : localIp[0];

                    newMsg.setDstIp(dstIp).setExtAddress(dstIp).setSrcIp(localIp[0]);
                    newMsg.removeCustomInfo(CustomInfoType.JOIN_SRC_IP);
                    if (downStreamNode.isIP()) {
                        newMsg.addCustomInfo(CustomInfoType.JOIN_SRC_IP, downStreamNode.getIpValue().toOctets());
                        if (!MsgUtil.isDefaultSeq(downStream.getSeqNum())) {
                            newMsg.addCustomInfo(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(downStream.getSeqNum()));
                        }
                    }
                    multicastService.removeDownStreamAndUpdateFlowEntry(deviceId, originMsg.getDstSeaId(), downStream);
                    // 给对应的下游添加重发的定时任务
                    addNewTask(multicastService, downStreamNode, context, taskEle.getTaskKey());
                    log.warn("{} {} send {} msg to {} seqNum:{}", deviceId, seaIdInfo.getSeaId(), msgType, downStream, MsgUtil.getSeqNum(newMsg));
                    multicastService.sendMulticastMsg(context, null);
                });
        sendPruneMsg(multicastService, originMsg, deviceId, localIp[0], seaIdInfo.getUpStreamNode());

        // 发完graft-failed之后删除当前任务
        invalidConsumer();
        multicastService.invalidTask(taskEle.getTaskKey());
        return true;
    }

    private void sendPruneMsg(MulticastService multicastService, MulticastCtlMsg originMsg, DeviceId deviceId, Ip6Address localIp,
                              MulticastNode upStreamNode) {
        SeaId seaId = originMsg.getDstSeaId();
        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(deviceId, seaId);
        if (Objects.nonNull(seaIdInfo) && MapUtils.isNotEmpty(seaIdInfo.getDownStreamInfos())) {
            return;
        }
        // 向上发送剪枝
        MulticastCtlMsg pruneMsg = originMsg.clone().setMsgType(MulticastCtlMsgType.PRUNE)
                .clearCustomInfo()
                .addCustomInfo(MsgUtil.CLUSTER_OUT);
        pruneMsg.removeCustomInfo(CustomInfoType.SEQ);
        int seqNum = MsgUtil.getNewSeq();
        pruneMsg.addCustomInfo(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(seqNum));

        MsgContext pruneContext = MsgContext.createContext(deviceId, pruneMsg, upStreamNode);
        Ip6Address dstIp = upStreamNode.isPort() ? pruneMsg.getSrcIp() : upStreamNode.getIpValue();
        pruneMsg.setSrcIp(localIp)
                .setDstIp(dstIp)
                .setExtAddress(dstIp);

        multicastService.sendMulticastMsg(pruneContext, null, true);
        TaskKey pruneTaskKey = TaskKey.valueOf(MulticastCtlMsgType.PRUNE, deviceId, seaId, upStreamNode, seqNum);
        addNewTask(multicastService, upStreamNode, pruneContext, pruneTaskKey);
    }

    private void addNewTask(MulticastService multicastService, MulticastNode downStreamNode, MsgContext newCtx, TaskKey taskKey) {
        multicastService.addCtlMsgTask(Collections.singletonList(newCtx), null);
        TaskKey newTaskKey = TaskKey.valueOf(msgType, taskKey.getDeviceId(), taskKey.getSeaId(), downStreamNode, taskKey.getSeqNum());
        multicastService.changeConsumerTryNum(newTaskKey, Type.RESEND, tryNum.get());
    }

    private boolean checkCurrentState(MulticastSeaIdInfo seaIdInfo) {
        if (Objects.isNull(seaIdInfo)) {
            return tryNum.get() > 0;
        }
        Map<MulticastNode, MulticastDownStream> downStreamInfos = seaIdInfo.getDownStreamInfos();
        return MapUtils.isNotEmpty(downStreamInfos);
    }

    @Override
    public boolean consumerValid() {
        return validFlag.get() && !isTryMaxTimes();
    }

    @Override
    public void invalidConsumer() {
        this.validFlag.set(false);
    }

    public int getMaxTryTimes() {
        return AppConfig.getRetryTimes(getConsumerType());
    }

    @Override
    public boolean isTryMaxTimes() {
        return tryNum.get() >= getMaxTryTimes();
    }

    @Override
    public Type getConsumerType() {
        return Type.GRAFT_FAILED;
    }

    @Override
    public void changeTryNum(int tryNum) {
        if (tryNum > 0) {
            this.tryNum.set(tryNum);
        }
    }
}
