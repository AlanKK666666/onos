package org.onosproject.floodlightpof.protocol.instruction;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;

public class OFInstructionRelativeJump extends OFInstruction {
//	private final Logger log = LoggerFactory.getLogger(getClass());
	public static final int MINIMUM_LENGTH = OFInstruction.MINIMUM_LENGTH + 16;
    protected byte valueType;
    protected byte direction;
    protected short value;
    protected OFMatch20 field;

    public OFInstructionRelativeJump() {
        super.setType(OFInstructionType.RELATIVE_JUMP);
        super.setLength((short) MINIMUM_LENGTH);
    }
    
    public OFInstructionRelativeJump(int direction, int value) {
        this();
        this.setValueType(OFGlobal.FROM_VALUE);
        this.setDirection((byte)direction);
        this.setValue((short)value);

    }
    
    public OFInstructionRelativeJump(int direction, OFMatch20 field) {
        this();
        this.setValueType(OFGlobal.FROM_FIELD);
        this.setDirection((byte)direction);
        this.setField(field);
       
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		super.readFrom(data);
            valueType = data.readByte();
            direction = data.readByte();
            data.skipBytes(6);
            if(valueType == OFGlobal.FROM_VALUE) {
            	value = data.readShort();
            	data.skipBytes(6);
            }else if(valueType == OFGlobal.FROM_FIELD) {
            	field = new OFMatch20();
            	field.readFrom(data);
            }else {
            	data.skipBytes(8);
            }
    	}else {
//    		log.error("ChannelBuffer readableBytes is wrong!");
			System.out.println("ChannelBuffer readableBytes is wrong!");
    	}

    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);      
        data.writeByte(valueType);
        data.writeByte(direction);
        data.writeZero(6);
        if(valueType == OFGlobal.FROM_VALUE) {
        	data.writeShort(value);
        	data.writeZero(6);
        }else if(valueType ==  OFGlobal.FROM_FIELD) { 	
        	field.writeTo(data);
        }else {
        	data.writeZero(8);
        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }

    @Override
    public String toBytesString() {
    	String string = super.toBytesString();		
    	StringBuffer ts = new StringBuffer();
    	ts.append(string);
    	ts.append(HexString.toHex(valueType));
    	ts.append(HexString.toHex(direction));
    	ts.append(HexString.toHex((int)0));
    	ts.append(HexString.toHex((short)0));
    	
    	if(valueType == OFGlobal.FROM_VALUE) {
    		ts.append(HexString.toHex(value));
    		ts.append(HexString.toHex((int)0));
        	ts.append(HexString.toHex((short)0));
    	}else if(valueType ==  OFGlobal.FROM_FIELD) {
    		 ts.append(field.toBytesString());
    	}
	
		return ts.toString();
    }

   

    @Override
	public String toString() {
        StringBuffer builder = new StringBuffer();    	
		builder.append("OFInstructionRelativeJump [valueType=");
		builder.append(valueType);
		builder.append(", direction=");
		builder.append(direction);
		builder.append(", value=");
		builder.append(value);
		builder.append(", field=");
		builder.append(field);
		builder.append("]");
		return builder.toString();
	}

    public byte getValueType() {
		return valueType;
	}

	public void setValueType(byte valueType) {
		checkArgument(valueType == OFGlobal.FROM_VALUE || (valueType == OFGlobal.FROM_FIELD), "valueType should be 0 or 1");
		if(valueType == OFGlobal.FROM_VALUE || (valueType == OFGlobal.FROM_FIELD)) {
			this.valueType = valueType;
		}
	}

	public byte getDirection() {
		return direction;
	}

	public void setDirection(byte direction) {
		checkArgument(direction == OFGlobal.JMP_FORWARD || (direction == OFGlobal.JMP_BACKWARD), "direction should be 0 or 1");
		if(direction == OFGlobal.JMP_FORWARD || (direction == OFGlobal.JMP_BACKWARD)) {
			this.direction = direction;
		}
		
	}

	public short getValue() {
		return value;
	}

	public void setValue(short value) {
		checkArgument(value >= 0, "value cannot be less than 0");
		if(value >= 0) {
			this.value = value;
		}

	}

	public OFMatch20 getField() {
		return field;
	}

	public void setField(OFMatch20 field) {
		this.field = checkNotNull(field);
	}

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + direction;
		result = prime * result + ((field == null) ? 0 : field.hashCode());
		result = prime * result + value;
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
		OFInstructionRelativeJump other = (OFInstructionRelativeJump) obj;
		if (direction != other.direction)
			return false;
		if (valueType != other.valueType)
			return false;
		if (field == null) {
			if (other.field != null)
				return false;
		} else if (!field.equals(other.field))
			return false;
		if (value != other.value)
			return false;
		
		return true;
	}
}
