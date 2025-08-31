/*
 * Copyright 2017-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nnnmc.seanet.controller.randomrate;

import nnnmc.seanet.controller.util.CheckDevice;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;

import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.*;

import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.onosproject.net.config.NetworkConfigRegistry;
import org.onosproject.net.config.NetworkConfigService;
import nnnmc.seanet.controller.randomrate.service.RateAdminService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TimerTask;
import java.util.HashMap;
import java.util.Map;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import static org.onlab.util.Tools.groupedThreads;
import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.randomrate.impl.RateConfig;

import org.onosproject.net.config.ConfigFactory;
import org.onosproject.net.config.basics.SubjectFactories;
import java.util.stream.StreamSupport;

import org.onosproject.net.flow.*;
import org.onlab.util.Tools;

import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.net.flow.instructions.ExtensionTreatment;

/**
 * MyTunnel application which provides forwarding between each pair of hosts via
 * MyTunnel protocol as defined in mytunnel.p4.
 * <p>
 * The app works by listening for host events. Each time a new host is
 * discovered, it provisions a tunnel between that host and all the others.
 */
@Component(immediate = true)
public class RateApp implements RateAdminService{

    /**
     * 日志
     */
    private static final Logger log = LoggerFactory.getLogger(RateApp.class);

    /**
     * 应用ID
     */
    private ApplicationId appId;

    /**
     * 应用名称
     */
    private static final String APP_NAME = "org.onosproject.seanet.randomrate";

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;


    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigService netcfgService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkConfigRegistry netcfgRegistry;

    /**
     * 线程池
     */
    private ExecutorService executor;

    /**
     * 设备状态监听器
     */
    private InternalDeviceListener deviceListener = new InternalDeviceListener();
    private InternalFlowRuleListener flowRuleListener = new InternalFlowRuleListener();
//    private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();

    private NodeId local;

    private int multiPathTableId = 27;
    private int defaultTableId = 0xffffffff;
    private int iraTableId = 15;
    private int oFib1TableId = 45;
    private int idResolutionTableId = 35;
    private int ipv6fwd = 60;
    private int rflagDrop = 14;

    private static final int BASE_PRIORITY = 3500;

    private FlowRuleCache flowEntrySentCache=new FlowRuleCache();
    Map<DeviceId,RateEntry> config = new HashMap<>();


    private static final Class<RateConfig> CONFIG_CLASS = RateConfig.class;
    private final ConfigFactory<ApplicationId, RateConfig> RateConfigFactory =
            new ConfigFactory<ApplicationId, RateConfig>(
                    SubjectFactories.APP_SUBJECT_FACTORY,
                    CONFIG_CLASS, "rate", true) {
                @Override
                public RateConfig createConfig() {
                    return new RateConfig();
                }
            };



    private void enableBytesCount(ExtensionTreatment extensionTreatment) {
        if (extensionTreatment instanceof FlowModTreatment) {
            FlowModTreatment treatment = ((FlowModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.FlowModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.FlowModFlags.SEND_FLOW_REM)
                    .disableFlag(OFModFlags.FlowModFlags.NO_BYT_COUNTS);
            return;
        }
        if (extensionTreatment instanceof TableModTreatment) {
            TableModTreatment treatment = ((TableModTreatment) extensionTreatment);
            treatment.enableFlag(OFModFlags.TableModFlags.NO_PKT_COUNTS)
                    .disableFlag(OFModFlags.TableModFlags.NO_BYT_COUNTS);
        }
    }

    /**
     * 激活应用入口
     */
    @Activate
    public void activate(ComponentContext context) {
        log.info("start to activate app: org.onosproject.randomrate");
        appId = coreService.registerApplication(APP_NAME);
        local = clusterService.getLocalNode().id();

        //初始化线程池信息
        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/randomrate", "build-%d", log));

        deviceService.addListener(deviceListener);
//        deviceFlowTableService.addListener(deviceFlowTableListener);
        flowRuleService.addListener(flowRuleListener);

        netcfgRegistry.registerConfigFactory(RateConfigFactory);

        Tools.delay(2000);
        loadConfig();
        initDevices();

        log.info("------------------------------ end to activate app: org.onosproject.randomrate");
    }


    /**
     * 卸载应用入口
     */
    @Deactivate
    public void deactivate() {
        log.info("randomrate app deactivate start.");
        flowRuleService.removeListener(flowRuleListener);

        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();

            NodeId master = mastershipService.getMasterFor(deviceId);
            if (Objects.equals(local, master)) {
                //移除0x00的表项
                removeOldFlowRules(deviceId);
                //添加上原来0x40的表项
                FlowRule flowRule40 = buildIraTableEntry(deviceId, "40", multiPathTableId,false);//多路径
                flowRuleService.applyFlowRules(flowRule40);
                //移除高可靠的丢包表项
                FlowRule flowRule = buildTable14Entry(deviceId, ipv6fwd, false);//高可靠丢包
                flowRuleService.removeFlowRules(flowRule);
            }

        }

//        deviceFlowTableService.removeListener(deviceFlowTableListener);
        deviceService.removeListener(deviceListener);

        executor.shutdownNow();
        netcfgRegistry.unregisterConfigFactory(RateConfigFactory);

        flowEntrySentCache.clear();
        //由于是覆盖的init，应用下线的时候暂时不删除表项

        log.info("randomrate app deactivate end.");
    }


    public void loadConfig() {
        //		load config
        log.info("start loading config");
        RateConfig rateConfig = netcfgService.getConfig(appId, CONFIG_CLASS);
        if(rateConfig != null) {
            log.info("loading config");
            config = rateConfig.getAll();
        }

    }


    /**
     * 设备初始化
     */
    private void initDevices() {
        //设备与设备之间没有依赖，使用并行stream理论上可以提升性能
        StreamSupport
                .stream(deviceService.getAvailableDevices().spliterator(), true)
                .forEach(device -> {
                    DeviceId deviceId = device.id();
                    NodeId master = mastershipService.getMasterFor(deviceId);
                    if (Objects.equals(local, master)) {
                        initDevice(deviceId);
                    }
                });
    }

    @Override
    public void adminAdd(DeviceId deviceId, String rate, boolean isRflag) {
        RateConfig rateConfig=netcfgService.getConfig(appId, CONFIG_CLASS);
        if(rateConfig == null){
            log.info("---------------------- rateConfig == null ------------------");
            rateConfig=netcfgService.addConfig(appId, CONFIG_CLASS);
        }
        if(deviceId !=null && rate != null){
            rateConfig.add(deviceId,rate,isRflag);
            if(config.get(deviceId) != null){
                config.remove(deviceId);
            }
            RateEntry rateEntry= new RateEntry(Integer.parseInt(rate),isRflag);
            config.put(deviceId,rateEntry);
            netcfgService.applyConfig(appId, CONFIG_CLASS, rateConfig.node());

            NodeId master = mastershipService.getMasterFor(deviceId);
            if (Objects.equals(local, master)){
                initDevice(deviceId);
            }

        }
    }

    @Override
    public void adminDel(DeviceId deviceId, String rate) {
        RateConfig rateConfig=netcfgService.getConfig(appId, CONFIG_CLASS);

        if(rateConfig!=null){
            rateConfig.del(deviceId,rate);
            if(config.get(deviceId) != null){
                config.remove(deviceId);
            }
            netcfgService.applyConfig(appId, CONFIG_CLASS, rateConfig.node());
            log.info("---------- adminDel ----------");
//            FlowRule flowRule40 = buildIraTableEntry(deviceId, "40", multiPathTableId);//多路径
//            flowRuleService.removeFlowRules(flowRule40);
//            flowEntrySentCache.remove(flowRule40);
//
//            FlowRule flowRule00 = buildIraTableEntry(deviceId, "00", defaultTableId);//单路径
//            flowRuleService.removeFlowRules(flowRule00);
//            flowEntrySentCache.remove(flowRule00);
        }
    }

    @Override
    public Map<DeviceId,RateEntry> adminList() {
        RateConfig rateConfig=netcfgService.getConfig(appId, CONFIG_CLASS);
        if(rateConfig == null){
            log.info("---------------------- rateConfig == null ------------------");
        }
        return rateConfig.getAll();
    }



    private void initDevice(DeviceId deviceId) {
        if (CheckDevice.checkPof(deviceId)) {
            //根据isRfalg判断下发哪张表项，且两者冲突，需要先删除另一张的表项
            boolean isRflag = false;
            if(config.get(deviceId) != null){
                isRflag = config.get(deviceId).isRflag();
                log.info("-------------------------------- isRflag:{} ------------------------",isRflag);
            }

            if(isRflag){
                //高可靠包要下发table14的表项，删除ira表相应的表项
                {
                    //移除0x00的表项
                    FlowRule flowRule00 = buildIraTableEntry(deviceId, "00", defaultTableId, false);//单路径
                    flowRuleService.removeFlowRules(flowRule00);
                    //添加上原来0x40的表项
                    FlowRule flowRule40 = buildIraTableEntry(deviceId, "40", multiPathTableId, false);//多路径
                    flowRuleService.applyFlowRules(flowRule40);
                }

                {
                    FlowRule block = buildTable14InstructionBlock(deviceId, ipv6fwd);
                    flowRuleService.applyFlowRules(block);

                    FlowRule flowRule = buildTable14Entry(deviceId, ipv6fwd, true);//高可靠丢包
                    flowRuleService.applyFlowRules(flowRule);
                    flowEntrySentCache.add(flowRule);
                }

            }else{
                //下表项，下发0x40和0x00部分，删除高可靠的丢包表项
                {
                    FlowRule flowRule = buildTable14Entry(deviceId, ipv6fwd, false);//高可靠丢包
                    flowRuleService.removeFlowRules(flowRule);
                }

                {
                    FlowRule block00 = buildIra00InstructionBlockForIraTable(deviceId);
                    flowRuleService.applyFlowRules(block00);

                    FlowRule block40 = buildIra40InstructionBlockForIraTable(deviceId, multiPathTableId);
                    flowRuleService.applyFlowRules(block40);

                    //0x40的表项不需要删除，只需要应用卸载时使用不丢包的表项覆盖
                    FlowRule flowRule40 = buildIraTableEntry(deviceId, "40", multiPathTableId, true);//多路径
                    flowRuleService.applyFlowRules(flowRule40);

                    FlowRule flowRule00 = buildIraTableEntry(deviceId, "00", defaultTableId, true);//单路径
                    flowRuleService.applyFlowRules(flowRule00);
                    flowEntrySentCache.add(flowRule00);
                }
            }


        }
    }

    // ------------------------------ instruction and flow ---------------------------------
    private  void randomDrop(InstructionBlockModTreatment instructionBlockModTreatment){
        OFMatch20 pkt_num = new OFMatch20(FieldId.FLOW_METADATA, (2*8), (2*8));
        OFMatch20 rate = new OFMatch20(FieldId.FLOW_METADATA, (0), (2*8));
        OFMatch20 out_flag = new OFMatch20(FieldId.FLOW_METADATA, (4*8), (1*8));
        //rate==0, not drop
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, rate, 0));
        instructionBlockModTreatment.addInstruction(new OFInstructionRelativeJump(0,9));

        //br pkt_num and rate
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, pkt_num, rate));

        //pkt_num == rate,set out_flag=1
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(out_flag, "01"));
        //pkt_num != rate
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3, pkt_num, 1000));
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(pkt_num, "0000"));
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadata(out_flag, "00"));

        //pkt_num++
        instructionBlockModTreatment.addInstruction(new OFInstructionCalculateField(OFInstructionCalculateField.OFCalcType.OFPCT_ADD, pkt_num, 1));

        //br out_flag==0 drop
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(2, out_flag, 0));
        instructionBlockModTreatment.addInstruction(new OFInstructionDrop());
    }
    private FlowRule buildIra40InstructionBlockForIraTable(DeviceId deviceId,int gotoTableId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        randomDrop(instructionBlockModTreatment);
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }

    private FlowRule buildIra00InstructionBlockForIraTable(DeviceId deviceId) {
        log.info("buildIra00InstructionBlockForIraTable, deviceId = {} start",deviceId);
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3+10,new OFMatch20(FieldId.PACKET, (51*8+4), (4)),1));//IDP-flag=0x1
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.PACKET_METADATA, 4*8, 92*8, 16*8));
        randomDrop(instructionBlockModTreatment);
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(oFib1TableId));
        instructionBlockModTreatment.addInstruction(new OFInstructionBranch(3+10,new OFMatch20(FieldId.PACKET, (51*8+4), (4)),2));//IDP-flag=0x2
        instructionBlockModTreatment.addInstruction(new OFInstructionWriteMetadataFromPacket(MetadataType.PACKET_METADATA, 4*8, 92*8, 16*8));
        randomDrop(instructionBlockModTreatment);
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(oFib1TableId));
        randomDrop(instructionBlockModTreatment);
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(idResolutionTableId));

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        log.info("buildDefaultInstructionBlockForIra({}) end, blockFlowRule={}",deviceId,blockFlowRule.toString());
        return blockFlowRule;
    }

    private FlowRule buildTable14InstructionBlock(DeviceId deviceId,int gotoTableId) {

        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();
        randomDrop(instructionBlockModTreatment);
        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        return flowRule;

    }


    private FlowRule buildIraTableEntry(DeviceId deviceId, String flag, int tableId,boolean isDrop){
        //addIraTableEntry
        log.info("{} addIraEntry {} {} begin",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IRA_FLAG",FieldId.PACKET, (46*8 ), (8), flag, "FF");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = null;
        if(tableId == defaultTableId){
            flowModTreatment = new FlowModTreatment(buildIra00InstructionBlockForIraTable(deviceId).id().value());
        }else if(tableId == multiPathTableId){
            flowModTreatment = new FlowModTreatment(buildIra40InstructionBlockForIraTable(deviceId, tableId).id().value());
        }

        int rate = 0;

        if(isDrop){
            if(config.get(deviceId) != null){
                rate = config.get(deviceId).getRate();
            }

            flowModTreatment.setFlowmetadaLen(8);
            log.info("--------------------- len:{} -------------------",flowModTreatment.getFlowMetadataLen());
            flowModTreatment.putShort2FlowMetadata(0, (short)rate);
            flowModTreatment.putShort2FlowMetadata(2, (short)0);
            flowModTreatment.putByte2FlowMetadata(4, (byte)0);
        }

        enableBytesCount(flowModTreatment);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(iraTableId)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(BASE_PRIORITY)
                .makePermanent()
                .build();

        log.info("{} addIraEntry end",deviceId);
        return flowRule;
    }


    private FlowRule buildTable14Entry(DeviceId deviceId, int tableId,boolean isDrop){
        //addIraTableEntry
        log.info("{} buildTable14Entry {} {} begin",deviceId);

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("DST_IP",FieldId.PACKET, (24*8), (16*8), "00000000000000000000000000000000", "00000000000000000000000000000000");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        FlowModTreatment flowModTreatment = null;

        flowModTreatment = new FlowModTreatment(buildTable14InstructionBlock(deviceId, tableId).id().value());

        int rate = 0;

        if(isDrop){
            if(config.get(deviceId) != null){
                rate = config.get(deviceId).getRate();
            }
            log.info("--------------------- rate:{} -------------------",rate);

            flowModTreatment.setFlowmetadaLen(8);

            flowModTreatment.putShort2FlowMetadata(0, (short)rate);
            flowModTreatment.putShort2FlowMetadata(2, (short)0);
            flowModTreatment.putByte2FlowMetadata(4, (byte)0);
        }

        enableBytesCount(flowModTreatment);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(rflagDrop)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withPriority(BASE_PRIORITY)
                .makePermanent()
                .build();

        log.info("{} addIraEntry end",deviceId);
        return flowRule;
    }

    //---------------------------- DeviceFlowTableListener ------------------------
//    private class InternalDeviceFlowTableListener implements DeviceFlowTableListener {
//        @Override
//        public void event(DeviceFlowTableEvent event) {
//            executor.execute(() -> {
//                processDeviceFlowTableEvent(event);
//            });
//        }
//    }
//
//    private void processDeviceFlowTableEvent(DeviceFlowTableEvent event) {
//        DeviceId deviceId = event.subject();
//
//        log.debug("DeviceFlowTableEvent : event={},  event.type()={}.",event.subject(),event.type());
//
//        switch (event.type()) {
//            case ACTIVED:
//            {
//                NodeId master = mastershipService.getMasterFor(deviceId);
//
//                if(Objects.equals(local, master)) {
//                    initDevice(DeviceId deviceId);
//                }
//            }
//            break;
//
//            default:
//                break;
//        }
//    }

    //---------------------------------------------- DeviceListener ----------------------------------------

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
        if(!CheckDevice.checkPof(deviceId)){
            return;
        }


        if (!deviceService.isAvailable(deviceId)) {
            flowEntrySentCache.remove(deviceId);
        }
    }
//---------------------------------------------- FlowRuleListener ----------------------------------------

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


            log.info("init deviceId={}, event.type()={}, rule.type()={}.",deviceId,event.type(),rule.type());

            switch (event.type()) {
                case RULE_ADD_REQUESTED:
                {
                    if (CheckDevice.checkPof(deviceId)) {

                        NodeId master = mastershipService.getMasterFor(deviceId);
                        if (Objects.equals(local, master)) {
                            switch (rule.type()) {
                                case FlowRuleType.FLOW_MOD:
                                {

//                                    if(rule.tableId() == iraTableId){
//                                        initDevice(deviceId);
//                                    }
                                    if(rule.id().value() == buildIraTableEntry(deviceId, "40", multiPathTableId,true).id().value()){
                                        if(flowEntrySentCache.size(deviceId)==0){
                                            log.info("processFlowRuleEvent, addIraEntry.");
                                            initDevice(deviceId);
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
    }

    //---------------------------------- removeOldFlowRules ----------------------------------
    private void removeOldFlowRules(DeviceId deviceId) {

        try {
            Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);

            if((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
                for(FlowRule flowRule : entryRemoveSet) {
                    flowRuleService.removeFlowRules(flowRule);
                    log.info("removeOldFlowRules {} removeFlowRules {}!",deviceId,flowRule);
                }
            }

        }catch (Exception e) {
            log.error(e.getMessage(),e);
        }
    }

}

