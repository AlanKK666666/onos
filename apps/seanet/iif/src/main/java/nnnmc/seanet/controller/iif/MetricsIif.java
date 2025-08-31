package nnnmc.seanet.controller.iif;

import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 独立 IIF 指标：结构与 initA 相同，variant=iif，logger=initIIF.metrics */
public final class MetricsIif {
    private static final Logger METRICS = LoggerFactory.getLogger("initIIF.metrics");
    private static final class DeviceStats {
        volatile long startNs; volatile long endNs;
        volatile int ruleAttempts; volatile int ruleSuccess; volatile int ruleFail;
        volatile boolean timedOut; volatile String startReason;
    }
    private static final Map<DeviceId, DeviceStats> STATS = new ConcurrentHashMap<>();
    private MetricsIif() {}

    public static void startDevice(DeviceId deviceId, String reason) {
        DeviceStats s = new DeviceStats();
        s.startNs = System.nanoTime(); s.startReason = reason;
        STATS.put(deviceId, s);
        METRICS.info("{}", json("device_start", deviceId, 0,0,0,false, reason));
    }
    public static void markAttempt(DeviceId deviceId) { STATS.computeIfAbsent(deviceId, d->new DeviceStats()).ruleAttempts++; }
    public static void markSuccess(DeviceId deviceId) { STATS.computeIfAbsent(deviceId, d->new DeviceStats()).ruleSuccess++; }
    public static void markFail(DeviceId deviceId) { STATS.computeIfAbsent(deviceId, d->new DeviceStats()).ruleFail++; }
    public static void done(DeviceId deviceId) {
        DeviceStats s = STATS.computeIfAbsent(deviceId, d->new DeviceStats());
        s.endNs = System.nanoTime();
        long ms = (s.endNs>0 && s.startNs>0) ? (s.endNs - s.startNs)/1_000_000 : -1;
        METRICS.info("{}", json("device_done", deviceId, s.ruleAttempts, s.ruleSuccess, s.ruleFail, s.timedOut, s.startReason, ms));
        STATS.remove(deviceId);
    }

    private static String json(String type, DeviceId did, int a,int s,int f, boolean timeout, String reason) {
        return String.format("{\"type\":\"%s\",\"variant\":\"iif\",\"device\":\"%s\",\"attempts\":%d,\"success\":%d,\"fail\":%d,\"timeout\":%s,\"reason\":\"%s\",\"ts\":\"%s\"}",
                type, did, a, s, f, timeout, safe(reason), Instant.now());
    }
    private static String json(String type, DeviceId did, int a,int s,int f, boolean timeout, String reason, long convergeMs) {
        return String.format("{\"type\":\"%s\",\"variant\":\"iif\",\"device\":\"%s\",\"attempts\":%d,\"success\":%d,\"fail\":%d,\"timeout\":%s,\"reason\":\"%s\",\"convergeMs\":%d,\"ts\":\"%s\"}",
                type, did, a, s, f, timeout, safe(reason), convergeMs, Instant.now());
    }
    private static String safe(String s){ return s==null? "" : s.replace("\"","'"); }
}
