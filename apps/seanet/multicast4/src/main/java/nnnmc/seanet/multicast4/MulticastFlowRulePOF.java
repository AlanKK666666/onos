package nnnmc.seanet.multicast4;

import org.onosproject.net.DeviceId;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Iterator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.multicast4.Constants;
import nnnmc.seanet.multicast4.DeviceInfo;
import nnnmc.seanet.multicast4.MulticastFlowRule;
import nnnmc.seanet.multicast4.Util;
import nnnmc.seanet.multicast4.HexUtil;
import nnnmc.seanet.multicast4.MST;
import nnnmc.seanet.multicast4.MFT;

import nnnmc.seanet.controller.api.FibService;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibService;

import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleOperations;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.criteria.Criterion.Type;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;

import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.*;

import org.onosproject.core.ApplicationId;

import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.InstructionTreatment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MulticastFlowRulePOF extends MulticastFlowRule {
    private final Logger log = LoggerFactory.getLogger(getClass());

    public int ETHTableID = 0;
    public int SeacastTableID_for_Ipv6 = 20;
    public int SeacacheTableID_for_Ipv6 = 30;

    public int forwardTableId_for_Ipv6 = 60;
    public int forwardTableId_for_Ipv4 = 61;

    public int UDPTableID = 11;

    //l2
    private static final short ether_hdr_len = 6 + 6 + 2;

    //vlan
    private static final short vlan_len = 2 + 2;

    //ipv6
    private static final short ipv6_len = 16 * 8;
    private static final short ipv6srcip_offset_inseacasttable = 8 * 8;
    private static final short ipv6dstip_offset_inseacasttable = 8 * 8 + ipv6_len;

    private static final short eidnxthdr_offset = 40 * 8;
    private static final short eidnxthdr_len = 1 * 8;
    private static final short eidnxthdr_seacast = 0x1;
    private static final short eid_len160 = 20 * 8;
    private static final short srceid_offset = 464;
    private static final short dsteid_offset = eidnxthdr_offset + 4 * 8 + eid_len160;

    private static final short seadptype_offset = dsteid_offset + eid_len160;
    private static final short seadptype_len = 8;
    private static final short seacasttype_offset = seadptype_offset + seadptype_len;
    private static final short seacasttype_len = 4;
    private static final String seadpTypeMask = "FF";

    private static final String SEADPTYPE_SEACASTDATA = "60";

    //udp port
    private static final short udp_dst_port_offset = 2 * 8;
    private static final short udp_dst_port_len = 2 * 8;

    private static final int Priority_Default_SeacastTable_Data_GotoFIB = 3000;//seacast data to goto RN
    private static final int Priority_Default_SeacastTable_Data = 3001;//seacast data to drop in RN
    private static final int Priority_Default_SeacastTable = 3301;//seacast control msg
    private static final int Priority_Default_AppSrvMcast = 4300;
    private static final int Priority_Default_MIN_SeacastTable_Data = 3010;//seacast data
    private static final int Priority_Default_MAX_SeacastTable_Data = 3300;
    private static int priority_seacastentry = Priority_Default_MIN_SeacastTable_Data;//3010<priority_seacastentry<Priority_Default_MAX_SeacastTable_Data

    private static final String EIDMASK160 = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";

    private FlowRuleCache dropInstuctionCache = new FlowRuleCache();
    private Set<String> deviceipList = new HashSet<String>();
    private int isdnbn;

    //5g add match field in multicast table
    private static boolean bnmatch = false;

    public MulticastFlowRulePOF(DeviceId deviceId,FlowRuleService in_flowRuleService,PacketService packetService,ApplicationId in_appId){
        super(deviceId,in_flowRuleService,packetService,in_appId);
        isdnbn = Constants.Device_DNBN.Device_NOTDNBN;
        flowRuleService = in_flowRuleService;

        dropInstuctionCache.clear();
        deviceipList.clear();

        addDefaultInstructionBlock(deviceId);

    }

    @Override   //它修饰的方法，代表着方法一定是重写的
    public boolean isMulticastTable(DeviceId deviceId,int tableId){
        return ((tableId == SeacastTableID_for_Ipv6) || (tableId == UDPTableID));
    }

    @Override
    public int getFirstTableId(){
        return ETHTableID;
    }

    @Override
    public int getFIBTableId(){
        return forwardTableId_for_Ipv6;
    }

    @Override   //它修饰的方法，代表着方法一定是重写的
    public void removeOldFlowRules(DeviceId deviceId) {
        try {
            //seacast
            log.info("[multicast][removeOldFlowRules] delete entries");
            super.removeOldFlowRules(deviceId);

            dropInstuctionCache.remove(deviceId);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }
    @Override
    public int getFlowRuleNum(DeviceId deviceId){
        return flowEntrySentCache.size(deviceId);
    }

    @Override
    public void initializeEntries(DeviceId deviceId, boolean isAdded,int dnorbn,Set<String> in_deviceipList) {
        isdnbn = dnorbn;
        deviceipList = in_deviceipList;
        initializeAppServEntry(deviceId,isAdded,dnorbn);
    }

    @Override
    public void addSeacastDataEntry(DeviceInfo deviceinfo, String mcastEid, MFT mftinfo, String deviceipstr,MST rpmst,Set<MFT> mftlist) {
         FlowRule blockFlowRule = null;
         DeviceId deviceId = deviceinfo.deviceid;
        //////log.info("call buildSeacastDataInstructionsByMFIB,deviceid:{},mcastEid:{},time:{}\n",deviceId,mcastEid,System.currentTimeMillis());
        {
            blockFlowRule = buildSeacastDataInstructionsByMFIB(deviceId, SeacastTableID_for_Ipv6, mftinfo, deviceipstr, rpmst,mftlist);
            log.info("call buildSeacastDataInstructionsByMFIB1,deviceid:{},mcastEid:{},blockFlowRule:{}\n",deviceId,mcastEid,blockFlowRule);
            flowRuleService.applyFlowRules(blockFlowRule);
        }

        //////log.info("new SeacastDataInstruction over,deviceid:{},mcastEid:{},time:{}\n",deviceId,mcastEid,System.currentTimeMillis());
        if (Constants.ifusedeviceip == true) {
            //log.debug("add data entries,SeacastTableID_for_Ipv6,deviceid:{},deviceip:{},mcastEid:{}\n",deviceId,deviceip,mcastEid);
            addOrRemoveSeacastDataEntry(Constants.Command.ADD, deviceId, SeacastTableID_for_Ipv6, blockFlowRule, deviceipstr, mftinfo,rpmst);
        } else {
            for (String ipv6Dst : deviceipList) {
                    mftinfo.getOrSetStatus(2, 1);
                    //log.debug("add data entries,SeacastTableID_for_Ipv6,deviceid:{},mcastEid:{},ipv6Dst:{}\n",deviceId,mcastEid,ipv6Dst);
                    addOrRemoveSeacastDataEntry(Constants.Command.ADD, deviceId, SeacastTableID_for_Ipv6, blockFlowRule, ipv6Dst, mftinfo,rpmst);

            }
        }
    }

    @Override
    public void removeSeacastDataEntry(DeviceId deviceId, MFT mftinfo, String deviceipstr,MST rpmst) {
         //log.info("device {} flowTable {} eid:{} ipv6Dst:{} begin!",deviceId, tableId,mftinfo.getEid(),ipv6Dst);
        addOrRemoveSeacastDataEntry(Constants.Command.REMOVE, deviceId, SeacastTableID_for_Ipv6, buildDropInstructionBlock(deviceId), deviceipstr, mftinfo,rpmst);

        //log.info("device {} flowTable {} eid {} blockid {} entryid{} size {}!",deviceId, tableId,mftinfo.getEid(),blockCookie,flowRule.id().value(),flowEntrySentCache.size(deviceId));

    }

    @Override
    public void packetOut(DeviceId deviceId, int tableId, ByteBuffer packet) {
        ////log.info("deviceId:{},tableid:{}",deviceId,tableId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionTreatment instructionTreatment = new InstructionTreatment();

        instructionTreatment.addInstruction(new OFInstructionGotoTable(tableId));

        trafficTreatmentBuilder.extension(instructionTreatment, deviceId);

        packetService.emit(new DefaultOutboundPacket(deviceId, trafficTreatmentBuilder.build(), packet));
    }

        //default seacast action:
    private void initializeSeacastEntry(DeviceId deviceId, boolean isAdded, Set<String> deviceipList) {
        //////log.info("deviceId:{}",deviceId);
		/*
		addOrRemoveSeacastEntry(Constants.Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "21", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Constants.Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "22", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Constants.Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "23", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Constants.Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "24", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Constants.Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "25", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		addOrRemoveSeacastEntry(Constants.Command.ADD,deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "26", seadpTypeMask, "0000000000000000000000000000000000000001", EIDMASK160, deviceService, flowRuleService);
		*/
        addOrRemoveSeacastEntry(Constants.Command.ADD, deviceId, SeacastTableID_for_Ipv6, Priority_Default_SeacastTable, "29", seadpTypeMask, "fffff00000000000000000000000000000000001", EIDMASK160);


    }

    private void initializeAppServEntry(DeviceId deviceId, boolean isAdded,int dnorbn) {
        if (isAdded) {
            log.info("[multicast][onInterfaceAddedOrRemoved] add entrys......");
            //seaep-reply
            addOrRemoveSeacastAppServDefaultEntry(Constants.Command.ADD, deviceId, UDPTableID, Constants.SEAEP_SRCPORT_STR, "FFFF", Priority_Default_AppSrvMcast);

            //seasw info collection
            addOrRemoveSeacastAppServDefaultEntry(Constants.Command.ADD, deviceId, UDPTableID, Constants.SEASWINFO_COLLECTION_STR, "FFFF", Priority_Default_AppSrvMcast);

            if(dnorbn==Constants.Device_DNBN.Device_DN) {
                log.info("add 5g hello entry");
                //5g hello
                addOrRemoveSeacastAppServDefaultEntry(Constants.Command.ADD, deviceId, UDPTableID, Constants.UE2DN_HELLO_PORT_STRING, "FFFF", Priority_Default_AppSrvMcast);
            }
        } else {
            //log.debug("[multicast][onInterfaceAddedOrRemoved] remove entrys......");
            //seaep-reply
            addOrRemoveSeacastAppServDefaultEntry(Constants.Command.REMOVE, deviceId, UDPTableID, Constants.SEAEP_SRCPORT_STR, "FFFF", Priority_Default_AppSrvMcast);

            //seasw info collection
            addOrRemoveSeacastAppServDefaultEntry(Constants.Command.REMOVE, deviceId, UDPTableID, Constants.SEASWINFO_COLLECTION_STR, "FFFF", Priority_Default_AppSrvMcast);

            if(dnorbn==Constants.Device_DNBN.Device_DN) {
                log.info("remove 5g hello entry");
                //5g hello collection
                addOrRemoveSeacastAppServDefaultEntry(Constants.Command.REMOVE, deviceId, UDPTableID, Constants.UE2DN_HELLO_PORT_STRING, "FFFF", Priority_Default_AppSrvMcast);
            }
        }
    }
    //Initialize seacast default instruction blocks
    private void addDefaultInstructionBlock(DeviceId deviceId) {
        //log.debug("[multicast]addDefaultInstructionBlock {} start",deviceId);

        //addPacketInInstructionBlock
        {
            FlowRule blockFlowRule = buildPacketInInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(blockFlowRule);

        }

        //addUDPTablePacketInInstructionBlock
        {
            FlowRule blockFlowRule = buildUDPTablePacketInInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(blockFlowRule);

        }

        //addDropInstructionBlock
        {
            FlowRule blockFlowRule = buildDropInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(blockFlowRule);

            dropInstuctionCache.add(blockFlowRule);
        }

        //addGotoFIBInstructionBlock
        {
            FlowRule blockFlowRule = buildGotoTableInstructionBlock(deviceId, forwardTableId_for_Ipv6);
            flowRuleService.applyFlowRules(blockFlowRule);

        }

        //addeleteVlanGotoAEBlock
        {
            FlowRule blockFlowRule = buildDeleteVlanGotoAEInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(blockFlowRule);

        }

        //buildDefaultControlInstructionBlock
        {
            FlowRule blockFlowRule = buildDefaultControlInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(blockFlowRule);

        }

        //log.debug("[multicast]addDefaultInstructionBlock {} end",deviceId);
    }

    //add seacast default entry
    private void addOrRemoveSeacastEntry(int command, DeviceId deviceId, int tableId, int priority, String seadptype, String seadptypemask, String dsteid, String dsteidmask) {
        //log.debug("[multicast][addSeacastDefaultEntry]  {} {}", deviceId, tableId);
        int fibtableid = forwardTableId_for_Ipv6;

        // construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        if(bnmatch==true)
            selector.addOFMatchX("ADDED_IDP", FieldId.PACKET_METADATA, (short) (1*8), (short) (1*8), "11", "00");
        selector.addOFMatchX("INNER_Next_Header", FieldId.PACKET, (short) (eidnxthdr_offset), (short) (eidnxthdr_len), "01", "FF");
        selector.addOFMatchX("DST_EID", FieldId.PACKET, (short) (dsteid_offset), (short) eid_len160, dsteid, dsteidmask);
        selector.addOFMatchX("SEADP_TYPE", FieldId.PACKET, (short) (seadptype_offset), (short) seadptype_len, seadptype, seadptypemask);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector, deviceId);

        long blockCookie = 0;

        //build instruction
        blockCookie = buildPacketInInstructionBlock(deviceId).id().value();//buildDefaultControlInstructionBlock(deviceId,tableId).id().value();

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
        trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        if (command == Constants.Command.ADD) {
            //////log.info("{}",flowRule);
            flowRuleService.applyFlowRules(flowRule);
            flowEntrySentCache.add(flowRule);
        } else {
            ////log.info("{},blockid:{}, remove flowrule:{}",deviceId,blockCookie,flowRule);
            flowRuleService.removeFlowRules(flowRule);
            if (flowEntrySentCache.contains(flowRule)) {
                flowEntrySentCache.remove(flowRule);
            }
        }

        //log.info("[multicast][addSeacastDefaultEntry] end {},{},entry size:{}", deviceId, tableId,flowEntrySentCache.size(deviceId));
    }

    //add entry in table 11
    private void addOrRemoveSeacastAppServDefaultEntry(int command, DeviceId deviceId, int tableId, String udpDstPort, String udpDstPortMask, int priority) {
        // construct treatment
        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("UDP_DST_PORT", FieldId.PACKET, (short) (udp_dst_port_offset), (short) (udp_dst_port_len), udpDstPort, udpDstPortMask);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector, deviceId);

        log.info("[multicast][addSeacastAppServDefaultEntry] table {},command:{}",tableId,command);
        long blockCookie = 0;

        blockCookie = buildUDPTablePacketInInstructionBlock(deviceId).id().value();

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
        trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        if (command == Constants.Command.ADD) {
            //////log.info("{}",flowRule);
            flowRuleService.applyFlowRules(flowRule);
            flowEntrySentCache.add(flowRule);
        } else {
            ////log.info("{},blockid:{}, remove flowrule:{}",deviceId,blockCookie,flowRule);
            flowRuleService.removeFlowRules(flowRule);
            if (flowEntrySentCache.contains(flowRule)) {
                flowEntrySentCache.remove(flowRule);
            }
        }
        //log.info("[multicast][addSeacastAppServDefaultEntry] in the deviceId={} table {} end!	,flowEntrySentCache.size(deviceId) is {}",deviceId,tableId,flowEntrySentCache.size(deviceId));
    }

    private void addOrRemoveSeacastDataEntry(int command, DeviceId deviceId, int tableId, FlowRule in_iblockrule, String ipv6Dst, MFT mftinfo, MST rpmst) {
        //log.info("device {} flowTable {} eid:{} ipv6Dst:{} begin!",deviceId, tableId,mftinfo.getEid(),ipv6Dst);
        int fibtableid = forwardTableId_for_Ipv6;

        String mcastEid = mftinfo.getEid();

        // construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        if(bnmatch==true) {
            String addedidpmatch = "00";
            String addedidpmatchmask = "FF";

            if(isdnbn==Constants.Device_DNBN.Device_BN){
                if(rpmst!=null&&rpmst.isfromdn==true){
                    addedidpmatch = "11";
                    log.info("device({})'s eid({}) is from dn,add match==11",deviceId,mcastEid);
                }
            }
            selector.addOFMatchX("ADDED_IDP", FieldId.PACKET_METADATA, (short) (1 * 8), (short) (1 * 8), addedidpmatch, addedidpmatchmask);
        }
        selector.addOFMatchX("INNER_Next_Header", FieldId.PACKET, (short) (eidnxthdr_offset), (short) (eidnxthdr_len), Constants.IDP_header, Constants.IDP_headerMask);
        selector.addOFMatchX("DST_EID", FieldId.PACKET, (short) (dsteid_offset), (short) eid_len160, mcastEid, EIDMASK160);
        selector.addOFMatchX("SEADP_TYPE", FieldId.PACKET, (short) (seadptype_offset), (short) seadptype_len, SEADPTYPE_SEACASTDATA, seadpTypeMask);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector, deviceId);

        long blockCookie = 0;

        //build instruction
        blockCookie = in_iblockrule.id().value();

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie);
        trafficTreatmentBuilder.extension(flowModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority_seacastentry)
                .makePermanent()
                .build();

        if (command == Constants.Command.ADD) {
            //////log.info("{}",flowRule);
            flowRuleService.applyFlowRules(flowRule);
            flowEntrySentCache.add(flowRule);
            mftinfo.getOrSetTime(2, 3, System.currentTimeMillis());//FlowmodTime
            mftinfo.getOrSetStatus(2, 1);
            mftinfo.getOrSetFlowEntry(2, tableId, flowRule);
        } else {
            ////log.info("{},blockid:{}, remove flowrule:{}",deviceId,blockCookie,flowRule);
            flowRuleService.removeFlowRules(flowRule);
            if (flowEntrySentCache.contains(flowRule)) {
                flowEntrySentCache.remove(flowRule);
            }
        }
        //log.info("device {} flowTable {} eid {} blockid {} entryid{} size {}!",deviceId, tableId,mftinfo.getEid(),blockCookie,flowRule.id().value(),flowEntrySentCache.size(deviceId));

    }

    //set rp's mac to data's src mac
    private FlowRule buildSeacastDataInstructionsByMFIB(DeviceId deviceId, int tableId, MFT mftinfo, String ipv6Local, MST rpmst,Set<MFT> mftlist) {
        //log.debug("device:{},tableId:{},eid:{},dstip:{}",deviceId,tableId,HexUtil.bytesToHexString(mftinfo.getEid()),ipv6Local);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        boolean isfromdn = false;
        if(isdnbn == Constants.Device_DNBN.Device_DN&&rpmst!=null){
            isfromdn = true;
            log.info("device({})'s eid({}) is from dn,not judgelocal",deviceId);
        }

        //packetmedata:local
        if(isfromdn==false) {
            int fibtableid = SeacacheTableID_for_Ipv6;
            OFMatch20 ofMatch20_localmetadata = new OFMatch20(FieldId.PACKET_METADATA, 0, (1 * 8));
            //if dstip!=local ip,goto fib
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_localmetadata, 0x00));
            instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));
        }
        //instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(0));

        //int actionnum = 0;

		/*Map<String, Long> iplistmap = mftinfo.getNxtIPList();
		Set<String> ipList = iplistmap.keySet();
		int maxipnum = Math.min(maxinstructionnum, ipList.size());*/
        //set src ip
        {
            //log.debug("isRP==1 srcIP {}。",ipv6Local);
            //log.info("isRP==1 srcIP {}。",ipv6Local);
            //set srcIP
            instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short) (ipv6srcip_offset_inseacasttable), (short) (ipv6_len)), ipv6Local));
            //actionnum += 2;
			/*
			//set srcMac
			try {
				InetAddress localIpInetAddress = InetAddress.getByAddress(HexUtil.hexStringToBytes(ipv6Local));
				IpAddress localIpAddress = IpAddress.valueOf(localIpInetAddress);
				Interface egressInterface=interfaceService.getInterfacesByIp(localIpAddress).stream().findFirst().orElse(null);
				//log.debug("set srcmac {} srcip {}",egressInterface.mac().toStringNoColon(),ipv6Local);
				instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short)(6*8), (short)(6*8)),egressInterface.mac().toStringNoColon()));
				actionnum+=2;
				} catch (UnknownHostException e) {
					//log.debug("can't get srcmac {}",ipv6Local);
					e.printStackTrace();
				}*/
        }
        //for (int ipnum = 0; ipnum < maxipnum; ipnum++) {
		/*int ipnum = 0;
		Iterator<String> it = ipList.iterator();
		while (it.hasNext()) {
			ipnum++;
			String nxtip = it.next();
			log.info("set dstIP = {}",nxtip);
			//set dst ip
			//instructionBlockModTreatment.addInstruction(new OFInstructionSetField(FieldId.PACKET, (short)(38*8), (short)(16*8),ipList.get(ipnum), DSTIPMASK));
			if (mftinfo.ifpeerRN()) {
				String UENA = mftinfo.getFirstUeinfo();
				if (UENA != null) {
					log.info("-----Build Entry with UE_NA:{} as dstIP-----",UENA);
					instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short) (ipv6dstip_offset_inseacasttable), (short) (ipv6_len)), UENA));
				}
			} else {
				instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short) (ipv6dstip_offset_inseacasttable), (short) (ipv6_len)), nxtip));
			}
			//actionnum += 2;
			instructionBlockModTreatment.addInstruction(new OFInstructionDup(forwardTableId_for_Ipv6));
			//actionnum += 1;
		}*/
        Map<String, Long> iplistmap;
        Set<String> ipList = null;
        String UE_NA = null;

        String mcastEid = mftinfo.getEid();
        log.info("MFTList size = {}",mftlist.size());
        Iterator<MFT> mftlistit = mftlist.iterator();
        while(mftlistit.hasNext()){
            MFT mft = mftlistit.next();
            if(mft.getEid().equals(mcastEid)){
                log.info("[this mft is peer?] is:{}",mft.ifpeerRN());
                if(mft.ifpeerRN() == false){
                    log.info("find normal mft.");
                    iplistmap = mftinfo.getNxtIPList();
                    if(iplistmap == null){}
                    else {ipList = iplistmap.keySet();}
                }
                if(mft.ifpeerRN() == true){
                    log.info("find peer mft.");
                    UE_NA = mft.getFirstUeinfo();
                }
            }
        }
        if(ipList!=null) {
            Iterator<String> ipit = ipList.iterator();
            while (ipit.hasNext()) {
                String nxt_ip = ipit.next();
                log.info("Set dst IP :{},(normal)", nxt_ip);
                instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short) (ipv6dstip_offset_inseacasttable), (short) (ipv6_len)), nxt_ip));
                //actionnum += 2;
                instructionBlockModTreatment.addInstruction(new OFInstructionDup(forwardTableId_for_Ipv6));
                //actionnum += 1;
            }
        }
        if(UE_NA != null){
            log.info("Set dst IP :{},(peer)", UE_NA);
            instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET, (short) (ipv6dstip_offset_inseacasttable), (short) (ipv6_len)), UE_NA));
            //actionnum += 2;
            instructionBlockModTreatment.addInstruction(new OFInstructionDup(forwardTableId_for_Ipv6));
            //actionnum += 1;
        }

        //drop
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        ////log.debug("update Multicast Forward Table deviceId {} actionnum {}",deviceId,actionnum);

        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.debug("device:{} eid{} end,blockid:{}, blockFlowRule={}",deviceId,HexUtil.bytesToHexString(mftinfo.getEid()),blockFlowRule.id().value(),blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildUDPTablePacketInInstructionBlock(DeviceId deviceId) {
        //log.debug("[multicast]buildPacketInInstructionBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        int fibtableid = forwardTableId_for_Ipv6;

        //packetmedata:local
        OFMatch20 ofMatch20_localmetadata = new OFMatch20(FieldId.PACKET_METADATA, 0, (1 * 8));
        //outport
        OFMatch20 ofMatch20_packetout = new OFMatch20(FieldId.OUTPORT, (0 * 8), (1 * 8));

        //if this packet is from packetout, goto table forward
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_packetout, 0x1));
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(1,40));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));

        //not local goto fib table
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_localmetadata, 0x11));//local
        //packetin
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());

        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(1,40));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));

        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.debug("[multicast]buildPacketInInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {
        //log.debug("[multicast]buildPacketInInstructionBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.debug("[multicast]buildPacketInInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildDropInstructionBlock(DeviceId deviceId) {
        //log.debug("[multicast]buildDropInstructionBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.debug("[multicast]buildDropInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildGotoAEInstructionBlock(DeviceId deviceId) {
        //log.debug("[multicast]buildGotoAEInstructionBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8))));
        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.debug("[multicast]buildGotoAEInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildGotoTableInstructionBlock(DeviceId deviceId, int gotoTableId) {
        //log.debug("[multicast]buildGotoTableInstructionBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.debug("[multicast]buildGotoTableInstructionBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildDeleteVlanGotoAEInstructionBlock(DeviceId deviceId) {
        //log.debug("[multicast]buildDeleteVlanBlock({}) start",deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionDeleteField((12 * 8), (4 * 8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE, 0, new OFMatch20(FieldId.FLOW_METADATA, (17 * 8), (4 * 8))));
        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        //log.debug("[multicast]buildDeleteVlanBlock({}) end,blockid:{}, blockFlowRule={}",deviceId,blockFlowRule.id().value(),blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildDefaultControlInstructionBlock(DeviceId deviceId) {
        int fibtableid = SeacacheTableID_for_Ipv6;

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //br
        OFMatch20 ofMatch20_seadpnxtheader = new OFMatch20(FieldId.PACKET, (short) (eidnxthdr_offset), (short) eidnxthdr_len);
        OFMatch20 ofMatch20_seadptype = new OFMatch20(FieldId.PACKET, (short) (seadptype_offset), (short) seadptype_len);
        //packetmedata:local
        OFMatch20 ofMatch20_localmetadata = new OFMatch20(FieldId.PACKET_METADATA, 0, (1 * 8));

        OFMatch20 ofMatch20_packetout = new OFMatch20(FieldId.OUTPORT, (0 * 8), (1 * 8));

        //if this packet is from packetout, goto table forward
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_packetout, 0x1));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));
        //If(seadpnxtheader==0x1)
        //judge seadatype(TODO)
        //else
        //goto fib table
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(25, ofMatch20_seadpnxtheader, eidnxthdr_seacast));//register,packetin

        //register
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x21));//register,packetin
            //not local goto fib table
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(23, ofMatch20_localmetadata, 0x11));//local
            //local packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        }
        //deregister
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x22));//register,packetin
            //not local goto fib table
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(20, ofMatch20_localmetadata, 0x11));//local
            //local packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        }
        //If(SEAdp type==0x23||0x24||25||27||28) Packetin
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x23));//join,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x24));//graft,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x27));//peer_join,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x28));//peer_graft,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x29));//peer_prune,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x25));//graft-ack,packetin
            //graft-ack not local goto fib table
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(7, ofMatch20_localmetadata, 0x11));//local
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        }
        //prune,packetin
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x26));//prune,drop
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        }
        //data
        //if local,drop
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x11));//register,packetin
            //not local goto fib table
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_localmetadata, 0x11));//register,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
        }
        //default goto table
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibtableid));


        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return blockFlowRule;
    }

}
