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

package nnnmc.seanet.controller.hca.protocol;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactory;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactoryAware;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.util.HexString;

import org.onosproject.floodlightpof.util.U16;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.onosproject.floodlightpof.util.ParseString;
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
public class Login extends CtlHeader {
	Logger log = LoggerFactory.getLogger(Login.class);
	public static final int MINIMUM_LENGTH = CtlHeader.MINIMUM_LENGTH + 24;
	
	protected String name;
    protected String tooken;
	
    public Login() {
		super();
		this.type = CtlType.LOGIN;
	} 
    
	public Login(String name,String tooken) {
		this();
		this.name = name;
		this.tooken = tooken;
	}
	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getTooken() {
		return tooken;
	}

	public void setTooken(String tooken) {
		this.tooken = tooken;
	}

	

	@Override
	public void readFrom(ChannelBuffer data) {
		int start=data.readerIndex();
		if(data.readableBytes() >= MINIMUM_LENGTH) {
			super.readFrom(data);
			 this.name = ParseString.nameByteToString(data);
		     this.tooken = ParseString.nameByteToString(data);
		}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
	}

	@Override
	public void writeTo(ChannelBuffer data) {
		int start=data.writerIndex();
		super.writeTo(data);
		
		data.writeBytes(ParseString.nameStringToBytes(name));
        data.writeBytes(ParseString.nameStringToBytes(tooken));
		
		int msgLen=data.writerIndex()-start;
        data.setShort(start+2, ChannelBuffers.swapShort((short)msgLen));
	}

    @Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("Login [name=");
		builder.append(name);
		builder.append(", tooken=");
		builder.append(tooken);
		builder.append("]");
		return builder.toString();
	}
    


	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((name == null) ? 0 : name.hashCode());
		result = prime * result + ((tooken == null) ? 0 : tooken.hashCode());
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
		Login other = (Login) obj;
		if (name == null) {
			if (other.name != null)
				return false;
		} else if (!name.equals(other.name))
			return false;
		if (tooken == null) {
			if (other.tooken != null)
				return false;
		} else if (!tooken.equals(other.tooken))
			return false;
		return true;
	}


}
