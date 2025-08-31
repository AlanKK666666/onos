/**
 * Copyright (c) 2012, 2013, Huawei Technologies Co., Ltd.
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package org.onosproject.floodlightpof.protocol.instruction;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.String2Bytes;
import org.onosproject.floodlightpof.util.HexString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Set field value using {@link #fieldSetting} (value/mask).
 *
 */
public class OFInstructionSetField extends OFInstruction {

    private static final Logger log = LoggerFactory.getLogger(OFInstructionSetField.class);
    public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 8;
    protected OFMatch20 metadata;
    protected byte valueType;
    protected byte[] value;
    protected OFMatch20 field;

    public OFInstructionSetField() {
        super.setType(OFInstructionType.SET_FIELD);
        super.setLength((short) MINIMUM_LENGTH);
    }
   
    public OFInstructionSetField(OFMatch20 metadata, String value) {
        this();
        this.setValueType(OFGlobal.FROM_VALUE);
        this.setMetadata(metadata);

            if (value == null || value.equals("") || value.length()%2>0) {
                log.error("value == null or value's length is odd");
            }
            
            byte[] tmpValue = String2Bytes.hexStringToBytes(value);
           
            if((metadata.getOffset()+metadata.getLength())%8>0) {
                if((metadata.getOffset()%8 + metadata.getLength())/8+1!=tmpValue.length) {
                    log.warn("value's length error");
                }

            }else {
                if((metadata.getOffset()%8+metadata.getLength())/8!=tmpValue.length) {
                    log.warn("value's length error");
                }

            }
//            int start=metadata.getOffset()%8;
//            if(start != 0) {
//            	for(int i=0;i<start;i++) {
//                	if(((tmpValue[0]>>(7-i))&0x01) >0) {
//                		log.error("value error");
//                	}
//
//                }
//            }
//
//            start=(metadata.getLength()+metadata.getOffset())%8;
//            if(start != 0) {
//            	for(int i=start;i<8;i++) {
//                	if(((tmpValue[tmpValue.length-1]>>(7-i))&0x01) >0) {
//                		log.error("value2 error");
//                	}
//
//                }
//            }
            
            this.setValue(tmpValue);
            this.setLength((short)(OFInstruction.MINIMUM_LENGTH + 16 + tmpValue.length));
    }
    
    public OFInstructionSetField(OFMatch20 metadata, OFMatch20 field) {
        this();
        this.setValueType(OFGlobal.FROM_FIELD);
        this.setMetadata(metadata);

        if(metadata.getLength() != field.getLength()) {
            log.error("length error");
        }
        this.setField(field);
    }


    //-----------------random----------------------------
    public OFInstructionSetField(OFMatch20 metadata, String value, boolean isRandom) {
        this();
        if(isRandom){
            this.setValueType(OFGlobal.FROM_RANDOM_VALUE);
        }else{
            this.setValueType(OFGlobal.FROM_VALUE);
        }

        this.setMetadata(metadata);

        if (value == null || value.equals("") || value.length()%2>0) {
            log.error("value == null or value's length is odd");
        }

        byte[] tmpValue = String2Bytes.hexStringToBytes(value);

        if((metadata.getOffset()+metadata.getLength())%8>0) {
            if((metadata.getOffset()%8 + metadata.getLength())/8+1!=tmpValue.length) {
                log.warn("value's length error");
            }

        }else {
            if((metadata.getOffset()%8+metadata.getLength())/8!=tmpValue.length) {
                log.warn("value's length error");
            }

        }

        this.setValue(tmpValue);
        this.setLength((short)(OFInstruction.MINIMUM_LENGTH + 16 + tmpValue.length));
    }

    public OFInstructionSetField(OFMatch20 metadata, OFMatch20 field, boolean isRandom) {
        this();
        if(isRandom){
            this.setValueType(OFGlobal.FROM_RANDOM_FILED);
        }else{
            this.setValueType(OFGlobal.FROM_FIELD);
        }
        this.setMetadata(metadata);

        if(metadata.getLength() != field.getLength()) {
            log.error("length error");
        }
        this.setField(field);
    }

  //------------------------------------------ 时间戳适配-------------------------------
  public OFInstructionSetField(OFMatch20 metadata) {
      this();
      this.setValueType(OFGlobal.FROM_TIMESTAMP);
      this.setMetadata(metadata);

  }

    public byte getValueType() {
        return valueType;
    }

    public void setValueType(byte valueType) {
        this.valueType = valueType;
    }

    public byte[] getValue() {
        return value;
    }

    public void setValue(byte[] value) {
        this.value = checkNotNull(value);
        this.setLength((short)(OFInstruction.MINIMUM_LENGTH + 16 + value.length));
    }

    public OFMatch20 getField() {
        return field;
    }

    public void setField(OFMatch20 field) {
        this.field = checkNotNull(field);
    }

    public OFMatch20 getMetadata() {
        return metadata;
    }

    public void setMetadata(OFMatch20 metadata) {
        this.metadata = checkNotNull(metadata);
    }

    @Override
    public void readFrom(ChannelBuffer data) {
        if(data.readableBytes() >= MINIMUM_LENGTH) {
            int start=data.readerIndex();
            super.readFrom(data);
            metadata = new OFMatch20();
            metadata.readFrom(data);
            this.valueType = data.readByte();
            data.readBytes(7);
            if((this.valueType == OFGlobal.FROM_VALUE) || (this.valueType == OFGlobal.FROM_RANDOM_VALUE)) {
                int thisLen=data.readerIndex()-start;
                int len = this.getLength()-thisLen;
                if(len >= 0) {
                    value = new byte[len];
                    data.readBytes(value);
                }else {
                    log.error("Value's length is wrong");
                }

            }else if((this.valueType == OFGlobal.FROM_FIELD) || (this.valueType == OFGlobal.FROM_RANDOM_FILED)){
                field = new OFMatch20();
                field.readFrom(data);
            }
        }else {
            log.error("ChannelBuffer readableBytes is wrong!");
        }

        
    }
  
    @Override
    public void writeTo(ChannelBuffer data) {
        int start=data.writerIndex();
        super.writeTo(data);
        metadata.writeTo(data);
        data.writeByte(this.valueType);
        data.writeZero(7);
        if((this.valueType == OFGlobal.FROM_VALUE) || (this.valueType == OFGlobal.FROM_RANDOM_VALUE) && (value!=null)) {
            data.writeBytes(value);

        }else if((this.valueType == OFGlobal.FROM_FIELD) || (this.valueType == OFGlobal.FROM_RANDOM_FILED)) {
            field.writeTo(data);
        }

        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    @Override
    public String toBytesString() {
        String string = super.toBytesString();
        StringBuffer ts = new StringBuffer();
        ts.append(string);
        ts.append(metadata.toBytesString());
        ts.append(HexString.toHex(valueType));

        ts.append(HexString.toHex((int)0));
        ts.append(HexString.toHex((short)0));
        ts.append(HexString.toHex((byte)0));

        if(valueType == OFGlobal.FROM_VALUE) {
            ts.append(HexString.toHex(value));

        }else if(valueType == OFGlobal.FROM_FIELD) {
             ts.append(field.toBytesString());
        }else if(valueType == OFGlobal.FROM_RANDOM_VALUE) {
            ts.append(HexString.toHex(value));
        }
        return ts.toString();
    }

    @Override
    public String toString() {
        StringBuffer builder = new StringBuffer();    	
        builder.append("OFInstructionSetField [metadata=");
        builder.append(metadata);
        builder.append(", valueType=");
        builder.append(valueType);
        builder.append(", value=");
        builder.append(Arrays.toString(value));
        builder.append(", field=");
        builder.append(field);
        builder.append("]");
        return builder.toString();
    }


    @Override
    public int hashCode() {
        final int prime = 31;
        int result = super.hashCode();
        result = prime * result + ((field == null) ? 0 : field.hashCode());
        result = prime * result + ((metadata == null) ? 0 : metadata.hashCode());
        result = prime * result + Arrays.hashCode(value);
        result = prime * result + valueType;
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
        OFInstructionSetField other = (OFInstructionSetField) obj;

        if (metadata == null) {
            if (other.metadata != null)
                return false;
        } else if (!metadata.equals(other.metadata))
            return false;
        if (valueType != other.valueType)
            return false;
        if (!Arrays.equals(value, other.value))
            return false;
        if (field == null) {
            if (other.field != null)
                return false;
        } else if (!field.equals(other.field))
            return false;

        return true;
    }

    @Override
    public OFInstructionSetField clone() throws CloneNotSupportedException {
        OFInstructionSetField action = (OFInstructionSetField) super.clone();
        if(valueType ==1) {
            if (null != field) {
                action.setField(field.clone());
            }
        }
        
        return action;
    }
}
