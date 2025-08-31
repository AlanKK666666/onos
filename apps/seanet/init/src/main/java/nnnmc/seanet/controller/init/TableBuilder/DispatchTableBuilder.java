package nnnmc.seanet.controller.init.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Device;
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

import static nnnmc.seanet.controller.init.TableBuilder.Common.*;
import nnnmc.seanet.controller.init.FlowRuleSender;
/**
 * 完成ipv6表初始化
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class DispatchTableBuilder extends TableBuilder{
    private static final Logger log = LoggerFactory.getLogger(DispatchTableBuilder.class);

    public DispatchTableBuilder(){
        InsblockState firstState = new InsblockState();
        setState(firstState);
    }

    @Override
    public TableBuilder getNextTable() {
        return new IPv4TableBuilder();
    }

    //TableMode状态
    private class TableModState extends TableState{
        public TableModState(){
            //生成流表构造函数
            FlowRuleBuilder tableModBuilder = (deviceId, appId) -> buildDispatchTable(deviceId,appId);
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
            FlowRuleBuilder defaultInsblock = (deviceId, appId) -> buildTable0DefaultInstructionBlock(deviceId,appId);
            FlowRuleBuilder entryBlock = (deviceId, appId) -> buildEntryInstructionBlock(deviceId,appId);
            //添加流表构造函数
            addFlowRuleBuilder(defaultInsblock);
            addFlowRuleBuilder(entryBlock);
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
            int[] arpInfo = {0x0806, 0, 0, 0, 0, 0, 0, 0};
            boolean[] arpMask = {true, false, false, false, false, false, false, false};
            int[] icmpV6Info = {0, 0x3a, 0, 0, 0, 0, 1, 0};
            boolean[] icmpV6Mask = {false, true, false, false, false, true, true, false};
            int[] iraIntfInfo = {0, 0x92, 0, 3, 0, 0, 1, 0};
            boolean[] iraIntfMask = {false, true, false, true, true, true, true, true};
            int[] iraSHMInfo = {0, 0x92, 0, 1, 0, 0, 0, 0};
            boolean[] iraSHMMask = {false, true, false, true, true, true, false, true};
            int[] highRelHE = {0, 0x92, 0, 2, 0, 0, 0, 0};
            boolean[] highRelHEMask = {false, true, false, true, false, true, true, true};
            int[] highRelIntf = {0, 0x92, 0, 3, 1, 0, 1, 0};
            boolean[] highRelIntfMask = {false, true, false, true, true, true, true, true};
            int[] scmpIdLocal = {0, 0x92, 0, 0, 0, 0, 1, 1};
            boolean[] scmpIdLocalMask = {false, true, false, false, true, true, true, true};
            int[] scmpIdNoneLocal = {0, 0x92, 0, 0, 0, 0, 0, 1};
            boolean[] scmpIdNoneLocalMask = {false, true, false, false, true, true, true, true};
            int[] v4Info = {0x0800, 0, 0, 0, 0, 0, 0, 0};
            boolean[] v4Mask = {true, false, false, false, false, true, false, false};
            int[] v4PppInfo = {0x0021, 0, 0, 0, 0, 0, 0, 0};
            boolean[] v4PppMask = {true, false, false, false, false, true, false, false};
            int[] LLDPInfo = {0x88cc, 0, 0, 0, 0, 0, 0, 0};
            boolean[] LLDPMask = {true, false, false, false, false, false, false, false};
            // //生成流表构造函数
            FlowRuleBuilder arp = (deviceId, appId) -> buildDispatchTableEntry(deviceId,arpInfo,arpMask,appId, 16,0,0);
            FlowRuleBuilder icmpv6 = (deviceId, appId) -> buildDispatchTableEntry(deviceId,icmpV6Info,icmpV6Mask,appId, DeviceUtil.isLittleNode(FlowRuleSender.deviceService.getDevice(deviceId))? 2:3, DEFAULT_KNI0, 0);
            FlowRuleBuilder iraIntf = (deviceId, appId) -> buildDispatchTableEntry(deviceId,iraIntfInfo,iraIntfMask,appId,8,0,EXT_ADDR_TABLE_ID);
            FlowRuleBuilder iraSHM = (deviceId, appId) -> buildDispatchTableEntry(deviceId,iraSHMInfo,iraSHMMask,appId,8,0,EXT_ADDR_TABLE_ID);
            FlowRuleBuilder HighRelHEEntry = (deviceId, appId) -> buildDispatchTableEntry(deviceId,highRelHE,highRelHEMask,appId,10,0,IPV6_HOST_TABLE_ID);
            FlowRuleBuilder HighRelIntfEntry = (deviceId, appId) -> buildDispatchTableEntry(deviceId,highRelIntf,highRelIntfMask,appId,1,HE_SHM,0);
            FlowRuleBuilder scmpIdLocalEntry = (deviceId, appId) -> buildDispatchTableEntry(deviceId,scmpIdLocal,scmpIdLocalMask,appId,12,0,MLPSEAID_TABLE_ID);
            FlowRuleBuilder scmpIdNoneLocalEntry = (deviceId, appId) -> buildDispatchTableEntry(deviceId,scmpIdNoneLocal,scmpIdNoneLocalMask,appId,4,0,OFIB1_TABLE_ID);
            FlowRuleBuilder Ipv4Entry = (deviceId, appId) -> buildDispatchTableEntry(deviceId,v4Info,v4Mask,appId,16,0,IPV4_TABLE_ID);
            FlowRuleBuilder Ipv4PppEntry = (deviceId, appId) -> buildDispatchTableEntry(deviceId,v4PppInfo,v4PppMask,appId,16,0,IPV4_TABLE_ID);
            FlowRuleBuilder LLDPEntry = (deviceId, appId) -> buildDispatchTableEntry(deviceId,LLDPInfo,LLDPMask,appId,3,0,0);
            //mlp temp
            int[] mlpIraIntfInfo = {0, 0x92, 1, 3, 0, 0, 1, 0};
            boolean[] mlpIraIntfMask = {false, true, true, true, true, true, true, true};
            int[] mlpIraSHMInfo = {0, 0x92, 1, 1, 0, 0, 0, 0};
            boolean[] mlpIraSHMMask = {false, true, true, true, true, true, false, true};
            FlowRuleBuilder mlpIraIntf = (deviceId, appId) -> buildDispatchTableEntry(deviceId,mlpIraIntfInfo,mlpIraIntfMask,appId,13,0,MLPSEAID_TABLE_ID,BASE_PRIORITY+1000);
            FlowRuleBuilder mlpIraSHM = (deviceId, appId) -> buildDispatchTableEntry(deviceId,mlpIraSHMInfo,mlpIraSHMMask,appId,13,0,MLPSEAID_TABLE_ID,BASE_PRIORITY+1000);
            addFlowRuleBuilder(mlpIraIntf);
            addFlowRuleBuilder(mlpIraSHM);

            // //添加流表构造函数
            addFlowRuleBuilder(arp);
            addFlowRuleBuilder(icmpv6);
            addFlowRuleBuilder(iraIntf);
            addFlowRuleBuilder(iraSHM);
            addFlowRuleBuilder(HighRelHEEntry);
            addFlowRuleBuilder(HighRelIntfEntry);
            addFlowRuleBuilder(scmpIdLocalEntry);
            addFlowRuleBuilder(scmpIdNoneLocalEntry);
            addFlowRuleBuilder(Ipv4Entry);
            addFlowRuleBuilder(Ipv4PppEntry);
            addFlowRuleBuilder(LLDPEntry);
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
    private FlowRule buildDispatchTable(DeviceId deviceId, ApplicationId appId){
        log.debug("buildIpv6Table {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET_METADATA, 0, PKT_INFO_LENGTH_IN_PACKETMETADATA);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,DISPATCH_TABLE_SIZE,DISPATCH_TABLE_FLOWMETADATA_LEN,"DispatchTable",buildTable0DefaultInstructionBlock(deviceId,appId).id().value()),deviceId);//添加默认指令块

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(DISPATCH_TABLE_ID)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }
    private FlowRule buildTable0DefaultInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //move到ip头
        OFMatch20 ofMatch20_ip_offset = new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA, 8);
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_ip_offset));
        //goto NATv6表
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(NATV6_TABLE_ID));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }


    private FlowRule buildDispatchTableEntry(DeviceId deviceId, int[] infos, boolean[] infoFlags, ApplicationId appId, int actionOffset, int outport, int tableId){
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        String pktInfo = buildPktInfoValue(infos);
        String pktInfoMask = buildPktInfoMask(infoFlags);
        selector.addOFMatchX("PKT_INFO",FieldId.PACKET_METADATA,(0*8),(PKT_INFO_LENGTH_IN_PACKETMETADATA),pktInfo,pktInfoMask);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;
        flowModTreatment = new FlowModTreatment(CommonConstants.DISPATCH_INSBLOCK);
        flowModTreatment.setFlowmetadaLen(4);
        flowModTreatment.putBytes2FlowMetadata(0, new byte[]{(byte) (actionOffset & 0xFF)});
        flowModTreatment.putBytes2FlowMetadata(1, CommonUtil.shortToBytesArray((short)outport));
        flowModTreatment.putBytes2FlowMetadata(3, new byte[]{(byte) (tableId & 0xFF)});

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(DISPATCH_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .makePermanent()
                .withPriority(BASE_PRIORITY)
                .build();



        log.debug("------------{} build one dispatch entry,flowRule is {}",deviceId,flowRule);
        return flowRule;
    }

    private FlowRule buildDispatchTableEntry(DeviceId deviceId, int[] infos, boolean[] infoFlags, ApplicationId appId, int actionOffset, int outport, int tableId, int priority){
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        String pktInfo = buildPktInfoValue(infos);
        String pktInfoMask = buildPktInfoMask(infoFlags);
        selector.addOFMatchX("PKT_INFO",FieldId.PACKET_METADATA,(0*8),(PKT_INFO_LENGTH_IN_PACKETMETADATA),pktInfo,pktInfoMask);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;
        flowModTreatment = new FlowModTreatment(CommonConstants.DISPATCH_INSBLOCK);
        flowModTreatment.setFlowmetadaLen(4);
        flowModTreatment.putBytes2FlowMetadata(0, new byte[]{(byte) (actionOffset & 0xFF)});
        flowModTreatment.putBytes2FlowMetadata(1, CommonUtil.shortToBytesArray((short)outport));
        flowModTreatment.putBytes2FlowMetadata(3, new byte[]{(byte) (tableId & 0xFF)});

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(DISPATCH_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .makePermanent()
                .withPriority(priority)
                .build();



        log.debug("------------{} build one dispatch entry,flowRule is {}",deviceId,flowRule);
        return flowRule;
    }

    private FlowRule buildEntryInstructionBlock(DeviceId deviceId,ApplicationId appId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        OFMatch20 actionOffset = new OFMatch20(FieldId.FLOW_METADATA, 0, 1*8);
        OFMatch20 outPort = new OFMatch20(FieldId.FLOW_METADATA, 1*8, 2*8);
        OFMatch20 tableId = new OFMatch20(FieldId.FLOW_METADATA, 3*8, 1*8);
        OFMatch20 ea = new OFMatch20(FieldId.PACKET_METADATA, EA_OFFSET_IN_PACKETMETADATA, 1);
        OFMatch20 ofMatch20_idp_offset = new OFMatch20(FieldId.PACKET_METADATA, IDP_OFFSET_IN_PACKETMETADATA, 8);
        OFMatch20 ip_offset = new OFMatch20(FieldId.PACKET_METADATA, IP_OFFSET_IN_PACKETMETADATA, 8);

        //跳转到action offset开始执行
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, actionOffset));

        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, outPort));
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTM, outPort));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        //ea=0？
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(4, ea, 0));
        //goto seaid table
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_idp_offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0, DSTID_OFFSET_IN_IDP/8));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(SEAID_TABLE_ID));
        //goto table
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_idp_offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(tableId));
        //goto Host table
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ip_offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(tableId));
        //for mlp temp
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, new OFMatch20(FieldId.PACKET_METADATA, IRA_TYPE_OFFSET_IN_PACKETMETADATA, (4)), 1));// tratype=1
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(ofMatch20_idp_offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(tableId));
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        //drop
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());


        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withCookie(CommonConstants.DISPATCH_INSBLOCK)
                .build();

        return flowRule;
    }

    /**
     * 生成pktinfo string.单个字段不超过32bit
     * @param infoList
     * @return pktinfo string
     */
    private String buildPktInfoValue(int[] infoList){
        int patch = 8-PKT_INFO_LENGTH_IN_PACKETMETADATA%8;
        ByteBuffer buffer = ByteBuffer.allocate(3+PKT_INFO_LENGTH_IN_PACKETMETADATA/8+1);
        int pointer = 0;
        //组合pktinfo
        for(int i=0; i<infoList.length;i++){
            int info = infoList[i];
            int totalLength = PKTINFO_SEC_LENGTH[i]+patch;
            //获取当前buffer尾部byte
            int curRear = buffer.get();

            buffer.position(pointer);
            //当前尾部左移，与新加入info组合
            int newRear = info;
            if(PKTINFO_SEC_LENGTH[i]-8+patch<0){
                newRear += (curRear>>>(8-PKTINFO_SEC_LENGTH[i]-patch));

            }else{
                newRear += (curRear<<(PKTINFO_SEC_LENGTH[i]-8+patch));

            }
            newRear = newRear<<(32-totalLength);

            //将组合后的字节放入buffer，更新指针pointer并更新buffer的position（指向尾部字节）和尾部字节高位已被占用bit数patch
            buffer.putInt(newRear);
            pointer = pointer+totalLength/8;
            buffer.position(pointer);
            patch = totalLength%8;
        }
        //log.info("pktinfo buffer {} ", buffer.toString());
        //buffer转成hexstring 用common util
        byte[] pktInfoBytes = new byte[PKT_INFO_LENGTH_IN_PACKETMETADATA/8+1];
        buffer.position(0);
        buffer.get(pktInfoBytes);
        String res = CommonUtil.bytesToHex(pktInfoBytes);
        log.info("pktinfo string {} ", res);
        return res;
    }

    /**
     *  生成pktinfo mask string.单个字段不超过32bit
     * @param infoFlags
     * @return pktinfo mask string
     */
    private String buildPktInfoMask(boolean[] infoFlags){
        int patch = 8-PKT_INFO_LENGTH_IN_PACKETMETADATA%8;
        ByteBuffer buffer = ByteBuffer.allocate(3+PKT_INFO_LENGTH_IN_PACKETMETADATA/8+1);
        int pointer = 0;
        //组合pktinfo
        for(int i=0; i<infoFlags.length;i++){
            boolean flag = infoFlags[i];
            int mask=0;
            if(flag){
                mask = 0xffffffff>>>(32-PKTINFO_SEC_LENGTH[i]);
            }
            int totalLength = PKTINFO_SEC_LENGTH[i]+patch;
            //获取当前buffer尾部byte
            int curRear = buffer.get();
            buffer.position(pointer);
            //当前尾部左移，与新加入info组合
            int newRear = mask;
            if(PKTINFO_SEC_LENGTH[i]-8+patch<0){
                newRear += (curRear>>>(8-PKTINFO_SEC_LENGTH[i]-patch));
            }else{
                newRear += (curRear<<(PKTINFO_SEC_LENGTH[i]-8+patch));
            }
            newRear = newRear<<(32-totalLength);
            //将组合后的字节放入buffer，更新指针pointer并更新buffer的position（指向尾部字节）和尾部字节高位已被占用bit数patch
            buffer.putInt(newRear);
            pointer = pointer+totalLength/8;
            buffer.position(pointer);
            patch = totalLength%8;
        }
        //log.info("pktinfo mask buffer {} ", buffer.toString());
        //buffer转成hexstring 用common util
        byte[] pktInfoBytes = new byte[PKT_INFO_LENGTH_IN_PACKETMETADATA/8+1];
        buffer.position(0);
        buffer.get(pktInfoBytes);
        String res = CommonUtil.bytesToHex(pktInfoBytes);
        log.info("pktinfo mask string {} ", res);
        return res;
    }

}
