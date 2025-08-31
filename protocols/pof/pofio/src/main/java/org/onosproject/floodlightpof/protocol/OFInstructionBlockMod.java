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
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactory;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactoryAware;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.U16;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Modified by Song Jian (jack.songjian@huawei.com), Huawei Technologies Co., Ltd.
 *      Modify the OFPFC_ command to enum
 *      Delete class member:
 *          actionFactory, match, bufferId, outPort, flags, actions
 *      Add class member:
 *          matchFieldNum, instructionNum, counterId, cookieMask, tableId,
 *          tableType, index(flowId), matchList, instructionList, instructionFactory
 *      Modify class member:
 *          short command is changed to byte command
 *
 *      Modify the set/get/writeTo/readFrom methods based on updated class member
 */

/**
 * Represents an ofp_flow_mod message.
 *
 */
public class OFInstructionBlockMod extends OFMessage implements OFInstructionFactoryAware,Cloneable {
	public static final int MINIMUM_LENGTH = OFMessage.MINIMUM_LENGTH + 24;
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionBlockMod.class);
	protected long cookie;
    protected long cookieMask;
    protected short relatedTableId;
	protected short slotId;
	protected OFInstructionModCommand command;
	protected short instructionNum;
	protected List<OFInstruction> instructionList;
	protected OFInstructionFactory instructionFactory;
	public long getCookie() {
		return cookie;
	}

	public void setCookie(long cookie) {
		this.cookie = cookie;
	}


	

	public OFInstructionBlockMod() {
		super();
		this.type = OFType.INSTRUCTION_BLOCK_MOD;
		
	}

	public OFInstructionModCommand getCommand() {
		return command;
	}

	public void setCommand(OFInstructionModCommand command) {
		this.command = checkNotNull(command);
	}


	public long getCookieMask() {
		return cookieMask;
	}

	public void setCookieMask(long cookieMask) {
		this.cookieMask = cookieMask;
	}

	public short getRelatedTableId() {
		return relatedTableId;
	}

	public void setRelatedTableId(short relatedTableId) {
		checkArgument(relatedTableId >= -1, "relatedTableId cannot be less than -1");
		if(relatedTableId >= -1) {
			this.relatedTableId = relatedTableId;
		}
		
	}

	public short getSlotId() {
		return slotId;
	}

	public void setSlotId(short slotId) {
		checkArgument(slotId >= -1, "slotId cannot be less than -1");
		if(slotId >= -1) {
			this.slotId = slotId;
		}
	}

	public short getInstructionNum() {
		return instructionNum;
	}

	public void setInstructionNum(short instructionNum) {
		checkArgument(instructionNum >= 0, "instructionNum cannot be less than 0");
		if(instructionNum >= 0) {
			this.instructionNum = instructionNum;
		}
		
	}

	public List<OFInstruction> getInstructionList() {
		return instructionList;
	}

	public void setInstructionList(List<OFInstruction> instructionList) {
		this.instructionList = checkNotNull(instructionList);
	}

	public OFInstructionFactory getInstructionFactory() {
		return instructionFactory;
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

			this.cookie = data.readLong();
			this.cookieMask = data.readLong();
			this.relatedTableId = data.readUnsignedByte();
			this.command = OFInstructionModCommand.values()[data.readByte()];
			this.slotId = data.readShort();
			
			this.instructionNum = data.readShort();
			data.skipBytes(2);
			
			if (this.instructionFactory == null) {
	            throw new RuntimeException("OFInstructionFactory not set");
	        }
			int thisLen=data.readerIndex()-start;
			int tlvlen = this.getLength()-thisLen;
			if(tlvlen >= 0) {
				this.instructionList = this.instructionFactory.parseInstructions(data, tlvlen);
			}else {
				log.error("PacketData's length is wrong");
			}
		}
	}

	@Override
	public void writeTo(ChannelBuffer data) {
		int start=data.writerIndex();
		super.writeTo(data);
		data.writeLong(cookie);
        data.writeLong(cookieMask);
        data.writeByte(this.relatedTableId);
        if(this.command != null) {
        	data.writeByte(this.command.ordinal());
        }else {
        	data.writeByte(0);
        }

		data.writeShort(this.slotId);
		if(this.instructionList != null) {
			data.writeShort(this.instructionList.size());
		}else {
			data.writeShort(0);
		}
		
		data.writeZero(2);
		
		  if (this.instructionList != null){
	            OFInstruction instruction;

	            for (int i = 0; i < instructionList.size(); i++) {
	                instruction = instructionList.get(i);
	                if (instruction != null){
	                    instruction.writeTo(data);
	                }
	            }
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
    	ts.append(HexString.toHex(cookieMask));
    	ts.append(HexString.toHex(relatedTableId));
    	ts.append(HexString.toHex(command.ordinal()));
    	ts.append(HexString.toHex(slotId));
    	ts.append(HexString.toHex(instructionNum));
		
    	ts.append(HexString.byteZeroEnd(2));
		
		if (this.instructionList != null){
            OFInstruction instruction;

            int i = 0;
            for (; i < instructionNum; i++) {
                instruction = instructionList.get(i);
                if (instruction != null) {
                    
                    ts.append(instruction.toBytesString());
                }
            }
       
        }
		
		return ts.toString();

	}

	@Override
	public String toString() {
    	StringBuffer ts = new StringBuffer();
    	ts.append("InstructionBlockMod:cookie=");
    	ts.append(cookie);
    	ts.append(";cookieMask=");
    	ts.append(cookieMask);
    	ts.append(";relatedTableId=");
    	ts.append(relatedTableId);
    	ts.append(";slotId=");
    	ts.append(slotId);
    	ts.append(";command=");
    	ts.append(command);
    	ts.append(";instructionNum=");
    	ts.append(instructionNum);
    
    	if (this.instructionList != null) {
    		ts.append(";instructionList(=");
        	ts.append(instructionList.size());
        	ts.append(")=");
            for (OFInstruction ins : instructionList) {
            	ts.append(ins.toString());
            	ts.append(",");
            }
        } else {
            ts.append(";instructionList=null");
        }
        return ts.toString();
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((command == null) ? 0 : command.hashCode());
		result = prime * result + (int) (cookie ^ (cookie >>> 32));
		result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
		result = prime * result + ((instructionFactory == null) ? 0 : instructionFactory.hashCode());
		result = prime * result + ((instructionList == null) ? 0 : instructionList.hashCode());
		result = prime * result + instructionNum;
		result = prime * result + relatedTableId;
		result = prime * result + slotId;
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
		OFInstructionBlockMod other = (OFInstructionBlockMod) obj;
		
		if (cookie != other.cookie)
			return false;
		if (cookieMask != other.cookieMask)
			return false;
		if (instructionFactory == null) {
			if (other.instructionFactory != null)
				return false;
		} else if (!instructionFactory.equals(other.instructionFactory))
			return false;
		if (instructionNum != other.instructionNum)
			return false;
		if (instructionList == null) {
			if (other.instructionList != null)
				return false;
		} else if (!instructionList.equals(other.instructionList))
			return false;
		
		if (command != other.command)
			return false;
		if (relatedTableId != other.relatedTableId)
			return false;
		if (slotId != other.slotId)
			return false;
		return true;
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see java.lang.Object#clone()
	 */
	@Override
	public OFInstructionBlockMod clone() throws CloneNotSupportedException {
		OFInstructionBlockMod blockMod = (OFInstructionBlockMod) super.clone();
	        if (null != instructionList
	                && 0 != instructionList.size()
	                && 0 != instructionNum) {
	            List<OFInstruction> neoInstructionList = new ArrayList<OFInstruction>();
	            for (OFInstruction ins: this.instructionList) {
	                neoInstructionList.add((OFInstruction) ins.clone());
	            }
	            blockMod.setInstructionList(neoInstructionList);
	        }

		return blockMod;
	}
	
	

}
