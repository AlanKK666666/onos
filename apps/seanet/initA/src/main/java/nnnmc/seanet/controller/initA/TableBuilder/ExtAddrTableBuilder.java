package nnnmc.seanet.controller.initA.TableBuilder;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.common.constants.CommonConstants;

import java.nio.ByteBuffer;

import static nnnmc.seanet.controller.initA.TableBuilder.Common.*;
/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/4/29
 * @since SeaCentralCtl 1.4.0
 **/
public class ExtAddrTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(ExtAddrTableBuilder.class);

    // FlowMetadata
    private static final int FLOW_META_DATA_CMP_RESULT_OFFSET = 1 * 8;
    private static final int FLOW_META_DATA_PKT_NUM_OFFSET = 4 * 8;
    private static final int FLOW_META_DATA_WEIGHT_NODE_NUM = 6 * 8;
    private static final int FLOW_META_DATA_CWS_LIST_OFFSET = 8 * 8;
    private static final int FLOW_META_DATA_NODE_LIST_OFFSET = 8 * 8 + 2 * 8;

    // IDP
    private static final int IDP_UIRA_OFFSET = 40 * 8 + 32 + 32 + 40 * 8 + 3;

    public ExtAddrTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new SeaIdTableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildExtAddrTable(deviceId,appId);
            //添加流表构造函数
            addFlowRuleBuilder(tableModBuilder);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState(){
            //若无下一条表项，本状态结束，不再转入其他状态
            if(!hasNextFlowRule()){
                this.end();
            }
            return new EntryState();
        }

    }
    //Entry状态
    private class InsblockState extends TableState{

        public InsblockState(){
            //生成流表构造函数
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildDefaultInstructionBlock(deviceId,appId);
            FlowRuleBuilder entryInsblock = (deviceId, appId) -> buildEntryInstructionBlock(deviceId,appId);
            //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entryInsblock);
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState(){
            //若无下一条表项，本状态结束，转入TableModState
            if(!hasNextFlowRule()){
                this.end();
            }
            return new TableModState();
        }

    }
    //Entry状态
    private class EntryState extends TableState{

        public EntryState(){
            // //添加流表构造函数
            //初始化流表构造函数迭代器
            initIterator();
        }


        public TableState getNextState(){
            //若无下一条表项，本状态结束，不再转入其他状态
            if(!hasNextFlowRule()){
                this.end();
            }
            return this;
        }
    }

    private FlowRule buildExtAddrTable(DeviceId deviceId, ApplicationId appId){
        log.debug("buildExtAddrTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, IRA_TYPE_LENGTH_IN_PACKETMETADATA);
        //selector.addOFMatch20(FieldId.PACKET_METADATA, EXT_ADDR_OFFSET_IN_PACKETMETADATA, 16*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,EXT_ADDR_TABLE_SIZE,EXT_ADDR_TABLE_FLOWMETADATA_LEN,"ExtAddrTable",buildDefaultInstructionBlock(deviceId,appId).id().value()),deviceId);//添加默认指令块

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(Common.EXT_ADDR_TABLE_ID)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
    private FlowRule buildDefaultInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();


        //iraType
        OFMatch20 iraType = new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, IRA_TYPE_LENGTH_IN_PACKETMETADATA);
        //iratype=3 move to dstId goto seaid table
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, iraType, IRA_MULTICAST));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, DSTID_OFFSET_IN_IDP/8));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(SEAID_TABLE_ID));
        //iratype=1 :ctl =1 pktin else drop
        OFMatch20 ctl = new OFMatch20(FieldId.PACKET_METADATA, CTL_OFFSET_IN_PACKETMETADATA, 1);
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(4, iraType, IRA_MULTIPATH));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ctl, 1));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        //iratype=0 : if ea=0 move to dstId goto seaid table, else goto fib1
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(5, iraType, IRA_ZERO));
        OFMatch20 ea = new OFMatch20(FieldId.PACKET_METADATA, EA_OFFSET_IN_PACKETMETADATA, 1);
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ea, 0));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, DSTID_OFFSET_IN_IDP/8));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(SEAID_TABLE_ID));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(Common.OFIB1_TABLE_ID));
        //drop
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        OFMatch20 actionOffset = new OFMatch20(FieldId.FLOW_METADATA, 0, 1*8);
        //跳转到action offset开始执行
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, actionOffset));
        //multipath
        //stealth
        instructionBlockModTreatment.addInstruction(
                new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET,4*8+4, 1*4), 0));
        // 如果不存在源seaid则
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
                OFCalcType.OFPCT_ADD,
                new OFMatch20(FieldId.PACKET,(30*8)+4, 1*8+4), 1));
        // direction 0 向前 1 向后 ,跳转数包含自己
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,2));
        // 如果存在
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
                OFCalcType.OFPCT_ADD,
                new OFMatch20(FieldId.PACKET,(50*8)+4, 1*8+4), 1));
        // ***********************//
        // 根据pacektMetaData 中ira TC是否等于0判断是否立即转发
        instructionBlockModTreatment.addInstruction(
                new OFInstructionBranch(10,new OFMatch20(FieldId.PACKET_METADATA,9*8, 1*8), 0));
        // 判断是否存在源seaid来操作ira TC, 这里的操作主要是为了随机到直接转发的情况兼容操作
        instructionBlockModTreatment.addInstruction(
                new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET,4*8+4, 1*4), 0));
        // 如果不存在源seaid则
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET,28*8,1*8),"00"));
        // direction 0 向前 1 向后 ,跳转数包含自己
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,2));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET,48*8,1*8),"00"));
        // packetMetadata中direct_fib
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,4*8+7,1),"01"));
        // packetMetadata中src_flag
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,4*8+5,1),"01"));
        // 偏移到dest_id direction 0 向前 1 向后  单位都是字节
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,8));
        // 第一位
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,19*8,1*8),"00"));

        // 跳转到id解析表
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(25));
        // 随机转发指令
        // 生成随机数，最大值是分母
        instructionBlockModTreatment.addInstruction(
                new OFInstructionSetField(
                        new OFMatch20(FieldId.FLOW_METADATA,1*8,1*8),
                        new OFMatch20(FieldId.FLOW_METADATA,4*8,1*8),
                        true));
        // 比较随机数和分子的大小
        // result filed1 field2
        // if filed1=filed2 result=0
        // if filed1>filed2 result=1
        // if filed1<filed2 result=2
        // 随机数 > 分子 (result==1) 那就是直接转发
        instructionBlockModTreatment.addInstruction(
                new OFInstructionCompare(
                        new OFMatch20(FieldId.FLOW_METADATA, 8*8, 1*8),
                        new OFMatch20(FieldId.FLOW_METADATA,1*8, 1*8),
                        new OFMatch20(FieldId.FLOW_METADATA, 3*8, 1*8)));
        // 判断两个数是否相等，相等继续执行，不相等，跳过指令数
        // 这里如果相等则表示要直接转发
        instructionBlockModTreatment.addInstruction(
                new OFInstructionBranch(
                        2,
                        new OFMatch20(FieldId.FLOW_METADATA, 8*8, 1*8),
                        1));
        // 跳转到直接转发
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,12));
        // ******************************//
        //ttl-1
        instructionBlockModTreatment.addInstruction(
                new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET,4*8+4, 1*4), 0));
        // 如果不存在源seaid则
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT,
                new OFMatch20(FieldId.PACKET,28*8,1*8),1));
        // direction 0 向前 1 向后 ,跳转数包含自己
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,2));
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT,
                new OFMatch20(FieldId.PACKET,48*8,1*8),1));
        //  这里是随机转发了
        //  生成下一跳的随机数
        instructionBlockModTreatment.addInstruction(
                new OFInstructionSetField(
                        new OFMatch20(FieldId.PACKET_METADATA,19*8,1*8),
                        new OFMatch20(FieldId.FLOW_METADATA,6*8,1*8),
                        true));
        // 偏移到aux seaid
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA, 15*8, 1*8)));
        // 跳转
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(25));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.EXTADDR_INSBLOCK)
                .build();

        return flowRule;
    }
}
