/*
 * Copyright 2014-present Open Networking Foundation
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

import com.google.common.hash.Funnel;
import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import com.google.common.hash.Hasher;


import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.core.GroupId;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.protocol.String2Bytes;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.pof.AsmTreatment;

import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.DefaultFlowRule.Builder;
import org.onosproject.net.flow.FlowRule.FlowRemoveReason;
import org.onosproject.net.flow.criteria.Criterion;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.net.flow.TableId;

import org.onosproject.pof.OFMatchXSelector;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.pof.FlowRuleType;

import java.util.List;
import java.util.Objects;
import java.lang.Long;

import static com.google.common.base.MoreObjects.toStringHelper;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static org.onosproject.net.flow.TableId.Type.INDEX;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.flow.instructions.Instructions.ExtensionInstructionWrapper;
import org.onosproject.net.flow.criteria.Criterion.Type;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.pof.FlowRemovedTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PofFlowRuleBuilder implements FlowRule.Builder {

    private FlowId flowId = FlowId.valueOf(Long.MAX_VALUE);
    private ApplicationId appId;
    private Integer priority = 0;
    private DeviceId deviceId;
    private TableId tableId = IndexTableId.of(0);
    private TrafficSelector selector = DefaultTrafficSelector.builder().build();
    private TrafficTreatment treatment = DefaultTrafficTreatment.builder().build();
    private Integer timeout = 0;
    private Boolean permanent = true;
    private Integer hardTimeout = 0;
    private FlowRemoveReason reason = FlowRemoveReason.NO_REASON;
    private Boolean stored = true;
    private short type = FlowRuleType.FLOW_MOD;
    private static final Logger log = LoggerFactory.getLogger(PofFlowRuleBuilder.class);
    private long counter;

    @Override
    public FlowRule.Builder withCookie(long cookie) {
        this.flowId = FlowId.valueOf(cookie);
        return this;
    }

    @Override
    public FlowRule.Builder makeStored(boolean stored) {
        this.stored = stored;
        return this;
    }

    @Override
    public FlowRule.Builder fromApp(ApplicationId appId) {
        this.appId = appId;
        return this;
    }

    @Override
    public FlowRule.Builder withPriority(int priority) {
        this.priority = priority;
        return this;
    }

    @Override
    public FlowRule.Builder forDevice(DeviceId deviceId) {
        this.deviceId = deviceId;
        return this;
    }

    @Override
    public FlowRule.Builder forTable(int tableId) {
        this.tableId = IndexTableId.of(tableId);
        return this;
    }

    @Override
    public FlowRule.Builder forTable(TableId tableId) {
        this.tableId = tableId;
        return this;
    }

    @Override
    public FlowRule.Builder withSelector(TrafficSelector selector) {
        this.selector = selector;
        return this;
    }

    @Override
    public FlowRule.Builder withTreatment(TrafficTreatment treatment) {
        this.treatment = checkNotNull(treatment);
        return this;
    }

    @Override
    public FlowRule.Builder makePermanent() {
        this.timeout = 0;
        this.permanent = true;
        return this;
    }

    @Override
    public FlowRule.Builder makeTemporary(int timeout) {
        this.permanent = false;
        this.timeout = timeout;
        return this;
    }

    @Override
    public FlowRule.Builder withHardTimeout(int timeout) {
        this.permanent = false;
        this.hardTimeout = timeout;
//        this.timeout = 0;
        return this;
    }

    @Override
    public FlowRule.Builder withReason(FlowRemoveReason reason) {
        this.reason = reason;
        return this;
    }

    @Override
    public FlowRule.Builder withCounter(long counter) {
        this.counter = counter;
        return this;
    }

    @Override
    public FlowRule build() {
        FlowId localFlowId;
        checkNotNull(tableId, "Table id cannot be null");

        if (flowId.equals(FlowId.valueOf(Long.MAX_VALUE)) == false) {

            localFlowId = flowId;
        } else {

//			localFlowId = FlowId.valueOf(Hashing.sha256()& 0xffffffff00000000L+Hashing.md5()& 0x00000000ffffffffL );
            localFlowId = FlowId.valueOf(combineInt2Long(hash(Hashing.md5()),hash(Hashing.sha256())));

        }

        for(Instruction ins:((DefaultTrafficTreatment) treatment).allInstructions()) {
            if(ins instanceof ExtensionInstructionWrapper) {
                ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();

                if(extensionTreatment instanceof AsmTreatment) {
                    type = FlowRuleType.ASM_MOD;

                }else if(extensionTreatment instanceof FlowModTreatment) {
                    type = FlowRuleType.FLOW_MOD;

                }else if(extensionTreatment instanceof InstructionBlockModTreatment) {
                    type = FlowRuleType.INSTRUCTION_BLOCK_MOD;

                }else if(extensionTreatment instanceof TableModTreatment) {
                    type = FlowRuleType.TABLE_MOD;

                }else if(extensionTreatment instanceof FlowRemovedTreatment) {
                    type = FlowRuleType.FLOW_REMOVED;

                }

            }
        }

//		return new DefaultFlowRule(new PofFlowRule(deviceId, selector, treatment, priority, localFlowId, permanent, timeout,
//				hardTimeout, stored,reason, tableId,type));
        if (appId == null) {
            appId = new DefaultApplicationId(3000, "default app");
        }
        return new DefaultFlowRule(new PofFlowRule(deviceId, selector, treatment, priority, appId.id(), localFlowId, permanent, timeout,
                hardTimeout, stored, reason, tableId, type));
    }

    private long combineInt2Long(int low, int high) {
           return ((long)low & 0xFFFFFFFFl) | (((long)high << 32) & 0xFFFFFFFF00000000l);
    }

    private static byte[] toBytes(String str) {
        byte[] by;

        by = String2Bytes.hexStringToBytes(str);

        return by;
    }
 
    private int hash(HashFunction hashFunction) {

        HashCode hashCode = null;
//    	Funnel<OFMatchXSelector> selectorFunnel = (from, into) -> from.getMatchList()
//                .forEach(c -> into.putUnencodedChars(c.toString()));
//    	
//    	Funnel<InstructionBlockModTreatment> instructionFunnel = (from, into) -> from.getIns()
//                .forEach(c -> into.putUnencodedChars(c.toString()));
        byte tableid = ((IndexTableId)tableId).id().byteValue();
        for(Instruction ins:((DefaultTrafficTreatment) treatment).allInstructions()) {
            if(ins instanceof ExtensionInstructionWrapper) {
                ExtensionTreatment extensionTreatment=((ExtensionInstructionWrapper)ins).extensionInstruction();
                ExtensionCriterion extensionSelector=(ExtensionCriterion)((DefaultTrafficSelector)selector).getCriterion(Type.EXTENSION);

                if(extensionTreatment instanceof AsmTreatment) {

                    hashCode = hashFunction.newHasher()
//    	                    .putUnencodedChars(deviceId.toString())                        
                            .putBytes(((AsmTreatment) extensionTreatment).getAsmBinary())
                            .hash();

                }else if(extensionTreatment instanceof FlowModTreatment) {
                    List<OFMatchX> matchx = ((OFMatchXSelector)(extensionSelector.extensionSelector())).getMatchList();

                    Hasher ha= hashFunction.newHasher()
                            .putByte(tableid)
                            .putShort(priority.shortValue());
                    for(OFMatchX match : matchx){
                        String valuee = match.toBytesString();
                        ha.putBytes(toBytes(valuee));
                    }

                    hashCode = 	ha.hash();

                }else if(extensionTreatment instanceof InstructionBlockModTreatment) {
                    byte related_table_id = (byte)0xff;
                    List<OFInstruction> instr = ((InstructionBlockModTreatment) extensionTreatment).getIns();
                    Hasher ha= hashFunction.newHasher()
                            .putByte(related_table_id);

                    for(OFInstruction inss : instr){
                        String valuee = inss.toBytesString();
                        ha.putBytes(toBytes(valuee));
                    }

                    hashCode = 	ha.hash();

                }else if(extensionTreatment instanceof TableModTreatment) {
                    hashCode = hashFunction.newHasher()
                              .putByte(tableid)
                              .hash();

                }else if(extensionTreatment instanceof FlowRemovedTreatment) {
                    return 0;

                }

            }
        }
        return hashCode.asInt();
    }


    public class PofFlowRule implements FlowRule {

        private final DeviceId deviceId;
        private final int priority;
        private final TrafficSelector selector;
        private final TrafficTreatment treatment;
        private final long created;

        private final FlowId id;

        private final Short appId;

        private final int timeout;
        private final boolean permanent;
        private final int hardTimeout;
        private final FlowRemoveReason reason;
        private final GroupId groupId;
        private final boolean stored;
        private final TableId tableId;
        private final short type;
        private final long counter;


        public PofFlowRule(FlowRule rule) {
            this.deviceId = rule.deviceId();
            this.priority = rule.priority();
            this.selector = rule.selector();
            this.treatment = rule.treatment();
            this.appId = rule.appId();
            this.groupId = rule.groupId();
            this.id = rule.id();
            this.timeout = rule.timeout();
            this.hardTimeout = rule.hardTimeout();
            this.reason = rule.reason();
            this.permanent = rule.isPermanent();
            this.stored = rule.isStored();
            this.created = System.currentTimeMillis();
            this.tableId = rule.table();
            this.type = rule.type();
            this.counter = rule.counter();
        }
        private PofFlowRule(DeviceId deviceId, TrafficSelector selector,
                            TrafficTreatment treatment, Integer priority,short appId,
                            FlowId flowId, Boolean permanent, Integer timeout, Integer hardTimeout,
                            Boolean stored, FlowRemoveReason reason, TableId tableId,short type) {

            this.deviceId = deviceId;
            this.selector = selector;
            this.treatment = treatment;
            this.priority = priority;
            this.appId = appId;
            this.id = flowId;
            this.permanent = permanent;
            this.timeout = timeout;
            this.hardTimeout = hardTimeout;
            this.reason = reason;
            this.stored = stored;
            this.tableId = tableId;
            this.created = System.currentTimeMillis();
            this.type = type;
            this.counter = 0;

            //FIXME: fields below will be removed.
            this.groupId = new GroupId(0);
        }

        @Deprecated
        private PofFlowRule(DeviceId deviceId, TrafficSelector selector,
                TrafficTreatment treatment, Integer priority,
                FlowId flowId, Boolean permanent, Integer timeout, Integer hardTimeout,
                Boolean stored, FlowRemoveReason reason, TableId tableId,short type) {

                this.deviceId = deviceId;
                this.selector = selector;
                this.treatment = treatment;
                this.priority = priority;
                this.appId = (short) (flowId.value() >>> 48);
                this.id = flowId;
                this.permanent = permanent;
                this.timeout = timeout;
                this.hardTimeout = hardTimeout;
                this.reason = reason;
                this.stored = stored;
                this.tableId = tableId;
                this.created = System.currentTimeMillis();
                this.type = type;
                this.counter = 0;
                //FIXME: fields below will be removed.
                this.groupId = new GroupId(0);
        }

        @Override
        public FlowId id() {
            return id;
        }

        @Override
        public short appId() {
            return appId;
        }

        @Override
        public GroupId groupId() {
            return groupId;
        }

        @Override
        public int priority() {
            return priority;
        }

        @Override
        public long counter() {
            return counter;
        }

        @Override
        public DeviceId deviceId() {
            return deviceId;
        }

        @Override
        public TrafficSelector selector() {
            return selector;
        }

        @Override
        public TrafficTreatment treatment() {
            return treatment;
        }

        @Override
        public short type() {
            return type;
        }


        /*
         * The priority and statistics can change on a given treatment and selector
         *
         * (non-Javadoc)
         *
         * @see java.lang.Object#equals(java.lang.Object)
         */
        @Override
        public int hashCode() {
            //TODO
            return (int)(id.value());
//	        return Objects.hash(deviceId, tableId, id);
        }

        //FIXME do we need this method in addition to hashCode()?
        private int hash() {
            return (int)(id.value());
//	        return Objects.hash(deviceId, tableId, id);
        }

        /*
         * The priority and statistics can change on a given treatment and selector
         *
         * (non-Javadoc)
         *
         * @see java.lang.Object#equals(java.lang.Object)
         */
        //flowremoved
        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj instanceof PofFlowRule) {
                PofFlowRule that = (PofFlowRule) obj;

                if(that.type == FlowRuleType.ASM_MOD) {

                    return Objects.equals(deviceId, that.deviceId) &&
                            Objects.equals(selector, that.selector) &&
                            Objects.equals(tableId, that.tableId);

                }else if(that.type == FlowRuleType.FLOW_MOD) {
                    return Objects.equals(deviceId, that.deviceId) &&
                            Objects.equals(selector, that.selector) &&
                            Objects.equals(tableId, that.tableId);



                }else if(that.type == FlowRuleType.INSTRUCTION_BLOCK_MOD) {
                    return Objects.equals(deviceId, that.deviceId) &&
                            Objects.equals(selector, that.selector) &&
                            Objects.equals(tableId, that.tableId);

                }else if(that.type == FlowRuleType.TABLE_MOD) {
                    return Objects.equals(deviceId, that.deviceId) &&
                            Objects.equals(tableId, that.tableId);

                }else if(that.type == FlowRuleType.FLOW_REMOVED) {
                    return Objects.equals(deviceId, that.deviceId) &&
                            Objects.equals(selector, that.selector) &&
                            Objects.equals(tableId, that.tableId);


                }
            }
            return false;
        }

        @Override
        public boolean exactMatch(FlowRule rule) {
            return this.equals(rule) &&
                    Objects.equals(this.id, rule.id()) &&
                    Objects.equals(this.treatment, rule.treatment());
        }

        @Override
        public String toString() {
            return toStringHelper(this)
                    .add("id", Long.toHexString(id.value()))
                    .add("deviceId", deviceId)
                    .add("priority", priority)
                    .add("selector", selector.criteria())
                    .add("treatment", treatment == null ? "N/A" : treatment)
                    .add("tableId", tableId)
                    .add("created", created)
                    .toString();
        }

        @Override
        public int timeout() {
            return timeout;
        }

        @Override
        public int hardTimeout() {
            return hardTimeout;
        }

        @Override
        public FlowRemoveReason reason() {
            return reason;
        }

        @Override
        public boolean isPermanent() {
            return permanent;
        }

        @Override
        public boolean isStored() {
            return stored;
        }

        @Override
        public int tableId() {
            // Workaround until we remove this method. Deprecated in Loon.
            return tableId.type() == INDEX ? ((IndexTableId) tableId).id() : tableId.hashCode();
        }

        @Override
        public TableId table() {
            return tableId;
        }

        /**
         * Returns the wallclock time that the flow was created.
         *
         * @return creation time in milliseconds since epoch
         */
        public long created() {
            return created;
        }

    }
}


