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
import org.onosproject.ospf.controller.OspfLsaType;
import org.onosproject.ospf.exceptions.OspfErrorType;
import org.onosproject.ospf.exceptions.OspfParseException;
import org.onosproject.ospf.protocolV3.lsa.LsaHeaderV3;
import org.onosproject.ospf.protocolV3.util.OspfUtilV3;
import org.onosproject.ospf.protocolV3.lsa.subtypes.PrefixInformation;
import java.net.InetAddress;
import org.onlab.packet.Ip6Address;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Representation of a Summary LSA, fields and methods to access them.
 */
public class IntraAPLsas extends LsaHeaderV3 {
    /*
        0                   1                   2                   3
        0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |            LS age             |0|0|1|            9            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                        Link State ID                          |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     Advertising Router                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     LS sequence number                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |         LS checksum           |             length            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |            #prefixs           |       Referenced LS type      |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                   Referenced Link State ID                    |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                Referenced Advertising Router                  |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       | PrefixLength  |  PrefixOptions|            metric             |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Address  Prefix                         |
       |                              ...                              |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       | PrefixLength  |  PrefixOptions|            metric             |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Address  Prefix                         |
       |                              ...                              |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
     */
    private static final Logger log = LoggerFactory.getLogger(IntraAPLsas.class);
    public static final int MINIMUM_LENGTH = 12;
    private int prefixes;
    private int referencedLsType;
    private String referencedLinkStateId;
    private Ip4Address referencedAdvertisingRouter;
    private List<PrefixInformation> prexinfo = new ArrayList<PrefixInformation>();
  

    /**
     * Creates an instance of IntraAPLsas LSA.
     *
     * @param lsaHeader LSA header instance
     */
    public IntraAPLsas(LsaHeaderV3 lsaHeader) {
        populateHeader(lsaHeader);
    }

   
    public int getPrefixes() {
		return prefixes;
	}


	public void setPrefixes(int prefixes) {
		this.prefixes = prefixes;
	}


	public int getReferencedLsType() {
		return referencedLsType;
	}


	public void setReferencedLsType(int referencedLsType) {
		this.referencedLsType = referencedLsType;
	}


	public String getReferencedLinkStateId() {
		return referencedLinkStateId;
	}


	public void setReferencedLinkStateId(String referencedLinkStateId) {
		this.referencedLinkStateId = referencedLinkStateId;
	}


	public Ip4Address getReferencedAdvertisingRouter() {
		return referencedAdvertisingRouter;
	}


	public void setReferencedAdvertisingRouter(Ip4Address referencedAdvertisingRouter) {
		this.referencedAdvertisingRouter = referencedAdvertisingRouter;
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
     
        	this.setPrefixes(channelBuffer.readShort());
        	this.setReferencedLsType(channelBuffer.readShort());
        	byte[] tempByteArray = new byte[OspfUtilV3.FOUR_BYTES];
            channelBuffer.readBytes(tempByteArray, 0, OspfUtilV3.FOUR_BYTES);
        	this.setReferencedLinkStateId(Ip4Address.valueOf(tempByteArray).toString());
        	
            channelBuffer.readBytes(tempByteArray, 0, OspfUtilV3.FOUR_BYTES);
        	this.setReferencedAdvertisingRouter(Ip4Address.valueOf(tempByteArray));
        	
        	while (channelBuffer.readableBytes() >= OspfUtilV3.EIGHT_BYTES) {
        		PrefixInformation info = new PrefixInformation();
        		info.setPrefixLength(channelBuffer.readByte());
        		info.setPrefixOptions(channelBuffer.readByte());
        		info.setMetric(channelBuffer.readUnsignedShort());
        		int len;
        		if(info.getPrefixLength()%8==0) {
        			len = info.getPrefixLength()/8;
        		}else {
        			len = info.getPrefixLength()/8+1;
        		}
        		byte[] tempArray = new byte[OspfUtilV3.SIXTEEN_BYTES];
                channelBuffer.readBytes(tempArray, 0, len);
                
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
       	ts.append("IAPLsas:prefixes=");
       	ts.append(prefixes);
       	ts.append(";referencedLsType=");
       	ts.append(referencedLsType);
       	ts.append(";referencedLinkStateId=");
       	ts.append(referencedLinkStateId);
       	ts.append(";referencedAdvertisingRouter=");
       	ts.append(referencedAdvertisingRouter);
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
        IntraAPLsas that = (IntraAPLsas) o;
        return Objects.equal(prefixes, that.prefixes) &&
               Objects.equal(referencedLsType, that.referencedLsType)&&
               Objects.equal(referencedLinkStateId, that.referencedLinkStateId)&& 
               Objects.equal(referencedAdvertisingRouter, that.referencedAdvertisingRouter)&& 
               Objects.equal(prexinfo, that.prexinfo);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(prefixes, referencedLsType,referencedLinkStateId,referencedAdvertisingRouter,prexinfo);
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
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(this.getPrefixes())));
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(this.getReferencedLsType())));
            bodyLst.addAll(Bytes.asList(InetAddress.getByName(this.getReferencedLinkStateId()).getAddress()));
            bodyLst.addAll(Bytes.asList(this.getReferencedAdvertisingRouter().toOctets()));
    
            for (PrefixInformation info : prexinfo) {
            	bodyLst.add((byte) info.getPrefixLength());
            	bodyLst.add((byte) info.getPrefixOptions());
            	bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(info.getMetric())));       
                bodyLst.addAll(Bytes.asList(info.getAddressPrefix().toOctets()));             
            }
        } catch (Exception e) {
            log.error("Error::getLsrBodyAsByteArray {}", e.getMessage());
            return Bytes.toArray(bodyLst);
        }

        return Bytes.toArray(bodyLst);
    }
}