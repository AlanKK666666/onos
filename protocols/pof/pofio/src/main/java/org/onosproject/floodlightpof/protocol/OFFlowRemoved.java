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


import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.table.OFTableMod.OFTableModCmd;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.U16;
import org.onosproject.net.flow.FlowRule.FlowRemoveReason;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Represents an ofp_flow_removed message.
 *
 */
public class OFFlowRemoved extends OFMessage {
	public static final int MINIMUM_LENGTH = OFMessage.MINIMUM_LENGTH + 24;
	
    private static final Logger log = LoggerFactory.getLogger(OFFlowRemoved.class);
    protected long cookie;
    protected short tableId;    
    protected FlowRemoveReason reason;
    protected short priority;
    protected short idleTimeout;
    protected short hardTimeout;
    protected short slotId;
    protected short flowMetadataLen;
    protected byte matchFieldNum;
    protected byte[] flowMetadata;
    protected List<OFMatchX> matchList;

    public OFFlowRemoved() {
        super();
        this.type = OFType.FLOW_REMOVED;
    }


	public long getCookie() {
		return cookie;
	}

	public void setCookie(long cookie) {
		this.cookie = cookie;
	}


	public short getPriority() {
		return priority;
	}


	public void setPriority(short priority) {		
		this.priority = priority;
		
	}

	public byte[] getFlowMetadata() {
		return flowMetadata;
	}



	public void setFlowMetadata(byte[] flowMetadata) {
		this.flowMetadata = checkNotNull(flowMetadata);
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


	public FlowRemoveReason getReason() {
		return reason;
	}


	public void setReason(FlowRemoveReason reason) {
		this.reason = checkNotNull(reason);
	}


	public short getIdleTimeout() {
		return idleTimeout;
	}


	public void setIdleTimeout(short idleTimeout) {
		checkArgument(idleTimeout >= 0, "idleTimeout cannot be less than 0");
		if(idleTimeout >= 0) {
			this.idleTimeout = idleTimeout;
		}
		
	}


	public short getHardTimeout() {
		return hardTimeout;
	}


	public void setHardTimeout(short hardTimeout) {
		checkArgument(hardTimeout >= 0, "hardTimeout cannot be less than 0");
		if(hardTimeout >= 0) {
			this.hardTimeout = hardTimeout;
		}
		
	}
	
	public byte getMatchFieldNum() {
		return matchFieldNum;
	}
	
	public void setMatchFieldNum(byte matchFieldNum) {
		checkArgument(matchFieldNum >= 0, "matchFieldNum cannot be less than 0");
		if(matchFieldNum >= 0) {
			this.matchFieldNum = matchFieldNum;       
		}
		
	}
	

	public List<OFMatchX> getMatchList() {
		return matchList;
	}

	public void setMatchList(List<OFMatchX> matchList) {
		this.matchList = checkNotNull(matchList);
	}
	
	

	public short getSlotId() {
		return slotId;
	}


	public void setSlotId(short slotId) {
		checkArgument(slotId >= -1, "slotId cannot be less than -1");
		this.slotId = slotId;
	}


	public short getFlowMetadataLen() {
		return flowMetadataLen;
	}


	public void setFlowMetadataLen(short flowMetadataLen) {
		checkArgument(flowMetadataLen >= 0, "flowMetadataLen cannot be less than 0");
		this.flowMetadataLen = flowMetadataLen;
	}


	@Override
    public void readFrom(ChannelBuffer data) {
		int start=data.readerIndex();
		if(data.readableBytes() >= MINIMUM_LENGTH) {
			super.readFrom(data);
		       
	        this.cookie = data.readLong();
	        this.tableId = data.readUnsignedByte();
	        this.reason = FlowRemoveReason.values()[data.readByte()];       
	        this.priority = data.readShort();
	        this.idleTimeout = data.readShort();
	        this.hardTimeout = data.readShort();
	        
	        this.flowMetadataLen = data.readShort();
	        this.slotId = data.readShort();
	        this.matchFieldNum = data.readByte();
	        data.skipBytes(3);
	        
	        if (this.matchList == null) {
	            this.matchList = new ArrayList<OFMatchX>();
	        } else {
	            this.matchList.clear();
	        }
	        OFMatchX matchX;
	        for (int i = 0; i < this.matchFieldNum; i++) {
	            matchX = new OFMatchX();
	            matchX.readFrom(data);
	            this.matchList.add(matchX);
	        }
	        
	        int thisLen=data.readerIndex()-start;
			int len = this.getLength()-thisLen;
			if(len >= 0) {
				 this.flowMetadata = new byte[len];   
				 data.readBytes(this.flowMetadata);
			}else {
				log.error("ChannelBuffer readableBytes is wrong!");
			}
		}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeLong(this.cookie);
        data.writeByte(this.tableId);
        if(this.reason != null) {
        	data.writeByte(this.reason.ordinal());
        }else {
        	data.writeByte(0);
        }
        
       
        data.writeShort(this.priority);
        data.writeShort(this.idleTimeout);
        data.writeShort(this.hardTimeout);
        
        if(this.flowMetadata != null) {
        	data.writeShort(this.flowMetadata.length);
		}else {
			data.writeZero(2);
		}
        data.writeShort(this.slotId);     
        if(this.matchList != null) {
        	data.writeByte(this.matchList.size());
        }else {
        	data.writeByte(0);
        }
        data.writeZero(3);
       
        if(this.matchList != null) {
        	OFMatchX matchX;
        
          for (int i=0; i < matchList.size(); i++) {
	          matchX = matchList.get(i);          
	          matchX.writeTo(data);
	      }
        }
        if(this.flowMetadata != null && this.flowMetadataLen != 0) {
        	data.writeBytes(this.flowMetadata);
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }
    
    @Override
	public String toBytesString() {
		String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(cookie));
    	ts.append(HexString.toHex(tableId));
    	ts.append(HexString.toHex(reason.ordinal()));
    	ts.append(HexString.toHex(priority));
    	ts.append(HexString.toHex(idleTimeout));
    	ts.append(HexString.toHex(hardTimeout));
    	ts.append(HexString.toHex(matchFieldNum));
    	ts.append(HexString.byteZeroEnd(7));
    	ts.append(HexString.toHex(flowMetadata));
    	if(this.matchList != null) {
        	OFMatchX matchX;
	        for (int i = 0; i < matchList.size(); i++) {
		        matchX = matchList.get(i);	     
		        ts.append(matchX.toBytesString());
		    }
        }    
		return ts.toString();
	}
    

    @Override
	public String toString() {
    	StringBuffer builder = new StringBuffer();
		builder.append("OFFlowRemoved :cookie=");
		builder.append(cookie);
		builder.append(", tableId=");
		builder.append(tableId);
		builder.append(", priority=");
		builder.append(priority);
		builder.append(", idleTimeout=");
		builder.append(idleTimeout);
		builder.append(", hardTimeout=");
		builder.append(hardTimeout);
		builder.append(", matchFieldNum=");
		builder.append(matchFieldNum);
		builder.append(", flowMetadata=");
		builder.append(Arrays.toString(flowMetadata));
		if (this.matchList != null) {
			builder.append(";match(");
			builder.append(matchList.size());
			builder.append(")=");
            for (OFMatchX match : matchList) {
            	builder.append(match.toString());
            	builder.append(",");
            }
        } else {
        	builder.append(";match=null");
        }
		return builder.toString();
	}



	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + (int) (cookie ^ (cookie >>> 32));
		result = prime * result + ((matchList == null) ? 0 : matchList.hashCode());
		result = prime * result + Arrays.hashCode(flowMetadata);
		result = prime * result + hardTimeout;
		result = prime * result + idleTimeout;
		result = prime * result + priority;
		result = prime * result + tableId;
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
		OFFlowRemoved other = (OFFlowRemoved) obj;
		if (cookie != other.cookie)
			return false;
		if (tableId != other.tableId)
			return false;
		if (matchList == null) {
			if (other.matchList != null)
				return false;
		} else if (!matchList.equals(other.matchList))
			return false;
		if (priority != other.priority)
			return false;
		if (!Arrays.equals(flowMetadata, other.flowMetadata))
			return false;
		if (hardTimeout != other.hardTimeout)
			return false;
		if (idleTimeout != other.idleTimeout)
			return false;
		
		
		return true;
	}
    
    @Override
    public OFFlowRemoved clone() throws CloneNotSupportedException {
    	OFFlowRemoved flowRemoved = (OFFlowRemoved) super.clone();
    	if (null != matchList
                && 0 != matchList.size()) {
            List<OFMatchX> neoMatchXList = new ArrayList<OFMatchX>();
            for (OFMatchX matchX: this.matchList) {
                neoMatchXList.add((OFMatchX) matchX.clone());
            }
            flowRemoved.setMatchList(neoMatchXList);
        }
        if (null != flowMetadata) {
        	flowRemoved.setFlowMetadata(flowMetadata.clone());
        }
        

        return flowRemoved;
    }
}
