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
 * Goto next <B>direct</B> table.<br>
 * If next table is not direct table, use {@link OFInstructionGotoTable} instead.
 */
public class OFInstructionGotoDirectTable extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionGotoDirectTable.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
    protected byte nextTableId;
    protected byte indexType;   //0: value; 1: field
    protected short packetOffset;       //byte
    protected GotoType gotoType; // 1 Byte

    protected int indexValue;
    protected OFMatch20 indexField;

    public enum GotoType {
        GOTOP,
        GOTOM,
        MAX_GOTO;

        private GotoType() {}
    }


    public OFInstructionGotoDirectTable() {
        super.setType(OFInstructionType.GOTO_DIRECT_TABLE);
        super.setLength((short) MINIMUM_LENGTH);
    }
    
    public OFInstructionGotoDirectTable(int nextTableId,int packetOffset, int indexValue) {
        	this();
        	this.setNextTableId((byte)nextTableId);
        	this.setIndexType(OFGlobal.FROM_VALUE);
        	this.setIndexValue(indexValue);
        	this.setPacketOffset((short)packetOffset);
    }

    public OFInstructionGotoDirectTable(int nextTableId,int packetOffset, int indexValue, GotoType gotoType) {
        this(nextTableId, packetOffset, indexValue);
        this.setGotoType(gotoType);
    }

    public OFInstructionGotoDirectTable(int nextTableId, int packetOffset, OFMatch20 indexFiled) {
        	this();
        	this.setNextTableId((byte)nextTableId);
        	this.setIndexType(OFGlobal.FROM_FIELD);
        	this.setPacketOffset((short)packetOffset);
        	this.setIndexField(indexFiled);
    }

    public OFInstructionGotoDirectTable(int nextTableId, int packetOffset, OFMatch20 indexFiled, GotoType gotoType) {
        this(nextTableId, packetOffset, indexFiled);
        this.setGotoType(gotoType);
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);

            nextTableId = data.readByte();
            indexType = data.readByte();
            packetOffset = data.readShort();
            gotoType = GotoType.values()[data.readByte()];
            data.skipBytes(3);

            if (indexType == OFGlobal.FROM_VALUE) {
                indexValue = data.readInt();
                data.skipBytes(4);
                indexField = null;
            } else if (indexType == OFGlobal.FROM_FIELD) {
                indexField = new OFMatch20();
                indexField.readFrom(data);
                this.indexValue = 0;
            } else {
                indexValue = 0;
                indexField = null;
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

        data.writeByte(nextTableId);
        data.writeByte(indexType);
        data.writeShort(packetOffset);
        if (gotoType != null) {
            data.writeByte(gotoType.ordinal());
        } else {
            data.writeByte(0);
        }
        data.writeZero(3);

        if (indexType == OFGlobal.FROM_VALUE) {
            data.writeInt(indexValue);
            data.writeZero(4);
        } else if (indexType == OFGlobal.FROM_FIELD && indexField != null) {
            indexField.writeTo(data);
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
        ts.append(HexString.toHex(nextTableId));
        ts.append(HexString.toHex(indexType));
        ts.append(HexString.toHex(packetOffset));
        if (gotoType == null) {
            ts.append(HexString.toHex((byte)GotoType.GOTOP.ordinal()));
        } else {
            ts.append(HexString.toHex((byte)gotoType.ordinal()));
        }
        ts.append(HexString.toHex((short)0));
        ts.append(HexString.toHex((byte)0));
        if (indexType == OFGlobal.FROM_VALUE) {
            ts.append(HexString.toHex(indexValue));
            ts.append(HexString.toHex((int)0));
        } else if (indexType == OFGlobal.FROM_FIELD) {
        	 ts.append(indexField.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }
		
		return ts.toString();
    }

    @Override
    public String toString() {
        StringBuffer builder = new StringBuffer();
        builder.append("OFInstructionGotoDirectTable [nextTableId=");
        builder.append(nextTableId);
        builder.append(", indexType=");
        builder.append(indexType);
        builder.append(", packetOffset=");
        builder.append(packetOffset);
        builder.append(", gotoType=");
        builder.append(gotoType);
        builder.append(", indexValue=");
        builder.append(indexValue);
        builder.append(", indexField=");
        builder.append(indexField);
        builder.append("]");
        return builder.toString();
    }


	public int getIndexValue() {
        return indexValue;
    }

    public void setIndexValue(int indexValue) {
        this.indexValue = indexValue;
    }

    public OFMatch20 getIndexField() {
        return indexField;
    }

    public void setIndexField(OFMatch20 indexField) {
        this.indexField = checkNotNull(indexField);
    }

    public byte getNextTableId() {
        return nextTableId;
    }

    public void setNextTableId(byte nextTableId) {
    	checkArgument(nextTableId > 0, "nextTableId cannot be less than 1");
		if(nextTableId > 0) {
			this.nextTableId = nextTableId;
		}
        
    }

    public short getPacketOffset() {
        return packetOffset;
    }

    public void setIndexType(byte indexType) {
		this.indexType = indexType;
	}

	public void setPacketOffset(short packetOffset) {
        this.packetOffset = packetOffset;
    }

    public GotoType getGotoType() {
        return gotoType;
    }

    public void setGotoType(GotoType gotoType) {
        this.gotoType = gotoType;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = super.hashCode();
        result = prime * result + ((indexField == null) ? 0 : indexField.hashCode());
        result = prime * result + indexType;
        result = prime * result + indexValue;
        result = prime * result + nextTableId;
        result = prime * result + packetOffset;
        result = prime * result + ((gotoType == null) ? 0 : gotoType.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!super.equals(obj)) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        OFInstructionGotoDirectTable other = (OFInstructionGotoDirectTable) obj;
        if (indexField == null) {
            if (other.indexField != null)
                return false;
        } else if (!indexField.equals(other.indexField)) {
            return false;
        }
        if (packetOffset != other.packetOffset) {
            return false;
        }
        if (indexType != other.indexType) {
            return false;
        }
        if (indexValue != other.indexValue) {
            return false;
        }
        if (nextTableId != other.nextTableId) {
            return false;
        }
        if (gotoType != other.gotoType) {
            return false;
        }

        return true;
    }

    @Override
    public OFInstructionGotoDirectTable clone() throws CloneNotSupportedException {
        OFInstructionGotoDirectTable ins = (OFInstructionGotoDirectTable) super.clone();

        if (indexField != null) {
            ins.setIndexField(indexField.clone());
        }

        return ins;
    }
}
