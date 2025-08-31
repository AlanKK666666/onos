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
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 *
 */

public class OFInstructionConditionJmp extends OFInstruction {
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionConditionJmp.class);
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 48;
    protected byte field2ValueType; //compare field2, 0 means to use field2_value, 1 means to use field2
    protected byte offset1Direction;    //jump direction. 0: forward; 1:backward
    protected byte offset1ValueType;
    protected byte offset2Direction;
    protected byte offset2ValueType;        //0 means to use value, 1 means to use field
    protected byte offset3Direction;
    protected byte offset3ValueType;

    protected OFMatch20 field1;          //compare field1 must be OFMatch20

    protected int field2Value;
    protected OFMatch20 field2;

    protected int offset1Value;     //if f1 < f2, jump ins number
    protected OFMatch20 offset1Field;

    protected int offset2Value;     //if f1 == f2, jump ins number
    protected OFMatch20 offset2Field;

    protected int offset3Value;     //if f2 > f2, jump ins number
    protected OFMatch20 offset3Field;

    public OFInstructionConditionJmp() {
        super.setType(OFInstructionType.CONDITIONAL_JMP);
        super.setLength((short)MINIMUM_LENGTH);
    }
    
    public OFInstructionConditionJmp(int field2ValueType, int offset1Direction,int offset1ValueType,int offset2Direction,int offset2ValueType,int offset3Direction,int offset3ValueType,OFMatch20 field1,
 		   int field2Value,OFMatch20 field2,int offset1Value,OFMatch20 offset1Field,int offset2Value,OFMatch20 offset2Field,int offset3Value,OFMatch20 offset3Field) {
        this();
        this.field2ValueType = (byte)field2ValueType;
        this.offset1Direction = (byte)offset1Direction;
        this.offset1ValueType = (byte)offset1ValueType;
        this.offset2Direction = (byte)offset2Direction;
        this.offset2ValueType = (byte)offset2ValueType;
        this.offset3Direction = (byte)offset3Direction;
        this.offset3ValueType = (byte)offset3ValueType;
        this.field1 = field1;
        this.field2Value = field2Value;
        this.field2 = field2;
        this.offset1Value = offset1Value;
        this.offset1Field = offset1Field;
        this.offset2Value = offset2Value;
        this.offset2Field = offset2Field;
        this.offset3Value = offset3Value;
        this.offset3Field = offset3Field;
    }
    
    public OFInstructionConditionJmp(int field2ValueType, int offset1Direction,int offset1ValueType,int offset2Direction,int offset2ValueType,int offset3Direction,int offset3ValueType,OFMatch20 field1,
  		   int field2Value,int offset1Value,int offset2Value,int offset3Value) {
         this();
         this.field2ValueType = (byte)field2ValueType;
         this.offset1Direction = (byte)offset1Direction;
         this.offset1ValueType = (byte)offset1ValueType;
         this.offset2Direction = (byte)offset2Direction;
         this.offset2ValueType = (byte)offset2ValueType;
         this.offset3Direction = (byte)offset3Direction;
         this.offset3ValueType = (byte)offset3ValueType;
         this.field1 = field1;
         
         this.field2ValueType = OFGlobal.FROM_VALUE;
         this.field2Value = field2Value;
         
         this.offset1ValueType = OFGlobal.FROM_VALUE;
         this.offset1Value = offset1Value;
         
         this.offset2ValueType = OFGlobal.FROM_VALUE;
         this.offset2Value = offset2Value;
         
         this.offset3ValueType = OFGlobal.FROM_VALUE;
         this.offset3Value = offset3Value;
     }
    
    public OFInstructionConditionJmp(int field2ValueType, int offset1Direction,int offset1ValueType,int offset2Direction,int offset2ValueType,int offset3Direction,int offset3ValueType,OFMatch20 field1,
  		   OFMatch20 field2,int offset1Value,int offset2Value,int offset3Value) {
         this();
         this.field2ValueType = (byte)field2ValueType;
         this.offset1Direction = (byte)offset1Direction;
         this.offset1ValueType = (byte)offset1ValueType;
         this.offset2Direction = (byte)offset2Direction;
         this.offset2ValueType = (byte)offset2ValueType;
         this.offset3Direction = (byte)offset3Direction;
         this.offset3ValueType = (byte)offset3ValueType;
         
         this.field1 = field1;
         
         this.field2ValueType = OFGlobal.FROM_FIELD;
         this.field2 = field2;
         
         this.offset1ValueType = OFGlobal.FROM_VALUE;
         this.offset1Value = offset1Value;
         
         this.offset2ValueType = OFGlobal.FROM_VALUE;
         this.offset2Value = offset2Value;
         
         this.offset3ValueType = OFGlobal.FROM_VALUE;
         this.offset3Value = offset3Value;
     }
    

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);

            field2ValueType = data.readByte();
            offset1Direction = data.readByte();
            offset1ValueType = data.readByte();
            offset2Direction = data.readByte();
            offset2ValueType = data.readByte();
            offset3Direction = data.readByte();
            offset3ValueType = data.readByte();
            data.skipBytes(1);


            field1 = new OFMatch20();
            field1.readFrom(data);

            if (field2ValueType == OFGlobal.FROM_VALUE) {
                field2Value = data.readInt();
                data.skipBytes(4);
                field2 = null;
            } else if (field2ValueType == OFGlobal.FROM_FIELD) {
                field2Value = 0;
                field2 = new OFMatch20();
                field2.readFrom(data);
            } else {
                field2Value = 0;
                field2 = null;
                data.readBytes(OFMatch20.MINIMUM_LENGTH);
            }

            if (offset1ValueType == OFGlobal.FROM_VALUE) {
                offset1Value = data.readInt();
                data.readBytes(4);
                offset1Field = null;
            } else if (offset1ValueType == OFGlobal.FROM_FIELD) {
                offset1Value = 0;
                offset1Field = new OFMatch20();
                offset1Field.readFrom(data);
            } else {
                offset1Value = 0;
                offset1Field = null;
                data.readBytes(OFMatch20.MINIMUM_LENGTH);
            }

            if (offset2ValueType == OFGlobal.FROM_VALUE) {
                offset2Value = data.readInt();
                data.readBytes(4);
                offset2Field = null;
            } else if (offset2ValueType == OFGlobal.FROM_FIELD) {
                offset2Value = 0;
                offset2Field = new OFMatch20();
                offset2Field.readFrom(data);
            } else {
                offset2Value = 0;
                offset2Field = null;
                data.readBytes(OFMatch20.MINIMUM_LENGTH);
            }

            if (offset3ValueType == OFGlobal.FROM_VALUE) {
                offset3Value = data.readInt();
                data.readBytes(4);
                offset3Field = null;
            } else if (offset3ValueType == OFGlobal.FROM_FIELD) {
                offset3Value = 0;
                offset3Field = new OFMatch20();
                offset3Field.readFrom(data);
            } else {
                offset3Value = 0;
                offset3Field = null;
                data.readBytes(OFMatch20.MINIMUM_LENGTH);
            }
    	}else {
    		log.error("ChannelBuffer readableBytes is wrong!");
    	}
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        super.writeTo(data);

        data.writeByte(field2ValueType);
        data.writeByte(offset1Direction);
        data.writeByte(offset1ValueType);
        data.writeByte(offset2Direction);
        data.writeByte(offset2ValueType);
        data.writeByte(offset3Direction);
        data.writeByte(offset3ValueType);
        data.writeZero(1);

        if (field1 != null) {
            field1.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }

        if (field2ValueType == OFGlobal.FROM_VALUE) {
            data.writeInt(field2Value);
            data.writeZero(4);
        } else if (field2ValueType == OFGlobal.FROM_FIELD && field2 != null) {
            field2.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }

        if (offset1ValueType == OFGlobal.FROM_VALUE) {
            data.writeInt(offset1Value);
            data.writeZero(4);
        } else if (offset1ValueType == OFGlobal.FROM_FIELD && offset1Field != null) {
            offset1Field.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }

        if (offset2ValueType == OFGlobal.FROM_VALUE) {
            data.writeInt(offset2Value);
            data.writeZero(4);
        } else if (offset2ValueType == OFGlobal.FROM_FIELD && offset2Field != null) {
            offset2Field.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }

        if (offset3ValueType == OFGlobal.FROM_VALUE) {
            data.writeInt(offset3Value);
            data.writeZero(4);
        } else if (offset3ValueType == OFGlobal.FROM_FIELD && offset3Field != null) {
            offset3Field.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }
    }

    @Override
    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(field2ValueType));
    	ts.append(HexString.toHex(offset1Direction));
    	ts.append(HexString.toHex(offset1ValueType));
    	ts.append(HexString.toHex(offset2Direction));
    	
    	ts.append(HexString.toHex(offset2ValueType));
    	ts.append(HexString.toHex(offset3Direction));
    	ts.append(HexString.toHex(offset3ValueType));
    	ts.append(HexString.toHex((byte)0));
    
        if (field1 != null) {
        	ts.append(field1.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }

        if (field2ValueType == OFGlobal.FROM_VALUE) {
        	ts.append(HexString.toHex(field2Value));
        	ts.append(HexString.toHex((int)0));
          
        } else if (field2ValueType == OFGlobal.FROM_FIELD && field2 != null) {
        	ts.append(field2.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }

        if (offset1ValueType == OFGlobal.FROM_VALUE) {
        	ts.append(HexString.toHex(offset1Value));
        	ts.append(HexString.toHex((int)0));
        } else if (offset1ValueType == OFGlobal.FROM_FIELD && offset1Field != null) {
        	ts.append(offset1Field.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }

        if (offset2ValueType == OFGlobal.FROM_VALUE) {
        	ts.append(HexString.toHex(offset2Value));
        	ts.append(HexString.toHex((int)0));
            
        } else if (offset2ValueType == OFGlobal.FROM_FIELD && offset2Field != null) {
        	ts.append(offset2Field.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }

        if (offset3ValueType == OFGlobal.FROM_VALUE) {
        	ts.append(HexString.toHex(offset3Value));
        	ts.append(HexString.toHex((int)0));
        } else if (offset3ValueType == OFGlobal.FROM_FIELD && offset3Field != null) {
        	ts.append(offset3Field.toBytesString());
          
        } else {
        	ts.append(HexString.toHex((long)0));
        }

        return ts.toString();
    }

    @Override
	public String toString() {	
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionConditionJmp [field2ValueType=");
		builder.append(field2ValueType);
		builder.append(", offset1Direction=");
		builder.append(offset1Direction);
		builder.append(", offset1ValueType=");
		builder.append(offset1ValueType);
		builder.append(", offset2Direction=");
		builder.append(offset2Direction);
		builder.append(", offset2ValueType=");
		builder.append(offset2ValueType);
		builder.append(", offset3Direction=");
		builder.append(offset3Direction);
		builder.append(", offset3ValueType=");
		builder.append(offset3ValueType);
		builder.append(", field1=");
		builder.append(field1);
		builder.append(", field2Value=");
		builder.append(field2Value);
		builder.append(", field2=");
		builder.append(field2);
		builder.append(", offset1Value=");
		builder.append(offset1Value);
		builder.append(", offset1Field=");
		builder.append(offset1Field);
		builder.append(", offset2Value=");
		builder.append(offset2Value);
		builder.append(", offset2Field=");
		builder.append(offset2Field);
		builder.append(", offset3Value=");
		builder.append(offset3Value);
		builder.append(", offset3Field=");
		builder.append(offset3Field);
		builder.append("]");
		return builder.toString();
	}

    public byte getField2ValueType() {
        return field2ValueType;
    }

    public void setField2ValueType(byte field2valueType) {
        this.field2ValueType = field2valueType;
    }

    public byte getOffset1Direction() {
        return offset1Direction;
    }

    public void setOffset1Direction(byte offset1direction) {
        this.offset1Direction = offset1direction;
    }

    public byte getOffset1ValueType() {
        return offset1ValueType;
    }

    public void setOffset1ValueType(byte offset1valueType) {
        this.offset1ValueType = offset1valueType;
    }

    public byte getOffset2Direction() {
        return offset2Direction;
    }

    public void setOffset2Direction(byte offset2direction) {
        this.offset2Direction = offset2direction;
    }

    public byte getOffset2ValueType() {
        return offset2ValueType;
    }

    public void setOffset2ValueType(byte offset2valueType) {
        this.offset2ValueType = offset2valueType;
    }

    public byte getOffset3Direction() {
        return offset3Direction;
    }

    public void setOffset3Direction(byte offset3direction) {
        this.offset3Direction = offset3direction;
    }

    public byte getOffset3ValueType() {
        return offset3ValueType;
    }

    public void setOffset3ValueType(byte offset3valueType) {
        this.offset3ValueType = offset3valueType;
    }

    public OFMatch20 getField1() {
        return field1;
    }

    public void setField1(OFMatch20 field1) {
        this.field1 = checkNotNull(field1);
    }

    public int getField2Value() {
        return field2Value;
    }

    public void setField2Value(int field2value) {
        this.field2Value = field2value;
    }

    public OFMatch20 getField2() {
        return field2;
    }

    public void setField2(OFMatch20 field2) {
        this.field2 = checkNotNull(field2);
    }

    public int getOffset1Value() {
        return offset1Value;
    }

    public void setOffset1Value(int offset1value) {
        this.offset1Value = offset1value;
    }

    public OFMatch20 getOffset1Field() {
        return offset1Field;
    }

    public void setOffset1Field(OFMatch20 offset1field) {
        this.offset1Field = checkNotNull(offset1field);
    }

    public int getOffset2Value() {
        return offset2Value;
    }

    public void setOffset2Value(int offset2value) {
        this.offset2Value = offset2value;
    }

    public OFMatch20 getOffset2Field() {
        return offset2Field;
    }

    public void setOffset2Field(OFMatch20 offset2field) {
        this.offset2Field = checkNotNull(offset2field);
    }

    public int getOffset3Value() {
        return offset3Value;
    }

    public void setOffset3Value(int offset3value) {
        this.offset3Value = offset3value;
    }

    public OFMatch20 getOffset3Field() {
        return offset3Field;
    }

    public void setOffset3Field(OFMatch20 offset3field) {
        this.offset3Field = checkNotNull(offset3field);
    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((field1 == null) ? 0 : field1.hashCode());
		result = prime * result + ((field2 == null) ? 0 : field2.hashCode());
		result = prime * result + field2Value;
		result = prime * result + field2ValueType;
		result = prime * result + offset1Direction;
		result = prime * result + ((offset1Field == null) ? 0 : offset1Field.hashCode());
		result = prime * result + offset1Value;
		result = prime * result + offset1ValueType;
		result = prime * result + offset2Direction;
		result = prime * result + ((offset2Field == null) ? 0 : offset2Field.hashCode());
		result = prime * result + offset2Value;
		result = prime * result + offset2ValueType;
		result = prime * result + offset3Direction;
		result = prime * result + ((offset3Field == null) ? 0 : offset3Field.hashCode());
		result = prime * result + offset3Value;
		result = prime * result + offset3ValueType;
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
		OFInstructionConditionJmp other = (OFInstructionConditionJmp) obj;
		if (field1 == null) {
			if (other.field1 != null)
				return false;
		} else if (!field1.equals(other.field1))
			return false;
		if (field2 == null) {
			if (other.field2 != null)
				return false;
		} else if (!field2.equals(other.field2))
			return false;
		if (field2Value != other.field2Value)
			return false;
		if (field2ValueType != other.field2ValueType)
			return false;
		if (offset1Direction != other.offset1Direction)
			return false;
		if (offset1Field == null) {
			if (other.offset1Field != null)
				return false;
		} else if (!offset1Field.equals(other.offset1Field))
			return false;
		if (offset1Value != other.offset1Value)
			return false;
		if (offset1ValueType != other.offset1ValueType)
			return false;
		if (offset2Direction != other.offset2Direction)
			return false;
		if (offset2Field == null) {
			if (other.offset2Field != null)
				return false;
		} else if (!offset2Field.equals(other.offset2Field))
			return false;
		if (offset2Value != other.offset2Value)
			return false;
		if (offset2ValueType != other.offset2ValueType)
			return false;
		if (offset3Direction != other.offset3Direction)
			return false;
		if (offset3Field == null) {
			if (other.offset3Field != null)
				return false;
		} else if (!offset3Field.equals(other.offset3Field))
			return false;
		if (offset3Value != other.offset3Value)
			return false;
		if (offset3ValueType != other.offset3ValueType)
			return false;
		return true;
	}

    @Override
    public OFInstructionConditionJmp clone() throws CloneNotSupportedException {
        OFInstructionConditionJmp ins = (OFInstructionConditionJmp) super.clone();
        if (field1 != null) {
            ins.setField1(field1.clone());
        }

        if (field2 != null) {
            ins.setField2(field2.clone());
        }

        if (offset1Field != null) {
            ins.setOffset1Field(offset1Field.clone());
        }

        if (offset2Field != null) {
            ins.setOffset1Field(offset2Field.clone());
        }

        if (offset3Field != null) {
            ins.setOffset1Field(offset3Field.clone());
        }

        return ins;
    }

}
