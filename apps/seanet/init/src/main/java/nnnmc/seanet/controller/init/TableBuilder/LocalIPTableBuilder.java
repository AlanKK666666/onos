package nnnmc.seanet.controller.init.TableBuilder;

import org.onlab.packet.MacAddress;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.common.constants.CommonConstants;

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
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/4/16
 * @since SeaCentralCtl 1.4.0
 **/
public class LocalIPTableBuilder extends TableBuilder {
    private static final Logger log = LoggerFactory.getLogger(LocalIPTableBuilder.class);

    public LocalIPTableBuilder() {
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        //无后续表
        return new HighRelIngTableBuilder();
    }

    private class InsblockState extends TableState {

        public InsblockState() {
            //生成流表构造函数
            FlowRuleBuilder entrybuilder1 = (deviceId, appId) -> buildDefaultInstructionBlockForLocalIPTable(deviceId,appId);
            FlowRuleBuilder entrybuilder2 = (deviceId, appId) -> buildEntrytInstructionBlockForLocalIPTable(deviceId,appId);
            //添加流表构造函数
            addFlowRuleBuilder(entrybuilder1);
            addFlowRuleBuilder(entrybuilder2);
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

    //TableMode状态
    private class TableModState extends TableState {
        public TableModState() {
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildLocalIPTable(deviceId,LOCALIP_TABLE_ID,appId);
            //添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState() {
            this.end();
            return new EntryState();
        }
    }

    //Entry状态
    private class EntryState extends TableState {

        public EntryState() {
            //生成流表构造函数
            //添加流表构造函数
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
    private FlowRule buildLocalIPTable(DeviceId deviceId, int tableId, ApplicationId appId) {
        log.debug("buildIdpFlagProcessTable {} begin",deviceId);
        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 24*8  , 16*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TableModTreatment localCheckTableTreatment = new TableModTreatment(OFTableType.OF_EM_TABLE, LOCALIP_TABLE_SIZE, DEFAULT_FLOWMETADATA_LEN, "localIpTable", buildDefaultInstructionBlockForLocalIPTable(deviceId,appId).id().value());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(localCheckTableTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
    private FlowRule buildDefaultInstructionBlockForLocalIPTable(DeviceId deviceId,ApplicationId appId) {
        log.info("buildDefaultInstructionBlockForlocalcheck, deviceId = {} start",deviceId);
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        OFMatch20 local = new OFMatch20(FieldId.PACKET_METADATA, LOCAL_OFFSET_IN_PACKETMETADATA,1);
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(local, "0"));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(DISPATCH_TABLE_ID));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        log.info("buildDefaultInstructionBlockForlocalCheck({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildEntrytInstructionBlockForLocalIPTable(DeviceId deviceId,ApplicationId appId) {
        log.info("buildDefaultInstructionBlockForlocalcheck, deviceId = {} start",deviceId);
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        OFMatch20 rFlag = new OFMatch20(FieldId.PACKET_METADATA, RFLAG_OFFSET_IN_PACKETMETADATA,1);
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, rFlag, 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(HIGH_REL_ING_TABLE_ID));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(DISPATCH_TABLE_ID));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.LOCAL_IP_INSBLOCK)
                .build();

        log.info("buildDefaultInstructionBlockForlocalCheck({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

}
