package nnnmc.seanet.multicast.bean;

import java.time.Instant;

public class BytesStats {
    private long receiveBytes;
    private long sendBytes;
    private Instant updateTime;

    public BytesStats(long receiveBytes, long sendBytes) {
        this.receiveBytes = receiveBytes;
        this.sendBytes = sendBytes;
        this.updateTime = Instant.now();
    }

    public long getReceiveBytes() {
        return receiveBytes;
    }

    public long getSendBytes() {
        return sendBytes;
    }

    public Instant getUpdateTime() {
        return updateTime;
    }

    @Override
    public String toString() {
        String sb = "{" + "receiveBytes=" + receiveBytes +
                ", sendBytes=" + sendBytes +
                ", updateTime=" + updateTime +
                '}';
        return sb;
    }
}
