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

package org.onosproject.floodlightpof.protocol;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.util.HexString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.onosproject.floodlightpof.protocol.OFAddedAndFailedModBase;

/**
 * Modified by Song Jian (jack.songjian@huawei.com), Huawei Technologies Co., Ltd.
 *      Modify the OFPFC_ command to enum
 *      Delete class member:
 *          actionFactory, match, bufferId, outPort, flags, actions
 *      Add class member:
 *          matchFieldNum, instructionNum, counterId, cookieMask, tableId,
 *          tableType, index(flowId), matchList, instructionList, instructionFactory
 *      Modify class member:
 *          short command is changed to byte command
 *
 *      Modify the set/get/writeTo/readFrom methods based on updated class member
 */

/**
 * Represents an ofp_flow_mod message.
 *
 */
public class OFFlowModBody implements OFAddedAndFailedModBase{
    public static final int MINIMUM_LENGTH = 56;

    private static final Logger log = LoggerFactory.getLogger(OFFlowModBody.class);
    protected long cookie;
    protected long cookieMask;

    protected long counterCookie;
    protected long instructionBlockCookie;

    protected short tableId;
    protected short slotId;
    protected byte command;
    protected int idleTimeout;
    protected int hardTimeout;

    protected int priority;
    protected byte matchFieldNum;
    protected int index;

    protected short flags;
    protected short flowMetadataLen;

    protected byte[] flowMetadata;
    protected List<OFMatchX> matchList;

    public enum OFFlowEntryCmd {
        OFPFC_ADD,                  /* New flow. */
        OFPFC_MODIFY,               /* Modify all matching flows. */
        OFPFC_MODIFY_STRICT,        /* Modify entry strictly matching wildcards */
        OFPFC_DELETE,               /* Delete all matching flows. */
        OFPFC_DELETE_STRICT         /* Strictly match wildcards and priority. */
    }

    public OFFlowModBody() {

    }


    /**
     * Get cookie.
     * @return cookie
     */
    public long getCookie() {
        return this.cookie;
    }

    /**
     * Set cookie.
     * @param cooKie
     */
    public OFFlowModBody setCookie(long cooKie) {
        this.cookie = cooKie;
        return this;
    }

    /**
     * Get command.
     * @return command
     */
    public byte getCommand() {
        return this.command;
    }

    /**
     * Set command.
     * @param commAnd
     */
    public OFFlowModBody setCommand(byte commAnd) {
        checkArgument(command >= 0, "command cannot be less than 0");
        if(command >= 0) {
            this.command = commAnd;
        }
        return this;
    }




    public int getPriority() {
        return priority;
    }


    public void setPriority(int priority) {
        checkArgument(priority >= 0, "priority cannot be less than 0");
        if(priority >= 0) {
            this.priority = priority;
        }

    }


    public short getTableId() {
        return tableId;
    }


    public int getIdleTimeout() {
        return idleTimeout;
    }


    public int getHardTimeout() {
        return hardTimeout;
    }


    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {   	
        this.index = index;
    }


    public long getCookieMask() {
        return cookieMask;
    }

    public void setCookieMask(long cookieMask) {
        this.cookieMask = cookieMask;
    }

    public long getCounterCookie() {
        return counterCookie;
    }

    public void setCounterCookie(long counterCookie) {
        this.counterCookie = counterCookie;
    }

    public long getInstructionBlockCookie() {
        return instructionBlockCookie;
    }

    public void setInstructionBlockCookie(long instructionBlockCookie) {
            this.instructionBlockCookie = instructionBlockCookie;
    }


    public void setTableId(byte tableId) {
        checkArgument(tableId >= 0, "tableId cannot be less than 0");
        if(tableId >= 0) {
            this.tableId = tableId;
        }

    }

    public short getSlotId() {
        return slotId;
    }

    public void setSlotId(short slotId) {
        checkArgument(slotId >= -1, "slotId cannot be less than -1");
        if(slotId >= -1) {
            this.slotId = slotId;
        }

    }


    public void setIdleTimeout(short idleTimeout) {
        checkArgument(idleTimeout >= 0, "idleTimeout cannot be less than 0");
        if(idleTimeout >= 0) {
            this.idleTimeout = idleTimeout;
        }

    }



    public void setHardTimeout(short hardTimeout) {
        checkArgument(hardTimeout >= 0, "hardTimeout cannot be less than 0");
        if(hardTimeout >= 0) {
            this.hardTimeout = hardTimeout;
        }

    }

    public byte getMatchFieldNum() {
        return matchFieldNum;
    }

    public void setTableId(short tableId) {
        checkArgument(tableId >= 0, "tableId cannot be less than 0");
        if(tableId >= 0) {
            this.tableId = tableId;
        }
    }


    public void setIdleTimeout(int idleTimeout) {
        checkArgument(idleTimeout >= 0, "idleTimeout cannot be less than 0");
        if(idleTimeout >= 0) {
            this.idleTimeout = idleTimeout;
        }
    }


    public void setHardTimeout(int hardTimeout) {
        checkArgument(hardTimeout >= 0, "hardTimeout cannot be less than 0");
        if(hardTimeout >= 0) {
            this.hardTimeout = hardTimeout;
        }
    }


    public void setMatchFieldNum(byte matchFieldNum) {
        checkArgument(matchFieldNum >= 0, "matchFieldNum cannot be less than 0");
        if(matchFieldNum >= 0) {
            this.matchFieldNum = matchFieldNum;
        }

    }

    public byte[] getFlowMetadata() {
        return flowMetadata;
    }

    public void setFlowMetadata(byte[] flowMetadata) {
        this.flowMetadata = checkNotNull(flowMetadata);
    }

    public List<OFMatchX> getMatchList() {
        return matchList;
    }

    public void setMatchList(List<OFMatchX> matchList) {
        this.matchList = checkNotNull(matchList);
    }

    public short getFlags() {
        return flags;
    }

    public void setFlags(short flags) {

            this.flags = flags;

    }

    public short getFlowMetadataLen() {
        return flowMetadataLen;
    }


    public void setFlowMetadataLen(short flowMetadataLen) {
        checkArgument(flowMetadataLen >= 0, "flowMetadataLen cannot be less than 0");
        this.flowMetadataLen = flowMetadataLen;
    }

    @Override
    public void readFrom(ChannelBuffer data,int bodyLen) {
        int start=data.readerIndex();
        if(data.readableBytes() >= MINIMUM_LENGTH) {
            this.cookie = data.readLong();
            this.cookieMask = data.readLong();
            this.counterCookie = data.readLong();
            this.instructionBlockCookie = data.readLong();

            this.tableId = data.readUnsignedByte();
            this.command = data.readByte();
            this.slotId = data.readShort();

            this.idleTimeout = data.readUnsignedShort();
            this.hardTimeout = data.readUnsignedShort();



            this.index = data.readInt();
            this.priority = data.readUnsignedShort();
            this.matchFieldNum = data.readByte();
            data.skipBytes(1);

            this.flags = data.readShort();
            this.flowMetadataLen = data.readShort();
            data.skipBytes(4);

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
            int len = bodyLen-thisLen;
            if(len >= 0) {
                 this.flowMetadata = new byte[len];
                 data.readBytes(this.flowMetadata);
            }else {
                log.error("ChannelBuffer readableBytes is wrong!");
            }


        }else {
            log.error("ChannelBuffer readableBytes is wrong!");
        }
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        data.writeLong(this.cookie);
        data.writeLong(this.cookieMask);
        data.writeLong(this.counterCookie);
        data.writeLong(this.instructionBlockCookie);
        
        data.writeByte(this.tableId);
        data.writeByte(this.command);
        data.writeShort(this.slotId);     
        data.writeShort(this.idleTimeout);
        data.writeShort(this.hardTimeout);
        
        data.writeInt(this.index);
        data.writeShort(priority); 
        if(this.matchList != null) {
            data.writeByte(this.matchList.size());
        }else {
            data.writeByte(0);
        } 
        data.writeZero(1);
               
        data.writeShort(this.flags);
        if(this.flowMetadata != null) {
            data.writeShort(this.flowMetadata.length);
        }else {
            data.writeZero(2);
        }
        data.writeZero(4);
        
        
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
    }

    public String toBytesString() {
        StringBuffer ts = new StringBuffer();
        ts.append(HexString.toHex(cookie));
        ts.append(HexString.toHex(cookieMask));
        ts.append(HexString.toHex(counterCookie));
        ts.append(HexString.toHex(instructionBlockCookie));
        ts.append(HexString.toHex(tableId));
        ts.append(HexString.toHex(command));
        ts.append(HexString.toHex(slotId));
        ts.append(HexString.toHex(idleTimeout));
        ts.append(HexString.toHex(hardTimeout));


        ts.append(HexString.toHex(index));
        ts.append(HexString.toHex(priority));
        ts.append(HexString.toHex(matchFieldNum));
        ts.append(HexString.byteZeroEnd(1));

        ts.append(HexString.toHex(flags));
        ts.append(HexString.toHex(flowMetadata.length));
        ts.append(HexString.byteZeroEnd(4));


        if(this.matchList != null) {
            OFMatchX matchX;
            for (int i = 0; i < matchFieldNum; i++) {
                matchX = matchList.get(i);
                ts.append(matchX.toBytesString());
            }
        }    

        if(this.flowMetadata != null) {
            ts.append(HexString.toHex(flowMetadata));
        }
        return ts.toString();

    }


    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;

        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
        result = prime * result + matchFieldNum;
        result = prime * result + ((matchList == null) ? 0 : matchList.hashCode());
        result = prime * result + (int) (instructionBlockCookie ^ (instructionBlockCookie >>> 32));
        result = prime * result + flowMetadataLen;
        result = prime * result + Arrays.hashCode(flowMetadata);
        result = prime * result + tableId;
        result = prime * result + priority;
        result = prime * result + command;


        result = prime * result + (int) (counterCookie ^ (counterCookie >>> 32));
        result = prime * result + flags;

        result = prime * result + hardTimeout;
        result = prime * result + idleTimeout;




        result = prime * result + slotId;
        result = prime * result + index;

        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (getClass() != obj.getClass())
            return false;
        OFFlowModBody other = (OFFlowModBody) obj;
        if (cookie != other.cookie)
            return false;
        if (cookieMask != other.cookieMask)
            return false;
        if (tableId != other.tableId)
            return false;
        if (priority != other.priority)
            return false;

        if (command != other.command)
            return false;
        if (matchFieldNum != other.matchFieldNum)
            return false;
        if (matchList == null) {
            if (other.matchList != null)
                return false;
        } else if (!matchList.equals(other.matchList))
            return false;
        if (instructionBlockCookie != other.instructionBlockCookie)
            return false;
        if (flowMetadataLen != other.flowMetadataLen)
            return false;
        if (!Arrays.equals(flowMetadata, other.flowMetadata))
            return false;

        if (counterCookie != other.counterCookie)
            return false;
        if (flags != other.flags)
            return false;

        if (hardTimeout != other.hardTimeout)
            return false;
        if (idleTimeout != other.idleTimeout)
            return false;
        if (slotId != other.slotId)
            return false;
        if (index != other.index)
            return false;


        return true;
    }

    @Override
    public String toString() {
        StringBuffer ts = new StringBuffer();    	
        ts.append("FlowMod:cookie=");
        ts.append(cookie);
        ts.append(";cookieMask=");
        ts.append(cookieMask);
        ts.append(";counterCookie=");
        ts.append(counterCookie);
        ts.append(";instructionBlockCookie=");
        ts.append(instructionBlockCookie);
        ts.append(";tableId=");
        ts.append(tableId);
        ts.append(";slotId=");
        ts.append(slotId);
        ts.append(";command=");
        ts.append(command);
        ts.append(";idleTimeout=");
        ts.append(idleTimeout);
        ts.append(";hardTimeout=");
        ts.append(hardTimeout);
        ts.append(";priority=");
        ts.append(priority);
        ts.append(";matchFieldNum=");
        ts.append(matchFieldNum);
        ts.append(";index=");
        ts.append(index);
        ts.append(";flowMetadataLen=");
        ts.append(flowMetadataLen);
        ts.append(";flags=");
        ts.append(flags);
        ts.append(";flowMetadata=");
        ts.append(flowMetadata);
        if (this.matchList != null) {
            ts.append(";match(");
            ts.append(matchList.size());
            ts.append(")=");
            for (OFMatchX match : matchList) {
                ts.append(match.toString());
                ts.append(",");
            }
        } else {
            ts.append(";match=null");
        }

        return ts.toString();
        
    }

}
