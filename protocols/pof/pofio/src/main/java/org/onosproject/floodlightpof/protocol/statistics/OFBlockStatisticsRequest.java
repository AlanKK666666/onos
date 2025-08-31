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

import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;

import java.util.List;

/**
 * Represents an ofp_table_stats structure.
 */
public class OFBlockStatisticsRequest implements OFStatistics{
    protected int minLength = 24;
    protected long cookie;
    protected long cookieMask;
    protected byte flag;


    public long getCookie() {
        return cookie;
    }

    public void setCookie(long cookie) {
        this.cookie = cookie;
    }

    public long getCookieMask() {
        return cookieMask;
    }

    public void setCookieMask(long cookieMask) {
        this.cookieMask = cookieMask;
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
        this.cookie = data.readLong();
        this.cookieMask = data.readLong();
        this.flag = data.readByte();
        data.skipBytes(7);
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        data.writeLong(this.cookie);
        data.writeLong(this.cookieMask);
        data.writeByte(this.flag);
        data.writeZero(7);
    }




    @Override
    public int hashCode() {
        final int prime = 449;
        int result = 1;
        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
        result = prime * result + flag;

        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!super.equals(obj))
            return false;
        if (getClass() != obj.getClass())
            return false;
        OFBlockStatisticsRequest other = (OFBlockStatisticsRequest) obj;

        if (cookie != other.cookie)
            return false;

        if (cookieMask != other.cookieMask)
            return false;

        if (flag != other.flag)
            return false;

        return true;
    }
}
