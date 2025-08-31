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
import java.util.concurrent.atomic.AtomicInteger;

public class ResolveReq {

    private static AtomicInteger reqIdGen = new AtomicInteger(0);

    // request
    private byte type = 0; // 13:RESOLVE_REQ
    private byte remote = 0; // 0：普通，结果仅EID/NA记录
    private byte queryType = 0; // 0：EID查IP
    private short length = 0;
    private int requestId = 0; // 请求ID
    private byte[] eid = new byte[Global.EID_LEN]; // 必填 20字节
    private byte[] cid = new byte[Global.CID_LEN]; // 必填 32字节,暂时全0
    private int timestamp = 0;

    public ResolveReq() {
        if (reqIdGen.get() == Global.PKT_MAX) {
            reqIdGen.set(0);
        }

        this.requestId = reqIdGen.getAndIncrement();
    }

    public ResolveReq(byte type, byte[] eid, byte[] cid) {
        this.type = type;

        if (reqIdGen.get() == Global.PKT_MAX) {
            reqIdGen.set(0);
        }
        this.requestId = reqIdGen.getAndIncrement();

        this.eid = Arrays.copyOf(eid, Global.EID_LEN);
        this.cid = Arrays.copyOf(cid, Global.CID_LEN);
    }

    public void setType(byte type) {
        this.type = type;
    }

    public byte getType() {
        return type;
    }

    public void setRemote(byte remote) {
        this.remote = remote;
    }

    public byte getRemote() {
        return remote;
    }

    public void setQueryType(byte queryType) {
        this.queryType = queryType;
    }

    public byte getQueryType() {
        return queryType;
    }

    public void setLength(short length) {
        this.length = length;
    }

    public short getLength() {
        return length;
    }

    // public void setRequestId(int requestId) {
    // this.requestId = requestId;
    // }

    public int getRequestId() {
        return requestId;
    }

    // public void setTimestamp(int timestamp) {
    // this.timestamp = timestamp;
    // }

    public int getTimestamp() {
        return timestamp;
    }

    public void setEid(byte[] eid) {
        this.eid = Arrays.copyOf(eid, Global.EID_LEN);
    }

    public byte[] getEid() {
        return eid;
    }

    public void setCid(byte[] cid) {
        this.cid = Arrays.copyOf(cid, Global.CID_LEN);
    }

    public byte[] getCid() {
        return cid;
    }

}
