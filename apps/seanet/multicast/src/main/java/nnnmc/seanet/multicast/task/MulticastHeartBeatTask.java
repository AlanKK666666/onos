package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastAlarmType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.processor.MulticastCtlMsgProcessor;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Date;
import java.util.Objects;
import java.util.Optional;

public class MulticastHeartBeatTask implements Runnable {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private MulticastService multicastService;

    private MulticastHeartBeatTask() {
    }

    public static MulticastHeartBeatTask valueOf(MulticastService multicastService) {
        Objects.requireNonNull(multicastService);
        MulticastHeartBeatTask task = new MulticastHeartBeatTask();
        task.multicastService = multicastService;
        return task;
    }

    public MulticastService getMulticastService() {
        return multicastService;
    }

    @Override
    public void run() {
        Collection<MulticastSeaIdInfo> seaIdInfos = multicastService.queryAllSeaIdInfo();
        if (CollectionUtils.isEmpty(seaIdInfos)) {
            return;
        }
        // 遍历所有的seaId, 检查downStream是否超时
        seaIdInfos.stream().filter(Objects::nonNull)
                .forEach(seaIdInfo -> {
                    DeviceId deviceId = seaIdInfo.getDeviceId();
                    if (!ClusterHelper.isMasterOrLeader(deviceId)) {
                        multicastService.removeSeaIdInfoCache(deviceId);
                        return;
                    }
                    Ip6Address localIp = getLocalIp(seaIdInfo);
                    // 发心跳消息
                    sendHeartbeat(seaIdInfo, localIp);

                    if (MapUtils.isEmpty(seaIdInfo.getDownStreamInfos())) {
                        SeaId seaId = seaIdInfo.getSeaId();
                        log.warn("current seaIdInfo dont have downStream, remove it {} {}", deviceId, seaId);
                        multicastService.removeSeaIdInfo(deviceId, seaId);
                        return;
                    }
                    seaIdInfo.getDownStreamInfos().forEach((multicastNode, downStream) -> {
                        generatePruneMsg(seaIdInfo, localIp, downStream);
                    });
                });
    }

    private Ip6Address getLocalIp(MulticastSeaIdInfo seaIdInfo) {
        DeviceId deviceId = seaIdInfo.getDeviceId();
        MulticastNode upStreamNode = seaIdInfo.getUpStreamNode();
        Device.ISPType ispType = null;
        if (Objects.nonNull(upStreamNode) && upStreamNode.isIP()) {
            ispType = multicastService.getIsp(upStreamNode.getIpValue());
        }
        if (Objects.isNull(ispType) || Objects.equals(Device.ISPType.CHINA_DEFAULT, ispType)) {
            ispType = seaIdInfo.getIsp();
        }
        Optional<Ip6Address> localIpOpt = multicastService.getLocalIp(deviceId, ispType);

        Device.ISPType finalIspType = ispType;
        return localIpOpt.orElseGet(() -> {
            log.debug("cannot find ip for isp:{} {}, reselect ip", finalIspType, deviceId);
            return multicastService.getLocalIp(deviceId);
        });
    }

    private void generatePruneMsg(MulticastSeaIdInfo seaIdInfo, Ip6Address localIp, MulticastDownStream downStream) {
        if (!downStream.isTimeout()) {
            return;
        }
        logRecordAndSendAlarm(seaIdInfo, downStream);

        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();

        Ip6Address srcIp = downStream.isIP() ? downStream.getDownStreamNode().getIpValue() : localIp;

        MulticastCtlMsg pruneMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId,
                        srcIp, localIp, localIp)
                .addCustomInfo(MsgUtil.CLUSTER_OUT);
        pruneMsg.addCustomInfo(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes());

        MsgContext ctx = MsgContext.createContext(deviceId, downStream.getDownStreamNode(), pruneMsg);

        Optional<MulticastCtlMsgProcessor> processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(pruneMsg.getMsgType());
        processor.ifPresent(process -> {
            try {
                log.info("{} timeout to prune {} {}", downStream.getDownStreamNode(),
                        seaIdInfo.getDeviceId(), seaIdInfo.getSeaId());
                process.process(ctx);
            } catch (Exception e) {
                log.error("process prune error when downStream timeout, {}", e.getMessage());
            }
        });
    }

    private void logRecordAndSendAlarm(MulticastSeaIdInfo seaIdInfo, MulticastDownStream downStream) {
        String downstreamDesc = getDownstreamNode(downStream);
        String currentNodeDesc = multicastService.getDeviceDesc(seaIdInfo.getDeviceId());
        log.error("{} {} heartbeat timeout, downstream={}, timeout config:{} ms", currentNodeDesc, seaIdInfo.getSeaId(),
                downstreamDesc, AppConfig.getHeartbeatTimeout());

        multicastService.sendAlarm(MulticastAlarmType.HB_ABNORMAL, AlarmInfo.AlarmLevel.CRITICAL,
                "deviceId=" + currentNodeDesc + ", seaId=" + seaIdInfo.getSeaId()
                        + ", downStream=" + downstreamDesc + " heartbeat timeout");

        if (downStream.isPort()) {
            return;
        }
        Optional<DeviceId> downstreamId = multicastService.getDeviceId(downStream.getDownStreamNode().getIpValue());
        if (downstreamId.isEmpty()) {
            return;
        }
        MulticastSeaIdInfo downstreamInfo = multicastService.querySeaIdInfo(downstreamId.get(), seaIdInfo.getSeaId());
        if (Objects.isNull(downstreamInfo)) {
            return;
        }
        log.warn("{} {} last send heartbeat to {}, time: {}", downstreamId.get(), seaIdInfo.getSeaId(),
                downstreamInfo.getUpStreamNode(), downstreamInfo.getHeartbeatSendTime());
    }

    private String getDownstreamNode(MulticastDownStream downStream) {
        String deviceDesc = multicastService.getDeviceDesc(downStream.getDownStreamNode());
        return deviceDesc + ", localIp=" + downStream.getLocalIp()
                + ", downstreamState=" + downStream.getDownStreamState()
                + ", updateTime=" + downStream.getTimeout();
    }

    private void sendHeartbeat(MulticastSeaIdInfo seaIdInfo, Ip6Address localIp) {
        DeviceId deviceId = seaIdInfo.getDeviceId();
        SeaId seaId = seaIdInfo.getSeaId();
        MulticastNode upStream = seaIdInfo.getUpStreamNode();

        if (!canSendHeartbeat(seaIdInfo, localIp)) {
            return;
        }

        Ip6Address upStreamIp = upStream.isIP() ? upStream.getIpValue() : localIp;
        MulticastCtlMsg heartbeat = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.HEARTBEAT, seaId,
                localIp, upStreamIp, upStreamIp);
        MsgContext ctx = MsgContext.createContext(deviceId, heartbeat, upStream);

        log.debug("{} {} {} send heartbeat to {}", deviceId, seaId, localIp, upStream);
        multicastService.updateHeartbeatSendTime(deviceId, seaId);
        multicastService.sendMulticastMsg(ctx, seaIdInfo);
    }

    private boolean canSendHeartbeat(MulticastSeaIdInfo seaIdInfo, Ip6Address localIp) {
        DeviceId deviceId = seaIdInfo.getDeviceId();
        MulticastNode upStream = seaIdInfo.getUpStreamNode();

        if (Objects.isNull(localIp) || localIp.isZero()) {
            log.debug("{} local ip invalid", deviceId);
            return false;
        }

        if (!ClusterHelper.checkPofAndMaster(deviceId)) {
            log.debug("{} is not master", deviceId);
            return false;
        }

        if (!seaIdInfo.getMulticastState().isSuccess() || Objects.isNull(upStream)) {
            return false;
        }
        Date lastDate = seaIdInfo.getHeartbeatSendTime();
        return Objects.nonNull(lastDate) && isTimeout(lastDate);
    }

    private boolean isTimeout(Date lastDate) {
        return System.currentTimeMillis() >= lastDate.getTime() + AppConfig.getHeartbeatInterval();
    }
}
