package nnnmc.seanet.controller.multipartRequest.bean;

/**
 * Represents the stats of a queue
 */
public class QueueStats {
    protected int portNumber;

    protected int queueId;

    protected long transmitBytes;

    protected long transmitPackets;

    protected long transmitErrors;

    protected long durationSec;

    protected long durationNanoSec;

    protected QueueProp queueProp;

    public int getPortNumber() {
        return portNumber;
    }

    public void setPortNumber(int portNumber) {
        this.portNumber = portNumber;
    }

    public int getQueueId() {
        return queueId;
    }

    public void setQueueId(int queueId) {
        this.queueId = queueId;
    }

    public long getTransmitBytes() {
        return transmitBytes;
    }

    public void setTransmitBytes(long transmitBytes) {
        this.transmitBytes = transmitBytes;
    }

    public long getTransmitPackets() {
        return transmitPackets;
    }

    public void setTransmitPackets(long transmitPackets) {
        this.transmitPackets = transmitPackets;
    }

    public long getTransmitErrors() {
        return transmitErrors;
    }

    public void setTransmitErrors(long transmitErrors) {
        this.transmitErrors = transmitErrors;
    }

    public long getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(long durationSec) {
        this.durationSec = durationSec;
    }

    public long getDurationNanoSec() {
        return durationNanoSec;
    }

    public void setDurationNanoSec(long durationNanoSec) {
        this.durationNanoSec = durationNanoSec;
    }

    public QueueProp getQueueProp() {
        return queueProp;
    }

    public void setQueueProp(QueueProp queueProp) {
        this.queueProp = queueProp;
    }

    @Override
    public String toString() {
        return "QueueStats{" +
                "portNumber=" + portNumber +
                ", queueId=" + queueId +
                ", transmitBytes=" + transmitBytes +
                ", transmitPackets=" + transmitPackets +
                ", transmitErrors=" + transmitErrors +
                ", durationSec=" + durationSec +
                ", durationNanoSec=" + durationNanoSec +
                ", queueProp=" + queueProp +
                '}';
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private QueueStats queueStats;

        private Builder() {
            queueStats = new QueueStats();
        }

        public Builder portNumber(int portNumber) {
            queueStats.setPortNumber(portNumber);
            return this;
        }

        public Builder queueId(int queueId) {
            queueStats.setQueueId(queueId);
            return this;
        }

        public Builder transmitBytes(long transmitBytes) {
            queueStats.setTransmitBytes(transmitBytes);
            return this;
        }

        public Builder transmitPackets(long transmitPackets) {
            queueStats.setTransmitPackets(transmitPackets);
            return this;
        }

        public Builder transmitErrors(long transmitErrors) {
            queueStats.setTransmitErrors(transmitErrors);
            return this;
        }

        public Builder durationSec(long durationSec) {
            queueStats.setDurationSec(durationSec);
            return this;
        }

        public Builder durationNanoSec(long durationNanoSec) {
            queueStats.setDurationNanoSec(durationNanoSec);
            return this;
        }

        public Builder queueProp(QueueProp queueProp) {
            queueStats.setQueueProp(queueProp);
            return this;
        }

        public QueueStats build() {
            return queueStats;
        }
    }
}
