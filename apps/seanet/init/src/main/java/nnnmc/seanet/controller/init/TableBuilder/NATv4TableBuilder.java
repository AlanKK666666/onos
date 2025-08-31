package nnnmc.seanet.controller.init.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

import static nnnmc.seanet.controller.init.TableBuilder.Common.*;
/**
 * 完成NATv4表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class NATv4TableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(NATv4TableBuilder.class);

    public NATv4TableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new NATv6TableBuilder();
    }

    //TableMode状态
    private class InsblockState extends TableState{

        public InsblockState(){
            //生成流表构造函数
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDeafultInsBlockForNATV4(deviceId,appId);
            FlowRuleBuilder defaultInsblock2 = (deviceId, appId) -> buildGotoHostInsBlock(deviceId,appId);
            //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(defaultInsblock2);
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
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildNATV4Table(deviceId,NATV4_TABLE_ID,appId);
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
            // //添加流表构造函数
            addFlowRuleBuilder(entry);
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

    private FlowRule buildNATV4Table(DeviceId deviceId, int tableId, ApplicationId appId){
        log.debug("buildOFIBTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 12*8, 4*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1);
        selector.addOFMatch20(FieldId.PACKET, 22*8, 2*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,NATV4_TABLE_SIZE,NATV4_TABLE_FLOWMETADATA_LEN,"NATV4Table",buildDeafultInsBlockForNATV4(deviceId,appId).id().value()),deviceId);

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
    private FlowRule buildDeafultInsBlockForNATV4(DeviceId deviceId, ApplicationId appId) {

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
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(IPV4_HOST_TABLE_ID));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildGateWayOutEntry(DeviceId deviceId, ApplicationId appId){
        //addIraTableEntry
        log.info("{} addGateWayOutEntry begin",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IN_PORT",FieldId.INPORT, (0*8 ), (2*8), GATEWAY_PORT_STRING, "FFFF");
        selector.addOFMatchX("IPV6_SRC", FieldId.PACKET, (12 * 8), (4 * 8), "00000000", "00000000");
        selector.addOFMatchX("LOCAL", FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1, "00", "00");
        selector.addOFMatchX("DST_PORT", FieldId.PACKET, (22 * 8), (2 * 8), "0000", "0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;

        flowModTreatment = new FlowModTreatment(buildGotoHostInsBlock(deviceId,appId).id().value());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(NATV4_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(BASE_PRIORITY)
                .makePermanent()
                .build();

        log.debug("{} addIraEntry end",deviceId);
        return flowRule;
    }
}
