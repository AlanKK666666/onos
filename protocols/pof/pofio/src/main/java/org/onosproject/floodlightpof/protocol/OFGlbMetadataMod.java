/**
*    Copyright (c) 2008 The Board of Trustees of The Leland Stanford Junior
*    University
*
*    Licensed under the Apache License, Version 2.0 (the "License"); you may
*    not use this file except in compliance with the License. You may obtain
*    a copy of the License at
*
*         http://www.apache.org/licenses/LICENSE-2.0
*
*    Unless required by applicable law or agreed to in writing, software
*    distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
*    WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
*    License for the specific language governing permissions and limitations
*    under the License.
**/

package org.onosproject.floodlightpof.protocol;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFInstructionModCommand;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFType;
import org.onosproject.floodlightpof.util.HexString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;



/**
 * Modified by Song Jian (jack.songjian@huawei.com), Huawei Technologies Co., Ltd.
 *      Modify the OFPFC_ command to enum
 *      Delete class member:
 *          actionFactory, match, bufferId, outPort, flags, actions
 *      Add class member:
 *          matchFieldNum, instructionNum, counterId, cookieMask, tableId,
 *          tableType, index(flowId), matchList, instructionList, instructionFactory
 *      Modify class member:
 *      Modify class member:
 *          short command is changed to byte command
 *
 *      Modify the set/get/writeTo/readFrom methods based on updated class member
 */

/**
 * Represents an ofp_flow_mod message.
 *
 */
public class OFGlbMetadataMod extends OFMessage implements Cloneable {
    public static final int MINIMUM_LENGTH = OFMessage.MINIMUM_LENGTH + 8;

    private static final Logger log = LoggerFactory.getLogger(OFGlbMetadataMod.class);
    protected short offset;
    protected short metadataLength;
    protected byte[] glbMetadata;


    public OFGlbMetadataMod() {
        super();
        this.type = OFType.GLB_METADATA_MOD;
    }

	public short getOffset() {
		return offset;
	}

	public void setOffset(short offset) {
		this.offset = offset;
	}

	public short getMetadataLength() {
		return metadataLength;
	}

	public void setMetadataLength(short metadataLength) {
		this.metadataLength = metadataLength;
	}

	public byte[] getGlbMetadata() {
		return glbMetadata;
	}

	public void setGlbMetadata(byte[] glbMetadata) {
		this.glbMetadata = glbMetadata;
	}

	@Override
    public void readFrom(ChannelBuffer data) {
        int start=data.readerIndex();
        if(data.readableBytes() >= MINIMUM_LENGTH) {
            super.readFrom(data);
            this.offset = data.readShort();
            this.metadataLength = data.readShort();
            data.skipBytes(4);
            int thisLen=data.readerIndex()-start;
            int len = this.getLength()-thisLen;
            if(len >= 0) {
                this.glbMetadata = new byte[len];
                data.readBytes(this.glbMetadata);
            }
        }else {
            log.error("ChannelBuffer readableBytes is wrong!");
        }
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        int start=data.writerIndex();
        super.writeTo(data);

        data.writeShort(offset);
        data.writeShort(metadataLength);
        data.writeZero(4);

        if(this.glbMetadata != null) {
            data.writeBytes(this.glbMetadata);
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    @Override
    public String toBytesString() {
        String string = super.toBytesString();
        StringBuffer ts = new StringBuffer();
        ts.append(string);
        ts.append(HexString.toHex(offset));
        ts.append(HexString.toHex(metadataLength));
        ts.append(HexString.byteZeroEnd(4));
        ts.append(HexString.toHex(glbMetadata));
        return ts.toString();
    }

    @Override
    public String toString() {
        StringBuffer ts = new StringBuffer();
        ts.append("OFGlbMetadataMod:offset=");
        ts.append(offset);
        ts.append(";cookieMask=");
        ts.append(metadataLength);
        ts.append(";glbMetadata=");
        ts.append(glbMetadata);
        ts.append(";command=");
        return ts.toString();
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = super.hashCode();
        result = prime * result + offset;
        result = prime * result + metadataLength;
        result = prime * result + Arrays.hashCode(glbMetadata);
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!super.equals(obj))
            return false;
        if (getClass() != obj.getClass())
            return false;
        OFGlbMetadataMod other = (OFGlbMetadataMod) obj;
        if (offset != other.offset)
            return false;
        if (metadataLength != other.metadataLength)
            return false;
        if (!Arrays.equals(glbMetadata, other.glbMetadata))
            return false;

        return true;
    }


}
