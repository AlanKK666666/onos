package nnnmc.seanet.controller.initA;

import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.cluster.ClusterService;
import org.onosproject.core.ApplicationId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.stream.StreamSupport;

public class InitDeviceFlowTableListener implements DeviceFlowTableListener {
    private static final Logger log = LoggerFactory.getLogger(InitDeviceFlowTableListener.class);
    private static FlowRuleSender flowRuleSender;
    private MastershipService mastershipService;
    private ApplicationId appId;
    private ClusterService clusterService;
    private FlowRuleService flowRuleService;

    InitDeviceFlowTableListener(MastershipService mastershipService,
                                FlowRuleSender flowRuleSender,
                                ApplicationId appId,
                                ClusterService clusterService,
                                FlowRuleService flowRuleService) {
        this.mastershipService = mastershipService;
        InitDeviceFlowTableListener.flowRuleSender = flowRuleSender;
        this.appId = appId;
        this.clusterService = clusterService;
        this.flowRuleService = flowRuleService;
    }

    @Override
    public void event(DeviceFlowTableEvent event) {
        flowRuleSender.taskExecuteService.schedule(() -> processDeviceEvent(event));
    }

    private void processDeviceEvent(DeviceFlowTableEvent event) {
        DeviceId deviceId = event.subject();
        log.info("[initA] DeviceFlowTableEvent : event={},  event.type()={}.", event.subject(), event.type());

        if(event.type() == DeviceFlowTableEvent.Type.ACTIVED){
            if(!DeviceUtil.isPof(deviceId)){
                log.debug("[initA] skip not pof device,deviceId={}", deviceId);
                return;
            }
            if (!mastershipService.isLocalMaster(deviceId)) {
                log.info("[initA] skip not master device,deviceId={}", deviceId);
                return;
            }
            if (clusterService.isSingleNode()) {
                initWithSingleNode(deviceId);
            } else {
                initWithMultiNode(deviceId);
            }
        }
    }

    private void startInitDeviceFlowRules(DeviceId deviceId) {
        flowRuleSender.initTableBuildProcess(deviceId);
        MetricsCollector.startDevice(deviceId, "device_activated");
        flowRuleSender.sendFlowRules(deviceId,appId);
        log.info("[initA] init start deviceId={}",deviceId);
    }

    private void initWithSingleNode(DeviceId deviceId) {
        log.info("[initA] init with single node for deviceId={}", deviceId);
        Iterable<FlowEntry> flowEntries = flowRuleService.getFlowEntries(deviceId);
        FlowRule[] flows = StreamSupport.stream(flowEntries.spliterator(), false).toArray(FlowRule[]::new);
        log.info("[initA] remove flowrule when device online or change to master, size={}", flows.length);
        flowRuleService.removeFlowRules(flows);
        startInitDeviceFlowRules(deviceId);
    }

    private void initWithMultiNode(DeviceId deviceId) {
        log.info("[initA] init with multi node for deviceId={}", deviceId);
        flowRuleSender.initTableBuildProcess(deviceId);
        MetricsCollector.startDevice(deviceId, "device_activated_precheck");
        flowRuleSender.sendFlowRules(deviceId,appId, true);
        log.info("[initA] init start deviceId={} with precheck",deviceId);
    }
}
