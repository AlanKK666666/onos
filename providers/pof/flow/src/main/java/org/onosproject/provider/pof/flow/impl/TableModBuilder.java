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
import org.onosproject.floodlightpof.protocol.factory.BasicFactory;
import org.onosproject.net.DeviceId;
import org.onosproject.net.driver.DriverService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEntry;

import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;

import org.slf4j.Logger;

import java.util.Optional;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * Builder for OpenFlow flow mods based on FlowRules.
 */
public abstract class TableModBuilder {

    private static final Logger log = getLogger(TableModBuilder.class);

    //private final OFFactory factory;
    //wenjian
    private final BasicFactory factory;
    //wenjian
    private final FlowRule flowRule;
    private final TrafficSelector selector;
    protected final Long xid;
    protected final Optional<DriverService> driverService;
    protected final DeviceId deviceId;
    private final FlowRuleBatchEntry.FlowRuleOperation operation;

    /**
     * Creates a new flow mod builder.
     *
     * @param flowRule the flow rule to transform into a flow mod
     * @param factory the OpenFlow factory to use to build the flow mod
     * @param xid the transaction ID
     * @param driverService the device driver service
     * @return the new flow mod builder
     */
    public static TableModBuilder builder(FlowRule flowRule,
                                         BasicFactory factory,                                         
                                         Optional<Long> xid,
                                         Optional<DriverService> driverService,
                                         FlowRuleBatchEntry.FlowRuleOperation operation) {
        /*wenjian
        switch (factory.getVersion()) {
        case OF_10:
            return new FlowModBuilderVer10(flowRule, factory, xid, driverService);
        case OF_13:
            return new FlowModBuilderVer20(flowRule, factory, xid, driverService);
        default:
            throw new UnsupportedOperationException(
                    "No flow mod builder for protocol version " + factory.getVersion());
        }
        wenjian*/
        return new TableModBuilderVer(flowRule, factory,  xid, driverService,operation);
    }

    /**
     * Constructs a flow mod builder.
     *
     * @param flowRule the flow rule to transform into a flow mod
     * @param factory the OpenFlow factory to use to build the flow mod
     * @param driverService the device driver service
     * @param xid the transaction ID
     */
    protected TableModBuilder(FlowRule flowRule, BasicFactory factory, Optional<Long> xid,
                             Optional<DriverService> driverService,FlowRuleBatchEntry.FlowRuleOperation operation) {
        this.factory = factory;
        this.flowRule = flowRule;
        this.selector = flowRule.selector();
        this.xid = xid.orElse(0L);
        this.driverService = driverService;
        this.deviceId = flowRule.deviceId();
        this.operation = operation;
    }

    
    public abstract OFTableMod buildTableMod();

   

    /**
     * Returns the flow rule for this builder.
     *
     * @return the flow rule
     */
    protected FlowRule flowRule() {
        return flowRule;
    }

    /**
     * Returns the factory used for building OpenFlow constructs.
     *
     * @return the factory
     */
    protected BasicFactory factory() {
        return factory;
    }



}
