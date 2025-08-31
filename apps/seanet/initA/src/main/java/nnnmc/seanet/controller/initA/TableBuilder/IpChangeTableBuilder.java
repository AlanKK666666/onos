package nnnmc.seanet.controller.initA.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import nnnmc.seanet.common.constants.CommonConstants;

public class IpChangeTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(IpChangeTableBuilder.class);

    public IpChangeTableBuilder(){ setState(new InsblockState()); }

    @Override
    public TableBuilder getNextTable() { return new MLPSeaIdTableBuilder(); }

    private class TableModState extends TableState{
        public TableModState(){ addFlowRuleBuilder((deviceId, appId) -> buildIpChangeTableBuilderTable(deviceId, appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return this; }
    }
    private class InsblockState extends TableState{
        public InsblockState(){ addFlowRuleBuilder((deviceId, appId) -> buildDefaultInstructionBlock(deviceId,appId)); addFlowRuleBuilder((deviceId, appId) -> buildEntryInstructionBlock(deviceId,appId)); initIterator(); }
        public TableState getNextState(){ if(!hasNextFlowRule()){ this.end(); } return new TableModState(); }
    }

    private FlowRule buildIpChangeTableBuilderTable(DeviceId deviceId,  ApplicationId appId) {
        OFMatch20Selector selector = new OFMatch20Selector();
        TrafficSelector.Builder ts = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TableModTreatment TableTreatment = new TableModTreatment(OFTableType.OF_LINEAR_TABLE, IP_CHANGE_TABLE_SIZE, IP_CHANGE_TABLE_FLOWMETADATA_LEN, "IpChangeTable", buildDefaultInstructionBlock(deviceId,appId).id().value());
        enableBytesCount(TableTreatment);
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(TableTreatment, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).forTable(IP_CHANGE_TABLE_ID).withSelector(ts.build()).withTreatment(tt.build()).build();
    }

    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId,ApplicationId appId) {
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        ins.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));
        instructionBlockBuilder.extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(instructionBlockBuilder.build()).build();
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {
        InstructionBlockModTreatment ins = new InstructionBlockModTreatment();
        OFMatch20 iraType = new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, IRA_TYPE_LENGTH_IN_PACKETMETADATA);
        OFMatch20 extAddr = new OFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, 16*8);
        OFMatch20 extAddrPkt = new OFMatch20(FieldId.PACKET, 0, 16*8);
        OFMatch20 ipFlowMeta = new OFMatch20(FieldId.FLOW_METADATA, 0, 16*8);
        OFMatch20 srcIndexFlowMeta = new OFMatch20(FieldId.FLOW_METADATA, 16*8+4, 4);
        OFMatch20 srcIndexPktMeta = new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA);
        OFMatch20 idpOffset = new OFMatch20(FieldId.PACKET_METADATA,IDP_OFFSET_IN_PACKETMETADATA,8);
        OFMatch20 SSeaIdType = new OFMatch20(FieldId.PACKET,SIDTYPE_OFFSET_IN_IDP,4);
        ins.addInstruction(new OFInstructionBranch(8, iraType, IRA_MULTICAST));
        ins.addInstruction(new OFInstructionBranch(2, SSeaIdType, 0));
        ins.addInstruction(new OFInstructionRelativeJump(0,2));
        ins.addInstruction(new OFInstructionMovePacketOffset(0,ID_LEN_IN_IDP));
        ins.addInstruction(new OFInstructionMovePacketOffset(0,ID_LEN_IN_IDP));
        ins.addInstruction(new OFInstructionMovePacketOffset(0,4+DSTID_OFFSET_IN_IDP/8));
        ins.addInstruction(new OFInstructionSetField(extAddrPkt, ipFlowMeta));
        ins.addInstruction(new OFInstructionSetPacketOffset(idpOffset));
        ins.addInstruction(new OFInstructionSetField(extAddr, ipFlowMeta));
        ins.addInstruction(new OFInstructionSetField(srcIndexPktMeta, srcIndexFlowMeta));
        ins.addInstruction(new OFInstructionGotoTable(OFIB1_TABLE_ID));
        TrafficTreatment.Builder tt = DefaultTrafficTreatment.builder().extension(ins, deviceId);
        return new PofFlowRuleBuilder().fromApp(appId).forDevice(deviceId).withTreatment(tt.build()).withCookie(CommonConstants.IP_CHANGE_INSBLOCK).build();
    }

    private void enableBytesCount(ExtensionTreatment extensionTreatment) {
        if (extensionTreatment instanceof FlowModTreatment) {
            FlowModTreatment treatment = ((FlowModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.FlowModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.FlowModFlags.SEND_FLOW_REM)
                    .disableFlag(OFModFlags.FlowModFlags.NO_BYT_COUNTS);
            return;
        }
        if (extensionTreatment instanceof TableModTreatment) {
            TableModTreatment treatment = ((TableModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.TableModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.TableModFlags.NO_BYT_COUNTS);
        }
    }
}
