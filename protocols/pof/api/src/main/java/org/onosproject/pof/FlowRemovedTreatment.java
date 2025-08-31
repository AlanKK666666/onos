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

import java.util.ArrayList;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.common.collect.Maps;
import org.onlab.packet.EthType;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.MplsLabel;
import org.onlab.packet.TpPort;
import org.onlab.packet.VlanId;
import org.onlab.util.KryoNamespace;
import org.onosproject.core.GroupId;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.instructions.ExtensionPropertyException;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.flow.instructions.ExtensionTreatmentType;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.net.flow.instructions.Instructions.MetadataInstruction;
import org.onosproject.net.flow.instructions.Instructions.MeterInstruction;
import org.onosproject.net.flow.instructions.Instructions.TableTypeTransition;
import org.onosproject.net.meter.MeterId;

import com.google.common.base.MoreObjects;
import com.google.common.collect.ImmutableList;
import org.onosproject.net.pi.runtime.PiTableAction;
import org.onosproject.floodlightpof.protocol.OFGlobal;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * FlowModTreatment flowModTreatment=new FlowModTreatment(instructionBlockCookie);
 * flowModTreatment.putBytes2FlowMetadata(0,srcMac);
 * flowModTreatment.putBytes2FlowMetadata(6,dstMac);
 * @author Administrator
 *
 */
public final class FlowRemovedTreatment extends AbstractExtensionTreatment {
	private byte[] flowMetadata = new byte[0];
	private short flowMetadataLen = 0;

	private static final KryoNamespace appKryo = new KryoNamespace.Builder()
			.register(Map.class)
			.register(HashMap.class)
			.register(byte[].class)
			.build("FlowRemovedTreatment");

	public byte[] getFlowMetadata() {
		return flowMetadata;
	}
	
	public short getFlowMetadataLen() {
		return flowMetadataLen;
	}

	public FlowRemovedTreatment() {
	}

	public FlowRemovedTreatment(byte[] flowMetadata) {
		int len = flowMetadata.length;
		this.flowMetadataLen = (short)len;
		this.flowMetadata = new byte[len];
    	this.flowMetadata = flowMetadata;
    }
	
	
	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("FlowRemovedTreatment [flowMetadata=");
		builder.append(Arrays.toString(flowMetadata));
		builder.append(", flowMetadataLen=");
		builder.append(flowMetadataLen);
		builder.append("]");
		return builder.toString();
	}

	@Override
	public ExtensionTreatmentType type() {
		return ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_REMOVED_TREATMENT.type();
	}

	@Override
	public byte[] serialize() {
		Map<String, Object> values = Maps.newHashMap();
		values.put("flowMetadata", flowMetadata);
		values.put("flowMetadataLen", flowMetadataLen);
		return appKryo.serialize(values);
	}

	@Override
	public void deserialize(byte[] data) {
		Map<String, Object> values = appKryo.deserialize(data);
		flowMetadata = (byte[]) values.get("flowMetadata");
		flowMetadataLen = (short) values.get("flowMetadataLen");
	}
}
