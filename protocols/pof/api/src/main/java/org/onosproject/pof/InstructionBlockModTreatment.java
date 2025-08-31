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
import org.onosproject.floodlightpof.protocol.OFMatch;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionAddField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionApplyActions;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionBranch;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateCheckSum;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCompare;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionConditionJmp;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCounter;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDeleteField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDrop;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDup;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionExperimenter;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoDirectTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGroup;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionModifyField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMovePacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionNull;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionRelativeJump;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetFieldFromMetadata;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetPacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionWriteMetadata;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionWriteMetadataFromPacket;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.net.flow.instructions.ExtensionTreatmentType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMoveGlbMetadataOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetGlbMetadataOffset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Default traffic treatment implementation.
 */
public final class InstructionBlockModTreatment extends AbstractExtensionTreatment {
	private List<OFInstruction> ins = new ArrayList<OFInstruction>();


	private static final KryoNamespace appKryo = new KryoNamespace.Builder()
			.register(OFInstruction.class)
			.register(OFInstructionAddField.class)
			.register(OFInstructionApplyActions.class)
			.register(OFInstructionBranch.class)
			.register(OFInstructionCalculateCheckSum.class)
			.register(OFInstructionCalculateField.class)
			.register(OFInstructionCompare.class)
			.register(OFInstructionConditionJmp.class)
			.register(OFInstructionCounter.class)
			.register(OFInstructionDeleteField.class)
			.register(OFInstructionDrop.class)
			.register(OFInstructionDup.class)
			.register(OFInstructionExperimenter.class)
			.register(OFInstructionGotoDirectTable.class)
			.register(OFInstructionGotoDirectTable.GotoType.class)
			.register(OFInstructionGotoTable.class)
			.register(OFInstructionGroup.class)
			.register(OFInstructionModifyField.class)
			.register(OFInstructionMovePacketOffset.class)
			.register(OFInstructionNull.class)
			.register(OFInstructionOutput.class)
			.register(OFInstructionPacketIn.class)
			.register(OFInstructionRelativeJump.class)
			.register(OFInstructionSetField.class)
			.register(OFInstructionSetFieldFromMetadata.class)
			.register(OFInstructionSetPacketOffset.class)
			.register(OFInstructionWriteMetadata.class)
			.register(OFInstructionWriteMetadataFromPacket.class)
			.register(OFMatch.class)
			.register(OFMatch20.class)
			.register(OFInstructionType.class)
			.register(byte[].class)
			.register(MetadataType.class)
			.register(OutPutType.class)
			.register(OFInstructionCalculateField.OFCalcType.class)
			.register(OFInstructionMoveGlbMetadataOffset.class)
			.register(OFInstructionSetGlbMetadataOffset.class)
			.register(List.class)
			.register(ArrayList.class)
			.register(Map.class)
			.register(HashMap.class)
			.build("InstructionBlockModTreatment");
	public List<OFInstruction> getIns() {
		return ins;
	}

	public InstructionBlockModTreatment() {

	}

	public InstructionBlockModTreatment(List<OFInstruction> ins) {
		this.ins = ins;
    }

	public void addInstruction(OFInstruction inss) {
		ins.add(inss);
	}


	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("InstructionBlockModTreatment [ins=");
		builder.append(ins);
		builder.append("]");
		return builder.toString();
	}

	@Override
	public ExtensionTreatmentType type() {
		return ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_BLOCK_MOD_TREATMENT.type();
	}

    @Override
    public byte[] serialize() {
        Map<String, Object> values = Maps.newHashMap();
        values.put("ins", ins);
        return appKryo.serialize(values);
    }

    @Override
    public void deserialize(byte[] data) {
        Map<String, Object> values = appKryo.deserialize(data);
        ins = (List) values.get("ins");
    }
}
