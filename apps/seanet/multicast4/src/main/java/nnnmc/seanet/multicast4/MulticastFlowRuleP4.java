package nnnmc.seanet.multicast4;

import nnnmc.seanet.multicast4.Bitmap;
import nnnmc.seanet.multicast4.MST;
import nnnmc.seanet.multicast4.MFT;
import nnnmc.seanet.multicast4.Util;
import nnnmc.seanet.multicast4.HexUtil;
import nnnmc.seanet.multicast4.MulticastFlowRuleP4;
import nnnmc.seanet.multicast4.DeviceInfo;

import nnnmc.seanet.controller.api.FlowRuleCache;

import org.onosproject.net.DeviceId;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.Iterator;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.core.ApplicationId;

import org.onosproject.net.flow.DefaultFlowRule;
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
import org.onosproject.net.flow.criteria.PiCriterion;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;

import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiActionParamId;
import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.model.PiTableId;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;

import org.onosproject.net.PortNumber;

import org.onosproject.net.group.DefaultGroup;
import org.onosproject.net.group.DefaultGroupDescription;
import org.onosproject.net.group.DefaultGroupKey;
import org.onosproject.net.group.Group;
import org.onosproject.net.group.GroupBucket;
import org.onosproject.net.group.GroupBuckets;
import org.onosproject.net.group.GroupDescription;
import org.onosproject.net.group.GroupKey;
import org.onosproject.net.group.GroupService;
import org.onosproject.core.GroupId;
import org.onosproject.net.group.DefaultGroupBucket;
import org.onosproject.net.PortNumber;
import com.google.common.collect.ImmutableList;

import org.onosproject.pipelines.basic.P4InfoConstants;

import org.onosproject.floodlightpof.protocol.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MulticastFlowRuleP4  extends MulticastFlowRule {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private Set<String> deviceipList = new HashSet<String>();
    private static final int FLOW_RULE_PRIORITY = 100;
    private static final int Priority_Default_UDP = 4300;

    //ingress seacast table
    private static final String ingress_seacast_table =  "SwitchIngress.next.mcast_host";
    private static final String ingress_seacast_table_matchfield_dstip = "ipv6.dst_addr";
    private static final String ingress_seacast_table_matchfield_eidnxtheader = "eid.next_hdrr";
    private static final String ingress_seacast_table_matchfield_seadptype = "seacast.type";
    private static final String ingress_seacast_table_matchfield_seadpplag = "seacast.pflag";
    private static final String ingress_seacast_table_action_packetin =  "SwitchIngress.next.punt_to_cpu";
    private static final String ingress_seacast_table_action_setmcastlocal =  "SwitchIngress.next.set_mcast_local";

    private static final String IPFULLMASK = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF";
    private static final String IPEMPTYMASK = "00000000000000000000000000000000";

    private static final int SEADP_TYPE_DATA = 0x6;
    private static final int SEADP_PLAG_DATA = 0x0;
    private static final int SEADP_TYPE_SEACAST = 0x2;
    private static final int SEADP_PLAG_SEACAST_REGISTER = 0x1;
    private static final int SEADP_PLAG_SEACAST_DEREGISTER = 0x2;
    private static final int SEADP_PLAG_SEACAST_JOIN = 0x3;
    private static final int SEADP_PLAG_SEACAST_GRAFT = 0x4;
    private static final int SEADP_PLAG_SEACAST_GRAFTACK = 0x5;
    private static final int SEADP_PLAG_SEACAST_PRUNE = 0x6;
    private static final int SEADP_PLAG_SEACAST_PEERJOIN = 0x7;
    private static final int SEADP_PLAG_SEACAST_PEERGRAFT = 0x8;
    private static final int SEADP_PLAG_SEACAST_PEERGRAFTACK = 0x9;

    //ingress clone table
    private static final String ingress_multicast_table =  "SwitchIngress.next.ig_mcast";
    private static final String mcastEid_matchfield = "hdr.eid.dst_eid";
    private static final String mcastEid_action =  "SwitchIngress.next.seacast_hit";

    private static final PiActionParamId nxtiplist_param = PiActionParamId.of("mgid");

    //egress multicast table
    private static final String egress_multicast_table =  "SwitchEgress.next.eg_mcast";
    private static final String egress_multicast_table_matchfield_rid = "eg_intr_md.egress_rid";
    private static final String egress_multicast_table_matchfield_outport = "eg_md.egress_port";
    private static final String egress_multicast_table_matchfield_action_setdstip =  "SwitchEgress.next.eg_mcast_hit";

    private static final String RIDEMPTYMASK = "0000";

    private static final PiActionParamId dstip_param = PiActionParamId.of("dst_ipv6");
    private static final PiActionParamId srcip_param = PiActionParamId.of("src_ipv6");

    private GroupService groupservice;
    private short groupIdIndex = 1;

    private Map<String, Short> nxtipgroupmap = new ConcurrentHashMap<String, Short>();
    private Set<GroupKey> groupkeylist = new HashSet<GroupKey>();

    public class NxtIPIndexList {

        public byte[] listmap = new byte[Bitmap.BITMAP_LENGTH];

        public Set<Short> list = new HashSet<Short>();

    }

    public MulticastFlowRuleP4(DeviceId deviceId,FlowRuleService in_flowRuleService,PacketService packetService,GroupService in_groupService,ApplicationId appId){
        super(deviceId,in_flowRuleService,packetService,appId);
        groupservice = in_groupService;

        //get group list of deviceid
        Iterator<Group> it = groupservice.getGroups(deviceId).iterator();
        short groupnum = 0;
        while(it.hasNext()) {
            Group groupit = it.next();
            log.info("groupid:{}",groupit.id());
            groupnum+=1;
        }
        groupIdIndex = groupnum;
        groupIdIndex++;
        log.info("device:{},groupIdIndex:{}",deviceId, groupIdIndex);
    }

    @Override   //它修饰的方法，代表着方法一定是重写的
    public void removeOldFlowRules(DeviceId deviceId) {
        try {
            groupservice.purgeGroupEntries(deviceId);
            for (GroupKey groupkey : groupkeylist) {
                log.info("device: {},{}",deviceId, groupkey);
                groupservice.removeGroup(deviceId, groupkey, appId);
            }

            super.removeOldFlowRules(deviceId);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    @Override
    public void initializeEntries(DeviceId deviceId, boolean isAdded,int dnorbn,Set<String> in_deviceipList) {
        deviceipList = in_deviceipList;
        String deviceip = getDeviceIp();
        log.info("device: {},{}",deviceId, deviceip);

        //udp table
        //addOrRemoveUdpEntry(Constants.Command.ADD, deviceId, Constants.SEAEP_SRCPORT);
        //addOrRemoveUdpEntry(Constants.Command.ADD, deviceId, Constants.SEASWINFO_COLLECTION_PORT);

        if (deviceip != null) {
            if(isAdded==true)
                addOrRemoveDefaultEntries(Constants.Command.ADD,deviceId,deviceip);
            else
                addOrRemoveDefaultEntries(Constants.Command.REMOVE,deviceId,deviceip);
        }

        //test
        //log.info("deviceip: {},{}", deviceip, deviceipmask);
    }
    @Override
    public void removeEntries(DeviceId deviceId, String deviceIp) {
        addOrRemoveDefaultEntries(Constants.Command.REMOVE,deviceId,deviceIp);

    }


    @Override
    public boolean isMulticastTable(DeviceId deviceId,int tableId){
        return false;//TODO
    }

    @Override
    public int getFirstTableId(){
        return 0;
    }

    @Override
    public int getFIBTableId(){
        return 0;
    }

    @Override
    public void addSeacastDataEntry(DeviceInfo deviceinfo, String mcastEid, MFT mftinfo, String deviceipstr,MST rpmst,Set<MFT> mftlist) {
        DeviceId deviceId = deviceinfo.deviceid;
        FlowRule flowRule = addOrRemoveCloneEntry(Constants.Command.ADD,deviceinfo,mftinfo,deviceipstr,rpmst);
        //log.debug("flowRule: {}", flowRule);
    }

    @Override
    public void addNxtIP(DeviceInfo deviceinfo, int index, String nxtip){
        //log.info("{},{}",index,nxtip);
        addOrRemoveSetDstIPEntry(Constants.Command.ADD,deviceinfo.deviceid,deviceinfo.getDeviceIp(),index,nxtip);
    }

    @Override
    public void removeSeacastDataEntry(DeviceId deviceId, MFT mftinfo, String deviceipstr,MST rpmst) {
        removeCloneEntry(Constants.Command.REMOVE,deviceId,mftinfo,deviceipstr,rpmst);
    }

    @Override
    public void packetOut(DeviceId deviceId, int tableId, ByteBuffer packet) {
        //log.info("deviceId:{}",deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        packetService.emit(new DefaultOutboundPacket( deviceId,trafficTreatmentBuilder.setOutputByIngress().build(),packet));
/*
        packetService.emit(new DefaultOutboundPacket( deviceId,
                                                      trafficTreatmentBuilder.setOutput(PortNumber.portNumber(190)).build(),
                                                      packet)
        );
*/
    }
    //FIB entry for test
    private FlowRule addOrRemoveFIBEntry(int command, DeviceId deviceId,String dstIp, int outport,String nexthopMacAddress,String sourceMacAddress) {
        // log.info("++++++++++++++++++buildPkinFlowRule on {} ", deviceId);

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchExact(P4InfoConstants.HDR_IPV6_DST_ADDR , HexUtil.hexStringToBytes(dstIp));

        PiAction.Builder piTableActionBuilder = PiAction.builder();

        piTableActionBuilder.withId(P4InfoConstants.ROUTING_IPV6_FWD)
                .withParameter(new PiActionParam(P4InfoConstants.PORT, outport))
                .withParameter(new PiActionParam(P4InfoConstants.NEW_MAC_DA, HexUtil.hexStringToBytes(nexthopMacAddress)))
                .withParameter(new PiActionParam(P4InfoConstants.NEW_MAC_SA, HexUtil.hexStringToBytes(sourceMacAddress)));

        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceId)
                .forTable(P4InfoConstants.ROUTING_IPV6_HOST)
                .fromApp(appId)
                .withPriority(Priority_Default_UDP)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
                .makePermanent()
                .build();

        //log.info("port:{},{}", port,flowRule);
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
        return flowRule;
    }

    private void addOrRemoveDefaultEntries(int command, DeviceId deviceId,String deviceIp){
        String deviceipmask = IPFULLMASK;
        //register to local:packetin
        addOrRemoveSeacastEntry(command, deviceId, deviceIp, deviceipmask, SEADP_TYPE_SEACAST, SEADP_PLAG_SEACAST_REGISTER, ingress_seacast_table_action_packetin);
        //deregister to local:packetin
        addOrRemoveSeacastEntry(command, deviceId, deviceIp, deviceipmask, SEADP_TYPE_SEACAST, SEADP_PLAG_SEACAST_DEREGISTER, ingress_seacast_table_action_packetin);
        //join :packetin
        addOrRemoveSeacastEntry(command, deviceId, null, null, SEADP_TYPE_SEACAST, SEADP_PLAG_SEACAST_JOIN, ingress_seacast_table_action_packetin);
        //graft to local:packetin
        addOrRemoveSeacastEntry(command, deviceId, null, null, SEADP_TYPE_SEACAST, SEADP_PLAG_SEACAST_GRAFT, ingress_seacast_table_action_packetin);
        //graft ack to local:packetin
        addOrRemoveSeacastEntry(command, deviceId, deviceIp, deviceipmask, SEADP_TYPE_SEACAST, SEADP_PLAG_SEACAST_GRAFTACK, ingress_seacast_table_action_packetin);
        //prune :packetin
        addOrRemoveSeacastEntry(command, deviceId, null, null, SEADP_TYPE_SEACAST, SEADP_PLAG_SEACAST_PRUNE, ingress_seacast_table_action_packetin);
        //localmcastdata :set flag
        addOrRemoveSeacastEntry(command, deviceId, deviceIp, deviceipmask, SEADP_TYPE_DATA, SEADP_PLAG_DATA, ingress_seacast_table_action_setmcastlocal);

        //UDP entries
        addOrRemoveUdpEntry(command, deviceId, Constants.SEAEP_SRCPORT);
        addOrRemoveUdpEntry(command, deviceId, Constants.SEASWINFO_COLLECTION_PORT);

        //for test
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010180000000000004",136,"A42305810181","A42305810180");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010180000000000005",137,"A42305810181","A42305810180");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010180000000000006",138,"A42305810181","A42305810180");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010180000000000007",139,"A42305810181","A42305810180");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010180000000000008",136,"A42305810181","A42305810180");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010180000000000009",137,"A42305810181","A42305810180");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010180000000000010",138,"A42305810181","A42305810180");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010180000000000011",139,"A42305810181","A42305810180");


        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010009000000000184",128,"e4434b653120","A42305810109");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b0001000c000000000008",130,"e4434b653120","A42305810131");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b0001000d000000000184",131,"e4434b653120","A42305810131");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010144000000000184",144,"e4434b653120","A42305810144");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010145000000000185",145,"90e2ba86423c","a42305810145");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010146000000000184",146,"90e2ba86423c","a42305810146");
        addOrRemoveFIBEntry(command, deviceId, "2400dd01101b00010147000000000015",147,"90e2ba86423c","a42305810147");

        /*
        for(short i=1;i<8;i++){
            Set<Short> portlist = new HashSet<Short>(); ;
            portlist.add(i);
            addGroupTest(deviceId,portlist);
        }*/

    }

    private FlowRule addOrRemoveUdpEntry(int command, DeviceId deviceId,int port) {
        // log.info("++++++++++++++++++buildPkinFlowRule on {} ", deviceId);

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchExact(P4InfoConstants.UDP_DST_PORT, port);

        PiAction.Builder piTableActionBuilder = PiAction.builder();

        piTableActionBuilder.withId(P4InfoConstants.UDP_PUNT_TO_CPU)
                .withParameter(new PiActionParam(P4InfoConstants.AC_TABLE_ID, P4InfoConstants.UDP));

        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceId)
                .forTable(P4InfoConstants.INGRESS_UDP_UDP)
                .fromApp(appId)
                .withPriority(Priority_Default_UDP)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
                .makePermanent()
                .build();

        //log.info("port:{},{}", port,flowRule);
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
        return flowRule;
    }

    private FlowRule addOrRemoveSeacastEntry(int command, DeviceId deviceId,String dstIp,String dstIpMask,int seadpType,int seadpPlag,String action){
        //match
        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder();
        if(dstIp!=null&&dstIpMask!=null)
            piCriterionBuilder.matchTernary(PiMatchFieldId.of(ingress_seacast_table_matchfield_dstip), HexUtil.hexStringToBytes(dstIp), HexUtil.hexStringToBytes(dstIpMask));
        piCriterionBuilder.matchExact(PiMatchFieldId.of(ingress_seacast_table_matchfield_eidnxtheader), 0x01);
        piCriterionBuilder.matchExact(PiMatchFieldId.of(ingress_seacast_table_matchfield_seadptype), seadpType);
        piCriterionBuilder.matchExact(PiMatchFieldId.of(ingress_seacast_table_matchfield_seadpplag), seadpPlag);

        //action
        PiAction.Builder piTableActionBuilder = PiAction.builder()
                .withId(PiActionId.of(action));
        if(action.equals(ingress_seacast_table_action_packetin))
            piTableActionBuilder.withParameter(new PiActionParam(P4InfoConstants.AC_TABLE_ID, P4InfoConstants.MCAST_HOST));

        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceId)
                .forTable(PiTableId.of(ingress_seacast_table))
                .fromApp(appId)
                .withPriority(FLOW_RULE_PRIORITY)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
                .makePermanent()
                .build();

        if (command == Constants.Command.ADD) {
            //log.info("{}",flowRule);
            flowRuleService.applyFlowRules(flowRule);
            flowEntrySentCache.add(flowRule);
        } else {
            //log.info("{}, remove flowrule:{}",deviceId,flowRule);
            flowRuleService.removeFlowRules(flowRule);
            if (flowEntrySentCache.contains(flowRule)) {
                flowEntrySentCache.remove(flowRule);
            }
        }
        return flowRule;
    }

    private FlowRule addOrRemoveCloneEntry(int command, DeviceInfo deviceinfo,MFT mftinfo, String deviceipstr,MST rpmst){
        NxtIPIndexList nxtipindexlist =  convertNxtipToIndexList(deviceinfo,mftinfo);
        Short groupId = nxtipgroupmap.get(HexUtil.bytesToHexString(nxtipindexlist.listmap));
        //log.info("{},{}",groupId,nxtipindexlist.listmap);
        //log.info("{}",mftinfo.getEid());
        if(groupId==null) {
            groupId = groupIdIndex;
            addGroup(deviceinfo.deviceid,nxtipindexlist.listmap, nxtipindexlist.list);
        }
        //log.info("{}",groupId);

        //match
        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchExact( PiMatchFieldId.of(mcastEid_matchfield), HexUtil.hexStringToBytes(mftinfo.getEid()));

        //action
        PiAction.Builder piTableActionBuilder = PiAction.builder()
                .withId(PiActionId.of(mcastEid_action))
                .withParameter(new PiActionParam(nxtiplist_param, groupId));

        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceinfo.deviceid)
                .forTable(PiTableId.of(ingress_multicast_table))
                .fromApp(appId)
                .withPriority(FLOW_RULE_PRIORITY)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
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
        return flowRule;
    }

    private FlowRule removeCloneEntry(int command, DeviceId deviceId,MFT mftinfo, String deviceipstr,MST rpmst){
        //log.info("{}",mftinfo.getEid());
        //match
        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchExact( PiMatchFieldId.of(mcastEid_matchfield), HexUtil.hexStringToBytes(mftinfo.getEid()));

        //action
        PiAction.Builder piTableActionBuilder = PiAction.builder()
                .withId(PiActionId.of(mcastEid_action))
                .withParameter(new PiActionParam(nxtiplist_param, 0));//TODO

        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceId)
                .forTable(PiTableId.of(ingress_multicast_table))
                .fromApp(appId)
                .withPriority(FLOW_RULE_PRIORITY)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
                .makePermanent()
                .build();


        ////log.info("{},blockid:{}, remove flowrule:{}",deviceId,blockCookie,flowRule);
        flowRuleService.removeFlowRules(flowRule);
        if (flowEntrySentCache.contains(flowRule)) {
            flowEntrySentCache.remove(flowRule);
        }

        return flowRule;
    }

    private FlowRule addOrRemoveSetDstIPEntry(int command, DeviceId deviceId, String deviceIp,int index, String dstip){
        //match
        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchTernary( PiMatchFieldId.of(egress_multicast_table_matchfield_rid), index,0xffff);
        // .matchTernary( PiMatchFieldId.of(egress_multicast_table_matchfield_outport), index,0x7f);

        //action
        PiAction.Builder piTableActionBuilder = PiAction.builder()
                .withId(PiActionId.of(egress_multicast_table_matchfield_action_setdstip))
                .withParameter(new PiActionParam(srcip_param, HexUtil.hexStringToBytes(deviceIp)))
                .withParameter(new PiActionParam(dstip_param, HexUtil.hexStringToBytes(dstip)));

        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceId)
                .forTable(PiTableId.of(egress_multicast_table))
                .fromApp(appId)
                .withPriority(FLOW_RULE_PRIORITY)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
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
        return flowRule;
    }

    private void addGroup(DeviceId deviceId,byte[] nxtipbitmap,Set<Short> portlist) {
        log.info("deviceId: {}",deviceId);
        List<GroupBucket> bucketlist = new ArrayList<>();

        Iterator<Short> portlistkeyit = portlist.iterator();
        while (portlistkeyit.hasNext()) {
            Short port = portlistkeyit.next();
            log.info("port: {}",port);

            GroupBucket bucket = DefaultGroupBucket.createAllGroupBucket(
                    DefaultTrafficTreatment.builder()
                            .setOutput(port,PortNumber.portNumber(68))
                            .build());
            bucketlist.add(bucket);
        }

        GroupBuckets buckets = new GroupBuckets(bucketlist);
        GroupKey key = new DefaultGroupKey(String.valueOf(GroupId.valueOf(groupIdIndex).id()).getBytes());
        log.info("groupIdIndex: {}",groupIdIndex);
        groupkeylist.add(key);

        GroupDescription groupDesc = new DefaultGroupDescription(
                deviceId, GroupDescription.Type.ALL, buckets, key, GroupId.valueOf(groupIdIndex).id(), appId);

        groupservice.addBucketsToGroup(deviceId, key, buckets, key, appId);
        groupservice.addGroup(groupDesc);

        //add pre mg id
        nxtipgroupmap.put(HexUtil.bytesToHexString(nxtipbitmap),groupIdIndex);
        Short groupId = nxtipgroupmap.get(HexUtil.bytesToHexString(nxtipbitmap));
        groupIdIndex++;
        log.info("deviceId: {},groupId:{},groupDesc:{}", deviceId,groupId,groupDesc);
    }

    private void addGroupTest(DeviceId deviceId,Set<Short> portlist) {
        log.info("deviceId: {}",deviceId);
        List<GroupBucket> bucketlist = new ArrayList<>();

        Iterator<Short> portlistkeyit = portlist.iterator();
        while (portlistkeyit.hasNext()) {
            Short port = portlistkeyit.next();
            log.info("port: {}",port);

            GroupBucket bucket = DefaultGroupBucket.createAllGroupBucket(
                    DefaultTrafficTreatment.builder()
                            .setOutput(port,PortNumber.portNumber(68))
                            .build());
            bucketlist.add(bucket);
        }

        GroupBuckets buckets = new GroupBuckets(bucketlist);
        GroupKey key = new DefaultGroupKey(String.valueOf(GroupId.valueOf(groupIdIndex).id()).getBytes());
        log.info("groupIdIndex: {},{}",groupIdIndex,key);
        groupkeylist.add(key);

        GroupDescription groupDesc = new DefaultGroupDescription(
                deviceId, GroupDescription.Type.ALL, buckets, key, GroupId.valueOf(groupIdIndex).id(), appId);

        groupservice.addBucketsToGroup(deviceId, key, buckets, key, appId);
        groupservice.addGroup(groupDesc);

        //add pre mg id
        //nxtipgroupmap.put(HexUtil.bytesToHexString(nxtipbitmap),groupIdIndex);
        //Short groupId = nxtipgroupmap.get(HexUtil.bytesToHexString(nxtipbitmap));
        groupIdIndex++;
        log.info("deviceId: {},groupDesc:{}", deviceId,groupDesc);
    }

    private void addGroup(DeviceId deviceId) {
        log.info("deviceId: {}",deviceId);
        GroupBucket bucket1 = DefaultGroupBucket.createAllGroupBucket(
                DefaultTrafficTreatment.builder()
                        .setOutput(PortNumber.portNumber(1))
                        .build()
        );

        GroupBucket bucket2 = DefaultGroupBucket.createAllGroupBucket(
                DefaultTrafficTreatment.builder()
                        .setOutput(PortNumber.portNumber(68))
                        .build()
        );

        GroupBuckets buckets = new GroupBuckets(ImmutableList.of(bucket1,bucket2));
        GroupKey key = new DefaultGroupKey(String.valueOf(GroupId.valueOf(groupIdIndex).id()).getBytes());

        GroupDescription groupDesc = new DefaultGroupDescription(
                deviceId, GroupDescription.Type.ALL, buckets, key, GroupId.valueOf(groupIdIndex).id(), appId);

        groupservice.addBucketsToGroup(deviceId, key, buckets, key, appId);
        groupservice.addGroup(groupDesc);
        groupIdIndex++;
        log.info("deviceId: {}", deviceId);
    }

    private byte[] convertNxtipToBitmap(DeviceInfo deviceinfo,MFT mftinfo){
        Map<String, Short> devicenxtipList = deviceinfo.nxtipList;
        Map<String, Long> mftnxtipList = mftinfo.getNxtIPList();

        Set<String> mftnxtiplistkey = mftnxtipList.keySet();
        Iterator<String> mftnxtiplistkeyit = mftnxtiplistkey.iterator();
        Bitmap nxtipindexbitmap = new Bitmap();

        while (mftnxtiplistkeyit.hasNext()) {
            String mftnxtip = mftnxtiplistkeyit.next();
            if(devicenxtipList.containsKey(mftnxtip)){
                short nxtipindex = devicenxtipList.get(mftnxtip);
                nxtipindexbitmap.add(nxtipindex);
            }
        }
        //log.info("{}",nxtipindexbitmap.getBitmap());
        return nxtipindexbitmap.getBitmap();
    }

    private NxtIPIndexList convertNxtipToIndexList(DeviceInfo deviceinfo,MFT mftinfo){
        NxtIPIndexList nxtipindexlist = new NxtIPIndexList();

        Map<String, Short> devicenxtipList = deviceinfo.nxtipList;
        Map<String, Long> mftnxtipList = mftinfo.getNxtIPList();

        Set<String> mftnxtiplistkey = mftnxtipList.keySet();
        Iterator<String> mftnxtiplistkeyit = mftnxtiplistkey.iterator();
        Bitmap nxtipindexbitmap = new Bitmap();

        while (mftnxtiplistkeyit.hasNext()) {
            String mftnxtip = mftnxtiplistkeyit.next();
            if(devicenxtipList.containsKey(mftnxtip)){
                short nxtipindex = devicenxtipList.get(mftnxtip);
                nxtipindexbitmap.add(nxtipindex);
                nxtipindexlist.list.add(nxtipindex);
            }
        }
        //log.info("{},{}",nxtipindexbitmap.getBitmap(),nxtipindexlist.list.size());
        nxtipindexlist.listmap = nxtipindexbitmap.getBitmap();
        return nxtipindexlist;
    }

    private String getDeviceIp(){
        if(deviceipList.size()<=0)
            return null;
        return deviceipList.iterator().next();
    }
}
