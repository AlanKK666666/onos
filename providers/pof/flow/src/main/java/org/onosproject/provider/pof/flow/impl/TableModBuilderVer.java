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
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.action.OFAction;
import org.onosproject.floodlightpof.protocol.factory.BasicFactory;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;

import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.protocol.table.OFTableMod.OFTableModCmd;
import org.onosproject.net.DeviceId;
import org.onosproject.net.driver.DriverService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.Criterion;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DefaultTrafficSelector;

import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.OFMatch20Selector;

import org.onosproject.floodlightpof.protocol.table.OFFlowTable;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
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

import org.onosproject.net.flow.instructions.Instructions.ExtensionInstructionWrapper;
import org.onosproject.net.flow.criteria.Criterion.Type;
import org.onosproject.net.flow.criteria.ExtensionCriterion;


/**
 * Flow mod builder for OpenFlow 1.3+.
 */
public class TableModBuilderVer extends TableModBuilder {

    private static final Logger log = LoggerFactory.getLogger(TableModBuilderVer.class);
    private static final int OFPCML_NO_BUFFER = 0xffff;

    private TrafficSelector selector;
    private TrafficTreatment treatment;
    private FlowRule flowRule;
    
    private DeviceId deviceId;
    private byte tableId;
    private FlowRuleBatchEntry.FlowRuleOperation operation;
//
    /**
     * Constructor for a flow mod builder for OpenFlow 1.3.
     *
     * @param flowRule the flow rule to transform into a flow mod
     * @param factory the OpenFlow factory to use to build the flow mod
     * @param xid the transaction ID
     * @param driverService the device driver service
     */
    protected TableModBuilderVer(FlowRule flowRule, BasicFactory factory,                                 
                                  Optional<Long> xid, Optional<DriverService> driverService,FlowRuleBatchEntry.FlowRuleOperation operation) {
        super(flowRule, factory, xid, driverService,operation);

        this.flowRule = flowRule;
        this.selector = flowRule.selector();
        this.treatment = flowRule.treatment();
        this.deviceId = flowRule.deviceId();
//        this.flowEntryId = (int) flowRule.id().value();
        this.tableId = (byte)flowRule.tableId();
        this.operation = operation;
    }


    @Override
    public OFTableMod buildTableMod() {
    	TableModTreatment treat = getPara();
    	OFMatch20Selector select = getMatchList();
    	      
        //add flow entry
        return flowTable(deviceId, treat, select, (long)flowRule().id().value());
    }

    private OFTableMod flowTable(DeviceId deviceID, TableModTreatment treat,OFMatch20Selector select,long cookie) {

    	OFTableMod tablemod = new OFTableMod();
//    	OFFlowTable ofFlowTable = new OFFlowTable();
        
    	tablemod.setCookie(cookie);
    	tablemod.setCookieMask((long)0);
    	
    	switch (operation) {
	        case ADD:
	        	tablemod.setCommand(OFTableMod.OFTableModCmd.OFPTC_ADD);
	        	break;
	        case MODIFY:
	        	tablemod.setCommand(OFTableMod.OFTableModCmd.OFPTC_MODIFY);
	        	break;
	        case REMOVE:
	        	tablemod.setCommand(OFTableMod.OFTableModCmd.OFPTC_DELETE);
	        	break;
	        default:
	        	log.error("Unsupported batch operation {}",operation);
	        	break;
		}
        // TODO
        tablemod.setFlags(OFModFlags.TableModFlags.getValue(treat.getFlags()));
    	tablemod.setTableId(tableId);
    	tablemod.setSlotId(treat.getSlotId());
    	tablemod.setTableType(treat.getTableType());
        
    	tablemod.setTableSize(treat.getTableSize());
    	tablemod.setTableName(treat.getTableName());  
    	tablemod.setFlowMetadataLen(treat.getflowMetadataLen());
    	tablemod.setDefaultIblockCookie(treat.getDefaultIblockCookie());
        List<OFMatch20> matchList = select.getMatchList();
        byte fieldNum = (byte) matchList.size();
        short keyLength = 0;
        for (OFMatch20 field : matchList) {
            keyLength += field.getLength();
        }

        
        tablemod.setKeyLength(keyLength);
        tablemod.setMatchFieldNum(fieldNum);
        tablemod.setMatchFieldList(matchList);
        
        return tablemod ;
    }

   
    private TableModTreatment getPara() {
    	TableModTreatment treat = null;
        if (treatment == null) {
            log.info("++++ treatment is null");
        }
        
        for(Instruction ins:((DefaultTrafficTreatment) treatment).allInstructions()) {
        	if(ins instanceof ExtensionInstructionWrapper) {
        		ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();
        		treat = (TableModTreatment) extensionTreatment;
        	}
        }
        
       return treat;
    }
    
    private OFMatch20Selector getMatchList() {
    	OFMatch20Selector select = null;
        if (selector == null) {
            log.info("++++ selector is null");
        }
        ExtensionCriterion extensionSelector=(ExtensionCriterion)((DefaultTrafficSelector)selector).getCriterion(Type.EXTENSION);
        select = (OFMatch20Selector)(extensionSelector.extensionSelector());

       return select;
    }

}
