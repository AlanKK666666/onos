package nnnmc.seanet.controller.seanet;

import org.onlab.packet.*;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.net.flow.*;
import org.onosproject.net.flow.criteria.PiCriterion;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.pipelines.basic.P4InfoConstants;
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

import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;

import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionCalculateField.OFCalcType;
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

import static org.onlab.util.Tools.groupedThreads;
import com.google.common.collect.Lists;
import java.util.function.Consumer;
import java.util.concurrent.CopyOnWriteArraySet;
import nnnmc.seanet.controller.util.CheckDevice;

import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.model.PiTableId;
import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiActionParamId;

@Component(immediate = true)


public class INTApp{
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
    protected DeviceFlowTableService deviceFlowTableService;

    private ExecutorService executor;

    private static final int INT_BASE_PRIORITY = 4000;
    
    private int fibTableId = 60;
    private static final int VLAN_OFFSET=18;
    private static final int IPV6_OFFSET=40;
    private int intTableId = 50;


    private FlowRuleCache flowEntrySentCache=new FlowRuleCache();

    protected ApplicationId appId;
    private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
    private InternalDeviceListener deviceListener = new InternalDeviceListener();

    private NodeId local;



    @Activate
    public void activate(ComponentContext context) {
        appId = coreService.registerApplication("org.onosproject.int");
        local = clusterService.getLocalNode().id();

        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/int", "build-%d", log));
        flowEntrySentCache.clear();

        deviceFlowTableService.addListener(deviceFlowTableListener);
        deviceService.addListener(deviceListener);


        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            if(CheckDevice.checkPof(device.id())) {

                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) {
                    FlowRule gotoTable60InstructionBlock = buildGotoTableInstructionBlock(deviceId,fibTableId);
                    flowRuleService.applyFlowRules(gotoTable60InstructionBlock);
                    createTable(deviceId);
                    addInstructionBlock(deviceId);
                    addINTTableEntries(deviceId);

                }
            }

            if(CheckDevice.checkP4(device.id())) {
                addINITTableEntriesToP4(deviceId);
            }
        }

        log.info("activate");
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


        deviceFlowTableService.removeListener(deviceFlowTableListener);
        deviceService.removeListener(deviceListener);

        executor.shutdown();
        log.info("deactivate");
    }

    private void createTable(DeviceId deviceId){
        //create INT table
        {

            FlowRule table50 = buildINTTable(deviceId, intTableId);
            flowRuleService.applyFlowRules(table50);
        }
    }

    //表的默认指令块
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

    private FlowRule buildINTTable(DeviceId deviceId,int tableId){
        log.debug("buildINTTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET,51*8, 1);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(new TableModTreatment(OFTableType.OF_MM_TABLE,1024*64,64,"intTable",buildGotoTableInstructionBlock(deviceId, fibTableId).id().value()),deviceId);


        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .forTable(tableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        log.info("buildINTTable {} end , flow:{}",deviceId,flowRule);
        return flowRule;
    }


    private void addInstructionBlock(DeviceId deviceId) {
        {
            FlowRule intInstructionBlock = buildINTInstructionBlock(deviceId);
            flowRuleService.applyFlowRules(intInstructionBlock);
        }

    }
    private FlowRule buildINTInstructionBlock(DeviceId deviceId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        //把以太网层的偏移存在packet_metadata里面，离开int表的时候要设置回去,packet_metadata的（1*8，1*8）
        OFMatch20 ofMatch20_vlan = new OFMatch20(FieldId.OFFSET, (0*8), (2*8));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, ofMatch20_vlan, VLAN_OFFSET));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,1*8,(1*8)),"12"));
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 2));
        instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,1*8,(1*8)),"0e"));


        //move到idp头
        instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,IPV6_OFFSET));


        //若带内遥测标识位不为1，则直接转到fib，标识位为reserved最左边那位
//        OFMatch20 ofMatch20_int = new OFMatch20(FieldId.PACKET, (11*8), 1);
//        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(待定,ofMatch20_int , 1));
        {
            //为1和2的时候有extened_addr和optionA，偏移移动到int头部
            OFMatch20 ofMatch20_extened = new OFMatch20(FieldId.PACKET, (11*8)+4, 4);
            instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3,ofMatch20_extened, 0));
            instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,(52)));
            instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0, 2));
            instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,(84)));



            {
                //无论是否符合bitmap，hopcout++
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET,8,(1*8)),1));

                //int头部判断是否有ins bitmap标识位
                OFMatch20 ofMatch20_insmap = new OFMatch20(FieldId.PACKET, (2*8), 1);
                instructionBlockModTreatment.addInstruction(new OFInstructionBranch(7,ofMatch20_insmap, 1));

                //PACKET_METADATAde 8-16bit用来存hopcount，存的hopcount应为加之前的
                instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET_METADATA,368,(1*8)),new OFMatch20(FieldId.PACKET,8,(1*8))));
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_SUBTRACT,new OFMatch20(FieldId.PACKET_METADATA,368,(1*8)),1));
                //自加，达到要使用两个字节的目的
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA,368,(1*8)),new OFMatch20(FieldId.PACKET_METADATA,368,(1*8))));


                //包move到要写的位置
                instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFCalcType.OFPCT_ADD, new OFMatch20(FieldId.PACKET_METADATA,368,(1*8)),4));
                instructionBlockModTreatment.addInstruction(new OFInstructionMovePacketOffset(0,new OFMatch20(FieldId.PACKET_METADATA,368,(1*8))));
                //写入dpid
                String dpid = deviceId.toString().split(":")[1];
//                log.info("-------------------------------- dpid:{} -------------------------------",dpid.substring(12));
                instructionBlockModTreatment.addInstruction(new OFInstructionSetField(new OFMatch20(FieldId.PACKET,0,(2*8)),dpid.substring(12)));


            }

        }

        //跳回ip层头
        instructionBlockModTreatment.addInstruction(new OFInstructionSetPacketOffset(new OFMatch20(FieldId.PACKET_METADATA,1*8,(1*8))));

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(fibTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        log.info("buildINTInstructionBlock end, block : {} .",flowRule);
        return flowRule;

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
                            FlowRule gotoTable60InstructionBlock = buildGotoTableInstructionBlock(deviceId,fibTableId);
                            flowRuleService.applyFlowRules(gotoTable60InstructionBlock);
                            createTable(deviceId);
                            addInstructionBlock(deviceId);
                            addINTTableEntries(deviceId);
                            log.info("INT pof device added, deviceId={}.",deviceId);

                        }else if(CheckDevice.checkP4(deviceId)) {
                            addINITTableEntriesToP4(deviceId);
                            log.info("INT p4 device added, deviceId={}.",deviceId);
                    }
                }
            }
            break;

            default:
                break;
        }
    }





    private void addINTTableEntries(DeviceId deviceId) {
        log.debug(" {} addINTTableEntries {} {} begin .",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("INT",FieldId.PACKET,51*8, 1,"01","01");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildINTInstructionBlock(deviceId).id().value());
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(intTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(INT_BASE_PRIORITY)
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);
        log.info("INT {} addINTTableEntries end,flowRule is {}",deviceId,flowRule);
    }

    private void addINITTableEntriesToP4(DeviceId deviceId) {
        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchTernary(PiMatchFieldId.of("hdr.idp_int.bmp"), 0x8000,0x8000);

        String dpid = deviceId.toString().split(":")[1];
        int pid = Integer.parseInt(dpid);


        PiAction.Builder piTableActionBuilder = PiAction.builder()
                .withId(PiActionId.of("SwitchIngress.int_ingress.switch_id_report"))
                .withParameter(new PiActionParam(PiActionParamId.of("switch_id"), (short)pid));


        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceId)
                .forTable(PiTableId.of("SwitchIngress.int_ingress.int_report"))
                .fromApp(appId)
                .withPriority(1000)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
                .makePermanent()
                .build();

        flowRuleService.applyFlowRules(flowRule);
        flowEntrySentCache.add(flowRule);
        log.info("INT P4 flowRule : {}.",flowRule);


    }



    private void removeOldFlowRules(DeviceId deviceId) {

        try {

            Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);

            if((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
                for(FlowRule flowRule : entryRemoveSet) {
                    flowRuleService.removeFlowRules(flowRule);
                    log.info("INT removeOldFlowRules {} removeFlowRules {}!",deviceId,flowRule);
                }
            }

        }catch (Exception e) {
            log.error(e.getMessage(),e);
        }
    }

    //DeviceListener只管设备下线
    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
            DeviceId deviceId = event.subject().id();
            //log.debug("[multicast][DeviceListener] DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
            switch (event.type()) {
                case DEVICE_AVAILABILITY_CHANGED:
                {
                    if(!deviceService.isAvailable(deviceId)) {
                        executor.execute(() -> {
                            removeOldFlowRules(deviceId);

                        });
                    }
                }
                break;
                default:
                    break;
            }
        }
    }

}