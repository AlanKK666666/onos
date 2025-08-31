package nnnmc.seanet.controller.initA;

import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.task.TaskExecuteService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * InitA 应用入口，克隆自 init，appId 改为 org.onosproject.initA。
 */
@Component(immediate = true, enabled = true)
public class InitAApp {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService alarmService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService taskExecuteService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    private static ApplicationId appId;
    private InitFlowRuleListner flowRuleListener;
    private InitDeviceFlowTableListener deviceFlowTableListener;
    private FlowRuleSender flowRuleSender;

    @Activate
    public void activate(ComponentContext context) {
        log.info("initA start");
        appId = coreService.registerApplication("org.onosproject.initA");
        flowRuleSender = new FlowRuleSender(flowRuleService, deviceService, alarmService, taskExecuteService);
        flowRuleListener = new InitFlowRuleListner(flowRuleSender, appId);
        deviceFlowTableListener = new InitDeviceFlowTableListener(mastershipService, flowRuleSender, appId,
                clusterService, flowRuleService);

        deviceFlowTableService.addListener(deviceFlowTableListener);
        flowRuleService.addListener(flowRuleListener);

        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            if (!DeviceUtil.isPof(deviceId)) {
                log.debug("[initA] skip not pof device, deviceId={}", deviceId);
                continue;
            }
            if (!mastershipService.isLocalMaster(deviceId)) {
                log.debug("[initA] skip not master device, deviceId={}", deviceId);
                continue;
            }
            if (!device.isTableReady()) {
                MetricsCollector.startDevice(deviceId, "activate");
                flowRuleSender.sendFlowRules(deviceId, appId);
                log.info("[initA] init deviceId={}", deviceId);
            }
        }

        log.debug("[initA] activate done");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        flowRuleService.removeListener(flowRuleListener);
        deviceFlowTableService.removeListener(deviceFlowTableListener);
        flowRuleSender.destory();
        flowRuleSender = null;
        log.debug("[initA] deactivate");
    }

    public static ApplicationId getAppId() {
        return appId;
    }
}
