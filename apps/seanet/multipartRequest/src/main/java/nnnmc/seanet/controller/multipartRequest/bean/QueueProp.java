package nnnmc.seanet.controller.multipartRequest.bean;

public class QueueProp {
    protected long occupiedDepth;

    protected long maxDepth;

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
    public String toString() {
        return "QueueProp{" +
                "occupiedDepth=" + occupiedDepth +
                ", maxDepth=" + maxDepth +
                '}';
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private QueueProp queueProp;

        private Builder() {
            queueProp = new QueueProp();
        }

        public Builder occupiedDepth(long occupiedDepth) {
            queueProp.setOccupiedDepth(occupiedDepth);
            return this;
        }

        public Builder maxDepth(long maxDepth) {
            queueProp.setMaxDepth(maxDepth);
            return this;
        }

        public QueueProp build() {
            return queueProp;
        }
    }
}
