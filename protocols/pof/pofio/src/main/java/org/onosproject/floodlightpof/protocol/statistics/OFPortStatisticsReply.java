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


import org.jboss.netty.buffer.ChannelBuffer;

import java.util.Optional;

/**
 * Represents an ofp_port_stats structure.
 */
public class OFPortStatisticsReply implements OFStatistics {
    public static final int MINIMUM_LENGTH = 80;
    public static final int OLD_LENGTH = 80;
    protected short length;
    protected int portNumber;
    protected int  durationSec;
    protected int  durationNsec;
    protected long receivePackets;
    protected long transmitPackets;
    protected long receiveBytes;
    protected long transmitBytes;
    protected long receiveDropped;
    protected long transmitDropped;
    protected long receiveErrors;
    protected long transmitErrors;
    protected Optional<Long> upBandWidth = Optional.ofNullable(null);
    protected Optional<Long> downBandWidth = Optional.ofNullable(null);
    protected Optional<Long> highRelTransmitPackets = Optional.ofNullable(null);
    protected Optional<Long> highRelRetransmitPackets = Optional.ofNullable(null);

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

    public int getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(int durationSec) {
        this.durationSec = durationSec;
    }

    public int getDurationNsec() {
        return durationNsec;
    }

    public void setDurationNsec(int durationNsec) {
        this.durationNsec = durationNsec;
    }

    /**
     * @return the receivePackets
     */
    public long getreceivePackets() {
        return receivePackets;
    }

    /**
     * @param receivePacKeTs the receivePackets to set
     */
    public void setreceivePackets(long receivePacKeTs) {
        this.receivePackets = receivePacKeTs;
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
     * @return the receiveBytes
     */
    public long getReceiveBytes() {
        return receiveBytes;
    }

    /**
     * @param receiveBytes the receiveBytes to set
     */
    public void setReceiveBytes(long receiveBytes) {
        this.receiveBytes = receiveBytes;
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
     * @return the receiveDropped
     */
    public long getReceiveDropped() {
        return receiveDropped;
    }

    /**
     * @param receiveDropped the receiveDropped to set
     */
    public void setReceiveDropped(long receiveDropped) {
        this.receiveDropped = receiveDropped;
    }

    /**
     * @return the transmitDropped
     */
    public long getTransmitDropped() {
        return transmitDropped;
    }

    /**
     * @param transmitDropped the transmitDropped to set
     */
    public void setTransmitDropped(long transmitDropped) {
        this.transmitDropped = transmitDropped;
    }

    /**
     * @return the receiveErrors
     */
    public long getreceiveErrors() {
        return receiveErrors;
    }

    /**
     * @param receiveErrOrs the receiveErrors to set
     */
    public void setreceiveErrors(long receiveErrOrs) {
        this.receiveErrors = receiveErrOrs;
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

    public Long getUpBandWidth() {
        if(upBandWidth.isPresent()){
            return upBandWidth.get();
        }else{
            return null;
        }
    }

    public void setUpBandWidth(long upBandWidth) {
        this.upBandWidth = Optional.ofNullable(upBandWidth);
    }

    public Long getDownBandWidth() {
        if(downBandWidth.isPresent()){
            return downBandWidth.get();
        }else{
            return null;
        }

    }

    public void setDownBandWidth(long downBandWidth) {
        this.downBandWidth = Optional.ofNullable(downBandWidth);
    }

    public Optional<Long> getHighRelTransmitPackets() {
        return highRelTransmitPackets;
    }

    public void setHighRelTransmitPackets(Long highRelTransmitPackets) {
        this.highRelTransmitPackets = Optional.ofNullable(highRelTransmitPackets);
    }

    public Optional<Long> getHighRelRetransmitPackets() {
        return highRelRetransmitPackets;
    }

    public void setHighRelRetransmitPackets(Long highRelRetransmitPackets) {
        this.highRelRetransmitPackets = Optional.ofNullable(highRelRetransmitPackets);
    }

    @Override
    public int getLength() {
        if (this.length <= MINIMUM_LENGTH) {
            return MINIMUM_LENGTH;
        }
        return length;
    }

    @Override
    public void readFrom(ChannelBuffer data) {
        int start=data.readerIndex();
        this.length = data.readShort();
        data.readShort(); // pad
        this.portNumber = data.readInt();
        this.durationSec = data.readInt();
        this.durationNsec = data.readInt();
        this.receivePackets = data.readLong();
        this.transmitPackets = data.readLong();
        this.receiveBytes = data.readLong();
        this.transmitBytes = data.readLong();
        this.receiveDropped = data.readLong();
        this.transmitDropped = data.readLong();
        this.receiveErrors = data.readLong();
        this.transmitErrors = data.readLong();
        if(this.length > OLD_LENGTH) {
            this.upBandWidth = Optional.ofNullable(data.readLong());
            this.downBandWidth = Optional.ofNullable(data.readLong());
        }
        if(this.length > OLD_LENGTH + 16) {
            this.highRelTransmitPackets = Optional.ofNullable(data.readLong());
            this.highRelRetransmitPackets = Optional.ofNullable(data.readLong());
        }
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        int start=data.writerIndex();
        data.writeShort(this.length);
        data.writeShort(0);
        data.writeInt(this.portNumber);
        data.writeInt(this.durationSec);
        data.writeInt(this.durationNsec);
        data.writeLong(this.receivePackets);
        data.writeLong(this.transmitPackets);
        data.writeLong(this.receiveBytes);
        data.writeLong(this.transmitBytes);
        data.writeLong(this.receiveDropped);
        data.writeLong(this.transmitDropped);
        data.writeLong(this.receiveErrors);
        data.writeLong(this.transmitErrors);
        if(this.upBandWidth.isPresent()){
            data.writeLong(this.upBandWidth.get());
        }
        if(this.downBandWidth.isPresent()){
            data.writeLong(this.downBandWidth.get());
        }
        if(this.highRelTransmitPackets.isPresent()){
            data.writeLong(this.highRelTransmitPackets.get());
        }
        if(this.highRelRetransmitPackets.isPresent()){
            data.writeLong(this.highRelRetransmitPackets.get());
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start, msgLen);
    }

    @Override
    public int hashCode() {
        final int prime = 431;
        int result = 1;
        result = prime * result + length;
        result = prime * result + portNumber;
        result = prime * result + durationSec;
        result = prime * result + durationNsec;
        result = prime * result
                + (int) (receivePackets ^ (receivePackets >>> 32));
        result = prime * result
                + (int) (receiveBytes ^ (receiveBytes >>> 32));
        result = prime * result
                + (int) (receiveDropped ^ (receiveDropped >>> 32));
        result = prime * result
                + (int) (receiveErrors ^ (receiveErrors >>> 32));
        result = prime * result
                + (int) (transmitBytes ^ (transmitBytes >>> 32));
        result = prime * result
                + (int) (transmitDropped ^ (transmitDropped >>> 32));
        result = prime * result
                + (int) (transmitErrors ^ (transmitErrors >>> 32));
        result = prime * result
                + (int) (transmitPackets ^ (transmitPackets >>> 32));
        if(upBandWidth.isPresent()){
            result = prime * result
                    + (int) (upBandWidth.get() ^ (upBandWidth.get() >>> 32));
        }
        if(downBandWidth.isPresent()){
            result = prime * result
                    + (int) (downBandWidth.get() ^ (downBandWidth.get() >>> 32));
        }
        if(highRelTransmitPackets.isPresent()){
            result = prime * result
                    + (int) (highRelTransmitPackets.get() ^ (highRelTransmitPackets.get() >>> 32));
        }
        if(highRelRetransmitPackets.isPresent()){
            result = prime * result
                    + (int) (highRelRetransmitPackets.get() ^ (highRelRetransmitPackets.get() >>> 32));
        }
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
        if (!(obj instanceof OFPortStatisticsReply)) {
            return false;
        }
        OFPortStatisticsReply other = (OFPortStatisticsReply) obj;

        if (length != other.length) {
            return false;
        }
        if (portNumber != other.portNumber) {
            return false;
        }
        if (durationSec != other.durationSec) {
            return false;
        }
        if (durationNsec != other.durationNsec) {
            return false;
        }
        if (receivePackets != other.receivePackets) {
            return false;
        }
        if (receiveBytes != other.receiveBytes) {
            return false;
        }
        if (receiveDropped != other.receiveDropped) {
            return false;
        }
        if (receiveErrors != other.receiveErrors) {
            return false;
        }
        if (transmitBytes != other.transmitBytes) {
            return false;
        }
        if (transmitDropped != other.transmitDropped) {
            return false;
        }
        if (transmitErrors != other.transmitErrors) {
            return false;
        }
        if (transmitPackets != other.transmitPackets) {
            return false;
        }
        if (upBandWidth.equals(other.upBandWidth)) {
            return false;
        }
        if (downBandWidth.equals(other.downBandWidth)) {
            return false;
        }
        if (highRelTransmitPackets.equals(other.highRelTransmitPackets)) {
            return false;
        }
        if (highRelRetransmitPackets.equals(other.highRelRetransmitPackets)) {
            return false;
        }
        return true;
    }
}
