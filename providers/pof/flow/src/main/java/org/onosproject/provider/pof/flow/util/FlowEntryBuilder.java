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
package org.onosproject.provider.pof.flow.util;

import org.onosproject.floodlightpof.protocol.OFAddedAndFailedModBase;
import org.onosproject.floodlightpof.protocol.OFFlowAdded;
import org.onosproject.floodlightpof.protocol.OFFlowModBody;
import org.onosproject.floodlightpof.protocol.OFFlowRemoved;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockModBody;
import org.onosproject.floodlightpof.protocol.statistics.OFBlockStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFFlowStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFTableStatisticsReply;
import org.onosproject.floodlightpof.protocol.table.OFTableModBody;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowEntry.FlowEntryState;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRemovedTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;


/**
 * 原有的FlowEtryBuilder只是用于构建FLOW_REMOVED的entry
 *
 * 新增的属于用于构建flowAdded 和 flowFailed相关的flowrule
 *
 * @date 2023年4月6日
 * @author luliangwei 补充
 * @since 2.7.0
 */
public class FlowEntryBuilder {
    /**
     * logger
     */
    private final Logger log = LoggerFactory.getLogger(getClass());

    /**
     * flow removed message
     */
    private OFFlowRemoved removed;

    /**
     * device id
     */
    private final DeviceId deviceId;

    /**
     * flow type enum for flow removed message
     */
    public enum FlowType { FLOW_STAT, TABLE_STAT, BLOCK_STAT,STAT, LIGHTWEIGHT_STAT, REMOVED, MOD }

    /**
     * flow type
     */
    private FlowType type;

    //-------------------------------------------new add properties by luliangwei---------------------------------------

    /**
     * the type of FlowRule.
     */
    private OFFlowAdded.OFFlowType flowType;

    /**
     * error code of failed message.
     */
    private int code;

    /**
     * oringnal data of FlowRule, which is converted to abstract OFMessage when send to sw.
     */
    private OFAddedAndFailedModBase data;

    /**
     * the state of flow rule.
     */
    private FlowEntryState state;

    private final OFFlowStatisticsReply flowStat;
    private final OFTableStatisticsReply tableStat;
    private final OFBlockStatisticsReply blockStat;

    /**
     * constructor for build flow removed entry
     *
     * @param deviceId  deviceId
     * @param removed   flow removed message
     */
    public FlowEntryBuilder(DeviceId deviceId, OFFlowRemoved removed) {
        this.removed = removed;
        this.deviceId = deviceId;
        this.tableStat = null;
        this.flowStat = null;
        this.blockStat = null;
        this.type = FlowType.REMOVED;
    }

    /**
     * constructor for build flowMod, tableMod, instructionBlockMod
     *
     * @param deviceId      deviceId
     * @param flowType      flowRule type (entry, instructionBlock, table)
     */
    public FlowEntryBuilder(DeviceId deviceId, OFFlowAdded.OFFlowType flowType) {
        this.flowType = flowType;
        this.deviceId = deviceId;
        this.tableStat = null;
        this.flowStat = null;
        this.blockStat = null;
        this.removed = null;
    }

    public FlowEntryBuilder(DeviceId deviceId, OFFlowStatisticsReply flowStat) {
        this.flowStat = flowStat;
        this.deviceId = deviceId;
        this.tableStat = null;
        this.removed = null;
        this.blockStat = null;
        this.type = FlowType.FLOW_STAT;
    }

    public FlowEntryBuilder(DeviceId deviceId, OFTableStatisticsReply tableStat) {
        this.tableStat = tableStat;
        this.deviceId = deviceId;
        this.removed = null;
        this.flowStat = null;
        this.blockStat = null;
        this.type = FlowType.TABLE_STAT;
    }

    public FlowEntryBuilder(DeviceId deviceId, OFBlockStatisticsReply blockStat) {
        this.blockStat = blockStat;
        this.deviceId = deviceId;
        this.removed = null;
        this.flowStat = null;
        this.tableStat = null;
        this.type = FlowType.BLOCK_STAT;
    }

    /**
     * build with data
     *
     * @param data  oringnal message data
     * @return  this builder
     */
    public FlowEntryBuilder withData(OFAddedAndFailedModBase data) {
        this.data = data;
        return this;
    }

    /**
     * build with state
     *
     * @param state flow entry state
     * @return  this builder
     */
    public FlowEntryBuilder withState(FlowEntryState state) {
        this.state = state;
        return this;
    }

    /**
     * build with code
     *
     * @param code  the error code of flowrule add failed.
     * @return  this builder
     */
    public FlowEntryBuilder withCode(int code) {
        this.code = code;
        return this;
    }


    /**
     * build entry
     *
     * @return  flow entry
     */
    public FlowEntry build() {
        try {
            if (Objects.nonNull(type)) {
                switch (this.type) {
                    case FLOW_STAT:
                        return createFlowEntryForFlowStat();
                    case TABLE_STAT:
                        return createFlowEntryForTableStat();
                    case REMOVED:
                        return createFlowEntryForFlowRemoved();
                    case BLOCK_STAT:
                        return createFlowEntryForBlockStat();
                    default:
                        return null;
                }
            } else {
                return buildEntry();
            }


        } catch (UnsupportedOperationException e) {
            log.warn("Error building flow entry", e);
            return null;
        }


//        if (Objects.nonNull(type) && Objects.nonNull(removed)) {
//            return createFlowEntryForFlowRemoved();
//        } else {
//            return buildEntry();
//        }
    }

    /**
     * build entry for instruction block, entry , table
     *
     * @return  entry
     */
    private FlowEntry buildEntry() {
        switch (flowType) {
            //FIXME 下面方法中检查type是否未赋值，导致数据库中的type一直为0
            case BLOCK:
                return parseInstructionBlockMod();
            case ENTRY:
                return parseFlowMod();
            case TABLE:
                return parseTableMod();
            default:
                break;
        }
        return null;
    }

    /**
     * parse flow removed message to flow entry.
     *
     * @return  build flow entry
     */
    private FlowEntry createFlowEntryForFlowRemoved() {
        TrafficTreatment.Builder treatment = DefaultTrafficTreatment.builder();
        treatment.extension(new FlowRemovedTreatment(removed.getFlowMetadata()),deviceId);  
    	
        TrafficSelector.Builder selector = DefaultTrafficSelector.builder();
        selector.extension(new OFMatchXSelector(removed.getMatchList()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(removed.getTableId())     
                .withTreatment(treatment.build()) 
                .withSelector(selector.build())
                .withPriority(removed.getPriority())
                .withIdleTimeout(removed.getIdleTimeout())   
                .withHardTimeout(removed.getHardTimeout())
                .withReason(removed.getReason())
                .withCookie(removed.getCookie())
		        .makeStored(false)
		        .build();
        return new DefaultFlowEntry(flowRule, FlowEntryState.REMOVED);

    }

    /**
     * 根据交换机返回的消息，解析成flowrule
     *
     * @return  解析后的flow entry
     */
    private FlowEntry parseFlowMod() {
        // oringnal data of FlowRule, which is converted to OFFlowMod when send to sw.
        OFFlowModBody message = (OFFlowModBody) this.data;

        OFMatchXSelector selector = new OFMatchXSelector(message.getMatchList());
        TrafficSelector.Builder tratticSelectorBuilder = DefaultTrafficSelector.builder()
                .extension(selector, deviceId);

        FlowModTreatment flowModTreatment = new FlowModTreatment(message.getInstructionBlockCookie());
        flowModTreatment.setBytes2FlowMetadata(message.getFlowMetadata());
        //flowModTreatment.setFlowmetadaLen(message.getFlowMetadataLen());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder()
                .extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withCookie(message.getCookie())
                .forTable(message.getTableId())
                .withPriority(message.getPriority())
                .withSelector(tratticSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .withHardTimeout(message.getHardTimeout())
                .withIdleTimeout(message.getIdleTimeout())
                .makePermanent()
                .build();
        DefaultFlowEntry entry = new DefaultFlowEntry(flowRule, flowType.ordinal(), code);
        entry.setState(state);
        return entry;
    }

    /**
     * 根据交换机反馈信息解析成flow entry
     *
     * @return  解析后的flow entry
     */
    private FlowEntry parseTableMod() {
        // oringnal data of FlowRule, which is converted to OFTableMod when send to sw.
        OFTableModBody message = (OFTableModBody) this.data;

        OFMatch20Selector selector = new OFMatch20Selector(message.getMatchFieldList());
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder()
                .extension(selector, deviceId);

        TableModTreatment treatment = new TableModTreatment(message.getTableType(),
                message.getTableSize(),
                message.getFlowMetadataLen(),
                message.getSlotId(),
                message.getTableName(),
                message.getDefaultIblockCookie());
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder()
                .extension(treatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(message.getTableId())
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        DefaultFlowEntry entry = new DefaultFlowEntry(flowRule, flowType.ordinal(), code);
        entry.setState(state);
        return entry;
    }

    /**
     * 根据交换机反馈的消息，转换成flow entry
     *
     * @return  消息转换后的flow entry
     */
    private FlowEntry parseInstructionBlockMod() {
        // oringnal data of FlowRule, which is converted to OFTableMod when send to sw.
        OFInstructionBlockModBody message = (OFInstructionBlockModBody) this.data;

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment(message.getInstructionList());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder()
                .extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withCookie(message.getCookie())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        DefaultFlowEntry entry = new DefaultFlowEntry(flowRule, flowType.ordinal(), code);
        entry.setState(state);
        return entry;
    }

    /**
     * 根据获取到的block_stats，转换成flow entry
     *
     * @return  消息转换后的flow entry
     */
    private FlowEntry createFlowEntryForBlockStat() {

        TrafficTreatment.Builder treatment = DefaultTrafficTreatment.builder();
        treatment.extension(new InstructionBlockModTreatment(blockStat.getInstructionList()),deviceId);

        TrafficSelector.Builder selector = DefaultTrafficSelector.builder();

        FlowRule flowRule = new PofFlowRuleBuilder()
                .withCookie(blockStat.getCookie())
                .forDevice(deviceId)
                .forTable(blockStat.getRelatedTableId())
                .withTreatment(treatment.build())
                .withSelector(selector.build())
                .build();
        return new DefaultFlowEntry(flowRule, FlowEntryState.ADDED);

    }

    /**
     * 根据获取到的table_stats，转换成flow entry
     *
     * @return  消息转换后的flow entry
     */
    private FlowEntry createFlowEntryForTableStat() {

        TrafficSelector.Builder selector = DefaultTrafficSelector.builder();
        selector.extension(new OFMatch20Selector(tableStat.getMatchFieldList()),deviceId);

        TrafficTreatment.Builder treatment = DefaultTrafficTreatment.builder();
        treatment.extension(new TableModTreatment(OFTableType.values()[tableStat.getType()],tableStat.getSize(),tableStat.getFlowMetadataLength(),tableStat.getTableName(),tableStat.getBlockCookie()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .withCookie(tableStat.getCookie())
                .forDevice(deviceId)
                .forTable(tableStat.getTableId())
                .withTreatment(treatment.build())
                .withSelector(selector.build())
                .withCounter(tableStat.getCounter())
                .build();
        return new DefaultFlowEntry(flowRule, FlowEntryState.ADDED);

    }

    /**
     * 根据获取到的flow_stats，转换成flow entry
     *
     * @return  消息转换后的flow entry
     */
    private FlowEntry createFlowEntryForFlowStat() {

        TrafficSelector.Builder selector = DefaultTrafficSelector.builder();
        selector.extension(new OFMatchXSelector(flowStat.getMatchList()),deviceId);

        TrafficTreatment.Builder treatment = DefaultTrafficTreatment.builder();
        treatment.extension(new FlowModTreatment(flowStat.getBlockCookie(),flowStat.getFlowMetadata()),deviceId);


        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(flowStat.getTableId())
                .withTreatment(treatment.build())
                .withSelector(selector.build())
                .withPriority(flowStat.getPriority())
                .withCookie(flowStat.getCookie())
                .makeTemporary(flowStat.getIdleTimeout())
                .withHardTimeout(flowStat.getHardTimeout())
                .withCounter(flowStat.getCounter())
                .build();

        return new DefaultFlowEntry(flowRule, FlowEntryState.ADDED);

    }
}
