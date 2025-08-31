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
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.util.ParseString;
import org.onosproject.floodlightpof.util.StringByteSerializer;
import org.onosproject.floodlightpof.util.U16;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents an ofp_table_stats structure.
 */
public class OFTableStatisticsReply implements OFStatistics {
    public static final int MINIMUM_LENGTH = 104;
    protected short length;
    protected byte tableId;
    protected byte type;
    protected byte flag;
    protected byte matchFieldNum;
    protected short keyLen;
    protected int size;
    protected short flowMetadataLength;
    protected long cookie;
    protected long blockCookie;
    protected long counter;
    protected String tableName;       // 64B
    protected List<OFMatch20> matchFieldList=new ArrayList<OFMatch20>();

    public void setLength(short length) {
        this.length = length;
    }

    public byte getTableId() {
        return tableId;
    }

    public void setTableId(byte tableId) {
        this.tableId = tableId;
    }

    public byte getType() {
        return type;
    }

    public void setType(byte type) {
        this.type = type;
    }

    public byte getFlag() {
        return flag;
    }

    public void setFlag(byte flag) {
        this.flag = flag;
    }

    public byte getMatchFieldNum() {
        return matchFieldNum;
    }

    public void setMatchFieldNum(byte matchFieldNum) {
        this.matchFieldNum = matchFieldNum;
    }

    public short getKeyLen() {
        return keyLen;
    }

    public void setKeyLen(short keyLen) {
        this.keyLen = keyLen;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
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

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public List<OFMatch20> getMatchFieldList() {
        return matchFieldList;
    }

    public void setMatchFieldList(List<OFMatch20> matchFieldList) {
        this.matchFieldList = matchFieldList;
    }

    public short getFlowMetadataLength() {
        return flowMetadataLength;
    }

    public void setFlowMetadataLength(short flowMetadataLength) {
        this.flowMetadataLength = flowMetadataLength;
    }

    public long getCounter() {
        return counter;
    }

    public void setCounter(long counter) {
        this.counter = counter;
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
        this.tableId = data.readByte();
        this.type = data.readByte();
        this.flag = data.readByte();
        this.matchFieldNum = data.readByte();
        this.keyLen = data.readShort();
        this.size = data.readInt();
        this.flowMetadataLength = data.readShort();
        data.skipBytes(2);
        this.cookie = data.readLong();
        this.blockCookie = data.readLong();
        this.counter = data.readLong();
        this.tableName = ParseString.nameByteToString(data);
        OFMatch20 matchField;
        for (int i = 0; i < matchFieldNum; i++) {
            matchField = new OFMatch20();
            matchField.readFrom(data);
            matchFieldList.add(matchField);
        }
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        int start=data.writerIndex();
        data.writeShort(this.length);
        data.writeByte(this.tableId);
        data.writeByte(this.type);
        data.writeByte(this.flag);
        data.writeByte(this.matchFieldNum);
        data.writeShort(this.keyLen);
        data.writeInt(this.size);
        data.writeShort(this.flowMetadataLength);
        data.writeShort(0);
        data.writeLong(this.cookie);
        data.writeLong(this.blockCookie);
        data.writeLong(this.counter);
        if(tableName != null) {
            data.writeBytes(ParseString.nameStringToBytes(this.tableName));
        }

        OFMatch20 matchField;
        for (int i = 0; i < matchFieldList.size(); i++) {
            matchField = matchFieldList.get(i);
            matchField.writeTo(data);
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start, msgLen);

    }

    @Override
    public int hashCode() {
        final int prime = 449;
        int result = 1;
        result = prime * result + length;
        result = prime * result + tableId;
        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + (int) (blockCookie ^ (blockCookie >>> 32));
        result = prime * result + matchFieldNum;
        result = prime * result + ((tableName == null) ? 0 : tableName.hashCode());
        result = prime * result + ((matchFieldList == null) ? 0 : matchFieldList.hashCode());
        result = prime * result + flowMetadataLength;
        result = prime * result + type;
        result = prime * result + flag;
        result = prime * result + keyLen;
        result = prime * result + size;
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
        if (!(obj instanceof OFTableStatisticsReply)) {
            return false;
        }
        OFTableStatisticsReply other = (OFTableStatisticsReply) obj;
        if (length != other.length) {
            return false;
        }
        if (tableId != other.tableId) {
            return false;
        }
        if (cookie != other.cookie)
            return false;
        if (blockCookie != other.blockCookie)
            return false;
        if (matchFieldNum != other.matchFieldNum) {
            return false;
        }

        if (flowMetadataLength != other.flowMetadataLength) {
            return false;
        }

        if (tableName == null) {
            if (other.tableName != null)
                return false;
        } else if (!tableName.equals(other.tableName))
            return false;

        if (matchFieldList == null) {
            if (other.matchFieldList != null)
                return false;
        } else if (!matchFieldList.equals(other.matchFieldList))
            return false;

        if (type != other.type) {
            return false;
        }

        if (flag != other.flag) {
            return false;
        }

        if (keyLen != other.keyLen) {
            return false;
        }

        if (size != other.size) {
            return false;
        }

        return true;
    }

    @Override
    public String toString() {
        return "OFTableStatisticsReply{" +
                "length=" + length +
                ", tableId=" + tableId +
                ", type=" + type +
                ", flag=" + flag +
                ", matchFieldNum=" + matchFieldNum +
                ", flowMetadataLength=" + flowMetadataLength +
                ", keyLen=" + keyLen +
                ", size=" + size +
                ", cookie=" + cookie +
                ", blockCookie=" + blockCookie +
                ", blockCookie=" + counter +
                ", tableName='" + tableName + '\'' +
                ", matchFieldList=" + matchFieldList +
                '}';
    }
}
