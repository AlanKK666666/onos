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
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.util.HexString;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * Set field value from metadata. <br>
 * Write Src: metadata value start from {@link #metadataOffset}, length = {@link #fieldSetting}.length <br>
 * Write Des: field start from {@link #fieldSetting}.offset, length = {@link #fieldSetting}.length <br>
 *
 */
public class OFInstructionSetFieldFromMetadata extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionSetFieldFromMetadata.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
    protected OFMatch20 fieldSetting;
    protected short    metadataOffset;     //bit
    protected MetadataType metadataType;
    
    public OFInstructionSetFieldFromMetadata() {
        super.setType(OFInstructionType.SET_FIELD_FROM_METADATA);
        super.setLength((short) MINIMUM_LENGTH);
     
    }
    
    public OFInstructionSetFieldFromMetadata(OFMatch20 fieldSetting, int metadataOffset, MetadataType metadataType) {
        this();
        this.setFieldSetting(fieldSetting);
        this.setMetadataOffset((short)metadataOffset);
        this.setMetadataType(metadataType);
    }
   

    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            
            this.metadataOffset = data.readShort();
            this.metadataType = MetadataType.values()[ data.readByte() ];
            
            data.skipBytes(5);
            fieldSetting = new OFMatch20();
            fieldSetting.readFrom(data);
    	}
        
    }

    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeShort(metadataOffset);
        if(metadataType != null) {
        	data.writeByte(metadataType.ordinal());
        }else {
        	data.writeByte(0);
        }
        
        data.writeZero(5);
        fieldSetting.writeTo(data);
        
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(metadataOffset));
    	ts.append(HexString.toHex((byte)metadataType.ordinal()));
    	ts.append(HexString.toHex((int)0));
    	ts.append(HexString.toHex((byte)0));
    	ts.append(fieldSetting.toBytesString());
		
		return ts.toString();
    }

    @Override
	public String toString() {
    	StringBuffer builder = new StringBuffer();   	
		builder.append("OFInstructionSetFieldFromMetadata [fieldSetting=");
		builder.append(fieldSetting);
		builder.append(", metadataOffset=");
		builder.append(metadataOffset);
		builder.append(", metadataType=");
		builder.append(metadataType);
		builder.append("]");
		return builder.toString();
	}

    public MetadataType getMetadataType() {
		return metadataType;
	}

	public void setMetadataType(MetadataType metadataType) {
		this.metadataType = checkNotNull(metadataType);
	}

	public OFMatch20 getFieldSetting() {
        return fieldSetting;
    }

    public void setFieldSetting(OFMatch20 fieldSetting) {
        this.fieldSetting = checkNotNull(fieldSetting);
    }

    public short getMetadataOffset() {
        return metadataOffset;
    }

    public void setMetadataOffset(short metadataOffset) {
    	checkArgument(metadataOffset >= 0, "metadataOffset cannot be less than 0");
		if(metadataOffset >= 0) {
			this.metadataOffset = metadataOffset;
		}
		
        
    }


	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((fieldSetting == null) ? 0 : fieldSetting.hashCode());
		result = prime * result + metadataOffset;
		result = prime * result + ((metadataType == null) ? 0 : metadataType.hashCode());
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
		OFInstructionSetFieldFromMetadata other = (OFInstructionSetFieldFromMetadata) obj;
		if (fieldSetting == null) {
			if (other.fieldSetting != null)
				return false;
		} else if (!fieldSetting.equals(other.fieldSetting))
			return false;
		if (metadataOffset != other.metadataOffset)
			return false;
		if (metadataType != other.metadataType)
			return false;
		return true;
	}

    @Override
    public OFInstructionSetFieldFromMetadata clone() throws CloneNotSupportedException {
        OFInstructionSetFieldFromMetadata action = (OFInstructionSetFieldFromMetadata) super.clone();
        if (null != fieldSetting) {
            action.setFieldSetting(fieldSetting.clone());
        }
        return action;
    }


}
