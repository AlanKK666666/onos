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

package org.onosproject.floodlightpof.protocol;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.util.HexString;

import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.String2Bytes;

import java.util.Arrays;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sun.source.util.TreePathScanner;

/**
 * Represents an ofp_matchX_msg.
 * <p>
 * OFMatchX is a {@link OFMatch20} with value/mask. <br>
 * Value with mask presents an exact value. value and make
 * are byte[] array stream, e.g. a ip prefix (192.168.*.*)
 * in LPM table should presents as value=c0a8 and mask=ffff,
 * OFMatchX.writeTo() method will add the '0's tail.
 *
 *
 */
public class OFMatchX implements Cloneable {
	
	private static final Logger log = LoggerFactory.getLogger(OFMatchX.class);
//    public static final int MINIMUM_LENGTH = 8 + OFGlobal
//            .OFP_MAX_FIELD_LENGTH_IN_BYTE + OFGlobal.OFP_MAX_FIELD_LENGTH_IN_BYTE;
	public static final int MINIMUM_LENGTH = 8;

    protected String fieldName;
    protected short fieldId;
    protected short offset;   
    protected short length;  

    protected byte[] value;
    protected byte[] mask;
    protected String valueString;
    protected String maskString;

    public OFMatchX(){}
  
    
    
    public OFMatchX(String fieldName,int fieldId,int offset,int length,String value,String mask) {
    	this.setFieldName(fieldName);
    	this.setFieldId((short)fieldId);
            if (value == null || value.equals("")) {
            	log.error("value == null");
            }
            if(value.length()%2>0) {
            	log.error("value's length is odd");
            }
            
            if (mask == null || mask.equals("")) {
            	log.error("mask == null");
            }
            if(mask.length()%2>0) {
            	log.error("mask length is odd");
            }
            
            byte[] tmpValue = String2Bytes.hexStringToBytes(value);
            byte[] tmpMask = String2Bytes.hexStringToBytes(mask);
            if(length%8>0) {
            	if(length/8+1!=tmpValue.length) {
            		log.error("value's length error");
            	}
            	if(length/8+1!=tmpMask.length) {
            		log.error("value's length error");
            	}
            }else {
            	if(length/8!=tmpValue.length) {
            		log.error("value's length error");
            	}  
            	if(length/8!=tmpMask.length) {
            		log.error("value's length error");
            	}  
            }
//            int start=offset%8;
//            if(start != 0) {
//            	 for(int i=0;i<start;i++) {
//                 	if(((tmpValue[0]>>(7-i))&0x01) >0) {
//                 		log.error("value error");
//                 	}
//                 	if(((tmpMask[0]>>(7-i))&0x01) >0) {
//                 		log.error("value2 error");
//                 	}
//                 }
//            }
//
//            start=(offset+length)%8;
//            if(start != 0) {
//            	for(int i=start;i<8;i++) {
//                	if(((tmpValue[tmpValue.length-1]>>(7-i))&0x01) >0) {
//                		log.error("value error");
//                	}
//                	if(((tmpMask[tmpMask.length-1]>>(7-i))&0x01) >0) {
//                		log.error("value2 error");
//                	}
//                }
//            }
            
            this.setOffset((short)offset);
            this.setLength((short)length);
            this.setValue(tmpValue);
            this.setMask(tmpMask);
           
        
    }

   

    public void readFrom(ChannelBuffer data) {
		if(data.readableBytes() >= MINIMUM_LENGTH) {
			this.fieldId = data.readShort();
	        this.offset  = data.readShort();
	        this.length  = data.readShort();
	        data.skipBytes(2);
	        int len;
	        if(length%8>0) {
	        	len =this.getLength()/8+1;
	        }else {
	        	len =this.getLength()/8;
	        }
	       
			this.value = new byte[len];
			data.readBytes(this.value);
			this.mask = new byte[len];		
	        data.readBytes(this.mask);
		}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
        
    }

    public void writeTo(ChannelBuffer data) {
        data.writeShort(fieldId);
        data.writeShort(offset);
        data.writeShort(length);
        data.writeShort(0);
        if(value != null) {
        	data.writeBytes(value);
        }
        if(mask != null) {
        	data.writeBytes(mask);
        }
    }

    public String toBytesString() {
    	StringBuffer ts = new StringBuffer();
    	ts.append(HexString.toHex(fieldId));
    	ts.append(HexString.toHex(offset));
    	ts.append(HexString.toHex(length));
    	ts.append(HexString.toHex((short)0));
    	if (value != null) {
    		ts.append(HexString.toHex(value));
        }

        if(mask != null) {
        	ts.append(HexString.toHex(mask));
        }
		return ts.toString();
     
    }

    public String toString() {
    	StringBuffer ts = new StringBuffer();
    	ts.append("fieldId=");
    	ts.append(fieldId);
    	ts.append(";offset=");
    	ts.append(offset);
    	ts.append(";length=");
    	ts.append(length);
    	ts.append(";val=");
    	ts.append(HexString.toHex(value));
    	ts.append(";mask=");
    	ts.append(HexString.toHex(mask));

        return ts.toString();
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + fieldId;
        result = prime * result + length;
        result = prime * result + Arrays.hashCode(mask);
        result = prime * result + offset;
        result = prime * result + Arrays.hashCode(value);
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        OFMatchX other = (OFMatchX) obj;
        if (offset != other.offset) {
            return false;
        }
        if (length != other.length) {
            return false;
        }
        if (!Arrays.equals(mask, other.mask)) {
            return false;
        }
        
        if (!Arrays.equals(value, other.value)) {
            return false;
        }
        if (fieldId != other.fieldId) {
            return false;
        }
        return true;
    }



    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = checkNotNull(fieldName);
    }

    public short getFieldId() {
        return fieldId;
    }
    public void setFieldId(short fieldId) {
    	checkArgument(fieldId >= 0, "fieldId cannot be less than 0");
		if(fieldId >= 0) {
			this.fieldId = fieldId;
		}
        
    }
    public short getOffset() {
        return offset;
    }
    public void setOffset(short offset) {
    	checkArgument(offset >= 0, "offset cannot be less than 0");
		if(offset >= 0) {
			this.offset = offset;
		}
        
    }
    public short getLength() {
        return length;
    }
    public void setLength(short length) {
    	checkArgument(length > 0, "length cannot be less than 1");
		if(length >0) {
			this.length = length;
		}
        
    }

    public byte[] getValue() {
        return value;
    }

    public void setValue(byte[] value) {
        this.value = checkNotNull(value);
    }

    public byte[] getMask() {
        return mask;
    }

    public void setMask(byte[] mask) {
        this.mask = checkNotNull(mask);
    }

    public String getFullHexValue() {
        StringBuffer ts = new StringBuffer();
    	if(value!=null) {
    		ts.append(HexString.toHex(value));
        }
 
        return ts.toString();

    }

    public String getFullHexMask() {
    	StringBuffer ts = new StringBuffer();
    	if(mask!=null) {
    		ts.append(HexString.toHex(mask));
        }
 
        return ts.toString();
    }

    @Override
    public OFMatchX clone() throws CloneNotSupportedException {
        OFMatchX matchX = (OFMatchX) super.clone();
        if (null != value) {
            matchX.setValue(value.clone());
        }
        if (null != mask) {
            matchX.setMask(mask.clone());
        }
        return matchX;
    }

}
