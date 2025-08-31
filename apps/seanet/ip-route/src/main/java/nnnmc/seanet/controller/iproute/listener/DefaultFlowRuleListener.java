package nnnmc.seanet.controller.iproute.listener;

import nnnmc.seanet.common.bean.FlowRuleIdentity;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.iproute.actions.FlowRuleActions;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.HostId;
import org.onosproject.net.HostLocation;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.HostAdminService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * @author puhaiyang
 * @since 2023/12/05 13:34
 * DefaultFlowRuleListener
 */
@Component(immediate = true)
public class DefaultFlowRuleListener implements FlowRuleListener {
    private final Logger log = LoggerFactory.getLogger(DefaultFlowRuleListener.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleActions flowRuleActions;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostAdminService hostAdminService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Activate
    public void activate(ComponentContext context) {
        flowRuleService.addListener(this);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        flowRuleService.removeListener(this);
    }

    @Override
    public void event(FlowRuleEvent event) {
        systemService.schedule(() -> {
            FlowRule flowRule = event.subject();
            DeviceId deviceId = flowRule.deviceId();
            if (!DeviceUtil.isTableReady(deviceService.getDevice(deviceId))) {
                log.debug("FlowRuleEvent:{},device is not table ready.deviceId={}", event.type().toString(), deviceId);
                return;
            }
            if (!mastershipService.isLocalMaster(deviceId)) {
                log.debug("skip not master device,deviceId={}", deviceId);
                return;
            }
            FlowRuleIdentity flowRuleIdentity = FlowRuleIdentity.valueOf(flowRule);
            if (event.type() == FlowRuleEvent.Type.RULE_ADDED) {
                flowRuleActions.sendSuccess(flowRuleIdentity);
            } else if (event.type() == FlowRuleEvent.Type.RULE_REMOVED) {
                flowRuleActions.sendSuccess(flowRuleIdentity);
                //邻接表的表项因软超时被删除，需要触发hostRemove事件
                HostId hostId = routeService.getHostId(flowRule);
                if (hostId != null) {
                    log.info("software timeout,hostId = {}", hostId);
                    removeHostOrLocation(hostId, deviceId);
                } else {
                    log.debug("can not found hostId,tableId={},flowRule={}", flowRule.table(), flowRule);
                }
            } else if (event.type() == FlowRuleEvent.Type.RULE_FAILED) {
                flowRuleActions.sendFail(flowRuleIdentity);
                FlowEntry rule = (FlowEntry) flowRule;
                log.info("flowFailed,info={},errType={},errCode={}", flowRuleIdentity, rule.errType(), rule.errCode());
            } else {
                //other case
            }
        });
    }

    private void removeHostOrLocation(HostId hostId, DeviceId deviceId) {
        Host host = hostAdminService.getHost(hostId);
        if (host == null) {
            log.info("removeLocationFromHost,already removed,hostId={},deviceId={}", hostId, deviceId);
            return;
        }
        if (CollectionUtils.isEmpty(host.locations())) {
            log.info("removeLocationFromHost,empty locations,host={},deviceId={}", host, deviceId);
            hostAdminService.removeHost(hostId);
        } else if (host.locations().size() == 1) {
            host.locations().stream()
                    .findFirst()
                    .ifPresent(loc -> {
                        // must present
                        if (loc.deviceId().equals(deviceId)) {
                            log.info("removeLocationFromHost,deviceId matched,host={},deviceId={}", host, deviceId);
                            hostAdminService.removeHost(hostId);
                        } else {
                            log.info("doNothing,deviceId match failed.host={},deviceId={}", host, deviceId);
                        }
                    });
        } else {
            //仅移除host的某个deviceId
            Optional<HostLocation> deviceConnectOpl = host.locations().stream().filter(hLoc -> hLoc.deviceId().equals(deviceId)).findFirst();
            deviceConnectOpl.ifPresent(devLoc -> {
                log.info("removeLocationFromHost,host={},deviceId={}", host, deviceId);
                systemService.getHostProviderService().removeLocationFromHost(hostId, devLoc);
            });
        }
    }
}
