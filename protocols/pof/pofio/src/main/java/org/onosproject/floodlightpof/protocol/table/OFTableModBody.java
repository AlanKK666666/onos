/**
 * Copyright (c) 2012, 2013, Huawei Technologies Co., Ltd.
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package org.onosproject.floodlightpof.protocol.table;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFType;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.ParseString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.onosproject.floodlightpof.protocol.OFAddedAndFailedModBase;


/**
 * OFTableMod<br>.
 * {<br>
 *      {@link OFMessage} header;<br>
 *      {@link OFFlowTable} flowTable;<br>
 * } //sizeof()= 8 + {@link OFFlowTable#MINIMUM_LENGTH}
 *
 * @see OFFlowTable
 *
 *
 */
public class OFTableModBody implements OFAddedAndFailedModBase{
    public static final int MINIMUM_LENGTH = 32 + OFGlobal.OFP_NAME_MAX_LENGTH;

    private static final Logger log = LoggerFactory.getLogger(OFTableModBody.class);
    public enum OFTableModCmd {
        OFPTC_ADD,
        OFPTC_MODIFY,
        OFPTC_DELETE,
        OFPTC_QUERY,
        OFPTC_DELETE_RESULT
    }
    protected long cookie;
    protected long cookieMask;
    protected OFTableModCmd command;  // 1B
    protected short tableId;
    protected OFTableType tableType;  // 1B
    protected byte matchFieldNum;
    protected int tableSize;

    protected int keyLength;
    protected short slotId;
    protected short flags; // 2B
    protected short flowMetadataLen;
    protected long defaultIblockCookie;
    protected String tableName;       // 64B
    protected List<OFMatch20> matchFieldList=new ArrayList<OFMatch20>();  // 8 * 8 = 64B


    public OFTableModBody() {}

    public long getDefaultIblockCookie() {
        return defaultIblockCookie;
    }

    public void setDefaultIblockCookie(long defaultIblockCookie) {
        this.defaultIblockCookie = defaultIblockCookie;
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

    public void setCookieMask(long cookieMask) {
            this.cookieMask = cookieMask;
    }

    public OFTableModCmd getCommand() {
        return command;
    }

    public void setCommand(OFTableModCmd command) {
        this.command = checkNotNull(command);
    }


    public OFTableType getTableType() {
        return tableType;
    }

    public void setTableType(OFTableType tableType) {
        this.tableType = checkNotNull(tableType);
    }

    public byte getMatchFieldNum() {
        return matchFieldNum;
    }

    public void setMatchFieldNum(byte matchFieldNum) {
        checkArgument(matchFieldNum >= 0, "matchFieldNum cannot be less than 0");
        this.matchFieldNum = matchFieldNum;
    }

    public int getTableSize() {
        return tableSize;
    }

    public void setTableSize(int tableSize) {
        checkArgument(tableSize >= 0, "tableSize cannot be less than 0");
        if(tableSize >= 0) {
            this.tableSize = tableSize;
        }

    }

    public short getTableId() {
        return tableId;
    }

    public void setTableId(short tableId) {
        checkArgument(tableId >= 0, "tableId cannot be less than 0");
        if(tableId >= 0) {
            this.tableId = tableId;
        }
    }

    public short getFlags() {
        return flags;
    }

    public void setFlags(short flags) {
        this.flags = flags;
    }

    public int getKeyLength() {
        return keyLength;
    }

    public void setKeyLength(int keyLength) {
        checkArgument(keyLength >= 0, "keyLength cannot be less than 0");
        if(keyLength >= 0) {
            this.keyLength = keyLength;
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

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = checkNotNull(tableName);
    }

    public List<OFMatch20> getMatchFieldList() {
        return matchFieldList;
    }

    public void setMatchFieldList(List<OFMatch20> matchFieldList) {
        this.matchFieldList = checkNotNull(matchFieldList);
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
        if(data.readableBytes() >= MINIMUM_LENGTH) {
            cookie = data.readLong();
            cookieMask = data.readLong();
            command = OFTableModCmd.values()[data.readByte()];
            tableId = data.readUnsignedByte();
            tableType = OFTableType.values()[ data.readByte() ];
            matchFieldNum = data.readByte();
            tableSize = data.readInt();

            keyLength = data.readUnsignedShort();
            flowMetadataLen = data.readShort();
            slotId = data.readShort();
            // data.skipBytes(2);
            flags = data.readShort();
            defaultIblockCookie = data.readLong();
            
            tableName = ParseString.nameByteToString(data);
   
            OFMatch20 matchField;
            for (int i = 0; i < matchFieldNum; i++) {
                matchField = new OFMatch20();
                matchField.readFrom(data);
                matchFieldList.add(matchField);

            }        
        }else {
            log.error("ChannelBuffer readableBytes is wrong!");
        }

    }

    @Override
    public void writeTo(ChannelBuffer data) {
        data.writeLong(cookie);
        data.writeLong(cookieMask);
        if(command != null) {
            data.writeByte(command.ordinal());
        }
        
        data.writeByte(tableId);
        if(tableType != null ) {
            data.writeByte(tableType.getValue());
        }
        if(matchFieldList != null) {
            data.writeByte(matchFieldList.size());
        }
        
        data.writeInt(tableSize);

        data.writeShort(keyLength);
        data.writeShort(flowMetadataLen);
        data.writeShort(slotId);
        // data.writeZero(2);
        data.writeShort(flags);

        data.writeLong(defaultIblockCookie);
        if(tableName != null) {
            data.writeBytes(ParseString.nameStringToBytes(tableName));
        }

        OFMatch20 matchField;
          
        for (int i = 0; i < matchFieldList.size(); i++) {
            matchField = matchFieldList.get(i);
            matchField.writeTo(data);
        }
    }

    public String toBytesString() {
        StringBuffer ts = new StringBuffer();
        ts.append(HexString.toHex(this.cookie));
        ts.append(HexString.toHex(this.cookieMask));
        ts.append(HexString.toHex(this.command.ordinal()));
        ts.append(HexString.toHex(this.tableId));
        ts.append(HexString.toHex(this.tableType.ordinal()));
        ts.append(HexString.toHex(this.matchFieldNum));
        ts.append(HexString.toHex(this.tableSize));
        ts.append(HexString.toHex(this.keyLength));
        ts.append(HexString.toHex(this.flowMetadataLen));
        ts.append(HexString.toHex(this.slotId));
        // ts.append(HexString.byteZeroEnd(2));
        ts.append(HexString.toHex(this.flags));
        ts.append(HexString.toHex(this.defaultIblockCookie));
        ts.append(this.tableName);

        if (matchFieldList != null){
            OFMatch20 match;

            int i = 0;
            for (; i < matchFieldList.size(); i++) {
                match = matchFieldList.get(i);
                if (match != null) {
                    ts.append(match.toBytesString());	
                }
            }
       
        }
        
        return ts.toString();
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((command == null) ? 0 : command.hashCode());
        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
        result = prime * result + (int) (defaultIblockCookie ^ (defaultIblockCookie >>> 32));
        result = prime * result + keyLength;
        result = prime * result + flowMetadataLen;
        result = prime * result + ((matchFieldList == null) ? 0 : matchFieldList.hashCode());
        result = prime * result + matchFieldNum;
        result = prime * result + slotId;
        result = prime * result + tableId;
        result = prime * result + flags;
        result = prime * result + ((tableName == null) ? 0 : tableName.hashCode());
        result = prime * result + tableSize;
        result = prime * result + ((tableType == null) ? 0 : tableType.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        OFTableModBody other = (OFTableModBody) obj;

        if (cookie != other.cookie)
            return false;
        if (cookieMask != other.cookieMask)
            return false;
        if (defaultIblockCookie != other.defaultIblockCookie)
            return false;
        if (flowMetadataLen != other.flowMetadataLen)
            return false;
        if (keyLength != other.keyLength)
            return false;
        if (matchFieldNum != other.matchFieldNum)
            return false;
        if (matchFieldList == null) {
            if (other.matchFieldList != null)
                return false;
        } else if (!matchFieldList.equals(other.matchFieldList))
            return false;

        if (tableId != other.tableId)
            return false;
        if (tableName == null) {
            if (other.tableName != null)
                return false;
        } else if (!tableName.equals(other.tableName))
            return false;
        if (tableSize != other.tableSize)
            return false;
        if (tableType != other.tableType)
            return false;
        if (command != other.command)
            return false;
        if (slotId != other.slotId)
            return false;
        if (flags != other.flags) {
            return false;
        }

        return true;
    }

    @Override
    public String toString() {
        StringBuffer builder = new StringBuffer();
        builder.append("OFTableMod [cookie=");
        builder.append(this.cookie);
        builder.append(", cookieMask=");
        builder.append(this.cookieMask);
        builder.append(", command=");
        builder.append(this.command);
        builder.append(", tableId=");
        builder.append(this.tableId);
        builder.append(", tableType=");
        builder.append(this.tableType);
        builder.append(", matchFieldNum=");
        builder.append(this.matchFieldNum);
        builder.append(", tableSize=");
        builder.append(this.tableSize);
        builder.append(", keyLength=");
        builder.append(this.keyLength);
        builder.append(", flowMetadataLen=");
        builder.append(this.flowMetadataLen);
        builder.append(", slotId=");
        builder.append(this.slotId);
        builder.append(", flags=");
        builder.append(this.flags);
        builder.append(", defaultIblockCookie=");
        builder.append(this.defaultIblockCookie);
        builder.append(", tableName=");
        builder.append(this.tableName);
        builder.append(", matchFieldList=");
        builder.append(this.matchFieldList);
        builder.append("]");
        return builder.toString();
    }
}
