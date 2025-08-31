package org.onosproject.floodlightpof.protocol;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactory;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactoryAware;
import org.onosproject.floodlightpof.protocol.OFAddedAndFailedModBase;
import org.onosproject.floodlightpof.protocol.OFFlowAdded.OFFlowType;
import org.onosproject.floodlightpof.protocol.table.OFTableModBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * the feedback message of add flowRule failed.
 *
 * @date 2023年4月3日
 * @author luliangwei
 */
public class OFFlowFailed extends OFMessage implements OFInstructionFactoryAware, Cloneable{

    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(OFFlowFailed.class);

    /**
     * pad[4]
     */
    private static final int PAD = 4;

    /**
     * data min length
     */
    public static final int MIN_LENGTH = MINIMUM_LENGTH + 2 + 2 + 4;

    /**
     * instruction factory
     */
    private OFInstructionFactory factory;

    /**
     * the type of FlowRule. see {@link OFFlowAdded.OFFlowType}
     */
    protected OFFlowAdded.OFFlowType flowType;

    /**
     * failed code
     */
    protected int code;

    /**
     * raw data of the oringnal flowrule message
     */
    protected OFAddedAndFailedModBase data;

    public OFFlowFailed () {
        super();
        this.type = OFType.FLOW_FAILED;
    }

    @Override
    public void setInstructionFactory(OFInstructionFactory instructionFactory) {
        this.factory = instructionFactory;
    }

    /**
     * the failed code of flowType: {@link  OFFlowAdded.OFFlowType#ENTRY }
     */
    public enum FlowModFailedCode {
        /**
         * 0, unspecified error.
         */
        UNKNOWN,
        /**
         * 1, flow not added because table was full
         */
        TABLE_FULL,
        /**
         * 2, table does not exist
         */
        BAD_TABLE_ID,
        /**
         * 3, instructionblock does not exist
         */
        BAD_INS_LOCK,
        /**
         * 4, match not fit
         */
        MATCH_ERROR,
        /**
         * 5, flowmetadata length not right
         */
        FLOWMETADATA_ERROR;
    }

    /**
     * the failed code of flowType: {@link  OFFlowAdded.OFFlowType#TABLE }
     */
    public enum TableModFailedCode {
        /**
         * 0, unspecified error.
         */
        UNKNOWN,
        /**
         * 1, table id existed
         */
        BAD_TABLE,
        /**
         * default instructionblock does not exist
         */
        INSTRUCTION_BLOCK_NOT_FOUND;
    }

    /**
     * the failed code of flowType: {@link  OFFlowAdded.OFFlowType#BLOCK }
     */
    public enum BlockModFailedCode {
        /**
         * 0, unspecified error.
         */
        UNKNOWN,
        /**
         * 1, intruction not found
         */
        INSTRUCTION_NOT_FOUND;
    }

    public OFFlowAdded.OFFlowType getFlowType() {
        return flowType;
    }

    public OFFlowFailed withFlowType(OFFlowAdded.OFFlowType flowType) {
        this.flowType = flowType;
        return this;
    }

    public int getCode() {
        return code;
    }

    public OFFlowFailed withCode(int code) {
        this.code = code;
        return this;
    }

    public OFFlowFailed withData(OFAddedAndFailedModBase data) {
        this.data = data;
        return this;
    }

    public void setFlowType(OFFlowAdded.OFFlowType flowType) {
        this.flowType = flowType;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public OFAddedAndFailedModBase getData() {
        return data;
    }

    public void setData(OFAddedAndFailedModBase data) {
        this.data = data;
    }

    @Override
    public void readFrom(ChannelBuffer data) {
        int start = data.readerIndex();
        if (data.readableBytes() >= MIN_LENGTH) {
            super.readFrom(data);
            this.flowType = OFFlowAdded.OFFlowType.values()[data.readShort()];
            this.code = data.readShort();
            data.skipBytes(PAD);

            int readLen = data.readerIndex() - start;
            int dataLen = this.getLength() - readLen;
            if (dataLen > 0) {
                if (flowType == OFFlowType.ENTRY) {
                    OFFlowModBody ofFlowModBody = new OFFlowModBody();
                    ofFlowModBody.readFrom(data,dataLen);
                    this.data = ofFlowModBody;
                } else if (flowType == OFFlowType.BLOCK) {
                   OFInstructionBlockModBody ofInstructionBlockModBody = new OFInstructionBlockModBody();
                    ofInstructionBlockModBody.setInstructionFactory(factory);
                    ofInstructionBlockModBody.readFrom(data,dataLen);
                    this.data = ofInstructionBlockModBody;
                } else if (flowType == OFFlowType.TABLE) {
                    OFTableModBody ofTableModBody = new OFTableModBody();
                    ofTableModBody.readFrom(data,dataLen);
                    this.data = ofTableModBody;
                } else {
                    LOGGER.error("unknown flowType, flowType={}", flowType);
                }
            }
        }
    }

    @Override
    public void writeTo(ChannelBuffer data) {
        int start = data.writerIndex();
        super.writeTo(data);
        data.writeShort(this.flowType.ordinal());
        data.writeShort(this.code);
        data.writeZero(PAD);
        if (this.data != null) {
            if (flowType == OFFlowType.ENTRY) {
                org.onosproject.floodlightpof.protocol.OFFlowModBody ofFlowModBody = (org.onosproject.floodlightpof.protocol.OFFlowModBody)this.data;
                ofFlowModBody.writeTo(data);
            } else if (flowType == OFFlowType.BLOCK) {
                org.onosproject.floodlightpof.protocol.OFInstructionBlockModBody ofInstructionBlockModBody = (org.onosproject.floodlightpof.protocol.OFInstructionBlockModBody)this.data;
                ofInstructionBlockModBody.writeTo(data);
            } else if (flowType == OFFlowType.TABLE) {
                OFTableModBody ofTableModBody = (OFTableModBody)this.data;
                ofTableModBody.writeTo(data);
            } else {
                LOGGER.error("unknown flowType, flowType={}", flowType);
            }

        }
        int msgLen=data.writerIndex()-start;
        data.setShort(start+2, msgLen);
    }
}
