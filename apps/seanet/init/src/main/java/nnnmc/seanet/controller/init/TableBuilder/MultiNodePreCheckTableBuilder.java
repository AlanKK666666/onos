package nnnmc.seanet.controller.init.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMovePacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetPacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.init.TableBuilder.Common.HIGH_REL_EG_TABLE_FLOWMETADATA_LEN;
import static nnnmc.seanet.controller.init.TableBuilder.Common.HIGH_REL_EG_TABLE_ID;
import static nnnmc.seanet.controller.init.TableBuilder.Common.HIGH_REL_EG_TABLE_SIZE;
import static nnnmc.seanet.controller.init.TableBuilder.Common.NEXTIP_OFFSET_IN_PACKETMETADATA;

/**
 * <pre>
 * 多节点情况下，预检查交换机是否重启过的表构造器
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.1.3.0
 **/
public class MultiNodePreCheckTableBuilder extends TableBuilder{
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(MultiNodePreCheckTableBuilder.class);

    private FlowRuleService flowRuleService;

    public MultiNodePreCheckTableBuilder(FlowRuleService flowRuleService) {
        this.flowRuleService = flowRuleService;
        setState(new TableModState());
    }

    @Override
    public TableBuilder getNextTable() {
        return new LocalIPTableBuilder();
    }

    @Override
    public boolean checkCurrFlowRule(FlowRule flowRule) {
        if (!super.checkCurrFlowRule(flowRule)) {
            return false;
        }
        FlowEntry entry = (FlowEntry) flowRule;
        if (entry.errType() == Common.FLOWRULE_FAILED_TYPE_TABLE) {
            if (entry.errCode() == 2) {
                // insblock not found，代表交换机重启了，是初始状态，此时设备上线，应该清空DB，然后执行init下发表项逻辑。
                LOGGER.info("purge device={} flowRules and index in DB", flowRule.deviceId());
                flowRuleService.purgeFlowRuleAndIndex(flowRule.deviceId());
            } else if (entry.errCode() == 1) {
                // table exists，代表交换机没重启，是非初始状态，此时直接重走一遍init的下发表项逻辑即可。
                LOGGER.info("table {} exist on device {}, represent device is not empty state",
                        flowRule.table(), flowRule.deviceId());
            }
        }
        return true;
    }

    //TableMode状态
    private class TableModState extends TableState {

        public TableModState () {
            FlowRuleBuilder flowRuleBuilder = (deviceId, appId) -> buildHeighRelEgTable(deviceId, HIGH_REL_EG_TABLE_ID, appId);
            addFlowRuleBuilder(flowRuleBuilder);
            initIterator();
        }

        @Override
        TableState getNextState() {
            //若无下一条表项，本状态结束，不再转入其他状态
            if(!hasNextFlowRule()){
                this.end();
            }
            return this;
        }
    }

    private FlowRule buildHeighRelEgTable(DeviceId deviceId, int tableId, ApplicationId appId){
        LOGGER.debug("buildOFIBTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, 32*5 + 32 + 32, 16*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, 32*5 + 32 + 32 + 128, 16*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment
                .builder()
                .extension(new TableModTreatment(OFTableType.OF_EM_TABLE,
                        HIGH_REL_EG_TABLE_SIZE,
                        HIGH_REL_EG_TABLE_FLOWMETADATA_LEN,
                        "highRelEgTable",
                        buildDeafultInsBlockForHeighRelEg(deviceId,appId).id().value()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildDeafultInsBlockForHeighRelEg(DeviceId deviceId, ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        // 移动到rsip的位置；
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(
                new OFMatch20(FieldId.PACKET_METADATA, Common.IDP_OFFSET_IN_PACKETMETADATA,8)));
        instructionBlockModTreatment.addInstruction(
                new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA,
                        Common.SEATL_OFFSET_IN_PACKETMETADATA, 8)));
        instructionBlockModTreatment.addInstruction(
                new OFInstructionMovePacketOffset(0, new OFMatch20(FieldId.PACKET_METADATA,
                        Common.RSIP_OFFSET_IN_PACKETMETADATA, 8)));
        //退回到rst的位置
        instructionBlockModTreatment.addInstruction(
                new OFInstructionMovePacketOffset(1, 1));
//        // rst置位为1
        instructionBlockModTreatment.addInstruction(
                new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 0, 1), "01"));
        instructionBlockModTreatment.addInstruction(
                new OFInstructionSetField(new OFMatch20(FieldId.PACKET,
                        1*8+16*8, 4*8),"00000000"));//rpn置位为0
        OFMatch20 ofMatch20_out_port = new OFMatch20(FieldId.PACKET_METADATA, Common.OUTPORT, (1*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, ofMatch20_out_port));
        instructionBlockModTreatment.addInstruction(
                new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,
                        Common.IP_OFFSET_IN_PACKETMETADATA, 8)));//跳回ip层头
        instructionBlockModTreatment.addInstruction(
                new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 24*8, 16*8),
                        new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA,16*8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());

        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;


    }

}
