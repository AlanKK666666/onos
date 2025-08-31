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
import org.onosproject.ospf.protocolV3.lsa.subtypes.PrefixInformation;
import java.net.InetAddress;
import org.onlab.packet.Ip6Prefix;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;

/**
 * Representation of a Summary LSA, fields and methods to access them.
 */
public class LinkLsasV3 extends LsaHeaderV3 {
    /*
        0                   1                   2                   3
        0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |            LS age             |0|0|0|            8            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                        Link State ID                          |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     Advertising Router                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     LS sequence number                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |         LS checksum           |             length            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |     Rtr Pri    |                  Options                     |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                                                               |
       |                    Link-local Interface Address               |
       |                                                               |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                            #prefixs                           |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       | PrefixLength  |  PrefixOptions|              0                |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Address  Prefix                         |
       |                              ...                              |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       | PrefixLength  |  PrefixOptions|              0                |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Address  Prefix                         |
       |                              ...                              |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
     */
    private static final Logger log = LoggerFactory.getLogger(LinkLsasV3.class);
    public static final int MINIMUM_LENGTH = 12;
    private int rtrPri;
    private int options;
    private Ip6Address linkLocalInterfaceAddress;
    private int prefixes;
    private List<PrefixInformation> prexinfo= new ArrayList<PrefixInformation>();
  
    public LinkLsasV3(LsaHeaderV3 lsaHeader) {
        populateHeader(lsaHeader);
    }

   
	
	public int getRtrPri() {
		return rtrPri;
	}



	public void setRtrPri(int rtrPri) {
		this.rtrPri = rtrPri;
	}



	public int getOptions() {
		return options;
	}



	public void setOptions(int options) {
		this.options = options;
	}



	public Ip6Address getLinkLocalInterfaceAddress() {
		return linkLocalInterfaceAddress;
	}



	public void setLinkLocalInterfaceAddress(Ip6Address linkLocalInterfaceAddress) {
		this.linkLocalInterfaceAddress = linkLocalInterfaceAddress;
	}



	public int getPrefixes() {
		return prefixes;
	}



	public void setPrefixes(int prefixes) {
		this.prefixes = prefixes;
	}



	public List<PrefixInformation> getPrexinfo() {
		return prexinfo;
	}



	public void setPrexinfo(List<PrefixInformation> prexinfo) {
		this.prexinfo = prexinfo;
	}



	public void addPrefixinfo(PrefixInformation info) {
        if (!this.prexinfo.contains(info)) {
            this.prexinfo.add(info);
        }
    }

	/**
     * Reads from channel buffer and populate instance.
     *
     * @param channelBuffer channelBuffer instance
     * @throws OspfParseException might throws exception while parsing buffer
     */
    public void readFrom(ChannelBuffer channelBuffer) throws OspfParseException {

    	if(channelBuffer.readableBytes() >= MINIMUM_LENGTH) {
        	
        	this.setRtrPri(channelBuffer.readByte());
        	this.setOptions(channelBuffer.readUnsignedMedium());
        	byte[] tempByteArray = new byte[OspfUtilV3.SIXTEEN_BYTES];
            channelBuffer.readBytes(tempByteArray, 0, OspfUtilV3.SIXTEEN_BYTES);
            this.setLinkLocalInterfaceAddress(Ip6Address.valueOf(tempByteArray));
            this.setPrefixes(channelBuffer.readInt());
           
        	while (channelBuffer.readableBytes() >= OspfUtilV3.EIGHT_BYTES) {
        		PrefixInformation info = new PrefixInformation();
        		info.setPrefixLength(channelBuffer.readByte());
        		info.setPrefixOptions(channelBuffer.readByte());
        		channelBuffer.skipBytes(2);
        		int len;
        		if(info.getPrefixLength()%8==0) {
        			len = info.getPrefixLength()/8;
        		}else {
        			len = info.getPrefixLength()/8+1;
        		}
        		byte[] tempArray = new byte[OspfUtilV3.SIXTEEN_BYTES];
                channelBuffer.readBytes(tempArray, 0, len);   
                log.info("+++++++++++++++++++++++++++ Ip6Address.valueOf(tempArray).link = "+Ip6Address.valueOf(tempArray));
                info.setAddressPrefix(Ip6Address.valueOf(tempArray));           
                addPrefixinfo(info);
            }
        	
        } else {
        	log.error("ChannelBuffer readableBytes is wrong!");
        }
    }
    
    
    @Override
   	public String toString() {
       	StringBuffer ts = new StringBuffer();
       	ts.append("LinkLsas:rtrPri=");
       	ts.append(rtrPri);
       	ts.append(";options=");
       	ts.append(options);
       	ts.append(";linkLocalInterfaceAddress=");
       	ts.append(linkLocalInterfaceAddress);
       	ts.append(";prefixes=");
       	ts.append(prefixes);
       	ts.append(";prexinfo=");
       	ts.append(prexinfo);
       	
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
        LinkLsasV3 that = (LinkLsasV3) o;
        return Objects.equal(prefixes, that.prefixes) &&
               Objects.equal(rtrPri, that.rtrPri)&&
               Objects.equal(options, that.options)&& 
               Objects.equal(linkLocalInterfaceAddress, that.linkLocalInterfaceAddress)&& 
               Objects.equal(prexinfo, that.prexinfo);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(prefixes, rtrPri,options,linkLocalInterfaceAddress,prexinfo);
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
        	
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(this.getRtrPri())));
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToThreeBytes(this.getOptions())));
            bodyLst.addAll(Bytes.asList(this.getLinkLocalInterfaceAddress().toOctets()));
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToFourBytes(this.getPrefixes())));
            
            for (PrefixInformation info : prexinfo) {
            	bodyLst.add((byte) info.getPrefixLength());
            	bodyLst.add((byte) info.getPrefixOptions());
            	bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(0)));       
                bodyLst.addAll(Bytes.asList(info.getAddressPrefix().toOctets()));             
            }
        } catch (Exception e) {
            log.error("Error::getLsrBodyAsByteArray {}", e.getMessage());
            return Bytes.toArray(bodyLst);
        }

        return Bytes.toArray(bodyLst);
    }
}