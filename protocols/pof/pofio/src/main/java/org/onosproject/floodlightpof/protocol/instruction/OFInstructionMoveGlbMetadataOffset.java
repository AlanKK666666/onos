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

public class OFInstructionMoveGlbMetadataOffset extends OFInstruction {

	private static final Logger log = LoggerFactory.getLogger(OFInstructionMoveGlbMetadataOffset.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
    protected byte direction;      //0: forward; 1: backward
    protected byte valueType;

    protected int moveValue;
    protected OFMatch20 moveField;

    public OFInstructionMoveGlbMetadataOffset() {
        super.setType(OFInstructionType.MOVE_GLB_METADATA_OFFSET);
        super.setLength((short) MINIMUM_LENGTH);
    }

    public OFInstructionMoveGlbMetadataOffset(int direction, int moveValue) {
        this();
        this.setDirection((byte)direction);
        this.setValueType( OFGlobal.FROM_VALUE);
        this.setMoveValue(moveValue);
    }

    public OFInstructionMoveGlbMetadataOffset(int direction, OFMatch20 moveField) {
        this();
        this.setDirection((byte)direction);
        this.setValueType( OFGlobal.FROM_FIELD);
        this.setMoveField(moveField);
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);

            direction = data.readByte();
            valueType = data.readByte();
            data.skipBytes(6);

            if (valueType == OFGlobal.FROM_VALUE) {
                moveValue = data.readInt();
                data.skipBytes(4);
                moveField = null;
            } else if (valueType == OFGlobal.FROM_FIELD) {
                moveValue = 0;
                moveField = new OFMatch20();
                moveField.readFrom(data);
            } else {
                moveValue = 0;
                moveField = null;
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

        data.writeByte(direction);
        data.writeByte(valueType);
        data.writeZero(6);

        if (valueType == OFGlobal.FROM_VALUE) {
            data.writeInt(moveValue);
            data.writeZero(4);
        } else if (valueType == OFGlobal.FROM_FIELD && moveField != null) {
            moveField.writeTo(data);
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
    	ts.append(HexString.toHex(direction));
    	ts.append(HexString.toHex(valueType));
    	ts.append(HexString.toHex((int)0));
    	ts.append(HexString.toHex((short)0));
    	if (valueType == 0) {
    		ts.append(HexString.toHex(moveValue));
    		ts.append(HexString.toHex((int)0));
        } else if (valueType == 1){
        	ts.append(moveField.toBytesString());  
        }	
		return ts.toString();	
    }

    @Override
	public String toString() {		
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionMovePacketOffset [direction=");
		builder.append(direction);
		builder.append(", valueType=");
		builder.append(valueType);
		builder.append(", moveValue=");
		builder.append(moveValue);
		builder.append(", moveField=");
		builder.append(moveField);
		builder.append("]");
		return builder.toString();
	}

    public byte getDirection() {
        return direction;
    }

    public void setDirection(byte direction) {
        this.direction = direction;
    }

    public byte getValueType() {
        return valueType;
    }

    public void setValueType(byte valueType) {
        this.valueType = valueType;
    }

    public int getMoveValue() {
        return moveValue;
    }

    public void setMoveValue(int moveValue) {
        this.moveValue = moveValue;
    }

    public OFMatch20 getMoveField() {
        return moveField;
    }

    public void setMoveField(OFMatch20 moveField) {
        this.moveField = moveField;
    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + direction;
		result = prime * result + ((moveField == null) ? 0 : moveField.hashCode());
		result = prime * result + moveValue;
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
		OFInstructionMoveGlbMetadataOffset other = (OFInstructionMoveGlbMetadataOffset) obj;
		if (direction != other.direction)
			return false;
		if (valueType != other.valueType)
			return false;
		
			if (moveValue != other.moveValue)
				return false;
		
			if (moveField == null) {
				if (other.moveField != null)
					return false;
			} else if (!moveField.equals(other.moveField))
				return false;

		return true;
	}

    @Override
    public OFInstructionMoveGlbMetadataOffset clone() throws CloneNotSupportedException {
        OFInstructionMoveGlbMetadataOffset ins = (OFInstructionMoveGlbMetadataOffset) super.clone();

        if (moveField != null) {
            ins.setMoveField(moveField.clone());
        }

        return ins;
    }

}
