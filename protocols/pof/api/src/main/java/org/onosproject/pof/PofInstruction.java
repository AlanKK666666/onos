package org.onosproject.pof;

import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.meter.Meter;

/**
 * Abstraction of a single POF instruction.
 */
public interface PofInstruction extends Instruction {
	
    OFInstruction instruction();
}