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

package nnnmc.p4.controller.init;


import com.google.common.collect.Lists;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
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

import org.slf4j.LoggerFactory;

import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.onlab.util.Tools.groupedThreads;
//
import org.onlab.packet.*;

import org.osgi.service.component.ComponentContext;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;

import org.onosproject.mastership.MastershipService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.Device;

import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;

import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;

import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.InterfaceListener;

import org.onosproject.pipelines.basic.P4InfoConstants;
import java.util.Objects;

import nnnmc.p4.controller.util.CheckDevice;

/**
 * MyTunnel application which provides forwarding between each pair of hosts via
 * MyTunnel protocol as defined in mytunnel.p4.
 * <p>
 * The app works by listening for host events. Each time a new host is
 * discovered, it provisions a tunnel between that host and all the others.
 */
@Component(immediate = true)
public class P4InitApp {

    private static final String APP_NAME = "org.onosproject.p4.p4Init";


    private ApplicationId appId;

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

    // private InternalDeviceListener deviceListener = new InternalDeviceListener();
    private InternalInterfaceListener interfaceListener = new InternalInterfaceListener();
    // private InternalFlowRuleListener flowRuleListener = new InternalFlowRuleListener();
    private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
    private NodeId local;

    private static final int IPV4 = 0x0800;
    private static final int IPV6 = 0x86dd;
    private static final int ARP = 0x0806;
    private static final int VLAN = 0x8100;
    private static final int UDP = 0x11;
    private static final int OSPFv2 = 0x59;
    private static final int OSPFv3 = 0x59;
    private static final int ICMPv6 = 0x3A;
    private static final int ICMPv4 = 0x01;
    private static final int SEADP = 0x99;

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
    
    private static final byte[] IPV6_MASK = {(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
                                            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
                                            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff
                                            ,(byte)0xff,(byte)0xff,(byte)0xff,(byte)0xff};

    private static final int DEFAULT_PRIORITY = 1000;

    @Activate
    public void activate() {
        // Register app and event listeners.
    
        appId = coreService.registerApplication("org.onosproject.p4Init");
        local = clusterService.getLocalNode().id();

        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/p4/p4Init", "build-%d", log));

        // deviceService.addListener(deviceListener);
        deviceFlowTableService.addListener(deviceFlowTableListener);
        // flowRuleService.addListener(flowRuleListener);
        interfaceService.addListener(interfaceListener);

        for (Device device : deviceService.getAvailableDevices()) {
            if(CheckDevice.checkP4(device.id())) {
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) {

                    addFlowRules(deviceId);
                    log.info("init deviceId={}.",deviceId);
                }
            }
        }

        log.debug("activate");
    }

    @Deactivate
    public void deactivate() {


        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            NodeId master = mastershipService.getMasterFor(deviceId);

            if (Objects.equals(local, master)) {
               // 根据appId删除表项
               flowRuleService.removeFlowRulesById(appId);	
            }
        }

        interfaceService.removeListener(interfaceListener);
        // flowRuleService.removeListener(flowRuleListener);
        deviceFlowTableService.removeListener(deviceFlowTableListener);
        // deviceService.removeListener(deviceListener);

        executor.shutdown();
        log.debug("deactivate");
    }

    //=====================设备上线，组建准备就绪，下发表项=====================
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
        log.info("------------------------------DeviceFlowTableEvent : event={},  event.type()={}.",event.subject(),event.type());

        switch (event.type()) {
            case ACTIVED:
            {
                NodeId master = mastershipService.getMasterFor(deviceId);
                if(CheckDevice.checkP4(deviceId)) {
                    if(Objects.equals(local, master)) {
                        //TODO 下发表项
                        addFlowRules(deviceId);
                        log.info("-------------------------p4Init deviceId={}, init app.",deviceId);
                        
                    }
                }
            }
            break;

            default:
                break;
        }
    }

    //===================intfs变更 增删表项===========================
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
        if(!CheckDevice.checkP4(deviceId)){
            return;
        }
        log.info("--------------------------- processInterfaceEvent--------------------");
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


    //================================下发表项=========================
    private void addFlowRules(DeviceId deviceId) {
        buildFlowRules(deviceId).forEach(f -> flowRuleService.applyFlowRules(f));
    }

    private List<FlowRule> buildFlowRules(DeviceId deviceId) {
        List<FlowRule> flowRules = Lists.newArrayList();
        buildFilteringVlanEntries(deviceId, flowRules); //vlan_classifier
        buildFilteringFwdEntries(deviceId, flowRules); //fwd_classifier
        buildForwardingIpv4Entries(deviceId, flowRules); //ipv4_fwd
        buildForwardingIpv6Entries(deviceId, flowRules); //ipv6_fwd
        buildUdpEntries(deviceId, flowRules); //udp
        return flowRules;
    }

    private void buildFilteringVlanEntries(DeviceId deviceId, List<FlowRule> flowRules){

        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        for (Interface intf : intfs) {
            int inport = (int)intf.connectPoint().port().toLong();//获取inport
            log.info("{} buildFilteringVlanEntries inport = {}",deviceId,inport);
            if(!intf.vlan().equals(VlanId.NONE)){
                flowRules.add(addFilteringVlanEntry(deviceId,inport,intf.vlan().id()));
            }
        }
    }

    //portId和vlanId映射表
    private FlowRule addFilteringVlanEntry(DeviceId deviceId, int inport, int vlanId) { 
        // log.info("++++++++++++++++++buildPkinFlowRule on {} ", deviceId);

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
        .matchExact(P4InfoConstants.IG_PORT, inport)
        .matchExact(P4InfoConstants.VLAN_ID,vlanId); 

        PiAction.Builder piTableActionBuilder = PiAction.builder().withId(P4InfoConstants.FILTERING_PERMIT);

        FlowRule flowRule = DefaultFlowRule.builder()
        .forDevice(deviceId)
        .withPriority(DEFAULT_PRIORITY)
        .forTable(P4InfoConstants.INGRESS_VLAN_CLASSIFIER)
        .fromApp(appId)
        .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
        .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
        .makePermanent()
        .build();
        log.info("++++++++++++++++++buildPkinFlowRule cookie =  {} ", flowRule.id().value());
        log.info("addFilteringVlanEntry: {}", flowRule);
        return flowRule;
    }

    private void buildFilteringFwdEntries(DeviceId deviceId, List<FlowRule> flowRules){

        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        for (Interface intf : intfs) {
            int inport = (int)intf.connectPoint().port().toLong();//获取inport
            log.info("{} buildFilteringFwdEntries inport = {}",deviceId,inport);

            MacAddress localMac = intf.mac();//本机mac地址
            flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, inport, (short)0x01ff, localMac, IPV4)); //(vlan)+ipv4
            flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, inport, (short)0x01ff, localMac, IPV6)); //(vlan)+ipv6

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
                    //带vlan时，eth_type填field,不带vlan时，eth_type为eth_type
                    flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, inport, (short)0x01ff, mcastAddr, IPV6)); //全局地址组播
                    flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, inport, (short)0x01ff, mcastLocalLinkAddr, IPV6)); //本地链路地址组播
                }
            }
 
        }

       // 广播包
       flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, 0, (short)0x0000, MacAddress.BROADCAST, IPV4));

       //dhcp request
       flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, 0, (short)0x0000, MacAddress.valueOf(Ipv6mcast_mac), IPV6));

    }

    //portId/dmac/eth_type映射表
    private FlowRule addFilteringFwdEntry(DeviceId deviceId, int priority, int inport, short mask, MacAddress ethDst, int ethType) { 
        // log.info("++++++++++++++++++buildPkinFlowRule on {} ", deviceId);

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder();
        if(mask != 0){
            piCriterionBuilder.matchTernary(P4InfoConstants.IG_PORT, (short)inport, mask);
        }
        
        piCriterionBuilder
        .matchExact(P4InfoConstants.DMAC, ethDst.toBytes())
        .matchExact(P4InfoConstants.ETH_TYPE,(short)ethType); 

        PiAction.Builder piTableActionBuilder = PiAction.builder();

        piTableActionBuilder.withId(P4InfoConstants.FILTERING_PERMIT);

        FlowRule flowRule = DefaultFlowRule.builder()
        .forDevice(deviceId)
        .forTable(P4InfoConstants.INGRESS_FWD_CLASSIFIER)
        .fromApp(appId)
        .withPriority(priority)
        .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
        .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
        .makePermanent()
        .build();

        log.info("addFilteringFwdEntry: {}", flowRule);
        return flowRule;
    }
    //dst_addr/protocol
    private void buildForwardingIpv4Entries(DeviceId deviceId, List<FlowRule> flowRules){

        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
    	for (Interface intf : intfs) {
            log.debug("{} addIpv4TableEntries intf = {}",deviceId,intf);

    		List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
    		for (int i = 0; i < intfIpAddresses.size(); i++) {
    			IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();  //本机地址
    			if (ipAddress.isIp4()) {
                    flowRules.add(addForwardingIpv4Entry(deviceId, ipAddress.toIpPrefix().getIp4Prefix(), OSPFv2));
                    flowRules.add(addForwardingIpv4Entry(deviceId, ipAddress.toIpPrefix().getIp4Prefix(), ICMPv4));
    				flowRules.add(addForwardingIpv4Entry(deviceId, ipAddress.toIpPrefix().getIp4Prefix(), UDP));
    			}
    		}
    	}
    	//广播
        flowRules.add(addForwardingIpv4Entry(deviceId, Ip4Prefix.valueOf(IPv4Broadcast), UDP));
    	//特殊地址
        flowRules.add(addForwardingIpv4Entry(deviceId, Ip4Prefix.valueOf(OSPFv2_1), OSPFv2));
        flowRules.add(addForwardingIpv4Entry(deviceId, Ip4Prefix.valueOf(OSPFv2_2), OSPFv2));

    }

    private FlowRule addForwardingIpv4Entry(DeviceId deviceId, Ip4Prefix ip4Prefix, int protocol) { 
        // log.info("++++++++++++++++++buildPkinFlowRule on {} ", deviceId);

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
        .matchExact(P4InfoConstants.IPV4_DST_ADDR, ip4Prefix.address().toOctets())
        .matchExact(P4InfoConstants.IPV4_PROTOCOL, protocol); 

        PiAction.Builder piTableActionBuilder = PiAction.builder();
        if(protocol == OSPFv2 || protocol == ICMPv4){
            piTableActionBuilder.withId(P4InfoConstants.FORWARDING_PUNT_TO_CPU)
                                .withParameter(new PiActionParam(P4InfoConstants.AC_TABLE_ID, P4InfoConstants.IPV4_FWD));
        }else if(protocol == UDP){
            piTableActionBuilder.withId(P4InfoConstants.FORWARDING_PERMIT);
        }else{
            piTableActionBuilder.withId(P4InfoConstants.FORWARDING_PERMIT);
        }
        
        FlowRule flowRule = DefaultFlowRule.builder()
        .forDevice(deviceId)
        .forTable(P4InfoConstants.INGRESS_IPV4_FWD)
        .fromApp(appId)
        .withPriority(DEFAULT_PRIORITY)
        .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
        .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
        .makePermanent()
        .build();

        log.info("addForwardingIpv4Entry: {}", flowRule);
        return flowRule;
    }

    private void buildForwardingIpv6Entries(DeviceId deviceId, List<FlowRule> flowRules){
        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(deviceId);
        for (Interface intf : intfs) {
            log.debug("{} buildForwardingIpv6Entries intf = {}",deviceId,intf);
            byte[] linkLocalAddressArray = IPv6.getLinkLocalAddress(intf.mac().toBytes());
            IpAddress linkLocalAddress = IpAddress.valueOf(IpAddress.Version.INET6, linkLocalAddressArray);
            //本地链路地址
            flowRules.add(addForwardingIpv6Entry(deviceId, linkLocalAddress.toIpPrefix().getIp6Prefix(), OSPFv3));
            flowRules.add(addForwardingIpv6Entry(deviceId, linkLocalAddress.toIpPrefix().getIp6Prefix(), ICMPv6));
            flowRules.add(addForwardingIpv6Entry(deviceId, linkLocalAddress.toIpPrefix().getIp6Prefix(), UDP));

            //本机链路生成的组播ip
            byte[] localLinkIP = getMcastIP(linkLocalAddressArray);
            IpAddress localLinkMcastIP = IpAddress.valueOf(IpAddress.Version.INET6, localLinkIP);
            flowRules.add(addForwardingIpv6Entry(deviceId, localLinkMcastIP.toIpPrefix().getIp6Prefix(), ICMPv6));
            flowRules.add(addForwardingIpv6Entry(deviceId, localLinkMcastIP.toIpPrefix().getIp6Prefix(), UDP));

            List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
            for (int i = 0; i < intfIpAddresses.size(); i++) {
                IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
                if(ipAddress.isIp6()){
                    //全局地址
                    flowRules.add(addForwardingIpv6Entry(deviceId, ipAddress.toIpPrefix().getIp6Prefix(), OSPFv3));
                    flowRules.add(addForwardingIpv6Entry(deviceId, ipAddress.toIpPrefix().getIp6Prefix(), ICMPv6));
                    flowRules.add(addForwardingIpv6Entry(deviceId, ipAddress.toIpPrefix().getIp6Prefix(), UDP));

                    //全局地址生成的组播地址
                    byte[] addressArray = ipAddress.toOctets();
                    byte[] IP = getMcastIP(addressArray);
                    IpAddress mcastIP = IpAddress.valueOf(IpAddress.Version.INET6, IP);
                    flowRules.add(addForwardingIpv6Entry(deviceId, mcastIP.toIpPrefix().getIp6Prefix(), ICMPv6));
                    flowRules.add(addForwardingIpv6Entry(deviceId, mcastIP.toIpPrefix().getIp6Prefix(), UDP));
                }
            }
        }

        //dhcpv6 request
        flowRules.add(addForwardingIpv6Entry(deviceId, Ip6Prefix.valueOf(Ipv6mcast_ip), UDP));
        //特殊地址
        flowRules.add(addForwardingIpv6Entry(deviceId, Ip6Prefix.valueOf(OSPFv3_1), OSPFv3));
        flowRules.add(addForwardingIpv6Entry(deviceId, Ip6Prefix.valueOf(OSPFv3_2), OSPFv3));
        
        //dsp ip为ff02::2/128的icmpv6包，该ip代表网内所有router
        // flowRules.add(addForwardingIpv6Entry(deviceId, Ip6Prefix.valueOf(ICMPv6_MCAST_ROUTER), ICMPv6));
        flowRules.add(addForwardingIpv6Entry(deviceId, Ip6Prefix.valueOf(ICMPv6_MCAST_ROUTER), UDP));

        //匹配seadp
        flowRules.add(addForwardingIpv6Entry(deviceId, Ip6Prefix.valueOf(ICMPv6_MCAST_ROUTER), SEADP));
    }

    private FlowRule addForwardingIpv6Entry(DeviceId deviceId, Ip6Prefix ip6Prefix, int protocol) { 
        // log.info("++++++++++++++++++buildPkinFlowRule on {} ", deviceId);

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder();
        if(protocol != SEADP){
            piCriterionBuilder.matchTernary(P4InfoConstants.IPV6_DST_ADDR, ip6Prefix.address().toOctets(), IPV6_MASK);
        }

        piCriterionBuilder.matchExact(P4InfoConstants.IPV6_NEXT_HDR, protocol); 

        PiAction.Builder piTableActionBuilder = PiAction.builder();
        if(protocol == OSPFv3 || protocol == ICMPv6){
            piTableActionBuilder.withId(P4InfoConstants.FORWARDING_PUNT_TO_CPU)
            .withParameter(new PiActionParam(P4InfoConstants.AC_TABLE_ID, P4InfoConstants.IPV6_FWD));
        }else if(protocol == UDP){
            piTableActionBuilder.withId(P4InfoConstants.FORWARDING_PERMIT);
        }else if(protocol == SEADP){
            piTableActionBuilder.withId(P4InfoConstants.FORWARDING_PERMIT);
        }else{
            piTableActionBuilder.withId(P4InfoConstants.FORWARDING_DROP);
        }
        
        FlowRule flowRule = DefaultFlowRule.builder()
        .forDevice(deviceId)
        .forTable(P4InfoConstants.INGRESS_IPV6_FWD)
        .fromApp(appId)
        .withPriority(DEFAULT_PRIORITY)
        .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
        .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
        .makePermanent()
        .build();

        log.info("addForwardingIpv6Entry: {}", flowRule);
        return flowRule;
    }
    //udp
    private void buildUdpEntries(DeviceId deviceId, List<FlowRule> flowRules){
        flowRules.add(addUdpEntry(deviceId,547));
        flowRules.add(addUdpEntry(deviceId,67));
        // flowRules.add(addUdpEntry(deviceId,0xad9d));//组播
        // flowRules.add(addUdpEntry(deviceId,0xad9e));
        // flowRules.add(addUdpEntry(deviceId,0x2328));//移动
        // flowRules.add(addUdpEntry(deviceId,0x77FF));
        // flowRules.add(addUdpEntry(deviceId,0x07e4));
        // flowRules.add(addUdpEntry(deviceId,0x22b8));//缓存
        // flowRules.add(addUdpEntry(deviceId,0x07e5));//存储

    }

    private FlowRule addUdpEntry(DeviceId deviceId, int port) { 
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
        .withPriority(DEFAULT_PRIORITY)
        .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
        .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
        .makePermanent()
        .build();

        log.info("addUdpEntry: {}", flowRule);
        return flowRule;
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

    private void onInterfaceAddedOrRemoved(Interface intf,boolean isAdded){

        
		DeviceId deviceId=intf.connectPoint().deviceId();
		List<FlowRule> flowRules = Lists.newArrayList();

        int inport = (int)intf.connectPoint().port().toLong();//获取inport
        
        MacAddress localMac=intf.mac();//本机mac
        log.info("{} onInterfaceAddedOrRemoved isAdded = {}, inport = {}",deviceId,isAdded,inport); 
		//vlan_classifier
		{	if(!intf.vlan().equals(VlanId.NONE))
            {
                flowRules.add(addFilteringVlanEntry(deviceId, inport, intf.vlan().id()));
            }
        }
            

        //ethTypeTable
		{

            flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, inport, (short)0x01ff, localMac, IPV4)); //(vlan)+ipv4
            flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, inport, (short)0x01ff, localMac, IPV6)); //(vlan)+ipv6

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
                    //带vlan时，eth_type填field,不带vlan时，eth_type为eth_type
                    flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, inport, (short)0x01ff, mcastAddr, IPV6)); //全局地址组播
                    flowRules.add(addFilteringFwdEntry( deviceId, DEFAULT_PRIORITY, inport, (short)0x01ff, mcastLocalLinkAddr, IPV6)); //本地链路地址组播
                }
            }
 
        }

		
		//ipv4_fwd
		{
			List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
    		for (int i = 0; i < intfIpAddresses.size(); i++) {
    			IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();  //本机地址
    			if (ipAddress.isIp4()) {
                    flowRules.add(addForwardingIpv4Entry(deviceId, ipAddress.toIpPrefix().getIp4Prefix(), OSPFv2));
                    flowRules.add(addForwardingIpv4Entry(deviceId, ipAddress.toIpPrefix().getIp4Prefix(), ICMPv4));
    				flowRules.add(addForwardingIpv4Entry(deviceId, ipAddress.toIpPrefix().getIp4Prefix(), UDP));
    			}
    		}
			
		}
		
		//ipv6_fwd
		{
            byte[] linkLocalAddressArray = IPv6.getLinkLocalAddress(intf.mac().toBytes());
            IpAddress linkLocalAddress = IpAddress.valueOf(IpAddress.Version.INET6, linkLocalAddressArray);
            //本地链路地址
            flowRules.add(addForwardingIpv6Entry(deviceId, linkLocalAddress.toIpPrefix().getIp6Prefix(), OSPFv3));
            flowRules.add(addForwardingIpv6Entry(deviceId, linkLocalAddress.toIpPrefix().getIp6Prefix(), ICMPv6));
            flowRules.add(addForwardingIpv6Entry(deviceId, linkLocalAddress.toIpPrefix().getIp6Prefix(), UDP));

            //本机链路生成的组播ip
            byte[] localLinkIP = getMcastIP(linkLocalAddressArray);
            IpAddress localLinkMcastIP = IpAddress.valueOf(IpAddress.Version.INET6, localLinkIP);
            flowRules.add(addForwardingIpv6Entry(deviceId, localLinkMcastIP.toIpPrefix().getIp6Prefix(), ICMPv6));
            flowRules.add(addForwardingIpv6Entry(deviceId, localLinkMcastIP.toIpPrefix().getIp6Prefix(), UDP));

            List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
            for (int i = 0; i < intfIpAddresses.size(); i++) {
                IpAddress ipAddress = intfIpAddresses.get(i).ipAddress();
                if(ipAddress.isIp6()){
                    //全局地址
                    flowRules.add(addForwardingIpv6Entry(deviceId, ipAddress.toIpPrefix().getIp6Prefix(), OSPFv3));
                    flowRules.add(addForwardingIpv6Entry(deviceId, ipAddress.toIpPrefix().getIp6Prefix(), ICMPv6));
                    flowRules.add(addForwardingIpv6Entry(deviceId, ipAddress.toIpPrefix().getIp6Prefix(), UDP));

                    //全局地址生成的组播地址
                    byte[] addressArray = ipAddress.toOctets();
                    byte[] IP = getMcastIP(addressArray);
                    IpAddress mcastIP = IpAddress.valueOf(IpAddress.Version.INET6, IP);
                    flowRules.add(addForwardingIpv6Entry(deviceId, mcastIP.toIpPrefix().getIp6Prefix(), ICMPv6));
                    flowRules.add(addForwardingIpv6Entry(deviceId, mcastIP.toIpPrefix().getIp6Prefix(), UDP));
                }
            }
		}

        if(isAdded){
            flowRules.forEach(f -> flowRuleService.applyFlowRules(f));
        }else{
            flowRules.forEach(f -> flowRuleService.removeFlowRules(f));
        }
				
    }


}
