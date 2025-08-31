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
import org.onosproject.floodlightpof.util.U32;
import org.onosproject.floodlightpof.util.U8;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Modified by Song Jian (jack.songjian@huawei.com), Huawei Technologies Co., Ltd.
 *      Modified the OFP_VERSION
 *      Add public String toBytesString() for debugging
 */

/**
 * The base class for all OpenFlow protocol messages. This class contains the
 * equivalent of the ofp_header which is present in all OpenFlow messages.
 *
 */
public class OFMessage {
	private static final Logger log = LoggerFactory.getLogger(OFMessage.class);
    public static final byte OFP_VERSION = OFGlobal.POF_VERSION;
    public static final int MINIMUM_LENGTH = 8;

    public static AtomicInteger autoXID = new AtomicInteger(0);//TODO
    public static final int HASHCODE_PRIME = 97;

    protected byte version;
    protected OFType type;
    protected int length;
    protected int xid;

    private ConcurrentHashMap<String, Object> storage;

    public OFMessage() {
        storage = null;
        this.version = OFP_VERSION;
        xid=autoXID.get();
        autoXID.incrementAndGet();
    }

    protected synchronized ConcurrentHashMap<String, Object> getMessageStore() {
        if (storage == null) {
            storage = new ConcurrentHashMap<String, Object>();
        }
        return storage;
    }

    /**
     * Get the length of this message.
     *
     * @return length
     */
    public int getLength() {
        return length;
    }



    /**
     * Set the length of this message.
     *
     * @param lenGth
     */
    public OFMessage setLength(int lenGth) {
    	checkArgument(lenGth > 0, "lenGth cannot be less than 1");
        this.length = lenGth;
        return this;
    }



    /**
     * Get the type of this message.
     *
     * @return type
     */
    public OFType getType() {
        return type;
    }

    /**
     * Set the type of this message.
     *
     * @param type
     */
    public void setType(OFType type) {
        this.type = checkNotNull(type);
    }

    /**
     * Get the OpenFlow version of this message.
     *
     * @return version
     */
    public byte getVersion() {
        return version;
    }

    /**
     * Set the OpenFlow version of this message.
     *
     * @param version
     */
    public void setVersion(byte version) {
    	checkArgument(version >= 0, "version cannot be less than 0");
        this.version = version;
    }

    /**
     * Get the transaction id of this message.
     *
     * @return xid
     */
    public int getXid() {
        return xid;
    }

    /**
     * Set the transaction id of this message.
     *
     * @param xid
     */
    public void setXid(int xid) {
        this.xid = xid;
    }

    /**
     * Read this message off the wire from the specified ByteBuffer.
     * @param data
     */
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		this.version = data.readByte();
            this.type = OFType.valueOf(data.readByte());
            this.length = data.readUnsignedShort();
            this.xid = data.readInt();
    	}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
    }

    /**
     * Write this message's binary format to the specified ByteBuffer.
     * @param data
     */
    public void writeTo(ChannelBuffer data) {
        data.writeByte(version);
        if(type != null) {
        	data.writeByte(type.getTypeValue());
        }else {
        	data.writeByte(0);
        }
        
        data.writeShort(length);
        data.writeInt(xid);
    }

    /**
     * @return this message's hex format string
     */
  
    public String toBytesString() {
    	StringBuffer ts = new StringBuffer();
    	ts.append(HexString.toHex(version));
    	ts.append(HexString.toHex(type.getTypeValue()));
    	ts.append(HexString.toHex(length));
    	ts.append(HexString.toHex(xid));
		
		return ts.toString();
    }

    @Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("OFMessage [version=");
		builder.append(version);
		builder.append(", type=");
		builder.append(type);
		builder.append(", length=");
		builder.append(length);
		builder.append(", xid=");
		builder.append(xid);
		builder.append("]");
		return builder.toString();
	}

    @Override
    public int hashCode() {
        //final int prime = 97;
        int prime = HASHCODE_PRIME;
        int result = 1;
        result = prime * result + xid;
        result = prime * result + ((type == null) ? 0 : type.hashCode());
        result = prime * result + length;       
        result = prime * result + version;
        
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (!(obj instanceof OFMessage)) {
            return false;
        }
        OFMessage other = (OFMessage) obj;
        
        if (xid != other.xid) {
            return false;
        }
        
        if (type == null) {
            if (other.type != null) {
                return false;
            }
        } else if (!type.equals(other.type)) {
            return false;
        }
        
        if (length != other.length) {
            return false;
        }
        
        if (version != other.version) {
            return false;
        }
        
        
        return true;
    }

}
