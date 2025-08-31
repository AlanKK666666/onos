package nnnmc.seanet.common.builder;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.PofFlowRuleBuilder;

/**
 * <pre>
 *     构建基本FlowRule
 * </pre>
 *
 * @author puhaiyang
 * @date 2023/11/21 13:59
 * @since SeaCentralCtl 1.4.0
 */
public class BaseFlowRuleBuilder {

    /**
     * packetIn指令块
     *
     * @param deviceId deviceId
     * @return FlowRule
     */
    public static FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

        return new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
    }

    /**
     * 构造drop指令块
     *
     * @param deviceId deviceId
     */
    public static FlowRule buildDropInstructionBlock(DeviceId deviceId) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

        return new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
    }

    public static FlowRule buildGotoTableAndOffsetInstructionBlock(DeviceId deviceId, int offset, int gotoTableId) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,16,4),"03"));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

        return new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
    }
}
