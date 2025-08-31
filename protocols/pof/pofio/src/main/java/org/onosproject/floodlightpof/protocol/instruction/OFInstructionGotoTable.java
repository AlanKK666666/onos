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

package org.onosproject.floodlightpof.protocol.instruction;

import java.util.ArrayList;
import java.util.List;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Goto next table. <br>
 * If next table is Linear Table (or say Direct Table), use {@link OFInstructionGotoDirectTable}  instead.
 *
 */
public class OFInstructionGotoTable extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionGotoTable.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
	protected byte valueType;
    protected byte matchFieldNum;
    protected short packetOffset; 
    protected short value;
    protected OFMatch20 field;
    protected List<OFMatch20> matchList;

    public OFInstructionGotoTable() {
        super.setType(OFInstructionType.GOTO_TABLE);
        super.setLength((short) MINIMUM_LENGTH);
    }
   
    
    public OFInstructionGotoTable(int tableId) {
    	this();
    	this.setValueType(OFGlobal.FROM_VALUE);
    	this.setValue((short)tableId);
    	this.setPacketOffset((short)0);
//    	this.setMatchList(new ArrayList<OFMatch20>());
//    	this.setMatchFieldNum((byte)(this.matchList.size()));
    }
    
    public OFInstructionGotoTable(OFMatch20 field) {
    	this();
    	this.setValueType(OFGlobal.FROM_FIELD);
    	this.setValue((short)0);
    	this.setPacketOffset((short)0);
    	this.setField(field);
//    	this.setMatchList(new ArrayList<OFMatch20>());
//    	this.setMatchFieldNum((byte)(this.matchList.size()));  	
    }

	public OFInstructionGotoTable(int tableId, int packetOffset) {
		this();
		this.setValueType(OFGlobal.FROM_VALUE);
		this.setValue((short)tableId);
		this.setPacketOffset((short)packetOffset);
//    	this.setMatchList(new ArrayList<OFMatch20>());
//    	this.setMatchFieldNum((byte)(this.matchList.size()));
	}

	public OFInstructionGotoTable(OFMatch20 field, int packetOffset) {
		this();
		this.setValueType(OFGlobal.FROM_FIELD);
		this.setValue((short)0);
		this.setPacketOffset((short)packetOffset);
		this.setField(field);
//    	this.setMatchList(new ArrayList<OFMatch20>());
//    	this.setMatchFieldNum((byte)(this.matchList.size()));
	}

	


	@Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            this.valueType = data.readByte();
            this.matchFieldNum = data.readByte();
            this.packetOffset = data.readShort();
            data.skipBytes(4);

            if(this.valueType == OFGlobal.FROM_VALUE) {
            	this.value = data.readShort();
            	data.skipBytes(6);
            }else if(this.valueType == OFGlobal.FROM_FIELD) {
            	field = new OFMatch20();
            	field.readFrom(data);
            }else {
            	data.skipBytes(8);
            }
            if (matchList == null) {
                matchList = new ArrayList<OFMatch20>();
            } else {
                matchList.clear();
            }
            if(matchList!=null) {
            	OFMatch20 match;
            	for(int i=0;i<matchFieldNum;i++) {      		
                	match = new OFMatch20();
                    match.readFrom(data);
                    matchList.add(match);
            	}
            	
            }
    	}else {
    		log.error("ChannelBuffer readableBytes is wrong!");
    	}
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeByte(valueType);
        data.writeByte(matchFieldNum);
        data.writeShort(packetOffset);
        data.writeZero(4);
        if(valueType == OFGlobal.FROM_VALUE) {
        	data.writeShort(value);
        	data.writeZero(6);
        }else if(valueType == OFGlobal.FROM_FIELD) {
        	field.writeTo(data);
        }else {
        	data.writeZero(8);
        }
        if(matchList != null) {
        	OFMatch20 match;
        	for (int i = 0; i < matchFieldNum; i++) {
                match = matchList.get(i);
                match.writeTo(data);
            }
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
        
    }
    @Override
    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(valueType));
    	ts.append(HexString.toHex(matchFieldNum));
    	ts.append(HexString.toHex(packetOffset));
    	ts.append(HexString.toHex((int)0));
    	if(valueType == OFGlobal.FROM_VALUE) {
    		ts.append(HexString.toHex(value));
    		ts.append(HexString.toHex((int)0));
    		ts.append(HexString.toHex((short)0));
    	}else if(valueType == OFGlobal.FROM_FIELD) {
    		 ts.append(field.toBytesString());
    	}else {
    		ts.append(HexString.toHex((long)0));
    	}
    	
		
    	if(this.matchList != null) {
        	OFMatch20 match20;
	        for (int i = 0; i < matchFieldNum; i++) {
		        match20 = matchList.get(i);	     
		        ts.append(match20.toBytesString());
		    } 
        }    
		
		return ts.toString();
    }

    @Override
	public String toString() {
        StringBuffer builder = new StringBuffer();    	
		builder.append("OFInstructionGotoTable [valueType=");
		builder.append(valueType);
		builder.append(", matchFieldNum=");
		builder.append(matchFieldNum);
		builder.append(", packetOffset=");
		builder.append(packetOffset);
		builder.append(", value=");
		builder.append(value);
		builder.append(", field=");
		builder.append(field);
		builder.append(", matchList=");
		builder.append(matchList);
		builder.append("]");
		return builder.toString();
	}

    
    public short getPacketOffset() {
        return packetOffset;
    }

    public void setPacketOffset(short packetOffset) {
    	checkArgument(packetOffset >= 0, "packetOffset cannot be less than 0");
		if(packetOffset >= 0) {
			this.packetOffset = packetOffset;
		}
        
    }
    
	public byte getValueType() {
		return valueType;
	}


	public void setValueType(byte valueType) {
		checkArgument(valueType == OFGlobal.FROM_VALUE || (valueType == OFGlobal.FROM_FIELD), "valueType should be 0 or 1");
		if(valueType == OFGlobal.FROM_VALUE || (valueType == OFGlobal.FROM_FIELD)) {
			this.valueType = valueType;
		}
	}


	public short getValue() {
		return value;
	}


	public void setValue(short value) {
		this.value = value;
	}


	public OFMatch20 getField() {
		return field;
	}


	public void setField(OFMatch20 field) {
		this.field = checkNotNull(field);
	}


	public byte getMatchFieldNum() {
        return matchFieldNum;
    }

    public void setMatchFieldNum(byte matchFieldNum) {
        this.matchFieldNum = matchFieldNum;
    }

    public List<OFMatch20> getMatchList() {
        return matchList;
    }

    public void setMatchList(List<OFMatch20> matchList) {
        this.matchList = matchList;
    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + valueType;
		
		result = prime * result + value;
		
		result = prime * result + ((field == null) ? 0 : field.hashCode());
		
		
		result = prime * result + matchFieldNum;
		result = prime * result + ((matchList == null) ? 0 : matchList.hashCode());
		result = prime * result + packetOffset;
		
		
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
		OFInstructionGotoTable other = (OFInstructionGotoTable) obj;
		if (valueType != other.valueType)
			return false;
		
			if (value != other.value)
				return false;
		
			if (field == null) {
				if (other.field != null)
					return false;
			} else if (!field.equals(other.field))
				return false;
	
		if (packetOffset != other.packetOffset)
			return false;
		if (matchFieldNum != other.matchFieldNum)
			return false;
		if (matchList == null) {
			if (other.matchList != null)
				return false;
		} else if (!matchList.equals(other.matchList))
			return false;
		
		
		
		return true;
	}

    @Override
    public OFInstructionGotoTable clone() throws CloneNotSupportedException {
        OFInstructionGotoTable ins = (OFInstructionGotoTable) super.clone();
        if (null != matchList
                && 0 != matchList.size()
                && 0 != matchFieldNum) {
            ins.matchList = new ArrayList<OFMatch20>();
            for (OFMatch20 matchField : this.matchList) {
                ins.matchList.add(matchField.clone());
            }
        }

        return ins;
    }

}
