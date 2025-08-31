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

/**
 * OFCounter, used in OFCounterMod, OFCounterReply, OFCounterRequest.
 *
 *
 */
public class OFCounter {
    public static int minimumLength = 24; // 24B

    public enum OFCounterModCmd {
        OFPCC_ADD,
        OFPCC_DELETE,
        OFPCC_CLEAR,
        OFPCC_QUERY
    }

    protected long cookie;
    protected long cookieMask;
    protected OFCounterModCmd command;
    protected short slotId;    
    protected long byteValue;

    public void readFrom(ChannelBuffer data) {
    	this.cookie = data.readLong();
		this.cookieMask = data.readLong();
        this.command = OFCounterModCmd.values()[ data.readByte() ];
        this.slotId = data.readShort();
        data.readBytes(5);
        this.byteValue = data.readLong();
    }

    public void writeTo(ChannelBuffer data) {
    	data.writeLong(cookie);
    	data.writeLong(cookieMask);
        data.writeByte((byte) command.ordinal());
        data.writeShort(slotId);
        data.writeZero(5);
        data.writeLong(byteValue);
    }

    public String toBytesString() {
        return  HexString.toHex(cookie) +
                HexString.toHex(cookieMask) +
        		HexString.toHex((byte) command.ordinal()) +
        		HexString.toHex(slotId) +
                HexString.byteZeroEnd(5) +              
                HexString.toHex(byteValue);
    }

    @Override
	public String toString() {
		return "OFCounter [cookie=" + cookie + ", cookieMask=" + cookieMask + ", command=" + command + ", slotId="
				+ slotId + ", byteValue=" + byteValue + "]";
	}

    public OFCounterModCmd getCommand() {
        return command;
    }
    
    public void setCommand(OFCounterModCmd command) {
        this.command = command;
    }
    
    public long getByteValue() {
        return byteValue;
    }
    
    public void setByteValue(long byteValue) {
        this.byteValue = byteValue;
    }
    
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
		this.slotId = slotId;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + (int) (byteValue ^ (byteValue >>> 32));
		result = prime * result + ((command == null) ? 0 : command.hashCode());
		result = prime * result + (int) (cookie ^ (cookie >>> 32));
		result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
		result = prime * result + slotId;
		return result;
	}
    @Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		OFCounter other = (OFCounter) obj;
		if (byteValue != other.byteValue)
			return false;
		if (command != other.command)
			return false;
		if (cookie != other.cookie)
			return false;
		if (cookieMask != other.cookieMask)
			return false;
		if (slotId != other.slotId)
			return false;
		return true;
	}


}
