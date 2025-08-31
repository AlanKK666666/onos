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


import org.onlab.util.KryoNamespace;
import org.onosproject.net.flow.instructions.ExtensionTreatmentType;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Default traffic treatment implementation.
 */
public final class AsmTreatment extends AbstractExtensionTreatment {
	private byte[] asmBinary;

	public byte[] getAsmBinary() {
		return asmBinary;
	}

	public AsmTreatment() {

	}
	public AsmTreatment(byte[] asmBinary) {
    	this.asmBinary = asmBinary;
    }

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("AsmTreatment [asmBinary=");
		builder.append(Arrays.toString(asmBinary));
		builder.append("]");
		return builder.toString();
	}

	@Override
	public ExtensionTreatmentType type() {
		return ExtensionTreatmentType.ExtensionTreatmentTypes.ASM_TREATMENT.type();
	}

	@Override
	public byte[] serialize() {
		return asmBinary;
	}

	@Override
	public void deserialize(byte[] data) {
		this.asmBinary = data;
	}
}
