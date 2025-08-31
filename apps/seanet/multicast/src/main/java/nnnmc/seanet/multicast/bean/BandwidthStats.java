package nnnmc.seanet.multicast.bean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Objects;

public class BandwidthStats {
    private static final Logger log = LoggerFactory.getLogger(BandwidthStats.class);

    private BytesStats preBytesStats;
    private BytesStats bytesStats;

    private int upBandwidth;
    private int downBandwidth;

    private int usedUpBandwidth;
    private int usedDownBandwidth;
    private long toSendBytes;
    private float upBandwidthLoadRate;
    private float downBandwidthLoadRate;

    private BandwidthStats() {
    }

    public BandwidthStats(int upBandwidth, int downBandwidth, long receiveBytes, long sendBytes, long toSendBytes, long intervalMs) {
        this.updateUpBandwidthInfo(upBandwidth, sendBytes, toSendBytes, intervalMs)
                .updateDownBandwidthInfo(downBandwidth, receiveBytes, intervalMs);
    }

    // toSendBytes，为该节点正在成为下游节点的预估流量
    public BandwidthStats(int upBandwidth, int downBandwidth, long receiveBytes, long sendBytes, long toSendBytes) {
        updateField(upBandwidth, downBandwidth, receiveBytes, sendBytes, toSendBytes);
    }

    public BandwidthStats(float upBandwidthLoadRate, float downBandwidthLoadRate) {
        this.upBandwidthLoadRate = upBandwidthLoadRate;
        this.downBandwidthLoadRate = downBandwidthLoadRate;
    }

    public void updateBytes(int upBandwidth, int downBandwidth, long receiveBytes, long sendBytes) {
        updateBytes(upBandwidth, downBandwidth, receiveBytes, sendBytes, 0);
    }

    public void updateBytes(int upBandwidth, int downBandwidth, long receiveBytes, long sendBytes, long toSendBytes) {
        updateField(upBandwidth, downBandwidth, receiveBytes, sendBytes, toSendBytes);
    }

    private void updateField(int upBandwidth, int downBandwidth, long receiveBytes, long sendBytes, long toSendBytes) {
        this.upBandwidth = upBandwidth;
        this.downBandwidth = downBandwidth;
        this.preBytesStats = Objects.isNull(this.bytesStats) ? new BytesStats(receiveBytes, sendBytes) : this.bytesStats;
        this.bytesStats = new BytesStats(receiveBytes, sendBytes);
        this.toSendBytes = toSendBytes;
        updateBandwidthInfo();
    }

    /**
     * 返回已使用的上行带宽。单位kbps
     *
     * @return 已使用的上行带宽
     */
    public int getUsedUpBandwidth() {
        return usedUpBandwidth;
    }

    /**
     * 返回已使用的下行带宽。单位kbps
     *
     * @return 已使用的下行带宽
     */
    public int getUsedDownBandwidth() {
        return usedDownBandwidth;
    }

    public float getUpBandwidthLoadRate() {
        return upBandwidthLoadRate;
    }

    public float getDownBandwidthLoadRate() {
        return downBandwidthLoadRate;
    }

    public int getUpBandwidth() {
        return upBandwidth;
    }

    public long getToSendBytes() {
        return toSendBytes;
    }

    public BandwidthStats updateUpBandwidthInfo(int upBandwidth, long sendBytes, long toSendBytes, long intervalMs) {
         this.upBandwidth = upBandwidth;
         this.toSendBytes = toSendBytes;
        if (sendBytes < 0) {
            log.warn("sendBytes < 0, {} {}ms", sendBytes, intervalMs);
            this.usedUpBandwidth = 0;
            this.upBandwidthLoadRate = 0;
            return this;
        }
        this.usedUpBandwidth = calculateUsedBandwidth(sendBytes + toSendBytes, intervalMs);
        this.upBandwidthLoadRate = calculateLoadRate(usedUpBandwidth, upBandwidth);
        return this;
    }

    public BandwidthStats updateDownBandwidthInfo(int downBandwidth, long receiveBytes, long intervalMs) {
        this.downBandwidth = downBandwidth;
        if (receiveBytes < 0) {
            log.warn("receiveBytes < 0, {} {}ms", receiveBytes, intervalMs);
            this.usedDownBandwidth = 0;
            this.downBandwidthLoadRate = 0;
            return this;
        }
        this.usedDownBandwidth = calculateUsedBandwidth(receiveBytes, intervalMs);
        this.downBandwidthLoadRate = calculateLoadRate(usedUpBandwidth, upBandwidth);
        return this;
    }


    private void updateBandwidthInfo() {
        updateUsedBandwidth();
        updateBandwidthLoadRate();
    }

    private void updateUsedBandwidth() {
        usedUpBandwidth = updateUsedUpBandwidth();
        usedDownBandwidth = updateUsedDownBandwidth();
    }

    private void updateBandwidthLoadRate() {
        upBandwidthLoadRate = calculateLoadRate(usedUpBandwidth, upBandwidth);
        downBandwidthLoadRate = calculateLoadRate(usedDownBandwidth, downBandwidth);
    }

    private float calculateLoadRate(int usedKbps, int totalKbps) {
        if (totalKbps <= 0) {
            log.debug("total upBandwidth is {}", totalKbps);
            return 1;
        }
        float result = ((float) usedKbps) / totalKbps;
        if (result > 1) {
            return 1;
        }
        return result;
    }

    private int updateUsedUpBandwidth() {
        long sentBytes = bytesStats.getSendBytes() + toSendBytes - preBytesStats.getSendBytes();
        if (sentBytes < 0) {
            log.warn("sendBytes < 0, {} {} preBytesStats:{}", preBytesStats, bytesStats, toSendBytes);
            return 0;
        }
        return calculateUsedBandwidth(sentBytes);
    }

    private int updateUsedDownBandwidth() {
        long receivedBytes = bytesStats.getReceiveBytes() - preBytesStats.getReceiveBytes();
        if (receivedBytes < 0) {
            log.warn("receivedBytes < 0, {} {} preBytesStats:{}", preBytesStats, bytesStats, toSendBytes);
            return 0;
        }
        return calculateUsedBandwidth(receivedBytes);
    }

    // TODO 在后台计算 直接获取
    private int calculateUsedBandwidth(long usedBytes) {
        if (usedBytes < 0) {
            log.warn("usedBytes < 0");
            return 0;
        }
        long ms = Duration.between(preBytesStats.getUpdateTime(), bytesStats.getUpdateTime()).toMillis();
        if (ms <= 0) {
            return 0;
        }
        return calculateUsedBandwidth(usedBytes, ms);
    }

    private int calculateUsedBandwidth(long usedBytes, long intervalMs) {
        if (usedBytes < 0 || intervalMs <= 0) {
            log.warn("usedBytes {} in {}ms", usedBytes, intervalMs);
            return 0;
        }
        return (int) ((usedBytes * 8 * 1000) / (intervalMs * 1024));
    }
}
