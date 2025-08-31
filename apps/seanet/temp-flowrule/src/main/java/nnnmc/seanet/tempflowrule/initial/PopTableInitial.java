package nnnmc.seanet.tempflowrule.initial;

import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.tempflowrule.builder.FlowRuleBuilder;
import nnnmc.seanet.tempflowrule.util.AppConfig;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;

/**
 * @author puhaiyang
 * @since 2022/12/19 14:14
 * PopTableInitial
 */
public class PopTableInitial extends AbsTableInitial {
    private int popTableId = AppConfig.popTableId;
    private int tableSize = AppConfig.tableSize;

    private int fibTableId = 61;

    private int pePort = 65532;

    public PopTableInitial(FlowRuleService flowRuleService, FlowRuleCache instructionBlockSentCache, FlowRuleCache tableSentCache) {
        super(flowRuleService, instructionBlockSentCache, tableSentCache);
    }

    @Override
    public void initInstructionBlock(DeviceId deviceId) {
        log.info("initInstructionBlock url:{}", deviceId);
        {
            //goto fib table
            FlowRule gotoIpv4FibTableInstructionBlock = FlowRuleBuilder.buildGotoTableInstructionBlock(deviceId, fibTableId);
            flowRuleService.applyFlowRules(gotoIpv4FibTableInstructionBlock);
            instructionBlockSentCache.add(gotoIpv4FibTableInstructionBlock);
        }
        {
            //packet out to pe
            FlowRule gotoIpv4FibTableInstructionBlock = FlowRuleBuilder.buildPacketOutInstructionBlock(deviceId, pePort);
            flowRuleService.applyFlowRules(gotoIpv4FibTableInstructionBlock);
            instructionBlockSentCache.add(gotoIpv4FibTableInstructionBlock);
        }
        {
            //goto pop table
            FlowRule gotoPopTableInstructionBlock = FlowRuleBuilder.buildGotoTableInstructionBlock(deviceId, popTableId);
            flowRuleService.applyFlowRules(gotoPopTableInstructionBlock);
            instructionBlockSentCache.add(gotoPopTableInstructionBlock);
        }
    }

    @Override
    public void initTable(DeviceId deviceId) {
        log.info("initTable url:{}", deviceId);
        {
            FlowRule popTable = buildPopTable(deviceId, popTableId);
            flowRuleService.applyFlowRules(popTable);
            tableSentCache.add(popTable);
        }
    }

    @Override
    public void initTableEntries(DeviceId deviceId) {

    }


    private FlowRule buildPopTable(DeviceId deviceId, int tableId) {
        log.debug("buildPopTable {} begin", deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0 * 8, 2 * 8);
        selector.addOFMatch20(FieldId.PACKET, 12 * 8, 4 * 8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE, tableSize,
                1, "PopTable", FlowRuleBuilder.buildGotoTableInstructionBlock(deviceId, fibTableId).id().value()), deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }


    private static FlowRule buildTable(DeviceId deviceId, int tableId, OFMatch20Selector selector, TableModTreatment tableModTreatment) {
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(tableModTreatment, deviceId);

        return new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
    }
}
