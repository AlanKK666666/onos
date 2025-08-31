/**
*    Copyright (c) 2008 The Board of Trustees of The Leland Stanford Junior
*    University
*
*    Licensed under the Apache License, Version 2.0 (the "License"); you may
*    not use this file except in compliance with the License. You may obtain
*    a copy of the License at
*
*         http://www.apache.org/licenses/LICENSE-2.0
*
*    Unless required by applicable law or agreed to in writing, software
*    distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
*    WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
*    License for the specific language governing permissions and limitations
*    under the License.
**/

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
 * Modified by Song Jian (jack.songjian@huawei.com), Huawei Technologies Co., Ltd.
 * Modified based on POF white paper.
 *      portID using int instead short
 *      add metadata offset and length in case adding the metadata in front of the packet
 *      add packet offset in case cut some fields what are not needed
 *      delete maxlength
 */

public class OFInstructionOutput extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionOutput.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
    protected byte pordIdValueType;     // 0: immediate value; 1: packet/metadata field
    protected OutPutType outPutType;
   

	protected short metadataOffset;     //bit
    protected short metadataLength;     //bit
    protected short packetOffset;       //byte

    protected int portId;               // type: 0
    protected OFMatch20 portIdField;    // type: 1

  
    
    public OFInstructionOutput() {
        super.setType(OFInstructionType.OUTPUT);
        super.setLength((short) MINIMUM_LENGTH);
    }
    
    public OFInstructionOutput(OutPutType outPutType,int metadateOffset,int metadataLength, int packetOffset, int portId) {
        this();
        this.setPordIdValueType(OFGlobal.FROM_VALUE);
        this.setOutPutType(outPutType);
        this.setMetadataOffset((short)metadateOffset);
        this.setMetadataLength((short)metadataLength);
        this.setPacketOffset((short)packetOffset);
        this.setPortId(portId);
    }
    
    public OFInstructionOutput(OutPutType outPutType, int metadateOffset,int metadataLength, int packetOffset, OFMatch20 portIdField) {
        this();
        this.setPordIdValueType(OFGlobal.FROM_FIELD);
        this.setOutPutType(outPutType);
        this.setMetadataOffset((short)metadateOffset);
        this.setMetadataLength((short)metadataLength);
        this.setPacketOffset((short)packetOffset);
        this.setPortIdField(portIdField);
    }
    
    public OFInstructionOutput(OutPutType outPutType,  int packetOffset, OFMatch20 portIdField) {
        this();
        this.setPordIdValueType(OFGlobal.FROM_FIELD);
        this.setOutPutType(outPutType);
        this.setMetadataOffset((short)0);
        this.setMetadataLength((short)0);
        this.setPacketOffset((short)packetOffset);
        this.setPortIdField(portIdField);
    }
    
    public OFInstructionOutput(OutPutType outPutType, int packetOffset, int portId) {
        this();
        this.setPordIdValueType(OFGlobal.FROM_VALUE);
        this.setOutPutType(outPutType);
        this.setMetadataOffset((short)0);
        this.setMetadataLength((short)0);
        this.setPacketOffset((short)packetOffset);
        this.setPortId(portId);
    }
    
    public OFInstructionOutput(OutPutType outPutType, OFMatch20 portIdField) {
        this();
        this.setPordIdValueType(OFGlobal.FROM_FIELD);
        this.setOutPutType(outPutType);
        this.setMetadataOffset((short)0);
        this.setMetadataLength((short)0);
        this.setPacketOffset((short)0);
        this.setPortIdField(portIdField);
        this.setPacketOffset((short)0);
    }
    
    public OFInstructionOutput(OutPutType outPutType, int portId) {
        this();
        this.setPordIdValueType(OFGlobal.FROM_VALUE);
        this.setOutPutType(outPutType);
        this.setMetadataOffset((short)0);
        this.setMetadataLength((short)0);
        this.setPacketOffset((short)0);
        this.setPortId(portId);
        this.setPacketOffset((short)0);
    }
    

    
    
    

	/**
     * Get the output port.
     * @return portId
     */
    public int getPortId() {
        return this.portId;
    }

	public OutPutType getOutPutType() {
		return outPutType;
	}


	public void setOutPutType(OutPutType outPutType) {
		this.outPutType = checkNotNull(outPutType);
	}


	/**
     * Set the output port.
     * @param portid
     */
    public OFInstructionOutput setPortId(int portid) {
        this.portId = portid;
        return this;
    }

    public String getPortIdDis0xHex() {
        return "0x" + Integer.toHexString(this.portId);
    }


    public OFMatch20 getPortIdField() {
        return portIdField;
    }

    public void setPortIdField(OFMatch20 portIdField) {
        this.portIdField = checkNotNull(portIdField);
    }

    public byte getPordIdValueType() {
        return pordIdValueType;
    }

    public void setPordIdValueType(byte pordIdValueType) {
    	checkArgument(pordIdValueType == OFGlobal.FROM_VALUE || (pordIdValueType == OFGlobal.FROM_FIELD), "pordIdValueType should be 0 or 1");
		if(pordIdValueType == OFGlobal.FROM_VALUE || (pordIdValueType == OFGlobal.FROM_FIELD)) {
			this.pordIdValueType = pordIdValueType;
		}
        
    }

    public short getMetadataOffset() {
        return metadataOffset;
    }

    public void setMetadataOffset(short metadataOffset) {
    	checkArgument(metadataOffset >= -1, "metadataOffset cannot be less than -1");
		if(metadataOffset >= -1) {
			this.metadataOffset = metadataOffset;
		}

    }

    public short getMetadataLength() {
        return metadataLength;
    }

    public void setMetadataLength(short metadataLength) {
    	checkArgument(metadataLength >= 0, "metadataLength cannot be less than 0");
		if(metadataLength >= 0) {
			this.metadataLength = metadataLength;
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
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);

            this.pordIdValueType = data.readByte();
            this.outPutType = OutPutType.values()[data.readByte()];
            this.metadataOffset = data.readShort();
            this.metadataLength = data.readShort();
            this.packetOffset = data.readShort();

            if (pordIdValueType == OFGlobal.FROM_VALUE) {
                portId = data.readInt();
                data.skipBytes(4);
                portIdField = null;
            } else if (pordIdValueType == OFGlobal.FROM_FIELD) {
                portId = 0;
                portIdField = new OFMatch20();
                portIdField.readFrom(data);
            } else {
                portId = 0;
                portIdField = null;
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

        data.writeByte(pordIdValueType);
        if(outPutType != null) {
        	data.writeByte(outPutType.ordinal());
        }else {
        	data.writeByte(0);
        }
        
        data.writeShort(metadataOffset);
        data.writeShort(metadataLength);
        data.writeShort(packetOffset);

        if (pordIdValueType == OFGlobal.FROM_VALUE) {
            data.writeInt(portId);
            data.writeZero(4);
        } else if (pordIdValueType == OFGlobal.FROM_FIELD && portIdField != null) {
            portIdField.writeTo(data);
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
    	ts.append(HexString.toHex(pordIdValueType));
    	ts.append(HexString.toHex((byte)outPutType.ordinal()));
    	ts.append(HexString.toHex(metadataOffset));
    	ts.append(HexString.toHex(metadataLength));
    	ts.append(HexString.toHex(packetOffset));
    	if (pordIdValueType == OFGlobal.FROM_VALUE)  {
    		ts.append(HexString.toHex(portId));
    		ts.append(HexString.toHex((int)0));
    	}else if(pordIdValueType == OFGlobal.FROM_FIELD){
    		ts.append(portIdField.toBytesString());
    	}else {
    		ts.append(HexString.toHex((long)0));
    	}		
		return ts.toString();
    }

    @Override
	public String toString() {
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionOutput [pordIdValueType=");
		builder.append(pordIdValueType);
		builder.append(", outPutType=");
		builder.append(outPutType);
		builder.append(", metadataOffset=");
		builder.append(metadataOffset);
		builder.append(", metadataLength=");
		builder.append(metadataLength);
		builder.append(", packetOffset=");
		builder.append(packetOffset);
		builder.append(", portId=");
		builder.append(portId);
		builder.append(", portIdField=");
		builder.append(portIdField);
		builder.append("]");
		return builder.toString();
	}

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + metadataLength;
		result = prime * result + metadataOffset;
		result = prime * result + ((outPutType == null) ? 0 : outPutType.hashCode());
		result = prime * result + packetOffset;
		result = prime * result + pordIdValueType;
		result = prime * result + portId;
		result = prime * result + ((portIdField == null) ? 0 : portIdField.hashCode());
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
		OFInstructionOutput other = (OFInstructionOutput) obj;
		if (metadataLength != other.metadataLength)
			return false;
		if (metadataOffset != other.metadataOffset)
			return false;
		if (outPutType != other.outPutType)
			return false;
		if (packetOffset != other.packetOffset)
			return false;
		if (pordIdValueType != other.pordIdValueType)
			return false;
		if (portId != other.portId)
			return false;
		if (portIdField == null) {
			if (other.portIdField != null)
				return false;
		} else if (!portIdField.equals(other.portIdField))
			return false;
		return true;
	}

	@Override
    public OFInstructionOutput clone() throws CloneNotSupportedException {
        OFInstructionOutput action = (OFInstructionOutput) super.clone();
        if (null != portIdField) {
            action.setPortIdField(portIdField.clone());
        }
        return action;
    }
}
