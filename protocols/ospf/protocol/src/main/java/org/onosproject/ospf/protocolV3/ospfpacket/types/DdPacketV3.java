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
package org.onosproject.ospf.protocolV3.ospfpacket.types;

import com.google.common.base.MoreObjects;
import com.google.common.primitives.Bytes;
import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.ospf.exceptions.OspfErrorType;
import org.onosproject.ospf.exceptions.OspfParseException;
import org.onosproject.ospf.protocolV3.lsa.LsaHeaderV3;

import org.onosproject.ospf.protocolV3.ospfpacket.OspfPacketHeaderV3;

import org.onosproject.ospf.controller.OspfPacketType;
import org.onosproject.ospf.protocolV3.util.OspfParametersV3;
import org.onosproject.ospf.protocolV3.util.OspfUtilV3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Representation of an OSPF Database Description packet.
 * Database Description packets are OSPF packet type 2.
 * These packets are exchanged when an adjacency is being initialized.
 * They describe the contents of the link-state database.
 */
public class DdPacketV3 extends OspfPacketHeaderV3 {

    /*
        0                   1                   2                   3
        0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |   Version #   |       2       |         Packet length         |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                          Router ID                            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                           Area ID                             |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |           Checksum            |Instance ID(8bit)|      0      |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |       0     |               Options(24bit)                    |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |         Interface MTU         |       0      |0|0|0|0|0|I|M|MS|
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                     DD sequence number                        |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                                                               |
       +-                                                             -+
       |                                                               |
       +-                      List of LSA Header                     -+
       |                                                               |
       +-                                                             -+
       |                                                               |
       +-                                                             -+
       |                                                               |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                              ...                              |
     */
    private static final Logger log = LoggerFactory.getLogger(DdPacketV3.class);
    public static final int MINIMUM_LENGTH = 12;
    private int options;
    private int imtu;   
    private int ims; // initialize , more but / master slave bit
    private int isMaster;
    private int isInitialize;
    private int isMore;
    private long sequenceNo;
    private List<LsaHeaderV3> lsaHeaderList = new ArrayList<>();
    private boolean isOpaqueCapable;

    /**
     * Creates an instance of DD packet.
     */
    public DdPacketV3() {
    }

    /**
     * Creates an instance of DD packet.
     *
     * @param ospfHeader OSPF header instance
     */
    public DdPacketV3(OspfPacketHeaderV3 ospfHeader) {
        populateHeader(ospfHeader);
    }

    /**
     * Gets is opaque capable or not.
     *
     * @return true if opaque capable else false
     */
    public boolean isOpaqueCapable() {
        return isOpaqueCapable;
    }

    /**
     * Sets is opaque capable or not.
     *
     * @param isOpaqueCapable true or false
     */
    public void setIsOpaqueCapable(boolean isOpaqueCapable) {
        this.isOpaqueCapable = isOpaqueCapable;
    }

    /**
     * Gets IMS value.
     *
     * @return IMS bits as an int value
     */
    public int ims() {
        return ims;
    }

    /**
     * Sets IMS value.
     *
     * @param ims IMS value
     */
    public void setIms(int ims) {
        this.ims = ims;
    }

    /**
     * Gets master bit value.
     *
     * @return 1 if master else 0
     */
    public int isMaster() {
        return isMaster;
    }

    /**
     * Sets master value.
     *
     * @param isMaster 1 represents master
     */
    public void setIsMaster(int isMaster) {
        this.isMaster = isMaster;
    }

    /**
     * Gets Initialize bit value.
     *
     * @return 1 if initialize else 0
     */
    public int isInitialize() {
        return isInitialize;
    }

    /**
     * Sets initialize value.
     *
     * @param isInitialize 1 is initialize else 0
     */
    public void setIsInitialize(int isInitialize) {
        this.isInitialize = isInitialize;
    }

    /**
     * Gets is more bit set or not.
     *
     * @return 1 if more set else 0
     */
    public int isMore() {
        return isMore;
    }

    /**
     * Sets more bit value to 0 or 1.
     *
     * @param isMore 1 if more set else 0
     */
    public void setIsMore(int isMore) {
        this.isMore = isMore;
    }


    /**
     * Gets IMTU value.
     *
     * @return IMTU value
     */
    public int imtu() {
        return imtu;
    }

    /**
     * Sets IMTU value.
     *
     * @param imtu value
     */
    public void setImtu(int imtu) {
        this.imtu = imtu;
    }

    /**
     * Gets options value.
     *
     * @return options
     */
    public int options() {
        return options;
    }

    /**
     * Sets options value.
     *
     * @param options options value
     */
    public void setOptions(int options) {
        this.options = options;
    }

    /**
     * Gets sequence number.
     *
     * @return sequenceNo
     */
    public long sequenceNo() {
        return sequenceNo;
    }

    /**
     * Sets Sequence number.
     *
     * @param sequenceNo sequence number
     */
    public void setSequenceNo(long sequenceNo) {
        this.sequenceNo = sequenceNo;
    }

    /**
     * Gets LSA header list.
     *
     * @return LSA header
     */
    public List<LsaHeaderV3> getLsaHeaderList() {
        return lsaHeaderList;
    }

    /**
     * Adds LSA header to header list.
     *
     * @param lsaHeader lsa header instance
     */
    public void addLsaHeader(LsaHeaderV3 lsaHeader) {

        if (!lsaHeaderList.contains(lsaHeader)) {
            lsaHeaderList.add(lsaHeader);
        }
    }

    @Override
    public OspfPacketType ospfMessageType() {
        return OspfPacketType.DD;
    }

    @Override
    public void readFrom(ChannelBuffer channelBuffer) throws OspfParseException {

    	if(channelBuffer.readableBytes() >= MINIMUM_LENGTH) {
 
        	channelBuffer.skipBytes(1);
        	this.setOptions(channelBuffer.readUnsignedMedium());
            this.setImtu(channelBuffer.readUnsignedShort());
            channelBuffer.skipBytes(1);
            this.setIms(channelBuffer.readByte());
            
            this.setIsInitialize((this.ims() >> 2) & 0x0001);
            this.setIsMore((this.ims() >> 1) & 0x0001);         
            this.setIsMaster((this.ims() >> 0) & 0x0001);
            
            this.setSequenceNo(channelBuffer.readInt());

            //add all the LSA Headers - header is of 20 bytes
            if(channelBuffer.readableBytes() >= OspfUtilV3.LSA_HEADER_LENGTH) {
            	while (channelBuffer.readableBytes() >= OspfUtilV3.LSA_HEADER_LENGTH) {
                    LsaHeaderV3 header = OspfUtilV3.readLsaHeader(channelBuffer.readBytes(OspfUtilV3.LSA_HEADER_LENGTH));
                    //add the LSAHeader to DDPacket
                    addLsaHeader(header);
                }
            }
            
            

        } else {
            log.error("ChannelBuffer readableBytes is wrong!");
        }
    }

    @Override
    public byte[] asBytes() {

        byte[] ddMessage = null;

        byte[] ddHeader = getDdHeaderAsByteArray();
        byte[] ddBody = getDdBodyAsByteArray();
        ddMessage = Bytes.concat(ddHeader, ddBody);

        return ddMessage;
    }

    /**
     * Gets DD Header as byte array.
     *
     * @return dd header as byte array.
     */
    public byte[] getDdHeaderAsByteArray() {
        List<Byte> headerLst = new ArrayList<>();

        try {
            headerLst.add((byte) this.ospfVersion());
            headerLst.add((byte) this.ospfType());
            headerLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(this.ospfPacLength())));
            headerLst.addAll(Bytes.asList(this.routerId().toOctets()));
            headerLst.addAll(Bytes.asList(this.areaId().toOctets()));
            headerLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(this.checksum())));
            headerLst.add((byte) this.instanceId());
            headerLst.add((byte) 0);
        } catch (Exception e) {
            log.info("Error");

        }

        return Bytes.toArray(headerLst);
    }

    
    public byte[] getDdBodyAsByteArray() {
        List<Byte> bodyLst = new ArrayList<>();

        try {
        	bodyLst.add((byte) 0);
        	bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToThreeBytes(this.options())));
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToTwoBytes(this.imtu())));
            StringBuilder sb = new StringBuilder();
            sb.append(this.isInitialize());
            sb.append(this.isMore());
            sb.append(this.isMaster());

            bodyLst.add((byte) Integer.parseInt(sb.toString(), 2));
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToFourBytes(this.sequenceNo()))); // passing long value

            for (LsaHeaderV3 lsaHeader : lsaHeaderList) {              
                  bodyLst.addAll(Bytes.asList(lsaHeader.getLsaHeaderAsByteArray()));
            }
        } catch (Exception e) {
            log.error("Error::getLsrBodyAsByteArray {}", e.getMessage());
            return Bytes.toArray(bodyLst);
        }

        return Bytes.toArray(bodyLst);
    }    
    
    @Override
	public String toString() {
    	StringBuffer ts = new StringBuffer();
    	String string = super.toString();		
    	ts.append(string);
    	ts.append(";DdPacket:options=");
    	ts.append(options);
    	ts.append(";imtu=");
    	ts.append(imtu);
    	ts.append(";ims=");
    	ts.append(ims);
    	ts.append(";isMaster=");
    	ts.append(isMaster);
    	ts.append(";isInitialize=");
    	ts.append(isInitialize);
    	ts.append(";isMore=");
    	ts.append(isMore);
    	ts.append(";sequenceNo=");
    	ts.append(sequenceNo);
    	ts.append(";lsaHeaderList=");
    	ts.append(lsaHeaderList);
        return ts.toString();
	}
}