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
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionType;
import org.onosproject.floodlightpof.util.HexString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

public class OFInstructionSetGlbMetadataOffset extends OFInstruction {

	private static final Logger log = LoggerFactory.getLogger(OFInstructionSetGlbMetadataOffset.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
    protected byte offsetType;

    protected int offsetValue;
    protected OFMatch20 offsetField;

    public OFInstructionSetGlbMetadataOffset() {
        super.setType(OFInstructionType.SET_GLB_METADATA_OFFSET);
        super.setLength((short) MINIMUM_LENGTH);
    }

    public OFInstructionSetGlbMetadataOffset(int offsetValue) {
        this();
        this.setOffsetType(OFGlobal.FROM_VALUE);
        this.setOffsetValue(offsetValue);
    }

    public OFInstructionSetGlbMetadataOffset(OFMatch20 offsetField) {
        this();
        this.setOffsetType(OFGlobal.FROM_FIELD);
        this.setOffsetField(offsetField);
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);

            offsetType = data.readByte();
            data.skipBytes(7);

            if (offsetType == OFGlobal.FROM_VALUE) {
            	offsetValue = data.readInt();
                data.skipBytes(4);
                offsetField = null;
            } else if (offsetType == OFGlobal.FROM_FIELD) {
            	offsetValue = 0;
                offsetField = new OFMatch20();
                offsetField.readFrom(data);
            } else {
            	offsetValue = 0;
                offsetField = null;
                data.skipBytes(OFMatch20.MINIMUM_LENGTH);
            }
    	}
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        
        data.writeByte(offsetType);
        data.writeZero(7);

        if (offsetType == OFGlobal.FROM_VALUE) {
            data.writeInt(offsetValue);
            data.writeZero(4);
        } else if (offsetType == OFGlobal.FROM_FIELD && offsetField != null) {
        	offsetField.writeTo(data);
        } else {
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
    	ts.append(HexString.toHex(offsetType));
    	ts.append(HexString.toHex((int)0));
    	ts.append(HexString.toHex((short)0));
    	ts.append(HexString.toHex((byte)0));
    	if(offsetType == OFGlobal.FROM_VALUE) {
    		ts.append(HexString.toHex(offsetValue));
    		ts.append(HexString.toHex((int)0));
    	}else if(offsetType == OFGlobal.FROM_FIELD && offsetField != null) {
    		ts.append(offsetField.toBytesString());
    	}else {
    		ts.append(HexString.toHex((long)0));
    	}
    	
		return ts.toString();
    }

    @Override
	public String toString() {
        StringBuffer builder = new StringBuffer();    	
		builder.append("OFInstructionSetPacketOffset [offsetType=");
		builder.append(offsetType);
		builder.append(", offsetValue=");
		builder.append(offsetValue);
		builder.append(", offsetField=");
		builder.append(offsetField);
		builder.append("]");
		return builder.toString();
	}

   

    public byte getOffsetType() {
		return offsetType;
	}

	public void setOffsetType(byte offsetType) {
		checkArgument(offsetType == OFGlobal.FROM_VALUE || (offsetType == OFGlobal.FROM_FIELD), "offsetType should be 0 or 1");
		if(offsetType == OFGlobal.FROM_VALUE || (offsetType == OFGlobal.FROM_FIELD)) {
			this.offsetType = offsetType;
		}

	}

	public int getOffsetValue() {
		return offsetValue;
	}

	public void setOffsetValue(int offsetValue) {
		this.offsetValue = offsetValue;
	}

	public OFMatch20 getOffsetField() {
		return offsetField;
	}

	public void setOffsetField(OFMatch20 offsetField) {
		this.offsetField = checkNotNull(offsetField);
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((offsetField == null) ? 0 : offsetField.hashCode());
		result = prime * result + offsetType;
		result = prime * result + offsetValue;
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
		OFInstructionSetGlbMetadataOffset other = (OFInstructionSetGlbMetadataOffset) obj;
		if (offsetType != other.offsetType)
			return false;
		if (offsetField == null) {
			if (other.offsetField != null)
				return false;
		} else if (!offsetField.equals(other.offsetField))
			return false;
		
		if (offsetValue != other.offsetValue)
			return false;
		return true;
	}

    @Override
    public OFInstructionSetGlbMetadataOffset clone() throws CloneNotSupportedException {
        OFInstructionSetGlbMetadataOffset ins = (OFInstructionSetGlbMetadataOffset) super.clone();

        if (offsetField != null) {
        	ins.setOffsetField(offsetField.clone());
        }

        return ins;
    }

}
