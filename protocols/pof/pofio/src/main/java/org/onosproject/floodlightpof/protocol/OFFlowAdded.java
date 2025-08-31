package org.onosproject.floodlightpof.protocol;

import org.jboss.netty.buffer.ChannelBuffer;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactory;
import org.onosproject.floodlightpof.protocol.factory.OFInstructionFactoryAware;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactory;
import org.onosproject.floodlightpof.protocol.factory.OFMessageFactoryAware;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;
import org.onosproject.floodlightpof.protocol.OFFlowModBody;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockModBody;
import org.onosproject.floodlightpof.protocol.table.OFTableModBody;
import org.onosproject.floodlightpof.protocol.OFAddedAndFailedModBase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * flowrule add feedback message
 *
 * @date 2023年4月3日
 * @author luliangwei
 */
public class OFFlowAdded  extends OFMessage implements OFInstructionFactoryAware,Cloneable {

    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(OFFlowAdded.class);
    /**
     * skip gap;
     */
    protected static final int PAD = 6;

    /**
     * min readable data length.
     */
    public static final int MIN_LENGTH = OFMessage.MINIMUM_LENGTH + 2 + 6;

    /**
     * instruction factory
     */
    private OFInstructionFactory factory;

    /**
     * the type of FlowRule.
     */
    protected OFFlowType flowType;

    /**
     * raw data of the oringnal flowrule
     */
    protected OFAddedAndFailedModBase data;

    /**
     * The FlowAdded and FlowFailed type
     */
    public enum OFFlowType {
        /**
         * 0
         */
        ENTRY,
        /**
         * 1
         */
        TABLE,
        /**
         * 2
         */
        BLOCK;
    }

    /**
     * constructor
     */
    public OFFlowAdded() {
        super();
        this.type = OFType.FLOW_ADDED;
    }

    public OFFlowType getFlowType() {
        return flowType;
    }

    public OFFlowAdded withFlowType(OFFlowType flowType) {
        this.flowType = flowType;
        return this;
    }

    public OFFlowAdded withData(OFAddedAndFailedModBase data) {
        this.data = data;
        return this;
    }

    public OFAddedAndFailedModBase getData() {
        return data;
    }

    public void setData(OFAddedAndFailedModBase data) {
        this.data = data;
    }

    public void setFlowType(OFFlowType flowType) {
        this.flowType = flowType;
    }


    @Override
    public void setInstructionFactory(OFInstructionFactory instructionFactory) {
        this.factory = instructionFactory;
    }

    @Override
    public void readFrom(ChannelBuffer data) {
        int start = data.readerIndex();
        if (data.readableBytes() >= MIN_LENGTH) {
            super.readFrom(data);
            this.flowType = OFFlowType.values()[data.readShort()];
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
        int start=data.writerIndex();
        super.writeTo(data);

        data.writeShort(flowType.ordinal());
        data.writeZero(PAD);
        if (this.data != null) {
            if (flowType == OFFlowType.ENTRY) {
                OFFlowModBody ofFlowModBody = (OFFlowModBody)this.data;
                ofFlowModBody.writeTo(data);
            } else if (flowType == OFFlowType.BLOCK) {
                OFInstructionBlockModBody ofInstructionBlockModBody = (OFInstructionBlockModBody)this.data;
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
