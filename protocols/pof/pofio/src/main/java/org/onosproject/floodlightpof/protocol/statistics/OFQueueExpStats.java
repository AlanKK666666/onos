package org.onosproject.floodlightpof.protocol.statistics;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.U32;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Represents an pof_queue_exp_stats structure.
 */
public class OFQueueExpStats {
    public static final int MINIMUM_LENGTH = 8;
    private static final Logger log = LoggerFactory.getLogger(OFQueueExpStats.class);
    /**
     * 表示已占用深度
     */
    protected long occupiedDepth;

    /**
     * 表示可占用深度
     */
    protected long maxDepth;

    public OFQueueExpStats() {
    }

    public OFQueueExpStats(long occupiedDepth, long maxDepth) {
        this.occupiedDepth = occupiedDepth;
        this.maxDepth = maxDepth;
    }

    public void readFrom(ChannelBuffer data) {
        if (data.readableBytes() < MINIMUM_LENGTH) {
            log.error("ChannelBuffer readableBytes is wrong!");
            return;
        }
        this.occupiedDepth = data.readInt();
        this.maxDepth = data.readInt();
    }

    public void writeTo(ChannelBuffer data) {
        data.writeInt(U32.t(this.occupiedDepth));
        data.writeInt(U32.t(this.maxDepth));
    }

    public String toBytesString() {
        StringBuilder builder = new StringBuilder()
                .append(HexString.toHex((int) occupiedDepth))
                .append(HexString.toHex((int) maxDepth));
        return builder.toString();
    }

    public long getOccupiedDepth() {
        return occupiedDepth;
    }

    public void setOccupiedDepth(long occupiedDepth) {
        this.occupiedDepth = occupiedDepth;
    }

    public long getMaxDepth() {
        return maxDepth;
    }

    public void setMaxDepth(long maxDepth) {
        this.maxDepth = maxDepth;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        OFQueueExpStats that = (OFQueueExpStats) o;

        if (occupiedDepth != that.occupiedDepth) {
            return false;
        }
        return maxDepth == that.maxDepth;
    }

    @Override
    public int hashCode() {
        int result = (int) (occupiedDepth ^ (occupiedDepth >>> 32));
        result = 31 * result + (int) (maxDepth ^ (maxDepth >>> 32));
        return result;
    }

    @Override
    public String toString() {
        return "OFQueueExpStats{" +
                "occupiedDepth=" + occupiedDepth +
                ", maxDepth=" + maxDepth +
                '}';
    }
}
