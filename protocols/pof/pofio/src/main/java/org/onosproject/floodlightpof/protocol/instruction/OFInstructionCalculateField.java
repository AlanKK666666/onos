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

public class OFInstructionCalculateField  extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionCalculateField.class);
	public static final short LEN = OFInstruction.MINIMUM_LENGTH + 24;
    public enum OFCalcType {
        OFPCT_ADD,              // +
        OFPCT_SUBTRACT,         // -
        OFPCT_LEFT_SHIFT,       // <<
        OFPCT_RIGHT_SHIFT,      // >>
        OFPCT_BITWISE_ADD,      // &
        OFPCT_BITWISE_OR,       // |
        OFPCT_BITWISE_XOR,      // ^
        OFPCT_BITWISE_NOR,
    }
    
    protected OFCalcType calcType;
    protected byte srcValueType;                //0: use srcField_Value; 1: use srcField;

    protected OFMatch20 desField;

    protected int srcValue;
    protected OFMatch20 srcField;

    public OFInstructionCalculateField() {
        super.setType(OFInstructionType.CALCULATE_FIELD);
        super.setLength(LEN);
    }
    
    public OFInstructionCalculateField(OFCalcType type, OFMatch20 destField,int srcValue) {
        	this();
        	this.setCalcType(type);
        	this.setSrcValueType(OFGlobal.FROM_VALUE);
        	this.setDesField(destField);
        	this.setSrcValue(srcValue);
    }
    
    public OFInstructionCalculateField(OFCalcType type, OFMatch20 destField,OFMatch20 srcField) {
        	this();
        	this.setCalcType(type);
        	this.setSrcValueType(OFGlobal.FROM_FIELD);
        	this.setDesField(destField);
        	this.setSrcField(srcField);
    }
    
    
  
    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);

            short ct = data.readShort();
            if (ct >= 0 && ct < OFCalcType.values().length) {
                calcType = OFCalcType.values()[ct];
            } else {
                calcType = null;
            }

            srcValueType = data.readByte();
            data.skipBytes(5);

            desField = new OFMatch20();
            desField.readFrom(data);

            if (srcValueType == OFGlobal.FROM_VALUE) {
                srcValue = data.readInt();
                data.skipBytes(4);
                srcField = null;
            } else if (srcValueType == OFGlobal.FROM_FIELD) {
                srcValue = 0;
                srcField = new OFMatch20();
                srcField.readFrom(data);
            }else {
            	srcValue = 0;
                srcField = null;
                data.skipBytes(OFMatch20.MINIMUM_LENGTH);
            }
    	}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);

        if (calcType != null) {
            data.writeShort((short) calcType.ordinal());
        } else {
            data.writeShort(0);
        }

        data.writeByte(srcValueType);
        data.writeZero(5);

        if (desField != null) {
            desField.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }

        if (srcValueType == OFGlobal.FROM_VALUE) {
            data.writeInt(srcValue);
            data.writeZero(4);
        } else if (srcValueType == OFGlobal.FROM_FIELD && srcField != null) {
            srcField.writeTo(data);
        }else {
        	 data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    @Override
    public String toBytesString() {
		String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
        short ct = (calcType == null) ? (short) -1 : (short) calcType.ordinal();
        ts.append(HexString.toHex(ct));
        ts.append(HexString.toHex(srcValueType));
        ts.append(HexString.toHex((int)0));
        ts.append(HexString.toHex((byte)0));
        if (desField != null) {
        	ts.append(desField.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }

        if (srcValueType == OFGlobal.FROM_VALUE) {
        	ts.append(HexString.toHex(srcValue));
        	ts.append(HexString.toHex((int)0));     
        } else if (srcValueType == OFGlobal.FROM_FIELD && srcField != null) {
            ts.append(srcField.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }
        return ts.toString();
    }

    @Override
	public String toString() {	
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionCalculateField [calcType=");
		builder.append(calcType);
		builder.append(", srcValueType=");
		builder.append(srcValueType);
		builder.append(", desField=");
		builder.append(desField);
		builder.append(", srcValue=");
		builder.append(srcValue);
		builder.append(", srcField=");
		builder.append(srcField);
		builder.append("]");
		return builder.toString();
	}


    public OFCalcType getCalcType() {
        return calcType;
    }

    public void setCalcType(OFCalcType calcType) {
        this.calcType = checkNotNull(calcType);
    }

	public OFMatch20 getDesField() {
        return desField;
    }

    public void setDesField(OFMatch20 desfield) {
        this.desField = checkNotNull(desfield);
    }

    public int getSrcValue() {
        return srcValue;
    }

    public void setSrcValue(int srcvalue) {
        this.srcValue = srcvalue;
    }

    public byte getSrcValueType() {
		return srcValueType;
	}

	public void setSrcValueType(byte srcValueType) {
		checkArgument(srcValueType == OFGlobal.FROM_VALUE || (srcValueType == OFGlobal.FROM_FIELD), "srcValueType should be 1 or 0");
		if(srcValueType == OFGlobal.FROM_VALUE || (srcValueType == OFGlobal.FROM_FIELD)) {
			this.srcValueType = srcValueType;
		}
		
	}

	public OFMatch20 getSrcField() {
        return srcField;
    }

    public void setSrcField(OFMatch20 srcfield) {
        this.srcField = checkNotNull(srcfield);
    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((calcType == null) ? 0 : calcType.hashCode());
		result = prime * result + ((desField == null) ? 0 : desField.hashCode());
		result = prime * result + ((srcField == null) ? 0 : srcField.hashCode());
		result = prime * result + srcValue;
		result = prime * result + srcValueType;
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
		OFInstructionCalculateField other = (OFInstructionCalculateField) obj;
		if (calcType != other.calcType)
			return false;
		if (desField == null) {
			if (other.desField != null)
				return false;
		} else if (!desField.equals(other.desField))
			return false;
		if (srcValueType != other.srcValueType)
			return false;
		if (srcField == null) {
			if (other.srcField != null)
				return false;
		} else if (!srcField.equals(other.srcField))
			return false;
		if (srcValue != other.srcValue)
			return false;
		
		return true;
	}

    @Override
    public OFInstructionCalculateField clone() throws CloneNotSupportedException {
        OFInstructionCalculateField ins = (OFInstructionCalculateField) super.clone();

        if (desField != null) {
            ins.setDesField(desField.clone());
        }

        if (srcField != null) {
            ins.setSrcField(srcField.clone());
        }

        return ins;
    }
}
