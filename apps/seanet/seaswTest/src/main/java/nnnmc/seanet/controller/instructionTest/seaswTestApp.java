package nnnmc.seanet.controller.seaswTest;

import java.lang.Thread;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;

import org.onlab.packet.ARP;
import org.onlab.packet.Ethernet;
import org.onlab.packet.MacAddress;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;

import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.protocol.action.OFAction;
import org.onosproject.floodlightpof.protocol.action.OFActionOutput;

import org.onosproject.floodlightpof.protocol.table.OFFlowTable;
import org.onosproject.floodlightpof.protocol.table.OFTableMod.OFTableModCmd;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.osgi.service.component.ComponentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;

import org.onosproject.pof.InstructionTreatment;

import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.AbstractExtension;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleProgrammable;
import org.onosproject.net.flow.FlowRuleProvider;
import org.onosproject.net.flow.FlowRuleService;

import org.onosproject.net.flow.FlowRuleOperations; //add for flow modify

import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.Criteria;
import org.onosproject.net.flow.criteria.Criterion;

import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.intent.IntentException;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;

import org.onosproject.floodlightpof.protocol.OFAsmMod;
import org.onosproject.floodlightpof.protocol.OFFlowMod;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.AsmTreatment;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockMod;
import org.onosproject.pof.DefaultPofInstructions;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Component(immediate = true, enabled = true)
public class seaswTestApp {

    private final Logger log = LoggerFactory.getLogger(getClass());

    private static final int distributorTableId = 0;
    private static final int DEFAULT_TABLE_SIZE = 65536;
    private static final int DEFAULT_PRIORITY = 40200;
    private static final int MOBILE_PRIORITY = 50200;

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

    private static final boolean INSTALL_FORCE = true;
    protected int DEFAULT_GOTO_TABLE_BASE_ID = 32;
    protected int defaultPriority = 40200;
    protected int lowPriority = 5000;

    protected ApplicationId appId;

    private InternalDeviceListener deviceListener = new InternalDeviceListener();
    private InternalMastershipListener mastershipListener = new InternalMastershipListener();

    private NodeId local;

    private Object object;

    public HashMap<String, seaswThread> threadMap = new HashMap<>();

    @Activate
    public void activate(ComponentContext context) {
        appId = coreService.registerApplication("org.onosproject.seaswTest");
        local = clusterService.getLocalNode().id();

        deviceService.addListener(deviceListener);
        mastershipService.addListener(mastershipListener);

        for (Device device : deviceService.getAvailableDevices()) {
            if (device.id().toString().startsWith("pof")) {
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);

                if (Objects.equals(local, master)) {
                    seaswThread thread1 = new seaswThread(deviceId);
                    Thread thread = new Thread(thread1);
                    thread.setName("Thread-" + deviceId.toString());
                    thread.start();
                    threadMap.put(deviceId.toString(), thread1);
                }
            }
        }

        log.info("seaswTestApp activate");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            NodeId master = mastershipService.getMasterFor(deviceId);

            if (Objects.equals(local, master)) {
                if (device.id().toString().startsWith("pof")) {
                    seaswThread thread = threadMap.get(deviceId.toString());
                    thread.exit = true;
                    threadMap.remove(deviceId.toString());
                }
            }
        }
        deviceService.removeListener(deviceListener);
        mastershipService.removeListener(mastershipListener);
        log.info("seaswTestApp deactivate");
    }

    public static String numToHex32(int b) {
        return String.format("%08x", b);
    }

    private static String shortToHex(int value) {
        StringBuffer sb = new StringBuffer();
        String b1 = Integer.toHexString((value >> 8) & 0xFF);
        if (b1.length() < 2) {
            sb.append(0);
        }
        sb.append(b1);
        String b0 = Integer.toHexString(value & 0xFF);
        if (b0.length() < 2) {
            sb.append(0);
        }
        sb.append(b0);

        return sb.toString();
    }

    private static String byteToHex(int value) {
        StringBuffer sb = new StringBuffer();
        String hex = Integer.toHexString(value & 0xFF);
        if (hex.length() < 2) {
            sb.append(0);
        }
        sb.append(hex);
        return sb.toString();
    }

    private void createTable(DeviceId deviceId, String name, int tableId) {
        OFMatch20Selector select = new OFMatch20Selector();
        select.addOFMatch20(FieldId.PACKET, 160, 8);
        select.addOFMatch20(FieldId.PACKET, 176, 128);
        select.addOFMatch20(FieldId.PACKET, 304, 128);
        select.addOFMatch20(FieldId.PACKET, 432, 16);
        select.addOFMatch20(FieldId.PACKET, 448, 16);

        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();
        pbuilder.extension(select, deviceId);

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        ppbuilder.extension(new TableModTreatment(OFTableType.OF_TM_TABLE, DEFAULT_TABLE_SIZE, "FirstTable"), deviceId);

        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();

        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder.forDevice(deviceId).forTable(tableId).withTreatment(treatment)
                .withSelector(selector).makeStored(false).build();
        flowRuleService.applyFlowRules(flowRule);
    }

    private void sleep(long time) {
        try {
            Thread.sleep(time);
        } catch (Exception e) {
            log.info("hhh");
        }
    }

    private class seaswThread implements Runnable {
        private DeviceId deviceId;
        public volatile boolean exit = false;

        seaswThread(DeviceId deviceId) {
            this.deviceId = deviceId;
        }

        @Override
        public void run() {
            log.info("init DeviceEvent : deviceId={} !!!!!!!!!!!!!!\n", deviceId);

            createTable(deviceId, "0", 0);
            log.info("!!!!!!!!!!!!!CREATE TABLE OK!!!!!!!!!!!!!!!\n");

            sleep(2000);

            long cookie1 = addOutp(deviceId, 0, 0);
            long cookie2 = pktinBlock(deviceId, 0);

            log.info("!!!!!!!!!!!!!ADDInstructionBlock OK!!!!!!!!!!!!!!!\n");

            sleep(2000);
            addFlowRule_0(deviceId, 0, numToHex32(2000), cookie1);

            // addFlowRule_0(deviceId, 0, numToHex32(2000), cookie2);
            // addFlowRuleForPktgen(deviceId, 0, cookie1);
            sleep(2000);
            // deleteFlowRuleForPktgen(deviceId, 0, cookie1);

            log.info("!!!!!!!!!!!!!ADD addFlowRule_0 OK!!!!!!!!!!!!!!!\n");

            // while(!exit){
            // int i = 0;
            for (int i = 0; i < 600; i++) {
                if (exit)
                    return;
                addFlowRule(deviceId, 0, numToHex32(i + 1), cookie1);
                packetoutToPort(deviceId);
            }

            sleep(1000);

            for (int i = 0; i < 10; i++) {
                if (exit)
                    return;
                packetoutToPort(deviceId);
                removeFlowRule(deviceId, 0, numToHex32(i + 1), cookie1);
            }

            sleep(1000);
            // }
        }
    }

    private class InternalMastershipListener implements MastershipListener {
        @Override
        public void event(MastershipEvent event) {
            DeviceId deviceId = event.subject();
            switch (event.type()) {
                case MASTER_CHANGED: {
                    NodeId master = mastershipService.getMasterFor(deviceId);
                    if (deviceId.toString().startsWith("pof")) {
                        if (Objects.equals(local, master)) {
                            seaswThread thread1 = new seaswThread(deviceId);
                            Thread thread = new Thread(thread1);
                            thread.setName("Thread-" + deviceId.toString());
                            thread.start();
                            threadMap.put(deviceId.toString(), thread1);
                        }
                    }

                    log.info("init Processed mastership event {} on {}", event.type(), event.subject());
                }
                    break;
                default:
                    break;
            }
        }
    }

    private class InternalDeviceListener implements DeviceListener {
        @Override
        public void event(DeviceEvent event) {
            DeviceId deviceId = event.subject().id();

            switch (event.type()) {
                case DEVICE_AVAILABILITY_CHANGED: {
                    if (!deviceService.isAvailable(deviceId)) {
                        seaswThread thread = threadMap.get(deviceId.toString());
                        thread.exit = true;
                        threadMap.remove(deviceId.toString());
                    }
                }
                    break;

                default:
                    break;
            }
        }
    }

    private void packetoutToTable(DeviceId deviceid) {
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionTreatment instructionTreatment = new InstructionTreatment();

        instructionTreatment.addInstruction(new OFInstructionGotoTable(0));

        trafficTreatmentBuilder.extension(instructionTreatment, deviceid);

        byte[] byt = { (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0x6b,
                (byte) 0x74, (byte) 0x1b, (byte) 0x2d, (byte) 0x92, (byte) 80, (byte) 0x08, (byte) 0x06, (byte) 0x00,
                (byte) 0x01, (byte) 0x08, (byte) 0x00, (byte) 0x06, (byte) 0x04, (byte) 0x00, (byte) 0x01, (byte) 0x6b,
                (byte) 0x74, (byte) 0x1b, (byte) 0x2d, (byte) 0x92, (byte) 0x80, (byte) 0xab, (byte) 0x0f, (byte) 0x0d,
                (byte) 0x77, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x8b,
                (byte) 0xc5, (byte) 0x99, (byte) 0x42 };

        // byte[] data3 = new byte[2048];
        // System.arraycopy(byt, 0, data3, 0, byt.length);

        ByteBuffer buf = ByteBuffer.wrap(byt);

        packetService.emit(new DefaultOutboundPacket(deviceid, trafficTreatmentBuilder.build(), buf));
    }

    private void packetoutToPort(DeviceId deviceid) {
        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
        builder.setOutput(PortNumber.portNumber((long) 1));
        byte[] byt = { (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0x6b,
                (byte) 0x74, (byte) 0x1b, (byte) 0x2d, (byte) 0x92, (byte) 80, (byte) 0x08, (byte) 0x06, (byte) 0x00,
                (byte) 0x01, (byte) 0x08, (byte) 0x00, (byte) 0x06, (byte) 0x04, (byte) 0x00, (byte) 0x01, (byte) 0x6b,
                (byte) 0x74, (byte) 0x1b, (byte) 0x2d, (byte) 0x92, (byte) 0x80, (byte) 0xab, (byte) 0x0f, (byte) 0x0d,
                (byte) 0x77, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x8b,
                (byte) 0xc5, (byte) 0x99, (byte) 0x42 };
        ByteBuffer buf = ByteBuffer.wrap(byt);
        packetService.emit(new DefaultOutboundPacket(deviceid, builder.build(), buf));
    }

    private long buildGotoTableInstructionBlock(DeviceId deviceId, int gotoTableId) {

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule flowRule = new PofFlowRuleBuilder().forDevice(deviceId).withTreatment(trafficTreatmentBuilder.build())
                .build();
        flowRuleService.applyFlowRules(flowRule);
        return flowRule.id().value();
    }

    private long addOutp(DeviceId deviceId, int tableID, int portId) {

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment extend = new InstructionBlockModTreatment();

        // extend.addInstruction(new OFInstructionPacketIn((int)1));
        extend.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0, 0));
        ppbuilder.extension(extend, deviceId);

        TrafficTreatment treatment = ppbuilder.build();

        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder.forDevice(deviceId).forTable(tableID).withTreatment(treatment).build();
        flowRuleService.applyFlowRules(flowRule);
        return flowRule.id().value();
    }

    private long pktinBlock(DeviceId deviceId, int tableID) {

        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
        InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

        instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn(0x02));
        trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

        FlowRule blockFlowRule = new PofFlowRuleBuilder().forDevice(deviceId)
                .withTreatment(trafficTreatmentBuilder.build()).forTable(tableID).build();

        flowRuleService.applyFlowRules(blockFlowRule);
        return blockFlowRule.id().value();
    }

    private void addFlowRule(DeviceId deviceId, int tableID, String srcIP, long cookie) {

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();

        OFMatchXSelector match = new OFMatchXSelector();
        match.addOFMatchX("v6_protocol", FieldId.PACKET, 160, 8, "06", "ff");
        match.addOFMatchX("v6_sIP", FieldId.PACKET, 176, 128, "2400dd011037000301920168" + srcIP,
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("v6_dIP", FieldId.PACKET, 304, 128, "2400dd011037000301920168" + srcIP,
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("sport", FieldId.PACKET, 432, 16, "1234", "ffff");
        match.addOFMatchX("dport", FieldId.PACKET, 448, 16, "5678", "ffff");

        byte[] flowMetadata = new byte[64];
        ppbuilder.extension(new FlowModTreatment(cookie), deviceId);
        pbuilder.extension(match, deviceId);

        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder.forDevice(deviceId).forTable(tableID).withTreatment(treatment)
                .withSelector(selector).withPriority(defaultPriority).makePermanent().build();
        flowRuleService.applyFlowRules(flowRule);
    }

    private void addFlowRuleForPktgen(DeviceId deviceId, int tableID, long cookie) {

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();

        OFMatchXSelector match = new OFMatchXSelector();
        match.addOFMatchX("v6_protocol", FieldId.PACKET, 160, 8, "06", "ff");
        match.addOFMatchX("v6_sIP", FieldId.PACKET, 176, 128, "00000000000000000101a8c000000000",
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("v6_dIP", FieldId.PACKET, 304, 128, "00000000000000000101a8c000000000",
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("sport", FieldId.PACKET, 432, 16, "0000", "ffff");
        match.addOFMatchX("dport", FieldId.PACKET, 448, 16, "0000", "ffff");

        byte[] flowMetadata = new byte[64];
        ppbuilder.extension(new FlowModTreatment(cookie), deviceId);
        pbuilder.extension(match, deviceId);

        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder.forDevice(deviceId).forTable(tableID).withTreatment(treatment)
                .withSelector(selector).withPriority(defaultPriority).makePermanent().build();
        flowRuleService.applyFlowRules(flowRule);
    }

    private void deleteFlowRuleForPktgen(DeviceId deviceId, int tableID, long cookie) {

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();

        OFMatchXSelector match = new OFMatchXSelector();
        match.addOFMatchX("v6_protocol", FieldId.PACKET, 160, 8, "06", "ff");
        match.addOFMatchX("v6_sIP", FieldId.PACKET, 176, 128, "00000000000000000101a8c000000000",
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("v6_dIP", FieldId.PACKET, 304, 128, "00000000000000000101a8c000000000",
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("sport", FieldId.PACKET, 432, 16, "0000", "ffff");
        match.addOFMatchX("dport", FieldId.PACKET, 448, 16, "0000", "ffff");

        byte[] flowMetadata = new byte[64];
        ppbuilder.extension(new FlowModTreatment(cookie), deviceId);
        pbuilder.extension(match, deviceId);

        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder.forDevice(deviceId).forTable(tableID).withTreatment(treatment)
                .withSelector(selector).withPriority(defaultPriority).makePermanent().build();
        flowRuleService.removeFlowRules(flowRule);
    }

    private void addFlowRule_0(DeviceId deviceId, int tableID, String srcIP, long cookie) {

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();

        OFMatchXSelector match = new OFMatchXSelector();
        match.addOFMatchX("v6_protocol", FieldId.PACKET, 160, 8, "06", "00");
        match.addOFMatchX("v6_sIP", FieldId.PACKET, 176, 128, "2400dd011037000301920168" + srcIP,
                "00000000000000000000000000000000");
        match.addOFMatchX("v6_dIP", FieldId.PACKET, 304, 128, "2400dd011037000301920168" + srcIP,
                "00000000000000000000000000000000");
        match.addOFMatchX("sport", FieldId.PACKET, 432, 16, "1234", "0000");
        match.addOFMatchX("dport", FieldId.PACKET, 448, 16, "5678", "0000");

        byte[] flowMetadata = new byte[64];
        ppbuilder.extension(new FlowModTreatment(cookie), deviceId);
        pbuilder.extension(match, deviceId);

        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder.forDevice(deviceId).forTable(tableID).withTreatment(treatment)
                .withSelector(selector).withPriority(lowPriority).makePermanent().build();
        flowRuleService.applyFlowRules(flowRule);
    }

    private void removeFlowRule(DeviceId deviceId, int tableID, String srcIP, long cookie) {

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();

        OFMatchXSelector match = new OFMatchXSelector();
        match.addOFMatchX("v6_protocol", FieldId.PACKET, 160, 8, "06", "ff");
        match.addOFMatchX("v6_sIP", FieldId.PACKET, 176, 128, "2400dd011037000301920168" + srcIP,
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("v6_dIP", FieldId.PACKET, 304, 128, "2400dd011037000301920168" + srcIP,
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("sport", FieldId.PACKET, 432, 16, "1234", "ffff");
        match.addOFMatchX("dport", FieldId.PACKET, 448, 16, "5678", "ffff");

        byte[] flowMetadata = new byte[64];
        ppbuilder.extension(new FlowModTreatment(cookie), deviceId);
        pbuilder.extension(match, deviceId);

        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder.forDevice(deviceId).forTable(tableID).withTreatment(treatment)
                .withSelector(selector).withPriority(defaultPriority).makePermanent().build();
        flowRuleService.removeFlowRules(flowRule);
    }

    private void removeFlowRule_0(DeviceId deviceId, int tableID, String srcIP, long cookie) {

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();

        OFMatchXSelector match = new OFMatchXSelector();
        match.addOFMatchX("v6_protocol", FieldId.PACKET, 160, 8, "06", "00");
        match.addOFMatchX("v6_sIP", FieldId.PACKET, 176, 128, "2400dd011037000301920168" + srcIP,
                "00000000000000000000000000000000");
        match.addOFMatchX("v6_dIP", FieldId.PACKET, 304, 128, "2400dd011037000301920168" + srcIP,
                "00000000000000000000000000000000");
        match.addOFMatchX("sport", FieldId.PACKET, 432, 16, "1234", "0000");
        match.addOFMatchX("dport", FieldId.PACKET, 448, 16, "5678", "0000");

        byte[] flowMetadata = new byte[64];
        ppbuilder.extension(new FlowModTreatment(cookie), deviceId);
        pbuilder.extension(match, deviceId);

        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();
        PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
        FlowRule flowRule = builder.forDevice(deviceId).forTable(tableID).withTreatment(treatment)
                .withSelector(selector).withPriority(lowPriority).makePermanent().build();
        flowRuleService.removeFlowRules(flowRule);
    }

    private void modifyFlowRule(DeviceId deviceId, int tableID, String srcIP, long cookie) {

        TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
        TrafficSelector.Builder pbuilder = DefaultTrafficSelector.builder();

        OFMatchXSelector match = new OFMatchXSelector();
        match.addOFMatchX("v6_protocol", FieldId.PACKET, 160, 8, "06", "ff");
        match.addOFMatchX("v6_sIP", FieldId.PACKET, 176, 128, "2400dd011037000301920168" + srcIP,
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("v6_dIP", FieldId.PACKET, 304, 128, "2400dd011037000301920168" + srcIP,
                "ffffffffffffffffffffffffffffffff");
        match.addOFMatchX("sport", FieldId.PACKET, 432, 16, "1234", "ffff");
        match.addOFMatchX("dport", FieldId.PACKET, 448, 16, "5678", "ffff");

        byte[] flowMetadata = new byte[64];
        ppbuilder.extension(new FlowModTreatment(cookie), deviceId);
        pbuilder.extension(match, deviceId);

        TrafficTreatment treatment = ppbuilder.build();
        TrafficSelector selector = pbuilder.build();

        FlowRule flowRule = new PofFlowRuleBuilder().forDevice(deviceId).forTable(tableID).withTreatment(treatment)
                .withSelector(selector).withPriority(defaultPriority).makePermanent().build();
        // flowRuleService.applyFlowRules(flowRule);

        FlowRuleOperations.Builder builder = FlowRuleOperations.builder();
        builder.modify(flowRule);
        flowRuleService.apply(builder.build());
    }

    // private void addOutputBlock(DeviceId deviceId) {
    
    // TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
    // List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
    
    // OFMatchX fieldSetting = new OFMatchX();
    // fieldSetting =
    // DefaultPofInstructions.addOFMatchX("pof",(short)1,(short)0,(short)(6*8),"a42305000001","ffffffffffff");
    // ofIns.add(DefaultPofInstructions.setField(fieldSetting).instruction());
    
    // OFMatchX fieldSetting1 = new OFMatchX();
    // fieldSetting1 =
    // DefaultPofInstructions.addOFMatchX("pof",(short)1,(short)48,(short)(6*8),"a42305000004","ffffffffffff");
    // ofIns.add(DefaultPofInstructions.setField(fieldSetting1).instruction());
    
    // ofIns.add(DefaultPofInstructions.output((short) 0,OutPutType.OUTP, (short) 0,
    // (short) 0, (int)2).instruction());
    
    
    // ppbuilder.extension(new
    // InstructionBlockModExtentsionTreatment(ofIns),deviceId);
    
    // TrafficTreatment treatment = ppbuilder.build();
    // FlowRule flowRule = PofFlowRuleBuilder
    // .forDevice(deviceId)
    // .forTable(distributorTableId)
    // .withTreatment(treatment)
    // .build();
    // cookie = flowRule.cookie();
    // log.info("+++++++++++++++++++++++++++++++ addInstructionBlockcookie=
    // "+cookie);
    // flowRuleService.applyFlowRules(flowRule);
    
    // }

    // private void addOutputBlock2(DeviceId deviceId) {
    
    // TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
    
    // List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
    // OFMatchX fieldSetting = new OFMatchX();
    // fieldSetting =
    // DefaultPofInstructions.addOFMatchX("pof",(short)1,(short)0,(short)(6*8),"a42305000004","ffffffffffff");
    // ofIns.add(DefaultPofInstructions.setField(fieldSetting).instruction());
    
    // OFMatchX fieldSetting1 = new OFMatchX();
    // fieldSetting1 =
    // DefaultPofInstructions.addOFMatchX("pof",(short)1,(short)48,(short)(6*8),"a42305000001","ffffffffffff");
    // ofIns.add(DefaultPofInstructions.setField(fieldSetting1).instruction());
    
    // ofIns.add(DefaultPofInstructions.output((short) 0,OutPutType.OUTP, (short) 0,
    // (short) 0, (int)1).instruction());
    // ppbuilder.extension(new
    // InstructionBlockModExtentsionTreatment(ofIns),deviceId);
    
    
    // TrafficTreatment treatment = ppbuilder.build();
    // FlowRule flowRule = PofFlowRuleBuilder
    // .forDevice(deviceId)
    // .forTable(distributorTableId)
    // .withTreatment(treatment)
    // .build();
    // cookie = flowRule.cookie();
    // log.info("+++++++++++++++++++++++++++++++ addInstructionBlockcookie2=
    // "+cookie);
    // flowRuleService.applyFlowRules(flowRule);
    
    // }

    // private void addSetPacketOffset(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     OFMatch20 field = new OFMatch20();
    //     field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));
    //     ofIns.add(DefaultPofInstructions.setPacketOffset((byte) 0, 4, field).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     cookie = flowRule.cookie();

    //     flowRuleService.applyFlowRules(flowRule);

    // }

    // private void addSetFieldBlock(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
    //     OFMatchX fieldSetting = new OFMatchX();
    //     fieldSetting = DefaultPofInstructions.addOFMatchX("pof", (short) 0xff, (short) 0, (short) (6 * 8),
    //             "FFFFFFFFFFFF", "FFFFFFFFFFFF");
    //     ofIns.add(DefaultPofInstructions.setField(fieldSetting).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .withSelector(selector).build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addSetFieldFromMetadataBlock(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();
    //     OFMatch20 field = new OFMatch20();
    //     field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));
    //     ofIns.add(DefaultPofInstructions.setFieldFromMetadata(field, (short) 0, MetadataType.GLOBAL_METADATA)
    //             .instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addModifyFieldBlock(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     OFMatch20 field2 = new OFMatch20();
    //     field2.setFieldId((short) 0xff);
    //     field2.setOffset((short) 0);
    //     field2.setLength((short) (6 * 8));
    //     ofIns.add(DefaultPofInstructions.modifyField(field2, (int) 32).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addAddFieldBlock(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     ofIns.add(DefaultPofInstructions.addField((short) 1, (short) 0xffff, (int) 48, "FFFFFFFFFFFF").instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addDeleteField(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     ofIns.add(DefaultPofInstructions.deleteField((int) 32, (int) 32).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addCalcCheckSum(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     ofIns.add(DefaultPofInstructions
    //             .calcCheckSum((byte) 0xff, (byte) 0xff, (short) 65535, (short) 0xffff, (short) 0xffff, (short) 0xffff)
    //             .instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addGroup(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     ofIns.add(DefaultPofInstructions.group((int) 16).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addDrop(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     ofIns.add(DefaultPofInstructions.drop((int) 1).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addCounter(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     ofIns.add(DefaultPofInstructions.counter((int) 11).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addGotoTable(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     List<OFMatch20> matchList = new ArrayList<OFMatch20>();
    //     OFMatch20 field3 = new OFMatch20();
    //     field3 = DefaultPofInstructions.addOFMatch20((short) 1, (short) 0, (short) (6 * 8));
    //     matchList.add(field3);
    //     ofIns.add(DefaultPofInstructions.gotoTable((byte) 0xff, (short) 1, matchList).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addWriteMetadata(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     byte[] value = { 0x01, 0x02, 0x03, 0x04 };
    //     ofIns.add(DefaultPofInstructions.writeMetadata((short) 0xffff, (short) 1, MetadataType.MAX_METADATA, value)
    //             .instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addWriteMetadataFromPacket(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     ofIns.add(DefaultPofInstructions
    //             .writeMetadataFromPacket(MetadataType.MAX_METADATA, (short) 0xffff, (short) 1, (short) 0xffff)
    //             .instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addGotoDirectTable(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     OFMatch20 field4 = new OFMatch20();
    //     field4 = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));
    //     ofIns.add(DefaultPofInstructions.gotoDirectTable((byte) 0xff, (byte) 1, (short) 0xffff, (int) 32, field4)
    //             .instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addConditionalJump(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     OFMatch20 cmpField1 = new OFMatch20();
    //     cmpField1 = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));

    //     OFMatch20 cmpField2 = new OFMatch20();
    //     cmpField2 = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));

    //     OFMatch20 offset1Field = new OFMatch20();
    //     offset1Field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));

    //     OFMatch20 offset2Field = new OFMatch20();
    //     offset2Field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));

    //     OFMatch20 offset3Field = new OFMatch20();
    //     offset3Field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));

    //     ofIns.add(
    //             DefaultPofInstructions
    //                     .ConditionalJump((byte) 0, (byte) 0, (byte) 1, (byte) 0, (byte) 1, (byte) 0, (byte) 1,
    //                             cmpField1, 1, cmpField2, 1, offset1Field, 1, offset2Field, 1, offset3Field)
    //                     .instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addcalculateField(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     OFMatch20 destField = new OFMatch20();
    //     destField = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));
    //     OFMatch20 srcField = new OFMatch20();
    //     srcField = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));
    //     ofIns.add(DefaultPofInstructions
    //             .calculateField(OFCalcType.OFPCT_BITWISE_ADD, (byte) 0xff, destField, (int) 1, srcField).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addMovePacketOffset(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     OFMatch20 moveField = new OFMatch20();
    //     moveField = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));
    //     ofIns.add(DefaultPofInstructions.movePacketOffset((byte) 0xff, (byte) 0, (int) 1, moveField).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addCompare(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     OFMatch20 operand1Field = new OFMatch20();
    //     operand1Field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));
    //     OFMatch20 operand2Field = new OFMatch20();
    //     operand2Field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 1, (short) (4 * 8));
    //     ofIns.add(DefaultPofInstructions.Compare((byte) 0, (byte) 0, operand1Field, (int) 1, operand2Field)
    //             .instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addBranch(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     OFMatch20 operand13Field = new OFMatch20();
    //     operand13Field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 0, (short) (6 * 8));
    //     OFMatch20 operand24Field = new OFMatch20();
    //     operand24Field = DefaultPofInstructions.addOFMatch20((short) 0xff, (short) 1, (short) (4 * 8));
    //     ofIns.add(DefaultPofInstructions.Branch((int) 0, (byte) 0, operand13Field, (int) 1, operand24Field)
    //             .instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addRelativeJump(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();

    //     List<OFInstruction> ofIns = new ArrayList<OFInstruction>();

    //     ofIns.add(DefaultPofInstructions.RelativeJump((byte) 1, (int) 2).instruction());

    //     ppbuilder.extension(new InstructionBlockModExtentsionTreatment(ofIns), deviceId);

    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void addAsm(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
    //     byte[] asmBinary = new byte[] { 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
    //             0x00, 0x00, 0x00, 0x20, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x25, 0x00, 0x00, 0x00, 0x01, 0x00,
    //             0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x03, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
    //             0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00 };
    //     ppbuilder.extension(new AsmExtentsionTreatment(asmBinary), deviceId);
    //     TrafficTreatment treatment = ppbuilder.build();

    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();

    //     flowRuleService.applyFlowRules(flowRule);
    // }

    // private void delAsm(DeviceId deviceId) {

    //     TrafficTreatment.Builder ppbuilder = DefaultTrafficTreatment.builder();
    //     byte[] asmBinary = new byte[] { 0x25, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
    //             0x00, 0x00, 0x00, 0x03, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
    //             0x00, 0x00 };
    //     ppbuilder.extension(new AsmExtentsionTreatment(asmBinary), deviceId);
    //     TrafficTreatment treatment = ppbuilder.build();
    //     FlowRule flowRule = PofFlowRuleBuilder.forDevice(deviceId).forTable(distributorTableId).withTreatment(treatment)
    //             .build();
    //     cookie = flowRule.cookie();

    //     // log.info("+++++++++++++++++++++++++++++++ cookie= "+cookie);
    //     flowRuleService.removeFlowRules(flowRule);
    // }
}