package nnnmc.seanet.controller.counterTest;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.controller.util.GetHexStr;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionPacketIn;
import org.onosproject.floodlightpof.protocol.instruction.OutPutType;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.instructions.ExtensionTreatment;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.InstructionBlockModTreatment;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.TableModTreatment;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Dictionary;
import java.util.Objects;

import static com.google.common.base.Strings.isNullOrEmpty;

@Component(immediate = true, property = {
		"enableFlags" + ":Boolean=" + false
})
public class CounterTestApp {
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
	protected PacketService packetService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceFlowTableService deviceFlowTableService;


	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected InterfaceService interfaceService;

	protected ApplicationId appId;
	private NodeId local;
	protected volatile boolean enableFlags = false;

	private final DeviceListener deviceListener = new InternalDeviceListener();

	private static final int TABLE0 = 0;
	private static final int TABLE1 = 1;
	private static final int DEFAULT_TABLE_SIZE = 65535;
	private static final int DEFAULT_PRIORITY = 4000;
	private static final int ETH_IPV4 = 0x0800;
	private static final int ETH_IPV6 = 0x86dd;


	private void readComponentConfiguration(ComponentContext context) {
		Dictionary<?, ?> properties = context.getProperties();
		String enable = Tools.get(properties, "enableFlags");
		boolean beforeFlags = enableFlags;
		this.enableFlags = isNullOrEmpty(enable) || Boolean.parseBoolean(enable.trim());
		// if (this.enableFlags != beforeFlags) {
		addEntryForAllDevice();
		// }
	}

	@Modified
	public void modified(ComponentContext context) {
		readComponentConfiguration(context);
	}

	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.counterTest");
		local = clusterService.getLocalNode().id();

		deviceService.addListener(deviceListener);

		componentConfigService.registerProperties(getClass());
		modified(context);

		// Send flow tables to the switches that have been connected
		for (Device device : deviceService.getAvailableDevices()) {
			if (device.id().toString().startsWith("pof")) {
				DeviceId deviceId = device.id();
				NodeId master = mastershipService.getMasterFor(deviceId);
				if (Objects.equals(local, master)) {
					initFlowRule(deviceId);
				}
			}
		}

		log.info("activate");
	}

	@Deactivate
	public void deactivate(ComponentContext context) {
		removeEntryForAllDevice();
		componentConfigService.unregisterProperties(getClass(), false);
		deviceService.removeListener(deviceListener);

		log.info("deactivate");
	}

	private void initFlowRule(DeviceId deviceId) {
		buildInstructionBlock(deviceId);
		createTable(deviceId);
		buildEntry(deviceId);
	}

	private void buildInstructionBlock(DeviceId deviceId) {
		FlowRule flowRule1 = buildGotoTableInstructionBlock(deviceId, 1);
		flowRuleService.applyFlowRules(flowRule1);

		FlowRule flowRule2 = buildOutputInstructionBlock(deviceId);
		flowRuleService.applyFlowRules(flowRule2);

		FlowRule flowRule3 = buildPacketInInstructionBlock(deviceId);
		flowRuleService.applyFlowRules(flowRule3);
	}

	private void createTable(DeviceId deviceId) {
		createTable0(deviceId);
		createTable1(deviceId);
	}

	private void addEntryForAllDevice() {
		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();

			NodeId master = mastershipService.getMasterFor(deviceId);
			if (Objects.equals(local, master)) {
				buildEntry(deviceId);
			}
		}
	}

	private void removeEntryForAllDevice() {
		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();

			NodeId master = mastershipService.getMasterFor(deviceId);
			if (Objects.equals(local, master)) {
				removeEntry(deviceId);
			}
		}
	}

	private void removeEntry(DeviceId deviceId) {
		FlowRule flowRule1 = buildEntry0(deviceId);
		flowRuleService.removeFlowRules(flowRule1);

		FlowRule flowRule2 = buildEntry1(deviceId, ETH_IPV4);
		flowRuleService.removeFlowRules(flowRule2);

		FlowRule flowRule3 = buildEntry1(deviceId, ETH_IPV6);
		flowRuleService.removeFlowRules(flowRule3);
	}

	private void buildEntry(DeviceId deviceId) {
		FlowRule flowRule1 = buildEntry0(deviceId);
		flowRuleService.applyFlowRules(flowRule1);

		FlowRule flowRule2 = buildEntry1(deviceId, ETH_IPV4);
		flowRuleService.applyFlowRules(flowRule2);

		FlowRule flowRule3 = buildEntry1(deviceId, ETH_IPV6);
		flowRuleService.applyFlowRules(flowRule3);
	}

	private FlowRule buildEntry0(DeviceId deviceId) {
		OFMatchXSelector selector = new OFMatchXSelector();
		selector.addOFMatchX("INPORT", FieldId.INPORT, (0 * 8), (2 * 8), GetHexStr.shortToHex(0), "FFFF");

		FlowModTreatment flowModTreatment = new FlowModTreatment(buildGotoTableInstructionBlock(deviceId, TABLE1).id().value());
		enableBytesCount(flowModTreatment);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		return new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(TABLE0)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(DEFAULT_PRIORITY)
				.build();
	}

	private FlowRule buildEntry1(DeviceId deviceId, int ethType) {
		OFMatchXSelector selector = new OFMatchXSelector();
		// IPV6 0x86dd IPV4 0x0800
		selector.addOFMatchX("ETH_TYPE", FieldId.PACKET, (12 * 8), (2 * 8), GetHexStr.shortToHex(ethType), "FFFF");

		FlowModTreatment flowModTreatment = new FlowModTreatment(buildPacketInInstructionBlock(deviceId).id().value());
		enableBytesCount(flowModTreatment);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

		return new PofFlowRuleBuilder()
				.fromApp(appId)
				.forDevice(deviceId)
				.forTable(TABLE1)
				.withTreatment(trafficTreatmentBuilder.build())
				.withSelector(trafficSelectorBuilder.build())
				.withPriority(DEFAULT_PRIORITY)
				.build();
	}

	private void enableBytesCount(ExtensionTreatment extensionTreatment) {
		if (!enableFlags) {
			return;
		}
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

	private void createTable0(DeviceId deviceId) {
		log.info("createTable {} begin", deviceId);

		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.INPORT, 0 * 8, 2 * 8);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
		trafficSelectorBuilder.extension(selector, deviceId);

		TableModTreatment tableModTreatment = new TableModTreatment(OFTableType.OF_MM_TABLE, DEFAULT_TABLE_SIZE,
				"FirstTable", buildPacketInInstructionBlock(deviceId).id().value());
		enableBytesCount(tableModTreatment);

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(tableModTreatment, deviceId);

		PofFlowRuleBuilder builder = new PofFlowRuleBuilder();
		FlowRule flowRule = builder
				.forDevice(deviceId)
				.forTable(TABLE0)
				.withSelector(trafficSelectorBuilder.build())
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		flowRuleService.applyFlowRules(flowRule);
		log.info("createTable {} end", deviceId);
	}

	private void createTable1(DeviceId deviceId) {
		log.info("createTable1 {} begin", deviceId);

		OFMatch20Selector selector = new OFMatch20Selector();
		selector.addOFMatch20(FieldId.PACKET, 12 * 8, 2 * 8);

		TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder();
		trafficSelectorBuilder.extension(selector, deviceId);

		TableModTreatment tableModTreatment = new TableModTreatment(OFTableType.OF_MM_TABLE, DEFAULT_TABLE_SIZE,
				"SecondTable", buildOutputInstructionBlock(deviceId).id().value());
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(tableModTreatment, deviceId);

		FlowRule flowRule = new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.forTable(TABLE1)
				.withSelector(trafficSelectorBuilder.build())
				.withTreatment(trafficTreatmentBuilder.build())
				.build();

		flowRuleService.applyFlowRules(flowRule);
		log.info("createTable1 {} end", deviceId);
	}


	private FlowRule buildOutputInstructionBlock(DeviceId deviceId) {

		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		// output
		instructionBlockModTreatment.addInstruction(new OFInstructionOutput(OutPutType.OUTP, 0));

		trafficTreatmentBuilder.extension(instructionBlockModTreatment, deviceId);

		return new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.makeStored(false)
				.build();
	}

	private FlowRule buildGotoTableInstructionBlock(DeviceId deviceId, int gotoTableId) {

		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionGotoTable(gotoTableId));
		TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(instructionBlockModTreatment, deviceId);

		return new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(trafficTreatmentBuilder.build())
				.build();
	}

	private FlowRule buildPacketInInstructionBlock(DeviceId deviceId) {
		// instruction block
		TrafficTreatment.Builder instructionBlockBuilder = DefaultTrafficTreatment.builder();
		InstructionBlockModTreatment instructionBlockModTreatment = new InstructionBlockModTreatment();

		instructionBlockModTreatment.addInstruction(new OFInstructionPacketIn());
		instructionBlockBuilder.extension(instructionBlockModTreatment, deviceId);

		return new PofFlowRuleBuilder()
				.forDevice(deviceId)
				.withTreatment(instructionBlockBuilder.build())
				.build();
	}

	private class InternalDeviceListener implements DeviceListener {
		@Override
		public void event(DeviceEvent event) {

			switch (event.type()) {
				case DEVICE_AVAILABILITY_CHANGED:
				{
					processDeviceEvent(event);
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
		if(deviceService.isAvailable(deviceId)) {
			initFlowRule(deviceId);
			log.info("counterTest DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.",deviceId,event.type(),event.subject());
		}
	}

}