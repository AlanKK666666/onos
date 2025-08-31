package nnnmc.seanet.controller.flowmodeTest;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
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

import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.edge.EdgePortService;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.floodlightpof.protocol.instruction.MetadataType;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetFieldFromMetadata;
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
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.net.PortNumber;
import org.onlab.packet.MacAddress;
import java.util.ArrayList;
import java.util.List;

import java.nio.ByteBuffer;
import java.util.Dictionary;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.onosproject.net.metadata.MetadataService;


@Component(immediate = true)
public class FlowmodeTestAPP{

    private final Logger log = LoggerFactory.getLogger(getClass());
    
    private static final int DISTRIBUTOR_TABLEID=0;
    private static final int DEFAULT_TABLE_SIZE = 65535;
    private static final int DEFAULT_PRIORITY=4000;
    private static final int OUTPUT_PRIORITY=5000;
    private List<MacAddress> maclist=new ArrayList<>();
    public static AtomicLong timeTotal = new AtomicLong(0);
    public static AtomicLong packetCount = new AtomicLong(0);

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
    protected MetadataService metadataService;

    
    @Reference(cardinality = ReferenceCardinality.MANDATORY)

    protected InterfaceService interfaceService;
    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
    }

    
    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }    
    
    
    private void createTable(DeviceId deviceId){
        log.info("createTable {} begin",deviceId);

        OFMatch20Selector selector = new OFMatch20Selector();
        selector.addOFMatch20(FieldId.PACKET, 0*8, 6*8);
        selector.addOFMatch20(FieldId.PACKET, 12*8, 2*8);


        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        trafficTreatmentBuilder.extension(new TableModTreatment(OFTableType.OF_MM_TABLE,DEFAULT_TABLE_SIZE,"FirstTable"),deviceId);
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder
               .forDevice(deviceId)
               .forTable(DISTRIBUTOR_TABLEID)
               .withSelector(trafficSelectorBuilder.build())
               .withTreatment(trafficTreatmentBuilder.build())                   
               .build();
        flowRuleService.applyFlowRules(flowRule);
    }

    private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment,deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .build();
        return blockFlowRule;
    }

    private void addPacketInFlowRule(DeviceId deviceId) {
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0), (6*8), "000000000000", "000000000000");
        selector.addOFMatchX("ETH_TYPE",FieldId.PACKET, (8*12), (8*2), "0800", "FFFF");
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);

        FlowModTreatment flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);


        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(DISTRIBUTOR_TABLEID)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .withPriority(DEFAULT_PRIORITY)
                .makePermanent()
                .makeStored(false)
                .build();
        flowRuleService.applyFlowRules(flowRule);
    }

    private FlowRule buildOutputInstructionBlock(DeviceId deviceId) {
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        // output
        try {
            // 从交换机port 1转出
            instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP,0,1));
            trafficTreatmentBuilder.extension(instructionBlockModTreatment,deviceId);

        } catch (Exception e) {
            log.info("BuildOutputInstructionBlock Faild");
        }



        FlowRule blockFlowRule = new PofFlowRuleBuilder()
                .forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build())
                .makeStored(false)
                .build();

        return blockFlowRule;
    }

    private void addOutPutFlowRule(DeviceId deviceId,MacAddress mac) {
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();

        //selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), "000000000000", "000000000000");
        //log.info("mac.toStringNoColon()   "+mac.toStringNoColon());
        selector.addOFMatchX("ETH_DST",FieldId.PACKET, (0*8), (6*8), mac.toStringNoColon(), "FFFFFFFFFFFF");
        selector.addOFMatchX("ETH_TYPE",FieldId.PACKET, (8*12), (8*2), "0000", "0000");
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
        trafficSelectorBuilder.extension(selector,deviceId);
        FlowModTreatment flowModTreatment = new FlowModTreatment(buildOutputInstructionBlock(deviceId).id().value());

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        trafficTreatmentBuilder.extension(flowModTreatment,deviceId);


        FlowRule flowRule = new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(DISTRIBUTOR_TABLEID)
                .withSelector(trafficSelectorBuilder.build())
                .withTreatment(trafficTreatmentBuilder.build())
                .withPriority(OUTPUT_PRIORITY)
                .makePermanent()
                .makeStored(false)
                .build();

        flowRuleService.applyFlowRules(flowRule);
    }

    protected ApplicationId appId;
    private NodeId local;
    @Activate
    public void activate(ComponentContext context) {
        timeTotal = new AtomicLong(0);
        packetCount = new AtomicLong(0);
        appId = coreService.registerApplication("org.onosproject.performanceTest");
        local = clusterService.getLocalNode().id();
        modified(context);								       
      //Send flow tables to the switches that have been connected		
        for (Device device : deviceService.getAvailableDevices()) {
            if(device.id().toString().startsWith("pof")) {
                DeviceId deviceId = device.id();           
                NodeId master = mastershipService.getMasterFor(deviceId);
                byte[] metadata= new byte[]{(byte)0x01,(byte)0x02,(byte)0x03,(byte)0x04};
                metadataService.applyMetadata(deviceId,2,metadata);
                if (Objects.equals(local, master)) {
                    createTable(deviceId);
                    flowRuleService.applyFlowRules(buildPacketInInstructionBlock(deviceId));
                    flowRuleService.applyFlowRules(buildOutputInstructionBlock(deviceId));
                    try {
                         Thread.sleep(1000);
                    } catch (InterruptedException e) {
                         e.printStackTrace(); 
                    }
                    //flowRuleService.removeFlowRules(flowRules);
                    addPacketInFlowRule(deviceId);
                }  
            }
        }
        packetService.addProcessor(processor, PacketProcessor.director(100));
        
        log.info("activate");
    }


    @Deactivate
    public void deactivate(ComponentContext context) {

        packetService.removeProcessor(processor);
        log.info("deactivate,averageTime = " + (timeTotal.get()*1.0D/1000D*1000D*packetCount.get()) + "s");
    }


    private InternalPacketProcessor processor = new InternalPacketProcessor();
    private class InternalPacketProcessor implements PacketProcessor {
        @Override
        public void process(PacketContext context) {
            long firstTime=System.currentTimeMillis();


            InboundPacket pkt = context.inPacket();
            MacAddress mac = pkt.parsed().getDestinationMAC();
            //log.info("MAC "+mac);
            ConnectPoint ingressPort = pkt.receivedFrom();
            DeviceId deviceId = ingressPort.deviceId();
            // TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
            // // PacketOut从交换机port 1 转出
            // builder.setOutput(PortNumber.portNumber((long)1));
            // packetService.emit(new DefaultOutboundPacket(deviceId, builder.build(), pkt.unparsed()));
            if(!maclist.contains(mac)) {
                maclist.add(mac);
                addOutPutFlowRule(deviceId,mac);
                timeTotal.addAndGet(System.currentTimeMillis()-firstTime);
                packetCount.incrementAndGet();
            }

        }
        
    }

}