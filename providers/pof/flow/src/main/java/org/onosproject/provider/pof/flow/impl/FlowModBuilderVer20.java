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

import org.onosproject.floodlightpof.protocol.OFFlowMod;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.protocol.OFModFlags;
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
import org.onosproject.net.flow.DefaultTrafficSelector;


import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.pof.AsmTreatment;
import org.onosproject.net.flow.instructions.Instructions.ExtensionInstructionWrapper;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.pof.OFMatchXSelector;

import org.onosproject.net.flow.criteria.Criterion.Type;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEntry;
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
public class FlowModBuilderVer20 extends FlowModBuilder {

    private static final Logger log = LoggerFactory.getLogger(FlowModBuilderVer20.class);
    private TrafficSelector selector;
    private TrafficTreatment treatment;
    private FlowRule flowRule;
    private DeviceId deviceId;
    private int flowEntryId;
    private int tableId;
    private FlowRuleBatchEntry.FlowRuleOperation operation;

    /**
     * Constructor for a flow mod builder for OpenFlow 1.3.
     *
     * @param flowRule the flow rule to transform into a flow mod
     * @param factory the OpenFlow factory to use to build the flow mod
     * @param xid the transaction ID
     * @param driverService the device driver service
     */
    protected FlowModBuilderVer20(FlowRule flowRule, BasicFactory factory,
                                  
                                  Optional<Long> xid, Optional<DriverService> driverService,FlowRuleBatchEntry.FlowRuleOperation operation) {
        super(flowRule, factory, xid, driverService,operation);

        this.flowRule = flowRule;
        this.selector = flowRule.selector();
        this.treatment = flowRule.treatment();
        this.deviceId = flowRule.deviceId();
        this.flowEntryId = (int) flowRule.id().value();
        this.tableId = flowRule.tableId();
        this.operation = operation;
    }


    @Override
    public OFFlowMod buildFlowMod() {

    	FlowModTreatment treat =getPara();
    	OFMatchXSelector select = getMatchList();
        
        return flowEntry(deviceId, flowRule().priority(), true, (short)flowRule().hardTimeout(), (short)flowRule().timeout(),(long)flowRule().id().value(),treat,select);
    }

    private OFFlowMod flowEntry(DeviceId deviceID,                                  
                                   int priority, boolean counterEnable,short hardTimeout,short timeout,long cookie, FlowModTreatment treat,OFMatchXSelector select) {
    	
  

        OFFlowMod newFlowEntry = new OFFlowMod();
        List<OFMatchX> matchList = select.getMatchList();

        newFlowEntry.setCookie(cookie);
        newFlowEntry.setCookieMask((long)0);
        newFlowEntry.setCounterCookie(treat.getCounterCookie());
        newFlowEntry.setInstructionBlockCookie(treat.getInstructionBlockCookie());

        newFlowEntry.setTableId((byte)tableId);

        newFlowEntry.setSlotId(treat.getSlotId());
        switch (operation) {
	        case ADD:
	        	newFlowEntry.setCommand((byte) OFFlowMod.OFFlowEntryCmd.OFPFC_ADD.ordinal());
	        	break;
	        case MODIFY:
	        	newFlowEntry.setCommand((byte) OFFlowMod.OFFlowEntryCmd.OFPFC_MODIFY.ordinal());
	        	break;
	        case REMOVE:
	        	newFlowEntry.setCommand((byte) OFFlowMod.OFFlowEntryCmd.OFPFC_DELETE.ordinal());
	        	break;
	        default:
	        	log.error("Unsupported batch operation {}",operation);
	        	break;
		}
        
        newFlowEntry.setHardTimeout(hardTimeout);
        newFlowEntry.setIdleTimeout(timeout);
        newFlowEntry.setPriority(priority);
        newFlowEntry.setMatchFieldNum((byte) matchList.size());
        newFlowEntry.setIndex(treat.getIndex());
        // newFlowEntry.setFlags((short) 1);
        newFlowEntry.setFlags(OFModFlags.FlowModFlags.getValue(treat.getFlags()));
        newFlowEntry.setFlowMetadata(treat.getFlowMetadata());
        newFlowEntry.setFlowMetadataLen(treat.getFlowMetadataLen());
        newFlowEntry.setMatchList(matchList);
        
        return newFlowEntry;
    }


    private OFMatchXSelector getMatchList() {
    	OFMatchXSelector select = null;
    	ExtensionCriterion extensionSelector=(ExtensionCriterion)((DefaultTrafficSelector)selector).getCriterion(Type.EXTENSION);
        if (selector == null) {
        	log.info("++++ selector is null");
        }
        select = (OFMatchXSelector)(extensionSelector.extensionSelector());
	  
       return select;
    }



    private FlowModTreatment getPara() {
    	FlowModTreatment treat = null;
        if (treatment == null) {
        	log.info("++++ treatment is null");
        }
        for(Instruction ins:((DefaultTrafficTreatment) treatment).allInstructions()) {
        	if(ins instanceof ExtensionInstructionWrapper) {
        		ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();
        		treat = (FlowModTreatment) extensionTreatment;
        	}
        }
 
       return treat;
    }

}
