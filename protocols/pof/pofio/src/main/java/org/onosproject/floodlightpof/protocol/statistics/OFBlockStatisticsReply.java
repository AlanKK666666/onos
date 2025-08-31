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
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactory;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.statistics.OFFlowStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.floodlightpof.util.U16;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactory;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactoryAware;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Represents an ofp_table_stats structure.
 */
public class OFBlockStatisticsReply implements OFStatistics,OFInstructionFactoryAware,Cloneable {
    private static final Logger log = LoggerFactory.getLogger(OFBlockStatisticsReply.class);
    public static final int MINIMUM_LENGTH = 16;
    protected short  length;
    protected byte relatedTableId;
    protected byte flag;
    protected short insNum;
    protected long cookie;
    protected List<OFInstruction> instructionList;
    protected OFInstructionFactory instructionFactory;

    public void setLength(short length) {
        this.length = length;
    }

    public byte getRelatedTableId() {
        return relatedTableId;
    }

    public void setRelatedTableId(byte relatedTableId) {
        this.relatedTableId = relatedTableId;
    }

    public byte getFlag() {
        return flag;
    }

    public void setFlag(byte flag) {
        this.flag = flag;
    }

    public short getInsNum() {
        return insNum;
    }

    public void setInsNum(short insNum) {
        this.insNum = insNum;
    }

    public long getCookie() {
        return cookie;
    }

    public void setCookie(long cookie) {
        this.cookie = cookie;
    }

    public List<OFInstruction> getInstructionList() {
        return instructionList;
    }

    public void setInstructionList(List<OFInstruction> instructionList) {
        this.instructionList = instructionList;
    }

    public OFInstructionFactory getInstructionFactory() {
        return instructionFactory;
    }

    @Override
    public void setInstructionFactory(OFInstructionFactory instructionFactory) {
        this.instructionFactory = instructionFactory;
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
        this.relatedTableId = data.readByte();
        this.flag = data.readByte();
        this.insNum = data.readShort();
        data.skipBytes(2);
        this.cookie = data.readLong();
        if (this.instructionFactory == null) {

            throw new RuntimeException("OFInstructionFactory not set");
        }

        int thisLen=data.readerIndex()-start;
        int tlvlen = this.getLength()-thisLen;
        if(tlvlen >= 0) {
            this.instructionList = this.instructionFactory.parseInstructions(data, tlvlen);
        }else {
            log.error("instructionList's length is wrong");
        }
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        data.writeShort(this.length);
        data.writeByte(this.relatedTableId);
        data.writeByte(this.flag);
        if(this.instructionList != null) {
            data.writeShort(this.instructionList.size());
        }else {
            data.writeShort(0);
        }
        data.writeShort(0);
        data.writeLong(this.cookie);
        if (this.instructionList != null){
            OFInstruction instruction;

            for (int i = 0; i < instructionList.size(); i++) {
                instruction = instructionList.get(i);
                if (instruction != null){
                    instruction.writeTo(data);
                }
            }
        }
    }




    @Override
    public int hashCode() {
        final int prime = 449;
        int result = 1;
        result = prime * result + length;
        result = prime * result + relatedTableId;
        result = prime * result + flag;
        result = prime * result + insNum;
        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + ((instructionFactory == null) ? 0 : instructionFactory.hashCode());
        result = prime * result + ((instructionList == null) ? 0 : instructionList.hashCode());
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
        OFBlockStatisticsReply other = (OFBlockStatisticsReply) obj;

        if (length != other.length)
            return false;
        if (cookie != other.cookie)
            return false;
        if (instructionFactory == null) {
            if (other.instructionFactory != null)
                return false;
        } else if (!instructionFactory.equals(other.instructionFactory))
            return false;
        if (insNum != other.insNum)
            return false;
        if (instructionList == null) {
            if (other.instructionList != null)
                return false;
        } else if (!instructionList.equals(other.instructionList))
            return false;
        if (flag != other.flag)
            return false;
        if (relatedTableId != other.relatedTableId)
            return false;

        return true;
    }

    @Override
    public String toString() {
        return "OFBlockStatisticsReply{" +
                "length=" + length +
                ", relatedTableId=" + relatedTableId +
                ", flag=" + flag +
                ", insNum=" + insNum +
                ", cookie=" + cookie +
                ", instructionList=" + instructionList +
                ", instructionFactory=" + instructionFactory +
                '}';
    }
}
