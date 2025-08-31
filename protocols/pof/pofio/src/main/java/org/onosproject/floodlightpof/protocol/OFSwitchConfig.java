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
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Base class representing ofp_switch_config based messages.
 */
public abstract class OFSwitchConfig extends OFMessage {
	public static final int minimumLength = OFMessage.MINIMUM_LENGTH + 8;
	
	private static final Logger log = LoggerFactory.getLogger(OFSwitchConfig.class);

    public enum OFConfigFlags {
        OFPC_FRAG_NORMAL,
        OFPC_FRAG_DROP,
        OFPC_FRAG_REASM,
        OFPC_FRAG_MASK
    }

    protected int deviceId;
    protected short flags;
    protected short missSendLength;  // OFP_DEFAULT_MISS_SEND_LEN = 128B

    public OFSwitchConfig() {
        super();
       
    }

    public int getDeviceId() {
        return deviceId;
    }


    public void setDeviceId(int deviceId) {
    	checkArgument(deviceId >= 0, "deviceId cannot be less than 0");
		if(deviceId >= 0) {
			this.deviceId = deviceId;
		}
        
    }


    /**
     * @return the flags
     */
    public short getFlags() {
        return flags;
    }

    /**
     * @param flaGs the flags to set
     */
    public OFSwitchConfig setFlags(short flaGs) {
    	
			this.flags = flaGs;
	
        return this;
    }

    /**
     * @return the missSendLength
     */
    public short getMissSendLength() {
        return missSendLength;
    }

    /**
     * @param missSendLenGth the missSendLength to set
     */
    public OFSwitchConfig setMissSendLength(short missSendLenGth) {
    	checkArgument(missSendLenGth >= -1, "missSendLenGth cannot be less than -1");
		if(missSendLenGth >= -1) {
			this.missSendLength = missSendLenGth;
		}
        
        return this;
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	int start=data.readerIndex();
		if(data.readableBytes() >= minimumLength) {
			super.readFrom(data);
	        this.deviceId = data.readInt();
	        this.flags = data.readShort();
	        this.missSendLength = data.readShort();
		}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeInt(this.deviceId);
        data.writeShort(this.flags);
        data.writeShort(this.missSendLength);
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = super.hashCode();
        result = prime * result + deviceId;
        result = prime * result + flags;
        result = prime * result + missSendLength;
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!super.equals(obj)) {
            return false;
        }
        if (!(obj instanceof OFSwitchConfig)) {
            return false;
        }
        OFSwitchConfig other = (OFSwitchConfig) obj;
        if (deviceId != other.deviceId) {
            return false;
        }
        if (flags != other.flags) {
            return false;
        }
        if (missSendLength != other.missSendLength) {
            return false;
        }
        return true;
    }
}
