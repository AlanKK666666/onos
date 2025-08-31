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
public class OFAsmMod extends OFMessage implements Cloneable {
	public static final int MINIMUM_LENGTH = OFMessage.MINIMUM_LENGTH + 24;
	
	private static final Logger log = LoggerFactory.getLogger(OFAsmMod.class);
	protected long cookie;
    protected long cookieMask;
	protected short slotId;
	protected short relatedTableId;
	protected OFInstructionModCommand command;
	
	protected byte[] asmBinary;

	public long getCookie() {
		return cookie;
	}

	public void setCookie(long cookie) {
			this.cookie = cookie;	
	}

	public long getCookieMask() {
		return cookieMask;
	}

	public void setCookieMask(long cookieMask) {
		
			this.cookieMask = cookieMask;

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

	

	public short getRelatedTableId() {
		return relatedTableId;
	}

	public void setRelatedTableId(short relatedTableId) {	
		checkArgument(relatedTableId >= -1, "relatedTableId cannot be less than -1");
		if(relatedTableId >= -1) {
			this.relatedTableId = relatedTableId;	
		}
			
	}

	public OFInstructionModCommand getCommand() {
		return command;
	}

	public void setCommand(OFInstructionModCommand command) {
		this.command = checkNotNull(command);
	}

	
	public byte[] getAsmBinary() {
		return asmBinary;
	}

	public void setAsmBinary(byte[] asmBinary) {		
		this.asmBinary = checkNotNull(asmBinary);
	}

	public OFAsmMod() {
		super();
		this.type = OFType.ASM_MOD;
	}

	@Override
	public void readFrom(ChannelBuffer data) {
		int start=data.readerIndex();
		if(data.readableBytes() >= MINIMUM_LENGTH) {
			super.readFrom(data);
			this.cookie = data.readLong();
			this.cookieMask = data.readLong();
			
			this.slotId = data.readShort();
			this.relatedTableId = data.readUnsignedByte();
			this.command = OFInstructionModCommand.values()[data.readByte()];
			data.skipBytes(4);
			int thisLen=data.readerIndex()-start;
			int len = this.getLength()-thisLen;
			if(len >= 0) {
				this.asmBinary = new byte[len];
				data.readBytes(this.asmBinary);
			}
		}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
	}

	@Override
	public void writeTo(ChannelBuffer data) {
		int start=data.writerIndex();
		super.writeTo(data);
		
		data.writeLong(cookie);
        data.writeLong(cookieMask);
		data.writeShort(this.slotId);
		data.writeByte(this.relatedTableId);
		if(this.command != null) {
			data.writeByte( this.command.ordinal());
		}else {
			data.writeByte(0);
		}
		
		
		data.writeZero(4);
		if(this.asmBinary != null) {
			data.writeBytes(this.asmBinary);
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
    	ts.append(HexString.toHex(slotId));
    	ts.append(HexString.toHex(relatedTableId));
    	ts.append(HexString.toHex(command.ordinal()));
    	ts.append(HexString.byteZeroEnd(4));
    	ts.append(HexString.toHex(asmBinary));
		
		return ts.toString();
	}

    @Override
    public String toString() {
    	StringBuffer ts = new StringBuffer();
    	ts.append("OFAsmMod:cookie=");
    	ts.append(cookie);
    	ts.append(";cookieMask=");
    	ts.append(cookieMask);
    	ts.append(";asmBinary=");
    	ts.append(asmBinary);
    	ts.append(";command=");
    	ts.append(command);
    	ts.append(";relatedTableId=");
    	ts.append(relatedTableId);
    	ts.append(";slotId=");
    	ts.append(slotId);

        return ts.toString();
       
    }
    


	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + (int) (cookie ^ (cookie >>> 32));
		result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
		result = prime * result + Arrays.hashCode(asmBinary);
		result = prime * result + ((command == null) ? 0 : command.hashCode());
		result = prime * result + slotId;
		result = prime * result + relatedTableId;
		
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
		OFAsmMod other = (OFAsmMod) obj;
		if (cookie != other.cookie)
			return false;
		if (cookieMask != other.cookieMask)
			return false;
		if (!Arrays.equals(asmBinary, other.asmBinary))
			return false;
		if (command != other.command)
			return false;
		if (relatedTableId != other.relatedTableId)
			return false;
		if (slotId != other.slotId)
			return false;
		
		
		return true;
	}


}
