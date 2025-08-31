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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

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
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.table.OFFlowTable;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.instructions.ExtensionPropertyException;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.flow.instructions.ExtensionTreatmentType;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Default traffic treatment implementation.
 */
public final class TableModTreatment extends AbstractExtensionTreatment {
	private  OFTableType tableType;
	private  int tableSize;
	private  String tableName;
	private short flowMetadataLen = OFGlobal.FLOW_METADATA_LENGTH;
	private short slotId = OFGlobal.DEFAULT_SLOTID;
	private long defaultIblockCookie = 0;
	private static final KryoNamespace appKryo = new KryoNamespace.Builder()
			.register(OFTableType.class)
			.register(Map.class)
			.register(HashMap.class)
			.register(String.class)
			.build("TableModTreatment");
	private Map<OFModFlags.TableModFlags, Boolean> flags;

	public  int getTableSize() {
		return tableSize;
	}
	
	public  String getTableName() {
		return tableName;
	}
	
	public  OFTableType getTableType() {
		return tableType;
	}
	
	public  short getflowMetadataLen() {
		return flowMetadataLen;
	}
	
	public  short getSlotId() {
		return slotId;
	}
	
	public long getDefaultIblockCookie() {
		return defaultIblockCookie;
	}

	public TableModTreatment() {
	}

	public Map<OFModFlags.TableModFlags, Boolean> getFlags() {
		return flags;
	}



	public void setFlags(Map<OFModFlags.TableModFlags, Boolean> flags) {
		this.flags = flags;
	}

	/**
	 * 启用tableModFlag. 即将其标志位置为1。
	 * @param flag 要启用的flag.
	 * @return TableModTreatment
	 */
	public TableModTreatment enableFlag(OFModFlags.TableModFlags flag) {
		return withFlag(flag, true);
	}

	/**
	 * 禁用tableModFlag. 即将其标志位置为0。
	 * @param flag 要禁用的flag.
	 * @return TableModTreatment
	 */
	public TableModTreatment disableFlag(OFModFlags.TableModFlags flag) {
		return withFlag(flag, false);
	}

	private TableModTreatment withFlag(OFModFlags.TableModFlags flag, boolean enable) {
		if (Objects.isNull(flag)) {
			return this;
		}
		if (flags == null) {
			flags = new ConcurrentHashMap<>(OFModFlags.TableModFlags.SIZE);
		}
		flags.putIfAbsent(flag, enable);
		return this;
	}

	public TableModTreatment(OFTableType tableType, int tableSize, String tableName, long blockCookie) {
		this.tableType = tableType;
		this.tableSize = tableSize;
		this.tableName = tableName;
		this.defaultIblockCookie = blockCookie;
    }
	
	public TableModTreatment(OFTableType tableType,int tableSize,int flowMetadataLen,String tableName,long blockCookie) {
		this.tableType = tableType;
		this.tableSize = tableSize;
		this.tableName = tableName;
		this.flowMetadataLen = (short)flowMetadataLen;
		this.defaultIblockCookie = blockCookie;
    }
	
	public TableModTreatment(OFTableType tableType,int tableSize,int flowMetadataLen,int shot,String tableName,long blockCookie) {
		this.tableType = tableType;
		this.tableSize = tableSize;
		this.tableName = tableName;
		this.flowMetadataLen = (short)flowMetadataLen;
		this.slotId = (short)shot;
		this.defaultIblockCookie = blockCookie;
    }
	
	public TableModTreatment(OFTableType tableType,int tableSize,String tableName) {
		this.tableType = tableType;
		this.tableSize = tableSize;
		this.tableName = tableName;
		this.defaultIblockCookie = 0;
    }
	
	public TableModTreatment(OFTableType tableType,int tableSize,int flowMetadataLen,String tableName) {
		this.tableType = tableType;
		this.tableSize = tableSize;
		this.tableName = tableName;
		this.flowMetadataLen = (short)flowMetadataLen;
		this.defaultIblockCookie = 0;
    }
	
	public TableModTreatment(OFTableType tableType,int tableSize,int flowMetadataLen,int shot,String tableName) {
		this.tableType = tableType;
		this.tableSize = tableSize;
		this.tableName = tableName;
		this.flowMetadataLen = (short)flowMetadataLen;
		this.slotId = (short)shot;
		this.defaultIblockCookie = 0;
    }
	
	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("TableModTreatment [tableType=");
		builder.append(tableType);
		builder.append(", tableSize=");
		builder.append(tableSize);
		builder.append(", tableName=");
		builder.append(tableName);
		builder.append(", flowMetadataLen=");
		builder.append(flowMetadataLen);
		builder.append(", slotId=");
		builder.append(slotId);
		builder.append(", defaultIblockCookie=");
		builder.append(defaultIblockCookie);
		builder.append("]");
		return builder.toString();
	}

	@Override
	public ExtensionTreatmentType type() {
		return ExtensionTreatmentType.ExtensionTreatmentTypes.TABLE_MOD_TREATMENT.type();
	}

	@Override
	public byte[] serialize() {
		Map<String, Object> values = Maps.newHashMap();
		values.put("tableType", tableType);
		values.put("tableSize", tableSize);
		values.put("tableName", tableName);
		values.put("flowMetadataLen", flowMetadataLen);
		values.put("slotId", slotId);
		values.put("defaultIblockCookie", defaultIblockCookie);
		return appKryo.serialize(values);
	}

	@Override
	public void deserialize(byte[] data) {
		Map<String, Object> values = appKryo.deserialize(data);
		tableType = (OFTableType) values.get("tableType");
		tableSize = (int) values.get("tableSize");
		tableName = (String) values.get("tableName");
		flowMetadataLen = (short) values.get("flowMetadataLen");
		slotId = (short) values.get("slotId");
		defaultIblockCookie = (long) values.get("defaultIblockCookie");
	}
}
