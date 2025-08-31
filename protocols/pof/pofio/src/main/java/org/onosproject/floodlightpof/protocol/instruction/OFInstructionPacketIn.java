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
import org.onosproject.floodlightpof.util.HexString;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * packet in with reason. Or say take the packet to controller or cpu.
 * E.g. if a packet dis match any flow entry, could use packetIn to take
 * the packet to controller to let controller to process.
 *
 *
 */
public class OFInstructionPacketIn extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionPacketIn.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 8;
    protected int reason;
    protected short flowMetadataFlag;

    public OFInstructionPacketIn() {
        super.setType(OFInstructionType.PACKET_IN);
        super.setLength((short) MINIMUM_LENGTH);
    }
    
    public OFInstructionPacketIn(int reason,int flag) {
        this();
        this.setReason(reason);
        this.setFlowMetadataFlag((short)flag);
    }
    
    public OFInstructionPacketIn(int flag) {
        this();
        this.setReason(0);
        this.setFlowMetadataFlag((short)flag);
    }


    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            this.reason = data.readInt();
            this.flowMetadataFlag = data.readShort();
            data.skipBytes(2);
    	}else {
    		log.error("ChannelBuffer readableBytes is wrong!");
    	}
        
    }

    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeInt(reason);
        data.writeShort(flowMetadataFlag);
        data.writeZero(2);
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(reason));
    	ts.append(HexString.toHex(flowMetadataFlag));
    	ts.append(HexString.toHex((short)0));
		return ts.toString();
    }

    @Override
	public String toString() {		
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionPacketIn [reason=");
		builder.append(reason);
		builder.append(";flowMetadataFlag=");
		builder.append(flowMetadataFlag);
		builder.append("]");
		return builder.toString();
	}

    public int getReason() {
        return reason;
    }

    public void setReason(int reason) {
        this.reason = reason;
    }
   
    public short getFlowMetadataFlag() {
		return flowMetadataFlag;
	}

	public void setFlowMetadataFlag(short flowMetadataFlag) {
		this.flowMetadataFlag = flowMetadataFlag;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + flowMetadataFlag;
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
		OFInstructionPacketIn other = (OFInstructionPacketIn) obj;
		if (flowMetadataFlag != other.flowMetadataFlag)
			return false;
		if (reason != other.reason)
			return false;
		return true;
	}
}
