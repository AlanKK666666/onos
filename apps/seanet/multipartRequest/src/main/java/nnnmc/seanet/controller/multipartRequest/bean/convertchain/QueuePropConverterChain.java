package nnnmc.seanet.controller.multipartRequest.bean.convertchain;

import nnnmc.seanet.controller.multipartRequest.bean.QueueProp;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatsPropHeader;

public abstract class QueuePropConverterChain {
    protected QueuePropConverterChain next;

    protected static QueueProp.Builder result = QueueProp.builder();

    public void setNext(QueuePropConverterChain next) {
        this.next = next;
    }

    public abstract QueueProp.Builder convert(OFQueueStatsPropHeader queueProp);

    public static class Builder {
        private QueuePropConverterChain head;

        private QueuePropConverterChain tail;

        public Builder addConverter(QueuePropConverterChain chain) {
            if (this.head == null) {
                this.head = this.tail = chain;
                return this;
            }
            this.tail.setNext(chain);
            this.tail = chain;
            return this;
        }

        public QueuePropConverterChain build() {
            return this.head;
        }

    }
}
