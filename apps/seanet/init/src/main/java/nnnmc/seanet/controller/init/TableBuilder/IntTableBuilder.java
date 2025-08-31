package nnnmc.seanet.controller.init.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.floodlightpof.protocol.OFGlobal;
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
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;

import nnnmc.seanet.common.constants.CommonConstants;

import static nnnmc.seanet.controller.init.TableBuilder.Common.*;

/**
 * 完成带内遥测表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class IntTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(IntTableBuilder.class);

    public IntTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        //无后续表
        return new SRCv6TableBuilder();
    }

    private class InsblockState extends TableState{

        public InsblockState(){
            //生成流表构造函数
            FlowRuleBuilder entrybuilder1 = (deviceId, appId) -> buildDefaultInInstructionBlock(deviceId,appId);
            FlowRuleBuilder entrybuilder2 = (deviceId, appId) -> buildEntryInstructionBlock(deviceId,appId);
            //添加流表构造函数
            addFlowRuleBuilder(entrybuilder1);
            addFlowRuleBuilder(entrybuilder2);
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
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildINTTable(deviceId, INT_TABLE_ID, appId);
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
            //生成流表构造函数
            FlowRuleBuilder entrybuilder1 = (deviceId, appId) -> buildTableEntry(deviceId, appId);
            //添加流表构造函数
            addFlowRuleBuilder(entrybuilder1);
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


    private FlowRule buildINTTable(DeviceId deviceId, int tableId, ApplicationId appId){
        log.debug("buildINTTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 51*8, 1);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,INT_TABLE_SIZE,DEFAULT_FLOWMETADATA_LEN,"intTable",buildDefaultInInstructionBlock(deviceId,appId).id().value()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildTableEntry(DeviceId deviceId, ApplicationId appId) {
        log.debug(" {} addINTTableEntries {} {} begin .",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("INT",FieldId.PACKET,51*8, 1,"01","01");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.INT_INSBLOCK);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(INT_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(INT_BASE_PRIORITY)
                .makePermanent()
                .build();

        log.info("INT {} addINTTableEntries end,flowRule is {}",deviceId,flowRule);
        return flowRule;
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //把以太网层的偏移存在packet_metadata里面，离开int表的时候要设置回去,packet_metadata的（4*8，1*8）
        // OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (1*8), (1*8));
        // instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,4*8,(1*8)),ofMatch20_vlan)); //包偏移写入packet_metadata中ip_offset

        //move到idp头
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,IPV6_OFFSET));

        //若带内遥测标识位不为1，则直接转到fib，标识位为reserved最高位
        {
            //为1和2的时候有extened_addr和optionA，偏移移动到int头部
            OFMatch20 ofMatch20_extened = new OFMatch20(FieldId.PACKET, (11*8)+4, 4);
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,ofMatch20_extened, 0));
            instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,(52)));
            instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 2));
            instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,(84)));

            {

                //当hopcount大于等于22的时候，不做遥测计数
                instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_FIELD, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0,
                        new OFMatch20(FieldId.PACKET,8,(1*8)), 22, 1, 9, 9));

                //无论是否符合bitmap，hopcout++
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET,8,(1*8)),1));

                //int头部判断是否有ins bitmap标识位
                OFMatch20 ofMatch20_insmap = new OFMatch20(FieldId.PACKET, (2*8), 1);
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(7,ofMatch20_insmap, 1));

                //PACKET_METADATAde 8-16bit用来存hopcount，存的hopcount应为加之前的
                instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA),new OFMatch20(FieldId.PACKET,8,(1*8))));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT,new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA),1));
                //自加，达到要使用两个字节的目的
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA),new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA)));

                //包move到要写的位置
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA),4));
                instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,new OFMatch20(FieldId.PACKET_METADATA,HOPCOUNT_OFFSET_IN_PACKETMETADATA,HOPCOUNT_LEN_IN_PACKETMETADATA)));
                //写入dpid
                String dpid = deviceId.toString().split(":")[1];
                instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET,0,(2*8)),dpid.substring(12)));

            }

        }

        //跳回ip层头
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,IP_OFFSET_IN_PACKETMETADATA,(1*8))));

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(SRCV6_TABLE_ID));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.INT_INSBLOCK)
                .build();
        log.info("buildINTInstructionBlock end, block : {} .",flowRule);
        return flowRule;


    }


    private FlowRule buildDefaultInInstructionBlock(DeviceId deviceId, ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(SRCV6_TABLE_ID));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

}