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
import org.onosproject.floodlightpof.protocol.OFMatch;

/**
 * Represents an ofp_flow_stats_request structure.
 */
public class OFFlowStatisticsRequest implements OFStatistics {
    protected int minLength = 24;

    protected byte tableId;
    protected byte flag;
    protected long cookie;
    protected long cookieMask;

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

    public long getCookie() {
        return cookie;
    }

    public void setCookie(long cookie) {
        this.cookie = cookie;
    }

    public long getCookieMask() {
        return cookieMask;
    }

    public void setCookieMask(long cookieMaks) {
        this.cookieMask = cookieMaks;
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
        this.cookie = data.readLong();
        this.cookieMask = data.readLong();
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        data.writeByte(this.tableId);
        data.writeByte(this.flag);
        data.writeZero(6);
        data.writeLong(this.cookie);
        data.writeLong(this.cookieMask);
    }

    @Override
    public int hashCode() {
        final int prime = 421;
        int result = 1;
        result = prime * result + tableId;
        result = prime * result + flag;
        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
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
        if (!(obj instanceof OFFlowStatisticsRequest)) {
            return false;
        }
        OFFlowStatisticsRequest other = (OFFlowStatisticsRequest) obj;

        if (tableId != other.tableId) {
            return false;
        }
        if (flag != other.flag) {
            return false;
        }
        if (cookie != other.cookie) {
            return false;
        }
        if (cookieMask != other.cookieMask) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "OFFlowStatisticsRequest{" +
                "tableId=" + tableId +
                ", flag=" + flag +
                ", cookie=" + cookie +
                ", cookieMask=" + cookieMask +
                '}';
    }
}
