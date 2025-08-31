package org.onosproject.floodlightpof.protocol.statistics;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.util.HexString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * Common header for all queue properties
 */
public abstract class OFQueueStatsPropHeader {
    private static final Logger log = LoggerFactory.getLogger(OFQueueStatsPropHeader.class);
    public static final int MINIMUM_LENGTH = 4;

    /**
     * type for pof_queue_stats_prop.<br/>
     * uint16_t.
     */
    protected short type;

    /**
     * Length in bytes of this property.<br/>
     * uint16_t.
     */
    protected short length;

    /**
     * Returns the minimum length of this message in bytes.
     *
     * @return the minimum length
     */
    public abstract int getMinLen();

    public short getType() {
        return type;
    }

    public void setType(short type) {
        this.type = type;
    }

    public short getLength() {
        return length;
    }

    public void setLength(short length) {
        this.length = length;
    }

    public void readFrom(ChannelBuffer data) {
        if (data.readableBytes() < MINIMUM_LENGTH) {
            log.error("ChannelBuffer readableBytes is wrong!");
            return;
        }
        this.type = data.readShort();
        this.length = data.readShort();
    }

    public void writeTo(ChannelBuffer data) {
        data.writeShort(this.type);
        data.writeShort(this.length);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("OFQueueStatsPropHeader [type=")
                .append(type)
                .append(", length=")
                .append(length)
                .append("]");
        return builder.toString();
    }

    public String toBytesString() {
        StringBuilder builder = new StringBuilder();
        builder.append(HexString.toHex(type));
        builder.append(HexString.toHex(length));
        return builder.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        OFQueueStatsPropHeader that = (OFQueueStatsPropHeader) obj;

        if (type != that.type) {
            return false;
        }
        return length == that.length;
    }

    @Override
    public int hashCode() {
        int result = type;
        result = 31 * result + (int) length;
        return result;
    }

    public enum OFQueueStatsPropType {
        /**
         * Experimenter defined property.
         */
        QSPT_EXPERIMENTER((short) 0xffff, OFQueueStatsPropExperimenter.class);

        /**
         * value for queue_stats_prop
         */
        private final short value;

        private final Class<? extends OFQueueStatsPropHeader> queueStatsPropClass;

        private static final Logger log = LoggerFactory.getLogger(OFQueueStatsPropType.class);

        OFQueueStatsPropType(short value, Class<? extends OFQueueStatsPropHeader> queueStatsPropClass) {
            this.value = value;
            this.queueStatsPropClass = queueStatsPropClass;
        }

        public short getValue() {
            return value;
        }

        public Class<? extends OFQueueStatsPropHeader> getQueueStatsPropClass() {
            return queueStatsPropClass;
        }

        public OFQueueStatsPropHeader getQueueStatsPropInstance() {
            try {
                Constructor<? extends OFQueueStatsPropHeader> constructor = this.queueStatsPropClass.getDeclaredConstructor();
                constructor.setAccessible(true);
                return constructor.newInstance();
            } catch (NoSuchMethodException | InvocationTargetException | InstantiationException |
                     IllegalAccessException e) {
                log.error("OFQueueStatsProp instantiate failed.{} don't have a NoArgsConstructor.", this.queueStatsPropClass);
                return new OFQueueStatsPropHeader() {
                    @Override
                    public int getMinLen() {
                        return OFQueueStatsPropHeader.MINIMUM_LENGTH;
                    }
                };
            }
        }

        public static Optional<OFQueueStatsPropType> valueOf(short value) {
            return Arrays.stream(OFQueueStatsPropType.values())
                    .filter(type -> type.getValue() == value)
                    .findFirst();
        }
    }
}
