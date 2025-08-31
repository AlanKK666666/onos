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

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Delete a field with field position and length.
 *
 *
 */
public class OFInstructionDeleteField extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionDeleteField.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
    protected short tagPosition;    //bit
    protected byte tagLengthValueType;

    protected int tagLengthValue;   //bit
    protected OFMatch20 tagLengthField;

    public OFInstructionDeleteField() {
        super.setType(OFInstructionType.DELETE_FIELD);
        super.setLength((short) MINIMUM_LENGTH);
    }
    
    public OFInstructionDeleteField(int tagPosition, int tagLengthValue) {
        this();
        this.setTagLengthValue((byte)tagLengthValue);
        this.setTagLengthValueType(OFGlobal.FROM_VALUE);
       
        this.setTagPosition((short)tagPosition);
    }
    
    public OFInstructionDeleteField(short tagPosition, OFMatch20 ofMatch20) {
        this();
        this.setTagLengthField(ofMatch20);
        this.setTagLengthValueType(OFGlobal.FROM_FIELD);
        this.setTagPosition((short)tagPosition);    
    }


    public void readFrom(ChannelBuffer data) {
        super.readFrom(data);

        this.tagPosition = data.readShort();
        this.tagLengthValueType = data.readByte();
        data.skipBytes(5);
        if(data.readableBytes() >= MINIMUM_LENGTH) {
        	if (tagLengthValueType == OFGlobal.FROM_VALUE) {
                tagLengthValue = data.readInt();
                data.skipBytes(4);
                tagLengthField = null;
            } else if (tagLengthValueType == OFGlobal.FROM_FIELD) {
                tagLengthField = new OFMatch20();
                tagLengthField.readFrom(data);
            } else {
                tagLengthValue = 0;
                tagLengthField = null;
                data.skipBytes(OFMatch20.MINIMUM_LENGTH);
            }
        }else {
    		log.error("ChannelBuffer readableBytes is wrong!");
    	}
        

    }

    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);

        data.writeShort(tagPosition);
        data.writeByte(tagLengthValueType);
        data.writeZero(5);

        if (tagLengthValueType == OFGlobal.FROM_VALUE) {
            data.writeInt(tagLengthValue);
            data.writeZero(4);
        } else if (tagLengthValueType == OFGlobal.FROM_FIELD && tagLengthField != null) {
            tagLengthField.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    public String toBytesString() {    	
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(tagPosition));
    	ts.append(HexString.toHex(tagLengthValueType));
    	ts.append(HexString.toHex((int)0));
    	ts.append(HexString.toHex((byte)0));
    	if (tagLengthValueType == OFGlobal.FROM_VALUE) {
            ts.append(HexString.toHex(tagLengthValue));
            ts.append(HexString.toHex((int)0));
        } else if (tagLengthValueType == OFGlobal.FROM_FIELD) {
        	 ts.append(tagLengthField.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }
		
		return ts.toString();
    }

    @Override
	public String toString() {	
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionDeleteField [tagPosition=");
		builder.append(tagPosition);
		builder.append(", tagLengthValueType=");
		builder.append(tagLengthValueType);
		
		builder.append(", tagLengthValue=");
		builder.append(tagLengthValue);
		
		builder.append(", tagLengthField=");
		builder.append(tagLengthField);
		builder.append("]");
		return builder.toString();
	}

    public short getTagPosition() {
        return tagPosition;
    }

    public void setTagPosition(short tagPosition) {
    	checkArgument(tagPosition >= 0, "tagPosition cannot be less than 0");
		if(tagPosition >= 0) {
			this.tagPosition = tagPosition;
		}
        
    }

    public byte getTagLengthValueType() {
        return tagLengthValueType;
    }

    public void setTagLengthValueType(byte tagLengthValueType) {
        this.tagLengthValueType = tagLengthValueType;
    }

    public int getTagLengthValue() {
        return tagLengthValue;
    }

    public void setTagLengthValue(int tagLengthValue) {
        this.tagLengthValue = tagLengthValue;
    }

    public OFMatch20 getTagLengthField() {
        return tagLengthField;
    }

    public void setTagLengthField(OFMatch20 tagLengthField) {
        this.tagLengthField = checkNotNull(tagLengthField);
    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
				
		result = prime * result + tagLengthValueType;		
	
		result = prime * result + tagLengthValue;
		
		result = prime * result + ((tagLengthField == null) ? 0 : tagLengthField.hashCode());	
		result = prime * result + tagPosition;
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
		OFInstructionDeleteField other = (OFInstructionDeleteField) obj;
		if (tagPosition != other.tagPosition)
			return false;
		if (tagLengthValueType != other.tagLengthValueType) {
			return false;
		}
		
		if (tagLengthValue != other.tagLengthValue) {
			return false;
		}				
		
		if (tagLengthField == null) {
			if (other.tagLengthField != null) {
				return false;
			}					
		} else if (!tagLengthField.equals(other.tagLengthField)) {
				return false;		
		}	
		
		return true;
	}

    @Override
    public OFInstructionDeleteField clone() throws CloneNotSupportedException {
        OFInstructionDeleteField action = (OFInstructionDeleteField) super.clone();
        if (null != tagLengthField) {
            action.setTagLengthField(tagLengthField.clone());
        }
        return action;
    }
}
