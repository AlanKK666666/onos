package org.onosproject.floodlightpof.protocol.statistics;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.util.HexString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * Experimenter queue property description.
 */
public class OFQueueStatsPropExperimenter extends OFQueueStatsPropHeader {
    private static final Logger log = LoggerFactory.getLogger(OFQueueStatsPropExperimenter.class);
    public static final int MINIMUM_LENGTH = 12;

    /**
     * Experimenter ID which takes the same form as in struct pof_experimenter_header.<br/>
     * SET 0.
     */
    protected int experimenter;

    /**
     * Experimenter defined.<br/>
     * SET 0.
     */
    protected int expType;

    /**
     * uint32_t experimenter_data[0].<br/>
     * 当type=MP_QUEUE_STATS时，experimenter_data[0]表示多队列状态。<br/>
     * 定义如下pof_queue_exp_stats structure.
     */
    protected OFQueueExpStats experimenterData;

    public OFQueueStatsPropExperimenter() {
        super();
        this.type = OFQueueStatsPropType.QSPT_EXPERIMENTER.getValue();
    }

    public int getExperimenter() {
        return experimenter;
    }

    public void setExperimenter(int experimenter) {
        this.experimenter = experimenter;
    }

    public int getExpType() {
        return expType;
    }

    public void setExpType(int expType) {
        this.expType = expType;
    }

    public OFQueueExpStats getExperimenterData() {
        return experimenterData;
    }

    public void setExperimenterData(OFQueueExpStats experimenterData) {
        this.experimenterData = experimenterData;
    }

    @Override
    public int getMinLen() {
        return MINIMUM_LENGTH;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        if (!super.equals(o)) {
            return false;
        }

        OFQueueStatsPropExperimenter that = (OFQueueStatsPropExperimenter) o;

        if (experimenter != that.experimenter) {
            return false;
        }
        if (expType != that.expType) {
            return false;
        }
        return Objects.equals(experimenterData, that.experimenterData);
    }

    @Override
    public int hashCode() {
        int result = super.hashCode();
        result = 31 * result + experimenter;
        result = 31 * result + expType;
        result = 31 * result + (experimenterData != null ? experimenterData.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("OFQueueStatsPropExperimenter [type=")
                .append(type)
                .append(", length=")
                .append(length)
                .append(", experimenter=")
                .append(experimenter)
                .append(", expType=")
                .append(expType)
                .append(", experimenterData")
                .append(experimenterData);
        return builder.toString();
    }

    @Override
    public String toBytesString() {
        StringBuilder builder = new StringBuilder(super.toBytesString())
                .append(HexString.toHex(experimenter))
                .append(HexString.toHex(expType));
        if (experimenterData != null) {
            builder.append(experimenterData.toBytesString());
        }
        return builder.toString();
    }

    @Override
    public void readFrom(ChannelBuffer data) {
        if (data.readableBytes() < MINIMUM_LENGTH) {
            log.error("ChannelBuffer readableBytes is wrong!");
            return;
        }
        int start = data.readerIndex();
        super.readFrom(data);
        this.experimenter = data.readInt();
        this.expType = data.readInt();

        int thisLen = data.readerIndex() - start;
        int remainBytes = this.getLength() - thisLen;
        // remain int length
        int len = remainBytes >> 2;
        if (len <= 0) {
            return;
        }
        this.experimenterData = new OFQueueExpStats();
        experimenterData.readFrom(data);
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        int start = data.writerIndex();
        super.writeTo(data);
        data.writeInt(this.experimenter);
        data.writeInt(this.expType);
        if (this.experimenterData != null) {
            experimenterData.writeTo(data);
        }
        int msgLen = data.writerIndex() - start;
        data.setShort(start + 2, msgLen);
    }
}
