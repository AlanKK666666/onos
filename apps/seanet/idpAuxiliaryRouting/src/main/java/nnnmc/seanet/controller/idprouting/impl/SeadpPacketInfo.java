/*
 * Copyright 2014-present Open Networking Foundation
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

package nnnmc.seanet.controller.idprouting.impl;

import java.util.Arrays;

import org.onosproject.net.DeviceId;
import org.onosproject.net.packet.InboundPacket;

public class SeadpPacketInfo {

    public static final byte IS_USED = 1;
    public static final byte NOT_USED = 0;

    private byte isUsed = 0;
    private DeviceId deviceId = null;
    private int requestId = 0;
    // private short pktLen = 0;
    private InboundPacket pkt;
    private long timestamp = 0;
    private byte[] eid = new byte[Global.EID_LEN]; // 必填 20字节

    public SeadpPacketInfo() {
        this.timestamp = System.currentTimeMillis();
    }

    public void setIsUsed(byte isUsed) {
        this.isUsed = isUsed;
    }

    public byte getIsUsed() {
        return isUsed;
    }

    public void setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public int getRequestId() {
        return requestId;
    }

    // public void setPktLen(short pktLen) {
    // this.pktLen = pktLen;
    // }

    // public short getPktLen() {
    // return pktLen;
    // }

    public void setPkt(InboundPacket pkt) {
        this.pkt = pkt;
    }

    public InboundPacket getPkt() {
        return pkt;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setEid(byte[] eid) {
        this.eid = Arrays.copyOf(eid, Global.EID_LEN);
    }

    public byte[] getEid() {
        return eid;
    }

}
