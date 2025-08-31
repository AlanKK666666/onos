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
import java.util.List;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactory;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactoryAware;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.U16;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * Represents an ofp_packet_out message.
 *
 */
public class OFPacketOut extends OFMessage implements OFInstructionFactoryAware {
	public static final int MINIMUM_LENGTH = OFMessage.MINIMUM_LENGTH + 8;
	
	private static final Logger log = LoggerFactory.getLogger(OFPacketOut.class);
	protected OFInstructionFactory instructionFactory;
    protected int bufferId;

    protected short packetLength;
    protected byte instructionsNum;  /* tsf: actionNum */
    protected List<OFInstruction> instructionList;
    protected byte[] packetData;
    public OFPacketOut() {
        super();
        this.type = OFType.PACKET_OUT;
    }

    

    public int getBufferId() {
		return bufferId;
	}



	public void setBufferId(int bufferId) {		
		this.bufferId = bufferId;		
	}





	public short getPacketLength() {
		return packetLength;
	}



	public void setPacketLength(short packetLength) {
		checkArgument(packetLength >= 0, "packetLength cannot be less than 0");
		if(packetLength >= 0) {
			this.packetLength = packetLength;
		}
		
	}



	public byte getInstructionsNum() {
		return instructionsNum;
	}



	public void setInstructionsNum(byte instructionsNum) {
		checkArgument(instructionsNum >= 0, "instructionsNum cannot be less than 0");
		if(instructionsNum >= 0) {
			this.instructionsNum = instructionsNum;
		}
		
	}



	public List<OFInstruction> getInstructionList() {
		return instructionList;
	}



	public void setInstructionList(List<OFInstruction> instructionList) {
		this.instructionList = checkNotNull(instructionList);
	}



	public byte[] getPacketData() {
		return packetData;
	}



	public void setPacketData(byte[] packetData) {
		this.packetData = checkNotNull(packetData);
	}



	@Override
	public void setInstructionFactory(OFInstructionFactory instructionFactory) {
		this.instructionFactory = instructionFactory;
	}
    


	@Override
    public void readFrom(ChannelBuffer data) {
		int start=data.readerIndex();
		if(data.readableBytes() >= MINIMUM_LENGTH) {
			super.readFrom(data);
	        this.bufferId = data.readInt();
	        this.packetLength = data.readShort();
	        this.instructionsNum = data.readByte();
	        data.skipBytes(1);
	        if (this.instructionFactory == null) {
	            throw new RuntimeException("OFInstructionFactory not set");
	        }
	        
	        
	        int thisLen=data.readerIndex()-start;
			int len = this.getLength()-thisLen-this.packetLength;
			
			if(len >= 0) {
				this.instructionList = this.instructionFactory.parseInstructions(data, len);
			}else {
				log.error("PacketData's length is wrong");
			}
			thisLen=data.readerIndex()-start;
			len = this.getLength()-thisLen;
			if(len >= 0) {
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
        data.writeInt(this.bufferId);
        if(this.packetData!=null) {
        	data.writeShort(this.packetData.length);
		}else {
			data.writeShort(0);
		}
        
        if (this.instructionList != null){
        	data.writeByte(instructionList.size());
        }else {
        	data.writeByte(0);
        }
        
  
        data.writeZero(1);
        
        if (this.instructionList != null){
            OFInstruction instruction;

            for (int i = 0; i < instructionList.size(); i++) {
                instruction = instructionList.get(i);
                if (instruction != null){
                    instruction.writeTo(data);
                }
            }
        }
		  
		  if(this.packetData!=null) {
			  data.writeBytes(this.packetData);
		  }
		  
		  int msgLen=data.writerIndex()-start;
	      data.setShort(start+2, msgLen);

    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + bufferId;
		result = prime * result + ((instructionList == null) ? 0 : instructionList.hashCode());
		result = prime * result + instructionsNum;
		result = prime * result + Arrays.hashCode(packetData);
		result = prime * result + packetLength;
		return result;
	}

    @Override
	public String toBytesString() {
		String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(bufferId));
    	ts.append(HexString.toHex(packetData.length));
    	ts.append(HexString.toHex(instructionList.size()));
    	ts.append(HexString.byteZeroEnd(1));
    	if(instructionList != null) {
    		OFInstruction instruction;   	      
            for (int i = 0; i < instructionList.size(); i++) {
            	instruction = instructionList.get(i);
                if (instruction != null){
                	ts.append(instruction.toBytesString());
                }
            }
    	}
		return ts.toString();
	}
    
    @Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (!super.equals(obj))
			return false;
		if (getClass() != obj.getClass())
			return false;
		OFPacketOut other = (OFPacketOut) obj;
		
		if (instructionList == null) {
			if (other.instructionList != null)
				return false;
		} else if (!instructionList.equals(other.instructionList))
			return false;
		if (instructionsNum != other.instructionsNum)
			return false;
		if (!Arrays.equals(packetData, other.packetData))
			return false;
		if (packetLength != other.packetLength)
			return false;
		if (bufferId != other.bufferId)
			return false;
		return true;
	}

    @Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("OFPacketOut [instructionFactory=");
		builder.append(instructionFactory);
		builder.append(", bufferId=");
		builder.append(bufferId);
		builder.append(", packetLength=");
		builder.append(packetLength);
		builder.append(", instructionsNum=");
		builder.append(instructionsNum);
		builder.append(", instructionList=");
		builder.append(instructionList);
		builder.append(", packetData=");
		builder.append(Arrays.toString(packetData));
		builder.append("]");
		return builder.toString();
	}
}
