package org.onosproject.floodlightpof.protocol.instruction;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.String2Bytes;
import org.onosproject.floodlightpof.util.HexString;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OFInstructionBranch extends OFInstruction{
	
	private static final Logger log = LoggerFactory.getLogger(OFInstructionBranch.class);
	public static final short LEN = OFInstruction.MINIMUM_LENGTH + 24;
    protected int skipInstructionNum;

    protected byte operand2Type;

    protected OFMatch20 operand1Field;

    protected byte[] operand2Value;
    protected OFMatch20 operand2Field;


    public OFInstructionBranch() {
        super.setType(OFInstructionType.BRANCH);
        super.setLength(LEN);
    }
    
    public OFInstructionBranch(int skipInstructionNum,  OFMatch20 operand1Field, String operand2ValueStr) {
        this();
        this.setSkipInstructionNum(skipInstructionNum);
        this.setOperand2Type(OFGlobal.FROM_VALUE);
        this.setOperand1Field(operand1Field);
        if (operand2ValueStr == null || operand2ValueStr.equals("") || operand2ValueStr.length()%2>0) {
        	log.error("value == null or value's length is odd");
        }
        
        byte[] tmpValue = String2Bytes.hexStringToBytes(operand2ValueStr);
        
        if((operand1Field.getOffset()+operand1Field.getLength())%8>0) {
        	if((operand1Field.getOffset()%8 + operand1Field.getLength())/8+1!=tmpValue.length) {
        		log.error("value's length error");
        	}
        	
        }else {
        	if((operand1Field.getOffset()%8+operand1Field.getLength())/8!=tmpValue.length) {
        		log.error("value's length error");
        	}  
        	
        }
        
        
        
        this.setOperand2Value(tmpValue);
        this.setLength((short)(OFInstruction.MINIMUM_LENGTH + 16 + tmpValue.length));
    }
    
    public OFInstructionBranch(int skipInstructionNum,  OFMatch20 operand1Field, int operand2Value) {
        this();
        this.setSkipInstructionNum(skipInstructionNum);
        this.setOperand2Type(OFGlobal.FROM_VALUE);
        this.setOperand1Field(operand1Field);
        
        int len = 0;
        if(operand1Field.getLength()%8>0) {
        	len = operand1Field.getLength()/8+1;
        }else {
        	len = operand1Field.getLength()/8;       	
        }
        
        this.setOperand2Value(toHH(operand2Value,len));
        this.setLength((short)(OFInstruction.MINIMUM_LENGTH + 16 + 4));
    }
    
    public static byte[] toHH(int n,int len) {  
    	  byte[] b = new byte[len]; 
     	  for(int i=0;i<len;i++) {
    		  if(len<4) {
    			  b[i] = (byte) (n >> (len-i-1)*8 & 0xff);   			  
    		  }else {
    			  b[len-1] = (byte) (n & 0xff);  
    	    	  b[len-2] = (byte) (n >> 8 & 0xff);  
    	    	  b[len-3] = (byte) (n >> 16 & 0xff);  
    	    	  b[len-4] = (byte) (n >> 24 & 0xff); 
    		  }
    	  }
 
    	  return b;  
    }
    
    public OFInstructionBranch(int skipInstructionNum, OFMatch20 operand1Field,  OFMatch20 operand2Field) {
        this();
        this.setSkipInstructionNum(skipInstructionNum);
        this.setOperand2Type(OFGlobal.FROM_FIELD);
        this.setOperand1Field(operand1Field);
        this.setOperand2Field(operand2Field);
    }

    @Override
    public void readFrom(ChannelBuffer data) {
    	if(data.readableBytes() >= MINIMUM_LENGTH) {
    		int start=data.readerIndex();
    		super.readFrom(data);
            skipInstructionNum = data.readInt();
            operand2Type = data.readByte();
            data.skipBytes(3);
            operand1Field = new OFMatch20();
            operand1Field.readFrom(data);
            if (operand2Type == OFGlobal.FROM_VALUE) {
            	int thisLen=data.readerIndex()-start;
        		int len = this.getLength()-thisLen;
            	if(len>=0) {       		
            		operand2Value = new byte[len];
            		data.readBytes(operand2Value);
            	}else {
            		log.error("Value's length is wrong");
            	}
            	
            } else if (operand2Type == OFGlobal.FROM_FIELD) {
                operand2Field = new OFMatch20();
                operand2Field.readFrom(data);
            } 
    	}else {
    		log.error("ChannelBuffer readableBytes is wrong!");
    	}
        
    }

    @Override
    public void writeTo(ChannelBuffer data) {
    	int start=data.writerIndex();
        super.writeTo(data);
        data.writeInt(skipInstructionNum);
        data.writeByte(operand2Type);
        data.writeZero(3);
        if (operand1Field != null) {
            operand1Field.writeTo(data);
        } else {
            data.writeZero(OFMatch20.MINIMUM_LENGTH);
        }

        if (operand2Type == OFGlobal.FROM_VALUE && (operand2Value!=null)) {
        	data.writeBytes(operand2Value);
        	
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
    	ts.append(HexString.toHex(skipInstructionNum));
    	ts.append(HexString.toHex(operand2Type));
    	ts.append(HexString.toHex((short)0));
    	ts.append(HexString.toHex((byte)0));
    	if (operand1Field != null) {
    		ts.append(operand1Field.toBytesString());
        } else {
        	ts.append(OFMatch20.MINIMUM_LENGTH);
        }
    	
    	if (operand2Type == OFGlobal.FROM_VALUE) {
    		ts.append(HexString.toHex(operand2Value));
    		
        } else if (operand2Type == OFGlobal.FROM_FIELD && operand2Field != null) {
        	ts.append(operand2Field.toBytesString()); 
        }
		
		return ts.toString();
    }

    @Override
	public String toString() {	
    	StringBuffer builder = new StringBuffer();
		builder.append("OFInstructionBranch [skipInstructionNum=");
		builder.append(skipInstructionNum);
		builder.append(", operand2Type=");
		builder.append(operand2Type);
		builder.append(", operand1Field=");
		builder.append(operand1Field);
		builder.append(", operand2Value=");
		builder.append(Arrays.toString(operand2Value));
		builder.append(", operand2Field=");
		builder.append(operand2Field);
		builder.append("]");
		return builder.toString();
	}

    public int getSkipInstructionNum() {
        return skipInstructionNum;
    }

    public void setSkipInstructionNum(int skipInstructionNum) {   	
			this.skipInstructionNum = skipInstructionNum;
    }

    public byte getOperand2Type(){return operand2Type; }

    public void setOperand2Type(byte operand2Type) {
    	checkArgument(operand2Type == OFGlobal.FROM_VALUE || (operand2Type == OFGlobal.FROM_FIELD), "operand2Type should be 0 or 1");
		if(operand2Type == OFGlobal.FROM_VALUE || (operand2Type == OFGlobal.FROM_FIELD)) {
			this.operand2Type = operand2Type;
		}
        
    }

    public OFMatch20 getOperand1Field() {
        return operand1Field;
    }

    public void setOperand1Field(OFMatch20 operand1Field) {
        this.operand1Field = checkNotNull(operand1Field);
    }

    public byte[] getOperand2Value() {
        return operand2Value;
    }

    public void setOperand2Value(byte[] operand2Value) {
        this.operand2Value = operand2Value;
    }

    public OFMatch20 getOperand2Field() {
        return operand2Field;
    }

    public void setOperand2Field(OFMatch20 operand2Field) {
        this.operand2Field = checkNotNull(operand2Field);
    }
    @Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((operand1Field == null) ? 0 : operand1Field.hashCode());
		result = prime * result + ((operand2Field == null) ? 0 : operand2Field.hashCode());
		result = prime * result + operand2Type;
		result = prime * result + Arrays.hashCode(operand2Value);
		result = prime * result + skipInstructionNum;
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
		OFInstructionBranch other = (OFInstructionBranch) obj;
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
		if (!Arrays.equals(operand2Value, other.operand2Value))
			return false;
		if (skipInstructionNum != other.skipInstructionNum)
			return false;
		return true;
	}

    @Override
    public OFInstructionBranch clone() throws CloneNotSupportedException {
            OFInstructionBranch ins = (OFInstructionBranch) super.clone();

        if (operand1Field != null) {
            ins.setOperand1Field(operand1Field.clone());
        }

        if (operand2Field != null) {
            ins.setOperand2Field(operand2Field.clone());
        }

        return ins;
    }
}