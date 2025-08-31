package nnnmc.seanet.multicast.service.impl;

import com.google.common.collect.Sets;
import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.BandwidthStats;
import nnnmc.seanet.multicast.bean.DefaultNodeInfo;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.*;
import nnnmc.seanet.multicast.dao.MulticastDao;
import nnnmc.seanet.multicast.dao.MulticastLittleNodeDao;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.dao.impl.MulticastLittleNodeDaoImpl;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.IdpHeader;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.seaep.SeaepMsgTask;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastFlowService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.chain.NodeFilter;
import nnnmc.seanet.multicast.service.chain.NodeFilterChain;
import nnnmc.seanet.multicast.service.chain.NodeFilterContext;
import nnnmc.seanet.multicast.task.BulkWriteDataTask;
import nnnmc.seanet.multicast.task.CalculateLittleNodeBandwidthTask;
import nnnmc.seanet.multicast.task.CtlMsgTaskFactory;
import nnnmc.seanet.multicast.task.MulticastCtlTask;
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.MulticastHeartBeatTask;
import nnnmc.seanet.multicast.task.QueryLittleNodeTask;
import nnnmc.seanet.multicast.task.ReselectNodeSeaepTask;
import nnnmc.seanet.multicast.task.SeaepFailedMsgTask;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;
import nnnmc.seanet.multicast.task.consumer.ReselectNodeConsumer;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.Province;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.DefaultLoad;
import org.onosproject.net.statistic.Load;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionTreatment;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.TaskPriority;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static nnnmc.seanet.multicast.service.MulticastFlowService.PACKETMETADATA_NXT_IP;
import static nnnmc.seanet.multicast.service.MulticastFlowService.PACKETMETADATA_NXT_IP_LEN;

public class MulticastServiceImpl implements MulticastService {
    private static final Logger log = LoggerFactory.getLogger(MulticastServiceImpl.class);

    private DeviceService deviceService;
    private InterfaceService interfaceService;
    private PacketService packetService;
    private MulticastDao multicastDao;
    private MulticastFlowService multicastFlowService;
    private SeaepService seaepService;
    private TaskExecuteService taskExecuteService;
    private ApplicationAlarmService applicationAlarmService;
    protected PortStatisticsService portStatisticsService;
    protected MulticastLittleNodeDao multicastLittleNodeDao = MulticastLittleNodeDaoImpl.getInstance();

    private final Map<TaskKey, MulticastCtlTaskEle> ctlMsgTaskMap = new ConcurrentHashMap<>();
    private final Set<DeviceId> availableDevices = ConcurrentHashMap.newKeySet();

    private final List<Pair<Runnable, TimerTask>> taskList = new CopyOnWriteArrayList<>();

    private MulticastServiceImpl() {
    }

    private static class SingleTonHolder {
        private static final MulticastServiceImpl INSTANCE = new MulticastServiceImpl();
    }

    public static MulticastService init(DeviceService deviceService, InterfaceService interfaceService,
                                        PacketService packetService, FlowRuleService flowRuleService,
                                        FlowTableIndexService flowTableIndexService, MulticastDao multicastDao,
                                        SeaepService seaepService, TaskExecuteService taskExecuteService,
                                        ApplicationAlarmService applicationAlarmService, PortStatisticsService portStatisticsService) {
        SingleTonHolder.INSTANCE.deviceService = deviceService;
        SingleTonHolder.INSTANCE.interfaceService = interfaceService;
        SingleTonHolder.INSTANCE.packetService = packetService;
        SingleTonHolder.INSTANCE.multicastDao = multicastDao;
        SingleTonHolder.INSTANCE.multicastFlowService = new MulticastFlowServiceImpl(flowRuleService, flowTableIndexService);
        SingleTonHolder.INSTANCE.seaepService = seaepService;
        SingleTonHolder.INSTANCE.taskExecuteService = taskExecuteService;
        SingleTonHolder.INSTANCE.applicationAlarmService = applicationAlarmService;
        SingleTonHolder.INSTANCE.portStatisticsService = portStatisticsService;
        return getInstance();
    }

    public static MulticastServiceImpl getInstance() {
        return SingleTonHolder.INSTANCE;
    }

    @Override
    public void updateDevice(DeviceId deviceId, boolean online) {
        boolean isMaster = ClusterHelper.checkPofAndMaster(deviceId);
        log.warn("deviceId:{},online:{},master:{}", deviceId, online, isMaster);
        if (online) {
            if (isMaster) {
                availableDevices.add(deviceId);
                // 设备上线时，先清表项，避免之前控制器残留
                multicastFlowService.removeTable2ByDevice(deviceId);
                log.info("{} clear table2 indexMap", deviceId);
            }
            log.info("current device:{}", availableDevices);
            if (isLittleNode(deviceId)) {
                QueryLittleNodeTask queryLittleNodeTask = new QueryLittleNodeTask(this, seaepService);
                queryLittleNodeTask.run();
            }
        } else {
            boolean singleNode = ClusterHelper.isSingleNode();
            if (singleNode || ClusterHelper.offline(deviceId)) {
                // 在整个集群中下线了，删除表项
                if (singleNode || ClusterHelper.isMasterOrLeader(deviceId)) {
                    // offline
                    removeAllEntries(deviceId);
                    // 删除解析
                    unregisterSeaId(deviceId);
                }
            } else {
                // 只在本节点下线，但是集群中的其他节点是master，就只用删除本节点中的缓存
                this.removeSeaIdInfoCache(deviceId);
            }
            // 删除设备的带宽信息
            removeNodeInfo(deviceId);
            // 删除异常重试的定时任务
            removeConsumer(deviceId);
            availableDevices.remove(deviceId);
            log.info("current device:{}", availableDevices);
        }
    }

    @Override
    public Set<DeviceId> getAvailableDevices(boolean includeLittleNodes, boolean includeSource) {
        Predicate<DeviceId> filter = deviceId -> true;
        if (!includeLittleNodes && !includeSource) {
            filter = deviceId -> !isLittleNode(deviceId) && !isSourcePe(deviceId);
        } else if (!includeLittleNodes) {
            filter = deviceId -> !isLittleNode(deviceId);
        } else if (!includeSource) {
            filter = deviceId -> !isSourcePe(deviceId);
        }
        return availableDevices.stream()
                .filter(filter)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isDeviceReady(DeviceId deviceId) {
        if (Objects.isNull(deviceId)) {
            return false;
        }
        boolean available = deviceService.isAvailable(deviceId);
        if (!available) {
            log.warn("device {} is unavailable", deviceId);
            return false;
        }
        Device device = deviceService.getDevice(deviceId);
        return Objects.nonNull(device) && device.isTableReady();
    }

    private void unregisterSeaId(DeviceId deviceId) {
        if (!isLittleNode(deviceId)) {
            return;
        }
        Set<Ip6Address> localIps = getLocalIps(deviceId);
        if (CollectionUtils.isEmpty(localIps)) {
            log.info("{} this device dont have ip", deviceId);
            return;
        }

        Collection<MulticastSeaIdInfo> seaIdInfos = multicastDao.queryAllSeaIdInfo(deviceId);
        if (CollectionUtils.isEmpty(seaIdInfos)) {
            log.info("{} this device dont have seaId", deviceId);
            return;
        }
        log.info("{} unregisterIps:{}", deviceId, Arrays.toString(localIps.toArray()));
        for (MulticastSeaIdInfo seaIdInfo : seaIdInfos) {
            localIps.forEach(ip6Address -> unregisterSeaId(deviceId, seaIdInfo.getSeaId(), ip6Address));
        }
    }

    private void addNodeInfo(DeviceId deviceId, DeviceNodeInfo deviceNodeInfo) {
        multicastLittleNodeDao.addNodeInfo(deviceId, deviceNodeInfo);
    }

    private void removeNodeInfo(DeviceId deviceId) {
        multicastLittleNodeDao.removeNodeInfo(deviceId);
    }

    @Override
    public void removeNodeInfo() {
        multicastLittleNodeDao.removeNodeInfo();
    }

    @Override
    public void resetLittleNodeWeight() {
        multicastLittleNodeDao.resetLittleNodeWeight();
    }

    @Override
    public Map<TaskKey, MulticastCtlTaskEle> getAllCtlMsgTask() {
        return ctlMsgTaskMap;
    }

    @Override
    public void replayAck(MsgContext msgContext) {
        if (Objects.isNull(msgContext) || Objects.isNull(msgContext.getMsg())
                || Objects.isNull(msgContext.getMsg().getMsgType())) {
            log.error("param invalid");
            return;
        }
        MulticastCtlMsgType ackMsgType = msgContext.getMsg().getMsgType().getAckMsgType();
        log.debug("{} {} get ackMsg Type:{}", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId(), ackMsgType);
        MsgContext newCtx = msgContext.reverseContext(ackMsgType);
        newCtx.getMsg().clearCustomInfo();
        if(!msgContext.receiveFrom().isPort() && MsgUtil.needAddSEQ(newCtx.getMsg().getMsgType())){
            int seqNum = MsgUtil.getSeqNum(msgContext.getMsg());
            if (!MsgUtil.isDefaultSeq(seqNum)) {
                log.debug("{} {} get ackMsg Type:{} seqNum:{}", msgContext.getDeviceId(), msgContext.getMsg().getDstSeaId(), ackMsgType, seqNum);
                newCtx.getMsg().addCustomInfo(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(seqNum));
            } else if(AppConfig.getCheckSeqNum()){
                log.error("{} has no seq num,cannot send ack", msgContext.getMsg().getMsgType());
                return;
            }
        }
        sendMulticastMsg(newCtx, null);
    }

    @Override
    public boolean addCtlMsgTask(List<MsgContext> msgContext, MsgContext receiveContext) {
        // 构造定时任务
        if (CollectionUtils.isEmpty(msgContext)) {
            return false;
        }
        for (MsgContext ctx : msgContext) {
            if (!needCreateTask(receiveContext, ctx)) {
                continue;
            }
            MulticastCtlMsg msg = ctx.getMsg();
            boolean isPruneMsg = msg.getMsgType().isPrune();
            MulticastSeaIdInfo seaIdInfo = null;
            if (!isPruneMsg) {
                seaIdInfo = this.querySeaIdInfo(ctx.getDeviceId(), msg.getDstSeaId());
            }
            if (Objects.isNull(seaIdInfo) && !isPruneMsg && !msg.getMsgType().isGraftFailed()) {
                log.warn("{} {} seaIdInfo is null, msgType:{}",
                        ctx.getDeviceId(), msg.getDstSeaId(), msg.getMsgType());
                continue;
            }
            boolean isEdgeProvider = this.isEdgeProvider(receiveContext);
            MulticastCtlTaskEle taskEle = buildTaskEleBySentMsg(ctx, isEdgeProvider, seaIdInfo);

            addCtlMsgTask(taskEle);
        }
        return true;
    }

    private static boolean needCreateTask(MsgContext receiveContext, MsgContext sendContext) {
        if (Objects.isNull(sendContext) || Objects.isNull(sendContext.sendTo())
                || Objects.isNull(sendContext.getMsg()) || Objects.isNull(sendContext.getDeviceId())) {
            return false;
        }
        // 基础路由需要创建任务
        if (AppConfig.getRoutingPolicy().isBaseRoutingPolicy()) {
            return true;
        }
        // Request消息 在选接点时已经添加，不需要重复添加
        if (Objects.nonNull(receiveContext) && receiveContext.getMsg().getMsgType().isRequest()) {
            if (sendContext.getMsg().getMsgType().isJoin()) {
                return false;
            }
        }
        return sendContext.getMsg().getMsgType().needReplayAck();
    }

    private Optional<MulticastCtlTaskEle> getTaskEle(TaskKey taskKey) {
        return Optional.ofNullable(this.ctlMsgTaskMap.get(taskKey));
    }

    @Override
    public void invalidTask(TaskKey taskKey) {
        this.ctlMsgTaskMap.computeIfPresent(taskKey, (key, taskEle) -> {
            taskEle.invalidTask();
            return null;
        });
    }

    @Override
    public void changeConsumerTryNum(TaskKey taskKey, CtlMsgTaskConsumer.Type consumerType, int tryNum) {
        getTaskEle(taskKey).ifPresent(taskEle -> taskEle.setConsumerTryNum(consumerType, tryNum));
    }

    // 初始化所有table ready的节点，恢复组播组指令块及表项
    private void initDevices() {
        deviceService.getAvailableDevices().forEach(this::processTableReady);
    }

    @Override
    public void processTableReady(Device device) {
        DeviceId deviceId = device.id();
        boolean isMaster = ClusterHelper.checkPofAndMaster(deviceId);
        log.info("initdevice {} ready? {} master :{} !!!!!!!!", deviceId, device.isTableReady(), isMaster);
        if (!isMaster) {
            return;
        }
        availableDevices.add(deviceId);
        log.info("current device:{}", availableDevices);
        if (device.isTableReady()) {
            // 从数据库拿出所有数据到缓存
            multicastDao.loadAllSeaIdInfoFromDb(deviceId);
            recoverAllEntries(deviceId);
        }
    }

    @Override
    public void processAppStarted() {
        multicastDao.initDatabase();
        initConfig();
        // 恢复table ready设备的表项
        initDevices();
        // 创建定时任务
        createTimerTask();
    }

    private void initConfig() {
        Optional<String> sourcePeConfig = AppConfig.getSourcePeConfig();
        if (sourcePeConfig.isPresent()) {
            log.info("save sourcePe to redis:{}", sourcePeConfig.get());
            multicastDao.saveConfig(OsgiPropertyConstants.sourcePE, sourcePeConfig.get());
        } else {
            multicastDao.loadConfig();
        }
    }

    @Override
    public void processAppClosed() {
        cancelTimerTask();
        // 清除缓存
        removeNodeInfo();
        ctlMsgTaskMap.clear();
        multicastDao.clearSeaIdInfoCache();
        MulticastCacheDaoImpl.destroy();
        availableDevices.clear();
    }

    @Override
    public List<MsgContext> processIpUpdated(MulticastSeaIdInfo seaIdInfo, Ip6Address newIp, Ip6Address oldIp) {
        if (Objects.isNull(newIp) || Objects.isNull(oldIp) || !MsgUtil.checkSeaIdValid(seaIdInfo)
                || newIp.isZero() || oldIp.isZero()) {
            log.warn("ip invalid");
            return Collections.emptyList();
        }
        processDownStream(seaIdInfo, newIp, oldIp);
        return processUpStream(seaIdInfo, newIp, oldIp);
    }

    @Override
    public void processLocalIpUpdated(DeviceId deviceId, Ip6Address newIp, Ip6Address oldIp) {
        if (Objects.isNull(deviceId) || Objects.isNull(newIp) || Objects.isNull(oldIp)
                || (newIp.isZero() && oldIp.isZero())) {
            log.warn("param invalid");
            return;
        }

        log.info("localIpUpdated,query littlenodes");
        QueryLittleNodeTask queryLittleNodeTask = new QueryLittleNodeTask(this, seaepService);
        queryLittleNodeTask.run();

        // 更新本节点表项
        updateTable2Ip(deviceId, oldIp, newIp);

        Collection<MulticastSeaIdInfo> seaIdInfos = queryAllSeaIdInfo();
        if (CollectionUtils.isEmpty(seaIdInfos)) {
            log.info("{} dont have any seaIdInfo, ignore the interface update event", deviceId);
            return;
        }
        Map<SeaId, Set<Ip6Address>> notifyUpdateMap = getNotifyUpdateMap(deviceId, seaIdInfos, newIp, oldIp);
        notify(notifyUpdateMap, deviceId, newIp, oldIp);
    }

    private void notify(Map<SeaId, Set<Ip6Address>> notifyUpdateMap, DeviceId deviceId, Ip6Address newIp, Ip6Address oldIp) {
        if (newIp.isZero()) {
            return;
        }
        notifyUpdateMap.forEach((seaId, ips) -> {
            if (CollectionUtils.isEmpty(ips)) {
                return;
            }
            ips.forEach(ip -> {
                MulticastCtlMsg updateMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.UPDATE_IP, seaId, newIp, ip, ip);
                byte[] updateInfo = CommonUtil.combineBytes(oldIp.toOctets(), newIp.toOctets());
                updateMsg.addCustomInfo(CustomInfoType.UPDATE_INFO, updateInfo);
                updateMsg.addCustomInfo(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes());

                MsgContext ctx = MsgContext.createContext(deviceId, updateMsg, MulticastNode.valueOf(ip));

                this.addCtlMsgTask(Collections.singletonList(ctx), null);
                this.sendMulticastMsg(ctx, null);
            });
        });
    }

    private Map<SeaId, Set<Ip6Address>> getNotifyUpdateMap(DeviceId deviceId, Collection<MulticastSeaIdInfo> seaIdInfos,
                                                           Ip6Address newIp, Ip6Address oldIp) {
        Map<SeaId, Set<Ip6Address>> notifyUpdateMap = new HashMap<>(seaIdInfos.size());
        seaIdInfos.stream()
                .filter(seaIdInfo -> Objects.equals(deviceId, seaIdInfo.getDeviceId()))
                .forEach(seaIdInfo -> {
                    SeaId seaId = seaIdInfo.getSeaId();

                    // 注销、注册ip
                    updateResolve(seaIdInfo, newIp, oldIp);
                    if (newIp.isZero()) {
                        return;
                    }
                    // 保存上游IP
                    if (Objects.nonNull(seaIdInfo.getUpStreamNode()) && seaIdInfo.getUpStreamNode().isIP()) {
                        addSeaIdIp(notifyUpdateMap, seaId, seaIdInfo.getUpStreamNode().getIpValue());
                    }
                    Collection<MulticastDownStream> downStreams = seaIdInfo.getDownStreamInfos().values();
                    if (CollectionUtils.isEmpty(downStreams)) {
                        return;
                    }
                    // 保存下游IP 更新本节点的所有流的localIP
                    downStreams.forEach(downStream -> {
                        if (Objects.equals(downStream.getLocalIp(), oldIp)) {
                            MulticastDownStream newDownStream = MulticastDownStream.valueOf(downStream.getDownStreamNode(),
                                    downStream.getDownStreamState());
                            newDownStream.setType(downStream.getType());
                            newDownStream.setLocalIp(newIp);
                            newDownStream.setSeqNum(downStream.getSeqNum());
                            updateDownStream(deviceId, seaId, newDownStream);
                        }
                        if (downStream.getDownStreamNode().isIP()) {
                            addSeaIdIp(notifyUpdateMap, seaId, downStream.getDownStreamNode().getIpValue());
                        }
                    });
                });
        return notifyUpdateMap;
    }

    private void updateResolve(MulticastSeaIdInfo seaIdInfo, Ip6Address newIp, Ip6Address oldIp) {
        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();
        if (!seaIdInfo.getMulticastState().isSuccess()) {
            return;
        }
        seaepService.querySeaId(deviceId, seaId, () -> {
            List<Ip6Address> seaIdIps = seaepService.getIpsFromCache(deviceId, seaId);
            if (CollectionUtils.isEmpty(seaIdIps)) {
                log.info("dont have any ip for {}", seaId);
                seaepService.registerSeaId(deviceId, seaId, newIp, null);
                return;
            }
            if (seaIdIps.contains(oldIp)) {
                log.info("{} update ip in resolve, old:{}, new:{}", seaId, oldIp, newIp);
                unregisterSeaId(deviceId, seaId, oldIp);
                if (newIp.isZero()) {
                    return;
                }
                registerSeaId(deviceId, seaId, newIp);
            }
        });
    }

    private static void addSeaIdIp(Map<SeaId, Set<Ip6Address>> notifyUpdateMap, SeaId seaId, Ip6Address ip) {
        notifyUpdateMap.compute(seaId, (seaIdTemp, ipSet) -> {
            Set<Ip6Address> ips = Objects.isNull(ipSet) ? new HashSet<>() : ipSet;
            ips.add(ip);
           return ips;
        });
    }

    private void processDownStream(MulticastSeaIdInfo seaIdInfo, Ip6Address newIp, Ip6Address oldIp) {
        MulticastNode oldNode = MulticastNode.valueOf(oldIp);
        MulticastNode newNode = MulticastNode.valueOf(newIp);

        MulticastDownStream downStream = seaIdInfo.getDownStream(oldNode);
        if (Objects.isNull(downStream)) {
            return;
        }
        updateTable2Ip(seaIdInfo.getDeviceId(), oldIp, newIp);
        boolean removed = removeDownStream(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), oldNode);
        if (removed) {
            MulticastDownStream newDownStream = MulticastDownStream.valueOf(newNode, downStream.getDownStreamState());
            newDownStream.setType(downStream.getType());
            newDownStream.setLocalIp(downStream.getLocalIp());
            newDownStream.setSeqNum(downStream.getSeqNum());
            addDownStream(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(),
                    newDownStream);
            log.info("update downStream ip from {} to {}", oldIp, newIp);
        }
    }

    private List<MsgContext> processUpStream(MulticastSeaIdInfo seaIdInfo, Ip6Address newIp, Ip6Address oldIp) {
        MulticastNode oldNode = MulticastNode.valueOf(oldIp);
        MulticastNode newNode = MulticastNode.valueOf(newIp);

        boolean isUpStream = Objects.equals(seaIdInfo.getUpStreamNode(), oldNode);
        if (!isUpStream) {
            return Collections.emptyList();
        }
        final boolean[] upStreamLittleNode = {false};

        boolean updated = updateUpStream(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(), newNode);
        log.info("update upStream ip from {} to {}, {}", oldIp, newIp, updated);
        getDeviceId(newIp).ifPresent(id -> {
            boolean littleNode = isLittleNode(id);
            upStreamLittleNode[0] = littleNode && updated;
        });
        if (!upStreamLittleNode[0]) {
            return Collections.emptyList();
        }
        List<MsgContext> result = new ArrayList<>();
        seaIdInfo.getDownStreamInfos().forEach((node, downStream) -> {
            if (node.isIP()) {
                return;
            }
            MulticastCtlMsg updateMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.UPDATE_IP, seaIdInfo.getSeaId(),
                    downStream.getLocalIp(), downStream.getLocalIp(), downStream.getLocalIp());
            byte[] updateInfo = CommonUtil.combineBytes(oldIp.toOctets(), newIp.toOctets());
            updateMsg.addCustomInfo(CustomInfoType.UPDATE_INFO, updateInfo);
            updateMsg.addCustomInfo(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes());
            log.info("{} {} send updateMsg to {}, oldIp:{}, newIp:{}, seqNum:{}", seaIdInfo.getDeviceId(), seaIdInfo.getSeaId(),
                    node, oldIp, newIp, MsgUtil.getSeqNum(updateMsg));

            MsgContext ctx = MsgContext.createContext(seaIdInfo.getDeviceId(), updateMsg, node);
            result.add(ctx);
            sendMulticastMsg(ctx, seaIdInfo);
        });
        return result;
    }

    private void createTimerTask() {
        cancelTimerTask();
        // 心跳定时任务
        createTimerTask(MulticastHeartBeatTask.valueOf(this), 1000,
                1000);
        // 异常重试定时任务
        createTimerTask(MulticastCtlTask.valueOf(this), AppConfig.getCtlMsgTaskInterval(),
                AppConfig.getCtlMsgTaskInterval());
        // 查小节点定时任务
        createTimerTask(new QueryLittleNodeTask(this, seaepService), 0,
                AppConfig.getQueryLittleNodeInterval());
        // 计算带宽定时任务
        createTimerTask(new CalculateLittleNodeBandwidthTask(this, seaepService), 100,
                AppConfig.getCalculateLittleNodeBandwidthInterval());
        // 异步写数据库定时任务
        createTimerTask(BulkWriteDataTask.valueOf(this), AppConfig.getMongodbBulkSubmitInterval(),
                AppConfig.getMongodbBulkSubmitInterval());
        // seaep失败消息重发定时任务
        createTimerTask(new SeaepFailedMsgTask(seaepService), 1000,
                AppConfig.getSeaepFailedMsgRetryInterval());
        createTimerTask(SeaepMsgTask.valueOf(seaepService), AppConfig.getSeaepTimeout(),
                AppConfig.getSeaepTimeout() / 2);
    }

    private void createTimerTask(Runnable task, int initDelay, int period) {
        TimerTask timerTask = taskExecuteService.scheduleAtFixedRate(task, initDelay, period, TimeUnit.MILLISECONDS);
        taskList.add(Pair.of(task, timerTask));
    }

    private void cancelTimerTask() {
        for (Pair<Runnable, TimerTask> taskPair : taskList) {
            if (Objects.nonNull(taskPair) && Objects.nonNull(taskPair.getRight())) {
                boolean result = taskPair.getRight().cancel();
                log.info("{} cancel:{}", taskPair.getLeft().getClass().getSimpleName(), result);
            }
        }
        taskList.clear();
    }

    private MulticastCtlTaskEle buildTaskEleBySentMsg(MsgContext sendCtx, boolean isEdgeProvider, MulticastSeaIdInfo seaIdInfo,
                                                      CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>... joinConsumer) {
        MulticastCtlMsg msg = sendCtx.getMsg();
        MulticastNode sendTo = sendCtx.sendTo();
        Device.ISPType isp = Objects.nonNull(seaIdInfo) ? seaIdInfo.getIsp() : this.getIsp(msg.getDstIp());
        int seqNum = MsgUtil.getSeqNum(msg);

        TaskKey taskKey = TaskKey.valueOf(msg.getMsgType(), sendCtx.getDeviceId(), msg.getDstSeaId(), sendTo, seqNum);
        MulticastCtlTaskEle taskEle = MulticastCtlTaskEle.valueOf(taskKey, isp, msg);

        boolean reselectNode = needReselectNode(isEdgeProvider, msg, sendTo);
        List<CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>> consumers = CtlMsgTaskFactory.composeConsumer(msg.getMsgType(),
                isEdgeProvider, reselectNode, joinConsumer);
        taskEle.addConsumer(consumers);
        if (reselectNode && (joinConsumer == null || joinConsumer.length == 0)) {
            initSelectDevice(sendCtx, taskEle);
        }
        return taskEle;
    }

    private void initSelectDevice(MsgContext sendCtx, MulticastCtlTaskEle taskEle) {
        MulticastCtlMsg msg = sendCtx.getMsg();
        MulticastNode sendTo = sendCtx.sendTo();
        MulticastCtlMsgType msgType = msg.getMsgType();

        if (sendTo.isIP() && msgType.isJoin()) {
            Ip6Address dstIp = sendTo.getIpValue();
            getDeviceId(dstIp).ifPresent(deviceId -> {
                taskEle.addConsumerSelectedDevice(Set.of(deviceId));
            });

            Ip6Address extAddress = msg.getExtAddress();
            getDeviceId(extAddress).ifPresent(deviceId -> {
                taskEle.addSelectedExtDevice(Set.of(deviceId));
            });
        }
    }


    private boolean needReselectNode(boolean isEdgeProvider, MulticastCtlMsg msg, MulticastNode sendTo) {
        boolean reselectNode = false;
        if (isEdgeProvider && msg.getMsgType().isJoin() && sendTo.isIP()) {
            if (AppConfig.getRoutingPolicy().isCostPerfPolicy()) {
                reselectNode = true;
            } else {
                Optional<DeviceId> deviceId = getDeviceId(sendTo.getIpValue());
                if (deviceId.isPresent()) {
                    Set<DeviceId> seaIdNodes = getSEAIDNodes(deviceId.get(), msg.getDstSeaId());
                    reselectNode = seaIdNodes.contains(deviceId.get());
                }
            }
        }
        return reselectNode;
    }

    @Override
    public Optional<TaskKey> updateCtlMsgTask(MsgContext receiveCtx, MulticastSeaIdInfo seaIdInfo) {
        if (!MsgUtil.checkMsgContext(receiveCtx)) {
            log.error("param invalid");
            return Optional.empty();
        }
        MulticastCtlMsg msg = receiveCtx.getMsg();
        DeviceId deviceId = receiveCtx.getDeviceId();
        SeaId seaId = msg.getDstSeaId();
        MulticastCtlMsgType msgType = msg.getMsgType();
        MulticastState multicastState = seaIdInfo == null ? MulticastState.NULL : seaIdInfo.getMulticastState();

        MulticastNode receiveFrom = receiveCtx.receiveFrom();

        // 心跳 消息不处理
        if (Objects.equals(msgType, MulticastCtlMsgType.HEARTBEAT)) {
            return Optional.empty();
        }

        // 收剪枝消息时 删除seaIdInfo所有的定时任务
        if (msgType.isPrune()) {
            processPruneMsg(receiveCtx);
            return Optional.empty();
        }

        TaskKey taskKey = getTaskKey(receiveCtx);
        if (Objects.isNull(taskKey) || Objects.equals(MulticastCtlMsgType.UNDEFINED.getMsgFlag(), taskKey.getMsgType())) {
            return Optional.empty();
        }
        if (!containsKeyBySeqNum(receiveCtx, taskKey, seaIdInfo)) {
            return Optional.empty();
        }

        // 收join消息时，如果已经存在seaIdInfo，且已经有该下游，则也不删除任务
        if (msgType.isJoin()) {
            MulticastDownStream downStream;
            if (Objects.nonNull(seaIdInfo) && (downStream = seaIdInfo.getDownStream(receiveFrom)) != null) {
                log.debug("{} {} receive {} when {}, {}", deviceId, seaId, msgType, multicastState, downStream);
                return Optional.of(taskKey);
            }
        }

        Set<CtlMsgTaskConsumer.Type> consumers = getConsumerWhenReceiveMsg(receiveCtx);
        if (log.isDebugEnabled()) {
            log.debug("remove consumer:{}", Arrays.toString(consumers.toArray()));
        }
        removeConsumer(taskKey, consumers);
        return Optional.of(taskKey);
    }

    private boolean containsKeyBySeqNum(MsgContext receiveCtx, TaskKey taskKey, MulticastSeaIdInfo seaIdInfo) {
        Optional<MulticastCtlTaskEle> taskEleOpt = getTaskEle(taskKey);
        if (taskEleOpt.isEmpty()) {
            return false;
        }
        if (MsgUtil.needCheckSEQ(receiveCtx.getMsg().getMsgType(), receiveCtx.receiveFrom().isPort())) {
            MulticastCtlTaskEle taskEle = taskEleOpt.get();
            if (Objects.equals(taskKey.getSeqNum(), taskEle.getTaskKey().getSeqNum())) {
                return true;
            }
            log.debug("deviceid:{},seaid:{},msg:{},msgkey:{},findtaskkey:{}",
                    taskKey.getDeviceId(), taskKey.getSeaId(), taskKey.getMsgType(),
                    taskKey.getSeqNum(), taskEle.getTaskKey().getSeqNum());
            return false;
        }
        return true;
    }

    private void processPruneMsg(MsgContext receiveCtx) {
        MulticastCtlMsg msg = receiveCtx.getMsg();
        DeviceId deviceId = receiveCtx.getDeviceId();
        SeaId seaId = msg.getDstSeaId();
        MulticastNode dstNode = receiveCtx.receiveFrom();
        int seqNum = MsgUtil.getSeqNum(receiveCtx.getMsg());

        deleteSeaIdTask(deviceId, seaId, dstNode, MulticastCtlMsgType.PRUNE, seqNum);
    }

    @Override
    public boolean consumeWhenNotGraftOk(MsgContext receiveCtx) {
        if (!MsgUtil.checkMsgContext(receiveCtx)) {
            log.error("param invalid");
            return false;
        }
        MulticastCtlMsg msg = receiveCtx.getMsg();
        MulticastCtlMsgType msgType = msg.getMsgType();

        if (!msgType.isGraft() || msgType.isGraftOk()) {
            log.warn("{} {} only graft-not-ok can call this, this type:{}", receiveCtx.getDeviceId(), msg.getDstSeaId(), msgType);
            return false;
        }
        TaskKey taskKey = getTaskKey(receiveCtx);
        return consumeTask(taskKey);
    }

    @Override
    public boolean needReselectNodeFor(MsgContext receiveCtx) {
        TaskKey taskKey = getTaskKey(receiveCtx);
        return getTaskEle(taskKey).map(MulticastCtlTaskEle::needReselectNode).orElse(false);
    }

    @Override
    public boolean consumeTask(TaskKey taskKey) {
        if (Objects.isNull(taskKey) || !this.ctlMsgTaskMap.containsKey(taskKey)) {
            log.info("dont have this task");
            return false;
        }
        final boolean[] consumed = {false};
        getTaskEle(taskKey).ifPresent(taskEle -> {
            int deltaTime = Math.max(AppConfig.getScmpResendInterval(), AppConfig.getReselectNodeInterval()) + 1;
            taskEle.setSendTime(new Date(System.currentTimeMillis() - deltaTime));
            taskEle.consume(this);
            consumed[0] = true;
            if (!taskEle.taskValid() && ctlMsgTaskMap.get(taskKey) == taskEle) {
                log.info("this task:{} invalid, remove it", taskKey);
                ctlMsgTaskMap.remove(taskKey);
            }
        });
        return consumed[0];
    }

    @Override
    public void removeCtlMsgTaskEle(TaskKey taskKey) {
        if (Objects.isNull(taskKey)) {
            log.warn("param invalid");
            return;
        }
        MulticastCtlTaskEle oldTask = ctlMsgTaskMap.remove(taskKey);
        if (Objects.isNull(oldTask)) {
            log.debug("cannot find taskEle for {}", taskKey);
        }
    }

    private void removeConsumer(DeviceId deviceId) {
        log.info("remove all task for :{}", deviceId);
        ctlMsgTaskMap.forEach((taskKey, ele) -> {
            if (Objects.equals(taskKey.getDeviceId(), deviceId)) {
                log.debug("remove:{}", taskKey);
                ctlMsgTaskMap.remove(taskKey);
            }
        });
    }

    private void removeConsumer(TaskKey taskKey, Set<CtlMsgTaskConsumer.Type> consumers) {
        if (Objects.isNull(taskKey) || CollectionUtils.isEmpty(consumers)) {
            log.warn("param invalid");
            return;
        }
        // task invalid时 删除该taskEle
        getTaskEle(taskKey).ifPresent(taskEle -> {
            taskEle.removeConsumer(consumers);
            if (!taskEle.taskValid()) {
                log.debug("this task:{} invalid, remove it", taskKey);
                ctlMsgTaskMap.remove(taskKey);
            }
        });
    }

    private Set<CtlMsgTaskConsumer.Type> getConsumerWhenReceiveMsg(MsgContext receiveCtx) {
        MulticastCtlMsg msg = receiveCtx.getMsg();
        MulticastCtlMsgType msgType = msg.getMsgType();

        HashSet<CtlMsgTaskConsumer.Type> result = new HashSet<>();
        result.add(CtlMsgTaskConsumer.Type.RESEND);
        MulticastSeaIdInfo seaIdInfo = querySeaIdInfo(receiveCtx.getDeviceId(), msg.getDstSeaId());
        boolean edgeProvider = isEdgeProvider(seaIdInfo);
        boolean sourcePe = isSourcePe(receiveCtx.getDeviceId());

        if (msgType.isAckMsg()) {
            // 收到ack 删除重发的consumer, 边缘、小节点需要等graft-ack才删除graftFailed任务, 源收到join-ack流程才结束
            if (msgType.isGraftAck() || (msgType.isJoinAck() && sourcePe)) {
                result.add(CtlMsgTaskConsumer.Type.GRAFT_FAILED);
            }
            return result;
        }

        // 非边缘收到graft-failed 删除任务
        if (msgType.isGraftFailed() && !edgeProvider) {
            result.add(CtlMsgTaskConsumer.Type.GRAFT_FAILED);
        }

        if (msgType.isGraftOk()) {
            result.add(CtlMsgTaskConsumer.Type.JOIN_DIRECT);
            result.add(CtlMsgTaskConsumer.Type.JOIN_INDIRECT);
            result.add(CtlMsgTaskConsumer.Type.JOIN_INDIRECT_SOURCE);
            result.add(CtlMsgTaskConsumer.Type.SOURCE);
            result.add(CtlMsgTaskConsumer.Type.LITTLE_NODE_REQUEST);
            result.add(CtlMsgTaskConsumer.Type.GRAFT_FAILED);
        }
        return result;
    }

    private static TaskKey getTaskKey(MsgContext receiveCtx) {
        MulticastCtlMsg msg = receiveCtx.getMsg();
        DeviceId deviceId = receiveCtx.getDeviceId();
        SeaId seaId = msg.getDstSeaId();

        // 收到ack消息找到对应的控制消息
        byte mainMsgType = MulticastCtlMsgType.UNDEFINED.getMsgFlag();
        if (msg.getMsgType().isAckMsg()) {
            mainMsgType = msg.getMsgType().getMainMsgTypeByAck();
        }
        // 收到graft消息则找到join消息
        if (msg.getMsgType().isGraft()) {
            mainMsgType = MulticastCtlMsgType.JOIN_DIRECT.getMsgFlag();
        }
        if (msg.getMsgType().isJoin()) {
            mainMsgType = MulticastCtlMsgType.GRAFT_FAILED.getMsgFlag();
        }

        int seqNum = MsgUtil.getSeqNum(receiveCtx.getMsg());
        // 其他消息则忽略
        return TaskKey.valueOf(mainMsgType, deviceId, seaId, receiveCtx.receiveFrom(), seqNum);
    }

    @Override
    public void addCtlMsgTask(MulticastCtlTaskEle taskEle) {
        TaskKey taskKey;
        if (Objects.isNull(taskEle) || Objects.isNull(taskKey = taskEle.getTaskKey())) {
            log.warn("param invalid");
            return;
        }
        if (!taskEle.taskValid()) {
            log.info("{} task invalid, dont add", taskKey);
            return;
        }
        log.debug("add ctlMsg task:{}", taskKey);
        ctlMsgTaskMap.putIfAbsent(taskKey, taskEle);
    }

    @Override
    public boolean isSourcePe(DeviceId deviceId) {
        if (Objects.isNull(deviceId)) {
            log.warn("deviceId is null");
            return false;
        }
        return AppConfig.isSourcePe(deviceId);
    }

    private boolean isEdgeProvider(MsgContext receiveContext) {
        if (Objects.isNull(receiveContext)) {
            return false;
        }
        return MsgUtil.isFromGateway(receiveContext) && !isLittleNode(receiveContext.getDeviceId());
    }

    @Override
    public boolean isEdgeProvider(MulticastSeaIdInfo seaIdInfo) {
        if (Objects.isNull(seaIdInfo)) {
            return false;
        }
        boolean littleNode = isLittleNode(seaIdInfo.getDeviceId());
        return !littleNode && MsgUtil.hasGatewayDownstream(seaIdInfo);
    }

    @Override
    public boolean isLittleNode(DeviceId deviceId, Ip6Address ip6Address) {
        Set<Ip6Address> seaIdIps = getSeaIdIps(deviceId, AppConfig.getLittleProviderSeaId());
        return seaIdIps.contains(ip6Address);
    }

    @Override
    public boolean isLittleNode(DeviceId deviceId) {
        Device device = deviceService.getDevice(deviceId);
        if (Objects.isNull(device)) {
            if (Objects.nonNull(getIPFromLittleNodeDeviceMap(deviceId))) {
                return true;
            }
            log.warn("device not find, deviceId:{}", Objects.isNull(deviceId) ? "null" : deviceId);
            return false;
        }
        return Objects.equals(device.nodeType(), Device.NodeType.LITTLE_NODE);
    }

    @Override
    public Optional<Pair<AppConfig.LoadLevel, Float>> getLoadLevel(DeviceId deviceId) {
        return getLittleNodeInfo(deviceId).map(info -> {
            float loadRate = info.getUpBandwidthLoadRate();
            return Pair.of(AppConfig.getLoadLevel(loadRate), loadRate);
        });
    }

    private long getToSendBytes(DeviceId deviceId) {
        long idleDownloadNodesNum = getAllDownStreamNum(deviceId, MulticastState.DownStreamState.IDLE);
        return idleDownloadNodesNum * AppConfig.getBitrateKbps() * (1000 / 8) * 2;
    }

    private long getAllDownStreamNum(DeviceId deviceId, MulticastState.DownStreamState state) {
        if (Objects.isNull(deviceId)) {
            log.warn("param invalid");
            return 0;
        }

        Collection<MulticastSeaIdInfo> seaIdInfos = multicastDao.queryAllSeaIdInfo(deviceId);
        if (CollectionUtils.isEmpty(seaIdInfos)) {
            // log.info("{} this device dont have any seaId", deviceId);
            return 0L;
        }
        int count = 0;
        for (MulticastSeaIdInfo info : seaIdInfos) {
            for (MulticastDownStream downStream : info.getDownStreamInfos().values()) {
                if (downStream.getDownStreamState().equals(state)) {
                    count++;
                }
            }
        }
        return count;
    }

    @Override
    public void calculateNodeLoad(DeviceId deviceId, Ip6Address ip6Address) {
        log.trace("node({}) calculateNodeLoad littlenode({})", deviceId, ip6Address);

        Optional<DeviceId> littleNodeDeviceId = getDeviceIdFromInterfaceService(ip6Address);
        if (littleNodeDeviceId.isEmpty() || ClusterHelper.offline(littleNodeDeviceId.get())) {
            // 小节点不在本域，发起带宽查询
            log.trace("{} littlenode({}) is not in local domain, send bandwidth query", deviceId, ip6Address);
            sendBandWidthQuery(deviceId, ip6Address);
            return;
        }
        calculateCurrentInfo(littleNodeDeviceId.get(), ip6Address);
    }

    @Override
    public void calculateCurrentInfo(DeviceId deviceId, Ip6Address ip6Address) {
        Device device = deviceService.getDevice(deviceId);
        if (Objects.isNull(device)) {
            log.warn("cannot find device for {}", deviceId);
            return;
        }
        Pair<Long, Long> sendBytesAndInterval = getSendBytesAndInterval(deviceId);

        Long totalSentBytes = sendBytesAndInterval.getLeft();
        Long interval = sendBytesAndInterval.getRight();
        Pair<Integer, Integer> totalBandwidth = getTotalBandwidth(device);
        Integer totalUpBandwidth = totalBandwidth.getLeft();
        long toSendBytes = getToSendBytes(deviceId);

        BandwidthStats bandwidthStats = new BandwidthStats(totalUpBandwidth, totalBandwidth.getRight(), 0,
                totalSentBytes, toSendBytes, interval);

        DeviceNodeInfo nodeInfo = DeviceNodeInfo.infoBuilder()
                .deviceId(deviceId)
                .ip6Address(ip6Address)
                .ispType(getIsp(ip6Address))
                .upBandwidthLoadRate(bandwidthStats.getUpBandwidthLoadRate())
                .downBandwidthLoadRate(bandwidthStats.getDownBandwidthLoadRate())
                .upBandwidth(totalUpBandwidth)
                .province(getProvince(device))
                .packetLossRate(0)
                .build();

        addNodeInfo(deviceId, nodeInfo);
        logLoadRate(deviceId, 0, totalSentBytes, toSendBytes);
    }

    private Province getProvince(Device device) {
        return device.province();
    }

    private Province getProvince(DeviceId deviceId) {
        Device device = deviceService.getDevice(deviceId);
        if (Objects.isNull(device)) {
            log.warn("cannot find device for {}", deviceId);
            return Province.UNKNOWN;
        }
        return device.province();
    }

    private float getLossRate(DeviceId deviceId) {
        ConnectPoint connectPoint = new ConnectPoint(deviceId, PortNumber.P0);
        Load load = portStatisticsService.highRelLoad(connectPoint);
        if (Objects.isNull(load)) {
            log.debug("{} port {} lossRate is null", deviceId, PortNumber.P0.toLong());
            return 0f;
        }
        try {
            if (log.isTraceEnabled()) {
                if (load instanceof DefaultLoad) {
                    DefaultLoad defaultLoad = (DefaultLoad) load;
                    log.trace("{} highRel lossRate:{}%, total tx:{}, current:{}, prev:{}", deviceId,
                            (float) load.highRelReTxRate() / 10.0f, defaultLoad.traffic(), defaultLoad.latest(),
                            (defaultLoad.latest() - defaultLoad.traffic()));
                }
            }
            return load.highRelReTxRate();
        } catch (Exception e) {
            StackTraceElement[] stackTrace = e.getStackTrace();
            log.warn("get lossRate error. e:{}, error at:{}", e,
                    (stackTrace == null || stackTrace.length == 0) ? null : stackTrace[0]);
            return 0f;
        }
    }

    private Pair<Long, Long> getSendBytesAndInterval(DeviceId deviceId) {
        long interval = 0;
        long totalSentBytes = 0;
        ConnectPoint connectPoint = new ConnectPoint(deviceId, PortNumber.P0);
        Load load = portStatisticsService.egressLoad(connectPoint);
        if (Objects.isNull(load)) {
            log.debug("{} port {} load is null", deviceId, PortNumber.P0.toLong());
            return Pair.of(totalSentBytes, interval);
        }
        if (!(load instanceof DefaultLoad)) {
            log.warn("load {} is not DefaultLoad", load.getClass());
            return Pair.of(totalSentBytes, interval);
        }
        DefaultLoad defaultLoad = (DefaultLoad) load;
        totalSentBytes = defaultLoad.traffic();
        interval = defaultLoad.interval();
        if (log.isTraceEnabled()) {
            log.trace("{} current:{} Bytes, previous:{} Bytes, {} ms", connectPoint, defaultLoad.latest(),
                    defaultLoad.latest() - defaultLoad.traffic(), interval);
        }

        if (interval > 30_000) {
            log.warn("{} current interval:{} exception", connectPoint, interval);
        }
        return Pair.of(totalSentBytes, interval);
    }

    private void logLoadRate(DeviceId deviceId, long totalReceiveBytes, long totalSentBytes, long toSendBytes) {
        if (!log.isDebugEnabled()) {
            return;
        }
        Optional<DeviceNodeInfo> nodeInfoOpt = getLittleNodeInfo(deviceId);
        if (nodeInfoOpt.isEmpty()) {
            log.debug("{} nodeInfo is null", deviceId);
            return;
        }
        DeviceNodeInfo nodeInfo = nodeInfoOpt.get();
        log.debug("update nodeInfo, {}, usedKbps:{}, totalReceiveBytes:{}, totalSentBytes:{}, toSendBytes:{}",
                nodeInfo, nodeInfo.getUpBandwidthLoadRate() * nodeInfo.getUpBandwidth(), totalReceiveBytes, totalSentBytes, toSendBytes);
    }

    @Override
    public void updateLittleNodeInfo(DeviceNodeInfo nodeInfo) {
        Ip6Address ip6Address = nodeInfo.getIp6Address();
        if (Objects.isNull(nodeInfo.getDeviceId())) {
            Optional<DeviceId> littleNodeDeviceId = getDeviceIdFromInterfaceService(ip6Address);
            if (littleNodeDeviceId.isEmpty()) {
                String genDeviceid = CommonUtil.toDeviceString(ip6Address.toOctets());
                log.debug("gendeviceid:{},{}", ip6Address, genDeviceid);
                littleNodeDeviceId = Optional.of(DeviceId.deviceId(genDeviceid));
            }
            nodeInfo.setDeviceId(littleNodeDeviceId.get());
        }
        addNodeInfo(nodeInfo.getDeviceId(), nodeInfo);
        logLoadRate(nodeInfo.getDeviceId(), 0, 0, 0);
    }

    private Optional<DeviceNodeInfo> getLittleNodeInfo(Ip6Address ip6Address) {
        return multicastLittleNodeDao.getLittleNodeInfo(ip6Address);
    }

    private Optional<DeviceNodeInfo> getLittleNodeInfo(DeviceId deviceId) {
        return multicastLittleNodeDao.getLittleNodeInfo(deviceId);
    }

    private DeviceId getDeviceIdByIpInMap(Ip6Address ip) {
        Optional<DeviceNodeInfo> nodeInfo = getLittleNodeInfo(ip);
        return nodeInfo.map(DeviceNodeInfo::getDeviceId)
                .orElse(null);
    }

    private Device.ISPType getISPFromLittleNodeDeviceMap(Ip6Address ip6Address) {
        Optional<DeviceNodeInfo> deviceInfo = getLittleNodeInfo(ip6Address);
        return deviceInfo.map(DefaultNodeInfo::getIspType)
                .orElse(null);
    }

    private Ip6Address getIPFromLittleNodeDeviceMap(DeviceId deviceId) {
        Optional<DeviceNodeInfo> deviceInfo = getLittleNodeInfo(deviceId);
        return deviceInfo.map(DeviceNodeInfo::getIp6Address)
                .orElse(null);
    }

    private Pair<Integer, Integer> getTotalBandwidth(Device device) {
        return Pair.of(device.upBandwidth(), device.downBandwidth());
    }

    @Override
    public boolean sendMulticastMsg(MsgContext ctx, final MulticastSeaIdInfo seaIdInfo) {
        return sendMulticastMsg(ctx, seaIdInfo, false);
    }

    @Override
    public boolean sendMulticastMsg(MsgContext ctx, final MulticastSeaIdInfo seaIdInfo, boolean justSend) {
        if (Objects.isNull(ctx) || Objects.isNull(ctx.getDeviceId())
                || Objects.isNull(ctx.getMsg()) || Objects.isNull(ctx.sendTo())) {
            log.error("msgCtx is null");
            return false;
        }
        MulticastCtlMsg msg = ctx.getMsg();
        checkCustomInfo(msg, ctx.sendTo());

        IPacket ethernet = buildPacket(ctx);
        OutboundPacket packet = getOutboundPacket(ctx, ethernet);

        if (!justSend) {
            afterSendMsg(ctx, seaIdInfo);
        }
        packetService.emit(packet);

        return true;
    }

    @Override
    public boolean sendBandWidthQueryAck(DeviceId deviceId, Ip6Address dstIp) {
        DeviceNodeInfo deviceInfo = getLittleNodeInfo(deviceId).orElse(null);

        return sendBandWidthMsg(MulticastCtlMsgType.BANDWIDTH_QUERY_ACK, deviceId, SeaId.ZERO_SEAID, dstIp, deviceInfo);
    }

    private boolean sendBandWidthQuery(DeviceId deviceId, Ip6Address dstIp) {
        return sendBandWidthMsg(MulticastCtlMsgType.BANDWIDTH_QUERY, deviceId, SeaId.ZERO_SEAID, dstIp, null);
    }

    private boolean sendBandWidthMsg(MulticastCtlMsgType ctlMsgType, DeviceId deviceId, SeaId seaId, Ip6Address dstIp,
                                     DeviceNodeInfo nodeInfo) {
        float upBandwidthLoadRate = Objects.isNull(nodeInfo) ? 0 : nodeInfo.getUpBandwidthLoadRate();
        float downBandwidthLoadRate = Objects.isNull(nodeInfo) ? 0 : nodeInfo.getDownBandwidthLoadRate();
        byte isp = Objects.isNull(nodeInfo) ? 0 : nodeInfo.getIspType().typeCode().byteValue();
        byte[] upBandwidthLoadRateBytes = ByteBuffer.allocate(Long.BYTES).putDouble(upBandwidthLoadRate).array();
        byte[] downBandwidthLoadRateBytes = ByteBuffer.allocate(Long.BYTES).putDouble(downBandwidthLoadRate).array();
        int provinceCode = Objects.isNull(nodeInfo) ? 0 : nodeInfo.getProvince().provinceCode();
        byte[] lossRate = Objects.isNull(nodeInfo) ? new byte[CustomInfoType.LOSS_RATE.getDataLen()]
                : CommonUtil.toByteArray((short) nodeInfo.getPacketLossRate());

        Ip6Address localIp = Objects.isNull(nodeInfo) ? getLocalIp(deviceId) : nodeInfo.getIp6Address();
        if (localIp.equals(Ip6Address.ZERO)) {
            log.debug("cannot find ip for deviceId {}", deviceId);
            return false;
        }
        MulticastCtlMsg queryMsg = MulticastCtlMsg.buildMsg(ctlMsgType, seaId, localIp, dstIp, dstIp)
                .addCustomInfo(CustomInfoType.BANDWIDTH, CommonUtil.combineBytes(upBandwidthLoadRateBytes, downBandwidthLoadRateBytes));
        if (Objects.equals(ctlMsgType, MulticastCtlMsgType.BANDWIDTH_QUERY_ACK)) {
            queryMsg.addCustomInfo(CustomInfoType.ISP, isp);
            queryMsg.addCustomInfo(CustomInfoType.PROVINCE, (byte) provinceCode);
            queryMsg.addCustomInfo(CustomInfoType.LOSS_RATE, lossRate);
        }

        MulticastNode sendTo = MulticastNode.valueOf(dstIp);
        MsgContext sendingCtx = MsgContext.createContext(deviceId, queryMsg, sendTo);
        log.trace("{},send BandWidth msg({},{},{}) to {}", deviceId, ctlMsgType, upBandwidthLoadRate, downBandwidthLoadRate, dstIp);

        return sendMulticastMsg(sendingCtx, null, true);
    }

    private OutboundPacket getOutboundPacket(MsgContext ctx, IPacket packet) {
        MulticastNode dstNode = ctx.sendTo();
        DeviceId deviceId = ctx.getDeviceId();

        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
        if (dstNode.isPort()) {
            builder.setOutput(PortNumber.portNumber(dstNode.getPortValue()));
        } else {
            InstructionTreatment treatment = new InstructionTreatment();
            int gotoTable = AppConfig.getPacketOutTable();
            if (gotoTable == MulticastFlowService.TABLE_53) {
                treatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, PACKETMETADATA_NXT_IP,
                        PACKETMETADATA_NXT_IP_LEN), CommonUtil.toHexString(ctx.getMsg().getDstIp().toOctets())));
            }
            treatment.addInstruction(new OFInstructionGotoTable(gotoTable));
            builder.extension(treatment, deviceId);
        }
        return new DefaultOutboundPacket(deviceId, builder.build(), ByteBuffer.wrap(packet.serialize()));
    }

    private static Ethernet buildPacket(MsgContext ctx) {
        MulticastCtlMsg msg = ctx.getMsg();

        Ethernet ethernet = new Ethernet();
        MacAddress srcMac = MacAddress.ZERO;
        MacAddress dstMac = MacAddress.ZERO;
        ethernet.setDestinationMACAddress(dstMac);
        ethernet.setSourceMACAddress(srcMac);
        ethernet.setEtherType(Ethernet.TYPE_IPV6);

        IPv6 ipv6 = new IPv6();
        ipv6.setSourceAddress(msg.getSrcIp().toOctets());

        Ip6Address dstIp = msg.getDstIp();
        ipv6.setDestinationAddress(dstIp.toOctets());
        ipv6.setHopLimit((byte) 255);
        ipv6.setNextHeader((byte) IdpHeader.IPV6_NEXT_HEADER_IDP);
        ipv6.setPayload(msg);

        ethernet.setPayload(ipv6);
        return ethernet;
    }

    private void afterSendMsg(MsgContext ctx, MulticastSeaIdInfo seaIdInfo) {
        MulticastCtlMsg msg = ctx.getMsg();
        DeviceId deviceId = ctx.getDeviceId();
        SeaId seaId = msg.getDstSeaId();
        // join消息更新上游
        if (msg.getMsgType().isJoin()
                && (Objects.isNull(seaIdInfo) || !Objects.equals(seaIdInfo.getUpStreamNode(), ctx.sendTo()))) {
            this.updateUpStream(deviceId, seaId, ctx.sendTo());
        }
        // 更新组播树状态
        MulticastState oriState = Objects.isNull(seaIdInfo) || Objects.equals(seaIdInfo.getMulticastState(), MulticastState.NULL)
                ? null : seaIdInfo.getMulticastState();
        MulticastState.afterMsg(deviceId, msg.getMsgType(), oriState)
                .ifPresent(newState -> {
                    updateMulticastState(deviceId, seaId, newState, oriState);
                });

        // 更新下游状态
        MulticastState.getDownStreamState(msg.getMsgType())
                .ifPresent(downstate -> {
                    MulticastDownStream downStream = MulticastDownStream.valueOf(ctx.sendTo(), downstate);
                    updateDownStream(deviceId, seaId, downStream);
                });
    }

    private void deleteSeaIdTask(DeviceId deviceId, SeaId seaId, MulticastNode dstNode, MulticastCtlMsgType excludeMsgType, int seqNum) {
        Map<TaskKey, MulticastCtlTaskEle> allCtlMsgTask = getAllCtlMsgTask();
        if (MapUtils.isEmpty(allCtlMsgTask)) {
            return;
        }
        if (Objects.isNull(dstNode)) {
            allCtlMsgTask.forEach((taskKey, taskEle) -> {
                if (Objects.equals(taskKey.getDeviceId(), deviceId)
                        && Objects.equals(taskKey.getSeaId(), seaId)
                        && (Objects.isNull(excludeMsgType) || !Objects.equals(taskKey.getMsgType(), excludeMsgType.getMsgFlag()))) {
                    log.info("remove {}", taskKey);
                    removeCtlMsgTaskEle(taskKey);
                }
            });
            return;
        }
        for (Byte msgType : MulticastCtlMsgType.getNeedResendTypes()) {
            if (Objects.equals(msgType, MulticastCtlMsgType.UPDATE_IP.getMsgFlag()) ||
                    (Objects.nonNull(excludeMsgType) && Objects.equals(msgType, excludeMsgType.getMsgFlag()))) {
                continue;
            }
            TaskKey taskKey = TaskKey.valueOf(msgType, deviceId, seaId, dstNode, seqNum);
            removeCtlMsgTaskEle(taskKey);
        }
    }

    private void checkCustomInfo(MulticastCtlMsg msg, MulticastNode sendTo) {
        if (Objects.isNull(msg)) {
            return;
        }
        MulticastCtlMsgType msgType = msg.getMsgType();
        if (Objects.isNull(msgType)) {
            return;
        }
        CustomInfoType customInfoType = msgType.getCustomInfoType();
        if (Objects.isNull(customInfoType) || Objects.isNull(msgType.getCustomInfoFlag())) {
            return;
        }
        msg.removeCustomInfo(customInfoType)
                .addCustomInfo(MsgUtil.getCustomInfoFor(msgType));

        if (Objects.nonNull(sendTo) && sendTo.isPort()) {
            msg.removeCustomInfo(CustomInfoType.CLUSTER_FLAG);
        }
    }

    @Override
    public void bulkWriteSeaIdInfo() {
        multicastDao.asyncRunBulkWrite();
    }

    @Override
    public Collection<MulticastSeaIdInfo> queryAllSeaIdInfo() {
        return multicastDao.queryAllSeaIdInfo();
    }

    @Override
    public MulticastSeaIdInfo querySeaIdInfo(DeviceId deviceId, SeaId seaId) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId)) {
            log.warn("param invalid");
            return null;
        }
        return multicastDao.querySeaIdInfo(deviceId, seaId);
    }

    @Override
    public boolean addSeaIdInfo(MulticastSeaIdInfo newSeaIdInfo) {
        if (Objects.isNull(newSeaIdInfo)) {
            log.warn("param invalid");
            return false;
        }
        if (isSourcePe(newSeaIdInfo.getDeviceId())) {
            newSeaIdInfo.setTreeLevel(1);
        }
        if (Objects.equals(newSeaIdInfo.getMulticastState(), MulticastState.NULL)) {
            newSeaIdInfo.setMulticastState(MulticastState.IDLE);
        }
        return multicastDao.addSeaIdInfo(newSeaIdInfo);
    }

    @Override
    public boolean removeSeaIdInfo(DeviceId deviceId, SeaId seaId) {
        deleteSeaIdTask(deviceId, seaId, null, MulticastCtlMsgType.PRUNE, (short) CustomInfoType.SEQ_DEFAULT_VALUE);
        return multicastDao.removeSeaIdInfo(deviceId, seaId);
    }

    @Override
    public void removeSeaIdInfoCache(DeviceId deviceId) {
        log.info("{} remove multicast cache", deviceId);
        multicastDao.removeSeaIdInfoCache(deviceId);
    }

    @Override
    public boolean updateUpStream(DeviceId deviceId, SeaId seaId, MulticastNode upStream) {
        return multicastDao.updateUpStream(deviceId, seaId, upStream);
    }

    @Override
    public boolean updateMulticastState(DeviceId deviceId, SeaId seaId, MulticastState newState, MulticastState originState) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(newState)) {
            log.error("param invalid");
            return false;
        }
        if (Objects.equals(originState, newState)) {
            return false;
        }
        return multicastDao.updateMulticastState(deviceId, seaId, newState, originState);
    }

    @Override
    public boolean updateTreeLevel(DeviceId deviceId, SeaId seaId, int treeLevel) {
        return multicastDao.updateTreeLevel(deviceId, seaId, treeLevel);
    }

    @Override
    public boolean addDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream) {
        boolean result = multicastDao.addDownStream(deviceId, seaId, downStream);
        if (!result) {
            log.warn("add downStream false {} {} {}", deviceId, seaId, downStream);
        }
        return result;
    }

    @Override
    public boolean removeDownStream(DeviceId deviceId, SeaId seaId, MulticastNode downStream) {
        return multicastDao.removeDownStream(deviceId, seaId, downStream);
    }

    @Override
    public void removeDownStreamAndUpdateFlowEntry(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream) {
        this.removeDownStream(deviceId, seaId, downStream.getDownStreamNode());

        MulticastSeaIdInfo currentSeaIdInfo = this.querySeaIdInfo(deviceId, seaId);
        if (currentSeaIdInfo == null) {
            log.error("currentSeaIdInfo is null, deviceId: {}, seaId: {}", deviceId, seaId);
            currentSeaIdInfo = new MulticastSeaIdInfo(deviceId, seaId);
        }
        boolean downstreamEmpty = MapUtils.isEmpty(currentSeaIdInfo.getDownStreamInfos());
        MulticastFlowService.Command command = downstreamEmpty ? MulticastFlowService.Command.REMOVE : MulticastFlowService.Command.UPDATE;
        removeSeaIdInfoAndUpdateResolve(deviceId, seaId, downStream, downstreamEmpty);
        if (log.isDebugEnabled()) {
            log.debug("{} {} remain downStream num:{}, {}", deviceId, seaId,
                    currentSeaIdInfo.getDownStreamInfos().size(), currentSeaIdInfo.getDownStreamInfos().keySet());
            log.debug("{} {}, {} data1 entry", deviceId, seaId, command);
        }
        this.addOrRemoveData1Entry(command, deviceId, currentSeaIdInfo);
    }

    private void removeSeaIdInfoAndUpdateResolve(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream, boolean needRemove) {
        if (!needRemove) {
            return;
        }
        log.info("remove seaIdInfo, {} {}", deviceId, seaId);
        this.removeSeaIdInfo(deviceId, seaId);
        if (isSourcePe(deviceId)) {
            if (AppConfig.getRoutingPolicy().isBaseRoutingPolicy()) {
                getLocalIps(deviceId).forEach(ip6Address -> {
                    this.unregisterSeaId(deviceId, seaId, ip6Address);
                });
            }
            return;
        }
        if (needUpdateResolve(deviceId, isLittleNode(deviceId))) {
            this.unregisterSeaId(deviceId, seaId, downStream.getLocalIp());
        }
    }

    @Override
    public boolean updateDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream) {
        return multicastDao.updateDownStream(deviceId, seaId, downStream);
    }

    @Override
    public boolean updateDownStreamTimeout(DeviceId deviceId, SeaId seaId, MulticastNode downStreamNode) {
        return multicastDao.updateDownStreamTimeout(deviceId, seaId, downStreamNode);
    }

    @Override
    public void updateHeartbeatSendTime(DeviceId deviceId, SeaId seaId) {
        multicastDao.updateHeartbeatSendTime(deviceId, seaId);
    }

    @Override
    public boolean isLocalIp(DeviceId deviceId, IpAddress dstIp) {
        return interfaceService.getInterfacesByDeviceId(deviceId).stream()
                .map(Interface::ipAddressesList)
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(Collection::stream)
                .anyMatch(intfIp -> Objects.equals(intfIp.ipAddress(), dstIp));
    }

    @Override
    public Optional<Ip6Address> getLocalIp(DeviceId deviceId, Device.ISPType ispType) {
        boolean littleNode = isLittleNode(deviceId);
        Optional<Ip6Address> ip6Address = interfaceService.getInterfacesByDeviceId(deviceId).stream()
                .filter(intf -> littleNode || Objects.isNull(ispType) || Objects.equals(intf.ispType(), ispType.ordinal()))
                .map(Interface::ipAddressesList)
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(Collection::stream)
                .filter(intfIp -> intfIp.ipAddress().isIp6())
                .map(intfIp -> intfIp.ipAddress().getIp6Address())
                .findFirst();
        if (ip6Address.isEmpty()) {
            return Optional.ofNullable(getIPFromLittleNodeDeviceMap(deviceId));
        }
        return ip6Address;
    }

    @Override
    public Ip6Address getLocalIp(DeviceId deviceId) {
        return getLocalIp(deviceId, null).orElse(Ip6Address.ZERO);
    }

    @Override
    public Set<Ip6Address> getLocalIps(DeviceId deviceId) {
        return interfaceService.getInterfacesByDeviceId(deviceId).stream()
                .map(Interface::ipAddressesList)
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(Collection::stream)
                .filter(intfIp -> Objects.nonNull(intfIp.ipAddress()) && intfIp.ipAddress().isIp6())
                .map(intfIp -> intfIp.ipAddress().getIp6Address())
                .collect(Collectors.toSet());
    }

    private Optional<DeviceId> getDeviceIdFromInterfaceService(Ip6Address deviceIp) {
        Optional<DeviceId> deviceId = interfaceService.getInterfacesByIp(deviceIp).stream()
                .filter(anInterface -> Objects.nonNull(anInterface.connectPoint())
                        && Objects.nonNull(anInterface.connectPoint().deviceId()))
                .findFirst()
                .map(anInterface -> anInterface.connectPoint().deviceId());

        return deviceId;
    }

    @Override
    public Optional<DeviceId> getDeviceId(Ip6Address deviceIp) {
        Optional<DeviceId> deviceId = getDeviceIdFromInterfaceService(deviceIp);
        if (deviceId.isEmpty()) {
            deviceId = Optional.ofNullable(getDeviceIdByIpInMap(deviceIp));
        }
        return deviceId;
    }

    private Optional<Interface> getInterface(Ip6Address ip6Address) {
        return interfaceService.getInterfacesByIp(ip6Address).stream()
                .filter(anInterface -> Objects.nonNull(anInterface.connectPoint())
                        && Objects.nonNull(anInterface.connectPoint().deviceId()))
                .findFirst();
    }

    private Optional<Interface> getInterface(DeviceId deviceId) {
        return interfaceService.getInterfacesByDeviceId(deviceId).stream()
                .filter(anInterface -> CollectionUtils.isNotEmpty(anInterface.ipAddressesList()))
                .findFirst();
    }

    @Override
    public String getDeviceDesc(DeviceId deviceId) {
        String result = deviceId.toString();
        String interfaceName = getInterface(deviceId)
                .map(Interface::name)
                .orElse("");
        if (StringUtils.isNotEmpty(interfaceName)) {
            result = result + "," + interfaceName;
        }
        return result;
    }

    @Override
    public String getDeviceDesc(MulticastNode multicastNode) {
        String result = multicastNode.toString();
        if (multicastNode.isPort()) {
            return result;
        }
        Optional<Interface> intf = getInterface(multicastNode.getIpValue());
        String interfaceName = intf.map(Interface::name).orElse("");
        String deviceId = intf.map(value -> value.connectPoint().deviceId().toString()).orElse("");
        if (StringUtils.isNotEmpty(interfaceName)) {
            result = "[" + deviceId + "," + interfaceName + "," + multicastNode.getIpValue() + "]";
        }
        return result;
    }

    @Deprecated
    private Device.ISPType getIsp(DeviceId deviceId) {
        return getLittleNodeInfo(deviceId).map(DeviceNodeInfo::getIspType)
                .orElse(Device.ISPType.CHINA_DEFAULT);
    }

    @Override
    public Device.ISPType getIsp(Ip6Address ip6Address) {
        // 从interface 获取 isp
        Device.ISPType isp = getInterfaceIsp(ip6Address);
        if (Objects.isNull(isp) || Objects.equals(Device.ISPType.CHINA_DEFAULT, isp)) {
            log.debug("cannot find isp for {}", ip6Address);
        }
        return isp;
    }

    @Override
    public Device.ISPType getIsp(DeviceId deviceId, Ip6Address localIp, boolean isLittleNode) {
        Device.ISPType ispType = null;
        if (isLittleNode) {
            ispType = getIsp(deviceId);
        }
        if (Objects.isNull(ispType) || Objects.equals(ispType, Device.ISPType.CHINA_DEFAULT)) {
            return getIsp(localIp);
        }
        return Device.ISPType.CHINA_DEFAULT;
    }

    private Device.ISPType getInterfaceIsp(Ip6Address ip6Address) {
        Optional<Interface> intfOpt = interfaceService.getInterfacesByIp(ip6Address).stream()
                .filter(anInterface -> CollectionUtils.isNotEmpty(anInterface.ipAddressesList()))
                .filter(intf -> intf.ipAddressesList().stream()
                        .filter(ip -> Objects.nonNull(ip) && Objects.nonNull(ip.ipAddress()) && ip.ipAddress().isIp6())
                        .anyMatch(ip -> Objects.equals(ip6Address, ip.ipAddress())))
                .findAny();
        if (intfOpt.isEmpty()) {
            Device.ISPType isp = getISPFromLittleNodeDeviceMap(ip6Address);
            if (Objects.nonNull(isp)) {
                return isp;
            }
            log.debug("cannot find interface for {}", ip6Address);
            return Device.ISPType.CHINA_DEFAULT;
        }
        return intfOpt.map(Interface::ispType)
                .map(Device.ISPType::typeOf)
                .orElseGet(() -> {
                    log.warn("this interface {} dont have isp, please check config", ip6Address);
                    return Device.ISPType.CHINA_DEFAULT;
                });
    }

    @Override
    public Set<Ip6Address> getSeaIdIps(DeviceId deviceId, SeaId seaId) {
        if (Objects.isNull(seaId) || Objects.isNull(deviceId)) {
            log.warn("seaId or deviceId invalid");
            return Collections.emptySet();
        }
        List<Ip6Address> seaIdIps = seaepService.getIpsFromCache(deviceId, seaId);
        if (CollectionUtils.isEmpty(seaIdIps)) {
            log.debug("not exist ip for {} {}", deviceId, seaId);
            return Collections.emptySet();
        }
        return new HashSet<>(seaIdIps);
    }

    @Override
    public Set<DeviceId> getSEAIDNodes(DeviceId deviceId, SeaId seaId) {
        return getSEAIDNodes(deviceId, seaId, null);
    }

    @Override
    public Set<DeviceId> getSEAIDNodes(DeviceId deviceId, SeaId seaId, Device.ISPType ispType) {
        Set<Ip6Address> seaIdIps = getSeaIdIps(deviceId, seaId);
        return seaIdIps.stream()
                .map(this::getDeviceId)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .filter(seaIdDeviceId -> {
                    if (Objects.isNull(ispType)) {
                        return true;
                    }
                    Device.ISPType isp = getIsp(seaIdDeviceId);
                    if (Objects.equals(isp, Device.ISPType.CHINA_DEFAULT)) {
                        return !isLittleNode(deviceId);
                    }
                    return Objects.equals(isp, ispType);
                })
                .collect(Collectors.toSet());
    }

    @Override
    public boolean needUpdateResolve(DeviceId deviceId, boolean isLittleNode) {
        return isLittleNode || AppConfig.getRoutingPolicy().isBaseRoutingPolicy();
    }

    @Override
    public void registerSeaId(DeviceId deviceId, SeaId seaId, Ip6Address na) {
        seaepService.registerSeaId(deviceId, seaId, na, null);
    }

    @Override
    public void unregisterSeaId(DeviceId deviceId, SeaId seaId, Ip6Address na) {
        seaepService.unregisterSeaId(deviceId, seaId, na, null);
    }

    @Override
    public void querySeaId(DeviceId deviceId, SeaId seaId, Runnable callback) {
        seaepService.querySeaId(deviceId, seaId, callback);
    }


    public List<DeviceNodeInfo> getNodes(DeviceId deviceId, SeaId seaId, boolean haveThisStream, boolean justLittleNode,
                                         Set<DeviceId> excludeDevice) {
        if (!haveThisStream && !justLittleNode) {
            log.warn("current dont support the selection of no stream and not little node");
            return Collections.emptyList();
        }
        Set<Ip6Address> seaIdIps = getSeaIdIps(deviceId, seaId);
        Set<Ip6Address> littleNodes = getSeaIdIps(deviceId, AppConfig.getLittleProviderSeaId());

        Set<Ip6Address> resultNodes;
        if (haveThisStream) {
            // 承载这路流的节点
            if (justLittleNode) {
                resultNodes = Sets.intersection(seaIdIps, littleNodes);
            } else {
                // 承载这路流的非小节点
                resultNodes = new HashSet<>(seaIdIps);
                resultNodes.removeAll(littleNodes);
            }
        } else {
            // 没有承载这路流的小节点
            resultNodes = Sets.difference(littleNodes, seaIdIps);
        }
        if (CollectionUtils.isEmpty(resultNodes)) {
            log.debug("not exist ip for {} {} haveStream:{}, littleNode:{}", deviceId, seaId, haveThisStream, justLittleNode);
            return Collections.emptyList();
        }
        boolean notExclude = CollectionUtils.isEmpty(excludeDevice);
        return resultNodes.stream()
                .map(ip -> getLittleNodeInfo(ip).orElse(null))
                .filter(nodeInfo -> Objects.nonNull(nodeInfo)
                        && (notExclude || !excludeDevice.contains(nodeInfo.getDeviceId())))
                .collect(Collectors.toList());
    }

    @Override
    public MsgContext selectNodeInAllStrategy(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();

        Set<Ip6Address> seaIdIps = getSeaIdIps(deviceId, seaId);
        boolean hasStream = CollectionUtils.isNotEmpty(seaIdIps);
        boolean littleNode = isLittleNode(deviceId);

        LinkedList<SelectNodeStrategy> selectNodeStrategies = AppConfig.getSelectNodeStrategies(littleNode);
        for (SelectNodeStrategy strategy : selectNodeStrategies) {
            // 无流且该策略需要有流,直接忽略该策略
            if (!hasStream && strategy.needStream()) {
                continue;
            }
            // 新建reselect consumer
            ReselectNodeConsumer addConsumer = CtlMsgTaskFactory.getReselectNodeConsumer(strategy);
            if (addConsumer == null) {
                continue;
            }
            Pair<DeviceNodeInfo, DeviceNodeInfo> selectedNode = selectNode(seaIdInfo, addConsumer, false);
            if (Objects.isNull(selectedNode)) {
                continue;
            }
            log.debug("{}, {}, currentStrategy:{}, selectedNode:{}", deviceId, seaId, strategy, selectedNode);

            Ip6Address localIp = msgContext.getMsg().getDstIp();
            MsgContext newMsgContext = ReselectNodeSeaepTask.getMsgContext(seaIdInfo, strategy, selectedNode, localIp);

            addConsumer.addSelectedDevice(selectedNode);
            addConsumer.incrementAndGetTryNum();

            // 创建task，增加resend,reselect,fail consumers
            MulticastCtlTaskEle taskEle = buildTaskEleBySentMsg(newMsgContext, true, seaIdInfo, addConsumer);
            addCtlMsgTask(taskEle);
            log.info("{}, {}, seqNum:{}, currentStrategy:{}, try {}, select pe:({},{}), ({},{})",
                    deviceId, seaIdInfo.getSeaId(), MsgUtil.getSeqNum(newMsgContext.getMsg()), strategy, addConsumer.getTryNum(),
                    selectedNode.getLeft().getDeviceId(), selectedNode.getLeft().getIp6Address(),
                    selectedNode.getRight().getDeviceId(), selectedNode.getRight().getIp6Address());

            return newMsgContext;
        }
        return null;
    }

    // 重新节点方法，在解析结果后的task中调用
    @Override
    public Pair<DeviceNodeInfo, DeviceNodeInfo> selectNode(MulticastSeaIdInfo seaIdInfo, ReselectNodeConsumer consumer) {
        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();

        // request processor调用，需要在所有策略中选择，直到选到为止
        if (Objects.isNull(consumer)) {
            log.warn("{} {} consumer is null", deviceId, seaId);
            return null;
        }
        // 其它task调用，在当前consumer查找节点(包括头铁)
        CtlMsgTaskConsumer.Type consumerType = consumer.getConsumerType();
        SelectNodeStrategy currentStrategy = SelectNodeStrategy.getSelectNodeStrategy(consumerType);
        if (currentStrategy == SelectNodeStrategy.UNDEFINE) {
            log.warn("{} {} cannot find strategy for {}", deviceId, seaId, consumerType);
            return null;
        }
        // 1.查找是否还有未选择的可用节点
        log.info("select in currentStrategy({}), {}, {}, try num:{}, usedDstNodes:{}, usedExtNodes:{}",
                currentStrategy, deviceId, seaId, consumer.getTryNum() + 1,
                consumer.getSelectedDevice().size(), consumer.getSelectedExtDevice().size());

        Pair<DeviceNodeInfo, DeviceNodeInfo> selectedNode = selectNode(seaIdInfo, consumer, false);

        // 2.如果还存在未选择的可用节点，直接返回
        if (Objects.isNull(selectedNode)) {
            // 3.如果没有未选择的可用节点，查看是否还有可选节点，如果有则头铁，即在已有节点中选择
            log.info("{} {} try {}(the {} times) hard-headed select", deviceId, seaId, currentStrategy, consumer.getTryNum() + 1);
            selectedNode = selectNode(seaIdInfo, consumer, true);
        }
        // 4.无任何可用节点（包括之前选过的节点）
        if (Objects.isNull(selectedNode)) {
            log.warn("no available pe, {}, {} currentStrategy({}), try num:{}",
                    deviceId, seaId, currentStrategy, consumer.getTryNum() + 1);
            return null;
        }
        consumer.addSelectedDevice(selectedNode);
        consumer.incrementAndGetTryNum();

        if (log.isDebugEnabled()) {
            log.debug("{}, {}, currentStrategy:{}, try {}, reselect pe:({}), ({})",
                    deviceId, seaIdInfo.getSeaId(), currentStrategy, consumer.getTryNum(),
                    selectedNode.getLeft(), selectedNode.getRight());
        }

        return selectedNode;
    }

    // return:<dst node,extAddr>
    private Pair<DeviceNodeInfo, DeviceNodeInfo> selectNode(MulticastSeaIdInfo seaIdInfo, ReselectNodeConsumer consumer,
                                                            boolean ignoreSelectedNodes) {
        SelectNodeStrategy strategy = SelectNodeStrategy.getSelectNodeStrategy(consumer.getConsumerType());
        Set<DeviceId> excludeExtNode = consumer.getSelectedExtDevice();

        Device.ISPType isp = seaIdInfo.getIsp();
        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();

        Optional<DeviceNodeInfo> selectedDstNode;
        Optional<DeviceNodeInfo> selectedExtNode;

        SelectNodeStrategy.SelectType selectType = SelectNodeStrategy.SelectType.EXT_NODE;
        // extNode 源或有流小节点
        if (strategy.isSource(selectType)) {
            // source ip
            DeviceNodeInfo sourcePe = DeviceNodeInfo.infoBuilder()
                    .ispType(isp)
                    .ip6Address(seaIdInfo.getSourcePeIp())
                    .build();
            selectedExtNode = Optional.of(sourcePe);
        } else {
            selectedExtNode = selectNode(seaIdInfo, consumer, selectType, ignoreSelectedNodes);
            // 如果为空，则在已选节点中选择最轻的 特殊情况
            if (!ignoreSelectedNodes && selectedExtNode.isEmpty() && CollectionUtils.isNotEmpty(excludeExtNode)) {
                selectedExtNode = selectNode(seaIdInfo, consumer, selectType, true, NodeFilter.TerminalType.WRR);
            }
        }

        if (selectedExtNode.isEmpty()) {
            log.warn("{} {} SelectNodeStrategy({}) has extNodes({}), exclude:{}", deviceId, seaId, strategy, false,
                    consumer.getSelectedDevice(selectType));
            return null;
        }

        selectType = SelectNodeStrategy.SelectType.DST_NODE;
        // dstNode 直接加入或回源时和extAddr一致，间接加入、间接回源需要选节点
        if (strategy.isDstAndExtNodeEquals()) {
            selectedDstNode = selectedExtNode;
        } else {
            selectedDstNode = selectNode(seaIdInfo, consumer, selectType, ignoreSelectedNodes);
        }

        if (selectedDstNode.isEmpty()) {
            log.warn("{} {} SelectNodeStrategy({}) has dstNodes({}), exclude:{}", deviceId, seaId, strategy, false,
                    consumer.getSelectedDevice(selectType));
            return null;
        }

        return Pair.of(selectedDstNode.get(), selectedExtNode.get());
    }

    private Optional<DeviceNodeInfo> selectNode(MulticastSeaIdInfo seaIdInfo, ReselectNodeConsumer consumer,
                                                SelectNodeStrategy.SelectType selectType, boolean ignoreSelectedNodes) {
        NodeFilter.TerminalType terminalType = NodeFilter.TerminalType.WRR;
        if (ignoreSelectedNodes) {
            terminalType = NodeFilter.TerminalType.RANDOM;
        }
        return selectNode(seaIdInfo, consumer, selectType, ignoreSelectedNodes, terminalType);
    }

    private Optional<DeviceNodeInfo> selectNode(MulticastSeaIdInfo seaIdInfo, ReselectNodeConsumer consumer,
                                                SelectNodeStrategy.SelectType selectType, boolean ignoreSelectedNodes,
                                                NodeFilter.TerminalType terminalType) {
        SelectNodeStrategy strategy = SelectNodeStrategy.getSelectNodeStrategy(consumer.getConsumerType());

        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();

        DefaultNodeInfo filterInfo = getFilterInfo(seaIdInfo, selectType, strategy);

        Set<DeviceId> excludeDevice = ignoreSelectedNodes ? Collections.emptySet() : consumer.getSelectedDevice(selectType);
        List<DeviceNodeInfo> nodes = getNodes(deviceId, seaId, strategy.needStream(selectType), strategy.isLittleNode(selectType), excludeDevice);

        if (CollectionUtils.isEmpty(nodes)) {
            log.debug("not exist nodes for {} {} {} {}, exclude:{}", deviceId, seaId, strategy,
                    selectType, excludeDevice);
            return Optional.empty();
        }

        if (log.isTraceEnabled()) {
            log.trace("{} {} {} {} {}", deviceId, seaId, strategy, selectType, nodes);
        }

        NodeFilterContext filterContext = new NodeFilterContext(filterInfo, nodes, terminalType);
        NodeFilterContext context = NodeFilterChain.valueOf(filterContext).process(filterContext);

        Optional<DeviceNodeInfo> selectNode;
        if (CollectionUtils.isEmpty(context.getNodes())) {
            selectNode = Optional.empty();
        } else {
            selectNode = Optional.ofNullable(context.getNodes().get(0));
        }
        return selectNode;
    }

    private static DefaultNodeInfo getFilterInfo(MulticastSeaIdInfo seaIdInfo, SelectNodeStrategy.SelectType selectType,
                                                 SelectNodeStrategy strategy) {
        Device.ISPType isp = seaIdInfo.getIsp();
        return DefaultNodeInfo.builder()
                .upBandwidthLoadRate(strategy.getLoadLevel(selectType).getLoadRate())
                .ispType(isp)
                .build();
    }

    protected void recoverAllEntries(DeviceId deviceId) {
        Collection<MulticastSeaIdInfo> seaIdInfos = multicastDao.queryAllSeaIdInfo(deviceId);
        if (CollectionUtils.isEmpty(seaIdInfos)) {
            return;
        }
        // 遍历所有的seaId, 加载表项
        seaIdInfos.stream().filter(Objects::nonNull)
                .forEach(seaIdInfo -> {
                    if (seaIdInfo.getMulticastState().isSuccess() || isSourcePe(deviceId)) {
                        log.debug("deviceId:{},recover seaid:{}", deviceId, seaIdInfo.getSeaId());
                        addOrRemoveData1Entry(MulticastFlowService.Command.ADD, deviceId, seaIdInfo);
                    }
                });
    }

    @Override
    public void removeAllEntries(DeviceId deviceId) {
        multicastFlowService.removeAllEntries(deviceId);
    }

    @Override
    public void addOrRemoveData1Entry(MulticastFlowService.Command command, DeviceId deviceId, MulticastSeaIdInfo seaIdInfo) {
        multicastFlowService.addOrRemoveData1Entry(command, deviceId, isLittleNode(deviceId), seaIdInfo);
    }

    // IP改变，index不变
    @Override
    public Long updateTable2Ip(DeviceId deviceId, Ip6Address oldIp, Ip6Address newIp) {
        return multicastFlowService.updateTable2Ip(deviceId, oldIp, newIp);
    }

    // 设备下线，删除IP和表项
    @Override
    public Long removeTable2Ip(DeviceId deviceId, Ip6Address ip) {
        return multicastFlowService.removeTable2Ip(deviceId, ip);
    }

    // 警告
    @Override
    public void sendAlarm(MulticastAlarmType appAlarmType, AlarmInfo.AlarmLevel alarmLevel, String alarmContent) {
        applicationAlarmService.sendAlarm(new AlarmInfo(appAlarmType, alarmLevel, alarmContent));
    }

    @Override
    public void asyncRun(Runnable task) {
        taskExecuteService.execute(task, TaskPriority.LEVEL_4);
    }
}
