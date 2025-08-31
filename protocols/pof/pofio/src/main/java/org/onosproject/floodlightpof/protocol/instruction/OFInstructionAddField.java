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

import java.util.Arrays;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.protocol.String2Bytes;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Add a field at the start {@link #fieldPosition} and length {@link #fieldLength},  with value {@link #fieldValue}.
 *
 *
 */
public class OFInstructionAddField extends OFInstruction {
	public static final short LEN = OFInstruction.MINIMUM_LENGTH + 24;
	private static final Logger log = LoggerFactory.getLogger(OFInstructionAddField.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 24;
    protected short fieldId;
    protected short fieldPosition;  //bit
    protected int fieldLength;      //bit
    protected byte valueType;
    protected byte[] value;
    protected OFMatch20 field;

    public OFInstructionAddField() {
        super.setType(OFInstructionType.ADD_FIELD);
        super.setLength(LEN);
    }
    
    
    
    public short getFieldId() {
		return fieldId;
	}



	public void setFieldId(short fieldId) {
		checkArgument(fieldId >= 0, "fieldId cannot be less than 0");
		if(fieldId >= 0) {
			this.fieldId = fieldId;
		}
		
	}



	public short getFieldPosition() {
		return fieldPosition;
	}



	public void setFieldPosition(short fieldPosition) {
		checkArgument(fieldPosition>=0, "fieldPosition cannot be less than 0");
		if(fieldPosition >= 0) {
			this.fieldPosition = fieldPosition;
		}
		
	}



	public int getFieldLength() {
		return fieldLength;
	}



	public void setFieldLength(int fieldLength) {
		checkArgument(fieldLength>0, "fieldLength cannot be less than 1");
		if(fieldLength >= 0) {
			this.fieldLength = fieldLength;
		}
		
	}



	



	public byte getValueType() {
		return valueType;
	}



	public void setValueType(byte valueType) {
		checkArgument(valueType >= 0, "valueType cannot be less than 0");
		if(valueType >= 0) {
			this.valueType = valueType;
		}
		
	}


	public byte[] getValue() {
		return value;
	}



	public void setValue(byte[] value) {
		this.value = checkNotNull(value);
		this.setLength((short)(OFInstruction.MINIMUM_LENGTH + 16 + this.value.length));
	}



	public OFMatch20 getField() {
		return field;
	}



	public void setField(OFMatch20 field) {
		this.field = checkNotNull(field);
	}



	public Logger getLog() {
		return log;
	}



	public OFInstructionAddField(int fieldPosition, int fieldLength, String fieldValue) {
    	this();
    	this.setFieldId((short)MetadataType.PACKET.ordinal());
    	this.setFieldPosition((short)fieldPosition);
    	this.setFieldLength(fieldLength);
    	this.setValueType(OFGlobal.FROM_VALUE);

        if (fieldValue == null || fieldValue.equals("") || fieldValue.length()%2>0) {
            log.error("fieldValue == null or fieldValue length is odd");
        }else {
            this.value = String2Bytes.hexStringToBytes(fieldValue);
            this.setLength((short)(OFInstruction.MINIMUM_LENGTH + 16 + this.value.length));
        }
                           
    	
    }
   
    public OFInstructionAddField(int fieldPosition, OFMatch20 field) {
    	this();
    	this.setFieldId((short)field.getFieldId());
    	this.setFieldPosition((short)fieldPosition);
    	if(field != null) {
    		this.setFieldLength(field.getLength());
    		this.setField(field);
    	}    	
    	this.setValueType(OFGlobal.FROM_FIELD);
    }

    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		int start=data.readerIndex();
            super.readFrom(data);

            this.fieldId = data.readShort();
            this.fieldPosition = data.readShort();
            this.fieldLength = data.readInt();
            this.valueType = data.readByte();
            data.skipBytes(7);
            if(this.valueType == OFGlobal.FROM_VALUE) {
            	int thisLen=data.readerIndex()-start;
        		int tlvlen = this.getLength()-thisLen;
            	if(tlvlen >= 0) {
                	value = new byte[tlvlen];
                    data.readBytes(value);
            	}else {
            		log.error("Value's length is wrong");
            	}
            	
            }else if(this.valueType == OFGlobal.FROM_FIELD) {
            	field = new OFMatch20();
            	field.readFrom(data);
            }
    	}else {
    		log.error("ChannelBuffer readableBytes is wrong!");
    	}
    }

    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeShort(fieldId);
        data.writeShort(fieldPosition);
        data.writeInt(fieldLength);
        data.writeByte(valueType);
        data.writeZero(7);
        if(valueType == OFGlobal.FROM_VALUE  && (value!=null)) {       	
        	data.writeBytes(value);  
        }else if(valueType == OFGlobal.FROM_FIELD) {
        	field.writeTo(data);
        }
  
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);

    }

    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(fieldId));
    	ts.append(HexString.toHex(fieldPosition));
    	ts.append(HexString.toHex(fieldLength));
    	ts.append(HexString.toHex(valueType));
    	ts.append(HexString.toHex((int)0));
    	ts.append(HexString.toHex((short)0));
    	ts.append(HexString.toHex((byte)0));
    	if (valueType == OFGlobal.FROM_VALUE) {
    		ts.append(HexString.toHex(value));
        } else if (valueType == OFGlobal.FROM_FIELD){
        	ts.append(field.toBytesString());  
        }
		
		return ts.toString();		
    }



    @Override
	public String toString() {
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionAddField [fieldId=");
		builder.append(fieldId);
		builder.append(", fieldPosition=");
		builder.append(fieldPosition);
		builder.append(", fieldLength=");
		builder.append(fieldLength);
		builder.append(", valueType=");
		builder.append(valueType);
		builder.append(", value=");
		builder.append(Arrays.toString(value));
		builder.append(", field=");
		builder.append(field);
		builder.append("]");
		return builder.toString();
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((field == null) ? 0 : field.hashCode());
		result = prime * result + fieldId;
		result = prime * result + fieldLength;
		result = prime * result + fieldPosition;
		result = prime * result + Arrays.hashCode(value);
		result = prime * result + valueType;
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
		OFInstructionAddField other = (OFInstructionAddField) obj;
		
		if (fieldId != other.fieldId)
			return false;
		if (fieldLength != other.fieldLength)
			return false;
		if (fieldPosition != other.fieldPosition)
			return false;
		if (valueType != other.valueType)
			return false;
		if (!Arrays.equals(value, other.value))
			return false;
		if (field == null) {
			if (other.field != null)
				return false;
		} else if (!field.equals(other.field))
			return false;
		return true;
	}


}
