/*
 * Copyright 2014-present Open Networking Laboratory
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
package org.onosproject.pof;

import com.google.common.collect.Maps;
import org.onlab.util.KryoNamespace;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.net.flow.instructions.ExtensionTreatmentType;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * FlowModTreatment flowModTreatment=new FlowModTreatment(instructionBlockCookie);
 * flowModTreatment.putBytes2FlowMetadata(0,srcMac);
 * flowModTreatment.putBytes2FlowMetadata(6,dstMac);
 * @author Administrator
 *
 */
public final class FlowModTreatment extends AbstractExtensionTreatment {
	private byte[] flowMetadata = new byte[0];
	private long counterCookie;
	private long instructionBlockCookie;
	private short flowMetadataLen = 0;
	private short slotId = OFGlobal.DEFAULT_SLOTID;
	private int index = 0;
	private Map<OFModFlags.FlowModFlags, Boolean> flags;
	private static final KryoNamespace appKryo = new KryoNamespace.Builder()
			.register(Map.class)
			.register(HashMap.class)
			.register(byte[].class)
			.build("FlowModTreatment");

	public byte[] getFlowMetadata() {
		return flowMetadata;
	}
	
	public long getCounterCookie() {
		return counterCookie;
	}
	
	public long getInstructionBlockCookie() {
		return instructionBlockCookie;
	}
	
	public short getFlowMetadataLen() {
		return flowMetadataLen;
	}
	public short getSlotId() {
		return slotId;
	}
	public int getIndex() {
		return index;
	}

	public Map<OFModFlags.FlowModFlags, Boolean> getFlags() {
		return flags;
	}

	public void setFlags(Map<OFModFlags.FlowModFlags, Boolean> flags) {
		this.flags = flags;
	}

	/**
	 * 启用flowModFlag. 即将其标志位置为1。
	 * @param flag 要启用的flag.
	 * @return flowModTreatment
	 */
	public FlowModTreatment enableFlag(OFModFlags.FlowModFlags flag) {
		return withFlag(flag, true);
	}

	/**
	 * 禁用flowModFlag. 即将其标志位置为0。
	 * @param flag 要禁用的flag.
	 * @return flowModTreatment
	 */
	public FlowModTreatment disableFlag(OFModFlags.FlowModFlags flag) {
		return withFlag(flag, false);
	}

	private FlowModTreatment withFlag(OFModFlags.FlowModFlags flag, boolean enable) {
		if (Objects.isNull(flag)) {
			return this;
		}
		if (flags == null) {
			flags = new ConcurrentHashMap<>(OFModFlags.FlowModFlags.SIZE);
		}
		flags.putIfAbsent(flag, enable);
		return this;
	}


	public void setFlowmetadaLen(int len) {
		this.flowMetadataLen = (short)len;
		this.flowMetadata = new byte[len];
	}
	
	public void putByte2FlowMetadata(int offset,byte value) {
		if(offset<0 || offset>this.flowMetadataLen) {
			throw new RuntimeException("Out of Bound!");
		}
		flowMetadata[offset]=value;
	}
	public void putShort2FlowMetadata(int offset,short value) {
		if(offset<0 || offset+2>this.flowMetadataLen) {
			throw new RuntimeException("Out of Bound!");
		}
		flowMetadata[offset]=(byte)(value>>8);
		flowMetadata[offset+1]=(byte)(value>>0);
	}
	public void putInt2FlowMetadata(int offset,int value) {
		if(offset<0 || offset+4>this.flowMetadataLen) {
			throw new RuntimeException("Out of Bound!");
		}
		flowMetadata[offset]=(byte)(value>>24);
		flowMetadata[offset+1]=(byte)(value>>16);
		flowMetadata[offset+2]=(byte)(value>>8);
		flowMetadata[offset+3]=(byte)(value>>0);
	}
	public void putLong2FlowMetadata(int offset,long value) {
		if(offset<0 || offset+8>this.flowMetadataLen) {
			throw new RuntimeException("Out of Bound!");
		}
		flowMetadata[offset]=(byte)(value>>56);
		flowMetadata[offset+1]=(byte)(value>>48);
		flowMetadata[offset+2]=(byte)(value>>40);
		flowMetadata[offset+3]=(byte)(value>>32);
		flowMetadata[offset+4]=(byte)(value>>24);
		flowMetadata[offset+5]=(byte)(value>>16);
		flowMetadata[offset+6]=(byte)(value>>8);
		flowMetadata[offset+7]=(byte)(value>>0);
	}
	
	public void putBytes2FlowMetadata(int offset,byte[] value) {
		if(offset<0 || offset+value.length>this.flowMetadataLen) {
			throw new RuntimeException("Out of Bound!");
		}
		putBytes2FlowMetadata(offset,value,0,value.length);
	}
	
	public void setBytes2FlowMetadata(byte[] value) {
		if(value == null) {
			throw new RuntimeException("Out of Bound!");
		}
		int len = value.length;
		this.flowMetadata = value;
		this.flowMetadataLen = (short)len;
	}
	
	public void putBytes2FlowMetadata(int offset,byte[] value,int from,int length) {
		if(value==null) {
			return;
		} 
		if(offset<0 || offset+value.length>this.flowMetadataLen) {
			throw new RuntimeException("Out of Bound!");
		}
		System.arraycopy(value,from,flowMetadata,offset,length);
	}

	public FlowModTreatment() {

	}
	public FlowModTreatment(long instructionBlockCookie) {
		this.instructionBlockCookie = instructionBlockCookie;
    }
	public FlowModTreatment(long instructionBlockCookie, int index) {
		this.instructionBlockCookie = instructionBlockCookie;
		this.index = index;
	}

	public FlowModTreatment(long instructionBlockCookie,long counterCookie,byte[] flowMetadata) {
		this.instructionBlockCookie = instructionBlockCookie;
		this.counterCookie = counterCookie;
		int len = flowMetadata.length;
		this.flowMetadataLen = (short)len;
		this.flowMetadata = new byte[len];
    	this.flowMetadata = flowMetadata;
    }
	
	public FlowModTreatment(long instructionBlockCookie,byte[] flowMetadata) {
		this.instructionBlockCookie = instructionBlockCookie;
		int len = flowMetadata.length;
		this.flowMetadataLen = (short)len;
		this.flowMetadata = new byte[len];
    	this.flowMetadata = flowMetadata;
    }

	public FlowModTreatment(long instructionBlockCookie,int index,byte[] flowMetadata) {
		this.instructionBlockCookie = instructionBlockCookie;
		int len = flowMetadata.length;
		this.flowMetadataLen = (short)len;
		this.flowMetadata = new byte[len];
		this.flowMetadata = flowMetadata;
		this.index = index;
	}
	
	public FlowModTreatment(long instructionBlockCookie,short slotId,byte[] flowMetadata) {
		this.instructionBlockCookie = instructionBlockCookie;
		int len = flowMetadata.length;
		this.flowMetadataLen = (short)len;
		this.flowMetadata = new byte[len];
    	this.flowMetadata = flowMetadata;
    	this.slotId = slotId;
    }
	

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("FlowModTreatment [flowMetadata=");
		builder.append(Arrays.toString(flowMetadata));
		builder.append(", counterCookie=");
		builder.append(counterCookie);
		builder.append(", instructionBlockCookie=");
		builder.append(instructionBlockCookie);
		builder.append(", flowMetadataLen=");
		builder.append(flowMetadataLen);
		builder.append(", slotId=");
		builder.append(slotId);
		builder.append("]");
		return builder.toString();
	}

	@Override
	public ExtensionTreatmentType type() {
		return ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_MOD_TREATMENT.type();
	}

	@Override
	public byte[] serialize() {
		Map<String, Object> values = Maps.newHashMap();
		values.put("flowMetadata", flowMetadata);
		values.put("counterCookie", counterCookie);
		values.put("instructionBlockCookie", instructionBlockCookie);
		values.put("flowMetadataLen", flowMetadataLen);
		values.put("slotId", slotId);
		values.put("index", index);
		return appKryo.serialize(values);
	}

	@Override
	public void deserialize(byte[] data) {
		Map<String, Object> values = appKryo.deserialize(data);
		flowMetadata = (byte[]) values.get("flowMetadata");
		counterCookie = (long) values.get("counterCookie");
		instructionBlockCookie = (long) values.get("instructionBlockCookie");
		flowMetadataLen = (short) values.get("flowMetadataLen");
		slotId = (short) values.get("slotId");
		index = (int) values.get("index");
	}
}
