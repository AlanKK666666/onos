package org.onosproject.floodlightpof.protocol.instruction;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatch;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;

import org.onosproject.floodlightpof.util.HexString;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class OFInstructionCompare extends OFInstruction {
    public static final short LEN  = OFInstruction.MINIMUM_LENGTH  + 8 + 3 * OFMatch20.MINIMUM_LENGTH;
    
	private static final Logger log = LoggerFactory.getLogger(OFInstructionCompare.class);
    protected byte operand2Type;

    protected OFMatch20 result;

    protected OFMatch20 operand1Field;

    protected int operand2Value;
    protected OFMatch20 operand2Field;
    
    public OFInstructionCompare() {
        super.setType(OFInstructionType.COMPARE);
        super.setLength(LEN);
    }
    
    public OFInstructionCompare( OFMatch20 result, OFMatch20 operand1Field, int operand2Value) {
        this();
        this.setOperand1Field(operand1Field);
        this.setOperand2Field(new OFMatch20());
        this.setOperand2Type(OFGlobal.FROM_VALUE);
        this.setOperand2Value(operand2Value);
        this.setResult(result);

    }
    
    public OFInstructionCompare( OFMatch20 result, OFMatch20 operand1Field, OFMatch20 operand2Field) {
        this();
        
        this.setOperand1Field(operand1Field);
        this.setOperand2Field(operand2Field);
        this.setOperand2Type(OFGlobal.FROM_FIELD);
        this.setOperand2Value(0);
        this.setResult(result);
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            operand2Type = data.readByte();
            data.skipBytes(7);
            
            result = new OFMatch20();
            result.readFrom(data);
            
            operand1Field = new OFMatch20();
            operand1Field.readFrom(data);
            if (operand2Type == OFGlobal.FROM_VALUE) {
                operand2Value = data.readInt();
                data.skipBytes(4);
                operand2Field = null;
            } else if (operand2Type == OFGlobal.FROM_FIELD) {
                operand2Value = 0;
                operand2Field = new OFMatch20();
                operand2Field.readFrom(data);
            } else {
                operand2Value = 0;
                operand2Field = null;
                data.skipBytes(OFMatch20.MINIMUM_LENGTH);
            }
    	}else {
    		log.error("ChannelBuffer readableBytes is wrong!");
    	}
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeByte(operand2Type);
        
        data.writeZero(7);
        
        if (result != null) {
        	result.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }
        
        if (operand1Field != null) {
            operand1Field.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }

        if (operand2Type == OFGlobal.FROM_VALUE) {
            data.writeInt(operand2Value);
            data.writeZero(4);
        } else if (operand2Type == OFGlobal.FROM_FIELD && operand2Field != null) {
            operand2Field.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    @Override
    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex((byte)operand2Type));
    	ts.append(HexString.toHex((int)0));
    	ts.append(HexString.toHex((short)0));
    	ts.append(HexString.toHex((byte)0));
    	if (result != null) {
    		ts.append(result.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }
        
        if (operand1Field != null) {
        	ts.append(operand1Field.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }

        if (operand2Type == OFGlobal.FROM_VALUE) {
        	ts.append(HexString.toHex(operand2Value));
        	ts.append(HexString.toHex((int)0));
        } else if (operand2Type == OFGlobal.FROM_FIELD && operand2Field != null) {
        	ts.append(operand2Field.toBytesString());
        } else {
        	ts.append(HexString.toHex((long)0));
        }
		return ts.toString();
    }

   

	@Override
	public String toString() {	
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionCompare [operand2Type=");
		builder.append(operand2Type);
		builder.append(", result=");
		builder.append(result);
		builder.append(", operand1Field=");
		builder.append(operand1Field);
		builder.append(", operand2Value=");
		builder.append(operand2Value);
		builder.append(", operand2Field=");
		builder.append(operand2Field);
		builder.append("]");
		return builder.toString();
	}


 


	public byte getOperand2Type() {
		return operand2Type;
	}

	public void setOperand2Type(byte operand2Type) {
		this.operand2Type = operand2Type;
	}

	public OFMatch20 getOperand1Field() {
        return operand1Field;
    }

    public void setOperand1Field(OFMatch20 operand1Field) {
        this.operand1Field = checkNotNull(operand1Field);
    }

    public int getOperand2Value() {
        return operand2Value;
    }

    public void setOperand2Value(int operand2Value) {
        this.operand2Value = operand2Value;
    }

    public OFMatch20 getOperand2Field() {
        return operand2Field;
    }

    public void setOperand2Field(OFMatch20 operand2Field) {
        this.operand2Field = checkNotNull(operand2Field);
    }

    public OFMatch20 getResult() {
		return result;
	}

	public void setResult(OFMatch20 result) {
		this.result = checkNotNull(result);
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((operand1Field == null) ? 0 : operand1Field.hashCode());
		result = prime * result + ((operand2Field == null) ? 0 : operand2Field.hashCode());
		result = prime * result + operand2Type;
		result = prime * result + operand2Value;
		result = prime * result + ((this.result == null) ? 0 : this.result.hashCode());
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
		OFInstructionCompare other = (OFInstructionCompare) obj;
		if (operand1Field == null) {
			if (other.operand1Field != null)
				return false;
		} else if (!operand1Field.equals(other.operand1Field))
			return false;
		if (operand2Field == null) {
			if (other.operand2Field != null)
				return false;
		} else if (!operand2Field.equals(other.operand2Field))
			return false;
		if (operand2Type != other.operand2Type)
			return false;
		if (operand2Value != other.operand2Value)
			return false;
		if (result == null) {
			if (other.result != null)
				return false;
		} else if (!result.equals(other.result))
			return false;
		return true;
	}

    @Override
    public OFInstructionCompare clone() throws CloneNotSupportedException {
        OFInstructionCompare ins = (OFInstructionCompare) super.clone();
        
        if (operand1Field != null) {
            ins.setOperand1Field(operand1Field.clone());
        }

        if (operand2Field != null) {
            ins.setOperand2Field(operand2Field.clone());
        }

        return ins;
    }
}
