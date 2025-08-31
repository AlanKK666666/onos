package nnnmc.seanet.controller.initA;

import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 轻量级埋点：记录设备级初始化成功率和收敛时间，输出结构化日志。
 */
public final class MetricsCollector {
    private static final Logger METRICS = LoggerFactory.getLogger("initA.metrics");

    private static final class DeviceStats {
        volatile long startNs;
        volatile long endNs;
        volatile int ruleAttempts;
        volatile int ruleSuccess;
        volatile int ruleFail;
        volatile boolean timedOut;
        volatile String startReason;
    }

    private static final Map<DeviceId, DeviceStats> STATS = new ConcurrentHashMap<>();

    private MetricsCollector() {}

    public static void startDevice(DeviceId deviceId, String reason) {
        DeviceStats s = new DeviceStats();
        s.startNs = System.nanoTime();
        s.startReason = reason;
        STATS.put(deviceId, s);
        METRICS.info("{}", json("device_start", deviceId, 0, 0, 0, false, reason));
    }

    public static void markAttempt(DeviceId deviceId) {
        DeviceStats s = STATS.computeIfAbsent(deviceId, d -> new DeviceStats());
        s.ruleAttempts++;
    }

    public static void markSuccess(DeviceId deviceId) {
        DeviceStats s = STATS.computeIfAbsent(deviceId, d -> new DeviceStats());
        s.ruleSuccess++;
    }

    public static void markFail(DeviceId deviceId) {
        DeviceStats s = STATS.computeIfAbsent(deviceId, d -> new DeviceStats());
        s.ruleFail++;
    }

    public static void markTimeout(DeviceId deviceId) {
        DeviceStats s = STATS.computeIfAbsent(deviceId, d -> new DeviceStats());
        s.timedOut = true;
        METRICS.warn("{}", json("device_timeout", deviceId, s.ruleAttempts, s.ruleSuccess, s.ruleFail, true, s.startReason));
    }

    public static void done(DeviceId deviceId) {
        DeviceStats s = STATS.computeIfAbsent(deviceId, d -> new DeviceStats());
        s.endNs = System.nanoTime();
        long ms = (s.endNs > 0 && s.startNs > 0) ? (s.endNs - s.startNs) / 1_000_000 : -1;
        METRICS.info("{}", json("device_done", deviceId, s.ruleAttempts, s.ruleSuccess, s.ruleFail, s.timedOut, s.startReason, ms));
        STATS.remove(deviceId);
    }

    private static String json(String type, DeviceId did, int attempts, int success, int fail, boolean timeout, String reason) {
        return String.format("{\"type\":\"%s\",\"device\":\"%s\",\"attempts\":%d,\"success\":%d,\"fail\":%d,\"timeout\":%s,\"reason\":\"%s\",\"ts\":\"%s\"}",
                type, did, attempts, success, fail, timeout, safe(reason), Instant.now());
    }

    private static String json(String type, DeviceId did, int attempts, int success, int fail, boolean timeout, String reason, long convergeMs) {
        return String.format("{\"type\":\"%s\",\"device\":\"%s\",\"attempts\":%d,\"success\":%d,\"fail\":%d,\"timeout\":%s,\"reason\":\"%s\",\"convergeMs\":%d,\"ts\":\"%s\"}",
                type, did, attempts, success, fail, timeout, safe(reason), convergeMs, Instant.now());
    }

    private static String safe(String s) { return s == null ? "" : s.replace("\"", "'"); }
}
