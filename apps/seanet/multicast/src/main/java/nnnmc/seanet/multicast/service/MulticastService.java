package nnnmc.seanet.multicast.service;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastAlarmType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.service.impl.MulticastFlowServiceImpl;
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;
import nnnmc.seanet.multicast.task.consumer.ReselectNodeConsumer;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface MulticastService {
    boolean isDeviceReady(DeviceId deviceId);

    void removeNodeInfo();

    void resetLittleNodeWeight();

    Map<TaskKey, MulticastCtlTaskEle> getAllCtlMsgTask();

    void updateDevice(DeviceId deviceId, boolean online);

    /**
     * 获取当前控制器上可用的设备集合
     *
     * @param includeLittleNodes 是否包含小节点
     * @param includeSource      是否包含源PE
     * @return 当前控制器上可用的设备集合
     */
    Set<DeviceId> getAvailableDevices(boolean includeLittleNodes, boolean includeSource);

    void replayAck(MsgContext msgContext);

    boolean addCtlMsgTask(List<MsgContext> msgCtxList, MsgContext receiveContext);

    void invalidTask(TaskKey taskKey);

    void changeConsumerTryNum(TaskKey taskKey, CtlMsgTaskConsumer.Type consumerType, int tryNum);

    void processTableReady(Device device);

    void processAppStarted();

    void processAppClosed();

    /**
     * 处理流的IP变化
     *
     * @param seaIdInfo 更新的流信息
     * @param newIp 新的IP
     * @param oldIp 旧的IP
     * @return 发出的组播消息上下文列表
     */

    List<MsgContext> processIpUpdated(MulticastSeaIdInfo seaIdInfo, Ip6Address newIp, Ip6Address oldIp);

    /**
     * 处理本节点interface更新
     *
     * @param deviceId 设备ID
     * @param newIp 新的IP
     * @param oldIp 旧的IP
     */
    void processLocalIpUpdated(DeviceId deviceId, Ip6Address newIp, Ip6Address oldIp);

    Optional<TaskKey> updateCtlMsgTask(MsgContext msgCtx, MulticastSeaIdInfo seaIdInfo);

    boolean consumeWhenNotGraftOk(MsgContext receiveCtx);

    boolean needReselectNodeFor(MsgContext msgContext);

    boolean consumeTask(TaskKey taskKey);

    void removeCtlMsgTaskEle(TaskKey taskKey);

    void addCtlMsgTask(MulticastCtlTaskEle taskEle);

    boolean isSourcePe(DeviceId deviceId);

    boolean isLittleNode(DeviceId deviceId, Ip6Address ip6Address);

    boolean isEdgeProvider(MulticastSeaIdInfo seaIdInfo);

    boolean isLittleNode(DeviceId deviceId);

    Optional<Pair<AppConfig.LoadLevel, Float>> getLoadLevel(DeviceId deviceId);

    void calculateNodeLoad(DeviceId deviceId, Ip6Address ip6Address);

    void calculateCurrentInfo(DeviceId deviceId, Ip6Address ip6Address);

    void updateLittleNodeInfo(DeviceNodeInfo nodeInfo);

    boolean sendMulticastMsg(MsgContext ctx, final MulticastSeaIdInfo seaIdInfo);

    boolean sendMulticastMsg(MsgContext ctx, final MulticastSeaIdInfo seaIdInfo, boolean justSend);

    boolean sendBandWidthQueryAck(DeviceId deviceId, Ip6Address dstIp);

    void bulkWriteSeaIdInfo();

    Collection<MulticastSeaIdInfo> queryAllSeaIdInfo();

    MulticastSeaIdInfo querySeaIdInfo(DeviceId deviceId, SeaId seaId);

    boolean addSeaIdInfo(MulticastSeaIdInfo newSeaIdInfo);

    boolean removeSeaIdInfo(DeviceId deviceId, SeaId seaId);

    void removeSeaIdInfoCache(DeviceId deviceId);

    boolean updateUpStream(DeviceId deviceId, SeaId seaId, MulticastNode upStream);

    boolean updateMulticastState(DeviceId deviceId, SeaId seaId, MulticastState newState, MulticastState originState);

    boolean updateTreeLevel(DeviceId deviceId, SeaId seaId, int treeLevel);

    boolean addDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream);

    boolean removeDownStream(DeviceId deviceId, SeaId seaId, MulticastNode downStream);

    void removeDownStreamAndUpdateFlowEntry(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream);

    boolean updateDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream);

    boolean updateDownStreamTimeout(DeviceId deviceId, SeaId seaId, MulticastNode downStreamNode);

    void updateHeartbeatSendTime(DeviceId deviceId, SeaId seaId);

    boolean isLocalIp(DeviceId deviceId, IpAddress dstIp);

    Optional<Ip6Address> getLocalIp(DeviceId deviceId, Device.ISPType ispType);

    Ip6Address getLocalIp(DeviceId deviceId);

    Set<Ip6Address> getLocalIps(DeviceId deviceId);

    Optional<DeviceId> getDeviceId(Ip6Address deviceIp);

    String getDeviceDesc(DeviceId deviceId);

    String getDeviceDesc(MulticastNode multicastNode);

    /**
     * 获取指定IP的运营商
     *
     * @param ip6Address 查询的ip
     * @return 运营商信息
     */
    Device.ISPType getIsp(Ip6Address ip6Address);

    /**
     * 获取指定设备的运营商
     *
     * @param deviceId     设备ID
     * @param localIp      要查询的ip
     * @param isLittleNode 设备是否是小节点
     * @return 运营商信息
     */
    Device.ISPType getIsp(DeviceId deviceId, Ip6Address localIp, boolean isLittleNode);

    Set<Ip6Address> getSeaIdIps(DeviceId deviceId, SeaId seaId);

    /**
     * 根据seaId获取当前承载这路流的节点
     *
     * @param seaId 要查找的seaId
     * @return 当前承载这路流的节点deviceId集合
     */
    Set<DeviceId> getSEAIDNodes(DeviceId deviceId, SeaId seaId);

    Set<DeviceId> getSEAIDNodes(DeviceId deviceId, SeaId seaId, Device.ISPType ispType);

    boolean needUpdateResolve(DeviceId deviceId, boolean isLittleNode);

    void registerSeaId(DeviceId deviceId, SeaId seaId, Ip6Address na);

    void unregisterSeaId(DeviceId deviceId, SeaId seaId, Ip6Address na);

    void querySeaId(DeviceId deviceId, SeaId seaId, Runnable callback);

    MsgContext selectNodeInAllStrategy(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo);

    Pair<DeviceNodeInfo, DeviceNodeInfo> selectNode(MulticastSeaIdInfo seaIdInfo, ReselectNodeConsumer consumer);

    void removeAllEntries(DeviceId deviceId);

    void addOrRemoveData1Entry(MulticastFlowServiceImpl.Command command, DeviceId deviceId, MulticastSeaIdInfo seaIdInfo);

    Long updateTable2Ip(DeviceId deviceId, Ip6Address oldIp, Ip6Address newIp);

    Long removeTable2Ip(DeviceId deviceId, Ip6Address ip);

    void sendAlarm(MulticastAlarmType appAlarmType, AlarmInfo.AlarmLevel alarmLevel, String alarmContent);

    void asyncRun(Runnable task);
}
