package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.SelectNodeStrategy;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.task.consumer.*;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class ReselectNodeSeaepTask implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(ReselectNodeSeaepTask.class);

    private MulticastService multicastService;
    private MulticastCtlTaskEle taskEle;
    private ReselectNodeConsumer consumer;

    private ReselectNodeSeaepTask() {
    }

    public ReselectNodeSeaepTask(MulticastService multicastService,MulticastCtlTaskEle taskEle, ReselectNodeConsumer consumer) {
        this.multicastService = multicastService;
        this.taskEle = taskEle;
        this.consumer = consumer;
    }

    /*
      1. 判断是否已经大于最大重试次数，
        a. 否：Consumer为当前Consumer
        b. 是：Consumer为新建下一个策略的Consumer
      2. 选节点（Consumer为上面得到的Consumer）：
      3. 选到了：发消息
      4. 没选到：看是否还有后续策略。
        a. 是：删除当前任务，新建任务，策略为上面得到的Consumer的下一个策略
        b. 否：将传入的Consumer置为invalid（由定时器执行后续动作：failedConsumer）
      5. 将传入的Consumer状态设置为IDLE
     */
    @Override
    public void run() {
        log.debug("this consumer({}), try num:{}, task:{}", consumer.getConsumerType(), consumer.getTryNum(), taskEle);

        reselectNode();

        consumer.setProcessing(false);
    }

    private void reselectNode() {
        SelectNodeStrategy currentStrategy = SelectNodeStrategy.getSelectNodeStrategy(consumer.getConsumerType());
        ReselectNodeConsumer currentConsumer = consumer;

        boolean littleNode = multicastService.isLittleNode(taskEle.getTaskKey().getDeviceId());
        LinkedList<SelectNodeStrategy> selectNodeStrategies = AppConfig.getSelectNodeStrategies(littleNode);
        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(taskEle.getTaskKey().getDeviceId(),
                taskEle.getMsg().getDstSeaId());
        if (Objects.isNull(seaIdInfo)) {
            log.warn("cannot find current stream {} {} info, ignore",
                    taskEle.getTaskKey().getDeviceId(), taskEle.getTaskKey().getSeaId());
            currentConsumer.invalidConsumer();
            return;
        }
        DeviceId deviceId = seaIdInfo.getDeviceId();

        boolean isNewStrategy = false;
        int currentStrategyIndex = selectNodeStrategies.indexOf(currentStrategy);
        if (currentStrategyIndex == -1) {
            invalidConsumer();
            return;
        }
        for (int i = currentStrategyIndex; i < selectNodeStrategies.size(); i++) {
            SelectNodeStrategy strategy = selectNodeStrategies.get(i);

            if (strategy.equals(currentStrategy)) {
                // 1. 判断是否已经大于最大重试次数，
                //   b. 是：Consumer为新建下一个策略的Consumer
                if (currentConsumer.isTryMaxTimes()) {
                    isNewStrategy = true;
                    continue;
                }
            }

            /*
            4. 没选到：看是否还有后续策略。
                a. 是：删除当前任务，新建任务，策略为上面得到的Consumer的下一个策略
            */
            if (isNewStrategy) {
                currentConsumer.invalidConsumer();
                currentConsumer = CtlMsgTaskFactory.getReselectNodeConsumer(strategy);
                if (Objects.isNull(currentConsumer)) {
                    continue;
                }
                log.info("{} ,{}, change select strategy:{}, max{}",
                        deviceId, seaIdInfo.getSeaId(), strategy, currentConsumer.getMaxTryTimes());
            }
            /*
              2. 选节点（Consumer为上面得到的Consumer）：
              3. 选到了：发消息
             */
            Pair<DeviceNodeInfo, DeviceNodeInfo> selectedNode = multicastService.selectNode(seaIdInfo, currentConsumer);
            if (Objects.isNull(selectedNode)) {
                // 下一个策略
                isNewStrategy = true;
                continue;
            }
            MsgContext newMsgContext = getMsgContext(seaIdInfo, strategy, selectedNode, taskEle.getMsg().getSrcIp());

            log.info("{}, {}, seqNum:{}, currentStrategy:{}, try {}, reselect pe:({},{}), ({},{})",
                    deviceId, seaIdInfo.getSeaId(), MsgUtil.getSeqNum(newMsgContext.getMsg()), currentStrategy, consumer.getTryNum(),
                    selectedNode.getLeft().getDeviceId(), selectedNode.getLeft().getIp6Address(),
                    selectedNode.getRight().getDeviceId(), selectedNode.getRight().getIp6Address());

            // 删除旧的consumer
            multicastService.invalidTask(taskEle.getTaskKey());

            // 创建task
            MulticastCtlTaskEle newTaskEle = getCtlTask(currentConsumer, seaIdInfo, newMsgContext);

            // 增加新的task
            multicastService.addCtlMsgTask(newTaskEle);

            // 发送消息
            multicastService.sendMulticastMsg(newMsgContext, seaIdInfo);
            return;
        }
        invalidConsumer();
    }

    private void invalidConsumer() {
        /*
        4. 没选到：看是否还有后续策略。
        b. 否：将传入的Consumer置为invalid（由定时器执行后续动作：failedConsumer）
        */
        log.warn("cannot find pe in all strategies {} {}",
                taskEle.getTaskKey().getDeviceId(), taskEle.getTaskKey().getSeaId());
        consumer.invalidConsumer();
    }

    private static MulticastCtlTaskEle getCtlTask(ReselectNodeConsumer currentConsumer, MulticastSeaIdInfo seaIdInfo, MsgContext newMsgContext) {
        DeviceId deviceId = seaIdInfo.getDeviceId();
        MulticastCtlMsgType msgType = newMsgContext.getMsg().getMsgType();
        int seqNum = MsgUtil.getSeqNum(newMsgContext.getMsg());

        TaskKey newTaskKey = TaskKey.valueOf(msgType, deviceId, seaIdInfo.getSeaId(), newMsgContext.sendTo(), seqNum);
        MulticastCtlTaskEle newTaskEle = MulticastCtlTaskEle.valueOf(newTaskKey, seaIdInfo.getIsp(), newMsgContext.getMsg());
        List<CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>> consumers = CtlMsgTaskFactory.composeConsumer(msgType,
                true, true, currentConsumer);
        newTaskEle.addConsumer(consumers);
        return newTaskEle;
    }

    public static MsgContext getMsgContext(MulticastSeaIdInfo seaIdInfo, SelectNodeStrategy strategy,
                                           Pair<DeviceNodeInfo, DeviceNodeInfo> selectedNode, Ip6Address localIp) {
        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();

        Ip6Address dstIp = selectedNode.getLeft().getIp6Address();
        Ip6Address extAddr = selectedNode.getRight().getIp6Address();
        MulticastCtlMsgType msgType = strategy.getCtlMsgType();


        MulticastCtlMsg newMsg = MulticastCtlMsg.buildMsg(msgType, seaId, localIp, dstIp, extAddr);
        // custom info
        newMsg.addCustomInfo(MsgUtil.CLUSTER_OUT)
                .addCustomInfo(MsgUtil.getCustomInfoFor(msgType))
                .addCustomInfo(CustomInfoType.URL, seaIdInfo.getUrl())
                .addCustomInfo(CustomInfoType.ISP, (byte) seaIdInfo.getIsp().ordinal())
                .addCustomInfo(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes());

        MulticastNode sendTo = MulticastNode.valueOf(dstIp);
        newMsg.setSrcIp(localIp);
        newMsg.setDstIp(dstIp);
        return MsgContext.createContext(deviceId, newMsg, sendTo);
    }
}
