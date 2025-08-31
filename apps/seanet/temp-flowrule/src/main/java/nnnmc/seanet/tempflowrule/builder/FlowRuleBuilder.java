package nnnmc.seanet.tempflowrule.builder;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionBranch;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDeleteField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetPacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.PofFlowRuleBuilder;


import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionDrop;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionRelativeJump;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetFieldFromMetadata;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;

public class FlowRuleBuilder {
    private static final int VLAN_OFFSET=18;
    private FlowRuleBuilder() {
    }

    public static FlowRule buildGotoTableInstructionBlock(DeviceId deviceId, int gotoTableId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

        return new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
    }

    /**
     * @param port 65532为增强网关的端口
     */
    public static FlowRule buildPacketOutInstructionBlock(DeviceId deviceId, int port) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //vlan
        {
            OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_vlan, VLAN_OFFSET));
        }
        //delete vlan
        {
            //set packet offset
            instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

            // delete vlanID
            instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12*8),(4*8)));
        }

        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, 0, 0, port));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);
        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        return flowRule;
    }

    public static FlowRule buildForwardInstructionBlockForGatewayIPv6(DeviceId deviceId ,String nextMac, String gatewayMac, String interfaceMac, int port) {

    	InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

    	{
    		//set packet offset
        	instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));
        	
    		// set dstMac
            instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (0*8), (6*8)), nextMac));

    		// set srcMac
            //interface mac
            instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), interfaceMac));
			//if gateway reset srcmac
            OFMatch20 ofMatch20_Inport = new OFMatch20(FieldId.INPORT, (0*8), (2*8));
			instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_Inport, 65532));
        	instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (6*8), (6*8)), gatewayMac));
        	// TTL-1
    		OFMatch20 ofMatch20_hopLimit = new OFMatch20(FieldId.PACKET,  (0*8 + 21*8), (1*8));
    		instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT, ofMatch20_hopLimit, 1));
    		instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_hopLimit, 0));
    		instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
    	}
		
		
		// output
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, port));

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

		FlowRule blockFlowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return blockFlowRule;
	}
}
