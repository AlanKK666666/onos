/**
*    Copyright (c) 2008 The Board of Trustees of The Leland Stanford Junior
*    University
*
*    Licensed under the Apache License, Version 2.0 (the "License"); you may
*    not use this file except in compliance with the License. You may obtain
*    a copy of the License at
*
*         http://www.apache.org/licenses/LICENSE-2.0
*
*    Unless required by applicable law or agreed to in writing, software
*    distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
*    WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
*    License for the specific language governing permissions and limitations
*    under the License.
**/

package org.onosproject.floodlightpof.protocol.statistics;


import org.codehaus.jackson.annotate.JsonIgnore;
import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatsPropHeader;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.floodlightpof.util.U32;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Represents an ofp_queue_stats structure.
 */
public class OFQueueStatisticsReply implements OFStatistics {
    public static final int MINIMUM_LENGTH = 48;
    private static final Logger log = LoggerFactory.getLogger(OFQueueStatisticsReply.class);

    /**
     * Length of this entry.
     */
    protected short length;

    /**
     * Port the queue is attached to.
     */
    protected int portNumber;

    /**
     * Queue i.d
     */
    protected int queueId;

    /**
     * Number of transmitted bytes.
     */
    protected long transmitBytes;

    /**
     * Number of transmitted packets.
     */
    protected long transmitPackets;

    /**
     * Number of packets dropped due to overrun.
     */
    protected long transmitErrors;

    /**
     * uint32_t duration_sec.<br/>
     * Time queue has been alive in seconds.
     */
    protected long durationSec;

    /**
     * uint32_t duration_nsec.<br/>
     * Time queue has been alive in nanoseconds beyond duration_sec.
     */
    protected long durationNanoSec;

    /**
     * struct pof_queue_stats_prop_header properties[0]; <br/>
     * List of properties.
     */
    protected List<OFQueueStatsPropHeader> properties;

    /**
     * @return the portNumber
     */
    public int getPortNumber() {
        return portNumber;
    }

    /**
     * @param portNumber the portNumber to set
     */
    public void setPortNumber(int portNumber) {
        this.portNumber = portNumber;
    }

    /**
     * @return the queueId
     */
    public int getQueueId() {
        return queueId;
    }

    /**
     * @param queueId the queueId to set
     */
    public void setQueueId(int queueId) {
        this.queueId = queueId;
    }

    /**
     * @return the transmitBytes
     */
    public long getTransmitBytes() {
        return transmitBytes;
    }

    /**
     * @param transmitBytes the transmitBytes to set
     */
    public void setTransmitBytes(long transmitBytes) {
        this.transmitBytes = transmitBytes;
    }

    /**
     * @return the transmitPackets
     */
    public long getTransmitPackets() {
        return transmitPackets;
    }

    /**
     * @param transmitPackets the transmitPackets to set
     */
    public void setTransmitPackets(long transmitPackets) {
        this.transmitPackets = transmitPackets;
    }

    /**
     * @return the transmitErrors
     */
    public long getTransmitErrors() {
        return transmitErrors;
    }

    /**
     * @param transmitErrors the transmitErrors to set
     */
    public void setTransmitErrors(long transmitErrors) {
        this.transmitErrors = transmitErrors;
    }

    /**
     * @return the durationSec
     */
    public long getDurationSec() {
        return durationSec;
    }

    /**
     * @param durationSec the durationSec to set
     */
    public void setDurationSec(long durationSec) {
        this.durationSec = durationSec;
    }

    /**
     * @return the durationNanoSec
     */
    public long getDurationNanoSec() {
        return durationNanoSec;
    }

    /**
     * @param durationNanoSec the durationNanoSec to set
     */
    public void setDurationNanoSec(long durationNanoSec) {
        this.durationNanoSec = durationNanoSec;
    }

    /**
     * @return the properties
     */
    public List<OFQueueStatsPropHeader> getProperties() {
        return properties;
    }

    /**
     * @param properties the properties to set
     */
    public void setProperties(List<OFQueueStatsPropHeader> properties) {
        this.properties = checkNotNull(properties);
    }

    public void setLength(short length) {
        this.length = length;
    }

    @Override
    @JsonIgnore
    public int getLength() {
        if (this.length <= OFQueueStatisticsReply.MINIMUM_LENGTH) {
            return OFQueueStatisticsReply.MINIMUM_LENGTH;
        }
        return this.length;
    }

    @Override
    public void readFrom(ChannelBuffer data) {
        if (data.readableBytes() < MINIMUM_LENGTH) {
            log.error("ChannelBuffer readableBytes is wrong!");
            return;
        }
        int start = data.readerIndex();
        this.length = data.readShort();
        data.skipBytes(6);
        this.portNumber = data.readInt();
        this.queueId = data.readInt();
        this.transmitBytes = data.readLong();
        this.transmitPackets = data.readLong();
        this.transmitErrors = data.readLong();
        this.durationSec = data.readInt();
        this.durationNanoSec = data.readInt();

        if (this.properties == null) {
            this.properties = new ArrayList<>();
        } else {
            this.properties.clear();
        }
        // read pof_queue_stats_prop_header
        int currIdx = data.readerIndex();
        int readLen = currIdx - start;
        int remainLen = this.getLength() - readLen;
        while (remainLen > 0) {
            if (remainLen < OFQueueStatsPropHeader.MINIMUM_LENGTH) {
                break;
            }
            short propType = data.getShort(currIdx);
            OFQueueStatsPropHeader queueStatsProp = OFQueueStatsPropHeader.OFQueueStatsPropType
                    .valueOf(propType)
                    .orElseThrow(() -> {
                        log.error("can not match a OFQueueStatsPropType for type {}", propType);
                        return new RuntimeException("can not match a OFQueueStatsPropType for type" + propType);
                    })
                    .getQueueStatsPropInstance();
            if (remainLen < queueStatsProp.getMinLen()) {
                break;
            }
            queueStatsProp.readFrom(data);
            this.properties.add(queueStatsProp);
            currIdx = data.readerIndex();
            readLen = currIdx - start;
            remainLen = this.getLength() - readLen;
        }
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        int start = data.writerIndex();
        data.writeShort(this.length);
        data.writeZero(6); // pad: uint8_t pad[6];
        data.writeInt(this.portNumber);
        data.writeInt(this.queueId);
        data.writeLong(this.transmitBytes);
        data.writeLong(this.transmitPackets);
        data.writeLong(this.transmitErrors);
        data.writeInt(U32.t(this.durationSec));
        data.writeInt(U32.t(this.durationNanoSec));
        if (properties != null && !properties.isEmpty()) {
            for (OFQueueStatsPropHeader property : properties) {
                property.writeTo(data);
            }
        }
        int msgLen = data.writerIndex() - start;
        data.setShort(start, msgLen);
    }

    @Override
    public String toString() {
        return "OFQueueStatisticsReply{" +
                "length=" + length +
                ", portNumber=" + portNumber +
                ", queueId=" + queueId +
                ", transmitBytes=" + transmitBytes +
                ", transmitPackets=" + transmitPackets +
                ", transmitErrors=" + transmitErrors +
                ", durationSec=" + durationSec +
                ", durationNanoSec=" + durationNanoSec +
                ", properties=" + properties +
                '}';
    }

    @Override
    public int hashCode() {
        final int prime = 439;
        int result = 1;
        result = prime * result + length;
        result = prime * result + portNumber;
        result = prime * result + queueId;
        result = prime * result
                + (int) (transmitBytes ^ (transmitBytes >>> 32));
        result = prime * result
                + (int) (transmitErrors ^ (transmitErrors >>> 32));
        result = prime * result
                + (int) (transmitPackets ^ (transmitPackets >>> 32));
        result = prime * result
                + (int) (durationSec ^ (durationSec >>> 32));
        result = prime * result
                + (int) (durationNanoSec ^ (durationNanoSec >>> 32));
        result = prime * result + ((properties == null) ? 0 : properties.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (!(obj instanceof OFQueueStatisticsReply)) {
            return false;
        }
        OFQueueStatisticsReply other = (OFQueueStatisticsReply) obj;
        if (length != other.length) {
            return false;
        }
        if (portNumber != other.portNumber) {
            return false;
        }
        if (queueId != other.queueId) {
            return false;
        }
        if (transmitBytes != other.transmitBytes) {
            return false;
        }
        if (transmitErrors != other.transmitErrors) {
            return false;
        }
        if (transmitPackets != other.transmitPackets) {
            return false;
        }
        if (durationSec != other.durationSec) {
            return false;
        }
        if (durationNanoSec != other.durationNanoSec) {
            return false;
        }
        if (properties == null) {
            if (other.properties != null) {
                return false;
            }
        } else if (!properties.equals(other.properties)) {
            return false;
        }
        return true;
    }
}
