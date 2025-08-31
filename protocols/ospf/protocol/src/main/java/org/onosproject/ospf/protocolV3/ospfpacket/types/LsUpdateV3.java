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
import org.onosproject.ospf.controller.OspfV3Lsa;
import org.onosproject.ospf.exceptions.OspfErrorType;
import org.onosproject.ospf.exceptions.OspfParseException;
import org.onosproject.ospf.protocolV3.lsa.LsaHeaderV3;
import org.onosproject.ospf.protocolV3.lsa.types.IntraAPLsas;
import org.onosproject.ospf.protocolV3.lsa.types.LinkLsasV3;
import org.onosproject.ospf.protocolV3.lsa.types.NetworkLsaV3;
import org.onosproject.ospf.protocolV3.lsa.types.RouterLsaV3;
import org.onosproject.ospf.protocolV3.lsa.types.InterAPLsas;
import org.onosproject.ospf.protocolV3.ospfpacket.OspfPacketHeaderV3;
import org.onosproject.ospf.controller.OspfPacketType;
import org.onosproject.ospf.protocolV3.util.OspfParametersV3;
import org.onosproject.ospf.protocolV3.util.OspfUtilV3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Representation of an OSPF Link State Update packet.
 * Link State Update packets are OSPF packet type 4.  These packets
 * implement the flooding of LSAs.  Each Link State Update packet
 * carries a collection of LSAs one hop further from their origin.
 * Several LSAs may be included in a single packet.
 */
public class LsUpdateV3 extends OspfPacketHeaderV3 {
    /*
        0                   1                   2                   3
        0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |   Version #   |       4       |         Packet length         |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                          Router ID                            |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                           Area ID                             |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |           Checksum            |Instance ID(8bit)|      0      |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                            # LSAs                             |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
       |                                                               |
       +-                                                            +-+
       |                             LSAs                              |
       +-                                                            +-+
       |                              ...                              |
       +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
     */
    private static final Logger log = LoggerFactory.getLogger(LsUpdateV3.class);
    public static final int MINIMUM_LENGTH = 4;
    private int numberOfLsa;
    private List<OspfV3Lsa> lsaList = new LinkedList<>();

    /**
     * Creates an instance of Link State Update packet.
     */
    public LsUpdateV3() {
    }

    /**
     * Creates an instance of Link State Update packet.
     *
     * @param ospfHeader ospf header instance.
     */
    public LsUpdateV3(OspfPacketHeaderV3 ospfHeader) {
        populateHeader(ospfHeader);
    }

    /**
     * Gets the LSA list.
     *
     * @return list of LSA
     */
    public List getLsaList() {
        return lsaList;
    }

    /**
     * Adds the LSA to list.
     *
     * @param lsa LSA
     */
    public void addLsa(OspfV3Lsa lsa) {
        if (!lsaList.contains(lsa)) {
            lsaList.add(lsa);
        }
    }

    /**
     * Gets the number of LSA.
     *
     * @return number of LSA
     */
    public int noLsa() {
        return numberOfLsa;
    }

    /**
     * Sets number of LSA.
     *
     * @param numberOfLsa number of LSA
     */
    public void setNumberOfLsa(int numberOfLsa) {
        this.numberOfLsa = numberOfLsa;
    }


    @Override
    public OspfPacketType ospfMessageType() {
        return OspfPacketType.LSUPDATE;
    }

    @Override
    public void readFrom(ChannelBuffer channelBuffer) throws OspfParseException {
    	if(channelBuffer.readableBytes() >= MINIMUM_LENGTH) {
            //From header 4 bytes is number of lsa's
            this.setNumberOfLsa(channelBuffer.readInt());
            //get the remaining bytes represents Number of LSA's present. Add all the LSA's
            while (channelBuffer.readableBytes() > OspfUtilV3.LSA_HEADER_LENGTH) {

                LsaHeaderV3 header = OspfUtilV3.readLsaHeader(channelBuffer.readBytes(OspfUtilV3.LSA_HEADER_LENGTH));
                if(header != null) {
                    int lsaLength = header.lsPacketLen();
                    int lsType = header.lsType();
					if(lsaLength > OspfUtilV3.LSA_HEADER_LENGTH) {
	                    switch (lsType) {
                        case OspfParametersV3.ROUTER:
                            RouterLsaV3 routerLsa = new RouterLsaV3(header);
                            routerLsa.readFrom(channelBuffer.readBytes(lsaLength - OspfUtilV3.LSA_HEADER_LENGTH));
                            addLsa(routerLsa);
                            break;
                        case OspfParametersV3.NETWORK:
                            NetworkLsaV3 networkLsa = new NetworkLsaV3(header);
                            networkLsa.readFrom(channelBuffer.readBytes(lsaLength - OspfUtilV3.LSA_HEADER_LENGTH));
                            addLsa(networkLsa);
                            break;
                        case OspfParametersV3.INTER_AREA_PREFIX_LSAS:
                        	InterAPLsas interAPLsas = new InterAPLsas(header);
                        	interAPLsas.readFrom(channelBuffer.readBytes(lsaLength - OspfUtilV3.LSA_HEADER_LENGTH));
                            addLsa(interAPLsas);
                            break;
                        case OspfParametersV3.LINK_LSAS:
                        	LinkLsasV3 linklsa= new LinkLsasV3(header);
                        	linklsa.readFrom(channelBuffer.readBytes(lsaLength - OspfUtilV3.LSA_HEADER_LENGTH));
                            addLsa(linklsa);
                            break;
                        case OspfParametersV3.INTRA_AREA_PREFIX_LSAS:
                        	IntraAPLsas intraAPLsa = new IntraAPLsas(header);
                        	intraAPLsa.readFrom(channelBuffer.readBytes(lsaLength - OspfUtilV3.LSA_HEADER_LENGTH));
                            addLsa(intraAPLsa);
                            break;
                        default:
                            log.error("LSUpdate::readLsUpdateBody::UnKnown LS Type: {}", lsType);
                            break;
                    }
					}

                }

            }
        } else {
        	log.error("ChannelBuffer readableBytes is wrong!");
        }
    }

    @Override
    public byte[] asBytes() {
        byte[] lsuMessage = null;

        byte[] ospfHeader = getLsuHeaderAsByteArray();
        byte[] lsuBody = getLsuBodyAsByteArray();
        lsuMessage = Bytes.concat(ospfHeader, lsuBody);

        return lsuMessage;
    }

    /**
     * Gets lsu header.
     *
     * @return lsu header as byte array
     */
    public byte[] getLsuHeaderAsByteArray() {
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
            log.error("Error");

        }

        return Bytes.toArray(headerLst);
    }

    /**
     * Get lsu body as byte array.
     *
     * @return lsu body as byte array
     */
    public byte[] getLsuBodyAsByteArray() {
        List<Byte> bodyLst = new ArrayList<>();

        try {
            //add number of LSA's
            bodyLst.addAll(Bytes.asList(OspfUtilV3.convertToFourBytes(this.noLsa())));
            //for each type of LSA's from the list get lsa bytes
            for (OspfV3Lsa ospfLsa : lsaList) {
                //Check the type of lsa and build bytes accordingly
                switch (ospfLsa.getOspfV3LsaType().value()) {
                	case OspfParametersV3.ROUTER:
                		RouterLsaV3 routerLsa = (RouterLsaV3) ospfLsa;
                        bodyLst.addAll(Bytes.asList(routerLsa.asBytes()));
                        break;
                	case OspfParametersV3.NETWORK:
                        NetworkLsaV3 networkLsa = (NetworkLsaV3) ospfLsa;
                        bodyLst.addAll(Bytes.asList(networkLsa.asBytes()));
                        break;
                	case OspfParametersV3.INTER_AREA_PREFIX_LSAS:
                    	InterAPLsas interAPLsas = (InterAPLsas) ospfLsa;
                        bodyLst.addAll(Bytes.asList(interAPLsas.asBytes()));
                        break;
                	case OspfParametersV3.LINK_LSAS:
                    	LinkLsasV3 linklsa= (LinkLsasV3) ospfLsa;
                        bodyLst.addAll(Bytes.asList(linklsa.asBytes()));
                        break;
                	case OspfParametersV3.INTRA_AREA_PREFIX_LSAS:
                    	IntraAPLsas intraAPLsa = (IntraAPLsas) ospfLsa;
                        bodyLst.addAll(Bytes.asList(intraAPLsa.asBytes()));
                        break;
                    
                    default:
                        log.error("LSUpdate::getLsuBodyAsByteArray::UnKnown ospfLsa: {}", ospfLsa);
                        break;
                }
            }

        } catch (Exception e) {
            log.debug("Error::getLsuBodyAsByteArray {}", e.getMessage());
            return Bytes.toArray(bodyLst);
        }

        return Bytes.toArray(bodyLst);
    }

    
    @Override
	public String toString() {
    	StringBuffer ts = new StringBuffer();
    	String string = super.toString();		
    	ts.append(string);
    	ts.append(";LsUpdate:numberOfLsa=");
    	ts.append(numberOfLsa);
    	ts.append(";lsaList=");
    	ts.append(lsaList);
        return ts.toString();
	}
}