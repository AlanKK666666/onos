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
import org.onosproject.floodlightpof.util.StringByteSerializer;

/**
 * Represents an ofp_table_stats structure.
 */
public class OFTableStatisticsRequest implements OFStatistics {
    protected int minLength = 8;

    protected byte tableId;
    protected byte flag;

    public byte getTableId() {
        return tableId;
    }

    public void setTableId(byte tableId) {
        this.tableId = tableId;
    }

    public byte getFlag() {
        return flag;
    }

    public void setFlag(byte flag) {
        this.flag = flag;
    }

    @Override
    public int getLength() {
        return minLength;
    }

    @Override
    public void readFrom(ChannelBuffer data) {
        this.tableId = data.readByte();
        this.flag = data.readByte();
        data.skipBytes(6);

    }

    @Override
    public void writeTo(ChannelBuffer data) {
        data.writeByte(this.tableId);
        data.writeByte(this.flag);
        data.writeZero(6);
    }

    @Override
    public int hashCode() {
        final int prime = 449;
        int result = 1;
        result = prime * result + tableId;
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
        if (!(obj instanceof OFTableStatisticsRequest)) {
            return false;
        }
        OFTableStatisticsRequest other = (OFTableStatisticsRequest) obj;
        if (tableId != other.tableId) {
            return false;
        }
        if (flag != other.flag) {
            return false;
        }

        return true;
    }

    @Override
    public String toString() {
        return "OFTableStatisticsRequest{" +
                "tableId=" + tableId +
                ", flag=" + flag +
                '}';
    }
}
