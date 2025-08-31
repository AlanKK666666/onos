package nnnmc.seanet.testlistener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.ComponentContext;

import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.net.DeviceId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.HostEvent;
import org.onosproject.net.host.HostListener;

import java.util.Objects;

@Component(immediate = true, enabled = true)
public class App {
	private final Logger log = LoggerFactory.getLogger(getClass());

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected CoreService coreService;

	private ApplicationId appId;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected ClusterService clusterService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected MastershipService mastershipService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected DeviceService deviceService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected HostService hostService;

	@Reference(cardinality = ReferenceCardinality.MANDATORY)
	protected FlowRuleService flowRuleService;

	private MyMastershipListener mastershipListener = new MyMastershipListener();
	private MyDeviceListener deviceListener = new MyDeviceListener();
	private MyFlowRuleListener flowRuleListener = new MyFlowRuleListener();
	private MyHostListener hostListener = new MyHostListener();
	
	private NodeId local;

	@Modified
	public void modified(ComponentContext context) {
	}

	@Activate
	public void activate(ComponentContext context) {
		appId = coreService.registerApplication("org.onosproject.testlistener");
		local = clusterService.getLocalNode().id();

		modified(context);

		mastershipService.addListener(mastershipListener);
		deviceService.addListener(deviceListener);
		flowRuleService.addListener(flowRuleListener);
		hostService.addListener(hostListener);

		log.info("activate");
	}

	@Deactivate
	public void deactivate(ComponentContext context) {
		hostService.removeListener(hostListener);
		deviceService.removeListener(deviceListener);
		mastershipService.removeListener(mastershipListener);
		flowRuleService.removeListener(flowRuleListener);

		log.info("deactivate");
	}

	class MyMastershipListener implements MastershipListener {
		private final Logger log = LoggerFactory.getLogger(getClass());

		@Override
		public void event(MastershipEvent event) {
			log.info("MastershipEvent>>" + event);
			switch (event.type()) {
				case MASTER_CHANGED:
					DeviceId deviceId = event.subject();
					if (deviceId.toString().startsWith("pof")) {
						NodeId master = mastershipService.getMasterFor(deviceId);
						if (Objects.equals(local, master)) {
							log.info("MASTER_CHANGED>>" + event);
						}
					}

					break;
				default:
					break;
			}
		}
	}

	class MyDeviceListener implements DeviceListener {
		private final Logger log = LoggerFactory.getLogger(getClass());

		@Override
		public void event(DeviceEvent event) {
			log.info("DeviceEvent>>" + event);

		}

	}

	class MyFlowRuleListener implements FlowRuleListener {
		private final Logger log = LoggerFactory.getLogger(getClass());

		@Override
		public void event(FlowRuleEvent event) {
			log.info("FlowRuleEvent>>" + event);

		}

	}

	class MyHostListener implements HostListener {

		@Override
		public void event(HostEvent event) {
			log.info("HostEvent>>" + event);
		}
		
	}
	
	
}

