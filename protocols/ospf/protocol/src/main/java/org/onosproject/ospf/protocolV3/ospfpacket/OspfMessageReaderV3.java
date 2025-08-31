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

package org.onosproject.ospf.protocolV3.ospfpacket;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onlab.packet.Ip4Address;
import org.onosproject.ospf.controller.OspfMessage;
import org.onosproject.ospf.exceptions.OspfErrorType;
import org.onosproject.ospf.exceptions.OspfParseException;
import org.onosproject.ospf.protocolV3.ospfpacket.types.DdPacketV3;
import org.onosproject.ospf.protocolV3.ospfpacket.types.HelloPacketV3;
import org.onosproject.ospf.protocolV3.ospfpacket.types.LsAcknowledgeV3;
import org.onosproject.ospf.protocolV3.ospfpacket.types.LsRequestV3;
import org.onosproject.ospf.protocolV3.ospfpacket.types.LsUpdateV3;
import org.onosproject.ospf.protocolV3.util.OspfParametersV3;
import org.onosproject.ospf.protocolV3.util.OspfUtilV3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A message reader which reads OSPF messages from ChannelBuffer and converts to OspfMessage instances.
 */
public class OspfMessageReaderV3 {
    private static final Logger log = LoggerFactory.getLogger(OspfMessageReaderV3.class);

    /**
     * Reads and Converts the channel buffer to OspfMessage instance.
     *
     * @param channelBuffer channel buffer instance.
     * @return OSPF message instance.
     * @throws OspfParseException might throws exception while parsing buffer
     */
    public OspfMessage readFromBuffer(ChannelBuffer channelBuffer)
            throws OspfParseException {

        try {     	
            OspfPacketHeaderV3 ospfHeader = getOspfHeader(channelBuffer);
            OspfMessage ospfMessage = null;
            if(ospfHeader != null) {
            	switch (ospfHeader.ospfType()) {
                case OspfParametersV3.HELLO:
                    ospfMessage = new HelloPacketV3(ospfHeader);
                    break;
                case OspfParametersV3.DD:
                    ospfMessage = new DdPacketV3(ospfHeader);
                    break;
                case OspfParametersV3.LSREQUEST:
                    ospfMessage = new LsRequestV3(ospfHeader);
                    break;
                case OspfParametersV3.LSUPDATE:
                    ospfMessage = new LsUpdateV3(ospfHeader);
                    break;
                case OspfParametersV3.LSACK:
                    ospfMessage = new LsAcknowledgeV3(ospfHeader);
                    break;
                default:
                    log.info("Message Reader[Decoder] - Unknown LSA type..!!!");
                    break;
            	}

            }
            
            if (ospfMessage != null) {
                try {
                    log.info("{} Received::Message Length :: {} ", ospfMessage.ospfMessageType(),
                              ospfHeader.ospfPacLength());
                    if(ospfHeader.ospfPacLength() >= OspfUtilV3.OSPF_HEADER_LENGTH) {
                    	ospfMessage.readFrom(channelBuffer.readBytes(ospfHeader.ospfPacLength() - OspfUtilV3.OSPF_HEADER_LENGTH));
                    }else {
                    	log.error("ospfHeader.ospfPacLength() is wrong!");
                    }
                    
                } catch (Exception e) {
                    throw new OspfParseException(OspfErrorType.OSPF_MESSAGE_ERROR,
                                                 OspfErrorType.BAD_MESSAGE);
                }

            }

            return ospfMessage;
        } catch (Exception e) {
            throw new OspfParseException(OspfErrorType.OSPF_MESSAGE_ERROR,
                                         OspfErrorType.BAD_MESSAGE);
        }
    }

    /**
     * Gets the OSPF packet Header.
     *
     * @param channelBuffer channel buffer instance.
     * @return Ospf Header instance.
     */
    private OspfPacketHeaderV3 getOspfHeader(ChannelBuffer channelBuffer) {
        OspfPacketHeaderV3 ospfPacketHeader = new OspfPacketHeaderV3();

        // Determine OSPF version & Packet Type
        if(channelBuffer.readableBytes() >= OspfUtilV3.OSPF_HEADER_LENGTH) {
        	int version = channelBuffer.readByte(); //byte 1 is ospf version
            int packetType = channelBuffer.readByte(); //byte 2 is ospf packet type

            // byte 3 & 4 combine is packet length.
            int packetLength = channelBuffer.readUnsignedShort();

            byte[] tempByteArray = new byte[OspfUtilV3.FOUR_BYTES];
            channelBuffer.readBytes(tempByteArray, 0, OspfUtilV3.FOUR_BYTES);
            Ip4Address routerId = Ip4Address.valueOf(tempByteArray);

            channelBuffer.readBytes(tempByteArray, 0, OspfUtilV3.FOUR_BYTES);
            Ip4Address areaId = Ip4Address.valueOf(tempByteArray);

            int checkSum = channelBuffer.readUnsignedShort();
            int instanceId = channelBuffer.readUnsignedByte();
            channelBuffer.skipBytes(1);
           
            ospfPacketHeader.setOspfVer(version);
            ospfPacketHeader.setOspftype(packetType);
            ospfPacketHeader.setOspfPacLength(packetLength);
            ospfPacketHeader.setRouterId(routerId);
            ospfPacketHeader.setAreaId(areaId);
            ospfPacketHeader.setChecksum(checkSum);
            ospfPacketHeader.setInstanceId(instanceId);
        } else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
        return ospfPacketHeader;
    }
}