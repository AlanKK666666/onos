package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.*;
import nnnmc.seanet.multicast.constant.*;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.MulticastFlowService;
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.RequestMsgTask;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

public class RequestMsgProcessor extends MulticastCtlMsgProcessor {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkParamValid(msgContext)){
            log.error("param is invalid.");
            return Collections.emptyList();
        }

        MulticastCtlMsg msg = msgContext.getMsg();
        if (!msg.checkCustomInfo(CustomInfoType.SOURCE_PE_IP) ||
                !msg.checkCustomInfo(CustomInfoType.ISP)) {
            log.error("custominfo is invalid.");
            return Collections.emptyList();
        }

        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = msgContext.getMsg().getDstSeaId();

        // get source PE
        byte[] sourcePeBytes = MsgUtil.getCustomInfo(msg, CustomInfoType.SOURCE_PE_IP);
        Ip6Address sourcePe = Ip6Address.valueOf(sourcePeBytes);
        // get URL
        byte[] url = MsgUtil.getUrl(msg);
        // get ISP
        byte ispInt = MsgUtil.getIsp(msg);
        Device.ISPType ispType = Device.ISPType.typeOf(ispInt);
        if (log.isInfoEnabled()) {
            log.info("{}, {}, isp:{}, sourcepe:{}, url:{}", deviceId, seaId, ispType, sourcePe, new String(url));
        }

        Optional<Ip6Address> localIp = multicastService.getLocalIp(msgContext.getDeviceId(), ispType);
        if (localIp.isEmpty()) {
            log.warn("cannot find ip for isp:{} {}, please check config", msgContext.getDeviceId(), ispType);
            return Collections.emptyList();
        }

        if (!localIp.get().equals(msg.getExtAddress()) || !localIp.get().equals(msg.getDstIp())) {
            log.warn("device:{},recevied msg's extIP[{}] or dstIP[{}]!=this ip[{}]", msgContext.getDeviceId(), msg.getExtAddress(),
                    msg.getDstIp(), localIp.get());
            return Collections.emptyList();
        }
        boolean littleNode = multicastService.isLittleNode(deviceId);
        List<MsgContext> sendCtx = littleNodeProcessRequest(msgContext, seaIdInfo, littleNode);
        if (CollectionUtils.isNotEmpty(sendCtx)) {
            return sendCtx;
        }

        MulticastSeaIdInfo tempInfo = multicastService.querySeaIdInfo(deviceId, seaId);
        if (Objects.nonNull(tempInfo)) {
            log.warn("{} {} current state {} not null", deviceId, seaId, tempInfo.getMulticastState());
            return dispatchHandler(msgContext, tempInfo);
        }

        // 创建seaIdInfo
        MulticastDownStream downStream = MulticastDownStream.valueOf(msgContext.receiveFrom());
        downStream.setLocalIp(msg.getDstIp());
        MulticastSeaIdInfo newSeaIdInfo = new MulticastSeaIdInfo(deviceId, seaId);
        newSeaIdInfo.setSourcePeIp(sourcePe)
                .setMulticastState(MulticastState.Querying)
                .setUrl(url)
                .setIsp(ispInt)
                .setTreeLevel(0)
                .addDownStream(downStream);

        boolean addResult = multicastService.addSeaIdInfo(newSeaIdInfo);
        if (!addResult) {
            log.warn("add seaIdInfo failed {} {}", deviceId, seaId);
            return Collections.emptyList();
        }

        TaskKey taskKey = TaskKey.valueOf(msgContext.getMsg().getMsgType(), deviceId, seaId,
                msgContext.receiveFrom(), (short) CustomInfoType.SEQ_DEFAULT_VALUE);
        MulticastCtlTaskEle taskEle = MulticastCtlTaskEle.valueOf(taskKey, ispType, msgContext.getMsg());
        RequestMsgTask consumer = new RequestMsgTask(taskEle);
        multicastService.querySeaId(deviceId, seaId, consumer);
        log.trace("request msg,query {} {}", deviceId, seaId);
        return Collections.emptyList();
    }

    private List<MsgContext> littleNodeProcessRequest(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo, boolean littleNode) {
        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = msgContext.getMsg().getDstSeaId();
        if (littleNode && !checkLoadRate(msgContext)) {
            MulticastState multicastState = Objects.isNull(seaIdInfo) ? MulticastState.NULL : seaIdInfo.getMulticastState();
            log.warn("{} {} receive Request when {}, little node load level is heavier than {}",
                    deviceId, seaId, multicastState, AppConfig.getLittleNodeRequestRate());

            MsgContext sendCtx = getGraftCtx(msgContext, seaIdInfo, MulticastCtlMsgType.GRAFT_FAILED);
            multicastService.sendMulticastMsg(sendCtx, seaIdInfo);
            return Collections.singletonList(sendCtx);
        }
        return Collections.emptyList();
    }

    private boolean checkLoadRate(MsgContext msgContext) {
        Optional<Pair<AppConfig.LoadLevel, Float>> loadLevel = multicastService.getLoadLevel(msgContext.getDeviceId());
        log.debug("{} {}", msgContext.getDeviceId(), loadLevel);
        return loadLevel.map(load -> load.getValue() <= AppConfig.getLittleNodeRequestRate())
                .orElse(false);
    }

    @Override
    public List<MsgContext> whenQuerying(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        log.warn("{} {} state is Querying,no action.", seaIdInfo.getDeviceId(), seaIdInfo.getSeaId());
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenQueried(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = msgContext.getMsg().getDstSeaId();
        if (!checkMsg(msgContext, seaIdInfo)) {
            multicastService.removeSeaIdInfo(deviceId, seaId);
            return Collections.emptyList();
        }

        MulticastCtlMsg msg = msgContext.getMsg();

        MsgContext newMsgContext;
        // 基础路由
        if (AppConfig.getRoutingPolicy().isBaseRoutingPolicy()) {
            log.info("selectPEByBaseRoute");
            Pair<Pair<DeviceNodeInfo, DeviceNodeInfo>, MulticastCtlMsgType> selectedPE = selectPEByBaseRoute(deviceId, seaIdInfo);

            if (Objects.isNull(selectedPE)) {
                log.error("no availiable pe {},{}", deviceId, seaId);
                multicastService.removeSeaIdInfo(deviceId, seaId);
                String deviceDesc = multicastService.getDeviceDesc(deviceId);
                multicastService.sendAlarm(MulticastAlarmType.JOIN_ERROR,
                        AlarmInfo.AlarmLevel.CRITICAL,
                        "deviceId=" + deviceDesc + " seaId=" + seaIdInfo.getSeaId().getSeaIdStr()
                                + " cannot find littlenodes while selecting PE by costPerformance");
                return Collections.emptyList();
            }

            newMsgContext = getJoinMsg(deviceId, msg.getDstIp(),
                    selectedPE.getLeft().getLeft().getIp6Address(), selectedPE.getLeft().getRight().getIp6Address(),
                    msg, seaIdInfo, selectedPE.getRight());
        } else {
            // 性价比预先
            log.trace("{} {} selectPEByCostPerformance", deviceId, seaId);
            newMsgContext = multicastService.selectNodeInAllStrategy(msgContext, seaIdInfo);
        }

        if (Objects.isNull(newMsgContext)) {
            log.error("no availiable pe {},{}", deviceId, seaId);
            multicastService.removeSeaIdInfo(deviceId, seaId);
            return Collections.emptyList();
        }

        MulticastSeaIdInfo querySeaIdInfo = multicastService.querySeaIdInfo(deviceId, seaId);
        log.debug("querySeaIdInfo:{}", querySeaIdInfo);
        if (Objects.isNull(querySeaIdInfo)) {
            log.warn("current seaIdInfo({},{}) is null", deviceId, seaId);
            return Collections.emptyList();
        }

        multicastService.sendMulticastMsg(newMsgContext, seaIdInfo);
        if (log.isDebugEnabled()) {
            log.debug("sendjoin({},{}) dstaddr:{},msgtype:{},seqNum:{}", deviceId, seaId,
                    newMsgContext.getMsg().getDstIp(), newMsgContext.getMsg().getMsgType(),
                    MsgUtil.getSeqNum(newMsgContext.getMsg()));
        }
        return Collections.singletonList(newMsgContext);
    }

    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkMsg(msgContext, seaIdInfo)) {
            return Collections.emptyList();
        }

        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = msgContext.getMsg().getDstSeaId();

        boolean littleNode = multicastService.isLittleNode(seaIdInfo.getDeviceId());

        List<MsgContext> sendCtx = littleNodeProcessRequest(msgContext, seaIdInfo, littleNode);
        if (CollectionUtils.isNotEmpty(sendCtx)) {
            return sendCtx;
        }

        // 设置状态
        multicastService.updateMulticastState(deviceId, seaId, MulticastState.Querying, seaIdInfo.getMulticastState());
        // 添加下游
        addDownstream(msgContext, seaIdInfo, littleNode);

        // 发起解析
        TaskKey taskKey = TaskKey.valueOf(msgContext.getMsg().getMsgType(), deviceId, seaId,
                msgContext.receiveFrom(), (short) CustomInfoType.SEQ_DEFAULT_VALUE);
        MulticastCtlTaskEle taskEle = MulticastCtlTaskEle.valueOf(taskKey, seaIdInfo.getIsp(), msgContext.getMsg());
        RequestMsgTask consumer = new RequestMsgTask(taskEle);
        multicastService.querySeaId(deviceId, seaId, consumer);
        log.debug("request msg when idle,query {} {}", deviceId, seaId);
        return Collections.emptyList();
    }

    private void addDownstream(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo, boolean isLittleNode) {
        MulticastState multicastState = seaIdInfo.getMulticastState();
        MulticastState.DownStreamState downStreamState = multicastState.isSuccess()
                ? MulticastState.DownStreamState.SEND_GRAFT_OK : MulticastState.DownStreamState.IDLE;
        MulticastDownStream downStream = MulticastDownStream.valueOf(msgContext.receiveFrom(), downStreamState);
        downStream.setLocalIp(msgContext.getMsg().getDstIp());

        multicastService.addDownStream(msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId(), downStream);

        if (multicastState.isSuccess() && !isLittleNode) {
            // 更新表项
            multicastService.addOrRemoveData1Entry(MulticastFlowService.Command.UPDATE, msgContext.getDeviceId(), seaIdInfo);
        }
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkMsg(msgContext, seaIdInfo)) {
            return Collections.emptyList();
        }
        boolean littleNode = multicastService.isLittleNode(seaIdInfo.getDeviceId());

        List<MsgContext> sendCtx = littleNodeProcessRequest(msgContext, seaIdInfo, littleNode);
        if (CollectionUtils.isNotEmpty(sendCtx)) {
            return sendCtx;
        }

        // 添加下游
        addDownstream(msgContext, seaIdInfo, littleNode);
        return Collections.emptyList();
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkMsg(msgContext, seaIdInfo)) {
            return Collections.emptyList();
        }
        boolean littleNode = multicastService.isLittleNode(seaIdInfo.getDeviceId());

        List<MsgContext> sendCtx = littleNodeProcessRequest(msgContext, seaIdInfo, littleNode);
        if (CollectionUtils.isNotEmpty(sendCtx)) {
            return sendCtx;
        }

        // 添加下游 更新表项
        addDownstream(msgContext, seaIdInfo, littleNode);

        // 上游节点是小节点，给网关发送graft-ok
        boolean fromLittleNode = multicastService.isLittleNode(msgContext.getDeviceId(), seaIdInfo.getUpStreamNode().getIpValue());
        if (littleNode || fromLittleNode) {
            MsgContext msgGraftOKContext = getGraftCtx(msgContext, seaIdInfo, MulticastCtlMsgType.GRAFT_OK);
            if (fromLittleNode && !littleNode) {
                msgGraftOKContext.getMsg().setSrcIp(seaIdInfo.getUpStreamNode().getIpValue());
            }
            multicastService.sendMulticastMsg(msgGraftOKContext, seaIdInfo);
            log.info("{} {},send graft ok to port:{}", msgContext.getDeviceId(), seaIdInfo.getSeaId(), msgContext.receiveFrom().getPortValue());
            return Collections.singletonList(msgGraftOKContext);
        }
        return Collections.emptyList();
    }

    private boolean checkMsg(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        boolean paramValid;
        if (Objects.isNull(seaIdInfo)) {
            paramValid = checkParamValid(msgContext);
        } else {
            paramValid = checkParamValid(msgContext, seaIdInfo);
        }
        if (!paramValid) {
            log.error("param is invalid.");
            return false;
        }

        MulticastCtlMsg msg = msgContext.getMsg();

        if (!msg.checkCustomInfo(CustomInfoType.SOURCE_PE_IP) ||
                !msg.checkCustomInfo(CustomInfoType.ISP)) {
            log.error("custominfo is invalid.");
            return false;
        }
        Device.ISPType ispType;
        if (Objects.nonNull(seaIdInfo) && seaIdInfo.getMulticastState().isResolve()) {
            ispType = seaIdInfo.getIsp();
        } else {
            byte isp = MsgUtil.getIsp(msg);
            ispType = Device.ISPType.typeOf(isp);
        }
        DeviceId deviceId = msgContext.getDeviceId();
        SeaId seaId = msg.getDstSeaId();

        Optional<Ip6Address> localIp = multicastService.getLocalIp(deviceId, ispType);
        if (localIp.isEmpty()) {
            log.warn("cannot find ip for isp:{} {}, please check config", deviceId, ispType);
            return false;
        }

        if (!localIp.get().equals(msg.getExtAddress()) || !localIp.get().equals(msg.getDstIp())) {
            log.warn("device:{},recevied msg's extIP[{}] or dstIP[{}]!=this ip[{}]", deviceId, msg.getExtAddress(),
                    msg.getDstIp().toString(), localIp.get());
            return false;
        }

        MulticastSeaIdInfo currentSeaIdInfo = multicastService.querySeaIdInfo(deviceId, seaId);
        if (Objects.nonNull(currentSeaIdInfo) && !Objects.equals(currentSeaIdInfo.getMulticastState(), MulticastState.Queried)
                && seaIdInfo.containsDownStream(msgContext.receiveFrom())) {
            log.warn("deviceid:{},current seaId({}) has this downStream:{}, ignore", deviceId, seaId, msgContext.receiveFrom());
            return false;
        }
        return true;
    }


    public MsgContext getJoinMsg(DeviceId deviceId, Ip6Address srcAddr, Ip6Address dstAddr, Ip6Address extAddr, MulticastCtlMsg oldMsg, MulticastSeaIdInfo seaIdInfo, MulticastCtlMsgType msgType) {
        MulticastCtlMsg newMsg = oldMsg.clone()
                .setSrcIp(srcAddr)
                .setDstIp(dstAddr)
                .setMsgType(msgType)
                .removeCustomInfo(CustomInfoType.SOURCE_PE_IP);

        // extAddr
        newMsg.setExtAddress(extAddr);

        // cluster
        newMsg.addCustomInfo(MsgUtil.CLUSTER_OUT);

        // join direct or indirect
        newMsg.addCustomInfo(MsgUtil.getCustomInfoFor(msgType));

        //SEQ
        newMsg.addCustomInfo(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes());

        MulticastNode sendTo = MulticastNode.valueOf(dstAddr);
        newMsg.setSrcIp(srcAddr);
        newMsg.setDstIp(dstAddr);
        return MsgContext.createContext(deviceId, newMsg, sendTo);
    }

    private MsgContext getGraftCtx(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo, MulticastCtlMsgType graftType) {
        MsgContext sendCtx = msgContext.reverseContext(graftType);
        sendCtx.getMsg().clearCustomInfo()
                .addCustomInfo(MsgUtil.getCustomInfoFor(graftType));

        return sendCtx;
    }

    // 基础路由
    // 返回:<<dstip,extip>,ctlmsgtype>
    public Pair<Pair<DeviceNodeInfo, DeviceNodeInfo>, MulticastCtlMsgType> selectPEByBaseRoute(DeviceId deviceId, MulticastSeaIdInfo seaIdInfo) {
        log.info("{{},{}", seaIdInfo.getIsp(), seaIdInfo.getSeaId());
        // find in seaid nodes
        Set<DeviceId> dstNodes = multicastService.getSEAIDNodes(deviceId, seaIdInfo.getSeaId(), seaIdInfo.getIsp());

        DeviceNodeInfo sourceNode = getNodeInfo(seaIdInfo.getSourcePeIp(), seaIdInfo);

        // no seaid nodes,find source pe
        if (dstNodes.isEmpty()) {
            log.warn("cannot find seaid node, isp:{},select source pe:{}", seaIdInfo.getIsp(), seaIdInfo.getSourcePeIp().getIp6Address());
            return Pair.of(Pair.of(sourceNode, sourceNode), MulticastCtlMsgType.JOIN_DIRECT);
        }

        // select 0 in seaid nodes
        int randomIndex = new Random().nextInt(dstNodes.size());
        Iterator<DeviceId> iterator = dstNodes.iterator();
        int currentIndex = 0;
        DeviceId dstNode = null;

        while (iterator.hasNext()) {
            DeviceId element = iterator.next();
            if (currentIndex == randomIndex) {
                dstNode = element;
                break;
            }
            currentIndex++;
        }

        log.info("{},{},selectpe:{}", seaIdInfo.getIsp(), seaIdInfo.getSeaId(), dstNode);
        Optional<Ip6Address> localAddr = multicastService.getLocalIp(dstNode, seaIdInfo.getIsp());
        if (localAddr.isEmpty()) {
            log.warn("cannot find ip for isp:{}, {}", seaIdInfo.getIsp(), dstNode);
            return Pair.of(Pair.of(sourceNode, sourceNode), MulticastCtlMsgType.JOIN_DIRECT);
        }
        DeviceNodeInfo nodeInfo = getNodeInfo(localAddr.get(), seaIdInfo);
        return Pair.of(Pair.of(nodeInfo, nodeInfo), MulticastCtlMsgType.JOIN_DIRECT);
    }

    private static DeviceNodeInfo getNodeInfo(Ip6Address ip6Address, MulticastSeaIdInfo seaIdInfo) {
        return DeviceNodeInfo.infoBuilder()
                .ip6Address(ip6Address)
                .ispType(seaIdInfo.getIsp())
                .build();
    }

}
