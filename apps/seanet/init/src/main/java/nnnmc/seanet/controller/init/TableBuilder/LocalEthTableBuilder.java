package nnnmc.seanet.controller.init.TableBuilder;

import org.onlab.packet.MacAddress;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.common.util.CommonUtil;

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
 * 完成以太表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class LocalEthTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(LocalEthTableBuilder.class);

    public LocalEthTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        //无后续
        return null;
    }

    private class InsblockState extends TableState{

        public InsblockState(){
            //生成流表构造函数
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInstructionBlock(deviceId, appId);
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDefaultInstructionBlock(deviceId, appId);
            //添加流表构造函数
            addFlowRuleBuilder(entryInsblock);
            addFlowRuleBuilder(defaultInsblock);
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
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildTable(deviceId, appId);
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
            
            //添加流表构造函数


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


    private FlowRule buildTable(DeviceId deviceId, ApplicationId appId){
        log.debug("buildEthTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 0*8, 6*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, VLANFLAG_OFFSET_IN_PACKETMETADATA, 1);
        selector.addOFMatch20(FieldId.PACKET, VLAN_OFFSET, 12);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,LOCALETH_TABLE_SIZE,LOCALETH_TABLE_FLOWMETADATA_LEN,"LocalEthTable"),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(LOCALETH_TABLE_ID)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        OFMatch20 tableId = new OFMatch20(FieldId.FLOW_METADATA, 0, 8);
        OFMatch20 local = new OFMatch20(FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA, 1);
        OFMatch20 ofMatch20_ip_offset = new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA, 8);
        //local set 1
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(local, "01"));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_ip_offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(tableId));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.LOCAL_ETH_INSBLOCK)
                .build();

        return flowRule;
    }

    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //drop
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
}

