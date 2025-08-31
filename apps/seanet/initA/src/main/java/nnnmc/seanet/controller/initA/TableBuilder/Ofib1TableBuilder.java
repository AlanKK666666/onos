package nnnmc.seanet.controller.initA.TableBuilder;

import nnnmc.seanet.common.constants.CommonConstants;
import org.onosproject.core.ApplicationId;
import org.onosproject.floodlightpof.protocol.OFGlobal;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionBranch;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionConditionJmp;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoDirectTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionMovePacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionRelativeJump;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetField;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetPacketOffset;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionWriteMetadata;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.AUXID_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.CALCUTEMP_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.CODE_LEN_IN_SCMPID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.CODE_OFFSET_IN_SCMPID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.DIRECT_UNDERLAY_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.DSTID_OFFSET_IN_IDP;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.EXT_ADDR_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.EXT_DST_FLAG_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.HEADERLEN_LEN_IN_IDP;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.HEADERLEN_OFFSET_IN_IDP;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.IDP_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.INPORT_GATEWAY;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.INPORT_TYPE_LEN_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.INPORT_TYPE_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.INT_FLAG_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.INT_TABLE_ID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.IRA_TYPE_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.MIrA_LEN_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.MIrA_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.MLP_CUSTOMINFO_TYPE_LEN_IN_SCMPID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.MLP_CUSTOMINFO_TYPE_OFFSET_IN_SCMPID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.MLP_EMITTIME_IN_SCMPID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.MLP_RECIEVETIME_IN_SCMPID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.MULTICAST_TOPO_ID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.NEXTIP_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.OFIB1_FLOWMETADATA_LEN;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.OFIB1_TABLE_ID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.OFIB1_TABLE_SIZE;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.OFIB2_TABLE_ID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.OFIB_INDEX_LEN_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.OFIB_INDEX_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.SCMPID_FLAG_OFFSET;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.SEAID_DEFAULT_LEN;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.SERVTYPE_LEN_IN_IDP;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.SERVTYPE_OFFSET_IN_IDP;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.SIDTYPE_OFFSET_IN_IDP;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.SRCINDEX_LEN_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.SRCINDEX_OFFSET_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.SRCV6_TABLE_ID;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.UIrA_LEN_IN_IDP;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.UIrA_LEN_IN_PACKETMETADATA;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.UIrA_OFFSET_IN_IDP;
import static nnnmc.seanet.controller.initA.TableBuilder.Common.UIrA_OFFSET_IN_PACKETMETADATA;
/**
 * 完成overlay1表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class Ofib1TableBuilder extends TableBuilder{

    private static final Logger log = LoggerFactory.getLogger(Ofib1TableBuilder.class);

    public Ofib1TableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new Ofib2TableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildOFIBTable(deviceId, OFIB1_TABLE_ID,appId);
            //添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
            //初始化流表构造函数迭代器
            initIterator();
        }


        @Override
        public TableState getNextState(){
            //若无下一条表项，本状态结束，不再转入其他状态
            if(!hasNextFlowRule()){
                this.end();
            }
            return this;
        }


    }
    //Entry状态
    private class InsblockState extends TableState{

        public InsblockState(){
            //生成流表构造函数
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDeafultInsBlockForOfib1(deviceId,appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInsBlockForOfib1(deviceId,appId);
            //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entryInsblock);
            //初始化流表构造函数迭代器
            initIterator();
        }


        @Override
        public TableState getNextState(){
            //若无下一条表项，本状态结束，转入TableModState
            if(!hasNextFlowRule()){
                this.end();
            }
            return new TableModState();
        }

    }

    private FlowRule buildOFIBTable(DeviceId deviceId, int tableId, ApplicationId appId){
        log.debug("buildOFIBTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, 16*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,OFIB1_TABLE_SIZE,OFIB1_FLOWMETADATA_LEN,"oFibTable",buildDeafultInsBlockForOfib1(deviceId,appId).id().value()),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
    private FlowRule buildDeafultInsBlockForOfib1(DeviceId deviceId,ApplicationId appId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        // 实际使用的45号表默认指令块
        OFMatch20 srcIndexOfMatch = new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA);
        OFMatch20 IDPHeaderLengthOfMatch = new OFMatch20(FieldId.PACKET, HEADERLEN_OFFSET_IN_IDP, HEADERLEN_LEN_IN_IDP);
        OFMatch20 MpcMPCodeOfMatch = new OFMatch20(FieldId.PACKET, CODE_OFFSET_IN_SCMPID, CODE_LEN_IN_SCMPID);
        OFMatch20 customInfoTypeMatch = new OFMatch20(FieldId.PACKET, MLP_CUSTOMINFO_TYPE_OFFSET_IN_SCMPID, MLP_CUSTOMINFO_TYPE_LEN_IN_SCMPID);
        OFMatch20 UIrAOfMatch = new OFMatch20(FieldId.PACKET_METADATA, UIrA_OFFSET_IN_PACKETMETADATA, UIrA_LEN_IN_PACKETMETADATA);
        OFMatch20 UIrAPktOfMatch = new OFMatch20(FieldId.PACKET, UIrA_OFFSET_IN_IDP, UIrA_LEN_IN_IDP);
        OFMatch20 emitTimeOfMatch = new OFMatch20(FieldId.PACKET, MLP_EMITTIME_IN_SCMPID, 8 * 8);
        OFMatch20 AuxIDOfMatch = new OFMatch20(FieldId.PACKET_METADATA, AUXID_OFFSET_IN_PACKETMETADATA, 8);
        //multipath scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(13, new OFMatch20(FieldId.PACKET_METADATA, SCMPID_FLAG_OFFSET, (1)), 1));// scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(12, new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, (4)), 1));// tratype=1
        //写包内UIra到PKTMETA
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(UIrAOfMatch, UIrAPktOfMatch));
        //move to scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, IDPHeaderLengthOfMatch));
        //code = 1,custominfotype =5,Uira=1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(9,MpcMPCodeOfMatch, 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(8,customInfoTypeMatch, 5));
        //Uira小于等于1时打时间戳
        instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_VALUE, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, UIrAOfMatch, 1,6,1,7));
        //打时间戳 set auxip到nextip，goto srcv6
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(emitTimeOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(AuxIDOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, 4+SEAID_DEFAULT_LEN/8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16 * 8), new OFMatch20(FieldId.PACKET, 0, (16 * 8))));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndexOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(emitTimeOfMatch));
        //非mlp-scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, new OFMatch20(FieldId.PACKET_METADATA, DIRECT_UNDERLAY_OFFSET_IN_PACKETMETADATA, (1)), 1));// direct_underlay_for_OFIB1=1
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16 * 8), new OFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, (16 * 8))));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndexOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, new OFMatch20(FieldId.PACKET, SERVTYPE_OFFSET_IN_IDP, SERVTYPE_LEN_IN_IDP), 0));// topo 0
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16 * 8), new OFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, (16 * 8))));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndexOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, new OFMatch20(FieldId.PACKET, SERVTYPE_OFFSET_IN_IDP, SERVTYPE_LEN_IN_IDP), MULTICAST_TOPO_ID));// topo 17
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16 * 8), new OFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, (16 * 8))));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndexOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());

        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildEntryInsBlockForOfib1(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        OFMatch20 actionOffset = new OFMatch20(FieldId.FLOW_METADATA, 0, 1*8);
        OFMatch20 servType = new OFMatch20(FieldId.PACKET,SERVTYPE_OFFSET_IN_IDP, SERVTYPE_LEN_IN_IDP);
        OFMatch20 extAddr = new OFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, 16*8);
        OFMatch20 nextIp = new OFMatch20(FieldId.PACKET_METADATA, NEXTIP_OFFSET_IN_PACKETMETADATA, 16*8);
        OFMatch20 importType = new OFMatch20(FieldId.PACKET_METADATA, INPORT_TYPE_OFFSET_IN_PACKETMETADATA, INPORT_TYPE_LEN_IN_PACKETMETADATA);
        OFMatch20 extDstFlag = new OFMatch20(FieldId.PACKET_METADATA, EXT_DST_FLAG_OFFSET_IN_PACKETMETADATA, 1);
        OFMatch20 intFlag = new OFMatch20(FieldId.PACKET_METADATA, INT_FLAG_IN_PACKETMETADATA, 1);
        OFMatch20 srcIndex = new OFMatch20(FieldId.PACKET_METADATA, SRCINDEX_OFFSET_IN_PACKETMETADATA, SRCINDEX_LEN_IN_PACKETMETADATA);

        OFMatch20 IDPHeaderLengthOfMatch = new OFMatch20(FieldId.PACKET, HEADERLEN_OFFSET_IN_IDP, HEADERLEN_LEN_IN_IDP);
        OFMatch20 MpcMPCodeOfMatch = new OFMatch20(FieldId.PACKET, CODE_OFFSET_IN_SCMPID, CODE_LEN_IN_SCMPID);
        OFMatch20 customInfoTypeMatch = new OFMatch20(FieldId.PACKET, MLP_CUSTOMINFO_TYPE_OFFSET_IN_SCMPID, MLP_CUSTOMINFO_TYPE_LEN_IN_SCMPID);
        OFMatch20 UIrAOfMatch = new OFMatch20(FieldId.PACKET_METADATA, UIrA_OFFSET_IN_PACKETMETADATA, UIrA_LEN_IN_PACKETMETADATA);
        OFMatch20 UIrAPktOfMatch = new OFMatch20(FieldId.PACKET, UIrA_OFFSET_IN_IDP, UIrA_LEN_IN_IDP);
        OFMatch20 emitTimeOfMatch = new OFMatch20(FieldId.PACKET, MLP_EMITTIME_IN_SCMPID, 8 * 8);
        OFMatch20 recieveTimeOfMatch = new OFMatch20(FieldId.PACKET, MLP_RECIEVETIME_IN_SCMPID, 8 * 8);
        OFMatch20 AuxIDOfMatch = new OFMatch20(FieldId.PACKET_METADATA, AUXID_OFFSET_IN_PACKETMETADATA, 8);
        OFMatch20 SSeaIdType = new OFMatch20(FieldId.PACKET,SIDTYPE_OFFSET_IN_IDP,4);
        OFMatch20 idpOffset = new OFMatch20(FieldId.PACKET_METADATA,IDP_OFFSET_IN_PACKETMETADATA,8);
        OFMatch20 mtpSrc = new OFMatch20(FieldId.PACKET,8*8,16*8);
        OFMatch20 MIrA = new OFMatch20(FieldId.PACKET_METADATA,MIrA_OFFSET_IN_PACKETMETADATA,MIrA_LEN_IN_PACKETMETADATA);
        OFMatch20 MLPIPHeadOffSet = new OFMatch20(FieldId.PACKET_METADATA,OFIB_INDEX_OFFSET_IN_PACKETMETADATA,2*8);
        OFMatch20 MLPIPRearOffSet = new OFMatch20(FieldId.PACKET_METADATA,OFIB_INDEX_OFFSET_IN_PACKETMETADATA+2*8,2*8);
        OFMatch20 MLPIPHeadOffSet_lower3 = new OFMatch20(FieldId.PACKET_METADATA,OFIB_INDEX_OFFSET_IN_PACKETMETADATA+(2*8-MIrA_LEN_IN_PACKETMETADATA),MIrA_LEN_IN_PACKETMETADATA);
        OFMatch20 MLPIPRearOffSet_lower3 = new OFMatch20(FieldId.PACKET_METADATA,OFIB_INDEX_OFFSET_IN_PACKETMETADATA+2*8+(2*8-MIrA_LEN_IN_PACKETMETADATA),MIrA_LEN_IN_PACKETMETADATA);
        OFMatch20 MLPIPRearTemp = new OFMatch20(FieldId.PACKET_METADATA,CALCUTEMP_OFFSET_IN_PACKETMETADATA+16*8,16*8);
        OFMatch20 MLPIPHeadTemp = new OFMatch20(FieldId.PACKET_METADATA,CALCUTEMP_OFFSET_IN_PACKETMETADATA,16*8);
        OFMatch20 pktOffset = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));

        //跳转到action offset开始执行
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, actionOffset));
        //非本机ip
        //multipath scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(13, new OFMatch20(FieldId.PACKET_METADATA, SCMPID_FLAG_OFFSET, (1)), 1));// scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(12, new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, (4)), 1));// tratype=1
        //写包内UIra到PKTMETA
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(UIrAOfMatch, UIrAPktOfMatch));
        //move to scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, IDPHeaderLengthOfMatch));
        //code = 1,custominfotype =5,Uira=1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(9,MpcMPCodeOfMatch, 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(8,customInfoTypeMatch, 5));
        //Uira等于1时打时间戳，将auxip写入nextip；uira == 0 时将extaddr写入nextip
        instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_VALUE, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, UIrAOfMatch, 1,6,1,7));
        //打时间戳 set auxip到nextip，goto srcv6
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(emitTimeOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(AuxIDOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, 4+SEAID_DEFAULT_LEN/8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(nextIp, new OFMatch20(FieldId.PACKET, 0, (16 * 8))));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndex));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(emitTimeOfMatch));

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, servType, 0));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(nextIp, extAddr));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndex));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, new OFMatch20(FieldId.PACKET_METADATA, DIRECT_UNDERLAY_OFFSET_IN_PACKETMETADATA, (1)), 1));// direct_underlay_for_OFIB1=1
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(nextIp, extAddr));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndex));
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(new OFMatch20(FieldId.PACKET_METADATA, (OFIB_INDEX_OFFSET_IN_PACKETMETADATA), (OFIB_INDEX_LEN_IN_PACKETMETADATA)), new OFMatch20(FieldId.FLOW_METADATA, 1 * 8, (OFIB_INDEX_LEN_IN_PACKETMETADATA))));
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA, (OFIB_INDEX_OFFSET_IN_PACKETMETADATA), (OFIB_INDEX_LEN_IN_PACKETMETADATA)),servType));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(OFIB2_TABLE_ID, 0, new OFMatch20(FieldId.PACKET_METADATA, (OFIB_INDEX_OFFSET_IN_PACKETMETADATA), (OFIB_INDEX_LEN_IN_PACKETMETADATA))));
        //本机ip
        //multipath scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(50, new OFMatch20(FieldId.PACKET_METADATA, SCMPID_FLAG_OFFSET, (1)), 1));// scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(49, new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, (4)), 1));// tratype=1
        //写包内UIra到PKTMETA
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(UIrAOfMatch, UIrAPktOfMatch));
        //move to scmp-id
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, IDPHeaderLengthOfMatch));
        //code = 1,custominfotype =5
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(42,MpcMPCodeOfMatch, 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(40,customInfoTypeMatch, 5));
        //1） 1条 code改为2  2）mtp-src写到extaddr 3）调转ip 4）写nextip  5）uIra =1 goto 48
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(MpcMPCodeOfMatch, "02"));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(extAddr, mtpSrc));
        //2） 7条 offset前移到extaddr，若S.SEAIDtype=0 move 12byte + SEAID LENGTH,否则move 12byte + SEAID LENGTH*2
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(idpOffset));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, SSeaIdType, 0));
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,2));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,SEAID_DEFAULT_LEN/8));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,SEAID_DEFAULT_LEN/8));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,4+DSTID_OFFSET_IN_IDP/8));
        //修改包内extaddr
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 0, 16*8), extAddr));
        instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_VALUE, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, MIrA, 1,22,22,1));//只有1跳时跳过ip调转
        //3）21条 到auxid开始调转ip
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(AuxIDOfMatch));
        //计算路径ip头尾相对auxId的偏移
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(MLPIPHeadOffSet_lower3, MIrA));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(MLPIPRearOffSet_lower3, MIrA));
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_LEFT_SHIFT, MLPIPHeadOffSet, 2));//ip数x4*8
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_LEFT_SHIFT, MLPIPRearOffSet, 4));//ip数x16*8
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, MLPIPRearOffSet, MLPIPHeadOffSet));//rearOffSet=ipNum*（16+4）*8
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(MLPIPHeadOffSet, "0014"));
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, MLPIPRearOffSet, pktOffset));//rearOffSet=auxIdoffset+ipNum*（16+4）*8
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, MLPIPHeadOffSet, pktOffset));//rearOffSet=auxIdoffset+20*8


        //若UIrA不大于3，结束循环
        instructionBlockModTreatment.addInstruction(new OFInstructionConditionJmp(OFGlobal.FROM_VALUE, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, OFGlobal.JMP_FORWARD, 0, UIrAOfMatch, 3,12,12,1));
        //暂存head ip
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(MLPIPHeadOffSet));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(MLPIPHeadTemp, new OFMatch20(FieldId.PACKET, 32, 16*8)));
        //暂存rear ip，替换成headip
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(MLPIPRearOffSet));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(MLPIPRearTemp, new OFMatch20(FieldId.PACKET, 32, 16*8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 32, 16*8),MLPIPHeadTemp));
        //set headip to reartemp
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(MLPIPHeadOffSet));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, 32, 16*8),MLPIPRearTemp));
        //head offset+20， rear offset -20
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, MLPIPRearOffSet, 20*8));//rearOffSet-20*8
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, MLPIPHeadOffSet, 20*8));//rearOffSet=auxIdoffset+20*8
        //pktmeta中 UIrA-2,跳回
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT, UIrAOfMatch, 2));
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1, 11));

        //4）2 条 偏移回到auxid，将第一个ip写入nextip
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(AuxIDOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, MIrA, 0));//mira为0时直接去extaddr
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(nextIp, extAddr));
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 2));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(nextIp, new OFMatch20(FieldId.PACKET, 20*8+32, 16*8)));
        //5）3条 回到idp_offset
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(idpOffset));
        //set pkt 中 UIrA=1
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(UIrAPktOfMatch,"01"));
        //goto srcv6
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndex));

        //code = 1,custominfotype =6或其他
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());

        //code = 2,pktin ,若custominfotype =5 打时间戳
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,MpcMPCodeOfMatch, 2));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,customInfoTypeMatch, 5));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(recieveTimeOfMatch));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, importType, INPORT_GATEWAY));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(extDstFlag,"01"));//gateway flag =1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,intFlag,1));//int_flag=1
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(INT_TABLE_ID));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(SRCV6_TABLE_ID, 0, srcIndex));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.OFIB1_INSBLOCK)
                .build();

        return flowRule;

    }


}
