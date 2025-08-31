package nnnmc.seanet.controller.idprouting;

import nnnmc.seanet.controller.idprouting.impl.IdpPktinMsgProcess;
import nnnmc.seanet.controller.idprouting.impl.SeadpPacketInfoCache;
import nnnmc.seanet.controller.idprouting.impl.UdpPktinMsgProcess;
import org.onlab.packet.*;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.*;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageHandler;
import org.onosproject.net.neighbour.NeighbourResolutionService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onlab.util.Tools;
import java.util.Dictionary;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static nnnmc.seanet.controller.idprouting.OsgiPropertyConstants.*;
import static org.onlab.util.Tools.groupedThreads;
import nnnmc.seanet.controller.util.CheckDevice;

import org.onosproject.net.flow.criteria.PiCriterion;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.pipelines.basic.P4InfoConstants;

@Component(immediate = true, property = { resolver_ipv6_addr + ":String=" + RESOLVER_IPV6_ADDR_DEFAULT,
		resolver_udp_dst_port + ":Integer=" + RESOLVER_UDP_DST_PORT_DEFAULT,
		local_udp_dst_port + ":Integer=" + LOCAL_UDP_DST_PORT_DEFAULT, })

public class IdpAuxiliaryRouting {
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
	protected PacketService packetService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceService deviceService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceFlowTableService deviceFlowTableService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected InterfaceService interfaceService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected NeighbourResolutionService neighbourService;

	private NodeId local;
	protected ApplicationId appId;
	private ExecutorService executor;
	private ScheduledExecutorService scheduledExecutor;

	private InternalDeviceListener deviceListener = new InternalDeviceListener();
	private InternalDeviceFlowTableListener deviceFlowTableListener = new InternalDeviceFlowTableListener();
	private InternalPacketProcessor processor = new InternalPacketProcessor();

	private String resolver_ipv6_addr = RESOLVER_IPV6_ADDR_DEFAULT;
	private int resolver_udp_dst_port = RESOLVER_UDP_DST_PORT_DEFAULT;
	private int local_udp_dst_port = LOCAL_UDP_DST_PORT_DEFAULT;

	public static final long CHECK_TIMEOUT_INTERVAL = 500L; // 毫秒
	public static final long INITIAL_DELAY = 3 * 60 * 1000L; // 3分钟

	private static final int UDP_TABLE_ID = 11;
	private static final int ID_TABLE_ID = 35;

	private SeadpPacketInfoCache seadpPacketInfoCache = new SeadpPacketInfoCache();

	private FlowRule addUdpEntry(DeviceId deviceId, int port) {
		log.info("idpAuxiliaryRouting: buildPkin FlowRule for UDP table on {}, port is {}. ", deviceId, port);

		PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
				.matchExact(P4InfoConstants.UDP_DST_PORT, port);

		PiAction.Builder piTableActionBuilder = PiAction.builder();

		piTableActionBuilder.withId(P4InfoConstants.UDP_PUNT_TO_CPU)
				.withParameter(new PiActionParam(P4InfoConstants.AC_TABLE_ID, P4InfoConstants.UDP));

		FlowRule flowRule = DefaultFlowRule.builder()
				.forDevice(deviceId)
				.forTable(P4InfoConstants.INGRESS_UDP_UDP)
				.fromApp(appId)
				.withPriority(1000)
				.withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
				.withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
				.makePermanent()
				.build();

		log.info(" idpAuxiliaryRouting addUdpEntry: {}", flowRule);
		return flowRule;
	}

	private class InternalPacketProcessor implements PacketProcessor {
		@Override
		public void process(PacketContext context) {
			InboundPacket pkt = context.inPacket();

			Ethernet ether = pkt.parsed();
			ConnectPoint ingressPort = pkt.receivedFrom();
			DeviceId deviceId = ingressPort.deviceId();

			// 只处理本业务对应的流表packetIn上来的包
			Optional<TableId> tableIdOptional = pkt.table();

			if (tableIdOptional.isPresent()) {
				TableId tableId = tableIdOptional.get();
				if (tableId instanceof IndexTableId) {
					IndexTableId indextableId = (IndexTableId) tableId;
					int tid = indextableId.id().intValue();

					if (CheckDevice.checkP4(deviceId)) {

						log.info("pktin ingressPort = +++++++++" + ingressPort + "----ether ethType= "
								+ ether.getEtherType() + "----ether sourceMAC= " + ether.getSourceMAC().toString()
								+ "----ether destinationMAC= " + ether.getDestinationMAC().toString() + "----"
								+ ether.toString());

						if (tid == ID_TABLE_ID) {
							// seadp包处理
							idpPktinMsgProcess.process(context);
						} else if (tid == UDP_TABLE_ID) {
							// udp包处理,针对解析查询响应
							udpPktinMsgProcess.process(context);
						}

					} else {
						return;
					}
				}
			}
		}
	}

	private void readComponentConfiguration(ComponentContext context) {
		Dictionary<?, ?> properties = context.getProperties();

		String newValue = Tools.get(properties, "resolver_ipv6_addr");
		if (newValue != null) {
			resolver_ipv6_addr = newValue;
		}

		resolver_udp_dst_port = Tools.getIntegerProperty(properties, "resolver_udp_dst_port",
				RESOLVER_UDP_DST_PORT_DEFAULT);
		local_udp_dst_port = Tools.getIntegerProperty(properties, "local_udp_dst_port", LOCAL_UDP_DST_PORT_DEFAULT);
	}

	@Modified
	public void modified(ComponentContext context) {
		readComponentConfiguration(context);
	}

	private NeighbourMessageHandler interfaceNeighbourHandler;
	private PacketProcessor idpPktinMsgProcess;
	private PacketProcessor udpPktinMsgProcess;

	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.routing");
		local = clusterService.getLocalNode().id();

		componentConfigService.registerProperties(getClass());
		modified(context);

		executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/idpAuiliaryRouting", "build-%d", log));

		scheduledExecutor = Executors
				.newSingleThreadScheduledExecutor(groupedThreads("onos/seanet/idpAuiliaryRouting", "%d", log));
		scheduledExecutor.scheduleAtFixedRate(() -> checkRespTimeout(), INITIAL_DELAY, CHECK_TIMEOUT_INTERVAL,
				TimeUnit.MILLISECONDS);

		deviceService.addListener(deviceListener);
		deviceFlowTableService.addListener(deviceFlowTableListener);

		idpPktinMsgProcess = new IdpPktinMsgProcess(seadpPacketInfoCache, interfaceService, packetService,
				resolver_ipv6_addr, resolver_udp_dst_port, local_udp_dst_port);
		udpPktinMsgProcess = new UdpPktinMsgProcess(seadpPacketInfoCache, packetService, flowRuleService,
				resolver_ipv6_addr, local_udp_dst_port, appId);

		interfaceService.getInterfaces().forEach(intf -> {
			neighbourService.registerNeighbourHandler(intf, interfaceNeighbourHandler, appId);
		});

		packetService.addProcessor(processor, PacketProcessor.director(100));

		for (Device device : deviceService.getAvailableDevices()) {
			DeviceId deviceId = device.id();
			NodeId master = mastershipService.getMasterFor(deviceId);

			log.info("idp auxiliary routing app : deviceId={}.", deviceId);

			if (Objects.equals(local, master)) {
				if (CheckDevice.checkP4(deviceId)) {
					// 提前下发UDP表(table11)的表项为,目的端口为配置的local_udp_dst_port端口号,则pktin.用于处理解析响应的报文;
					flowRuleService.applyFlowRules(addUdpEntry(deviceId, local_udp_dst_port));
				}
			}
		}

		log.info("activate");
	}

	@Deactivate
	public void deactivate(ComponentContext context) {

		scheduledExecutor.shutdownNow();

		packetService.removeProcessor(processor);

		deviceFlowTableService.removeListener(deviceFlowTableListener);
		deviceService.removeListener(deviceListener);
		neighbourService.unregisterNeighbourHandlers(appId);

		componentConfigService.unregisterProperties(getClass(), false);

		executor.shutdown();

		log.debug("deactivate");
	}

	private void checkRespTimeout() {

		try {
			log.info("checkRespTimeout");
			for (Device device : deviceService.getAvailableDevices()) {
				DeviceId deviceId = device.id();
				NodeId master = mastershipService.getMasterFor(deviceId);

				log.debug("idpAuxiliaryRouting: deviceId={}, local={}, master={}", deviceId, local, master);

				if (Objects.equals(local, master)) {
					// TODO 解析的响应超时处理
				}
			}

		} catch (Exception e) {
			log.error("checkRespTimeout error");
			log.error(e.getMessage(), e);
		}

	}

	private class InternalDeviceListener implements DeviceListener {
		@Override
		public void event(DeviceEvent event) {
			DeviceId deviceId = event.subject().id();
			log.debug("idpAuxiliary routing DeviceEvent : deviceId={}, event.type()={}, event.subject()={}.", deviceId,
					event.type(),
					event.subject());

			switch (event.type()) {
				case DEVICE_AVAILABILITY_CHANGED: {
					executor.execute(() -> {
						if (!deviceService.isAvailable(deviceId)) {
							// TODO
						}
					});

					break;
				}
				default:
					break;
			}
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

		NodeId master = mastershipService.getMasterFor(deviceId);
		log.info("idpAuxiliaryRouting DeviceFlowTableEvent : event={},  event.type()={}, local={}, master={}.",
				event.subject(),
				event.type(), local, master);

		switch (event.type()) {
			case ACTIVED: {
				if (Objects.equals(local, master)) {
					// TODO
				}
			}
				break;

			default:
				break;
		}
	}

}