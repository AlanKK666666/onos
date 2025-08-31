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
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * Drop with reason.
 *
 *
 */
public class OFInstructionDrop extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionDrop.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 8;
    protected int reason;

    public OFInstructionDrop() {
        super.setType(OFInstructionType.DROP);
        super.setLength((short) MINIMUM_LENGTH);
    }
    
    public OFInstructionDrop(int reason) {
        this();
        this.setReason(reason);

    }
    

    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            this.reason = data.readInt();
            data.skipBytes(4);
    	}else {
    		log.error("ChannelBuffer readableBytes is wrong!");
    	}
           
    }

    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeInt(this.reason);
        data.writeZero(4);   
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(reason));
    	ts.append(HexString.toHex((int)0));
		return ts.toString();
    }

    @Override
	public String toString() {	
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionDrop [reason=");
		builder.append(reason);
		builder.append("]");
		return builder.toString();
	}

	public int getReason() {
		return reason;
	}

	public void setReason(int reason) {
		this.reason = reason;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + reason;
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
		OFInstructionDrop other = (OFInstructionDrop) obj;
		if (reason != other.reason)
			return false;
		return true;
	}

}
