package nnnmc.seanet.controller.multipath.seaep;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import nnnmc.seanet.controller.multipath.beans.MiddleNodeResolve;
import nnnmc.seanet.controller.multipath.beans.MultipathAlarmType;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.beans.SeaIdNa;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.TaskPriority;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class SeaepServiceImply implements SeaepService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private int udpPort;
    private SocketService socketService;
    private TaskExecuteService taskExecuteService;
    private ApplicationAlarmService applicationAlarmService;

    private final SeaepSocketListener seaepSocketListener = new SeaepSocketListener();
    private final Map<Integer, SeaepMsgCtx> seaepMsgCache = new ConcurrentHashMap<>();
    private final Cache<DeviceId, Cache<SeaId, List<Ip6Address>>> seaepIpsCache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .build();
    private final Map<SeaIdNa, SeaepMsgCtx> failedMsgCache = new ConcurrentHashMap<>();

    private SeaepServiceImply() {
    }

    private static class SingleTonHolder {
        private static final SeaepServiceImply INSTANCE = new SeaepServiceImply();
    }

    public static SeaepServiceImply getInstance() {
        return SingleTonHolder.INSTANCE;
    }

    public static SeaepService init(SocketService socketService,
                                    TaskExecuteService taskExecuteService,
                                    ApplicationAlarmService applicationAlarmService,
                                    int udpPort) {
        SingleTonHolder.INSTANCE.udpPort = udpPort;
        SingleTonHolder.INSTANCE.socketService = socketService;
        SingleTonHolder.INSTANCE.taskExecuteService = taskExecuteService;
        SingleTonHolder.INSTANCE.applicationAlarmService = applicationAlarmService;

        SeaepServiceImply instance = getInstance();
        instance.seaepSocketListener.setSeaepService(instance);
        instance.socketService.registerListener(udpPort, instance.seaepSocketListener);

        return instance;
    }

    @Override
    public void stop() {
        this.socketService.unRegisterListener(udpPort, seaepSocketListener);
        seaepMsgCache.values().stream()
                .filter(ctx -> Objects.nonNull(ctx.getTask()))
                .forEach(ctx -> ctx.getTask().cancel());
        seaepMsgCache.clear();
        seaepIpsCache.asMap().forEach((k, v) -> v.invalidateAll());
        seaepIpsCache.invalidateAll();
        failedMsgCache.clear();
    }

    @Override
    public boolean sendSeaepMsg(SeaepMsgCtx msgCtx) {
        if (Objects.isNull(msgCtx) || Objects.isNull(msgCtx.getMsg())) {
            log.error("msgCtx or msg is null");
            return false;
        }

        setResendTask(msgCtx);

        msgCtx.setLastSentTime(System.currentTimeMillis());

        Set<SeaepInfo> seaepInfoList = msgCtx.getSeaepInfos();
        if (Objects.isNull(seaepInfoList)) {
            log.warn("seaepInfo is null:{}", msgCtx.getLevel());
            return false;
        }
        seaepInfoList.forEach(seaepInfo -> {
            socketService.send(udpPort, seaepInfo.getIp().toInetAddress(), seaepInfo.getPort(), msgCtx.getMsg().getmsgBuf());
        });

        return true;
    }

    @Override
    public void registerSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback) {
        //删除失败队列中记录
        removeFailedMsgFromCache(seaId, na);

        SeaepMsgType msgType = SeaepMsgType.SEAEP_UNDEFINE;
        Map<SeaepLevel,Set<SeaepInfo>> deviceSeaepInfos = AppConfig.getSeaepLevel(dpid);
        if (MapUtils.isEmpty(deviceSeaepInfos)) {
            log.warn("this device({}) has no seaep setting!", dpid.toString());
            if (Objects.nonNull(callback)) {
                callback.run();
            }
            return;
        }
        for (Map.Entry<SeaepLevel,Set<SeaepInfo>> entry: deviceSeaepInfos.entrySet()) {
            if (entry.getKey() == SeaepLevel.GLOBAL) {
                msgType = SeaepMsgType.SEAEP_GLB_REG_REQ;
            } else {
                msgType = SeaepMsgType.SEAEP_EHN_REG_REQ;
            }
            SeaepMsg msg = SeaepMsg.createMsg(msgType, seaId, na, (byte) 1);
            SeaepMsgCtx msgCtx = SeaepMsgCtx.createContext(dpid, msg, entry.getKey(), entry.getValue());
            msgCtx.setCallback(callback);
            msgCtx.setRemainSendTimes(AppConfig.getSeaepRetryTimes());
            this.sendSeaepMsg(msgCtx);
        }
    }

    @Override
    public void unregisterSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback) {
        SeaepMsgType msgType = SeaepMsgType.SEAEP_UNDEFINE;
        Map<SeaepLevel,Set<SeaepInfo>> deviceSeaepInfos = AppConfig.getSeaepLevel(dpid);
        if (MapUtils.isEmpty(deviceSeaepInfos)) {
            log.warn("this device({}) has no seaep setting!", dpid.toString());
            if (Objects.nonNull(callback)) {
                callback.run();
            }
            return;
        }
        for (Map.Entry<SeaepLevel,Set<SeaepInfo>> entry: deviceSeaepInfos.entrySet()) {
            if (entry.getKey() == SeaepLevel.GLOBAL) {
                msgType = SeaepMsgType.SEAEP_GLB_UNR_REQ;
            } else {
                msgType = SeaepMsgType.SEAEP_EHN_UNR_REQ;
            }
            SeaepMsg msg = SeaepMsg.createMsg(msgType, seaId, na, (byte) 1);
            SeaepMsgCtx msgCtx = SeaepMsgCtx.createContext(dpid, msg, entry.getKey(), entry.getValue());
            msgCtx.setCallback(callback);
            msgCtx.setRemainSendTimes(AppConfig.getSeaepRetryTimes());
            this.sendSeaepMsg(msgCtx);
        }
    }

    @Override
    public void unregisterSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback, Map<SeaepLevel, Set<SeaepInfo>> deviceSeaepInfos) {
        SeaepMsgType msgType = SeaepMsgType.SEAEP_UNDEFINE;
        if (MapUtils.isEmpty(deviceSeaepInfos)) {
            if (Objects.nonNull(callback)) {
                callback.run();
            }
            return;
        }
        for (Map.Entry<SeaepLevel,Set<SeaepInfo>> entry: deviceSeaepInfos.entrySet()) {
            if (entry.getKey() == SeaepLevel.GLOBAL) {
                msgType = SeaepMsgType.SEAEP_GLB_UNR_REQ;
            } else {
                msgType = SeaepMsgType.SEAEP_EHN_UNR_REQ;
            }
            SeaepMsg msg = SeaepMsg.createMsg(msgType, seaId, na, (byte) 1);
            SeaepMsgCtx msgCtx = SeaepMsgCtx.createContext(dpid, msg, entry.getKey(), entry.getValue());
            msgCtx.setCallback(callback);
            msgCtx.setRemainSendTimes(AppConfig.getSeaepRetryTimes());
            this.sendSeaepMsg(msgCtx);
        }
    }

    @Override
    public void querySeaId(DeviceId dpid, SeaId seaId, Runnable callback) {
        SeaepMsgType msgType = SeaepMsgType.SEAEP_UNDEFINE;
        Map<SeaepLevel,Set<SeaepInfo>> deviceSeaepInfos = AppConfig.getSeaepLevel(dpid);
        if (MapUtils.isEmpty(deviceSeaepInfos)) {
            log.warn("this device({}) has no seaep setting!", dpid.toString());
            if (Objects.nonNull(callback)) {
                callback.run();
            }
            return;
        }
        for (Map.Entry<SeaepLevel,Set<SeaepInfo>> entry: deviceSeaepInfos.entrySet()) {
            if (entry.getKey() == SeaepLevel.GLOBAL) {
                msgType = SeaepMsgType.SEAEP_GLB_QRY_REQ;
            } else {
                msgType = SeaepMsgType.SEAEP_EHN_QRY_REQ;
            }
            SeaepMsg msg = SeaepMsg.createMsg(msgType, seaId, Ip6Address.ZERO, (byte) 1);
            SeaepMsgCtx msgCtx = SeaepMsgCtx.createContext(dpid, msg, entry.getKey(), entry.getValue());
            msgCtx.setCallback(callback);
            msgCtx.setRemainSendTimes(AppConfig.getSeaepRetryTimes());
            this.sendSeaepMsg(msgCtx);
        }
    }

    @Override
    public int getSrcPort() {
        return udpPort;
    }

    @Override
    public boolean checkSeaepIp(IpAddress ip) {
        return AppConfig.getSeaepInfoMap().values().stream()
                .flatMap(Set::stream)
                .anyMatch(seaepInfo -> seaepInfo.getIp().equals(ip));
    }

    @Override
    public Optional<SeaepMsgCtx> getSeaepMsgCtx(DeviceId deviceId, SeaId seaId){
        return seaepMsgCache.values().stream()
                .filter(msgCtx -> msgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_GLB_QRY_REQ)||msgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_EHN_QRY_REQ))
                .filter(msgCtx -> msgCtx.getMsg().getSeaId().equals(seaId))
                .findFirst();
    }

    @Override
    public SeaepMsgCtx getSeaepMsgCtx(int requestId) {
        return seaepMsgCache.get(requestId);
    }

    @Override
    public boolean removeSeaepMsgCtx(int requestId) {
        SeaepMsgCtx ctx = getSeaepMsgCtx(requestId);
        if (Objects.isNull(ctx)) {
            log.warn("cannot find ctx for {}", requestId);
            return false;
        }
        if (Objects.nonNull(ctx.getTask())) {
            log.debug("remove {} msgCtx.task {}", requestId, ctx.getTask().cancel());
        }
        return Objects.nonNull(seaepMsgCache.remove(requestId));
    }

    @Override
    public Optional<Cache<SeaId, List<Ip6Address>>> getIpsFromCache(DeviceId dpid) {
        return Optional.ofNullable(seaepIpsCache.getIfPresent(dpid));
    }

    @Override
    public List<Ip6Address> getIpsFromCache(DeviceId dpid, SeaId seaId) {
        if (dpid.equals(DeviceId.NONE)) {
            return seaepIpsCache.asMap().values().stream()
                    .flatMap(seaIdMap -> seaIdMap.asMap().values().stream())
                    .flatMap(List::stream)
                    .collect(Collectors.toList());
        }
        Cache<SeaId, List<Ip6Address>> seaIdListCache = seaepIpsCache.getIfPresent(dpid);
        if (Objects.isNull(seaIdListCache)) {
            return Collections.emptyList();
        }
        List<Ip6Address> ipList = seaIdListCache.getIfPresent(seaId);
        return Objects.isNull(ipList) ? Collections.emptyList() : ipList;
    }

    @Override
    public void addIpsToCache(DeviceId dpid, SeaId seaId, List<Ip6Address> ips) {
        List<Ip6Address> newIps = getIpsFromCache(dpid, seaId);
        if (CollectionUtils.isEmpty(newIps)) {
            updateIpsToCache(dpid, seaId, ips);
        }
        else {
            // 使用HashSet去除重复项
            Set<Ip6Address> set = new HashSet<>(newIps);
            set.addAll(ips);
            List<Ip6Address> resultList = new ArrayList<>(set);

            updateIpsToCache(dpid, seaId, resultList);
        }
    }

    @Override
    public void updateIpsToCache(DeviceId dpid, SeaId seaId, List<Ip6Address> ips) {
        seaepIpsCache.get(dpid, k -> Caffeine.newBuilder()
                        .expireAfterWrite(AppConfig.getCheckSeaepTimeoutInterval(), TimeUnit.MILLISECONDS)
                        .removalListener(((key, value, cause) -> {
                            if (Objects.equals(cause, RemovalCause.REPLACED)) {
                                log.debug("inner cache {} {}, cause:{}", key, value, cause);
                            } else {
                                log.info("inner cache {} {}, cause:{}", key, value, cause);
                            }
                        }))
                        .maximumSize(10_000)
                        .build())
                .put(seaId, ips);
    }

    @Override
    public void removeIpsFromCache(DeviceId dpid) {
        seaepIpsCache.invalidate(dpid);
    }

    @Override
    public void removeIpsFromCache(DeviceId dpid, SeaId seaId) {
        getIpsFromCache(dpid).ifPresent(cache -> cache.invalidate(seaId));
    }

    @Override
    public void setResendTask(SeaepMsgCtx msgCtx) {
        if (Objects.isNull(msgCtx) || Objects.isNull(msgCtx.getMsg())) {
            log.error("msgCtx or msg is null");
            return;
        }
        SeaepMsg msg = msgCtx.getMsg();
        seaepMsgCache.putIfAbsent(msg.getRequestId(), msgCtx);
        SeaepMsgTask task = SeaepMsgTask.valueOf(this, msg.getRequestId());
        msgCtx.setTask(taskExecuteService.schedule(task, AppConfig.getSeaepTimeout(), TimeUnit.MILLISECONDS));
    }

    @Override
    public void sendAlarm(MultipathAlarmType appAlarmType, AlarmInfo.AlarmLevel alarmLevel, String alarmContent){
        applicationAlarmService.sendAlarm(new AlarmInfo(appAlarmType, alarmLevel, alarmContent));
    }

    @Override
    public boolean processCallback(SeaepMsgCtx msgCtx) {
        try {
            msgCtx.getCallback().ifPresent(task -> taskExecuteService.execute(task, TaskPriority.LEVEL_4));
        } catch (Exception e) {
            StackTraceElement[] stackTrace = e.getStackTrace();
            log.error("run callback for {} {} {} error, e:{}, error at:{}", msgCtx.getDeviceId(), msgCtx.getMsg().getType(), msgCtx.getMsg().getSeaId(),
                    e, (stackTrace == null || stackTrace.length == 0) ? null : stackTrace[0]);
        }
        return true;
    }

    @Override
    public Map<SeaIdNa, SeaepMsgCtx> getFailedMsgs() {
        return failedMsgCache;
    }

    @Override
    public Map<Integer, SeaepMsgCtx> getSeaepMsgCache() { return seaepMsgCache; }

    @Override
    public void addFailedMsgToCache(SeaepMsgCtx msgCtx) {
        SeaIdNa seaIdNa = SeaIdNa.valueOf(msgCtx.getMsg().getSeaId(), msgCtx.getMsg().getNa());
        SeaepMsgCtx oldCtx = failedMsgCache.get(seaIdNa);
        if (Objects.isNull(oldCtx)) {
            failedMsgCache.put(seaIdNa, msgCtx);
            return;
        }
        // 之前没注册成功，也不需要一直去注销
        if (oldCtx.getMsg().isRegisterMsg() && msgCtx.getMsg().isUnRegisterMsg()) {
            log.info("{} is not register success, not to unRegisterMsg", seaIdNa);
            failedMsgCache.remove(seaIdNa);
            return;
        }
        failedMsgCache.put(seaIdNa, msgCtx);
    }

    @Override
    public SeaepMsgCtx removeFailedMsgFromCache(SeaId seaId, Ip6Address na) {
        return failedMsgCache.remove(SeaIdNa.valueOf(seaId, na));
    }

}

