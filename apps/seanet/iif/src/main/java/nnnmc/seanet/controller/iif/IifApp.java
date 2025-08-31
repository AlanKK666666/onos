package nnnmc.seanet.controller.iif;

import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.packet.PacketPriority;
import org.onosproject.net.packet.PacketProcessor;
import org.onosproject.net.packet.PacketService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * IIF-SDN 应用：无保障（不确认/不重试），按需触发下发。
 */
@Component(immediate = true, enabled = true)
public class IifApp {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;

    private ApplicationId appId;
    private PacketProcessor processor;
    private IifSequenceFactory sequence;
    private IifFlowRuleListener flowListener;

    @Activate
    public void activate(ComponentContext ctx) {
        appId = coreService.registerApplication("org.onosproject.iif");
    sequence = new IifSequenceFactory(IifProfile.FULL);
    processor = new IifPacketProcessor(flowRuleService, sequence, appId);
        packetService.addProcessor(processor, PacketPriority.CONTROL.priorityValue());
    flowListener = new IifFlowRuleListener(appId);
    flowRuleService.addListener(flowListener);

        // 记录设备启动起点（不主动装表）
        deviceService.getAvailableDevices().forEach(this::markStartIfPof);
        log.info("[iif] activated");
    }

    @Deactivate
    public void deactivate(ComponentContext ctx) {
        if (processor != null) {
            packetService.removeProcessor(processor);
            processor = null;
        }
        if (flowListener != null) {
            flowRuleService.removeListener(flowListener);
            flowListener = null;
        }
        log.info("[iif] deactivated");
    }

    private void markStartIfPof(Device device) {
        DeviceId did = device.id();
        if (!DeviceUtil.isPof(did)) return;
        MetricsIif.startDevice(did, "iif_activated");
    }
}
