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
import org.onosproject.floodlightpof.util.HexString;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * re-calculate the checksum start from {@link #calcStartPosition} with length {@link #calcLength}
 * and write the result to {@link #checksumPosition} with length {@link #checksumLength}.
 *
 *
 */
public class OFInstructionCalculateCheckSum extends OFInstruction {
	public static final short LEN = OFInstruction.MINIMUM_LENGTH + 16;
    
	private static final Logger log = LoggerFactory.getLogger(OFInstructionCalculateCheckSum.class);
    protected byte  checksumPosType;    //0: packet; 1: metadata
    protected byte  calcPosType;        //0: packet; 1: metadata
    protected short checksumPosition;   //bit
    protected short checksumLength;     //bit
    protected short calcStartPosition;  //bit
    protected short calcLength;         //bit

	protected byte l3ProtocolType;		//0 means immediate num; 1 means field
	protected int l3ProtocolValue;				//0x00 for IP checksum; 0x04/0x06 for l4 checksum with an IPv4/v6 l3-layer
	protected OFMatch20 l3ProtocolField;

    public OFInstructionCalculateCheckSum() {
        super.setType(OFInstructionType.CALCULATE_CHECKSUM);
        super.setLength(LEN);
    }

	public OFInstructionCalculateCheckSum(int checksumPosType, int calcPosType,
										  int checksumPosition, int checksumLength,
										  int calcStartPosition, int calcLength) {
		this();
		this.setChecksumPosType((byte)checksumPosType);
		this.setCalcPosType((byte)calcPosType);
		this.setChecksumPosition((short)checksumPosition);
		this.setChecksumLength((short)checksumLength);
		this.setCalcStartPosition((short)calcStartPosition);
		this.setCalcLength((short)calcLength);
		this.setL3ProtocolType(OFGlobal.FROM_VALUE);
	}

	public OFInstructionCalculateCheckSum(int checksumPosType, int calcPosType,
											int checksumPosition, int checksumLength,
											int calcStartPosition, int calcLength,
											int l3ProtocolValue) {
		this();
		this.setChecksumPosType((byte)checksumPosType);
		this.setCalcPosType((byte)calcPosType);
		this.setChecksumPosition((short)checksumPosition);
		this.setChecksumLength((short)checksumLength);
		this.setCalcStartPosition((short)calcStartPosition);
		this.setCalcLength((short)calcLength);
		this.setL3ProtocolType(OFGlobal.FROM_VALUE);
		this.setL3ProtocolValue(l3ProtocolValue);
	}

	public OFInstructionCalculateCheckSum(int checksumPosType, int calcPosType,
											int checksumPosition, int checksumLength,
											int calcStartPosition, int calcLength,
											OFMatch20 l3ProtocolField) {
		this();
		this.setChecksumPosType((byte)checksumPosType);
		this.setCalcPosType((byte)calcPosType);
		this.setChecksumPosition((short)checksumPosition);
		this.setChecksumLength((short)checksumLength);
		this.setCalcStartPosition((short)calcStartPosition);
		this.setCalcLength((short)calcLength);
		this.setL3ProtocolType(OFGlobal.FROM_FIELD);
		this.setL3ProtocolField(l3ProtocolField);
	}

    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);

            checksumPosType = data.readByte();
            calcPosType = data.readByte();
            checksumPosition = data.readShort();
            checksumLength = data.readShort();
            calcStartPosition = data.readShort();

            calcLength = data.readShort();
            l3ProtocolType = data.readByte();
            data.skipBytes(5);
            if(l3ProtocolType == OFGlobal.FROM_VALUE){
            	l3ProtocolValue = data.readInt();
				data.skipBytes(4);
				l3ProtocolField = null;
			}else if(l3ProtocolType == OFGlobal.FROM_FIELD){
				l3ProtocolValue = 0;
				l3ProtocolField = new OFMatch20();
				l3ProtocolField.readFrom(data);
			}else {
				l3ProtocolValue = 0;
				l3ProtocolField = null;
				data.skipBytes(OFMatch20.MINIMUM_LENGTH);
			}
    	}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
    }

    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeByte(checksumPosType);
        data.writeByte(calcPosType);
        data.writeShort(checksumPosition);
        data.writeShort(checksumLength);
        data.writeShort(calcStartPosition);
		data.writeShort(calcLength);
		data.writeByte(l3ProtocolType);
		data.writeZero(5);

		if(l3ProtocolType == OFGlobal.FROM_VALUE){
			data.writeInt(l3ProtocolValue);
			data.writeZero(4);
		}else if(l3ProtocolType == OFGlobal.FROM_FIELD && l3ProtocolField != null){
			l3ProtocolField.writeTo(data);
		}else {
			data.writeZero(OFMatch20.MINIMUM_LENGTH);
		}

        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(checksumPosType));
    	ts.append(HexString.toHex(calcPosType));
    	ts.append(HexString.toHex(checksumPosition));
    	ts.append(HexString.toHex(checksumLength));
    	ts.append(HexString.toHex(calcStartPosition));
    	ts.append(HexString.toHex(calcLength));
    	ts.append(HexString.toHex((int)0));
    	ts.append(HexString.toHex((byte)0));
    	ts.append(HexString.toHex(l3ProtocolType));
    	if(l3ProtocolType == OFGlobal.FROM_VALUE){
    		ts.append(HexString.toHex(l3ProtocolValue));
    		ts.append(HexString.toHex((int)0));
		}else if(l3ProtocolType == OFGlobal.FROM_FIELD){
    		ts.append(l3ProtocolField.toBytesString());
		}else{
    		ts.append(HexString.toHex((long)0));
		}
		return ts.toString();

    }

    @Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("OFInstructionCalculateCheckSum [checksumPosType=");
		builder.append(checksumPosType);
		builder.append(", calcPosType=");
		builder.append(calcPosType);
		builder.append(", checksumPosition=");
		builder.append(checksumPosition);
		builder.append(", checksumLength=");
		builder.append(checksumLength);
		builder.append(", calcStartPosition=");
		builder.append(calcStartPosition);
		builder.append(", calcLength=");
		builder.append(calcLength);
		builder.append(", l3ProtocolType=");
		builder.append(l3ProtocolType);
		builder.append(", l3ProtocolValue=");
		builder.append(l3ProtocolValue);
		builder.append(", l3ProtocolField=");
		builder.append(l3ProtocolField);
		builder.append("]");
		return builder.toString();
	}

    public short getChecksumPosition() {
        return checksumPosition;
    }

    public void setChecksumPosition(short checksumPosition) {
    	checkArgument(checksumPosition >= 0, "checksumPosition cannot be less than 0");
		if(checksumPosition >= 0) {
			this.checksumPosition = checksumPosition;
		}
        
    }

    public short getChecksumLength() {
        return checksumLength;
    }

    public void setChecksumLength(short checksumLength) {
    	checkArgument(checksumLength > 0, "checksumLength cannot be less than 0");
		if(checksumLength > 0) {
			this.checksumLength = checksumLength;
		}
        
    }

    public short getCalcStartPosition() {
        return calcStartPosition;
    }

    public void setCalcStartPosition(short calcStartPosition) {
    	checkArgument(calcStartPosition >= 0, "calcStartPosition cannot be less than 0");
		if(calcStartPosition >= 0) {
			this.calcStartPosition = calcStartPosition;
		}
        
    }

    public short getCalcLength() {
        return calcLength;
    }

    public void setCalcLength(short calcLength) {
    	checkArgument(calcLength > 0, "calcLength cannot be less than 0");
		if(calcLength > 0) {
			this.calcLength = calcLength;
		}
        
    }

    public byte getChecksumPosType() {
        return checksumPosType;
    }

    public void setChecksumPosType(byte checksumPosType) {
    	checkArgument(checksumPosType >= 0, "checksumPosType cannot be less than 0");
		if(checksumPosType >= 0) {
			this.checksumPosType = checksumPosType;
		}
        
    }

    public byte getCalcPosType() {
        return calcPosType;
    }

    public void setCalcPosType(byte calcPosType) {
    	checkArgument(calcPosType >= 0, "calcPosType cannot be less than 0");
		if(calcPosType >= 0) {
			this.calcPosType = calcPosType;
		}
        
    }

	public void setL3ProtocolType(byte l3ProtocolType) {
		checkArgument(l3ProtocolType >= 0, "l3ProtocolType cannot be less than 0");
		if(l3ProtocolType >= 0) {
			this.l3ProtocolType = l3ProtocolType;
		}
	}

	public void setL3ProtocolValue(int l3ProtocolValue) {
		this.l3ProtocolValue = l3ProtocolValue;
	}

	public void setL3ProtocolField(OFMatch20 l3ProtocolField) {
		this.l3ProtocolField = l3ProtocolField;
	}

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + calcLength;
		result = prime * result + calcPosType;
		result = prime * result + calcStartPosition;
		result = prime * result + checksumLength;
		result = prime * result + checksumPosType;
		result = prime * result + checksumPosition;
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
		OFInstructionCalculateCheckSum other = (OFInstructionCalculateCheckSum) obj;
		if (calcLength != other.calcLength)
			return false;
		if (calcPosType != other.calcPosType)
			return false;
		if (calcStartPosition != other.calcStartPosition)
			return false;
		if (checksumLength != other.checksumLength)
			return false;
		if (checksumPosType != other.checksumPosType)
			return false;
		if (checksumPosition != other.checksumPosition)
			return false;
		return true;
	}


}
