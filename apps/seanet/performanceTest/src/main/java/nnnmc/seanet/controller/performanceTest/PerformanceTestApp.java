package nnnmc.seanet.controller.performanceTest;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.MacAddress;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.osgi.service.component.ComponentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Sets;
import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficSelector;

import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;

import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;

import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.InterfaceService;

import static com.google.common.base.Strings.isNullOrEmpty;
import static nnnmc.seanet.controller.performanceTest.OsgiPropertyConstants.RECORD_FLOWRULES_ENABLED_DEFAULT_VALUE;
import static nnnmc.seanet.controller.performanceTest.OsgiPropertyConstants.recordFlowRulesEnabled;
import static nnnmc.seanet.controller.performanceTest.OsgiPropertyConstants.NUMBER_OF_FLOWRULES_DEFAULT_VALUE;
import static nnnmc.seanet.controller.performanceTest.OsgiPropertyConstants.numberOfFlowRules;

import java.util.Dictionary;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;


@Component(immediate = true, property = {
        recordFlowRulesEnabled + ":Boolean=" + RECORD_FLOWRULES_ENABLED_DEFAULT_VALUE,
        numberOfFlowRules + ":Integer=" + NUMBER_OF_FLOWRULES_DEFAULT_VALUE
})
public class PerformanceTestApp{

    private final Logger log = LoggerFactory.getLogger(getClass());

    private static final int distributorTableId=0;
    private static final int DEFAULT_TABLE_SIZE=64;
    private static final int DEFAULT_PRIORITY=4000;

    private Set<MacAddress> hostMacSet = Sets.newConcurrentHashSet();

    protected boolean recordFlowRulesEnabled = RECORD_FLOWRULES_ENABLED_DEFAULT_VALUE;
    protected int numberOfFlowRules = NUMBER_OF_FLOWRULES_DEFAULT_VALUE;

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
    protected PacketService packetService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;


    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        String enabledString = Tools.get(properties, "recordFlowRulesEnabled");
        recordFlowRulesEnabled = isNullOrEmpty(enabledString) || Boolean.parseBoolean(enabledString.trim());
        numberOfFlowRules = Tools.getIntegerProperty(properties, "numberOfFlowRules", NUMBER_OF_FLOWRULES_DEFAULT_VALUE);
    }

    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }


    private void createTable(DeviceId deviceId){
        log.info("createTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 0*8, 6*8);

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        trafficTreatmentBuilder.extension(new TableModTreatment(OFTableType.OF_MM_TABLE, DEFAULT_TABLE_SIZE, 32, "FirstTable"),deviceId);

        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder
                .forDevice(deviceId)
                .forTable(distributorTableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .build();

        flowRuleService.applyFlowRules(flowRule);
        log.info("createTable {} end",deviceId);
    }


    private FlowRule buildOutputInstructionBlock(DeviceId deviceId) {

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        // output
        instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, new OFMatch20(FieldId.FLOW_METADATA, (0*8), (4*8))));

        trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .makeStored(false)
                .build();

        return blockFlowRule;

    }


    protected ApplicationId appId;
    private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
    private NodeId local;


    @Activate
    public void activate(ComponentContext context) {
        appId = coreService.registerApplication("org.onosproject.performanceTest");
        local = clusterService.getLocalNode().id();

        hostMacSet.clear();

        deviceFlowTableService.addListener(deviceFlowTableListener);
        componentConfigService.registerProperties(getClass());
        modified(context);

        //Send flow tables to the switches that have been connected
        for (Device device : deviceService.getAvailableDevices()) {
            if(device.id().toString().startsWith("pof")) {
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);
                if (Objects.equals(local, master)) {
                    createTable(deviceId);
                    flowRuleService.applyFlowRules(buildOutputInstructionBlock(deviceId));

                    //测试最大支持流表数量
                    if(recordFlowRulesEnabled) {
                        for(int i=0; i<numberOfFlowRules; i++) {
                            addOutPutFlowRule(deviceId,true,i);
                        }
                    }

                }
            }
        }

        packetService.addProcessor(processor, PacketProcessor.director(100));

        log.info("activate");
    }


    @Deactivate
    public void deactivate(ComponentContext context) {

        packetService.removeProcessor(processor);
        componentConfigService.unregisterProperties(getClass(), false);
        deviceFlowTableService.removeListener(deviceFlowTableListener);

        log.info("deactivate");
    }


    private class InternalDeviceFlowTableListener implements DeviceFlowTableListener {
        @Override
        public void event(DeviceFlowTableEvent event) {
            DeviceId deviceId = event.subject();
            log.info("DeviceFlowTableEvent : event={},  event.type()={}.",event.subject(),event.type());

            switch (event.type()) {
                case ACTIVED:
                {
                    NodeId master = mastershipService.getMasterFor(deviceId);
                    if(deviceId.toString().startsWith("pof")) {

                        if(Objects.equals(local, master)) {
                            createTable(deviceId);
                            flowRuleService.applyFlowRules(buildOutputInstructionBlock(deviceId));

                            //测试最大支持流表数量
                            if(recordFlowRulesEnabled) {
                                for(int i=0; i<numberOfFlowRules; i++) {
                                    addOutPutFlowRule(deviceId,true,i);
                                }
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


    private InternalPacketProcessor processor = new InternalPacketProcessor();
    private class InternalPacketProcessor implements PacketProcessor {
        @Override
        public void process(PacketContext context) {
            InboundPacket pkt = context.inPacket();
            ConnectPoint ingressPort = pkt.receivedFrom();
            DeviceId deviceId = ingressPort.deviceId();
            Ethernet ether = pkt.parsed();

            if(!recordFlowRulesEnabled) {
                if(ether.getEtherType() == Ethernet.TYPE_ARP) {
                    ARP arp = (ARP) ether.getPayload();
                    switch (arp.getOpCode()) {
                        case ARP.OP_REQUEST:
                            //pkt-out
                            log.debug("process packetOut");
                            flood(pkt);
                            break;

                        case ARP.OP_REPLY:
                            //flow-mod
                            log.debug("process flowMod");
                            addOutPutFlowRule(deviceId,false,DEFAULT_PRIORITY);
                            break;

                        default:
                            break;
                    }
                }
            }

        }

    }


    private void flood(InboundPacket pkt) {

        ConnectPoint ingressPort = pkt.receivedFrom();
        DeviceId deviceId = ingressPort.deviceId();

        deviceService.getPorts(deviceId).forEach(port -> {
            if(!port.number().equals(ingressPort.port())) {
                TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
                builder.setOutput(port.number());
                packetService.emit(new DefaultOutboundPacket(deviceId, builder.build(), pkt.unparsed()));
            }
        });
    }


    private void addOutPutFlowRule(DeviceId deviceId,boolean isStored,int priority) {

        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        MacAddress mac = MacAddress.valueOf(getRandomMac());

        if(hostMacSet.isEmpty()) {
            hostMacSet.add(mac);
        }else {
            while(hostMacSet.contains(mac)) {
                mac = MacAddress.valueOf(getRandomMac());
            }

            hostMacSet.add(mac);
        }

        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), mac.toStringNoColon(), "FFFFFFFFFFFF");

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        FlowModTreatment flowModTreatment = new FlowModTreatment(buildOutputInstructionBlock(deviceId).id().value());
        flowModTreatment.setFlowmetadaLen(32);
        //output 0-3
        flowModTreatment.putInt2FlowMetadata(0, (int)1);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(distributorTableId)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .withPriority(priority)
                .makePermanent()
                .makeStored(isStored)
                .build();

        flowRuleService.applyFlowRules(flowRule);
    }

    public static String getRandomMac() {
        StringBuffer sb = new StringBuffer();
        Random random = new Random();
        for(int i = 0; i < 6; i++) {
            sb.append(String.format("%02x", random.nextInt(0xff)));
            if(i != 5) {
                sb.append(':');
            }
        }
        return sb.toString();
    }
}
