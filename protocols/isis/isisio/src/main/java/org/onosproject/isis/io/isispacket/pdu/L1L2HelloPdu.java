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

package org.onosproject.isis.io.isispacket.pdu;

import com.google.common.base.MoreObjects;
import com.google.common.base.Objects;
import com.google.common.primitives.Bytes;
import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.isis.io.isispacket.IsisHeader;
import org.onosproject.isis.io.isispacket.tlv.IsisTlv;
import org.onosproject.isis.io.isispacket.tlv.TlvFinder;
import org.onosproject.isis.io.isispacket.tlv.TlvHeader;
import org.onosproject.isis.io.isispacket.tlv.TlvType;
import org.onosproject.isis.io.isispacket.tlv.TlvsToBytes;
import org.onosproject.isis.io.util.IsisUtil;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.MacAddress;
import org.onosproject.isis.controller.IsisInterfaceState;
import org.onosproject.isis.io.isispacket.tlv.AdjacencyStateTlv;
import org.onosproject.isis.io.isispacket.tlv.AreaAddressTlv;
import org.onosproject.isis.io.isispacket.tlv.IpInterfaceAddressTlv;
import org.onosproject.isis.io.isispacket.tlv.Ipv6InterfaceAddressTlv;
import org.onosproject.isis.io.isispacket.tlv.IsisNeighborTlv;

import java.util.ArrayList;
import java.util.List;

//继承HelloPdu

/**
 * Representation of L1L2 hello PDU.
 */
public class L1L2HelloPdu extends HelloPdu {

    /*
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |             Intra-domain Routing Protocol  Discriminator       |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                          Length Indicator                     |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                           Version/Protocol ID Extension       |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                           ID Length                           |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |     R     |     R     |    R      |       PDU Type            |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                             Version                           |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                             Reserved                          |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                     Maximum area address                      |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                          Circuit Type                         |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                          Source ID                            |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                          Holding Time                         |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                          PDU Length                           |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                          PDU Length                           |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |    R     |                   Priority                         |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                             LAN ID                            |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
        |                      Variable Lengths Fields                  |
        +-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+

        Hello Message Format
        REFERENCE : ISO/IEC 10589
    */
    
    private byte priority;
    private String lanId;

    /**
     * Parametrized constructor.
     *
     * @param isisHeader ISIs header
     */
    public L1L2HelloPdu(IsisHeader isisHeader) {
        populateHeader(isisHeader);
    }

    public byte getPriority() {
        return priority;
    }

    public void setPriority(byte priority) {
        this.priority = priority;
    }

    public String getLanId() {
        return lanId;
    }

    public void setLanId(String lanId) {
        this.lanId = lanId;
    }

    
    
    /**
     * Returns the list of neighbor list.
     *
     * @return macAddresses list of neighbor MAC address
     */
    public List<MacAddress> neighborList() {
        List<MacAddress> macAddresses = null;
        for (IsisTlv tlv : this.getisisTlvList()) {
            if (tlv instanceof IsisNeighborTlv) {
                macAddresses = ((IsisNeighborTlv) tlv).neighbor();
            }
        }
        return macAddresses;
    }

    @Override
    public void readFrom(ChannelBuffer channelBuffer) {
        //ensure the header data is readable
        if(channelBuffer.readableBytes() >= 19)
        {
            this.setCircuitType(channelBuffer.readByte());
            //sorce id
            byte[] tempByteArray = new byte[IsisUtil.ID_SIX_BYTES];
            channelBuffer.readBytes(tempByteArray, 0, IsisUtil.ID_SIX_BYTES);
            this.setSourceId(IsisUtil.systemId(tempByteArray));
    
            this.setHoldingTime(channelBuffer.readShort());
            this.setPduLength(channelBuffer.readShort());
            this.setPriority(channelBuffer.readByte());
            //landid  id + 1 value
            tempByteArray = new byte[IsisUtil.ID_PLUS_ONE_BYTE];
            channelBuffer.readBytes(tempByteArray, 0, IsisUtil.ID_PLUS_ONE_BYTE);
            this.setLanId(IsisUtil.systemIdPlus(tempByteArray));
        }

        //tlv here 
        //Tlv头部的type和length值一共2bytes
        while (channelBuffer.readableBytes() > 2) {
            TlvHeader tlvHeader = new TlvHeader();
            tlvHeader.setTlvType(channelBuffer.readUnsignedByte());
            tlvHeader.setTlvLength(channelBuffer.readUnsignedByte());
            TlvType tlvType = TlvType.get(tlvHeader.tlvType());
            //判断Tlv类型非空并且所对应的Tlv有可读数据
            if (tlvType != null  && channelBuffer.readableBytes() >= tlvHeader.tlvLength()) {
                IsisTlv tlv = TlvFinder.findTlv(tlvHeader, channelBuffer.readBytes(tlvHeader.tlvLength()));
                if (tlv != null) {
                    this.isisTlvList.add(tlv);
                }
            } else {
                channelBuffer.readBytes(tlvHeader.tlvLength());
            }
        }
    }

    @Override
    public byte[] asBytes() {
        byte[] helloMessage = null;
        byte[] helloHeader = l1l2IsisPduHeader();
        byte[] helloBody = l1l2HelloPduBody();
        helloMessage = Bytes.concat(helloHeader, helloBody);
        return helloMessage;
    }

    /**
     * Parse the ISIS L1L2 PDU header.
     *
     * @return ISIS L1L2 PDU header
     */
    public byte[] l1l2IsisPduHeader() {
        List<Byte> headerLst = new ArrayList<>();
        headerLst.add(this.irpDiscriminator());
        headerLst.add((byte) IsisUtil.getPduHeaderLength(this.pduType()));
        headerLst.add(this.version());
        headerLst.add(this.idLength());
        headerLst.add((byte) this.pduType());
        headerLst.add(this.version2());
        headerLst.add(this.reserved());
        headerLst.add(this.maximumAreaAddresses());
        return Bytes.toArray(headerLst);
    }

    /**
     * Parse the ISIS L1L2 PDU body.
     *
     * @return ISIS L1L2 PDU body
     */
    public byte[] l1l2HelloPduBody() {
        List<Byte> bodyLst = new ArrayList<>();

        bodyLst.add(this.circuitType());
        bodyLst.addAll(IsisUtil.sourceAndLanIdToBytes(this.sourceId()));
        bodyLst.addAll(Bytes.asList(IsisUtil.convertToTwoBytes(this.holdingTime())));
        bodyLst.addAll(Bytes.asList(IsisUtil.convertToTwoBytes(this.pduLength())));
        bodyLst.add(this.getPriority());
        bodyLst.addAll(IsisUtil.sourceAndLanIdToBytes(this.getLanId()));
        for (IsisTlv isisTlv : isisTlvList) {
            bodyLst.addAll(TlvsToBytes.tlvToBytes(isisTlv));
        }
        return Bytes.toArray(bodyLst);
    }

    @Override
    public String toString() {
        return MoreObjects.toStringHelper(getClass())
                .omitNullValues()
                .add("circuitType",this.circuitType())
                .add("sourceId",this.sourceId())
                .add("holdingTime",this.holdingTime())
                .add("pduLength",this.pduLength())
                .add("priority", priority)
                .add("lanId", lanId)
                .add("isisTlvList",isisTlvList)
                .toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        L1L2HelloPdu that = (L1L2HelloPdu) o;
        return Objects.equal(this.circuitType(), that.circuitType()) && Objects.equal(this.sourceId(), that.sourceId()) &&
        Objects.equal(this.holdingTime(), that.holdingTime()) && Objects.equal(this.pduLength(), that.pduLength()) &&
        Objects.equal(lanId, that.lanId) && Objects.equal(priority, that.priority);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.circuitType(), this.sourceId(), this.holdingTime(), this.pduLength(), priority, lanId, isisTlvList);
    }

}