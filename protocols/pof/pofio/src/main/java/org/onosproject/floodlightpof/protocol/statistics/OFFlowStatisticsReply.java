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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.codehaus.jackson.annotate.JsonIgnore;
import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFFlowMod;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.util.U16;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Represents an ofp_flow_stats structure.
 */
public class OFFlowStatisticsReply implements OFStatistics {
    private static final Logger log = LoggerFactory.getLogger(OFFlowStatisticsReply.class);
    public static final int MINIMUM_LENGTH = 32;
    protected short length;
    protected short priority;
    protected byte flag;
    protected byte tableId;
    protected short flowMetadataLen;
    protected short idleTimeout;
    protected short hardTimeout;
    protected short flowFlags;
    protected byte matchFieldNum;
    protected long cookie;
    protected long blockCookie;
    protected long counter;
    protected List<OFMatchX> matchList;
    protected byte[] flowMetadata;

    public short getPriority() {
        return priority;
    }

    public void setPriority(short priority) {
        this.priority = priority;
    }

    public byte getFlag() {
        return flag;
    }

    public void setFlag(byte flag) {
        this.flag = flag;
    }

    public byte getTableId() {
        return tableId;
    }

    public void setTableId(byte tableId) {
        this.tableId = tableId;
    }

    public short getFlowMetadataLen() {
        return flowMetadataLen;
    }

    public void setFlowMetadataLen(short flowMetadataLen) {
        this.flowMetadataLen = flowMetadataLen;
    }

    public short getIdleTimeout() {
        return idleTimeout;
    }

    public void setIdleTimeout(short idleTimeout) {
        this.idleTimeout = idleTimeout;
    }

    public short getHardTimeout() {
        return hardTimeout;
    }

    public void setHardTimeout(short hardTimeout) {
        this.hardTimeout = hardTimeout;
    }

    public short getFlowFlags() {
        return flowFlags;
    }

    public void setFlowFlags(short flowFlags) {
        this.flowFlags = flowFlags;
    }

    public byte getMatchFieldNum() {
        return matchFieldNum;
    }

    public void setMatchFieldNum(byte matchFieldNum) {
        this.matchFieldNum = matchFieldNum;
    }

    public long getCookie() {
        return cookie;
    }

    public void setCookie(long cookie) {
        this.cookie = cookie;
    }

    public long getBlockCookie() {
        return blockCookie;
    }

    public void setBlockCookie(long blockCookie) {
        this.blockCookie = blockCookie;
    }

    public List<OFMatchX> getMatchList() {
        return matchList;
    }

    public void setMatchList(List<OFMatchX> matchList) {
        this.matchList = matchList;
    }

    public byte[] getFlowMetadata() {
        return flowMetadata;
    }

    public void setFlowMetadata(byte[] flowMetadata) {
        this.flowMetadata = flowMetadata;
    }

    public long getCounter() {
        return counter;
    }

    public void setCounter(long counter) {
        this.counter = counter;
    }

    /**
     * @param length the length to set
     */
    public void setLength(short length) {
        this.length = length;
    }

    @Override
    public int getLength() {
        if (this.length <= MINIMUM_LENGTH) {
            return MINIMUM_LENGTH;
        }
        return U16.f(length);
    }


    @Override
    public void readFrom(ChannelBuffer data) {
        int start=data.readerIndex();
        this.length = data.readShort();
        this.priority = data.readShort();
        this.flag = data.readByte();
        this.tableId = data.readByte();
        this.flowMetadataLen = data.readShort();
        this.idleTimeout = data.readShort();
        this.hardTimeout = data.readShort();
        this.flowFlags = data.readShort();
        this.matchFieldNum = data.readByte();
        data.readByte(); // pad
        this.cookie = data.readLong();
        this.blockCookie = data.readLong();
        this.counter = data.readLong();
        if (this.matchList == null) {
            this.matchList = new ArrayList<OFMatchX>();
        } else {
            this.matchList.clear();
        }
        OFMatchX matchX;
        for (int i = 0; i < this.matchFieldNum; i++) {
            matchX = new OFMatchX();
            matchX.readFrom(data);
            this.matchList.add(matchX);
        }

        int thisLen=data.readerIndex()-start;
        int len = this.getLength()-thisLen;
        if(len >= 0) {
            this.flowMetadata = new byte[len];
            data.readBytes(this.flowMetadata);
        }else {
            log.error("ChannelBuffer readableBytes is wrong!");
        }


    }

    @Override
    public void writeTo(ChannelBuffer data) {
        int start=data.writerIndex();
        data.writeShort(this.length);
        data.writeShort(this.priority);
        data.writeByte(this.flag);
        data.writeByte(this.tableId);
        if(this.flowMetadata != null) {
            data.writeShort(this.flowMetadata.length);
        }else {
            data.writeZero(2);
        }
        data.writeShort(this.idleTimeout);
        data.writeShort(this.hardTimeout);
        data.writeShort(this.flowFlags);
        if(this.matchList != null) {
            data.writeByte(this.matchList.size());
        }else {
            data.writeByte(0);
        }
        data.writeByte(0);
        data.writeLong(this.cookie);
        data.writeLong(this.blockCookie);
        data.writeLong(this.counter);
        if(this.matchList != null) {
            OFMatchX matchX;

            for (int i=0; i < matchList.size(); i++) {
                matchX = matchList.get(i);
                matchX.writeTo(data);
            }
        }
        if(this.flowMetadata != null && this.flowMetadataLen != 0) {
            data.writeBytes(this.flowMetadata);
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start, msgLen);
    }

    @Override
    public int hashCode() {
        final int prime = 419;
        int result = 1;
        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + (int) (blockCookie ^ (blockCookie >>> 32));
        result = prime * result + priority;
        result = prime * result + tableId;
        result = prime * result + hardTimeout;
        result = prime * result + idleTimeout;
        result = prime * result + length;
        result = prime * result + matchFieldNum;
        result = prime * result + ((matchList == null) ? 0 : matchList.hashCode());
        result = prime * result + flowMetadataLen;
        result = prime * result + Arrays.hashCode(flowMetadata);
        result = prime * result + flowFlags;
        result = prime * result + flag;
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
        if (!(obj instanceof OFFlowStatisticsReply)) {
            return false;
        }
        OFFlowStatisticsReply other = (OFFlowStatisticsReply) obj;

        if (cookie != other.cookie) {
            return false;
        }

        if (blockCookie != other.blockCookie) {
            return false;
        }

        if (priority != other.priority) {
            return false;
        }
        if (tableId != other.tableId) {
            return false;
        }
        if (hardTimeout != other.hardTimeout) {
            return false;
        }
        if (idleTimeout != other.idleTimeout) {
            return false;
        }
        if (length != other.length) {
            return false;
        }

        if (matchFieldNum != other.matchFieldNum) {
            return false;
        }

        if (matchList == null) {
            if (other.matchList != null) {
                return false;
            }
        } else if (!matchList.equals(other.matchList)) {
            return false;
        }

        if (flowMetadataLen != other.flowMetadataLen)
            return false;
        if (!Arrays.equals(flowMetadata, other.flowMetadata))
            return false;

        if (priority != other.priority) {
            return false;
        }

        if (flowFlags != other.flowFlags) {
            return false;
        }

        if (flag != other.flag) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "OFFlowStatisticsReply{" +
                "length=" + length +
                ", priority=" + priority +
                ", flag=" + flag +
                ", tableId=" + tableId +
                ", flowMetadataLen=" + flowMetadataLen +
                ", idleTimeout=" + idleTimeout +
                ", hardTimeout=" + hardTimeout +
                ", flowFlags=" + flowFlags +
                ", matchFieldNum=" + matchFieldNum +
                ", cookie=" + cookie +
                ", blockCookie=" + blockCookie +
                ", matchList=" + matchList +
                ", flowMetadata=" + Arrays.toString(flowMetadata) +
                '}';
    }
}
