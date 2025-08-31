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

package org.onosproject.floodlightpof.protocol;

import java.util.Arrays;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.U16;
import org.onosproject.floodlightpof.util.U32;
import org.onosproject.floodlightpof.util.U8;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * Modified by Song Jian (jack.songjian@huawei.com), Huawei Technologies Co., Ltd.
 *      Add INVALID_TTL in OFPacketInReason
 *      Add class member:
 *          tableId, cookie, deviceId
 *      Delete class member:
 *          inPort
 *
 *      Modify the set/get/readFrom/writeTo methods based on updated class members.
 */

/**
 * Represents an ofp_packet_in.
 *
 */
public class OFPacketIn extends OFMessage {
	public static final int MINIMUM_LENGTH = OFMessage.MINIMUM_LENGTH + 26;
	
	private static final Logger log = LoggerFactory.getLogger(OFPacketIn.class);
    public enum OFPacketInReason {
        OFPR_NO_MATCH,
        OFPR_ACTION,
        OFPR_INVALID_TTL
    }

    protected int bufferId;
    protected short totalLength;
    protected OFPacketInReason reason;  // 1B
    protected short tableId;

    protected long cookie;

    protected int deviceId;
    protected short slotPortId;
    protected short inPortId;
    protected short metadataLen;

    protected byte[] metadata;
    protected byte[] packetData;
    

    public OFPacketIn() {
        super();
        this.type = OFType.PACKET_IN;
     
    }

    /**
     * Get buffer_id.
     * @return bufferId
     */
    public int getBufferId() {
        return this.bufferId;
    }

    /**
     * Set buffer_id.
     * @param buffErId
     */
    public OFPacketIn setBufferId(int buffErId) {
    	
			this.bufferId = buffErId; 
        return this;
    }

    /**
     * Returns the packet data.
     * @return packetData
     */
    public byte[] getPacketData() {
        return this.packetData;
    }

    /**
     * Sets the packet data, and updates the length of this message.
     * @param pacKetData
     */
    public OFPacketIn setPacketData(byte[] pacKetData) {
        this.packetData = checkNotNull(pacKetData);
        return this;
    }

    /**
     * Get reason.
     * @return reason
     */
    public OFPacketInReason getReason() {
        return this.reason;
    }

    /**
     * Set reason.
     * @param reaSon
     */
    public OFPacketIn setReason(OFPacketInReason reaSon) {
        this.reason = checkNotNull(reaSon);
        return this;
    }

    /**
     * Get total_len.
     * @return totalLength
     */
    public short getTotalLength() {
        return this.totalLength;
    }

    /**
     * Set total_len.
     * @param totalLenGth
     */
    public OFPacketIn setTotalLength(short totalLenGth) {
    	checkArgument(totalLength >= 0, "totalLength cannot be less than 0");
		if(totalLength >= 0) {
			this.totalLength = totalLenGth;
		}
        
        return this;
    }



    public short getTableId() {
		return tableId;
	}

	public void setTableId(short tableId) {
		checkArgument(tableId >= 0, "tableId cannot be less than 0");
		if(tableId >= 0) {
			this.tableId = tableId;
		}
		
	}

	public short getInPortId() {
		return inPortId;
	}

	public void setInPortId(short inPortId) {
		this.inPortId = inPortId;
	}

	public long getCookie() {
        return cookie;
    }

    public void setCookie(long cookie) {
			this.cookie = cookie;
    }

    public int getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(int deviceId) {
    	checkArgument(deviceId >= 0, "deviceId cannot be less than 0");
		if(deviceId >= 0) {
			this.deviceId = deviceId;
		}
        
    }

    public int getSlotPortId() {
        return slotPortId;
    }

    public void setSlotPortId(short slotPortId) {
		this.slotPortId = slotPortId;
    }

    public short getSlotId() {
        return slotPortId;
    }

    public void setSlotId(short slotId) {
    	checkArgument(slotId >= -1, "slotId cannot be less than -1");
		if(slotId >= -1) {
			 this.slotPortId = slotId;
		}
       
    }
    public short getPortId() {
        return inPortId;
    }

    public void setPortId(short inPortId) {
    	checkArgument(inPortId >= 0, "inPortId cannot be less than 0");
		if(inPortId >= 0) {
			this.inPortId = inPortId;
		}
        
    }

   

	public short getMetadataLen() {
		return metadataLen;
	}

	public void setMetadataLen(short metadataLen) {
		this.metadataLen = metadataLen;
	}

	public byte[] getMetadata() {
		return metadata;
	}

	public void setMetadata(byte[] metadata) {
		this.metadata = metadata;
	}

	@Override
    public void readFrom(ChannelBuffer data) {
    	int start=data.readerIndex();
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            this.bufferId = data.readInt();
            this.totalLength = data.readShort();
            this.reason = OFPacketInReason.values()[U8.f(data.readByte())];  // byte
            this.tableId = data.readUnsignedByte();

            this.cookie = data.readLong();

            this.deviceId = data.readInt();
            this.slotPortId = data.readShort();
            this.inPortId = data.readShort();
            
            this.metadataLen = data.readShort();
            
	        if(this.metadataLen>=0) {
	        	this.metadata = new byte[this.metadataLen];
		        data.readBytes(this.metadata);
	        }
	        
            int thisLen=data.readerIndex()-start;
    		int len = this.getLength()-thisLen;
    		
    		if(len>=0) {
    			this.packetData = new byte[len];
    	        data.readBytes(this.packetData);
    		}else {
    			log.error("PacketData's length is wrong");
    		}
    		
    		
    	}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);

        data.writeInt(bufferId);
        if (null != packetData) {
        	data.writeShort(totalLength);
        }else {
        	data.writeShort(0);
        } 
        if(reason != null) {
        	data.writeByte(reason.ordinal());
        }else {
        	data.writeByte(0);
        }
        
        data.writeByte(tableId);

        data.writeLong(cookie);

        data.writeInt(deviceId);
        data.writeShort(slotPortId);
        data.writeShort(inPortId);
        data.writeShort(metadataLen);
        
        if(metadata != null) {
        	data.writeBytes(this.metadata);
        }
        
        if (packetData != null) {
        	 data.writeBytes(this.packetData);
        } 
        
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }


    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(bufferId));
    	ts.append(HexString.toHex(totalLength));
    	ts.append(HexString.toHex(reason.ordinal()));
    	ts.append(HexString.toHex(tableId));
    	ts.append(HexString.toHex(cookie));
    	ts.append(HexString.toHex(deviceId));
    	ts.append(HexString.toHex(slotPortId));
    	ts.append(HexString.toHex(inPortId));
    	ts.append(HexString.toHex(metadataLen));
    	ts.append(HexString.toHex(metadata));
    	ts.append(HexString.toHex(packetData));

		return ts.toString();
    }

    @Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("OFPacketIn [bufferId=");
		builder.append(bufferId);
		builder.append(", totalLength=");
		builder.append(totalLength);
		builder.append(", reason=");
		builder.append(reason);
		builder.append(", tableId=");
		builder.append(tableId);
		builder.append(", cookie=");
		builder.append(cookie);
		builder.append(", deviceId=");
		builder.append(deviceId);
		builder.append(", slotPortId=");
		builder.append(slotPortId);
		builder.append(", inPortId=");
		builder.append(inPortId);
		builder.append(", metadataLen=");
		builder.append(metadataLen);
		builder.append(", metadata=");
		builder.append(Arrays.toString(metadata));
		builder.append(", packetData=");
		builder.append(Arrays.toString(packetData));
		builder.append("]");
		return builder.toString();
	}

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		
		result = prime * result + (int) (cookie ^ (cookie >>> 32));
		result = prime * result + deviceId;
		result = prime * result + inPortId;
		result = prime * result + Arrays.hashCode(metadata);
		result = prime * result + metadataLen;
		result = prime * result + Arrays.hashCode(packetData);
		result = prime * result + ((reason == null) ? 0 : reason.hashCode());
		result = prime * result + slotPortId;
		result = prime * result + tableId;
		result = prime * result + totalLength;
		result = prime * result + bufferId;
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
		OFPacketIn other = (OFPacketIn) obj;		
		if (cookie != other.cookie)
			return false;
		if (deviceId != other.deviceId)
			return false;
		if (inPortId != other.inPortId)
			return false;
		if (!Arrays.equals(metadata, other.metadata))
			return false;
		if (metadataLen != other.metadataLen)
			return false;
		if (!Arrays.equals(packetData, other.packetData))
			return false;
		if (reason != other.reason)
			return false;
		if (slotPortId != other.slotPortId)
			return false;
		if (tableId != other.tableId)
			return false;
		if (totalLength != other.totalLength)
			return false;
		if (bufferId != other.bufferId)
			return false;
		return true;
	}

}
