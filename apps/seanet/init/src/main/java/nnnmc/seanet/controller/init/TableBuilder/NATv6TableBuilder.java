package nnnmc.seanet.controller.init.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.init.TableBuilder.Common.*;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import nnnmc.seanet.common.constants.CommonConstants;

/**
 * 完成NATv6主机表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class NATv6TableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(NATv6TableBuilder.class);

    public NATv6TableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new ExtAddrTableBuilder();
    }

    //TableMode状态
    private class InsblockState extends TableState{

        public InsblockState(){
            // //生成流表构造函数
             FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildGotoHostInsBlock(deviceId,appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInsBlock(deviceId,appId);

            // //添加流表构造函数
             addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entryInsblock);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState(){
            //若无下一条表项，本状态结束，转入TableModState
            if(!hasNextFlowRule()){
                this.end();
            }
            return new TableModState();
        }
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildNATV6Table(deviceId,NATV6_TABLE_ID,appId);
            //添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState(){
            this.end();
            return new EntryState();
        }
    }
    //Entry状态
    private class EntryState extends TableState{

        public EntryState(){
            // //生成流表构造函数
            FlowRuleBuilder entry = (deviceId, appId) -> buildGateWayOutEntry(deviceId,appId);
            FlowRuleBuilder entry1 = (deviceId, appId) -> buildXeToXeEntry(deviceId,appId);
            FlowRuleBuilder entry2 = (deviceId, appId) -> buildXeToNMRSEntry(deviceId,appId);
            FlowRuleBuilder entry3 = (deviceId, appId) -> buildXeEntry(deviceId,appId);

            // //添加流表构造函数
            addFlowRuleBuilder(entry);
            addFlowRuleBuilder(entry1);
            addFlowRuleBuilder(entry2);
            addFlowRuleBuilder(entry3);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState(){
            //若无下一条表项，本状态结束，不再转入其他状态
            if(!hasNextFlowRule()){
                this.end();
            }
            return this;
        }
    }

    private FlowRule buildNATV6Table(DeviceId deviceId, int tableId, ApplicationId appId){
        log.debug("buildOFIBTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 8*8, 16*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1);
        selector.addOFMatch20(FieldId.PACKET, 42*8, 2*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,NATV6_TABLE_SIZE,NATV6_TABLE_FLOWMETADATA_LEN,"NATV6Table",buildDeafultInsBlockForNATV6(deviceId,appId).id().value()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
    //TODO KNI0怎么确定
    private FlowRule buildDeafultInsBlockForNATV6(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,DEFAULT_KNI0_BIG_NODE));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildGotoHostInsBlock(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(IPV6_HOST_TABLE_ID));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }


    private FlowRule buildEntryInsBlock(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        OFMatch20 actionOffset = new OFMatch20(FieldId.FLOW_METADATA, 0, 1*8);
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, actionOffset));
        //buildGotoHostInsBlock
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(IPV6_HOST_TABLE_ID));
        //buildGotoXePortInsBlock
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.OUTPORT,0,8),0));
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,XE_PORT));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        //buildGotoSrcInsBlock
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, 0));


        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .withCookie(CommonConstants.NATV6_INSBLOCK)
                .build();

        return flowRule;

    }

    private FlowRule buildGateWayOutEntry(DeviceId deviceId, ApplicationId appId){
        //addIraTableEntry
        log.info("{} addGateWayOutEntry begin",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), GATEWAY_PORT_STRING, "FFFF");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (8 * 8), (16 * 8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (42 * 8), (2 * 8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;

        flowModTreatment = new FlowModTreatment(CommonConstants.NATV6_INSBLOCK);

        flowModTreatment.setFlowmetadaLen(1);
        flowModTreatment.putBytes2FlowMetadata(0, new byte[]{(byte) (1 & 0xFF)});

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(NATV6_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(BASE_PRIORITY)
                .makePermanent()
                .build();

        log.debug("{} addIraEntry end",deviceId);
        return flowRule;
    }

    private FlowRule buildXeToXeEntry(DeviceId deviceId, ApplicationId appId){
        log.info("{} buildXeToXeEntry begin",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), "0000", "0000");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (8 * 8), (16 * 8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (42 * 8), (2 * 8), XE_TO_XE_PORT, "FFFF");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;

        flowModTreatment = new FlowModTreatment(CommonConstants.NATV6_INSBLOCK);

        flowModTreatment.setFlowmetadaLen(1);
        flowModTreatment.putBytes2FlowMetadata(0, new byte[]{(byte) (2 & 0xFF)});

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(NATV6_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(BASE_PRIORITY-1000)
                .makePermanent()
                .build();

        log.debug("{} buildXeToXeEntry end",deviceId);
        return flowRule;
    }

    private FlowRule buildXeEntry(DeviceId deviceId, ApplicationId appId){
        log.info("{} buildXeEntry begin",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), XE_STR, "FFFF");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (8 * 8), (16 * 8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (42 * 8), (2 * 8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;

        flowModTreatment = new FlowModTreatment(CommonConstants.NATV6_INSBLOCK);

        flowModTreatment.setFlowmetadaLen(1);
        flowModTreatment.putBytes2FlowMetadata(0, new byte[]{(byte) (5 & 0xFF)});

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(NATV6_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(BASE_PRIORITY)
                .makePermanent()
                .build();

        log.debug("{} buildXeEntry end",deviceId);
        return flowRule;
    }


    private FlowRule buildXeToNMRSEntry(DeviceId deviceId, ApplicationId appId){
        log.info("{} buildXeToXeEntry begin",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), "0000", "0000");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (8 * 8), (16 * 8), "00000000000000000000000000000000", "00000000000000000000000000000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (42 * 8), (2 * 8), XE_TO_NMRS_PORT, "FFFF");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;

        flowModTreatment = new FlowModTreatment(CommonConstants.NATV6_INSBLOCK);

        flowModTreatment.setFlowmetadaLen(1);
        flowModTreatment.putBytes2FlowMetadata(0, new byte[]{(byte) (2 & 0xFF)});

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(NATV6_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(BASE_PRIORITY-1000)
                .makePermanent()
                .build();

        log.debug("{} buildXeToXeEntry end",deviceId);
        return flowRule;
    }

}