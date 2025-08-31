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


import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.util.U16;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Represents an ofp_port_status message.
 */
public class OFPortStatus extends OFMessage {
	public static final int MINIMUM_LENGTH = OFMessage.MINIMUM_LENGTH + 8 + OFPhysicalPort.MINIMUM_LENGTH;
	
	private static final Logger log = LoggerFactory.getLogger(OFPortStatus.class);
    public enum OFPortReason {
        OFPPR_ADD,
        OFPPR_DELETE,
        OFPPR_MODIFY
    }

    protected byte reason;
    protected OFPhysicalPort desc;

    /**
     * @return the reason
     */
    public byte getReason() {
        return reason;
    }

    /**
     * @param reason the reason to set
     */
    public void setReason(byte reason) {
    	checkArgument(reason >= 0, "reason cannot be less than 0");
		if(reason >= 0) {
			this.reason = reason;
		}
        
    }

    /**
     * @return the desc
     */
    public OFPhysicalPort getDesc() {
        return desc;
    }

    /**
     * @param desc the desc to set
     */
    public void setDesc(OFPhysicalPort desc) {
        this.desc = checkNotNull(desc);
    }

    public  OFPortStatus() {
        super();
        this.type = OFType.PORT_STATUS;
      
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            this.reason = data.readByte();
            data.skipBytes(7);

            if (this.desc == null) {
                this.desc = new OFPhysicalPort();
            }
            this.desc.readFrom(data);
    	}else {
            log.error("ChannelBuffer readableBytes is wrong!");
        }
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeByte(this.reason);
        data.writeZero(7);
        this.desc.writeTo(data);
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    @Override
    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(reason));
    	ts.append(HexString.byteZeroEnd(7));
    	ts.append(desc.toBytesString());

		return ts.toString();
    }

    @Override
	public String toString() {
        StringBuffer builder = new StringBuffer();    	
		builder.append("OFPortStatus [reason=");
		builder.append(reason);
		builder.append(", desc=");
		builder.append(desc);
		builder.append("]");
		return builder.toString();
	}

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((desc == null) ? 0 : desc.hashCode());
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
		OFPortStatus other = (OFPortStatus) obj;
		if (desc == null) {
			if (other.desc != null)
				return false;
		} else if (!desc.equals(other.desc))
			return false;
		if (reason != other.reason)
			return false;
		return true;
	}
}
