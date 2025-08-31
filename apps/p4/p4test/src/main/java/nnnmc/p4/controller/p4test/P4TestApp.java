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

package org.onosproject.p4.p4test;

import com.google.common.collect.Lists;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.onlab.packet.IpAddress;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;

import org.onosproject.net.PortNumber;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.criteria.PiCriterion;

import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiActionParamId;
import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.model.PiTableId;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;

import org.slf4j.Logger;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.slf4j.LoggerFactory.getLogger;

import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.onlab.util.Tools.groupedThreads;

import org.onosproject.net.packet.PacketService;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.ConnectPoint;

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
import com.google.common.collect.ImmutableList;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.TimerTask;
import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import java.util.Random;
import org.onlab.packet.MacAddress;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicInteger;

import org.onosproject.net.Device;
import org.osgi.service.component.ComponentContext;
import static org.onosproject.p4.p4test.OsgiPropertyConstants.recordFlowRulesEnabled;
import static org.onosproject.p4.p4test.OsgiPropertyConstants.RECORD_FLOWRULES_ENABLED_DEFAULT_VALUE;

import java.util.Objects;

import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import static com.google.common.base.Strings.isNullOrEmpty;
import java.util.Dictionary;

/**
 * MyTunnel application which provides forwarding between each pair of hosts via
 * MyTunnel protocol as defined in mytunnel.p4.
 * <p>
 * The app works by listening for host events. Each time a new host is
 * discovered, it provisions a tunnel between that host and all the others.
 */
@Component(immediate = true, property = { 
    recordFlowRulesEnabled + ":Boolean=" + RECORD_FLOWRULES_ENABLED_DEFAULT_VALUE
    })
public class P4TestApp {

    private static final String APP_NAME = "org.onosproject.p4.p4test";

    // Default priority used for flow rules installed by this app.
    private static final int FLOW_RULE_PRIORITY = 100;

    private ApplicationId appId;

    private static final Logger log = getLogger(P4TestApp.class);

    private InternalPacketProcessor processor;

    //--------------------------------------------------------------------------
    // ONOS core services needed by this application.
    //--------------------------------------------------------------------------

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    private CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected GroupService groupService;

    private DeviceListener deviceListener;
    private ExecutorService deviceExecutor;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    //--------------------------------------------------------------------------
    
    protected boolean recordFlowRulesEnabled = RECORD_FLOWRULES_ENABLED_DEFAULT_VALUE;


    //--------------------------------------------------------------------------
    private int last_count;
    private int current_count;
    private int current_flowmod;
    private int last_flow_count;
    private  ScheduledExecutorService executor;

    private  TimerTask getCount  = new getCount();

    private AtomicLong num = new AtomicLong(0);

    class getCount extends TimerTask {	
		public getCount() {};
        @Override
        public void run() {
        	getRate();		
        }
	}

    private void getRate() {
        log.info("------------------------ pkin rate = {} -----------------------",(current_count - last_count)/5);
        
        if(recordFlowRulesEnabled){
            log.info("------------------------ flow_mod rate = {} -----------------------",(current_flowmod - last_flow_count)/5);
            last_flow_count = current_flowmod;
        }
        last_count = current_count;

    }



    private static final GroupId GROUP_ID = GroupId.valueOf(511);

    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        String enabledString = Tools.get(properties, "recordFlowRulesEnabled");
        recordFlowRulesEnabled = isNullOrEmpty(enabledString) || Boolean.parseBoolean(enabledString.trim());
    
   }
   
   @Modified
   public void modified(ComponentContext context) {
       readComponentConfiguration(context);
   }  


    @Activate
    public void activate(ComponentContext context) {
        // Register app and event listeners.
        log.info("Starting...");
        appId = coreService.registerApplication(APP_NAME);
        deviceListener = new InternalDeviceListener();
        deviceExecutor = Executors.newSingleThreadExecutor(groupedThreads(
                "p4-device-event", "%d", log));
        deviceService.addListener(deviceListener);

        componentConfigService.registerProperties(getClass());
        modified(context);	

        processor = new InternalPacketProcessor();
        packetService.addProcessor(processor, PacketProcessor.director(100));

        last_count = 0;
        current_count = 0;
        
        for (Device device : deviceService.getAvailableDevices()) {
            if(device.id().toString().startsWith("device")) {
                DeviceId deviceId = device.id();
                // NodeId master = mastershipService.getMasterFor(deviceId);
                // if (Objects.equals(local, master)) {

                    log.info("++++++++++++++++++++++ addGroup +++++++++++++++++");

                    addGroup(deviceId);

                // }
            }
        }

        executor = newSingleThreadScheduledExecutor();
        executor.scheduleAtFixedRate(getCount, 0,5L, TimeUnit.SECONDS);

        log.info("STARTED", appId.id());
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        // Remove listeners and clean-up flow rules.
        log.info("Stopping...");
        deviceService.removeListener(deviceListener);
        deviceExecutor.shutdown();

        packetService.removeProcessor(processor);

        componentConfigService.unregisterProperties(getClass(), false);
        
        last_count = 0;
        current_count = 0;
        current_flowmod = 0;
        last_flow_count = 0;
        log.info("STOPPED");
    }

    private class InternalPacketProcessor implements PacketProcessor {
        @Override
        public void process(PacketContext context) {
            
            //testpkout
        	InboundPacket pkt = context.inPacket();         
        	ConnectPoint ingressPort = pkt.receivedFrom();         
            DeviceId deviceId = ingressPort.deviceId();
            // log.info("++++++++++++++++ emit pkout to port: {} +++++++++++++",ingressPort.port().toLong());
	    	// packetService.emit(new DefaultOutboundPacket( deviceId,
            //     DefaultTrafficTreatment.builder().setOutputByIngress().build(), 
            //     pkt.unparsed())
            // ); 
            current_count ++;
            packetService.emit(new DefaultOutboundPacket( deviceId,
                    DefaultTrafficTreatment.builder().setOutput(ingressPort.port()).build(),
                    pkt.unparsed())
            );   
            if(recordFlowRulesEnabled){          
                addFlowRule(deviceId,current_flowmod);
                
            }     
            
        }          
    }

    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
            // Provision all tables on device.
            log.info("Processing device event {}", event);
            deviceExecutor.submit(() -> {
                switch (event.type()) {
                    case DEVICE_ADDED:
                    case DEVICE_AVAILABILITY_CHANGED:
                        DeviceId deviceId = event.subject().id();
                        if (deviceId.toString().startsWith("device")) {
                            if (deviceService.isAvailable(deviceId)) {
                               
                                log.info("++++++++++++++++++++++ addGroup +++++++++++++++++");
                                // addFlowRules(deviceId);
                                addGroup(deviceId);
                               
                            }
                        }
                        break;
                    default:
                        break;
                }
            });
        }

        @Override
        public boolean isRelevant(DeviceEvent event) {
            return event.type() == DeviceEvent.Type.DEVICE_ADDED ||
                    event.type() == DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED;
        }
    }


    private void addGroup(DeviceId deviceId) {    
        GroupBucket bucket1 = DefaultGroupBucket.createAllGroupBucket(
            DefaultTrafficTreatment.builder()
                    .setOutput(22,PortNumber.portNumber(1))
                    .build()
        );
        GroupBucket bucket2 = DefaultGroupBucket.createAllGroupBucket(
            DefaultTrafficTreatment.builder()
                    .setOutput(33,PortNumber.portNumber(3))
                    .build()
        );
        GroupBucket bucket3 = DefaultGroupBucket.createAllGroupBucket(
            DefaultTrafficTreatment.builder()
                    .setOutput(33,PortNumber.portNumber(1))
                    .build()
        );
        GroupBucket bucket4 = DefaultGroupBucket.createAllGroupBucket(
            DefaultTrafficTreatment.builder()
                    .setOutput(22,PortNumber.portNumber(3))
                    .build()
        );
        
        GroupBuckets buckets = new GroupBuckets(ImmutableList.of(bucket1, bucket2, bucket3, bucket4));
        GroupKey key = new DefaultGroupKey(String.valueOf(GROUP_ID.id()).getBytes());

        GroupDescription groupDesc = new DefaultGroupDescription(
        deviceId, GroupDescription.Type.ALL, buckets, 
        key, GROUP_ID.id(), appId);
        groupService.addBucketsToGroup(deviceId, key, buckets, key, appId);
        groupService.addGroup(groupDesc);
    }
    
    private void  addFlowRule(DeviceId deviceId,int i){
             byte[] type = {(byte)0xbf,(byte)0x01};
        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
        .matchExact( PiMatchFieldId.of("ipv4.dst_addr"), i)
        .matchExact( PiMatchFieldId.of("ipv4.protocol"), 1); 
       
        PiAction.Builder piTableActionBuilder = PiAction.builder()
        .withId(PiActionId.of("SwitchIngress.forwarding.skip_l4"));

        FlowRule flowRule = DefaultFlowRule.builder()
        .forDevice(deviceId)
        .forTable(PiTableId.of("SwitchIngress.forwarding.ipv4_fwd"))
        .fromApp(appId)
        .withPriority(FLOW_RULE_PRIORITY)
        .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
        .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
        .makePermanent()
        .build();

        current_flowmod ++;
        flowRuleService.applyFlowRules(flowRule);
    }

    // private void addFlowRules(DeviceId deviceId) {
    //     buildFlowRules(deviceId).forEach(f -> flowRuleService.applyFlowRules(f));
    //     // log.info("++++++++++++++++++Add addFlowRules on {} ", deviceId);
    // }

    // private List<FlowRule> buildFlowRules(DeviceId deviceId) {
    //     List<FlowRule> flowRules = Lists.newArrayList();
    //     flowRules.add(buildPkinFlowRule(deviceId));
    //     // flowRules.add(buildPkoutFlowRule(deviceId));
    //     // flowRules.add(buildMirrorFlowRule(deviceId));
        
    //     return flowRules;
    // }

    // private FlowRule buildPkinFlowRule(DeviceId deviceId) { 
    //     // log.info("++++++++++++++++++buildPkinFlowRule on {} ", deviceId);
    //     byte[] type = {(byte)0x08,(byte)0x06};
    //     PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
    //     .matchExact( PiMatchFieldId.of("hdr.ethernet.ether_type"), type); 

    //     PiAction.Builder piTableActionBuilder = PiAction.builder()
    //     .withId(PiActionId.of("SwitchIngress.do_pktin"));

    //     FlowRule flowRule = DefaultFlowRule.builder()
    //     .forDevice(deviceId)
    //     .forTable(PiTableId.of("SwitchIngress.forward"))
    //     .fromApp(appId)
    //     .withPriority(FLOW_RULE_PRIORITY)
    //     .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
    //     .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
    //     .makePermanent()
    //     .build();

    //     log.debug("buildPkinFlowRule: {}", flowRule);
    //     return flowRule;
    // }

    // private FlowRule buildPkoutFlowRule(DeviceId deviceId) { 
    //     // log.info("++++++++++++++++++buildPkoutFlowRule on {} ", deviceId);
    //     byte[] type = {(byte)0xbf,(byte)0x01};
    //     PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
    //     .matchExact( PiMatchFieldId.of("hdr.ethernet.ether_type"), type); 
       
    //     PiAction.Builder piTableActionBuilder = PiAction.builder()
    //     .withId(PiActionId.of("SwitchIngress.direct_output"))
    //     .withParameter(new PiActionParam(PiActionParamId.of("port"), 56));

    //     FlowRule flowRule = DefaultFlowRule.builder()
    //     .forDevice(deviceId)
    //     .forTable(PiTableId.of("SwitchIngress.forward"))
    //     .fromApp(appId)
    //     .withPriority(FLOW_RULE_PRIORITY)
    //     .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
    //     .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
    //     .makePermanent()
    //     .build();

    //     log.debug("buildPkoutFlowRule: {}", flowRule);
    //     return flowRule;
    // }
}
