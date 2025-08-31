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
import org.onosproject.ospf.exceptions.OspfErrorType;
import org.onosproject.ospf.exceptions.OspfParseException;
import org.onosproject.ospf.protocolV3.lsa.LsaHeaderV3;
import org.onosproject.ospf.protocolV3.lsa.subtypes.OspfLsaLinkV3;
import org.onosproject.ospf.protocolV3.util.OspfUtilV3;
import org.onlab.packet.Ip4Address;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

/**
 * Representation of a Router LSA, and the fields and methods to access them.
 */
public class RouterLsaV3 extends LsaHeaderV3 {
    /*
        0                   1                   2                   3
        0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |            LS age             |0|0|1|            1            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                        Link State ID                          |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     Advertising Router                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     LS sequence number                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |         LS checksum           |             length            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |    0    |W|V|E|B|                 options                     |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |     Type      |        0      |            metric             |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Interface ID                            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Neighbor Interface ID                   |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Neighbor Router ID                      |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+      
       |                              ...                              |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |     Type      |        0      |            metric             |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Interface ID                            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Neighbor Interface ID                   |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                       Neighbor Router ID                      |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                              ...                              |
     */
    private static final Logger log = LoggerFactory.getLogger(RouterLsaV3.class);
    public static final int MINIMUM_LENGTH = 4;
    private boolean isWildcardMulticastReceiver;
    private boolean isVirtualEndPoint;
    private boolean isAsBoundaryRouter;
    private boolean isAreaBorderRouter;
    private int options;
    
    private List<OspfLsaLinkV3> routerLinks = new ArrayList<>();

    /**
     * Creates an instance of Router LSA.
     */
    public RouterLsaV3() {
    }

    /**
     * Creates an instance of Router LSA.
     *
     * @param lsaHeader lsa header instance
     */
    public RouterLsaV3(LsaHeaderV3 lsaHeader) {
        populateHeader(lsaHeader);
    }

    /**
     * Sets virtual endpoint or not.
     *
     * @param isVirtualEndPoint true or false
     */
    public void setVirtualEndPoint(boolean isVirtualEndPoint) {
        this.isVirtualEndPoint = isVirtualEndPoint;
    }

    /**
     * Sets if it is an AS boundary router or not.
     *
     * @param isAsBoundaryRouter true if AS boundary router else false
     */
    public void setAsBoundaryRouter(boolean isAsBoundaryRouter) {
        this.isAsBoundaryRouter = isAsBoundaryRouter;
    }

    /**
     * Sets whether it is an ABR or not.
     *
     * @param isAreaBorderRouter true if ABR else false
     */
    public void setAreaBorderRouter(boolean isAreaBorderRouter) {
        this.isAreaBorderRouter = isAreaBorderRouter;
    }



    public boolean isWildcardMulticastReceiver() {
		return isWildcardMulticastReceiver;
	}

	public void setWildcardMulticastReceiver(boolean isWildcardMulticastReceiver) {
		this.isWildcardMulticastReceiver = isWildcardMulticastReceiver;
	}

	/**
     * Adds router link.
     *
     * @param lsaLink LSA link
     */
    public void addRouterLink(OspfLsaLinkV3 lsaLink) {
        if (!this.routerLinks.contains(lsaLink)) {
            this.routerLinks.add(lsaLink);
        }
    }

    /**
     * Gets router link.
     *
     * @return routerLinks LSA link list
     */
    public List<OspfLsaLinkV3> routerLink() {
        return this.routerLinks;
    }
    

    public int options() {
		return options;
	}

	public void setOptions(int options) {
		this.options = options;
	}

	/**
     * Reads from channel buffer and populate this.
     *
     * @param channelBuffer channelBuffer instance.
     * @throws OspfParseException might throws exception while parsing buffer
     */
    public void readFrom(ChannelBuffer channelBuffer) throws OspfParseException {

    	if(channelBuffer.readableBytes() >= MINIMUM_LENGTH) {
            int veb = channelBuffer.readByte();
            //Convert the byte to veb bits
            this.setWildcardMulticastReceiver((((int)veb>>3) == 1) ? true : false);
            this.setVirtualEndPoint((((int)(veb>>2 & 0x0001)) == 1) ? true : false);
            this.setAsBoundaryRouter((((int)(veb>>1 & 0x0001)) == 1) ? true : false);
            this.setAreaBorderRouter((((int)(veb>>0 & 0x0001)) == 1) ? true : false);
            log.info("+++++++++++++++++++++++++++++++++++ veb = "+veb);
            log.info("+++++++++++++++++++++++++++++++++++ setWildcardMulticastReceiver = "+this.isWildcardMulticastReceiver);
            log.info("+++++++++++++++++++++++++++++++++++ setAsBoundaryRouter = "+this.isAsBoundaryRouter);
            log.info("+++++++++++++++++++++++++++++++++++ setAreaBorderRouter = "+this.isAreaBorderRouter);
            this.setOptions(channelBuffer.readMedium());
            while (channelBuffer.readableBytes() >= OspfUtilV3.SIXTEEN_BYTES) {
                OspfLsaLinkV3 ospfLsaLink = new OspfLsaLinkV3();
                ospfLsaLink.setLinkType(channelBuffer.readByte());
                channelBuffer.skipBytes(1);
                ospfLsaLink.setMetric(channelBuffer.readUnsignedShort());
                
                ospfLsaLink.setInterfaceId(channelBuffer.readInt());
               
                ospfLsaLink.setNeighborInterfaceId(channelBuffer.readInt());
                byte[] tempByteArray = new byte[OspfUtilV3.FOUR_BYTES];
                channelBuffer.readBytes(tempByteArray, 0, OspfUtilV3.FOUR_BYTES);
                ospfLsaLink.setNeighborRouterId(Ip4Address.valueOf(tempByteArray));
                //add the link
                this.addRouterLink(ospfLsaLink);
            }
        } else {
        	log.error("ChannelBuffer readableBytes is wrong!");
        }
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
        	int isWildcardMulticastReceiver = this.isWildcardMulticastReceiver ? 1 : 0;
            int isVirtualEndPointVal = this.isVirtualEndPoint ? 1 : 0;
            int isASBoundaryRouterVal = this.isAsBoundaryRouter ? 1 : 0;
            int isAreaBorderRouterVal = this.isAreaBorderRouter ? 1 : 0;

            StringBuilder sb = new StringBuilder();
            sb.append(Integer.toBinaryString(isWildcardMulticastReceiver));
            sb.append(Integer.toBinaryString(isVirtualEndPointVal));
            sb.append(Integer.toBinaryString(isASBoundaryRouterVal));
            sb.append(Integer.toBinaryString(isAreaBorderRouterVal));

            //added WVEB
            bodyLst.add((byte) Integer.parseInt(sb.toString(), 2));
            //second byte is 0.
            bodyLst.add((byte) 0);
            //Number of links
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToThreeBytes(this.options)));

            //add each link details
            for (OspfLsaLinkV3 lsaLink : routerLinks) {
            	bodyLst.add((byte) lsaLink.getLinkType());
            	bodyLst.add((byte) 0);
                bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(lsaLink.getMetric())));
                bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToFourBytes(lsaLink.getInterfaceId())));
                bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToFourBytes(lsaLink.getNeighborInterfaceId())));
                bodyLst.addAll(Bytes.asList(lsaLink.getNeighborRouterId().toOctets()));             
            }
        } catch (Exception e) {
            log.info("Error::getLsrBodyAsByteArray {}", e.getMessage());
            return Bytes.toArray(bodyLst);
        }

        return Bytes.toArray(bodyLst);
    }
   
    @Override
   	public String toString() {
       	StringBuffer ts = new StringBuffer();
       	ts.append("RouterLsa:isWildcardMulticastReceiver=");
       	ts.append(isWildcardMulticastReceiver);
       	ts.append(";isVirtualEndPoint=");
       	ts.append(isVirtualEndPoint);
       	ts.append(";isAsBoundaryRouter=");
       	ts.append(isAsBoundaryRouter);
       	ts.append(";isAreaBorderRouter=");
       	ts.append(isAreaBorderRouter);
       	ts.append(";options=");
       	ts.append(options);
       	ts.append(";routerLinks=");
       	ts.append(routerLinks);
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
        RouterLsaV3 that = (RouterLsaV3) o;
        return  Objects.equal(isWildcardMulticastReceiver, that.isWildcardMulticastReceiver) &&
        		Objects.equal(isVirtualEndPoint, that.isVirtualEndPoint) &&
                Objects.equal(isAsBoundaryRouter, that.isAsBoundaryRouter) &&
                Objects.equal(isAreaBorderRouter, that.isAreaBorderRouter) &&
                Objects.equal(options, that.options) &&
                Objects.equal(routerLinks, that.routerLinks);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(isWildcardMulticastReceiver,isVirtualEndPoint, isAsBoundaryRouter, isAreaBorderRouter,
        		options, routerLinks);
    }
}