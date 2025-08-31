package nnnmc.seanet.tempflowrule.initial;

import nnnmc.seanet.controller.api.FlowRuleCache;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDrop;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoDirectTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * @author puhaiyang
 * @since 2022/12/19 14:14
 * 流表初始化<br>
 * 一个流表的创建都包含通用的3块:<br>
 * 1.指令块<br>
 * 2.流表<br>
 * 3.表项<br>
 */
public abstract class AbsTableInitial implements TableInitial {
    protected Logger log = LoggerFactory.getLogger(getClass());
    protected FlowRuleService flowRuleService;
    protected FlowRuleCache instructionBlockSentCache;
    protected FlowRuleCache tableSentCache;

    AbsTableInitial(FlowRuleService flowRuleService, FlowRuleCache instructionBlockSentCache, FlowRuleCache tableSentCache) {
        this.flowRuleService = flowRuleService;
        this.instructionBlockSentCache = instructionBlockSentCache;
        this.tableSentCache = tableSentCache;
    }

//    /**
//     * @param port 65532为增强网关的端口
//     */
//    protected FlowRule buildPacketOutInstructionBlock(DeviceId deviceId, int port) {
//        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
//        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, 0, 0, port));
//        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);
//        FlowRule flowRule = new PofFlowRuleBuilder()
//                .forDevice(deviceId)
//                .withTreatment(trafficTreatmentBuilder.build())
//                .build();
//        return flowRule;
//    }

//    protected FlowRule buildGotoTableInstructionBlock(DeviceId deviceId, int gotoTableId) {
//
//        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
//
//        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
//        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);
//
//        return new PofFlowRuleBuilder()
//                .forDevice(deviceId)
//                .withTreatment(trafficTreatmentBuilder.build())
//                .build();
//    }

    protected FlowRule buildGotoTableAndIndexInstructionBlock(DeviceId deviceId, int gotoTableId, int index) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(gotoTableId, 0, index));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

        return new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
    }

    protected FlowRule buildDropInstructionBlock(DeviceId deviceId) {
        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;
    }

}

