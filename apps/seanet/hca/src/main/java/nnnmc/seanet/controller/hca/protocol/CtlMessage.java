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

package nnnmc.seanet.controller.hca.protocol;

import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;


import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactoryAware;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Modified by Song Jian (jack.songjian@huawei.com), Huawei Technologies Co., Ltd.
 *      Modify the OFPFC_ command to enum
 *      Delete class member:
 *          actionFactory, match, bufferId, outPort, flags, actions
 *      Add class member:
 *          matchFieldNum, instructionNum, counterId, cookieMask, tableId,
 *          tableType, index(flowId), matchList, instructionList, instructionFactory
 *      Modify class member:
 *          short command is changed to byte command
 *
 *      Modify the set/get/writeTo/readFrom methods based on updated class member
 */

/**
 * Represents an ofp_flow_mod message.
 *
 */
public class CtlMessage extends CtlHeader implements OFMessageFactoryAware {
	Logger log = LoggerFactory.getLogger(CtlMessage.class);
	public static final int MINIMUM_LENGTH = CtlHeader.MINIMUM_LENGTH + 24;
	public static byte POF = 0x01;
	protected int deviceId;
	protected byte reserve;
	protected byte protocolVersion;
	protected byte reserve2;
	protected byte tableId;
	protected long cookie;
	protected long time;
	protected OFMessage message;
	protected OFMessageFactory messageFactory;
	protected Factory factory =  new Factory();

	public CtlMessage() {
		super();
		
		this.type = CtlType.POF;
	}
	
	public CtlMessage(int deviceId, OFMessage message) {
		this();
		this.deviceId = deviceId;
		this.protocolVersion = POF;
		this.tableId = 0;
		this.cookie = 0;
		this.time = 0;
		this.message = message;
	}

	public int getDeviceId() {
		return deviceId;
	}



	public void setDeviceId(int deviceId) {
		this.deviceId = deviceId;
	}



	public byte getReserve() {
		return reserve;
	}



	public void setReserve(byte reserve) {
		this.reserve = reserve;
	}



	public byte getProtocolVersion() {
		return protocolVersion;
	}



	public void setProtocolVersion(byte protocolVersion) {
		this.protocolVersion = protocolVersion;
	}



	public byte getReserve2() {
		return reserve2;
	}



	public void setReserve2(byte reserve2) {
		this.reserve2 = reserve2;
	}



	public byte getTableId() {
		return tableId;
	}



	public void setTableId(byte tableId) {
		this.tableId = tableId;
	}



	


	public long getCookie() {
		return cookie;
	}

	public void setCookie(long cookie) {
		this.cookie = cookie;
	}

	public long getTime() {
		return time;
	}

	public void setTime(long time) {
		this.time = time;
	}

	public OFMessage getMessage() {
		return message;
	}



	public void setMessage(OFMessage message) {
		this.message = message;
	}



	public OFMessageFactory getMessageFactory() {
		return messageFactory;
	}


	@Override
	public void setMessageFactory(OFMessageFactory messageFactory) {
		this.messageFactory = messageFactory;
	}



	@Override
	public void readFrom(ChannelBuffer data) {
		int start=data.readerIndex();
		if(data.readableBytes() >= MINIMUM_LENGTH) {
			super.readFrom(data);
			this.deviceId = ChannelBuffers.swapInt(data.readInt());
			this.reserve = data.readByte();
			this.protocolVersion = data.readByte();
			this.reserve2 = data.readByte();
			this.tableId = data.readByte();
			this.cookie = ChannelBuffers.swapLong(data.readLong());
			this.time = ChannelBuffers.swapLong(data.readLong());
			
//			if (this.messageFactory == null) {
//	            throw new RuntimeException("messageFactory not set");
//	        }
			
			int thisLen=data.readerIndex()-start;
			int tlvlen = this.getLength()-thisLen;
		
			if(tlvlen >= 0) {
				try {
					
					this.message = factory.parseMessageOne(data);
//					this.message = factory.parseMessageOne(data,tlvlen);					
//					System.out.println("this.message = "+this.message.toString());
				}catch (Exception e) {
//					System.out.println("ParseOFMessage is wrong");
					log.error("ParseOFMessage is wrong "
							+e.toString());
				}
				
			}else {
				log.error("PacketData's length is wrong");
			}
		}else {
			log.error("ChannelBuffer readableBytes is wrong!");
		}
	}

	@Override
	public void writeTo(ChannelBuffer data) {
		int start=data.writerIndex();
		super.writeTo(data);
		
		data.writeInt(ChannelBuffers.swapInt(this.deviceId));
		data.writeByte(this.reserve);
		data.writeByte(this.protocolVersion);
		data.writeByte(this.reserve2);
		data.writeByte(this.tableId);
        data.writeLong(ChannelBuffers.swapLong(this.cookie));
        data.writeLong(ChannelBuffers.swapLong(this.time));

	   if (this.message != null){
		   message.writeTo(data);
        }
		  
		int msgLen=data.writerIndex()-start;
        data.setShort(start+2, ChannelBuffers.swapShort((short)msgLen));
	}



	@Override
	public String toString() {
		String string = super.toString();		
		StringBuilder builder = new StringBuilder();
		builder.append(string);
		builder.append("ControllerMessage [deviceId=");
		builder.append(deviceId);
		builder.append(", reserve=");
		builder.append(reserve);
		builder.append(", protocolVersion=");
		builder.append(protocolVersion);
		builder.append(", reserve2=");
		builder.append(reserve2);
		builder.append(", tableId=");
		builder.append(tableId);
		builder.append(", cookie=");
		builder.append(cookie);
		builder.append(", time=");
		builder.append(time);
		builder.append(", message=");
		builder.append(message);
		builder.append(", messageFactory=");
		builder.append(messageFactory);
		builder.append("]");
		return builder.toString();
	}



	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + (int) (cookie ^ (cookie >>> 32));
		result = prime * result + deviceId;
		result = prime * result + ((message == null) ? 0 : message.hashCode());
		result = prime * result + ((messageFactory == null) ? 0 : messageFactory.hashCode());
		result = prime * result + protocolVersion;
		result = prime * result + reserve;
		result = prime * result + reserve2;
		result = prime * result + tableId;
		result = prime * result + (int) (time ^ (time >>> 32));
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
		CtlMessage other = (CtlMessage) obj;
		if (cookie != other.cookie)
			return false;
		if (deviceId != other.deviceId)
			return false;
		if (message == null) {
			if (other.message != null)
				return false;
		} else if (!message.equals(other.message))
			return false;
		if (messageFactory == null) {
			if (other.messageFactory != null)
				return false;
		} else if (!messageFactory.equals(other.messageFactory))
			return false;
		if (protocolVersion != other.protocolVersion)
			return false;
		if (reserve != other.reserve)
			return false;
		if (reserve2 != other.reserve2)
			return false;
		if (tableId != other.tableId)
			return false;
		if (time != other.time)
			return false;
		return true;
	}


}
