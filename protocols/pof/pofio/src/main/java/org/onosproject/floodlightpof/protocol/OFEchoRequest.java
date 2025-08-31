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
import org.onosproject.floodlightpof.util.U16;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * Represents an ofp_echo_request message.
 *
 */

public class OFEchoRequest extends OFMessage {
    byte[] payload;

    public OFEchoRequest() {
        super();
        this.type = OFType.ECHO_REQUEST;
      
    }

    @Override
    public void readFrom(ChannelBuffer bb) {
    	int start=bb.readerIndex();
        super.readFrom(bb);
        int thisLen=bb.readerIndex()-start;
        int datalen = this.getLength() - thisLen;
        if (datalen > 0) {
            this.payload = new byte[datalen];
            bb.readBytes(payload);
        }
    }

    /**
     * @return the payload
     */
    public byte[] getPayload() {
        return payload;
    }

    /**
     * @param payload
     *            the payload to set
     */
    public void setPayload(byte[] payload) {
        this.payload = payload;
    }

    @Override
    public void writeTo(ChannelBuffer bb) {
    	int start=bb.writerIndex();
        super.writeTo(bb);
        if (payload != null) {
            bb.writeBytes(payload);
        }
        int msgLen=bb.writerIndex()-start;
        bb.setShort(start+2, msgLen);
    }
}
