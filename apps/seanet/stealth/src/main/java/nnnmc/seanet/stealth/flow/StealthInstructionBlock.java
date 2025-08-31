package nnnmc.seanet.stealth.flow;


import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.PofFlowRuleBuilder;

import nnnmc.seanet.stealth.consts.StealthPropertyConst;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StealthInstructionBlock {
      public static final Logger log = LoggerFactory.getLogger(StealthInstructionBlock.class);

      public static void  tabley20InstructionBlock(){
            InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
            // 判断是否存在源seaid来操作mvp的值+1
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
            instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(1,13));
            // ******************************//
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
      }
      public static void tabley25InstructionBlock(){
            InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
            // 乘以2
//            instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
//                    OFCalcType.OFPCT_LEFT_SHIFT,
//                    new OFMatch20(FieldId.PACKET_METADATA,19*8,1*8), 1));
            // 加上2
            instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(
                    OFCalcType.OFPCT_ADD,
                    new OFMatch20(FieldId.PACKET_METADATA,19*8,1*8), new OFMatch20(FieldId.FLOW_METADATA,2*8,2*8)));
            instructionBlockModTreatment.addInstruction(new OFInstructionGotoDirectTable(30,0,new OFMatch20(FieldId.PACKET_METADATA,19*8,1*8)));
      }
}
