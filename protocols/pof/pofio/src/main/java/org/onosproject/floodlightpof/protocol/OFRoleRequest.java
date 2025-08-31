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

package org.onosproject.floodlightpof.protocol;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.U16;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * TODO Not used in POF yet.
 *
 */
public class OFRoleRequest extends OFMessage {

    public static int minimumLength = OFMessage.MINIMUM_LENGTH + 16;   // tsf: 64 bits alignment
    
	private static final Logger log = LoggerFactory.getLogger(OFRoleRequest.class);
    protected OFControllerRole ofControllerRole;
    protected long generationId;

    
    public OFRoleRequest() {
        super();
        this.type = OFType.ROLE_REQUEST;
        this.ofControllerRole = null;
        this.generationId = 0;
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            ofControllerRole = OFControllerRole.values()[data.readInt()];
            data.skipBytes(4);
            generationId = data.readLong();
    	}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
    }

    public long getGenerationId() {
		return generationId;
	}

	public void setGenerationId(long generationId) {
		checkArgument(generationId >= 0, "generationId cannot be less than 0");
		if(generationId >= 0) {
			this.generationId = generationId;
		}
	}

	/**
     * @return the ofControllerRole
     */
    public OFControllerRole getOfControllerRole() {
        return ofControllerRole;
    }
    /**
     * @param ofControllerRole
     * the ofControllerRole to set
     */
    public void setOfControllerRole(OFControllerRole ofControllerRole) {
        this.ofControllerRole = checkNotNull(ofControllerRole);
    }
    public int getXid() {
        return this.xid;
    }

    @Override
    public void writeTo(ChannelBuffer data) {	
    	int start=data.writerIndex();
        super.writeTo(data);
        if (ofControllerRole != null) {
            data.writeInt(ofControllerRole.ordinal());
        }else {
        	data.writeInt(0);
        }
        data.writeZero(4);
        data.writeLong(this.generationId);
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }
    @Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("OFRoleRequest [ofControllerRole=");
		builder.append(ofControllerRole);
		builder.append(", generationId=");
		builder.append(generationId);
		builder.append("]");
		return builder.toString();
	}
    
    @Override
    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(ofControllerRole.ordinal()));
    	ts.append(HexString.byteZeroEnd(4));
    	ts.append(HexString.toHex(generationId));
		
		return ts.toString();
    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + (int) (generationId ^ (generationId >>> 32));
		result = prime * result + ((ofControllerRole == null) ? 0 : ofControllerRole.hashCode());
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
		OFRoleRequest other = (OFRoleRequest) obj;
		if (ofControllerRole != other.ofControllerRole)
			return false;
		if (generationId != other.generationId)
			return false;
		
		return true;
	}
}
