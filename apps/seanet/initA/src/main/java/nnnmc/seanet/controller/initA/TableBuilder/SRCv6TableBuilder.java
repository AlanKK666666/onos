package nnnmc.seanet.controller.initA.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import nnnmc.seanet.common.constants.CommonConstants;
/**
 * 完成源地址表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class SRCv6TableBuilder extends TableBuilder {

    private static final Logger log = LoggerFactory.getLogger(SRCv6TableBuilder.class);
    private static OFMatch20 local = new OFMatch20(FieldId.PACKET_METADATA,LOCAL_OFFSET_IN_PACKETMETADATA,1);
    private static OFMatch20 rFlag = new OFMatch20(FieldId.PACKET_METADATA,RFLAG_OFFSET_IN_PACKETMETADATA,1);
    private static OFMatch20 ipOffset = new OFMatch20(FieldId.PACKET_METADATA,IP_OFFSET_IN_PACKETMETADATA,1*8);
    private static OFMatch20 localIp = new OFMatch20(FieldId.PACKET_METADATA, LOCAL_IP_OFFSET_IN_PACKETMETADATA, (16 * 8));
    private static OFMatch20 idpOffset = new OFMatch20(FieldId.PACKET_METADATA,IDP_OFFSET_IN_PACKETMETADATA,8);
    private static OFMatch20 seatlOffset = new OFMatch20(FieldId.PACKET_METADATA,SEATL_OFFSET_IN_PACKETMETADATA,1*8);
    private static OFMatch20 rFlagOffset = new OFMatch20(FieldId.PACKET_METADATA,RSIP_OFFSET_IN_PACKETMETADATA,1*8);
    private static OFMatch20 gatewayFlag = new OFMatch20(FieldId.PACKET_METADATA, GATEWAY_FLAG_IN_PACKETMETADATA, 1);
    private static OFMatch20 inPort = new OFMatch20(FieldId.INPORT,0*8,2*8);

    public SRCv6TableBuilder() {
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new IPv6HostTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState {
        public TableModState() {
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildSRCv6Table(deviceId, SRCV6_TABLE_ID,appId);
            //添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState() {
            //若无下一条表项，本状态结束，不再转入其他状态
            if (!hasNextFlowRule()) {
                this.end();
            }
            return this;
        }


    }

    //Entry状态
    private class InsblockState extends TableState {

        public InsblockState() {
            //生成流表构造函数
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDeafultInsBlockForSRCV6(deviceId,appId);
            FlowRuleBuilder entrytInsblock = (deviceId, appId) -> buildEntryInsBlockForSRCV6(deviceId,appId);
            //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entrytInsblock);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState() {
            //若无下一条表项，本状态结束，转入TableModState
            if (!hasNextFlowRule()) {
                this.end();
            }
            return new TableModState();
        }

    }

    private FlowRule buildSRCv6Table(DeviceId deviceId, int tableId, ApplicationId appId) {
        log.debug("buildOFIBTable {} begin", deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LINEAR_TABLE, SRCV6_TABLE_SIZE, SRCV6_TABLE_FLOWMETADATA_LEN, "SRCV6Table", buildDeafultInsBlockForSRCV6(deviceId,appId).id().value()), deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildDeafultInsBlockForSRCV6(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET_METADATA, GATEWAY_FLAG_IN_PACKETMETADATA, (1)),1));//gateway_flag=1
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,GATEWAY_PORT));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(IPV6_HOST_TABLE_ID));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildEntryInsBlockForSRCV6(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //gateway_flag=1则goto SEA_NAT表
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, gatewayFlag, 0x1));//gateway_flag
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,GATEWAY_PORT));

        //src表偏移在idp头部，需要置位到ip头进行ip修改
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ipOffset));
        //修改源IP
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (8 * 8), (16 * 8)), (0 * 8), MetadataType.FLOW_METADATA));
        //修改目的IP,xe来包则跳过
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,inPort, XE_PORT));
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,2));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (24 * 8), (16 * 8)), NEXTIP_OFFSET_IN_PACKETMETADATA, MetadataType.PACKET_METADATA));
        //高可靠包还需要修改rsip，并修改packet_metadata的local_ip
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(6,rFlag, 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(localIp, new OFMatch20(FieldId.FLOW_METADATA, (0 * 8), (16 * 8))));//修改local_ip
        //偏移置位到idp头
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(idpOffset)); //idp_offset
        //move到steal头部
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,seatlOffset)); //seatl_offset
        //move到rsip位置
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,rFlagOffset)); //rflag_offset
        //修改rsip
        instructionBlockModTreatment.addInstruction(new OFInstructionSetFieldFromMetadata(new OFMatch20(FieldId.PACKET, (0*8), (16 * 8)), (0 * 8), MetadataType.FLOW_METADATA));
        //跳回ip层头部
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ipOffset));
        //Goto Host表
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(IPV6_HOST_TABLE_ID));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.SRCV6_INSBLOCK)
                .build();

        return flowRule;

    }
}
