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

import java.util.ArrayList;
import java.util.List;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.table.OFTableMod.OFTableModCmd;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.ParseString;

import java.lang.RuntimeException;


/**
 * OFFlowTable describes the openflow table information <br>.
 * <P>
 * OFFlowTable<br>
 * {<br>
 *      int8    command;<br>
 *      int8    tableId;<br>
 *      int8    tableType;<br>
 *      int8    matchFieldNum;<br>
 *      int32   tableSize;<br>
 *      <br>
 *      int16   keyLength;<br>
 *      int8    reserve[6];<br>
 *      <br>
 *      int8    tableName[{@link org.onosproject.floodlightpof.protocol.OFGlobal#OFP_NAME_MAX_LENGTH}];<br>
 *      <br>
 *      List<{@link OFMatch20}> matchFieldList; <br>
 *  } //sizeof() = 16 + {@link org.onosproject.floodlightpof.protocol.OFGlobal#OFP_NAME_MAX_LENGTH}<br>
 *
 */

public class OFFlowTable implements Cloneable {

    protected long cookie;
    protected long cookieMask;
    protected OFTableModCmd command;  // 1B
    protected byte tableId;
    protected OFTableType tableType;  // 1B
    protected byte matchFieldNum;
    protected int tableSize;

    protected short keyLength;
    protected short slotId;

    protected String tableName;       // 64B
    protected List<OFMatch20> matchFieldList=new ArrayList<OFMatch20>();  // 8 * 8 = 64B

    public OFFlowTable(String tableName, byte tableId) {
        super();
        this.tableName = tableName;
        this.tableId = tableId;
    }

    public OFFlowTable() {
        super();
    }

    public void readFrom(ChannelBuffer data) {
    	cookie = data.readLong();
    	cookieMask = data.readLong();
        command = OFTableModCmd.values()[data.readByte()];
        tableId = data.readByte();
        tableType = OFTableType.values()[ data.readByte() ];
        matchFieldNum = data.readByte();
        tableSize = data.readInt();

        keyLength = data.readShort();
        slotId = data.readShort();
        data.readBytes(4);

        tableName = ParseString.nameByteToString(data);

        
        OFMatch20 matchField;
        for (int i = 0; i < matchFieldNum; i++) {
        	
                matchField = new OFMatch20();
                matchField.readFrom(data);
                matchFieldList.add(matchField);        		
        	
        }        
    }

    public void writeTo(ChannelBuffer data) {
    	data.writeLong(cookie);
    	data.writeLong(cookieMask);
    	if(command != null) {
    		data.writeByte(command.ordinal());
    	}
        
        data.writeByte(tableId);
        if(tableType != null) {
        	data.writeByte(tableType.getValue());
        }
        
        data.writeByte(matchFieldNum);
        data.writeInt(tableSize);

        data.writeShort(keyLength);
        data.writeShort(slotId);
        data.writeZero(4);
        if(tableName != null) {
        	data.writeBytes(ParseString.nameStringToBytes(tableName));
        }
               
        OFMatch20 matchField;
        if (matchFieldNum > matchFieldList.size()) {
            throw new RuntimeException("matchFieldNum " + matchFieldNum
                    + " > matchFieldList.size()" + matchFieldList.size());
        }
        int i = 0;
        for (; i < matchFieldNum; i++) {
            matchField = matchFieldList.get(i);
            matchField.writeTo(data);
        }


    }

    public String toBytesString() {
        String string = HexString.toHex(cookie);
        string += HexString.toHex(cookieMask);
        string += HexString.toHex((byte) command.ordinal());
        string += HexString.toHex(tableId);
        string += HexString.toHex((byte) tableType.ordinal());
        string += HexString.toHex(matchFieldNum);
        
        string += HexString.toHex(tableSize);

        string += HexString.toHex(keyLength);
        string += HexString.toHex(slotId);
        string += HexString.byteZeroEnd(4);
        
        string += HexString.nameToHex(tableName);
        
        if (matchFieldList != null){
        	OFMatch20 match;

            int i = 0;
            for (; i < matchFieldList.size(); i++) {
                match = matchFieldList.get(i);
                if (match != null) {
                    string += match.toBytesString();
                }
            }
       
        }
        

        return string;
    }

    @Override
	public String toString() {
    	StringBuffer ts = new StringBuffer();
    	ts.append("cookie=");
    	ts.append(cookie);
    	ts.append(";cookieMask=");
    	ts.append(cookieMask);
    	ts.append(";command=");
    	ts.append(command);
    	ts.append(";tableId=");
    	ts.append(tableId);
    	ts.append(";tableType=");
    	ts.append(tableType);
    	ts.append(";matchFieldNum=");
    	ts.append(matchFieldNum);
    	ts.append(";tableSize=");
    	ts.append(tableSize);
    	ts.append(";keyLength=");
    	ts.append(keyLength);
    	ts.append(";slotId=");
    	ts.append(slotId);
    	ts.append(";tableName=");
    	ts.append(tableName);
    	ts.append(";matchFieldList=");
    	ts.append(matchFieldList);
    	
    	if (this.matchFieldList != null) {
    		ts.append(";matchFieldList(=");
        	ts.append(matchFieldList.size());
        	ts.append(")=");
            for (OFMatch20 match : matchFieldList) {
            	ts.append(match.toString());
            	ts.append(",");
            }
        } else {
            ts.append(";matchFieldList=null");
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
		result = prime * result + keyLength;
		result = prime * result + ((matchFieldList == null) ? 0 : matchFieldList.hashCode());
		result = prime * result + matchFieldNum;
		result = prime * result + slotId;
		result = prime * result + tableId;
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
		OFFlowTable other = (OFFlowTable) obj;
		
		if (cookie != other.cookie)
			return false;
		if (cookieMask != other.cookieMask)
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
		
		return true;
	}

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public byte getTableId() {
        return tableId;
    }

    public void setTableId(byte tableId) {
        this.tableId = tableId;
    }

    public OFTableType getTableType() {
        return tableType;
    }

    public void setTableType(OFTableType type) {
        this.tableType = type;
    }

    public short getKeyLength() {
        return keyLength;
    }

    public void setKeyLength(short keyLength) {
        this.keyLength = keyLength;
    }

    public int getTableSize() {
        return tableSize;
    }

    public void setTableSize(int tableSize) {
        this.tableSize = tableSize;
    }

    public byte getMatchFieldNum() {
        return matchFieldNum;
    }

    public void setMatchFieldNum(byte matchFieldNum) {
        this.matchFieldNum = matchFieldNum;
    }

    public List<OFMatch20> getMatchFieldList() {
        return matchFieldList;
    }

    public void setMatchFieldList(List<OFMatch20> matchFieldList) {
        this.matchFieldList = matchFieldList;
    }

    public OFTableModCmd getCommand() {
        return command;
    }

    public void setCommand(OFTableModCmd command) {
        this.command = command;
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
	
	

	public short getSlotId() {
		return slotId;
	}

	public void setSlotId(short slotId) {
		this.slotId = slotId;
	}

	@Override
    public OFFlowTable clone() throws CloneNotSupportedException {
        OFFlowTable neoFlowTable = (OFFlowTable) super.clone();

        if (null != matchFieldList
                && 0 != matchFieldList.size()
                && 0 != matchFieldNum) {
            List<OFMatch20> neoMatchList = new ArrayList<OFMatch20>();
            for (OFMatch20 matchField: this.matchFieldList) {
                neoMatchList.add((OFMatch20) matchField.clone());
            }
            neoFlowTable.setMatchFieldList(neoMatchList);
        }

        return neoFlowTable;
    }


}
