package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.SelectNodeStrategy;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;
import nnnmc.seanet.multicast.task.consumer.GraftFailedConsumer;
import nnnmc.seanet.multicast.task.consumer.JoinDirectConsumer;
import nnnmc.seanet.multicast.task.consumer.JoinIndirectConsumer;
import nnnmc.seanet.multicast.task.consumer.JoinIndirectSourceConsumer;
import nnnmc.seanet.multicast.task.consumer.JoinSourceConsumer;
import nnnmc.seanet.multicast.task.consumer.LittleNodeRequestConsumer;
import nnnmc.seanet.multicast.task.consumer.ReselectNodeConsumer;
import nnnmc.seanet.multicast.task.consumer.ResendConsumer;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class CtlMsgTaskFactory {
    private static final Logger log = LoggerFactory.getLogger(CtlMsgTaskFactory.class);

    public static Pair<MsgContext, DeviceNodeInfo> getMsgContext(MulticastService multicastService, MulticastCtlTaskEle taskEle,
                                                                 DeviceId... excludeDevice) {
        Optional<DeviceNodeInfo> dstNodeOpt = Optional.empty();
        boolean findHaveStream = findLittleType(taskEle.getMsg().getMsgType());

        dstNodeOpt = getNodeLoad(multicastService, taskEle, findHaveStream, excludeDevice);

        if (dstNodeOpt.isEmpty() || dstNodeOpt.get().getIp6Address().isZero()) {
            log.warn("cannot find node, isp:{}, msgType:{}, excludeDevice:{}",
                    taskEle.getIsp(), taskEle.getMsg().getMsgType(), Arrays.toString(excludeDevice));
            return null;
        }
        DeviceNodeInfo dstNode = dstNodeOpt.get();
        if (Objects.equals(dstNode.getLoadLevel(), AppConfig.LoadLevel.REJECT)) {
            log.warn("the littleNode load is too heavy, isp:{}, ip:{}, loadValue:{}",
                    taskEle.getIsp(), dstNode.getIp6Address(), dstNode.getUpBandwidthLoadRate());
            return null;
        }
        log.info("select device:{} {}", dstNode.getDeviceId(), dstNode.getIp6Address());

        MulticastCtlMsg newMsg = taskEle.getMsg().clone()
                .setDstIp(dstNode.getIp6Address())
                .setMsgType(taskEle.getMsg().getMsgType())
                .removeCustomInfo(CustomInfoType.DIRECT_FLAG)
                .removeCustomInfo(CustomInfoType.GRAFT_FLAG);

        if (taskEle.getMsg().getMsgType().isDirectJoin()) {
            newMsg.setExtAddress(dstNode.getIp6Address());
        }

        MsgContext context = MsgContext.createContext(taskEle.getTaskKey().getDeviceId(), newMsg,
                MulticastNode.valueOf(dstNode.getIp6Address()));
        return Pair.of(context, dstNode);
    }

    private static Optional<DeviceNodeInfo> getNodeLoad(MulticastService multicastService, MulticastCtlTaskEle taskEle, boolean findHaveStream, DeviceId[] excludeDevice) {
        Optional<DeviceNodeInfo> dstNodeOpt;
        SeaId seaId = taskEle.getTaskKey().getSeaId();

        // 基础理由
        Set<DeviceId> dstNodes = multicastService.getSEAIDNodes(taskEle.getTaskKey().getDeviceId(), seaId, taskEle.getIsp());
        if (CollectionUtils.isEmpty(dstNodes)) {
            return Optional.empty();
        }
        dstNodes.removeAll(Set.of(excludeDevice));
        if (CollectionUtils.isEmpty(dstNodes)) {
            return Optional.empty();
        }
        DeviceId deviceId = (DeviceId) dstNodes.toArray()[0];
        Optional<Ip6Address> dstIp = multicastService.getLocalIp(deviceId, taskEle.getIsp());
        if (dstIp.isEmpty()) {
            log.info("cannot find ip for isp:{}, {}}", taskEle.getIsp(), deviceId);
            return Optional.empty();
        }
        DeviceNodeInfo nodeInfo = DeviceNodeInfo.infoBuilder()
                .ip6Address(dstIp.get())
                .deviceId(deviceId)
                .build();
        dstNodeOpt = Optional.of(nodeInfo);
        return dstNodeOpt;
    }

    public static List<CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>>
    composeConsumer(MulticastCtlMsgType msgType, boolean isEdgeProvider, boolean reselectNode,
                    CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>... joinConsumers) {
        List<CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>> result = new ArrayList<>();
        if (Objects.isNull(msgType)) {
            log.error("param invalid");
            return result;
        }
        if (!msgType.needReplayAck()) {
            log.info("this msg type:{} dont create consumer", msgType);
            return result;
        }
        result.add(new ResendConsumer());

        if (!msgType.needReplayGraftFailed()) {
            return result;
        }

        boolean isCostPerf = AppConfig.getRoutingPolicy().isCostPerfPolicy();

        if (isEdgeProvider && reselectNode) {
            if (isCostPerf) {
                Arrays.stream(joinConsumers)
                        .forEach(joinConsumer -> {
                            result.add(joinConsumer);
                        });
            } else {
                // 基础路由
                result.add(new JoinDirectConsumer());
            }
        }

        if (msgType.needReplayGraftFailed()) {
            result.add(new GraftFailedConsumer());
        }
        log.debug("create {} {}", msgType, result);
        return result;
    }

    private static boolean findLittleType(MulticastCtlMsgType msgType) {
        return msgType.isDirectJoin();
    }

    public static ReselectNodeConsumer getReselectNodeConsumer(SelectNodeStrategy strategy) {
        CtlMsgTaskConsumer.Type consumerType = strategy.getConsumerType();
        ReselectNodeConsumer result = null;
        if (consumerType.equals(CtlMsgTaskConsumer.Type.JOIN_DIRECT)) {
            result = new JoinDirectConsumer();
        } else if (consumerType.equals(CtlMsgTaskConsumer.Type.JOIN_INDIRECT)) {
            result = new JoinIndirectConsumer();
        } else if (consumerType.equals(CtlMsgTaskConsumer.Type.JOIN_INDIRECT_SOURCE)) {
            result = new JoinIndirectSourceConsumer();
        } else if (consumerType.equals(CtlMsgTaskConsumer.Type.SOURCE)) {
            result = new JoinSourceConsumer();
        } else if (Objects.equals(consumerType, CtlMsgTaskConsumer.Type.LITTLE_NODE_REQUEST)) {
            result = new LittleNodeRequestConsumer();
        }
        return result;
    }
}
