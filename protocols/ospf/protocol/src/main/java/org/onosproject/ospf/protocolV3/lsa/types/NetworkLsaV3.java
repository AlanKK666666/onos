/*
 * Copyright 2016-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.onosproject.ospf.protocolV3.lsa.types;

import com.google.common.base.MoreObjects;
import com.google.common.base.Objects;
import com.google.common.primitives.Bytes;
import org.jboss.netty.buffer.ChannelBuffer;
import org.onlab.packet.Ip4Address;
import org.onosproject.ospf.exceptions.OspfErrorType;
import org.onosproject.ospf.exceptions.OspfParseException;
import org.onosproject.ospf.protocolV3.lsa.LsaHeaderV3;
import org.onosproject.ospf.protocolV3.util.OspfUtilV3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Representation of a Network LSA and fields and methods to access them.
 */
public class NetworkLsaV3 extends LsaHeaderV3 {

    /*
        0                   1                   2                   3
        0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |            LS age             |0|0|1|            2            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                        Link State ID                          |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     Advertising Router                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     LS sequence number                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |         LS checksum           |             length            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |         0              |                Options(21bit)        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                        Attached Router                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                              ...                              |
     */
    private static final Logger log = LoggerFactory.getLogger(NetworkLsaV3.class);
    public static final int MINIMUM_LENGTH = 4;
    private int options;
    private List<Ip4Address> attachedRouters = new ArrayList<>();

    /**
     * Creates an instance of Network LSA.
     */
    public NetworkLsaV3() {
    }

    /**
     * Creates an instance of Network LSA.
     *
     * @param lsaHeader lsa header instance.
     */
    public NetworkLsaV3(LsaHeaderV3 lsaHeader) {
        populateHeader(lsaHeader);
    }

    public int getOptions() {
		return options;
	}

	public void setOptions(int options) {
		this.options = options;
	}

	public List<Ip4Address> getAttachedRouters() {
		return attachedRouters;
	}

	public void setAttachedRouters(List<Ip4Address> attachedRouters) {
		this.attachedRouters = attachedRouters;
	}

	/**
     * Adds attached router to list.
     *
     * @param attachedRouter attached router ip address.
     */
    public void addAttachedRouter(Ip4Address attachedRouter) {
        attachedRouters.add(attachedRouter);
    }

   

    /**
     * Reads from channel buffer and populate instance.
     *
     * @param channelBuffer channel buffer instance
     * @throws OspfParseException might throws exception while parsing buffer
     */
    public void readFrom(ChannelBuffer channelBuffer) throws OspfParseException {

    	if(channelBuffer.readableBytes() >= MINIMUM_LENGTH) {
        	channelBuffer.skipBytes(1);
        	this.setOptions(channelBuffer.readUnsignedMedium());
            //add all the attached routers
            while (channelBuffer.readableBytes() > 0) {
            	byte[] tempByteArray = new byte[OspfUtilV3.FOUR_BYTES];
                channelBuffer.readBytes(tempByteArray, 0, OspfUtilV3.FOUR_BYTES);
                this.addAttachedRouter(Ip4Address.valueOf(tempByteArray));
            }
        } else {
        	log.error("ChannelBuffer readableBytes is wrong!");
        }
    }

    /**
     * Gets LSA as bytes.
     *
     * @return LSA as byte array
     * @throws OspfParseException might throws exception while parsing packet
     */
    public byte[] asBytes() throws OspfParseException {
        byte[] lsaMessage = null;

        byte[] lsaHeader = getLsaHeaderAsByteArray();
        byte[] lsaBody = getLsaBodyAsByteArray();
        lsaMessage = Bytes.concat(lsaHeader, lsaBody);

        return lsaMessage;
    }

    /**
     * Gets LSA body as byte array.
     *
     * @return LSA body as byte array
     * @throws OspfParseException might throws exception while parsing packet
     */
    public byte[] getLsaBodyAsByteArray() throws OspfParseException {
        List<Byte> bodyLst = new ArrayList<>();

        try {
        	bodyLst.add((byte) 0);
        	bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToThreeBytes(this.getOptions())));
            //add each attachedRouters details
            for (Ip4Address attachedRouter : attachedRouters) {
                //attached router
                bodyLst.addAll(Bytes.asList(attachedRouter.toOctets()));
            }
        } catch (Exception e) {
            log.error("Error::NetworkLSA::getLsrBodyAsByteArray {}", e.getMessage());
            throw new OspfParseException(OspfErrorType.OSPF_MESSAGE_ERROR, OspfErrorType.BAD_MESSAGE);
        }

        return Bytes.toArray(bodyLst);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        NetworkLsaV3 that = (NetworkLsaV3) o;
        return Objects.equal(options, that.options) &&
                Objects.equal(attachedRouters, that.attachedRouters);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(options, attachedRouters);
    }
    
    @Override
   	public String toString() {
       	StringBuffer ts = new StringBuffer();
       	ts.append("NetworkLsa:options=");
       	ts.append(options);
       	ts.append(";attachedRouters=");
       	ts.append(attachedRouters);
       	
        return ts.toString();
   	}
}