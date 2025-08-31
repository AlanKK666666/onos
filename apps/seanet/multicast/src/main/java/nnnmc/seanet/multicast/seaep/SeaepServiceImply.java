package nnnmc.seanet.multicast.seaep;

import com.github.benmanes.caffeine.cache.RemovalCause;
import com.github.benmanes.caffeine.cache.Scheduler;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.bean.SeaIdNa;
import nnnmc.seanet.multicast.constant.MulticastAlarmType;

import nnnmc.seanet.multicast.utils.CommonUtil;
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

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

public class SeaepServiceImply implements SeaepService {
    private static final Logger log = LoggerFactory.getLogger(SeaepServiceImply.class);

    private int udpPort;
    private SocketService socketService;
    private TaskExecuteService taskExecuteService;
    private ApplicationAlarmService applicationAlarmService;

    private final SeaepSocketListener seaepSocketListener = new SeaepSocketListener();
    private final Cache<Integer, SeaepMsgCtx> seaepMsgCache = Caffeine.newBuilder()
            .expireAfterWrite(AppConfig.getSeaepTimeout(), TimeUnit.MILLISECONDS)
            .scheduler(Scheduler.systemScheduler())
            .removalListener(((key, value, cause) -> {
                if (Objects.equals(cause, RemovalCause.EXPIRED)) {
                    processSeaepMsgTimeout((Integer) key, (SeaepMsgCtx) value);
                    return;
                }
                log.debug("inner cache {} {}, cause:{}", key, value, cause);
            }))
            .build();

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

    private Cache<SeaId, List<Ip6Address>> initSeaIdIpCache() {
        return Caffeine.newBuilder()
                .expireAfterWrite(AppConfig.getCheckSeaepTimeoutInterval(), TimeUnit.MILLISECONDS)
                .removalListener((key, value, cause) -> {
                    if (Objects.equals(cause, RemovalCause.REPLACED)) {
                        log.trace("inner cache {} {}, cause:{}", key, value, cause);
                    } else {
                        log.info("inner cache {} {}, cause:{}", key, value, cause);
                    }
                })
                .maximumSize(10_000)
                .build();
    }

    @Override
    public void stop() {
        this.socketService.unRegisterListener(udpPort, seaepSocketListener);
        seaepMsgCache.invalidateAll();
        seaepIpsCache.asMap().forEach((k, v) -> v.invalidateAll());
        seaepIpsCache.invalidateAll();
        failedMsgCache.clear();
    }

    private void processSeaepMsgTimeout(Integer requestId, SeaepMsgCtx msgCtx) {
        if (msgCtx.needResend()) {
            handleResend(msgCtx);
            return;
        }
        handleSeaepFailed(requestId, msgCtx);
    }

    private void handleSeaepFailed(Integer requestId, SeaepMsgCtx msgCtx) {
        this.processCallback(msgCtx);

        SeaepMsg seaepMsg = msgCtx.getMsg();
        String requestIdStr = seaepMsg.getRequestIdStr();

        // 加入失败队列
        // 注册或注销收到结果后不调用回调，只有超时失败时加入队列
        if (shouldAddToFailedMsgCache(msgCtx)) {
            log.info("addFailedMsgToCache {} {} {} {}, requestId:{}", seaepMsg.getType(), msgCtx.getDeviceId(),
                    seaepMsg.getSeaId(), seaepMsg.getNa(), requestIdStr);
            this.addFailedMsgToCache(msgCtx);
        }

        sendAlarmIfNeeded(msgCtx, requestIdStr);
    }

    private void sendAlarmIfNeeded(SeaepMsgCtx msgCtx, String requestIdStr) {
        Set<SeaepInfo> seaepInfoList = AppConfig.getSeaepInfo(msgCtx.getDeviceId(), msgCtx.getLevel());
        if (Objects.isNull(seaepInfoList)) {
            return;
        }
        seaepInfoList.forEach(seaepInfo -> sendAlarm(msgCtx.getMsg(), requestIdStr, seaepInfo));
    }

    private void sendAlarm(SeaepMsg seaepMsg, String requestIdStr, SeaepInfo seaepInfo) {
        StringBuilder alarmInfo = new StringBuilder()
                .append("requestId=").append(requestIdStr)
                .append(", SEAID=").append(seaepMsg.getSeaId().getSeaIdStr());

        String ipInfo = seaepInfo.getIp().toString();
        int srcPort = this.getSrcPort();
        int dstPort = seaepInfo.getPort();

        if (seaepMsg.isRegisterMsg()) {
            sendAlarm(MulticastAlarmType.SEAEPREGISTER_ERROR, AlarmInfo.AlarmLevel.CRITICAL,
                    alarmInfo.append(", na=").append(seaepMsg.getNa().toString())
                            .append(", IP=").append(ipInfo)
                            .append(", localport=").append(srcPort)
                            .append(", dstport=").append(dstPort).toString());
        } else if (seaepMsg.isQueryMsg()) {
            sendAlarm(MulticastAlarmType.SEAEPQUERY_NORESP, AlarmInfo.AlarmLevel.CRITICAL,
                    alarmInfo.append(", IP=").append(ipInfo)
                            .append(", localport=").append(srcPort)
                            .append(", dstport=").append(dstPort).toString());
        }
    }

    private boolean shouldAddToFailedMsgCache(SeaepMsgCtx msgCtx) {
        SeaepMsg seaepMsg = msgCtx.getMsg();
        return seaepMsg.isRegisterMsg() || seaepMsg.isUnRegisterMsg();
    }

    private void handleResend(SeaepMsgCtx msgCtx) {
        SeaepMsg seaepMsg = msgCtx.getMsg();
        String requestIdStr = seaepMsg.getRequestIdStr();

        if (!msgCtx.canResend()) {
            log.warn("{} {} Not exceeding the timeout period. RemainSendTimes: {}.", seaepMsg.getType(), requestIdStr, msgCtx.getRemainSendTimes());
            return;
        }
        msgCtx.remainSendTimesMinus1();
        this.sendSeaepMsg(msgCtx);
        Ip6Address na = seaepMsg.getNa();
        SeaId seaId = seaepMsg.getSeaId();
        log.warn("{} {} {} {} requestId:{} Timeout. RemainSendTimes: {}.", seaepMsg.getType(), msgCtx.getDeviceId(), seaId, na,
                requestIdStr, msgCtx.getRemainSendTimes());
    }

    @Override
    public boolean sendSeaepMsg(SeaepMsgCtx msgCtx) {
        if (Objects.isNull(msgCtx) || Objects.isNull(msgCtx.getMsg())) {
            log.error("msgCtx or msg is null");
            return false;
        }

        msgCtx.updateSentTime();
        addSeaepMsgCtx(msgCtx);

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

    private void processSeaIdOperation(DeviceId dpid, SeaId seaId, Ip6Address na,
                                       Runnable callback,
                                       Function<SeaepLevel, SeaepMsgType> msgTypeMapper) {
        try {
            Map<SeaepLevel, Set<SeaepInfo>> deviceSeaepInfos = AppConfig.getSeaepLevel(dpid);
            if (MapUtils.isEmpty(deviceSeaepInfos)) {
                log.warn("this device({}) has no seaep setting!", dpid.toString());
                invokeCallback(callback);
                return;
            }
            deviceSeaepInfos.forEach((level, infos) -> {
                SeaepMsgType msgType = msgTypeMapper.apply(level);
                SeaepMsg msg = SeaepMsg.createMsg(msgType, seaId, na, (byte) 1);
                SeaepMsgCtx msgCtx = SeaepMsgCtx.createContext(dpid, msg, level, infos);
                msgCtx.setCallback(callback);
                msgCtx.setRemainSendTimes(AppConfig.getSeaepRetryTimes());

                this.sendSeaepMsg(msgCtx);
            });
        } catch (Exception e) {
            log.error("Failed to process seaId operation due to: {}", e.getMessage(), e);
            invokeCallback(callback);
        }
    }

    private void invokeCallback(Runnable callback) {
        if (Objects.nonNull(callback)) {
            callback.run();
        }
    }

    @Override
    public void registerSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback) {
        // 删除失败队列中记录
        removeFailedMsgFromCache(seaId, na);

        processSeaIdOperation(dpid, seaId, na, callback,
                level -> level == SeaepLevel.GLOBAL ? SeaepMsgType.SEAEP_GLB_REG_REQ : SeaepMsgType.SEAEP_EHN_REG_REQ);
    }

    @Override
    public void unregisterSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback) {
        processSeaIdOperation(dpid, seaId, na, callback,
                level -> level == SeaepLevel.GLOBAL ? SeaepMsgType.SEAEP_GLB_UNR_REQ : SeaepMsgType.SEAEP_EHN_UNR_REQ);
    }

    @Override
    public void querySeaId(DeviceId dpid, SeaId seaId, Runnable callback) {
        processSeaIdOperation(dpid, seaId, Ip6Address.ZERO, callback,
                level -> level == SeaepLevel.GLOBAL ? SeaepMsgType.SEAEP_GLB_QRY_REQ : SeaepMsgType.SEAEP_EHN_QRY_REQ);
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
    public Map<Integer, SeaepMsgCtx> getSeaepMsgCache() {
        return seaepMsgCache.asMap();
    }

    private void addSeaepMsgCtx(SeaepMsgCtx msgCtx) {
        seaepMsgCache.put(msgCtx.getMsg().getRequestId(), msgCtx);
    }

    @Override
    public Optional<SeaepMsgCtx> getSeaepMsgCtx(DeviceId deviceId, SeaId seaId) {
        return getSeaepMsgCache().values().stream()
                .filter(msgCtx -> msgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_GLB_QRY_REQ) || msgCtx.getMsg().getType().equals(SeaepMsgType.SEAEP_EHN_QRY_REQ))
                .filter(msgCtx -> msgCtx.getMsg().getSeaId().equals(seaId))
                .findFirst();
    }

    @Override
    public SeaepMsgCtx getSeaepMsgCtx(int requestId) {
        return seaepMsgCache.getIfPresent(requestId);
    }

    @Override
    public SeaepMsgCtx removeSeaepMsgCtx(int requestId) {
        return getSeaepMsgCache().remove(requestId);
    }

    @Override
    public Optional<Cache<SeaId, List<Ip6Address>>> getIpsFromCache(DeviceId dpid) {
        return Optional.ofNullable(seaepIpsCache.getIfPresent(dpid));
    }

    @Override
    public List<Ip6Address> getIpsFromCache(DeviceId dpid, SeaId seaId) {
        if (dpid.equals(DeviceId.NONE)) {
            return seaepIpsCache.asMap().values().stream()
                    .map(seaIdMap -> seaIdMap.asMap().get(seaId))
                    .filter(CollectionUtils::isNotEmpty)
                    .flatMap(Collection::stream)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }
        Cache<SeaId, List<Ip6Address>> seaIdListCache = seaepIpsCache.getIfPresent(dpid);
        if (Objects.isNull(seaIdListCache)) {
            return Collections.emptyList();
        }
        List<Ip6Address> ipList = seaIdListCache.getIfPresent(seaId);
        return Objects.isNull(ipList) ? Collections.emptyList() : ipList;
    }

    @Deprecated
    @Override
    public void addIpsToCache(DeviceId dpid, SeaId seaId, List<Ip6Address> ips) {
        List<Ip6Address> newIps = getIpsFromCache(dpid, seaId);
        if (CollectionUtils.isEmpty(newIps)) {
            updateIpsToCache(dpid, seaId, ips);
        } else {
            // 使用HashSet去除重复项
            Set<Ip6Address> set = new HashSet<>(newIps);
            set.addAll(ips);
            List<Ip6Address> resultList = new ArrayList<>(set);

            updateIpsToCache(dpid, seaId, resultList);
        }
    }

    @Override
    public void updateIpsToCache(DeviceId dpid, SeaId seaId, List<Ip6Address> ips) {
        seaepIpsCache.get(dpid, k -> initSeaIdIpCache())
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
    public void sendAlarm(MulticastAlarmType appAlarmType, AlarmInfo.AlarmLevel alarmLevel, String alarmContent){
        applicationAlarmService.sendAlarm(new AlarmInfo(appAlarmType, alarmLevel, alarmContent));
    }

    @Override
    public boolean processCallback(SeaepMsgCtx msgCtx) {
        try {
            msgCtx.getCallback().ifPresent(task -> taskExecuteService.execute(task, TaskPriority.LEVEL_4));
        } catch (Exception e) {
            StackTraceElement[] stackTrace = e.getStackTrace();
            log.error("run callback for {} {} {} {} error, e:{}, error at:{}", msgCtx.getDeviceId(),
                    msgCtx.getMsg().getRequestIdStr(), msgCtx.getMsg().getType(), msgCtx.getMsg().getSeaId(),
                    e, (stackTrace == null || stackTrace.length == 0) ? null : stackTrace[0]);
        }
        return true;
    }

    @Override
    public Map<SeaIdNa, SeaepMsgCtx> getFailedMsgs() {
        return failedMsgCache;
    }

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
