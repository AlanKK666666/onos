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
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.protocol.String2Bytes;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * Write metadata at {@link #metadataOffset} with
 * the value from packet at {@link #packetOffset} with
 */
public class OFInstructionWriteMetadataFromPacket extends OFInstruction {
    public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH+8;
    
	private static final Logger log = LoggerFactory.getLogger(OFInstructionWriteMetadataFromPacket.class);
   
    protected short metadataOffset;     //bit
    protected short packetOffset;       //bit
    //protected short type;        //bit
    protected short metaLength;
    protected  MetadataType metaType;

    public OFInstructionWriteMetadataFromPacket() {
        super.setType(OFInstructionType.WRITE_METADATA_FROM_PACKET);
        super.setLength((short) MINIMUM_LENGTH);
    }
    
    public OFInstructionWriteMetadataFromPacket(MetadataType metadataType, int metadataOffset, int packetOffset, int length) {
        this();
        this.setMetadataOffset((short)metadataOffset);
        this.setMetaLength((short)length);
        this.setPacketOffset((short)packetOffset);
        this.setMetaType(metadataType);
        
    }
    
    public OFInstructionWriteMetadataFromPacket(OFInstructionWriteMetadataFromPacket writeMetadataFromPacket) {
        this();
        this.setMetadataOffset(writeMetadataFromPacket.getMetadataOffset());
        this.setPacketOffset(writeMetadataFromPacket.getPacketOffset());
        this.setMetaLength(writeMetadataFromPacket.getMetaLength());
        this.setMetaType(writeMetadataFromPacket.getMetaType());
       
    }
    

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		 super.readFrom(data);
    	        
    	        metadataOffset = data.readShort();
    	        packetOffset = data.readShort();
    	        metaLength = data.readShort();
    	        metaType = MetadataType.values()[ data.readByte() ];
    	        data.skipBytes(1);
    	}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
       
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        
        data.writeShort(metadataOffset);
        data.writeShort(packetOffset);
        data.writeShort(metaLength);
        if(metaType != null) {
        	data.writeByte(metaType.ordinal());
        }else {
        	data.writeByte(0);
        }
        
        data.writeZero(1);
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    @Override
    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(metadataOffset));
    	ts.append(HexString.toHex(packetOffset));
    	ts.append(HexString.toHex(metaLength));
    	ts.append(HexString.toHex((byte)metaType.ordinal()));
    	ts.append(HexString.toHex((byte)0));
    	
		return ts.toString();
		
    }

    @Override
	public String toString() {	
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionWriteMetadataFromPacket [metadataOffset=");
		builder.append(metadataOffset);
		builder.append(", packetOffset=");
		builder.append(packetOffset);
		builder.append(", metalength=");
		builder.append(metaLength);
		builder.append(", metaType=");
		builder.append(metaType);
		builder.append("]");
		return builder.toString();
	}


	public short getMetaLength() {
		return metaLength;
	}

	public void setMetaLength(short metaLength) {
		checkArgument(metaLength > 0, "metaLength cannot be less than 1");
		if(metaLength > 0) {
			this.metaLength = metaLength;
		}
		
	}

	public MetadataType getMetaType() {
		return metaType;
	}

	public void setMetaType(MetadataType metaType) {
		this.metaType = checkNotNull(metaType);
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

    public short getPacketOffset() {
        return packetOffset;
    }

    public void setPacketOffset(short packetOffset) {
    	checkArgument(packetOffset >= 0, "packetOffset cannot be less than 0");
		if(packetOffset >= 0) {
			this.packetOffset = packetOffset;
		}
        
    }

 
    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + metaLength;
		result = prime * result + ((metaType == null) ? 0 : metaType.hashCode());
		result = prime * result + metadataOffset;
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
		OFInstructionWriteMetadataFromPacket other = (OFInstructionWriteMetadataFromPacket) obj;
		if (metaType != other.metaType)
			return false;
		if (metaLength != other.metaLength)
			return false;		
		if (metadataOffset != other.metadataOffset)
			return false;
		if (packetOffset != other.packetOffset)
			return false;
		return true;
	}
}
