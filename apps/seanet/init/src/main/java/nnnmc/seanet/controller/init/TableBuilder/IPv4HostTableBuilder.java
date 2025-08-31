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
 * 完成ipv4主机表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class IPv4HostTableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(IPv4HostTableBuilder.class);

    public IPv4HostTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new IPv6LPMTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildIPV4HostTable(deviceId, IPV4_HOST_TABLE_ID, appId);
            //添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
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
    //Entry状态
    private class InsblockState extends TableState{

        public InsblockState(){
            //生成流表构造函数
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDeafultInsBlockForIPv4Host(deviceId, appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInsBlockForIPv4Host(deviceId, appId);
            //添加流表构造函数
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

    private FlowRule buildIPV4HostTable(DeviceId deviceId, int tableId, ApplicationId appId){
        log.debug("buildOFIBTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 16*8, 4*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,IPV4_HOST_TABLE_SIZE,IPV4_HOST_TABLE_FLOWMETADATA_LEN,"ipv4HostTable",buildDeafultInsBlockForIPv4Host(deviceId,appId).id().value()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
    private FlowRule buildDeafultInsBlockForIPv4Host(DeviceId deviceId, ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(IPV4_LPM_TABLE_ID));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildEntryInsBlockForIPv4Host(DeviceId deviceId, ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, new OFMatch20(FieldId.FLOW_METADATA, 2*8, 1*8), 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, new OFMatch20(FieldId.FLOW_METADATA, 2*8, 1*8), 2));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(IPV4_NEIGH_TABLE_ID, 0, new OFMatch20(FieldId.FLOW_METADATA, 0, (2 * 8))));

        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .withCookie(CommonConstants.IPV4_LPM_INSBLOCK)
                .build();

        return flowRule;

    }

}
