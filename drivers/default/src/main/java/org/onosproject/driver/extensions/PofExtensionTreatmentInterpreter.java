/*
 * Copyright 2016-present Open Networking Foundation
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

package org.onosproject.driver.extensions;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.onosproject.codec.CodecContext;
import org.onosproject.net.behaviour.ExtensionTreatmentResolver;
import org.onosproject.net.driver.AbstractHandlerBehaviour;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.flow.instructions.ExtensionTreatmentType;
import org.onosproject.openflow.controller.ExtensionTreatmentInterpreter;
import org.onosproject.pof.AsmTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRemovedTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.InstructionTreatment;
import org.onosproject.pof.TableModTreatment;
import org.projectfloodlight.openflow.protocol.OFFactory;
import org.projectfloodlight.openflow.protocol.action.OFAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.google.common.base.Preconditions.checkNotNull;
import static org.onlab.util.Tools.nullIsIllegal;

/**
 * Interpreter for SEANET POF treatment extensions.
 */
public class PofExtensionTreatmentInterpreter extends AbstractHandlerBehaviour
        implements ExtensionTreatmentInterpreter, ExtensionTreatmentResolver {

    private static final String TYPE = "type";
    private static final String MISSING_MEMBER_MESSAGE = " member is required in Ofdpa3ExtensionTreatmentInterpreter";
    private static final String MISSING_TREATMENT_MESSAGE = "Extension treatment cannot be null";
    private static final String NOT_SUPPORTED_MESSAGE = "Driver does not support extension type of ";

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public boolean supported(ExtensionTreatmentType extensionTreatmentType) {
        if (extensionTreatmentType.equals(
                ExtensionTreatmentType.ExtensionTreatmentTypes.ASM_TREATMENT.type())) {
            return true;
        } else if (extensionTreatmentType.equals(
                ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_MOD_TREATMENT.type())) {
            return true;
        } else if (extensionTreatmentType.equals(
                ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_REMOVED_TREATMENT.type())) {
            return true;
        } else if (extensionTreatmentType.equals(
                ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_BLOCK_MOD_TREATMENT.type())) {
            return true;
        } else if (extensionTreatmentType.equals(
                ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_TREATMENT.type())) {
            return true;
        } else if (extensionTreatmentType.equals(
                ExtensionTreatmentType.ExtensionTreatmentTypes.TABLE_MOD_TREATMENT.type())) {
            return true;
        }

        return false;
    }

    @Override
    public OFAction mapInstruction(OFFactory factory, ExtensionTreatment extensionTreatment) {
        throw new UnsupportedOperationException(
                "Unexpected ExtensionTreatment: " + extensionTreatment.toString());
    }

    @Override
    public ExtensionTreatment mapAction(OFAction action) throws UnsupportedOperationException {
        throw new UnsupportedOperationException(
                "Unexpected OFAction: " + action.toString());
    }

    @Override
    public ExtensionTreatment getExtensionInstruction(ExtensionTreatmentType type) {
        if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.ASM_TREATMENT.type())) {
            return new AsmTreatment();
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_MOD_TREATMENT.type())) {
            return new FlowModTreatment();
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_REMOVED_TREATMENT.type())) {
            return new FlowRemovedTreatment();
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_BLOCK_MOD_TREATMENT.type())) {
            return new InstructionBlockModTreatment();
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_TREATMENT.type())) {
            return new InstructionTreatment();
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.TABLE_MOD_TREATMENT.type())) {
            return new TableModTreatment();
        }
        throw new UnsupportedOperationException(NOT_SUPPORTED_MESSAGE + type.toString());
    }

    @Override
    public ObjectNode encode(ExtensionTreatment extensionTreatment, CodecContext context) {
        checkNotNull(extensionTreatment, MISSING_TREATMENT_MESSAGE);
        ExtensionTreatmentType type = extensionTreatment.type();
        ObjectNode root = context.mapper().createObjectNode();

        if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.ASM_TREATMENT.type())) {
            AsmTreatment asmTreatment = (AsmTreatment) extensionTreatment;
            root.put(TYPE, ExtensionTreatmentType.ExtensionTreatmentTypes.ASM_TREATMENT.name());
            root.setAll(context.codec(AsmTreatment.class).encode(asmTreatment, context));
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_MOD_TREATMENT.type())) {
            FlowModTreatment flowModTreatment = (FlowModTreatment) extensionTreatment;
            root.put(TYPE, ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_MOD_TREATMENT.name());
            root.setAll(context.codec(FlowModTreatment.class).encode(flowModTreatment, context));
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_REMOVED_TREATMENT.type())) {
            FlowRemovedTreatment flowRemovedTreatment = (FlowRemovedTreatment) extensionTreatment;
            root.put(TYPE, ExtensionTreatmentType.ExtensionTreatmentTypes.FLOW_REMOVED_TREATMENT.name());
            root.setAll(context.codec(FlowRemovedTreatment.class).encode(flowRemovedTreatment, context));
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_BLOCK_MOD_TREATMENT.type())) {
            InstructionBlockModTreatment instructionBlockModTreatment = (InstructionBlockModTreatment) extensionTreatment;
            root.put(TYPE, ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_BLOCK_MOD_TREATMENT.name());
            root.setAll(context.codec(InstructionBlockModTreatment.class).encode(instructionBlockModTreatment, context));
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_TREATMENT.type())) {
            InstructionTreatment instructionTreatment = (InstructionTreatment) extensionTreatment;
            root.put(TYPE, ExtensionTreatmentType.ExtensionTreatmentTypes.INSTRUCTION_TREATMENT.name());
            root.setAll(context.codec(InstructionTreatment.class).encode(instructionTreatment, context));
        } else if (type.equals(ExtensionTreatmentType.ExtensionTreatmentTypes.TABLE_MOD_TREATMENT.type())) {
            TableModTreatment tableModTreatment = (TableModTreatment) extensionTreatment;
            root.put(TYPE, ExtensionTreatmentType.ExtensionTreatmentTypes.TABLE_MOD_TREATMENT.name());
            root.setAll(context.codec(TableModTreatment.class).encode(tableModTreatment, context));
        }
        return root;
    }

    @Override
    public ExtensionTreatment decode(ObjectNode json, CodecContext context) {
        if (json == null || !json.isObject()) {
            return null;
        }

        String type = nullIsIllegal(json.get(TYPE), TYPE + MISSING_MEMBER_MESSAGE).asText();

        throw new UnsupportedOperationException(NOT_SUPPORTED_MESSAGE + type.toString());
    }
}
