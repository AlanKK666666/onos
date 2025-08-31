package nnnmc.seanet.controller.initA.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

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
 * 完成overlay3表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class Ofib3TableBuilder extends TableBuilder {

    private static final Logger log = LoggerFactory.getLogger(Ofib3TableBuilder.class);

    public Ofib3TableBuilder() {
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new IntTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState {
        public TableModState() {
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildOFIB3Table(deviceId, OFIB3_TABLE_ID,appId);
            //添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState() {
            //若无下一条表项，本状态结束，不再转入其他状态
            if (!hasNextFlowRule()) {
                this.end();
            }
            return this;
        }


    }

    //Entry状态
    private class InsblockState extends TableState {

        public InsblockState() {
            // //生成流表构造函数
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDeafultInsBlockForOfib3(deviceId,appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInsBlockForOfib3(deviceId,appId);

            // //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entryInsblock);

            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState() {
            //若无下一条表项，本状态结束，转入TableModState
            if (!hasNextFlowRule()) {
                this.end();
            }
            return new TableModState();
        }

    }

    private FlowRule buildOFIB3Table(DeviceId deviceId, int tableId, ApplicationId appId) {
        log.debug("buildOFIBTable {} begin", deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LINEAR_TABLE, OFIB3_TABLE_SIZE, OFIB3_FLOWMETADATA_LEN, "oFib3Table", buildDeafultInsBlockForOfib3(deviceId,appId).id().value()), deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildDeafultInsBlockForOfib3(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(INT_TABLE_ID));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildEntryInsBlockForOfib3(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, (16*8)),new OFMatch20(FieldId.FLOW_METADATA,0*8, 16*8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA)));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);


        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .withCookie(CommonConstants.OFIB3_INSBLOCK)
                .build();

        return flowRule;

    }
}