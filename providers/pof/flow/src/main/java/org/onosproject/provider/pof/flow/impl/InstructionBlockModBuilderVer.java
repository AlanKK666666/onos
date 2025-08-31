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
package org.onosproject.provider.pof.flow.impl;

import org.onosproject.floodlightpof.protocol.OFInstructionBlockMod;
import org.onosproject.floodlightpof.protocol.OFInstructionModCommand;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.protocol.action.OFAction;
import org.onosproject.floodlightpof.protocol.factory.BasicFactory;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;

import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.driver.DriverService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.Criterion;

import org.onosproject.net.flow.instructions.Instruction;

import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;

import org.onosproject.net.flow.instructions.Instructions.ExtensionInstructionWrapper;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEntry;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;


/**
 * Flow mod builder for OpenFlow 1.3+.
 */
public class InstructionBlockModBuilderVer extends InstructionBlockModBuilder {

    private static final Logger log = LoggerFactory.getLogger(InstructionBlockModBuilderVer.class);

    private TrafficSelector selector;
    private TrafficTreatment treatment;
    private FlowRule flowRule;
    
    private DeviceId deviceId;
    private int flowEntryId;
    private byte tableId = (byte)(-1);
    private FlowRuleBatchEntry.FlowRuleOperation operation;

    /**
     * Constructor for a flow mod builder for OpenFlow 1.3.
     *
     * @param flowRule the flow rule to transform into a flow mod
     * @param factory the OpenFlow factory to use to build the flow mod
     * @param xid the transaction ID
     * @param driverService the device driver service
     */
    protected InstructionBlockModBuilderVer(FlowRule flowRule, BasicFactory factory,                                 
                                  Optional<Long> xid, Optional<DriverService> driverService,FlowRuleBatchEntry.FlowRuleOperation operation) {
        super(flowRule, factory, xid, driverService,operation);

        this.flowRule = flowRule;
        this.selector = flowRule.selector();
        this.treatment = flowRule.treatment();
        this.deviceId = flowRule.deviceId();
        this.flowEntryId = (int) flowRule.id().value();
//        this.slotId = flowRule.slotId();
        this.tableId = (byte)(-1);
        this.operation = operation;
    }


    @Override
    public OFInstructionBlockMod buildInstructionMod() {
        List<OFInstruction> insList = buildInstruction();
        //add flow entry
        return instruction(deviceId, insList,  (long)flowRule().id().value());
    }

    private OFInstructionBlockMod instruction(DeviceId deviceID, 
                                   List<OFInstruction> instructionList,
                                   long cookie) {

 
        OFInstructionBlockMod newInstruction = new OFInstructionBlockMod();
        
        
        newInstruction.setInstructionNum((byte) instructionList.size());
        newInstruction.setInstructionList(instructionList);
        
        switch (operation) {
	        case ADD:
	        	newInstruction.setCommand(OFInstructionModCommand.POFFC_ADD);
	        	break;
	        case MODIFY:
	        	newInstruction.setCommand(OFInstructionModCommand.POFFC_MODIFY);
	        	break;
	        case REMOVE:
	        	newInstruction.setCommand(OFInstructionModCommand.POFFC_DELETE);
	        	break;
	        default:
	        	log.error("Unsupported batch operation {}",operation);
	        	break;
    	}
        
        newInstruction.setCookie(cookie);
        newInstruction.setCookieMask(0);
        newInstruction.setSlotId((short)(-1));
        newInstruction.setRelatedTableId((byte)(-1));

        return newInstruction;
    }

    private List<OFInstruction> buildInstruction() {
    	List<OFInstruction> inss = new ArrayList<OFInstruction>();
        if (treatment == null) {
            return Collections.emptyList();
        }
        
        for(Instruction ins:((DefaultTrafficTreatment) treatment).allInstructions()) {
        	if(ins instanceof ExtensionInstructionWrapper) {
        		ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();
        		inss = ((InstructionBlockModTreatment) extensionTreatment).getIns();
        	}
        }
        

        return inss;
    }

}
