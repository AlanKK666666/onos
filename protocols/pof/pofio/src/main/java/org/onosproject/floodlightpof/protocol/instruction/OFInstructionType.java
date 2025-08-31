/**
 * modified by hdy
 */

package org.onosproject.floodlightpof.protocol.instruction;

import org.onosproject.floodlightpof.protocol.Instantiable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMoveGlbMetadataOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetGlbMetadataOffset;

import java.lang.reflect.Constructor;

/**
 * List of OpenFlow with POF Instruction types and mappings to wire protocol value and
 * derived classes.
 *
 */
public enum OFInstructionType {
	NULL(0, OFInstructionNull.class, new OFInstructionNullInstantiable()),
    GOTO_TABLE(1, OFInstructionGotoTable.class, new OFInstructionGotoTableInstantiable()),
    WRITE_METADATA(2, OFInstructionWriteMetadata.class, new OFInstructionWriteMetadataInstantiable()), 
    WRITE_METADATA_FROM_PACKET(7, OFInstructionWriteMetadataFromPacket.class, new OFInstructionWriteMetadataFromPacketInstantiable()),
    GOTO_DIRECT_TABLE(8, OFInstructionGotoDirectTable.class, new OFInstructionGotoDirectTableInstantiable()),
    CONDITIONAL_JMP(9, OFInstructionConditionJmp.class, new OFInstructionConditionJmpInstantiable()),
    CALCULATE_FIELD(10, OFInstructionCalculateField.class, new OFInstructionCalculateFieldInstantiable()),
    MOVE_PACKET_OFFSET(11, OFInstructionMovePacketOffset.class, new OFInstructionMovePacketOffsetInstantiable()),
    SET_PACKET_OFFSET(12, OFInstructionSetPacketOffset.class, new OFInstructionSetPacketOffsetInstantiable()),
    COMPARE(13, OFInstructionCompare.class, new OFInstructionCompareInstantiable()),
    BRANCH(14, OFInstructionBranch.class, new OFInstructionBranchInstantiable()),
    RELATIVE_JUMP(15, OFInstructionRelativeJump.class, new OFInstructionJumpInstantiable()),
    OUTPUT(16, OFInstructionOutput.class, new OFOutPutInstantiable()),
    SET_FIELD(17, OFInstructionSetField.class, new OFInstructionSetFieldInstantiable()),
    SET_FIELD_FROM_METADATA(18, OFInstructionSetFieldFromMetadata.class, new OFInstructionSetFieldFromMetadataInstantiable()),
    MODIFY_FIELD(19, OFInstructionModifyField.class, new OFInstructionModifyFieldInstantiable()),
    ADD_FIELD(20, OFInstructionAddField.class, new OFInstructionAddFieldInstantiable()),
    DELETE_FIELD(21, OFInstructionDeleteField.class, new OFInstructionDeleteFieldInstantiable()),
    CALCULATE_CHECKSUM(22, OFInstructionCalculateCheckSum.class, new OFInstructionCalculateCheckSumInstantiable()),
    GROUP(23, OFInstructionGroup.class, new OFInstructionGroupInstantiable()),
    DROP(24, OFInstructionDrop.class, new OFInstructionDropInstantiable()),
    PACKET_IN(25, OFInstructionPacketIn.class, new OFInstructionPacketInInstantiable()),
    COUNTER(26, OFInstructionCounter.class, new OFInstructionCounterInstantiable()),
    APPLY_ACTIONS(27, OFInstructionApplyActions.class, new OFInstructionApplyActionsInstantiable()),
    DUP(29, OFInstructionDup.class, new OFInstructionDupInstantiable()),
    MOVE_GLB_METADATA_OFFSET(30, OFInstructionMoveGlbMetadataOffset.class, new OFInstructionMoveGlbMetadataOffsetInstantiable()),
    SET_GLB_METADATA_OFFSET(31, OFInstructionSetGlbMetadataOffset.class, new OFInstructionSetGlbMetadataOffsetInstantiable()),
    EXPERIMENTER(0xffff, OFInstructionExperimenter.class, new OFInstructionExperimenterInstantiable());


    protected static OFInstructionType[] mapping;

    protected Class<? extends OFInstruction> clazz;
    protected Constructor<? extends OFInstruction> constructor;
    protected Instantiable<OFInstruction> instantiable;
    protected short type;

    /**
     * Store some information about the OpenFlow Instruction type, including wire
     * protocol type number, length, and class.
     *
     * @param type Wire protocol number associated with this OFInstruction
     * @param clazz The Java class corresponding to this type of OpenFlow Instruction
     * @param instantiable the instantiable for the OFInstruction this type represents
     */
    OFInstructionType(int type, Class<? extends OFInstruction> clazz, Instantiable<OFInstruction> instantiable) {
        this.type = (short) type;
        this.clazz = clazz;
        this.instantiable = instantiable;
        try {
            this.constructor = clazz.getConstructor(new Class[]{});
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failure getting constructor for class: " + clazz, e);
        }
        OFInstructionType.addMapping(this.type, this);
    }

    /**
     * Adds a mapping from type value to OFInstructionType enum.
     *
     * @param i OpenFlow wire protocol Instruction type value
     * @param t type
     */
    public static void addMapping(short i, OFInstructionType t) {
        if (mapping == null) {
            mapping = new OFInstructionType[64];
        }
        // bring higher mappings down to the edge of our array
        if (i < 0) {
            i = (short) (64 + i);
        }
        OFInstructionType.mapping[i] = t;
    }

    /**
     * Given a wire protocol OpenFlow type number, return the OFInstructionType associated
     * with it.
     *
     * @param i wire protocol number
     * @return OFInstructionType enum type
     */

    public static OFInstructionType valueOf(short i) {
        if (i < 0) {
            i = (short) (64 + i);
        }
        return OFInstructionType.mapping[i];
    }

    /**
     * @return Returns the wire protocol value corresponding to this
     *         OFInstructionType.
     */
    public short getTypeValue() {
        return this.type;
    }

    /**
     * @return return the OFInstruction subclass corresponding to this OFInstructionType
     */
    public Class<? extends OFInstruction> toClass() {
        return clazz;
    }

    /**
     * Returns the no-argument Constructor of the implementation class for
     * this OFInstructionType.
     * @return the constructor
     */
    public Constructor<? extends OFInstruction> getConstructor() {
        return constructor;
    }

    /**
     * Returns a new instance of the OFInstruction represented by this OFInstructionType.
     * @return the new object
     */
    public OFInstruction newInstance() {
        return instantiable.instantiate();
    }

    /**
     * @return the instantiable
     */
    public Instantiable<OFInstruction> getInstantiable() {
        return instantiable;
    }

    /**
     * @param instantiable the instantiable to set
     */
    public void setInstantiable(Instantiable<OFInstruction> instantiable) {
        this.instantiable = instantiable;
    }

    static class OFInstructionNullInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionNull();
        } }
    
    static class OFInstructionGotoTableInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionGotoTable();
        } }



    static class OFInstructionWriteMetadataInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionWriteMetadata();
        } }

    static class OFInstructionApplyActionsInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionApplyActions();
        } }


    static class OFInstructionWriteMetadataFromPacketInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionWriteMetadataFromPacket();
        } }

    static class OFInstructionGotoDirectTableInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionGotoDirectTable();
        } }
    static class OFInstructionConditionJmpInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionConditionJmp();
        } }
    static class OFInstructionCalculateFieldInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionCalculateField();
        } }
    static class OFInstructionMovePacketOffsetInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionMovePacketOffset();
        } }
    static class OFInstructionSetPacketOffsetInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionSetPacketOffset();
        } }

    static class OFInstructionBranchInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionBranch();
        } }
    static class OFInstructionJumpInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionRelativeJump();
        } }

    static class OFInstructionCompareInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionCompare();
        } }
   
    static class OFOutPutInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionOutput();
        } }
    static class OFInstructionExperimenterInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionExperimenter();
        } }
    static class OFInstructionSetFieldInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionSetField();
        } }
    static class OFInstructionSetFieldFromMetadataInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionSetFieldFromMetadata();
        } }
    static class OFInstructionModifyFieldInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionModifyField();
        } }
    static class OFInstructionAddFieldInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionAddField();
        } }
    static class OFInstructionDeleteFieldInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionDeleteField();
        } }
    static class OFInstructionCalculateCheckSumInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionCalculateCheckSum();
        } }
    static class OFInstructionGroupInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionGroup();
        } }
    static class OFInstructionDropInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionDrop();
        } }  
    static class OFInstructionPacketInInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionPacketIn();
        } }
    static class OFInstructionCounterInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionCounter();
        } }
    static class OFInstructionDupInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionDup();
        } }
    static class OFInstructionMoveGlbMetadataOffsetInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionMoveGlbMetadataOffset();
        } }
    static class OFInstructionSetGlbMetadataOffsetInstantiable implements Instantiable<OFInstruction> {
        @Override
        public OFInstruction instantiate() {
            return new OFInstructionSetGlbMetadataOffset();
        } }
}
