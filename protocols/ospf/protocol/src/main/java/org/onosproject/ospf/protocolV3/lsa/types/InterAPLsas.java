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
import org.onlab.packet.Ip6Address;
import org.onosproject.ospf.controller.OspfLsaType;
import org.onosproject.ospf.exceptions.OspfErrorType;
import org.onosproject.ospf.exceptions.OspfParseException;
import org.onosproject.ospf.protocolV3.lsa.LsaHeaderV3;
import org.onosproject.ospf.protocolV3.util.OspfUtilV3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Representation of a Summary LSA, fields and methods to access them.
 */
public class InterAPLsas extends LsaHeaderV3 {
    /*
        0                   1                   2                   3
        0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |            LS age             |0|0|1|            3            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                        Link State ID                          |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     Advertising Router                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     LS sequence number                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |         LS checksum           |             length            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |        0      |                   metric                      |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       | PrefixLength  |  PrefixOptions|              0                |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Address  Prefix                         |
       |                              ...                              |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
     */
    private static final Logger log = LoggerFactory.getLogger(InterAPLsas.class);
    public static final int MINIMUM_LENGTH = 12;
    private int metric;
    private int prefixLength;
    private int prefixOptions;
    private Ip6Address addressPrefix;
  

    /**
     * Creates an instance of InterAPLsas LSA.
     *
     * @param lsaHeader LSA header instance
     */
    public InterAPLsas(LsaHeaderV3 lsaHeader) {
        populateHeader(lsaHeader);
    }

   
  

	public int getMetric() {
		return metric;
	}




	public void setMetric(int metric) {
		this.metric = metric;
	}




	public int getPrefixLength() {
		return prefixLength;
	}




	public void setPrefixLength(int prefixLength) {
		this.prefixLength = prefixLength;
	}




	public int getPrefixOptions() {
		return prefixOptions;
	}




	public void setPrefixOptions(int prefixOptions) {
		this.prefixOptions = prefixOptions;
	}




	public Ip6Address getAddressPrefix() {
		return addressPrefix;
	}




	public void setAddressPrefix(Ip6Address addressPrefix) {
		this.addressPrefix = addressPrefix;
	}




	/**
     * Reads from channel buffer and populate instance.
     *
     * @param channelBuffer channelBuffer instance
     * @throws OspfParseException might throws exception while parsing buffer
     */
    public void readFrom(ChannelBuffer channelBuffer) throws OspfParseException {

    	if(channelBuffer.readableBytes() >= MINIMUM_LENGTH) {
        	channelBuffer.skipBytes(1);
        	this.setMetric(channelBuffer.readUnsignedMedium());
        	this.setPrefixLength(channelBuffer.readByte());
        	this.setPrefixOptions(channelBuffer.readByte());
        	channelBuffer.skipBytes(2);
        	int len;
    		if(this.getPrefixLength()%8==0) {
    			len = this.getPrefixLength()/8;
    		}else {
    			len = this.getPrefixLength()/8+1;
    		}
        	byte[] tempArray = new byte[OspfUtilV3.SIXTEEN_BYTES];
        	
            channelBuffer.readBytes(tempArray, 0, len);
            this.setAddressPrefix(Ip6Address.valueOf(tempArray));
        } else {
        	log.error("ChannelBuffer readableBytes is wrong!");
        }
    }
    
    @Override
   	public String toString() {
       	StringBuffer ts = new StringBuffer();
       	ts.append("InterAPLsas:metric=");
       	ts.append(metric);
       	ts.append(";prefixLength=");
       	ts.append(prefixLength);
       	ts.append(";prefixOptions=");
       	ts.append(prefixOptions);
       	ts.append(";addressPrefix=");
       	ts.append(addressPrefix);

        return ts.toString();
   	}

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        InterAPLsas that = (InterAPLsas) o;
        return Objects.equal(metric, that.metric) &&
               Objects.equal(prefixLength, that.prefixLength)&&
               Objects.equal(prefixOptions, that.prefixOptions)&& 
               Objects.equal(addressPrefix, that.addressPrefix);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(metric, prefixLength,prefixOptions,addressPrefix);
    }
    
    /**
     * Returns instance as bytes.
     *
     * @return instance as bytes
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
     * Gets the LSA body as bytes.
     *
     * @return LSA body as bytes
     */
    public byte[] getLsaBodyAsByteArray() {
        List<Byte> bodyLst = new ArrayList<>();

        try {
        	bodyLst.add((byte) 0);
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToThreeBytes(this.getMetric())));
            bodyLst.add((byte) this.getPrefixLength());
        	bodyLst.add((byte) this.getPrefixOptions());
        	bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(0)));
        	bodyLst.addAll(Bytes.asList(this.getAddressPrefix().toOctets()));
        } catch (Exception e) {
            log.error("Error::getLsrBodyAsByteArray {}", e.getMessage());
            return Bytes.toArray(bodyLst);
        }

        return Bytes.toArray(bodyLst);
    }
}