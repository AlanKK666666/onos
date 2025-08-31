package nnnmc.seanet.controller.pofTest;

import org.onlab.packet.*;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.PortStatistics;
import org.onosproject.net.flow.*;

import org.onosproject.net.multipart.DefaultMultipartReqInfo;
import org.onosproject.net.multipart.FlowReqBody;
import org.onosproject.net.multipart.MultipartReqInfo;
import org.onosproject.net.multipart.MultipartRequestService;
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
import org.onosproject.net.metadata.MetadataService;

import static org.onlab.util.Tools.groupedThreads;
import com.google.common.collect.Lists;
import java.util.function.Consumer;

import nnnmc.seanet.controller.util.CheckDevice;

@Component(
        immediate = true
)


public class PofTestApp{
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

//    @Reference(cardinality = ReferenceCardinality.MANDATORY)
//    protected ComponentConfigService componentConfigService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MetadataService metadataService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MultipartRequestService multipartRequestService;

    private ExecutorService executor;

    private static final int DEFAULT_PRIORITY = 1000;
    private static final int BASE_PRIORITY = 3500;
    private static final int CDNStreaming_PRIORITY = 3000;
    private static final int MOBILITY_PRIORITY = 5000;

    private int defaultTableId = 0xffffffff;

    private int tableSize = 65535;
    private static final int ARP = 0x0806;
    private static final int VLAN_OFFSET = 18;
    private static final int IPV6_OFFSET=40;

    //组播
    private static final short eidnxthdr_seacast = 0x1;

    private FlowRuleCache tableSentCache=new FlowRuleCache();
    private FlowRuleCache tableInstalledCache=new FlowRuleCache();
    private FlowRuleCache instructionBlockSentCache=new FlowRuleCache();
    private FlowRuleCache instructionBlockInstalledCache=new FlowRuleCache();

    private FlowRuleCache flowEntrySentCache=new FlowRuleCache();

    private static final byte[] IPV6_MASK = {(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff};



    @Modified
    public void modified(ComponentContext context) {

    }

    private void addInstructionBlockForInitApp(DeviceId deviceId) {
        log.debug("addInstructionBlockForInitApp {} start",deviceId);

        //addPacketInInstructionBlock
        {
            FlowRule packetInInstructionBlock = buildPacketInInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(packetInInstructionBlock);
            instructionBlockSentCache.add(packetInInstructionBlock);
        }

        log.debug("addInstructionBlockForInitApp {} end.",deviceId);
    }


    private void createTable(DeviceId deviceId){
        log.debug("{} createTable begin",deviceId);

        //create eth table
        {
            FlowRule table0 = buildEthTable(deviceId,0);
            flowRuleService.applyFlowRules(table0);
            tableSentCache.add(table0);
        }

        log.info("{} createTable end",deviceId);
    }

    private void metadataMod(DeviceId deviceId){
        metadataService.applyMetadata(deviceId,16,IPV6_MASK);
    }


    private FlowRule buildEthTable(DeviceId deviceId,int tableId){
        log.debug("buildEthTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 12*8, 2*8);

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

    private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {

        // instruction block
        TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

//        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
//到固定位置还是自己指定
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(2,(14+40)*8,8*8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetGlbMetadataOffset(8));
        instructionBlockModTreatment.addInstruction(new OFInstructionMoveGlbMetadataOffset(1,8));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(2,(14+40+8)*8,16*8), new OFMatch20(4,0,16*8)));
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,0));
        instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(instructionBlockBuilder.build())
                .build();

        return flowRule;

    }

    private void addEthTableEntry(DeviceId deviceId,int ethType) {
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        selector.addOFMatchX("ETH_TYPE",FieldId.PACKET,(12*8),(2*8),GetHexStr.shortToHex(ethType),"0000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment;

        flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(0)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(3000)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);

        log.debug("------------{} addEthTableEntry end,flowRule is {}",deviceId,flowRule);
    }


    private void addEthTableEntries(DeviceId deviceId){

        addEthTableEntry(deviceId,0x86dd);
    }


    protected ApplicationId appId;
    private InternalDeviceListener deviceListener = new InternalDeviceListener();
    private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();
    private InternalFlowRuleListener flowRuleListener = new InternalFlowRuleListener();
    private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
    private NodeId local;


    @Activate
    public void activate(ComponentContext context) {
        appId = coreService.registerApplication("org.onosproject.init");
        local = clusterService.getLocalNode().id();

        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/init", "build-%d", log));
        tableSentCache.clear();
        tableInstalledCache.clear();
        instructionBlockSentCache.clear();
        instructionBlockInstalledCache.clear();
        flowEntrySentCache.clear();

        deviceService.addListener(deviceListener);
        deviceFlowTableService.addListener(deviceFlowTableListener);
        flowRuleService.addListener(flowRuleListener);
        interfaceService.addListener(interfaceListener);

//        componentConfigService.registerProperties(getClass());
        modified(context);

        for (Device device : deviceService.getAvailableDevices()) {
            
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) {
                    if(CheckDevice.checkPof(device.id())) {
                        createFlowStatsReq(deviceId);
//                        metadataMod(deviceId);
//                        addInstructionBlockForInitApp(deviceId);
//                        createTable(deviceId);
//                        addEthTableEntries(deviceId);
                    }
                    //createTable(deviceId);
                    log.debug("init deviceId={}.",deviceId);
            }
        }

        log.debug("activate");
    }


    @Deactivate
    public void deactivate(ComponentContext context) {
//        componentConfigService.unregisterProperties(getClass(), false);

        interfaceService.removeListener(interfaceListener);
        flowRuleService.removeListener(flowRuleListener);
        deviceFlowTableService.removeListener(deviceFlowTableListener);
        deviceService.removeListener(deviceListener);

        executor.shutdown();
        log.debug("deactivate");
    }

    private  void createFlowStatsReq(DeviceId deviceId) {
        FlowReqBody req = new FlowReqBody((short)96, (short) 0, 0xFFFFFFFFFFFFFFFFL, 0xFFFFFFFFFFFFFFFFL);
        List<Object> reqList = new ArrayList<>();
        reqList.add((Object)req);
        multipartRequestService.sendMultipartReq(new DefaultMultipartReqInfo(deviceId, MultipartReqInfo.QueryType.FLOW, MultipartReqInfo.RequestFlag.REPLY_ONE, reqList));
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
                case PORT_STATS_UPDATED:
                    PortStatistics stats = deviceService.getStatisticsForPort(event.subject().id(), PortNumber.portNumber(0));
                    if(stats != null){
                        log.info("--------------- PORT_STATS_UPDATED : {} --------------------",stats.toString());
                    }

                default:
                    break;
            }
        }
    }

    private void processDeviceEvent(DeviceEvent event) {
        DeviceId deviceId = event.subject().id();
        if(!CheckDevice.checkPof(deviceId)){
            return;
        }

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

                    if(Objects.equals(local, master)) {
                        if(CheckDevice.checkPof(deviceId)) {
                            createFlowStatsReq(deviceId);
//                            metadataMod(deviceId);
//                            addInstructionBlockForInitApp(deviceId);
//                            createTable(deviceId);
//                            addEthTableEntries(deviceId);
                            log.debug("init deviceId={}, init app, do addInstructionBlockForInitApp etc.",deviceId);
                        }
                }
            }
            break;

            default:
                break;
        }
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
        log.info("------------------------------- processInterfaceEvent,deviceId:{},event.type:{}",deviceId,event.type());
        if(CheckDevice.checkPof(deviceId)){
            log.info("InterfaceEvent : deviceId={}, event.type()={}.",deviceId,event.type());
        }


        switch (event.type()) {
            case INTERFACE_ADDED:

            break;
            case INTERFACE_UPDATED:
                log.info("------------------------------- intf_ipdate : {} -------------------------",event.subject().toString());

            break;
            case INTERFACE_REMOVED:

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

        if(CheckDevice.checkPof(deviceId)){
            

        log.info("init deviceId={}, event.type()={}, rule={}.",deviceId,event.type(),rule.toString());

        switch (event.type()) {
            case RULE_ADD_REQUESTED:
            {
                if (CheckDevice.checkPof(deviceId)) {

                    NodeId master = mastershipService.getMasterFor(deviceId);
                    if (Objects.equals(local, master)) {
                        log.debug("init RULE_ADD_REQUESTED InternalFlowRuleListener deviceId={}, rule.type()={}.",deviceId,rule.type());

                        switch (rule.type()) {
                            case FlowRuleType.INSTRUCTION_BLOCK_MOD:
                            case FlowRuleType.TABLE_MOD:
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
    }


}