/*
 * Copyright 2014-present Open Networking Laboratory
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
package org.onosproject.provider.pof.device.impl;


import com.google.common.base.Strings;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import org.onlab.packet.ChassisId;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.util.HexString;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFMultipartReply;
import org.onosproject.floodlightpof.protocol.OFPhysicalPort;
import org.onosproject.floodlightpof.protocol.OFPortIpUpdate;
import org.onosproject.floodlightpof.protocol.OFPortStatus;
import org.onosproject.floodlightpof.protocol.OFType;
import org.onosproject.floodlightpof.protocol.statistics.OFPortStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.floodlightpof.protocol.statistics.OFStatisticsType;
import org.onosproject.floodlightpof.protocol.table.OFFlowTableResource;
import org.onosproject.net.AnnotationKeys;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DefaultAnnotations;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.MastershipRole;
import org.onosproject.net.Port;
import org.onosproject.net.PortNumber;
import org.onosproject.net.SparseAnnotations;
import org.onosproject.net.device.DefaultDeviceDescription;
import org.onosproject.net.device.DefaultPortDescription;
import org.onosproject.net.device.DefaultPortStatistics;
import org.onosproject.net.device.DeviceDescription;
import org.onosproject.net.device.DeviceProvider;
import org.onosproject.net.device.DeviceProviderRegistry;
import org.onosproject.net.device.DeviceProviderService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.device.PortDescription;
import org.onosproject.net.device.PortStatistics;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.provider.AbstractProvider;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.pof.controller.Dpid;
import org.onosproject.pof.controller.PofController;
import org.onosproject.pof.controller.PofEventListener;
import org.onosproject.pof.controller.PofSwitch;
import org.onosproject.pof.controller.PofSwitchListener;
import org.onosproject.pof.controller.RoleState;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.google.common.base.Strings.isNullOrEmpty;
import static org.onlab.util.Tools.get;
import static org.onosproject.net.DeviceId.deviceId;
import static org.onosproject.pof.controller.Dpid.dpid;
import static org.onosproject.pof.controller.Dpid.uri;
import static org.onosproject.provider.pof.device.impl.OsgiPropertyConstants.POLL_FREQ;
import static org.onosproject.provider.pof.device.impl.OsgiPropertyConstants.POLL_INTERVAL;
import static org.slf4j.LoggerFactory.getLogger;


/**
 * Provider which uses an pof controller to detect network
 * infrastructure devices.
 */
@Component(immediate = true,
		property = {
				POLL_FREQ + ":Integer=" + POLL_INTERVAL
		})
public class PofDeviceProvider extends AbstractProvider implements DeviceProvider {

    private static final Logger log = getLogger(PofDeviceProvider.class);

    //TODO consider renaming KBPS and MBPS (as they are used to convert by division)
    private static final long KBPS = 1_000;
    private static final long MBPS = 1_000 * 1_000;
//    private static final Frequency FREQ50 = Frequency.ofGHz(50);
//    private static final Frequency FREQ191_7 = Frequency.ofGHz(191_700);
//    private static final org.onlab.util.Frequency FREQ4_4 = org.onlab.util.Frequency.ofGHz(4_400);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceProviderRegistry providerRegistry;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PofController controller;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService cfgService;

  //todo wangyw
//    @Reference(cardinality = ReferenceCardinality.MANDATORY)
//    protected FlowTableStore tableStore;

//    edited by hdy
//    @Reference(cardinality = ReferenceCardinality.MANDATORY)
//    protected MastershipService mastershipService;
  //todo wangyw
//    @Reference(cardinality = ReferenceCardinality.MANDATORY)
//    protected FlowTableStore store;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
//    // edited by hdy
//    @Reference(cardinality = ReferenceCardinality.MANDATORY_UNARY)
//    protected MastershipService mastershipService;
//
//    @Reference(cardinality = ReferenceCardinality.MANDATORY_UNARY)
//    protected MastershipManager mastershipManager;
//
//    @Reference(cardinality = ReferenceCardinality.MANDATORY_UNARY)
//    protected MastershipStore store;
//
//    @Reference(cardinality = ReferenceCardinality.MANDATORY_UNARY)
//    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceAdminService interfaceAdminService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService applicationAlarmService;

    private int portStatsPollFrequency = POLL_INTERVAL;
    private DeviceProviderService providerService;

    private final InternalDeviceProvider listener = new InternalDeviceProvider();

    // TODO: We need to make the poll interval configurable.
//    static final int POLL_INTERVAL = 5;
   
//    private int portStatsPollFrequency = POLL_INTERVAL;

    private HashMap<Dpid, PortStatsCollector> collectors = Maps.newHashMap();

    /**
     * Creates an pof device provider.
     */
    public PofDeviceProvider() {
        super(new ProviderId("pof", "org.onosproject.provider.pof"));
    }

    @Activate
    public void activate(ComponentContext context) {
        cfgService.registerProperties(getClass());
        providerService = providerRegistry.register(this);
        controller.addListener(listener);
        controller.addEventListener(listener);
     
        connectInitialDevices();
        
        log.info("Started");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        cfgService.unregisterProperties(getClass(), false);
        listener.disable();
        controller.removeListener(listener);
        providerRegistry.unregister(this);
        collectors.values().forEach(PortStatsCollector::stop);
        collectors.clear();
        providerService = null;
        log.info("Stopped");
    }
    @Modified
    public void modified(ComponentContext context) {
        java.util.Dictionary<?, ?> properties = context.getProperties();
        int newPortStatsPollFrequency;
        try {
            String s = get(properties, POLL_FREQ);
            newPortStatsPollFrequency = isNullOrEmpty(s) ? portStatsPollFrequency : Integer.parseInt(s.trim());

        } catch (NumberFormatException | ClassCastException e) {
            newPortStatsPollFrequency = portStatsPollFrequency;
        }

        if (newPortStatsPollFrequency != portStatsPollFrequency) {
            portStatsPollFrequency = newPortStatsPollFrequency;
            collectors.values().forEach(psc -> psc.adjustPollInterval(portStatsPollFrequency));
        }

        log.info("Settings: portStatsPollFrequency={}", portStatsPollFrequency);
    }

    private void connectInitialDevices() {
        for (PofSwitch sw : controller.getSwitches()) {
            try {
                log.info("connectInitialDevices: {}", sw.getStringId());
                listener.switchAdded(new Dpid(sw.getId()));
            } catch (Exception e) {
                log.warn("Failed initially adding {} : {}", sw.getStringId(), e.getMessage());
                log.debug("Error details:", e);
                // disconnect to trigger switch-add later
                sw.disconnectSwitch();
            }
            PortStatsCollector psc = new PortStatsCollector(sw, portStatsPollFrequency);
            psc.start();
            collectors.put(new Dpid(sw.getId()), psc);
        }
    }

    @Override
    public boolean isReachable(DeviceId deviceId) {
    	Device device = deviceService.getDevice(deviceId);
        if (device == null) {
            return false;
        }
    	if(device.annotations().keys().contains(AnnotationKeys.OWNER) && device.annotations().value(AnnotationKeys.OWNER)!= null && device.annotations().value(AnnotationKeys.OWNER).equals("local")){
    		return true;
    	}else {
        	 PofSwitch sw = controller.getSwitch(dpid(deviceId.uri()));
             return sw != null && sw.isConnected();
        }
    }

    @Override
    public void triggerProbe(DeviceId deviceId) {
        log.info("Triggering probe on device {}", deviceId);

        final Dpid dpid = dpid(deviceId.uri());
        PofSwitch sw = controller.getSwitch(dpid);
        if (sw == null || !sw.isConnected()) {
            log.error("Failed to probe device {} on sw={}", deviceId, sw);
            providerService.deviceDisconnected(deviceId);
            return;
        } else {
            log.trace("Confirmed device {} connection", deviceId);
        }
        
    }

    @Override
    public void roleChanged(DeviceId deviceId, MastershipRole newRole) {
        switch (newRole) {
            case MASTER:
                controller.setRole(dpid(deviceId.uri()), RoleState.MASTER);
                break;
            case STANDBY:
                controller.setRole(dpid(deviceId.uri()), RoleState.EQUAL);
                break;
            case NONE:
                controller.setRole(dpid(deviceId.uri()), RoleState.SLAVE);
                break;
            default:
                log.error("Unknown Mastership state : {}", newRole);

        }
        log.debug("Accepting mastership role change to {} for device {}", newRole, deviceId);
    }

    @Override
    public void changePortState(DeviceId deviceId, PortNumber portNumber,
                                boolean enable) {
        final Dpid dpid = dpid(deviceId.uri());
        PofSwitch sw = controller.getSwitch(dpid);
        if (sw == null || !sw.isConnected()) {
            log.error("Failed to change portState on device {}", deviceId);
            return;
        }
        byte portEnable = 0;
        if (enable) {
            portEnable = 1;
        } else {
            portEnable = 0;
        }
        OFPhysicalPort port = sw.getPorts().get((int) portNumber.toLong());
        port.setOpenflowEnable(portEnable);

        log.info("port: " + port.toString());

        OFPortStatus msg = (OFPortStatus) sw.factory().getOFMessage(OFType.PORT_MOD);
        msg.setReason((byte) OFPortStatus.OFPortReason.OFPPR_MODIFY.ordinal());
        msg.setDesc(port);
        msg.setType(OFType.PORT_MOD);
        msg.setXid(1);
        msg.setLength((short) 136);
        log.info("msg: " + msg.toString());
        sw.sendMsg(msg);

    }
    
    @Override
    public void triggerDisconnect(DeviceId deviceId) {
        Dpid dpid = dpid(deviceId.uri());
        PofSwitch sw = controller.getSwitch(dpid);
        if (sw != null) {
        	log.debug("Forcing disconnect for device {}", deviceId);
            // TODO: Further consolidate clean-up on device disconnect
            listener.switchRemoved(dpid);
            sw.disconnectSwitch();
        }
    }
    
    private void pushPortMetrics(Dpid dpid, Collection<OFPhysicalPort> portStatsEntries) {
        DeviceId deviceId = deviceId(uri(dpid));
        Collection<PortStatistics> stats = buildPortStatistics(deviceId, portStatsEntries);
        providerService.updatePortStatistics(deviceId, stats);
    }

    private void pushPortStatisticsReply(Dpid dpid, Collection<OFPortStatisticsReply> portStats) {
        DeviceId deviceId = deviceId(uri(dpid));
        Collection<PortStatistics> stats = buildPortStatisticsByReply(deviceId, portStats);
        providerService.updatePortStatistics(deviceId, stats);
    }

    private Collection<PortStatistics> buildPortStatistics(DeviceId deviceId, Collection<OFPhysicalPort> entries) {
        HashSet<PortStatistics> stats = Sets.newHashSet();
        for (OFPhysicalPort entry : entries) {
            try {
                if (entry == null || entry.getPortId() == 0) {
                    return Collections.unmodifiableSet(stats);
                }
                DefaultPortStatistics.Builder builder = DefaultPortStatistics.builder();
                DefaultPortStatistics stat = builder.setDeviceId(deviceId)
                        .setPort(PortNumber.portNumber(entry.getPortId()))
                        .setPacketsReceived(0)
                        .setPacketsSent(0)
                        .setBytesReceived(0)
                        .setBytesSent(0)
                        .setPacketsRxDropped(0)
                        .setPacketsTxDropped(0)
                        .setPacketsRxErrors(0)
                        .setPacketsTxErrors(0)
                        .setDurationSec(0)
                        .setDurationNano(0)
//                  .setDurationSec(entry.getVersion() == OF_10 ? 0 : entry.getDurationSec())
//                  .setDurationNano(entry.getVersion() == OF_10 ? 0 : entry.getDurationNsec())
                        .build();

                stats.add(stat);
            } catch (Exception e) {
                log.warn("Unable to process port stats", e);
            }
        }
        return java.util.Collections.unmodifiableSet(stats);
    }

    private Collection<PortStatistics> buildPortStatisticsByReply(DeviceId deviceId, Collection<OFPortStatisticsReply> portStats) {
        HashSet<PortStatistics> stats = Sets.newHashSet();
        for (OFPortStatisticsReply entry : portStats) {
            try {
                if (entry == null) {
                    return Collections.unmodifiableSet(stats);
                }
                SparseAnnotations annotations = DefaultAnnotations.builder()
                        .set(AnnotationKeys.UP_BANDWIDTH, String.valueOf(entry.getUpBandWidth()))
                        .set(AnnotationKeys.DOWN_BANDWIDTH, String.valueOf(entry.getDownBandWidth()))
                        .set(AnnotationKeys.HIGH_REL_TX_PACKETS, String.valueOf(entry.getHighRelTransmitPackets().orElse(0L)))
                        .set(AnnotationKeys.HIGH_REL_RETX_PACKETS, String.valueOf(entry.getHighRelRetransmitPackets().orElse(0L)))
                        .build();

                DefaultPortStatistics.Builder builder = DefaultPortStatistics.builder();
                DefaultPortStatistics stat = builder.setDeviceId(deviceId)
                        .setPort(PortNumber.portNumber(entry.getPortNumber()))
                        .setPacketsReceived(entry.getreceivePackets())
                        .setPacketsSent(entry.getTransmitPackets())
                        .setBytesReceived(entry.getReceiveBytes())
                        .setBytesSent(entry.getTransmitBytes())
                        .setPacketsRxDropped(entry.getReceiveDropped())
                        .setPacketsTxDropped(entry.getTransmitDropped())
                        .setPacketsRxErrors(entry.getreceiveErrors())
                        .setPacketsTxErrors(entry.getTransmitErrors())
                        .setDurationSec(entry.getDurationSec())
                        .setDurationNano(entry.getDurationNsec())
                        .setAnnotations(annotations)
                        .build();

                stats.add(stat);
            } catch (Exception e) {
                log.warn("Unable to process port stats", e);
            }
        }
        return java.util.Collections.unmodifiableSet(stats);
    }

    private class InternalDeviceProvider implements PofSwitchListener, PofEventListener {

        private  HashMap<Dpid, List<OFPhysicalPort>>  portStatsReplies = new HashMap<>();
        private boolean isDisabled = false;

        @Override
        public void switchAdded(Dpid dpid) {
            if (providerService == null) {
                return;
            }
            DeviceId did = deviceId(uri(dpid));
            PofSwitch sw = controller.getSwitch(dpid);
            if (sw == null) {
                return;
            }

            ChassisId cId = new ChassisId(dpid.value());

            SparseAnnotations annotations = DefaultAnnotations.builder()
                    .set(AnnotationKeys.PROTOCOL, "POF")
                    .set(AnnotationKeys.CHANNEL_ID, sw.channelId())
                    .set(AnnotationKeys.MANAGEMENT_ADDRESS, sw.channelId().split(":")[0])
                    .build();

            DeviceDescription description =
                    new DefaultDeviceDescription(did.uri(), sw.deviceType(),
                            sw.manufacturerDescription(),
                            sw.hardwareDescription(),
                            sw.softwareDescription(),
                            sw.serialNumber(),
                            cId, annotations);
            //sw.handleRole();
            providerService.deviceConnected(did, description);
            
            providerService.updatePorts(did, buildPortDescriptions(sw));            
            
            pushPortMetrics(dpid, sw.getPorts().values());

            PortStatsCollector psc =
                    new PortStatsCollector(sw, portStatsPollFrequency);
            psc.start();
            collectors.put(dpid, psc);
            //设备上线时，如果isConfig为false，对比现在的mac和原来的mac，如果不一致再做更新
            //小节点在ip上报之后再填充ip
            for(OFPhysicalPort port : sw.getPorts().values()){
                Set<Interface> intfs = interfaceService.getInterfacesByPort(new ConnectPoint(did,PortNumber.portNumber(port.getPortId())));
                if(!intfs.isEmpty()){
                    Set<Interface> intfList = intfs.stream().filter(intf->(intf.isConfig()==false)).collect(Collectors.toSet());
                    if(!intfList.isEmpty()){
                        intfList.forEach(intf->{
                            if(!MacAddress.valueOf(port.getHardwareAddress()).equals(intf.mac())){
                                Interface uptIntf = new Interface(intf.name(), intf.connectPoint(),
                                        intf.ipAddressesList(),MacAddress.valueOf(port.getHardwareAddress()),intf.vlan(),intf.upBandwidth(),intf.downBandwidth(),intf.ispType(),false);
                                interfaceAdminService.add(uptIntf);
                            }
                        });
                    }
                }
            }

            //figure out race condition for collectors.remove() and collectors.put()
            if (controller.getSwitch(dpid) == null) {
                switchRemoved(dpid);
            }
        }

        @Override
        public void handleConnectionUp(Dpid dpid){

        }
        @Override
        public void switchRemoved(Dpid dpid) {
            if (providerService == null) {
                return;
            }
            DeviceId deviceId = deviceId(uri(dpid));
            providerService.deviceDisconnected(deviceId);

            PortStatsCollector collector = collectors.remove(dpid);
            if (collector != null) {
                collector.stop();
            }
            Device device = deviceService.getDevice(deviceId);
            if(device == null){
                return;
            }
            //小节点下线时,把intf里面的ip清空，防止再次上线时应用拿到错误的ip，大节点不做清空动作
            if (device.nodeType() == Device.NodeType.LITTLE_NODE) {
                log.info("deviceOffline,clear interface ipaddr,deviceId={}", deviceId);
                interfaceService.getInterfacesByDeviceId(deviceId).forEach(intf -> {
                    Interface uptIntf = new Interface(intf.name(), intf.connectPoint(),
                            null,intf.mac(),intf.vlan(),intf.upBandwidth(),intf.downBandwidth(),intf.ispType(),intf.isConfig());
                    interfaceAdminService.add(uptIntf);
                });
            }

          //todo wangyw
//            tableStore.removeSwitchStore(deviceId(uri(dpid)));
        }

        @Override
        public void switchChanged(Dpid dpid) {
            log.debug("switchChanged({})", dpid);
            if (providerService == null) {
                return;
            }
            DeviceId did = deviceId(uri(dpid));
            PofSwitch sw = controller.getSwitch(dpid);
            if (sw == null) {
                return;
            }
            final List<PortDescription> ports = buildPortDescriptions(sw);
            log.debug("switchChanged({}) {}", did, ports);
            providerService.updatePorts(did, ports);
        }

        @Override
        public void portChanged(Dpid dpid, OFPortStatus status) {
            log.debug("portChanged({},{})", dpid, status);
            PortDescription portDescription = buildPortDescription(status);
            providerService.portStatusChanged(deviceId(uri(dpid)), portDescription);
        }

        @Override
        public void setTableResource(Dpid dpid, OFFlowTableResource msg) {
        	//todo wangyw
//            log.info("setFlowTableNoBase for table Store with {}", dpid);
//            store.setFlowTableNoBase(deviceId(uri(dpid)), msg);
        }

        @Override
        public void receivedRoleReply(Dpid dpid, RoleState requested, RoleState response) {
            log.debug("receivedRoleReply({},{},{})", dpid, requested, response);
            MastershipRole request = roleOf(requested);
            MastershipRole reply = roleOf(response);
            providerService.receivedRoleReply(deviceId(uri(dpid)), request, reply);
        }

        /**
         * Translates a RoleState to the corresponding MastershipRole.
         *
         * @param response role state
         * @return a MastershipRole
         */
        private MastershipRole roleOf(RoleState response) {
            switch (response) {
                case MASTER:
                    return MastershipRole.MASTER;
                case EQUAL:
                    return MastershipRole.STANDBY;
                case SLAVE:
                    return MastershipRole.NONE;
                default:
                    log.warn("unknown role {}", response);
                    return null;
            }
        }

        /**
         * Builds a list of port descriptions for a given list of ports.
         *
         * @return list of portdescriptions
         */
        /*modified by hdy*/
        private List<PortDescription> buildPortDescriptions(PofSwitch sw) {
            final List<PortDescription> portDescs = new ArrayList<>(sw.getPorts().size());

/*            if (!((Device.Type.ROADM.equals(sw.deviceType())) ||
                    (Device.Type.OTN.equals(sw.deviceType())))) {
                  sw.getPorts().forEach(port -> portDescs.add(buildPortDescription(port.)));
            }
            deleted by hdy*/
            sw.getPorts().entrySet().forEach(port -> {
                portDescs.add(buildPortDescription(port.getValue()));
            });
            return portDescs;
        }

        /**
         * Creates an annotation for the port name if one is available.
         *
         * @param portName the port name
         * @param portMac the port mac
         * @param portState the port state
         * @return annotation containing the port name if one is found,
         *         null otherwise
         */
        private SparseAnnotations makePortAnnotation(String portName, String portMac,int portState) {
            SparseAnnotations annotations = null;
            String pName = Strings.emptyToNull(portName);
            String pMac = Strings.emptyToNull(portMac);
            if (portName != null) {
                annotations = DefaultAnnotations.builder()
                        .set(AnnotationKeys.PORT_NAME, pName)
                        .set(AnnotationKeys.PORT_MAC, pMac)
                        .set(AnnotationKeys.PORT_STATE, portState+"")
                        .build();
            }
            return annotations;
        }

        /**
         * Build a portDescription from a given Ethernet port description.
         *
         * @param port the port to build from.
         * @return portDescription for the port.
         */
        private PortDescription buildPortDescription(OFPhysicalPort port) {
            PortNumber portNo = PortNumber.portNumber(port.getPortId());
            boolean enabled =
                    !(port.getState() == OFPhysicalPort.OFPortState.OFPPS_LINK_DOWN.getValue())
                            && !(port.getConfig() == OFPhysicalPort.OFPortConfig.OFPPC_PORT_DOWN.getValue());
            Port.Type type = Port.Type.PACKET;
            byte [] hardwareAddress=port.getHardwareAddress();
            SparseAnnotations annotations = makePortAnnotation(port.getName(), HexString.toHexString(hardwareAddress),
                    port.getState());
//todo wangyw
            //            return new DefaultPortDescription(portNo, enabled, type, portSpeed(port), annotations);
            return DefaultPortDescription.builder()
                    .withPortNumber(portNo)
                    .isEnabled(enabled)
                    .type(type)
                    .portSpeed(portSpeed(port))
                    .annotations(annotations)
                    .build();
        }


        private PortDescription buildPortDescription(OFPortStatus status) {
            OFPhysicalPort port = status.getDesc();
            if (status.getReason() != OFPortStatus.OFPortReason.OFPPR_DELETE.ordinal()) {
                return buildPortDescription(port);
            } else {
                PortNumber portNo = PortNumber.portNumber(port.getPortId());
                Port.Type type = Port.Type.PACKET;
                byte [] hardwareAddress=port.getHardwareAddress();
                SparseAnnotations annotations = makePortAnnotation(port.getName(), HexString.toHexString(hardwareAddress), port.getState());
//                return new DefaultPortDescription(portNo, false, type, portSpeed(port), annotations);
                //todo wangyw
                return DefaultPortDescription.builder()
                        .withPortNumber(portNo)
                        .isEnabled(false)
                        .type(type)
                        .portSpeed(portSpeed(port))
                        .annotations(annotations)
                        .build();
            }
        }

        private long portSpeed(OFPhysicalPort port) {
            // Note: getCurrSpeed() returns a value in kbps (this also applies to OF_11 and OF_12)
            return port.getCurrentSpeed() / KBPS;
        }


        //wyw
        @Override
        public void handleMessage(Dpid dpid, OFMessage msg) {
            if (isDisabled) {
                return;
            }

            try {
                switch (msg.getType()) {
                    case MULTIPART_REPLY:
                        OFMultipartReply replies = (OFMultipartReply) msg;
                        List<OFStatistics> statistics = replies.getStatistics();
                        DeviceId did = DeviceId.deviceId(Dpid.uri(dpid));

                        if (replies.getStatisticType() == OFStatisticsType.PORT) {
                            Set<OFPortStatisticsReply> portStats = statistics.stream()
                                    .map(statistic -> (OFPortStatisticsReply)statistic)
                                    .collect(Collectors.toSet());
                            pushPortStatisticsReply(dpid, portStats);
                        }

                        break;
                    case PORT_IP_UPDATE:
                        log.info("PORT_IP_UPDATE,dpid={},msg={}", dpid, msg);
                        //只有小结点存在PORT_IP_UPDATE，且只能转换成一个intf，如果原来已经有了，则是intf_update.
                        DeviceId deviceId = DeviceId.deviceId(Dpid.uri(dpid));
                        OFPortIpUpdate updateMsg = (OFPortIpUpdate)msg;
                        log.info("PORT_IP_UPDATE,deviceId={},portId={},ipAddress={}", deviceId, updateMsg.getPortId(), updateMsg.getIpAddress());
                        Port port = deviceService.getPort(deviceId,PortNumber.portNumber(updateMsg.getPortId()));
                        MacAddress macAddr = MacAddress.valueOf(port.annotations().value(AnnotationKeys.PORT_MAC));

                        List<InterfaceIpAddress> ipAddresses = Lists.newArrayList();
                        InterfaceIpAddress ipAddress = new InterfaceIpAddress(updateMsg.getIpAddress(), IpPrefix.valueOf(updateMsg.getIpAddress(),128));
                        ipAddresses.add(ipAddress);
                        //修改IP，判断MAC是否一致，如不一致则告警
                        ConnectPoint connectPoint = new ConnectPoint(deviceId,PortNumber.portNumber(updateMsg.getPortId()));
                        Set<Interface> intfs = interfaceService.getInterfacesByPort(connectPoint);
                        Device device = deviceService.getDevice(deviceId);
                        if (intfs.size() == 1) {
                            Interface oldIntf = intfs.stream().findFirst().get();
//                            if (!oldIntf.mac().equals(MacAddress.NONE) && !oldIntf.mac().equals(macAddr)) {
//                                //MAC不一致,发送告警
//                                applicationAlarmService.sendAlarm(new AlarmInfo(CoreAlarmType.CTL_MAC_CONFLICT,
//                                        AlarmInfo.AlarmLevel.CRITICAL,
//                                        "mac not match,should be=" + macAddr + ",now=" + oldIntf.mac() + ",deviceId=" + deviceId));
//                            }
//                            if(oldIntf.isConfig()){
//                                macAddr = oldIntf.mac();
//                            }

                            Interface intf = new Interface(oldIntf.name(), connectPoint, ipAddresses, oldIntf.mac(),
                                    oldIntf.vlan(), oldIntf.upBandwidth(), oldIntf.downBandwidth(), oldIntf.ispType(),oldIntf.isConfig());
                            interfaceAdminService.add(intf);
                            log.warn("update interface ip,intf={}",intf);
                        } else if (intfs.isEmpty()) {

                            String name = "veth";
                            name += deviceService.getDevice(deviceId).chassisId().toString();

                            Interface intf = new Interface(name, new ConnectPoint(deviceId,PortNumber.portNumber(updateMsg.getPortId())),
                                    ipAddresses,macAddr,null,device.upBandwidth(),device.downBandwidth(),Device.ISPType.CHINA_TELECOM.typeCode(),false);

                            interfaceAdminService.add(intf);
                            log.warn("added new interface intf={}",intf);
                        }else {
                            log.warn("unsupported,interface`s size={},connectPoint={}",intfs.size(),connectPoint);
                        }
                        break;
                    case ERROR:
                        break;
                    default:
                        break;
                }
            } catch (IllegalStateException e) {
                // system is shutting down and the providerService is no longer
                // valid. Messages cannot be processed.
            }
        }

        private void disable() {
            isDisabled = true;
        }
    }


}
