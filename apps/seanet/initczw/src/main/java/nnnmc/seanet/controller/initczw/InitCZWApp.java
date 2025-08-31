package nnnmc.seanet.controller.initczw;

import org.onlab.packet.*;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.floodlightpof.protocol.table.OFTableType;

import org.onosproject.mastership.MastershipService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleService;

import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;

import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.InterfaceListener;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.util.GetHexStr;
import nnnmc.seanet.controller.util.GetIpNetmask;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import static nnnmc.seanet.controller.initczw.OsgiPropertyConstants.*;
import static org.onlab.util.Tools.groupedThreads;

@Component(
        immediate = true,
        property = {
                ETH_TABLE_ID + ":Integer=" + ETH_TABLE_ID_DEFAULT,
                IPV6_TABLE_ID + ":Integer=" + IPV6_TABLE_ID_DEFAULT,
                IPV4_TABLE_ID + ":Integer=" + IPV4_TABLE_ID_DEFAULT,
                MULTICAST_TABLE_ID + ":Integer=" + MULTICAST_TABLE_ID_DEFAULT,
                CACHE_TABLE_ID + ":Integer=" + CACHE_TABLE_ID_DEFAULT,
                MOBILITY_TABLE_ID + ":Integer=" + MOBILITY_TABLE_ID_DEFAULT,
                UDP_TABLE_ID + ":Integer=" + UDP_TABLE_ID_DEFAULT,
                IPV6_FIB_TABLE_ID + ":Integer=" + IPV6_FIB_TABLE_ID_DEFAULT,
                IPV4_FIB_TABLE_ID + ":Integer=" + IPV4_FIB_TABLE_ID_DEFAULT,
                TABLE_SIZE + ":Integer=" +TABLE_SIZE_DEFAULT
        }
)


public class InitCZWApp{
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;

    private ExecutorService executor;

    private static final int DEFAULT_PRIORITY = 1000;
    private static final int BASE_PRIORITY = 3500;
    private static final int MOBILITY_PRIORITY = 5000;
    //isis
    private static final int ISIS_OSPF_PRIORITY=5500;

    private static final String ISIS_DSTMAC_14 = "01:80:c2:00:00:14";
    private static final String ISIS_DSTMAC_15 = "01:80:c2:00:00:15";
    private static final String ISIS_DSTMAC_P2P = "09:00:2b:00:00:05";

    private static final String OSPFv3_1 = "ff02:0:0:0:0:0:0:5/128";
    private static final String OSPFv3_2 = "ff02:0:0:0:0:0:0:6/128";

    private static final String OSPFv2_1 = "224.0.0.5/32";
    private static final String OSPFv2_2 = "224.0.0.6/32";
    private static final String IPv4Broadcast = "255.255.255.255/32";

    private static final String Ipv6mcast_mac = "33:33:00:01:00:02";
    private static final String Ipv6mcast_ip = "ff02:0:0:0:0:0:1:2/128";
    private static final String ICMPv6_MCAST_ROUTER = "ff02::2/128";

    private static final int IPV4 = 0x0800;
    private static final int IPV6 = 0x86dd;
    private static final int ARP = 0x0806;
    private static final int VLAN = 0x8100;

    private static final int Table6InsBlockForLocallinkAndGlobalIP = 1;
    private static final int Table6InsBlockForMcast = 2;
    private static final int Table6InsBlockForOspfv3 = 3;
    private static final int Table6InsBlockForDhcpv6Request = 4;

    private static final int Table4InsBlockForLocal = 1;
    private static final int Table4InsBlockForBroadcast = 2;
    private static final int Table4InsBlockForOspfv2 = 3;


    private int ethTableId = ETH_TABLE_ID_DEFAULT;
    private int ipv6TableId = IPV6_TABLE_ID_DEFAULT;
    private int ipv4TableId = IPV4_TABLE_ID_DEFAULT;
    private int multicastTableId = MULTICAST_TABLE_ID_DEFAULT;
    private int cacheTableId = CACHE_TABLE_ID_DEFAULT;
    private int mobilityTableId = MOBILITY_TABLE_ID_DEFAULT;
    private int udpTableId = UDP_TABLE_ID_DEFAULT;
    private int ipv6FibTableId = IPV6_FIB_TABLE_ID_DEFAULT;
    private int ipv4FibTableId = IPV4_FIB_TABLE_ID_DEFAULT;

    private int tableSize = TABLE_SIZE_DEFAULT;

    //组播
    private static final short eidnxthdr_seacast = 0x1;

    private FlowRuleCache tableSentCache=new FlowRuleCache();
    private FlowRuleCache tableInstalledCache=new FlowRuleCache();
    private FlowRuleCache instructionBlockSentCache=new FlowRuleCache();
    private FlowRuleCache instructionBlockInstalledCache=new FlowRuleCache();

    private FlowRuleCache flowEntrySentCache=new FlowRuleCache();

    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();

        ethTableId= Tools.getIntegerProperty(properties,"ethTableId",ETH_TABLE_ID_DEFAULT);
        ipv6TableId= Tools.getIntegerProperty(properties,"ipv6TableId",IPV6_TABLE_ID_DEFAULT);
        ipv4TableId= Tools.getIntegerProperty(properties,"ipv4TableId",IPV4_TABLE_ID_DEFAULT);
        multicastTableId= Tools.getIntegerProperty(properties,"multicastTableId",MULTICAST_TABLE_ID_DEFAULT);
        cacheTableId= Tools.getIntegerProperty(properties,"cacheTableId",CACHE_TABLE_ID_DEFAULT);
        mobilityTableId= Tools.getIntegerProperty(properties,"mobilityTableId",MOBILITY_TABLE_ID_DEFAULT);
        udpTableId= Tools.getIntegerProperty(properties,"udpTableId",UDP_TABLE_ID_DEFAULT);
        ipv6FibTableId= Tools.getIntegerProperty(properties,"ipv6FibTableId",IPV6_FIB_TABLE_ID_DEFAULT);
        ipv4FibTableId= Tools.getIntegerProperty(properties,"ipv4FibTableId",IPV4_FIB_TABLE_ID_DEFAULT);
        tableSize = Tools.getIntegerProperty(properties, "tableSize",TABLE_SIZE_DEFAULT);

    }


    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }

    private void addInstructionBlockForInitApp(DeviceId deviceId) {
        log.debug("addInstructionBlockForInitApp {} start",deviceId);

        //addPacketInInstructionBlock
        {
            FlowRule packetInInstructionBlock = buildPacketInInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(packetInInstructionBlock);
            instructionBlockSentCache.add(packetInInstructionBlock);
        }

        //addGotoTableInstructionBlock
        {
            FlowRule gotoTable11InstructionBlock = buildGotoTableInstructionBlock(deviceId,udpTableId);
            flowRuleService.applyFlowRules(gotoTable11InstructionBlock);
            instructionBlockSentCache.add(gotoTable11InstructionBlock);
        }

        {
            FlowRule gotoTable20InstructionBlock = buildGotoTableInstructionBlock(deviceId,multicastTableId);
            flowRuleService.applyFlowRules(gotoTable20InstructionBlock);
            instructionBlockSentCache.add(gotoTable20InstructionBlock);
        }

        //组播表默认指令块
        {
            FlowRule Table20DefaultInstructionBlock = buildDefaultControlInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(Table20DefaultInstructionBlock);
            instructionBlockSentCache.add(Table20DefaultInstructionBlock);
        }

        //原组播表默认指令块
//        {
//            FlowRule gotoTable30InstructionBlock = buildGotoTableInstructionBlock(deviceId,cacheTableId);
//            flowRuleService.applyFlowRules(gotoTable30InstructionBlock);
//            instructionBlockSentCache.add(gotoTable30InstructionBlock);
//        }

        {
            FlowRule gotoTable40InstructionBlock = buildGotoTableInstructionBlock(deviceId,mobilityTableId);
            flowRuleService.applyFlowRules(gotoTable40InstructionBlock);
            instructionBlockSentCache.add(gotoTable40InstructionBlock);
        }

        {
            FlowRule gotoTable60InstructionBlock = buildGotoTableInstructionBlock(deviceId,ipv6FibTableId);
            flowRuleService.applyFlowRules(gotoTable60InstructionBlock);
            instructionBlockSentCache.add(gotoTable60InstructionBlock);
        }

        {
            FlowRule gotoTable61InstructionBlock = buildGotoTableInstructionBlock(deviceId,ipv4FibTableId);
            flowRuleService.applyFlowRules(gotoTable61InstructionBlock);
            instructionBlockSentCache.add(gotoTable61InstructionBlock);
        }

        //addGotoTableAndOffsetInstructionBlock
        {
            FlowRule gotoTable4_14InstructionBlock = buildGotoTableAndOffsetInstructionBlock(deviceId,14,ipv4TableId);
            flowRuleService.applyFlowRules(gotoTable4_14InstructionBlock);
            instructionBlockSentCache.add(gotoTable4_14InstructionBlock);
        }

        {
            FlowRule gotoTable6_14InstructionBlock = buildGotoTableAndOffsetInstructionBlock(deviceId,14,ipv6TableId);
            flowRuleService.applyFlowRules(gotoTable6_14InstructionBlock);
            instructionBlockSentCache.add(gotoTable6_14InstructionBlock);
        }

        {
            FlowRule gotoTable4_18InstructionBlock = buildGotoTableAndOffsetInstructionBlock(deviceId,18,ipv4TableId);
            flowRuleService.applyFlowRules(gotoTable4_18InstructionBlock);
            instructionBlockSentCache.add(gotoTable4_18InstructionBlock);
        }

        {
            FlowRule gotoTable6_18InstructionBlock = buildGotoTableAndOffsetInstructionBlock(deviceId,18,ipv6TableId);
            flowRuleService.applyFlowRules(gotoTable6_18InstructionBlock);
            instructionBlockSentCache.add(gotoTable6_18InstructionBlock);
        }

        //addTable6InstructionBlocks
        {
            FlowRule addTable6DefaultInstructionBlock = buildTable6DefaultInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(addTable6DefaultInstructionBlock);
            instructionBlockSentCache.add(addTable6DefaultInstructionBlock);
        }

        {
            FlowRule addTable6InstructionBlock1 = buildTable6InstructionBlockForLocallinkAndGlobalIP(deviceId);
            flowRuleService.applyFlowRules(addTable6InstructionBlock1);
            instructionBlockSentCache.add(addTable6InstructionBlock1);
        }

        {
            FlowRule addTable6InstructionBlock2 = buildTable6InstructionBlockForMcast(deviceId);
            flowRuleService.applyFlowRules(addTable6InstructionBlock2);
            instructionBlockSentCache.add(addTable6InstructionBlock2);
        }

        {
            FlowRule addTable6InstructionBlock3 = buildTable6InstructionBlockForOspfv3(deviceId);
            flowRuleService.applyFlowRules(addTable6InstructionBlock3);
            instructionBlockSentCache.add(addTable6InstructionBlock3);
        }

        {
            FlowRule addTable6InstructionBlock4 = buildTable6InstructionBlockForDhcpv6Request(deviceId);
            flowRuleService.applyFlowRules(addTable6InstructionBlock4);
            instructionBlockSentCache.add(addTable6InstructionBlock4);
        }

        //addTable4InstructionBlocks
        {
            FlowRule addTable4InstructionBlock1 = buildTable4InstructionBlockForLocal(deviceId);
            flowRuleService.applyFlowRules(addTable4InstructionBlock1);
            instructionBlockSentCache.add(addTable4InstructionBlock1);
        }

        {
            FlowRule addTable4InstructionBlock2 = buildTable4InstructionBlockForBroadcast(deviceId);
            flowRuleService.applyFlowRules(addTable4InstructionBlock2);
            instructionBlockSentCache.add(addTable4InstructionBlock2);
        }

        {
            FlowRule addTable4InstructionBlock3 = buildTable4InstructionBlockForOspfv2(deviceId);
            flowRuleService.applyFlowRules(addTable4InstructionBlock3);
            instructionBlockSentCache.add(addTable4InstructionBlock3);
        }

        {
            FlowRule addUDPDefaultInstructionBlock = buildGotoTableAndMoveOffsetInstructionBlock(deviceId,40,IPV6_FIB_TABLE_ID_DEFAULT);
            flowRuleService.applyFlowRules(addUDPDefaultInstructionBlock);
            instructionBlockSentCache.add(addUDPDefaultInstructionBlock);
        }

        log.debug("addInstructionBlockForInitApp {} end.",deviceId);
    }

    private void createTable(DeviceId deviceId){
        log.debug("{} createTable begin",deviceId);

        //create eth table
        {
            FlowRule table0 = buildEthTable(deviceId,ethTableId);
            flowRuleService.applyFlowRules(table0);
            tableSentCache.add(table0);
        }

        //create ip table
        {
            FlowRule table6 = buildIpv6Table(deviceId,ipv6TableId);
            flowRuleService.applyFlowRules(table6);
            tableSentCache.add(table6);
        }

        {
            FlowRule table4 = buildIpv4Table(deviceId,ipv4TableId);
            flowRuleService.applyFlowRules(table4);
            tableSentCache.add(table4);
        }

        //create seadp table
        {
            FlowRule table20 = buildMulticastTable(deviceId,multicastTableId);
            flowRuleService.applyFlowRules(table20);
            tableSentCache.add(table20);
        }

        {
            FlowRule table30 = buildCacheTable(deviceId,cacheTableId);
            flowRuleService.applyFlowRules(table30);
            tableSentCache.add(table30);
        }

        {
            FlowRule table40 = buildMobilityTable(deviceId,mobilityTableId);
            flowRuleService.applyFlowRules(table40);
            tableSentCache.add(table40);
        }

        //create UDP table
        {
            FlowRule table11 = buildUDPTable(deviceId,udpTableId);
            flowRuleService.applyFlowRules(table11);
            tableSentCache.add(table11);
        }

        //create fib table
        {
            FlowRule table60 = buildIpv6FibTable(deviceId,ipv6FibTableId);//ipv6
            flowRuleService.applyFlowRules(table60);
            tableSentCache.add(table60);
        }

        {
            FlowRule table61 = buildIpv4FibTable(deviceId,ipv4FibTableId);//vlan+ipv6
            flowRuleService.applyFlowRules(table61);
            tableSentCache.add(table61);
        }

        log.debug("{} createTable end",deviceId);
    }

    private FlowRule buildEthTable(DeviceId deviceId,int tableId){
        log.debug("buildEthTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 0*8, 6*8);
        selector.addOFMatch20(FieldId.PACKET, 12*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 14*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET, 16*8, 2*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,tableSize,0,"EthTable"),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildIpv6Table(DeviceId deviceId,int tableId){
        log.debug("buildIpv6Table {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 24*8, 16*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,tableSize,0,"Ipv6Table",buildTable6DefaultInstructionBlock(deviceId).id().value()),deviceId);//添加默认指令块

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildIpv4Table(DeviceId deviceId,int tableId){
		log.debug("buildIpv4Table {} begin",deviceId);

		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.PACKET, 16*8, 4*8);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,tableSize,0,"Ipv4Table",buildGotoTableInstructionBlock(deviceId,IPV4_FIB_TABLE_ID_DEFAULT).id().value()),deviceId);
		
		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.forTable(tableId)
				.withSelector(trafficSelectorBuilder.build())
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		return flowRule;
	}

    private FlowRule buildIpv6FibTable(DeviceId deviceId,int tableId){
        log.debug("buildIpv6FibTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 24*8, 16*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LPM_TABLE,tableSize,21,"Ipv6FibTable"+tableId),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildIpv4FibTable(DeviceId deviceId,int tableId){
        log.debug("buildIpv4FibTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 16*8, 4*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_LPM_TABLE,tableSize,21,"Ipv4FibTable"+tableId),deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildMulticastTable(DeviceId deviceId,int tableId){
    	log.debug("buildMulticastTable {} begin",deviceId);
		
		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.PACKET, 40*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, 64*8, 20*8);
		selector.addOFMatch20(FieldId.PACKET, 84*8, 1*8);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
   	    TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_TM_TABLE,tableSize,1024,"MulticastTable",buildDefaultControlInstructionBlock(deviceId).id().value()),deviceId);
       
		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.build();
	    
		return flowRule;   
	}

    private FlowRule buildCacheTable(DeviceId deviceId,int tableId){
        log.debug("buildCacheTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.INPORT, 0*8, 2*8);
        selector.addOFMatch20(FieldId.PACKET_METADATA, 0*8, 1*8);
        selector.addOFMatch20(FieldId.PACKET, 40*8, 1*8);
        selector.addOFMatch20(FieldId.PACKET, 63*8, 1*8);
        selector.addOFMatch20(FieldId.PACKET, 84*8, 1*8);
        selector.addOFMatch20(FieldId.PACKET, 86*8, 2*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,tableSize,"CacheTable",buildGotoTableInstructionBlock(deviceId,MOBILITY_TABLE_ID_DEFAULT).id().value()),deviceId);//添加默认指令块


        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildMobilityTable(DeviceId deviceId,int tableId){		
    	log.debug("buildMobilityTable {} begin",deviceId);
		
		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.PACKET, 40*8, 1*8);
		selector.addOFMatch20(FieldId.PACKET, 44*8, 20*8);
		selector.addOFMatch20(FieldId.PACKET, 64*8, 20*8);

   	    TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
   	    TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_TM_TABLE,tableSize,"MobilityTable",buildGotoTableInstructionBlock(deviceId,IPV6_FIB_TABLE_ID_DEFAULT).id().value()),deviceId);
       
		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.forTable(tableId)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.build();
		
		return flowRule;
	}

    private FlowRule buildUDPTable(DeviceId deviceId,int tableId){
        log.debug("buildUDPTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 2*8, 2*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
        //TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,tableSize,0,"UDPTable"+tableId),deviceId);
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_EM_TABLE,tableSize,1024,"UDPTable"+tableId,buildGotoTableAndMoveOffsetInstructionBlock(deviceId,40,IPV6_FIB_TABLE_ID_DEFAULT).id().value()),deviceId);//forczw:

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildGotoTableAndOffsetInstructionBlock(DeviceId deviceId,int offset,int gotoTableId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildGotoTableAndMoveOffsetInstructionBlock(DeviceId deviceId,int offset,int gotoTableId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(1,offset));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildGotoTableInstructionBlock(DeviceId deviceId,int gotoTableId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildTable6DefaultInstructionBlock(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),0x99));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(multicastTableId));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),17));//forczw:udp
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,40));//forczw:mpo指令后移至udp层头部,40个字节
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(11));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(ipv6FibTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;
    }

    private FlowRule buildTable6InstructionBlockForLocallinkAndGlobalIP(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //OFMatch20 ofMatch20_packet = new OFMatch20(FieldId.PACKET, 48, 8);
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),89));//ospfv3
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),58));//icmpv6
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(4,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),17));//udp
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,0,(1*8)),"11"));//packetMetadata中local字段置本机包
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,40));//mpo指令后移至udp层头部,40个字节
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(11));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),6));//tcp
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTAE,0,0,0,0xffff));//to ae
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),0x99));//seadp
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,0,(1*8)),"11"));//packetMetadata中local字段置本机包
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(multicastTableId));//go to multicast table
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildTable6InstructionBlockForMcast(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),58));//icmpv6
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),17));//udp
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,40));//mpo指令后移至udp层头部,40个字节
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(11));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildTable6InstructionBlockForOspfv3(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),89));//ospfv3
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildTable6InstructionBlockForDhcpv6Request(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET, (6*8), (1*8)),17));//udp
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,40));//mpo指令后移至udp层头部,40个字节
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(11));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildTable4InstructionBlockForLocal(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();


        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (9*8), (1*8)),0x59));//ospfv2
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (9*8), (1*8)),0x01));//icmpv4
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET, (9*8), (1*8)),0x11));//udp
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,20));//mpo指令后移至udp层头部,40个字节
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(11));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }
	
	private FlowRule buildTable4InstructionBlockForBroadcast(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();


        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,new OFMatch20(FieldId.PACKET, (9*8), (1*8)),0x11));//udp
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,20));//mpo指令后移至udp层头部,40个字节
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(11));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }
	
	private FlowRule buildTable4InstructionBlockForOspfv2(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2,new OFMatch20(FieldId.PACKET, (9*8), (1*8)),0x59));//ospfv2
        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }    

    private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }
    //组播表默认指令块
    private FlowRule buildDefaultControlInstructionBlock(DeviceId deviceId) {
        //int fibtableid=ipv6FibTableId;

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        //br
        OFMatch20 ofMatch20_seadpnxtheader = new OFMatch20(FieldId.PACKET, (40*8), (1*8));
        OFMatch20 ofMatch20_seadptype = new OFMatch20(FieldId.PACKET, (84*8), (1*8));
        //packetmedata:local
        OFMatch20 ofMatch20_localmetadata = new OFMatch20(FieldId.PACKET_METADATA,0,(1*8));
        OFMatch20 ofMatch20_packetout = new OFMatch20(FieldId.OUTPORT, (0*8), (1*8));
        //if this packet is from packetout, goto table forward
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_packetout, 0x1));
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(cacheTableId));

        //If(seadpnxtheader==0x1)
        //judge seadatype(TODO)
        //else
        //goto fib table
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(23, ofMatch20_seadpnxtheader, eidnxthdr_seacast));//register,packetin

        //register
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x21));//register,packetin
            //not local goto fib table
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(21, ofMatch20_localmetadata, 0x11));//register,packetin
            //local packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        }
        //deregister
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_seadptype, 0x22));//register,packetin
            //not local goto fib table
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(18, ofMatch20_localmetadata, 0x11));//register,packetin
            //local packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        }
        //If(SEAdp type==0x23||0x24||25||27||28) Packetin
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x23));//join,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x24));//graft,packetin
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
        //If(SEAdp type==0x27||0x28||29) Packetin
        {
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x27));//peer_join,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x28));//peer_graft,packetin
            instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, ofMatch20_seadptype, 0x29));//peer_prune,packetin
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
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(cacheTableId));


        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return blockFlowRule;
    }


    private void addEthTableEntry(DeviceId deviceId,int priority,int inport,boolean flag_inport,MacAddress ethDst,int ethType,int vlanId,int field,int offset,int gotoTableId,boolean flag) {
        log.debug("{} addEthTableEntry {} {} {} {} {} {} {} {} {} {} begin",deviceId,priority,inport,flag_inport,ethDst,ethType,vlanId,field,offset,gotoTableId,flag);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        if(flag_inport){
        	selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),GetHexStr.shortToHex(inport),"FFFF");
        }else{
        	selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),"0000","0000");
        }

        if(MacAddress.ZERO.equals(ethDst)){
            selector.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(6*8), "000000000000", "000000000000");
        }else{
            selector.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(6*8), ethDst.toStringNoColon(), "FFFFFFFFFFFF");
        }

        if(ethType == 0){
            selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),"0000","0000");
        }else{
            selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),GetHexStr.shortToHex(ethType),"FFFF");
        }

        if(vlanId == 0){
            selector.addOFMatchX("VLAN_ID",FieldId.PACKET,(14*8),(2*8),"0000","0000");
        }else{
            selector.addOFMatchX("VLAN_ID",FieldId.PACKET,(14*8),(2*8),GetHexStr.shortToHex(vlanId),"FFFF");
        }

        if(field == 0){
            selector.addOFMatchX("FIELD",FieldId.PACKET,(16*8),(2*8),"0000","0000");
        }else{
            selector.addOFMatchX("FIELD",FieldId.PACKET,(16*8),(2*8),GetHexStr.shortToHex(field),"FFFF");
        }

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;
        if(flag){
            flowModTreatment = new FlowModTreatment(buildGotoTableAndOffsetInstructionBlock(deviceId,offset,gotoTableId).id().value());
        }else{
            flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
        }
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(ethTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);

        log.debug("------------{} addEthTableEntry end,flowRule is {}",deviceId,flowRule);
    }

    private void addEthTableEntries(DeviceId deviceId){

        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        for (Interface intf : intfs) {
            int inport = (int)intf.connectPoint().port().toLong();//获取inport
            log.debug("{} addEthTableEntries inport = {}",deviceId,inport);

            MacAddress bcastMac = MacAddress.BROADCAST;//广播地址
            MacAddress localMac = intf.mac();//本机mac地址

            if(intf.vlan().equals(VlanId.NONE)){
                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac, IPV4,0,0,14,ipv4TableId,true);//本机，ipv4
                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,IPV6,0,0,14,ipv6TableId,true);//本机，ipv6
                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,bcastMac,IPV4,0,0,14,ipv4TableId,true);//dhcp
            }else{
                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,VLAN,intf.vlan().id(),IPV4,18,ipv4TableId,true);//本机，ipv4，带vlan
                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//本机，ipv6，带vlan
                addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,bcastMac,VLAN,intf.vlan().id(),IPV4,18,ipv4TableId,true);//vlan+dhcp
            }
            //本地链路/全局地址的组播mac
            for(InterfaceIpAddress addr:intf.ipAddressesList()){
                IpAddress ipAddress = addr.ipAddress();
                if(ipAddress.isIp6()){
                    byte[] v6=ipAddress.getIp6Address().toOctets();
                    byte[] address=getMcastMAC(v6);

                    MacAddress mcastAddr = MacAddress.valueOf(address);//全局地址的组播mac

                    //ipv6本地链路地址的mac地址
                    byte[] localLinkV6 = IPv6.getLinkLocalAddress(intf.mac().toBytes());
                    byte[] localLinkAddress = getMcastMAC(localLinkV6);

                    MacAddress mcastLocalLinkAddr = MacAddress.valueOf(localLinkAddress);//本地链路地址的组播mac

                    if(intf.vlan().equals(VlanId.NONE)){
                        addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,mcastAddr,IPV6,0,0,14,ipv6TableId,true);//全局地址组播
                        addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,mcastLocalLinkAddr,IPV6,0,0,14,ipv6TableId,true);//本地链路地址组播
                    }else{
                        addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,mcastAddr,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//全局地址组播，带vlan
                        addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,mcastLocalLinkAddr,VLAN,intf.vlan().id(),IPV6,18,ipv6TableId,true);//本地链路地址组播，带vlan
                    }
                }
            }
        }

        //ae
        addEthTableEntry(deviceId,BASE_PRIORITY,0xffff,true,MacAddress.ZERO, IPV6,0,0,14,ipv6TableId,true);

        //isis
        addEthTableEntry(deviceId,BASE_PRIORITY,0,false,MacAddress.valueOf(ISIS_DSTMAC_14),0,0,0,0,0,false);//packet in
        addEthTableEntry(deviceId,BASE_PRIORITY,0,false,MacAddress.valueOf(ISIS_DSTMAC_15),0,0,0,0,0,false);
        addEthTableEntry(deviceId,BASE_PRIORITY,0,false,MacAddress.valueOf(ISIS_DSTMAC_P2P),0,0,0,0,0,false);

        //arp
        addEthTableEntry(deviceId,BASE_PRIORITY,0,false,MacAddress.ZERO,ARP,0,0,0,0,false);//packet in
        addEthTableEntry(deviceId,BASE_PRIORITY,0,false,MacAddress.ZERO,VLAN,0,ARP,0,0,false);//带vlan，packet in

        //dhcpv6 request
        addEthTableEntry(deviceId,BASE_PRIORITY,0,false,MacAddress.valueOf(Ipv6mcast_mac),IPV6,0,0,14,ipv6TableId,true);
        addEthTableEntry(deviceId,BASE_PRIORITY,0,false,MacAddress.valueOf(Ipv6mcast_mac),VLAN,0,IPV6,18,ipv6TableId,true);


    }

    private void removeEthTableEntry(DeviceId deviceId,int priority,int inport,boolean flag_inport,MacAddress ethDst,int ethType,int vlanId,int field,int offset,int gotoTableId,boolean flag) {
        log.debug("{} removeEthTableEntry {} {} {} {} {} {} {} {} {} {} begin",deviceId,priority,inport,flag_inport,ethDst,ethType,vlanId,field,offset,gotoTableId,flag);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        if(flag_inport){
        	selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),GetHexStr.shortToHex(inport),"FFFF");
        }else{
        	selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),"0000","0000");
        }

        if(MacAddress.ZERO.equals(ethDst)){
            selector.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(6*8), "000000000000", "000000000000");
        }else{
            selector.addOFMatchX("ETH_DST",FieldId.PACKET,(0*8),(6*8), ethDst.toStringNoColon(), "FFFFFFFFFFFF");
        }

        if(ethType==0){
            selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),"0000","0000");
        }else{
            selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),GetHexStr.shortToHex(ethType),"FFFF");
        }

        if(vlanId == 0){
            selector.addOFMatchX("VLAN_ID",FieldId.PACKET,(14*8),(2*8),"0000","0000");
        }else{
            selector.addOFMatchX("VLAN_ID",FieldId.PACKET,(14*8),(2*8),GetHexStr.shortToHex(vlanId),"FFFF");
        }
        if(field==0){
            selector.addOFMatchX("FIELD",FieldId.PACKET,(16*8),(2*8),"0000","0000");
        }else{
            selector.addOFMatchX("FIELD",FieldId.PACKET,(16*8),(2*8),GetHexStr.shortToHex(field),"FFFF");
        }

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;
        if(flag){
            flowModTreatment = new FlowModTreatment(buildGotoTableAndOffsetInstructionBlock(deviceId,offset,gotoTableId).id().value());
        }else{
            flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
        }
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(ethTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.removeFlowRules(flowRule);
        if(flowEntrySentCache.contains(flowRule)) {
            flowEntrySentCache.remove(flowRule);
        }

        log.debug("------------{} removeEthTableEntry end,flowRule is {}",deviceId,flowRule);
    }

    private void addIpv6TableEntry(DeviceId deviceId,int priority,Ip6Prefix ip6Prefix,int flag){
        log.debug("{} addIpv6TableEntry {} {} {} begin",deviceId,priority,ip6Prefix,flag);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), GetHexStr.bytesToHex(ip6Prefix.address().toOctets()), GetIpNetmask.getIpv6Netmask(ip6Prefix.prefixLength()));

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = null;
        if(flag == 1){
            flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForLocallinkAndGlobalIP(deviceId).id().value());
        }else if(flag == 2){
            flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForMcast(deviceId).id().value());
        }else if(flag == 3){
            flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForOspfv3(deviceId).id().value());
        }else if(flag == 4){
            flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForDhcpv6Request(deviceId).id().value());
        }
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(ipv6TableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);

        log.debug("{} addIpv6TableEntry end,flowRule is {}",deviceId,flowRule);
    }
    
    private void removeIpv6TableEntry(DeviceId deviceId,int priority,Ip6Prefix ip6Prefix,int flag){
        log.debug("{} removeIpv6TableEntry {} {} {} begin",deviceId,priority,ip6Prefix,flag);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IPV6_DST",FieldId.PACKET, (24*8), (16*8), GetHexStr.bytesToHex(ip6Prefix.address().toOctets()), GetIpNetmask.getIpv6Netmask(ip6Prefix.prefixLength()));

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = null;
        if(flag == 1){
            flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForLocallinkAndGlobalIP(deviceId).id().value());
        }else if(flag == 2){
            flowModTreatment = new FlowModTreatment(buildTable6InstructionBlockForMcast(deviceId).id().value());
        }
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(ipv6TableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.removeFlowRules(flowRule);
        if(flowEntrySentCache.contains(flowRule)) {
         	flowEntrySentCache.remove(flowRule);
         }

        log.debug("{} removeIpv6TableEntry end,flowRule is {}",deviceId,flowRule);
    }
    
    private void addIpv4TableEntry(DeviceId deviceId,int priority,Ip4Prefix ip4Prefix,int flag){
        log.debug("{} addIpv4TableEntry {} {} {} begin",deviceId,priority,ip4Prefix,flag);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), GetHexStr.bytesToHex(ip4Prefix.address().toOctets()), GetIpNetmask.getIpv4Netmask(ip4Prefix.prefixLength()));

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = null;
        if(flag == 1){
            flowModTreatment = new FlowModTreatment(buildTable4InstructionBlockForLocal(deviceId).id().value());
        }else if(flag == 2){
            flowModTreatment = new FlowModTreatment(buildTable4InstructionBlockForBroadcast(deviceId).id().value());
        }else if(flag == 3){
            flowModTreatment = new FlowModTreatment(buildTable4InstructionBlockForOspfv2(deviceId).id().value());
        }
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(ipv4TableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);

        log.debug("{} addIpv4TableEntry end,flowRule is {}",deviceId,flowRule);
    }
 
 private void removeIpv4TableEntry(DeviceId deviceId,int priority,Ip4Prefix ip4Prefix,int flag){
     log.debug("{} removeIpv4TableEntry {} {} {} begin",deviceId,priority,ip4Prefix,flag);

     //construct selector
     OFMatchXSelector selector = new OFMatchXSelector();
     selector.addOFMatchX("IPV4_DST",FieldId.PACKET, (16*8), (4*8), GetHexStr.bytesToHex(ip4Prefix.address().toOctets()), GetIpNetmask.getIpv4Netmask(ip4Prefix.prefixLength()));

     TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

     //construct treatment
     FlowModTreatment flowModTreatment = new FlowModTreatment(buildTable4InstructionBlockForLocal(deviceId).id().value());
     TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

     FlowRule flowRule = new PofFlowRuleBuilder()
             .fromApp(appId)
             .forDevice(deviceId)
             .forTable(ipv4TableId)
             .withTreatment(trafficTreatmentBuilder.build())
             .withSelector(trafficSelectorBuilder.build())
             .withPriority(priority)
             .makePermanent()
             .build();

     flowRuleService.removeFlowRules(flowRule);
     if(flowEntrySentCache.contains(flowRule)) {
     	flowEntrySentCache.remove(flowRule);
     }

     log.debug("{} removeIpv4TableEntry end,flowRule is {}",deviceId,flowRule);
 }

    static byte[] getMcastMAC(byte[] addressArray){
        byte[] address=new byte[6];
        address[0]=0x33;
        address[1]=0x33;
        address[2]=(byte)0xFF;
        address[3]=addressArray[addressArray.length-3];
        address[4]=addressArray[addressArray.length-2];
        address[5]=addressArray[addressArray.length-1];

        return address;
    }

    static byte[] getMcastIP(byte[] addressArray){
        byte[] address = new byte[16];
        address[0]=(byte)0xFF;
        address[1]=0x02;
        address[2]=0x00;
        address[3]=0x00;
        address[4]=0x00;
        address[5]=0x00;
        address[6]=0x00;
        address[7]=0x00;
        address[8]=0x00;
        address[9]=0x00;
        address[10]=0x00;
        address[11]=0x01;
        address[12]=(byte)0xFF;
        address[13]=addressArray[addressArray.length-3];
        address[14]=addressArray[addressArray.length-2];
        address[15]=addressArray[addressArray.length-1];

        return address;
    }

    private void addIpv6TableEntries(DeviceId deviceId){
        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        for (Interface intf : intfs) {
            log.debug("{} addIpv6TableEntries intf = {}",deviceId,intf);
            byte[] linkLocalAddressArray = IPv6.getLinkLocalAddress(intf.mac().toBytes());
            IpAddress linkLocalAddress = IpAddress.valueOf(IpAddress.Version.INET6, linkLocalAddressArray);
            addIpv6TableEntry(deviceId,BASE_PRIORITY,linkLocalAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//本地链路地址

            //本机链路生成的组播ip
            byte[] localLinkIP = getMcastIP(linkLocalAddressArray);
            IpAddress localLinkMcastIP = IpAddress.valueOf(IpAddress.Version.INET6, localLinkIP);
            addIpv6TableEntry(deviceId,BASE_PRIORITY,localLinkMcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);

            List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
            for (int i = 0; i < intfIpAddresses.size(); i++) {
                IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
                if(ipAddress.isIp6()){
                    addIpv6TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//全局地址

                    //全局地址生成的组播地址
                    byte[] addressArray = ipAddress.toOctets();
                    byte[] IP = getMcastIP(addressArray);
                    IpAddress mcastIP = IpAddress.valueOf(IpAddress.Version.INET6, IP);
                    addIpv6TableEntry(deviceId,BASE_PRIORITY,mcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
                }
            }
        }

        //dhcpv6 request
        addIpv6TableEntry(deviceId,BASE_PRIORITY,Ip6Prefix.valueOf(Ipv6mcast_ip),Table6InsBlockForDhcpv6Request);
        //特殊地址
        addIpv6TableEntry(deviceId,BASE_PRIORITY,Ip6Prefix.valueOf(OSPFv3_1),Table6InsBlockForOspfv3);
        addIpv6TableEntry(deviceId,BASE_PRIORITY,Ip6Prefix.valueOf(OSPFv3_2),Table6InsBlockForOspfv3);
        
        //dsp ip为ff02::2/128的icmpv6包，该ip代表网内所有router
        addIpv6TableEntry(deviceId,BASE_PRIORITY,Ip6Prefix.valueOf(ICMPv6_MCAST_ROUTER),Table6InsBlockForMcast);
    }
    
    private void addIpv4TableEntries(DeviceId deviceId){

    	Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
    	for (Interface intf : intfs) {
            log.debug("{} addIpv4TableEntries intf = {}",deviceId,intf);

    		List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
    		for (int i = 0; i < intfIpAddresses.size(); i++) {
    			IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();  //本机地址
    			if (ipAddress.isIp4()) {
    				addIpv4TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp4Prefix(),Table4InsBlockForLocal);
    			}
    		}
    	}
    	//广播
        addIpv4TableEntry(deviceId,BASE_PRIORITY,Ip4Prefix.valueOf(IPv4Broadcast),Table4InsBlockForBroadcast);
    	//特殊地址
    	addIpv4TableEntry(deviceId,BASE_PRIORITY,Ip4Prefix.valueOf(OSPFv2_1),Table4InsBlockForOspfv2);
    	addIpv4TableEntry(deviceId,BASE_PRIORITY,Ip4Prefix.valueOf(OSPFv2_2),Table4InsBlockForOspfv2);
    }

    private void addUDPTableEntry(DeviceId deviceId,int priority,int dstPort){
        log.debug("{} addUDPTableEntry {} {} begin",deviceId,priority,dstPort);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("DST_PORT",FieldId.PACKET, (2*8), (2*8), GetHexStr.shortToHex(dstPort), "FFFF");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(udpTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);

        log.debug("{} addUDPTableEntry end",deviceId);
    }

    private void addUDPTableEntries(DeviceId deviceId){

        addUDPTableEntry(deviceId,BASE_PRIORITY,547);
        addUDPTableEntry(deviceId,BASE_PRIORITY,67);
        addUDPTableEntry(deviceId,BASE_PRIORITY,0xad9d);//组播
        addUDPTableEntry(deviceId,BASE_PRIORITY,0xad9e);
        addUDPTableEntry(deviceId,BASE_PRIORITY,0x2328);//移动
        addUDPTableEntry(deviceId,BASE_PRIORITY,0x77FF);
        addUDPTableEntry(deviceId,BASE_PRIORITY,0x07e4);
        addUDPTableEntry(deviceId,BASE_PRIORITY,0x22b8);//缓存
        addUDPTableEntry(deviceId,BASE_PRIORITY,0x07e5);//存储

    }

//    private void addCacheTableEntry(DeviceId deviceId,int priority,int inport,int local,int eidNextHeader,int srcEidLastByte,int seadpType,int option,int gotoTableId){
//        log.debug("addCacheTableEntry {} {} begin",deviceId,priority);
//
//        //construct selector
//        OFMatchXSelector selector = new OFMatchXSelector();
//        if(inport==0xffff){
//            selector.addOFMatchX("INPORT",FieldId.INPORT,(0*8),(2*8),"FFFF","FFFF");
//        }else{
//            selector.addOFMatchX("INPORT",FieldId.INPORT, (2*8), (2*8),"0000", "0000");
//        }
//        if(local==1){
//            selector.addOFMatchX("LOCAL",FieldId.PACKET_METADATA,(0*8),(1*8),"01","FF");
//        }else{
//            selector.addOFMatchX("LOCAL",FieldId.PACKET_METADATA,(0*8),(1*8),"00","00");
//        }
//        if(eidNextHeader==0){
//            selector.addOFMatchX("EID_NEXT_HEADER",FieldId.PACKET,(40*8),(1*8),"00","00");
//        }else{
//            selector.addOFMatchX("EID_NEXT_HEADER",FieldId.PACKET,(40*8),(1*8),GetHexStr.byteToHex(eidNextHeader),"FF");
//        }
//        if(srcEidLastByte==0){
//            selector.addOFMatchX("EID_NEXT_HEADER",FieldId.PACKET,(63*8),(1*8),"00","00");
//        }else{
//            selector.addOFMatchX("EID_NEXT_HEADER",FieldId.PACKET,(63*8),(1*8),GetHexStr.byteToHex(srcEidLastByte),"FF");
//        }
//        if(seadpType==0){
//            selector.addOFMatchX("SEADP_TYPE",FieldId.PACKET,(84*8),(1*8),"00","00");
//        }else{
//            selector.addOFMatchX("SEADP_TYPE",FieldId.PACKET,(84*8),(1*8),GetHexStr.byteToHex(eidNextHeader),"FF");
//        }
//        if(option==0){
//            selector.addOFMatchX("OPTION",FieldId.PACKET,(86*8),(2*8),"0000","0000");
//        }else{
//            selector.addOFMatchX("OPTION",FieldId.PACKET,(86*8),(2*8),GetHexStr.shortToHex(option),"FFFF");
//        }
//
//        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);
//
//        //construct treatment
//        FlowModTreatment flowModTreatment = new FlowModTreatment(buildGotoTableInstructionBlock(deviceId,gotoTableId).id().value());
//        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);
//
//        FlowRule flowRule = new PofFlowRuleBuilder()
//                .fromApp(appId)
//                .forDevice(deviceId)
//                .forTable(ipv6TableId)
//                .withTreatment(trafficTreatmentBuilder.build())
//                .withSelector(trafficSelectorBuilder.build())
//                .withPriority(priority)
//                .makePermanent()
//                .build();
//
//        flowRuleService.applyFlowRules(flowRule);
//        flowEntrySentCache.add(flowRule);
//
//        log.debug("{} addCacheTableEntry end",deviceId);
//    }

//    private void addCacheTableEntries(DeviceId deviceId){
//        addCacheTableEntry(deviceId,1000,0,0,0,0,0,0,40);//默认流表项
//        //SetCacheStatus
//        addCacheTableEntry(deviceId,2000,0xffff,0,0,0,0,0,60);//go to fib
//        addCacheTableEntry(deviceId,1750,0,1,0,0,0,0,0);//output ae
//
//
//    }







    protected ApplicationId appId;
    private InternalDeviceListener deviceListener = new InternalDeviceListener();
    private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();
    private InternalFlowRuleListener flowRuleListener = new InternalFlowRuleListener();
    private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
    private NodeId local;


    @Activate
    public void activate(ComponentContext context) {
        appId = coreService.registerApplication("org.onosproject.initczw");
        local = clusterService.getLocalNode().id();

        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/initczw", "build-%d", log));
        tableSentCache.clear();
        tableInstalledCache.clear();
        instructionBlockSentCache.clear();
        instructionBlockInstalledCache.clear();
        flowEntrySentCache.clear();

        deviceService.addListener(deviceListener);
        deviceFlowTableService.addListener(deviceFlowTableListener);
        flowRuleService.addListener(flowRuleListener);
        interfaceService.addListener(interfaceListener);

        componentConfigService.registerProperties(getClass());
        modified(context);

        for (Device device : deviceService.getAvailableDevices()) {
            if(device.id().toString().startsWith("pof")) {
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) {
                    addInstructionBlockForInitApp(deviceId);
                    //createTable(deviceId);
                    log.debug("initczw deviceId={}.",deviceId);
                }
            }
        }

        log.debug("activate");
    }


    @Deactivate
    public void deactivate(ComponentContext context) {

        //Before stopping the application, we first need to delete the entry delivered by the application on the switch
        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            NodeId master = mastershipService.getMasterFor(deviceId);

            if (Objects.equals(local, master)) {
                removeOldFlowRules(deviceId);
            }
        }

        componentConfigService.unregisterProperties(getClass(), false);

        interfaceService.removeListener(interfaceListener);
        flowRuleService.removeListener(flowRuleListener);
        deviceFlowTableService.removeListener(deviceFlowTableListener);
        deviceService.removeListener(deviceListener);

        executor.shutdown();
        log.debug("deactivate");
    }


    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {

            switch (event.type()) {
                case DEVICE_AVAILABILITY_CHANGED:
                {
                    executor.execute(() -> {
                        processDeviceEvent(event);
                    });
                }
                break;

                default:
                    break;
            }
        }
    }

    private void processDeviceEvent(DeviceEvent event) {
        DeviceId deviceId = event.subject().id();

        log.debug("seanet222  deviceId={}, deviceService.isAvailable(deviceId)={}, tableInstalledCache.size(deviceId)={}",
                deviceId, deviceService.isAvailable(deviceId), tableInstalledCache.size(deviceId));
        if (!deviceService.isAvailable(deviceId)) {
            flowEntrySentCache.remove(deviceId);

            instructionBlockSentCache.remove(deviceId);
            tableSentCache.remove(deviceId);

            instructionBlockInstalledCache.remove(deviceId);
            tableInstalledCache.remove(deviceId);

            log.debug("init DeviceEvent : deviceId={}, event.type()={}, event.subject()={}, tableInstalledCache.size(deviceId)={}.",
                    deviceId, event.type(), event.subject(), tableInstalledCache.size(deviceId));
        }
    }


    private class InternalDeviceFlowTableListener implements DeviceFlowTableListener {
        @Override
        public void event(DeviceFlowTableEvent event) {
            executor.execute(() -> {
                processDeviceFlowTableEvent(event);
            });
        }
    }

    private void processDeviceFlowTableEvent(DeviceFlowTableEvent event) {
        DeviceId deviceId = event.subject();
        log.debug("DeviceFlowTableEvent : event={},  event.type()={}.",event.subject(),event.type());

        switch (event.type()) {
            case ACTIVED:
            {
                NodeId master = mastershipService.getMasterFor(deviceId);
                if(deviceId.toString().startsWith("pof")) {
                    if(Objects.equals(local, master)) {
                        processDeviceRoleChangedFromStandbyToMaster(deviceId);
                        addInstructionBlockForInitApp(deviceId);
                        log.debug("init deviceId={}, init app, do addInstructionBlockForInitApp etc.",deviceId);
                        //createTable(deviceId);
                        //log.debug("init deviceId={}, init app, do createTable etc.",deviceId);
                    }
                }
            }
            break;

            default:
                break;
        }
    }

    private void processDeviceRoleChangedFromStandbyToMaster(DeviceId deviceId) {
        flowEntrySentCache.remove(deviceId);

        instructionBlockSentCache.remove(deviceId);
        tableSentCache.remove(deviceId);

        instructionBlockInstalledCache.remove(deviceId);
        tableInstalledCache.remove(deviceId);

        log.debug("init DeviceFlowTableEvent : deviceId={}, tableSentCache.size={}, flowEntrySentCache.size={}.",deviceId,tableSentCache.size(deviceId),flowEntrySentCache.size(deviceId));
    }


    private class InternalInterfaceListener implements InterfaceListener {
        @Override
        public void event(InterfaceEvent event) {
            executor.execute(() -> {
                processInterfaceEvent(event);
            });
        }
    }


    private void processInterfaceEvent(InterfaceEvent event) {
        DeviceId deviceId = event.subject().connectPoint().deviceId();
        boolean state = allTablesInstalled(deviceId);
        log.debug("InterfaceEvent : deviceId={}, event.type()={}, state={}.",deviceId,event.type(),state);

        if(!state) {
            log.debug("InternalInterfaceListener : state={}.",state);
            return;
        }

        switch (event.type()) {
            case INTERFACE_ADDED:
            {
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) {
                    onInterfaceAddedOrRemoved(event.subject(),true);
                }
            }
            break;
            case INTERFACE_UPDATED:
            {
                {
                    NodeId master = mastershipService.getMasterFor(event.prevSubject().connectPoint().deviceId());
                    if (Objects.equals(local, master)) {
                        onInterfaceAddedOrRemoved(event.prevSubject(),false);
                    }
                }

                {
                    NodeId master = mastershipService.getMasterFor(deviceId);
                    if (Objects.equals(local, master)) {
                        onInterfaceAddedOrRemoved(event.subject(),true);
                    }
                }
            }
            break;
            case INTERFACE_REMOVED:
            {
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) {
                    onInterfaceAddedOrRemoved(event.subject(),false);
                }
            }
            break;
            default:
                break;
        }
    }


    private class InternalFlowRuleListener implements FlowRuleListener {
        @Override
        public void event(FlowRuleEvent event) {
            executor.execute(() -> {
                processFlowRuleEvent(event);
            });
        }
    }

    private void processFlowRuleEvent(FlowRuleEvent event) {
        FlowRule rule = event.subject();
        DeviceId deviceId = rule.deviceId();
        log.debug("init deviceId={}, event.type()={}, rule.type()={}.",deviceId,event.type(),rule.type());

        switch (event.type()) {
            case RULE_ADD_REQUESTED:
            {
                if (deviceId.toString().startsWith("pof")) {

                    NodeId master = mastershipService.getMasterFor(deviceId);
                    if (Objects.equals(local, master)) {
                        log.debug("init RULE_ADD_REQUESTED InternalFlowRuleListener deviceId={}, rule.type()={}.",deviceId,rule.type());

                        switch (rule.type()) {
                            case FlowRuleType.INSTRUCTION_BLOCK_MOD:
                            {
                                if(instructionBlockSentCache.contains(rule)) {
                                    instructionBlockInstalledCache.add(rule);
                                    log.debug("allInitInstructionBlocksInstalled({{})={} For Init App. ins={}.", deviceId, allInitInstructionBlocksInstalled(deviceId), rule.toString());

                                    if (allInitInstructionBlocksInstalled(deviceId)) {
                                        createTable(deviceId);
                                        log.debug("{} creat tables For InitApp.", deviceId);
                                    }
                                }
                            }
                            break;

                            case FlowRuleType.TABLE_MOD:
                            {
                                if(tableSentCache.contains(rule)) {
                                    tableInstalledCache.add(rule);

                                    //下发表项
                                    if(allTablesInstalled(deviceId) && (flowEntrySentCache.size(deviceId)==0)) {
                                        log.debug("{} addEthTableEntries For InitApp begin.",deviceId);
                                        addEthTableEntries(deviceId);
                                        log.debug("{} addIpv6TableEntries For InitApp begin.",deviceId);
                                        addIpv6TableEntries(deviceId);
                                        log.debug("{} addIpv4TableEntries For InitApp begin.",deviceId);
                                        addIpv4TableEntries(deviceId);
                                        log.debug("{} addUDPTableEntries For InitApp begin.",deviceId);
                                        addUDPTableEntries(deviceId);
                                        log.debug("{} add flowentries For InitApp end.",deviceId);
                                    }
                                }
                            }

                            default:
                                break;
                        }
                    }

                }
            }
            break;

            default:
                break;
        }
    }


    private boolean allTablesInstalled(DeviceId deviceId) {
        log.debug("allTablesStored, tableInstalledCache.size({})={}.",deviceId,tableInstalledCache.size(deviceId));
        //tableInstalledCache.size(deviceId) == 19

        boolean tableInstalled = false;

        if(tableSentCache.size(deviceId) == 0) {
            log.error("tableSentCache.size(deviceId) == 0!",deviceId);
            return false;
        }

        tableInstalled = tableSentCache.contrains(tableInstalledCache, deviceId);

        return tableInstalled;
    }

    private boolean allInitInstructionBlocksInstalled(DeviceId deviceId) {
        log.debug("allInitInstructionBlocksInstalled, instructionBlockInstalledCache.size({})={}.",deviceId,instructionBlockInstalledCache.size(deviceId));
        //instructionBlockInstalledCache.size(deviceId) == 19

        boolean instructionBlockInstalled = false;

        if(instructionBlockSentCache.size(deviceId) == 0) {
            log.error("instructionBlockSentCache.size(deviceId) == 0!",deviceId);
            return false;
        }

        instructionBlockInstalled = instructionBlockSentCache.contrains(instructionBlockInstalledCache, deviceId);

        return instructionBlockInstalled;
    }


    private void onInterfaceAddedOrRemoved(Interface intf,boolean isAdded){
		DeviceId deviceId=intf.connectPoint().deviceId();
		
		//ethTable
		{
			int inport = (int)intf.connectPoint().port().toLong();//获取inport
			log.debug("{} addEthTableEntries inport = {}",deviceId,inport);
            
            //本机mac
            MacAddress localMac=intf.mac();
            if(isAdded) {
            	if(intf.vlan().equals(VlanId.NONE)){
                    addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,IPV4,0,0,14,4,true);//本机，ipv4
                    addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,IPV6,0,0,14,6,true);//本机，ipv6
                }else{
                    addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,VLAN,intf.vlan().id(),IPV4,18,4,true);//本机，ipv4，带vlan
                    addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,VLAN,intf.vlan().id(),IPV6,18,6,true);//本机，ipv6，带vlan
                }
            }else {
                if(intf.vlan().equals(VlanId.NONE)){
                    removeEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,IPV4,0,0,14,4,true);//本机，ipv4
                    removeEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,IPV6,0,0,14,6,true);//本机，ipv6
                }else{
                    removeEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,VLAN,intf.vlan().id(),IPV4,18,4,true);//本机，ipv4，带vlan
                    removeEthTableEntry(deviceId,BASE_PRIORITY,inport,true,localMac,VLAN,intf.vlan().id(),IPV6,18,6,true);//本机，ipv6，带vlan
                }
	            
            } 
            
          //本地链路/全局地址的组播mac
            for(InterfaceIpAddress addr:intf.ipAddressesList()){
                IpAddress ipAddress = addr.ipAddress();
                if(ipAddress.isIp6()){
                    byte[] v6=ipAddress.getIp6Address().toOctets();
                    byte[] address=getMcastMAC(v6);

                    MacAddress mcastAddr = MacAddress.valueOf(address);

                    //ipv6本地链路地址的mac地址
                    byte[] localLinkV6 = IPv6.getLinkLocalAddress(intf.mac().toBytes());
                    byte[] localLinkAddress = getMcastMAC(localLinkV6);

                    MacAddress mcastLocalLinkAddr = MacAddress.valueOf(localLinkAddress);

                    if(isAdded){
                        if(intf.vlan().equals(VlanId.NONE)){
                            addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,mcastAddr,IPV6,0,0,14,6,true);//全局地址组播
                            addEthTableEntry(deviceId,BASE_PRIORITY,inport,true,mcastLocalLinkAddr,IPV6,0,0,14,6,true);//本地链路地址组播
                        }else {
                            addEthTableEntry(deviceId, BASE_PRIORITY, inport,true, mcastAddr, VLAN, intf.vlan().id(), IPV6, 18, 6, true);//全局地址组播，带vlan
                            addEthTableEntry(deviceId, BASE_PRIORITY, inport,true, mcastLocalLinkAddr, VLAN, intf.vlan().id(), IPV6, 18, 6, true);//本地链路地址组播，带vlan
                        }
                    }else {
                        if (intf.vlan().equals(VlanId.NONE)) {
                            removeEthTableEntry(deviceId, BASE_PRIORITY, inport,true, mcastAddr, IPV6, 0, 0, 14, 6, true);//全局地址组播
                            removeEthTableEntry(deviceId, BASE_PRIORITY, inport,true, mcastLocalLinkAddr, IPV6, 0, 0, 14, 6, true);//本地链路地址组播
                        } else {
                            removeEthTableEntry(deviceId, BASE_PRIORITY, inport,true,mcastAddr, VLAN, intf.vlan().id(), IPV6, 18, 6, true);//全局地址组播，带vlan
                            removeEthTableEntry(deviceId, BASE_PRIORITY, inport,true,mcastLocalLinkAddr, VLAN, intf.vlan().id(), IPV6, 18, 6, true);//本地链路地址组播，带vlan
                        }
                    }
                }
            }
		}
		
		//ipv4Table
		{
			List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
			for (int i = 0; i < intfIpAddresses.size(); i++) {
				IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();  //本机地址
				if(ipAddress.isIp4()) {
					if(isAdded) {
					addIpv4TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp4Prefix(),Table4InsBlockForLocal);
					}else {
						removeIpv4TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp4Prefix(),Table4InsBlockForLocal);
					}
				}
			}  	
			
		}
		
		//ipv6Table
		{
			byte[] linkLocalAddressArray = IPv6.getLinkLocalAddress(intf.mac().toBytes());
            IpAddress linkLocalAddress = IpAddress.valueOf(IpAddress.Version.INET6, linkLocalAddressArray);
            if(isAdded) {
            addIpv6TableEntry(deviceId,BASE_PRIORITY,linkLocalAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//本地链路地址
            }else {
            	removeIpv6TableEntry(deviceId,BASE_PRIORITY,linkLocalAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//本地链路地址
            }
            //本机链路生成的组播ip
            byte[] localLinkIP = getMcastIP(linkLocalAddressArray);
            IpAddress localLinkMcastIP = IpAddress.valueOf(IpAddress.Version.INET6, localLinkIP);
            if(isAdded) {
            addIpv6TableEntry(deviceId,BASE_PRIORITY,localLinkMcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
            }else {
                Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
                List<byte[]> list = new LinkedList<>();//list用于保存intfs对应的组播地址
                for (Interface interf : intfs) {
                    if(!(interf.equals(intf))){
                        byte[] linkLocal_connect = IPv6.getLinkLocalAddress(interf.mac().toBytes());
                        byte[] localLinkIP_connect = getMcastIP(linkLocal_connect);
                        list.add(localLinkIP_connect);
                    }
                }
                boolean flag = true;
                for(byte[] ip:list){
                    if(Arrays.equals(ip,localLinkIP)){
                      flag = false;
                      break;
                    }
                }
                if(flag){
                    removeIpv6TableEntry(deviceId,BASE_PRIORITY,localLinkMcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
                }

            }

            List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
            for (int i = 0; i < intfIpAddresses.size(); i++) {
                IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
                if(ipAddress.isIp6()){
                	if(isAdded) {
                        addIpv6TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//全局地址
                	}else {
                		removeIpv6TableEntry(deviceId,BASE_PRIORITY,ipAddress.toIpPrefix().getIp6Prefix(),Table6InsBlockForLocallinkAndGlobalIP);//全局地址
                	}
                    //全局地址生成的组播地址
                    byte[] addressArray = ipAddress.toOctets();
                    byte[] ipTarget = getMcastIP(addressArray);
                    IpAddress mcastIP = IpAddress.valueOf(IpAddress.Version.INET6, ipTarget);
                    if(isAdded) {
                        addIpv6TableEntry(deviceId,BASE_PRIORITY,mcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
                    }else {
                        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
                        List<byte[]> list = new LinkedList<>();//list用于保存intfs对应的组播地址
                        for (Interface interf : intfs) {
                           if(!(interf.equals(intf))){
                               List<InterfaceIpAddress> intfIpAddresses_connect = interf.ipAddressesList();
                               for (int j = 0; j < intfIpAddresses_connect.size(); j++) {
                                   IpAddress ipAddress_connect = intfIpAddresses_connect.get(j).ipAddress();
                                   if (ipAddress_connect.isIp6()) {
                                       byte[] addressArray_connect = ipAddress_connect.toOctets();
                                       byte[] IP_connect = getMcastIP(addressArray_connect);
                                       list.add(IP_connect);
                                   }
                               }
                           }
                        }
                        boolean flag = true;
                        for(byte[] ip:list){
                            if(Arrays.equals(ip,ipTarget)){
                                flag = false;
                                break;
                            }
                        }
                        if(flag){
                            removeIpv6TableEntry(deviceId,BASE_PRIORITY,mcastIP.toIpPrefix().getIp6Prefix(),Table6InsBlockForMcast);
                        }
                    }
                }
            }
		}
				
    }

    /*
     * When the switch is online, if you need to rebuild the table, you must first query all flowRules corresponding to the table, and then delete them. In this case, you can rebuild the table.
     */

    private void removeOldFlowRules(DeviceId deviceId) {

        try {

            Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);

            if((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
                for(FlowRule flowRule : entryRemoveSet) {
                    flowRuleService.removeFlowRules(flowRule);
                    log.debug("removeOldFlowRules {} removeFlowRules {}!",deviceId,flowRule);
                }
            }

        }catch (Exception e) {
            log.error(e.getMessage(),e);
        }
    }

}