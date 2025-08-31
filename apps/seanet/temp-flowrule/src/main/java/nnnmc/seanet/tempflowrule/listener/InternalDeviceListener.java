package nnnmc.seanet.tempflowrule.listener;

import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.tempflowrule.service.AvailableDeviceService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ExecutorService;

/**
 * @author puhaiyang
 * @since 2022/12/1 22:04
 * InternalDeviceListener
 */
public class InternalDeviceListener implements DeviceListener {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final ExecutorService executor;
    /**
     * 设备接口
     */
    private final DeviceService deviceService;

    private final InterfaceService interfaceService;

    private final AvailableDeviceService availableDeviceService;

    private final FlowRuleCache tableSentCache;
    private final FlowRuleCache tableInstalledCache;
    private final FlowRuleCache instructionBlockSentCache;
    private final FlowRuleCache instructionBlockInstalledCache;
    private final FlowRuleCache flowEntrySentCache;

    public InternalDeviceListener(ExecutorService executorService, DeviceService deviceService, InterfaceService interfaceService,
                                  AvailableDeviceService availableDeviceService, FlowRuleCache tableSentCache,
                                  FlowRuleCache tableInstalledCache, FlowRuleCache instructionBlockSentCache,
                                  FlowRuleCache instructionBlockInstalledCache, FlowRuleCache flowEntrySentCache) {
        this.executor = executorService;
        this.deviceService = deviceService;
        this.interfaceService = interfaceService;
        this.availableDeviceService = availableDeviceService;
        this.tableSentCache = tableSentCache;
        this.tableInstalledCache = tableInstalledCache;
        this.instructionBlockSentCache = instructionBlockSentCache;
        this.instructionBlockInstalledCache = instructionBlockInstalledCache;
        this.flowEntrySentCache = flowEntrySentCache;
    }

    @Override
    public void event(DeviceEvent event) {
        if (event.type() == DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED) {
            DeviceId deviceId = event.subject().id();
            if (!CheckDevice.checkPof(deviceId)) {
                return;
            }

            log.debug("seanet222  deviceId={}, deviceService.isAvailable(deviceId)={}, tableInstalledCache.size(deviceId)={}",
                    deviceId, deviceService.isAvailable(deviceId), tableInstalledCache.size(deviceId));
            if (!deviceService.isAvailable(deviceId)) {
                flowEntrySentCache.remove(deviceId);

                instructionBlockSentCache.remove(deviceId);
                tableSentCache.remove(deviceId);

                instructionBlockInstalledCache.remove(deviceId);
                tableInstalledCache.remove(deviceId);

                log.debug("init DeviceEvent : deviceId={}, event.type()={}, event.subject()={}, tableInstalledCache.size(deviceId)={}.",
                        deviceId, event.type(), event.subject(), tableInstalledCache.size(deviceId));
            }
        }
    }

}
