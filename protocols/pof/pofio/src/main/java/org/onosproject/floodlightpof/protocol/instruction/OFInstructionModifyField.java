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
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.util.HexString;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * Modify field value with +increment value. could be negative (complement) to minus.
 *
 *
 */
public class OFInstructionModifyField extends OFInstruction {
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionModifyField.class);
    protected OFMatch20 matchField;
    protected int increment;

    public OFInstructionModifyField() {
        super.setType(OFInstructionType.MODIFY_FIELD);
        super.setLength((short) MINIMUM_LENGTH);
    }
    
    public OFInstructionModifyField(OFMatch20 matchField, int increment) {
        this();
        this.setMatchField(matchField);
        this.setIncrement(increment);
        
    }
   
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            matchField = new OFMatch20();
            matchField.readFrom(data);
            this.increment = data.readInt();
            data.skipBytes(4);
    	}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
           
    }

    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        matchField.writeTo(data);
        data.writeInt(increment);
        data.writeZero(4);  
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(matchField.toBytesString());
    	ts.append(HexString.toHex(increment));
    	ts.append(HexString.toHex((int)0));

		
		return ts.toString();
    }

    @Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("OFInstructionModifyField [matchField=");
		builder.append(matchField);
		builder.append(", increment=");
		builder.append(increment);
		builder.append("]");
		return builder.toString();
	}

    public OFMatch20 getMatchField() {
        return matchField;
    }

    public void setMatchField(OFMatch20 fieldMatch) {
        this.matchField = checkNotNull(fieldMatch);
    }

    public int getIncrement() {
        return increment;
    }

    public void setIncrement(int increment) {
        this.increment = increment;
    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + increment;
		result = prime * result + ((matchField == null) ? 0 : matchField.hashCode());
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
		OFInstructionModifyField other = (OFInstructionModifyField) obj;
		if (increment != other.increment)
			return false;
		if (matchField == null) {
			if (other.matchField != null)
				return false;
		} else if (!matchField.equals(other.matchField))
			return false;
		return true;
	}

    @Override
    public OFInstructionModifyField clone() throws CloneNotSupportedException {
        OFInstructionModifyField action = (OFInstructionModifyField) super.clone();
        if (null != matchField) {
            action.setMatchField(matchField.clone());
        }
        return action;
    }
}
