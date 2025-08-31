package nnnmc.seanet.multicast.task.consumer;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.SelectNodeStrategy;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.task.*;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class ReselectNodeConsumer implements CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>{
    private static final Logger log = LoggerFactory.getLogger(ReselectNodeConsumer.class);

    protected final AtomicBoolean validFlag = new AtomicBoolean(true);
    protected final AtomicInteger tryNum = new AtomicInteger();

    protected final Set<DeviceId> selectedDevice = Collections.newSetFromMap(new ConcurrentHashMap<>());
    protected final Set<DeviceId> selectedExtDevice = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private int maxTryNum = AppConfig.getRetryTimes(getConsumerType());

    private final AtomicBoolean isProcessing = new AtomicBoolean(false);

    @Override
    public boolean accept(MulticastService multicastService, MulticastCtlTaskEle taskEle) {
        if (!canReselectNode(taskEle)) {
            log.debug("is not timeout, dont consume");
            return false;
        }

        if (isProcessing()) {
            log.info("{} isProcessing, dont consume", taskEle.getTaskKey());
            return false;
        }

        taskEle.getMsg().setMsgType(getMsgType());

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(taskEle.getTaskKey().getDeviceId(),
                taskEle.getMsg().getDstSeaId());
        if (Objects.isNull(seaIdInfo)) {
            log.warn("cannot find current stream {} {} info, ignore",
                    taskEle.getTaskKey().getDeviceId(), taskEle.getTaskKey().getSeaId());
            this.invalidConsumer();
            return false;
        }
        if (!checkCurrentState(seaIdInfo)) {
            log.warn("the {} times state invalid: {} {}", tryNum.get(), taskEle.getTaskKey(),
                    seaIdInfo.getMulticastState());
            this.invalidConsumer();
            return false;
        }

        boolean isCostPerf = AppConfig.getRoutingPolicy().isCostPerfPolicy();

        // 性价比优先
        if (isCostPerf) {
            return consumeWhenCostPerf(multicastService, taskEle);
        }
        // 基础路由
        return consumeWhenBaseRouting(multicastService, taskEle);
    }

    private boolean consumeWhenCostPerf(MulticastService multicastService, MulticastCtlTaskEle taskEle) {
        CtlMsgTaskConsumer.Type consumerType = getConsumerType();
        SelectNodeStrategy currentStrategy = SelectNodeStrategy.getSelectNodeStrategy(consumerType);
        boolean littleNode = multicastService.isLittleNode(taskEle.getTaskKey().getDeviceId());
        LinkedList<SelectNodeStrategy> selectNodeStrategies = AppConfig.getSelectNodeStrategies(littleNode);
        log.debug("CostPerf reselect node,currentStrategy:{},tryNum:{},maxnum:{}",
                currentStrategy, tryNum.get() + 1, getMaxTryTimes());
        // 最后一个策略
        if (currentStrategy.isLastStrategy(selectNodeStrategies)) {
            if (isTryMaxTimes()) {
                log.warn("{} retry the {} times find node in last strategy:{}, routingPolicy:{}",
                        taskEle.getTaskKey(), tryNum.get() + 1, currentStrategy, AppConfig.getRoutingPolicy());
                this.invalidConsumer();
                return false;
            }
        }

        // 如果是直接回源且没超过最大尝试次数，则不查解析，直接重新选点
        if (!currentStrategy.getNeedQuerySEAID()) {
            if (!isTryMaxTimes()) {
                ReselectNodeSeaepTask reselectNodeSeaepTask = new ReselectNodeSeaepTask(multicastService, taskEle, this);
                reselectNodeSeaepTask.run();
                return true;
            }
        }

        // 如果当前已超过最大尝试次数，且下一个策略无需查解析，则不查解析，直接重新选点
        if (isTryMaxTimes()) {
            SelectNodeStrategy nextStrategy = selectNodeStrategies.get(selectNodeStrategies.indexOf(currentStrategy) + 1);
            if (!nextStrategy.getNeedQuerySEAID()) {
                ReselectNodeSeaepTask reselectNodeSeaepTask = new ReselectNodeSeaepTask(multicastService, taskEle, this);
                reselectNodeSeaepTask.run();
                return true;
            }
        }

        if (isProcessing()) {
            log.info("{} isProcessing, dont consume", taskEle.getTaskKey());
            return false;
        }

        setProcessing(true);
        log.debug("CostPerf reselect node,currentStrategy:{},query seaid:{}",
                currentStrategy, taskEle.getMsg().getDstSeaId());
        // 重新发起解析
        ReselectNodeSeaepTask reselectNodeSeaepTask = new ReselectNodeSeaepTask(multicastService, taskEle, this);
        multicastService.querySeaId(taskEle.getTaskKey().getDeviceId(), taskEle.getMsg().getDstSeaId(), reselectNodeSeaepTask);
        return true;
    }

    private boolean consumeWhenBaseRouting(MulticastService multicastService, MulticastCtlTaskEle taskEle) {
        if (CollectionUtils.isEmpty(selectedDevice)) {
            Optional<DeviceId> deviceIdOpt = multicastService.getDeviceId(taskEle.getMsg().getDstIp());
            if (deviceIdOpt.isEmpty()) {
                this.invalidConsumer();
                log.error("{} cannot find deviceId for {}", taskEle.getTaskKey(), taskEle.getMsg().getDstIp());
                return false;
            }
            selectedDevice.add(deviceIdOpt.get());
        }

        Pair<MsgContext, DeviceNodeInfo> context = CtlMsgTaskFactory.getMsgContext(multicastService, taskEle,
                selectedDevice.toArray(new DeviceId[0]));
        if (Objects.isNull(context) || Objects.isNull(context.getLeft()) || Objects.isNull(context.getRight())) {
            this.invalidConsumer();
            log.warn("{} cannot create msgCtx when retry {} times", taskEle.getTaskKey(), tryNum.get());
            return false;
        }
        selectedDevice.add(context.getRight().getDeviceId());
        int num = tryNum.incrementAndGet();
        if (num > getMaxTryTimes()) {
            return false;
        }
        MsgContext newCtx = context.getLeft();

        log.warn("{} retry the {} times find node:{}, routingPolicy:{}", taskEle.getTaskKey(), num, context.getRight(),
                AppConfig.getRoutingPolicy());
        adaptConsumer(multicastService, taskEle, newCtx);
        multicastService.sendMulticastMsg(context.getLeft(), null);
        return true;
    }

    public static boolean canReselectNode(MulticastCtlTaskEle taskEle) {
        return System.currentTimeMillis() >= taskEle.getSendTime().getTime() + AppConfig.getReselectNodeInterval();
    }

    private boolean checkCurrentState(MulticastSeaIdInfo seaIdInfo) {
        if (Objects.isNull(seaIdInfo)) {
            return false;
        }
        return seaIdInfo.getMulticastState().isSentJoin();
    }

    private void adaptConsumer(MulticastService multicastService, MulticastCtlTaskEle taskEle, MsgContext newCtx) {
        multicastService.invalidTask(taskEle.getTaskKey());
        MulticastCtlMsg msg = newCtx.getMsg();
        MulticastNode sendTo = newCtx.sendTo();
        TaskKey newTaskKey = TaskKey.valueOf(msg.getMsgType(), newCtx.getDeviceId(), msg.getDstSeaId(), sendTo, MsgUtil.getNewSeq());

        MulticastCtlTaskEle newTaskEle = MulticastCtlTaskEle.valueOf(newTaskKey, taskEle.getIsp(), msg);

        List<CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>> consumers
                = CtlMsgTaskFactory.composeConsumer(msg.getMsgType(), true, true, this);
        newTaskEle.addConsumer(consumers);
        multicastService.addCtlMsgTask(newTaskEle);
        multicastService.changeConsumerTryNum(newTaskKey, getConsumerType(), tryNum.get());
    }

    public MulticastCtlMsgType getMsgType() {
        return SelectNodeStrategy.getSelectNodeStrategy(getConsumerType()).getCtlMsgType();
    }

    @Override
    public boolean consumerValid() {
        int maxTryTimes = getMaxTryTimes();
        int validMaxTryTimes = AppConfig.getRoutingPolicy().isCostPerfPolicy() ? (maxTryTimes + 1) : maxTryTimes;
        return validFlag.get() && (tryNum.get() < validMaxTryTimes);
    }

    @Override
    public void invalidConsumer() {
        this.validFlag.set(false);
    }

    public int getMaxTryTimes() {
        return maxTryNum;
    }

    @Override
    public boolean isTryMaxTimes() {
        return tryNum.get() >= getMaxTryTimes();
    }

    @Override
    public void changeTryNum(int tryNum) {
        if (tryNum > 0) {
            this.tryNum.set(tryNum);
        }
    }

    public int getTryNum(){
        return this.tryNum.get();
    }

    public int incrementAndGetTryNum() {
        return tryNum.incrementAndGet();
    }

    public void addSelectedDevice(Set<DeviceId> deviceIds) {
        selectedDevice.addAll(deviceIds);
    }

    public Set<DeviceId> getSelectedDevice(SelectNodeStrategy.SelectType selectType) {
        if (Objects.equals(selectType, SelectNodeStrategy.SelectType.DST_NODE)) {
            return selectedDevice;
        }
        return selectedDevice;
    }

    public Set<DeviceId> getSelectedDevice() {
        return selectedDevice;
    }

    public void addSelectedExtDevice(Set<DeviceId> deviceIds) {
        selectedExtDevice.addAll(deviceIds);
    }

    public Set<DeviceId> getSelectedExtDevice() {
        return selectedExtDevice;
    }

    public void addSelectedDevice(Pair<DeviceNodeInfo, DeviceNodeInfo> selectedNode) {
        DeviceId dstNode = selectedNode.getLeft().getDeviceId();
        DeviceId extNode = selectedNode.getRight().getDeviceId();

        if (Objects.nonNull(dstNode)) {
            this.addSelectedDevice(Set.of(dstNode));
        }
        if (Objects.nonNull(extNode)) {
            this.addSelectedExtDevice(Set.of(extNode));
        }
    }

    public boolean isProcessing() {
        return this.isProcessing.get();
    }

    public void setProcessing(boolean isProcessing) {
        this.isProcessing.set(isProcessing);
    }
}
