package nnnmc.seanet.multicast.listener;

import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InternalDeviceListener implements DeviceListener {
    private final Logger log = LoggerFactory.getLogger(getClass());

    protected DeviceService deviceService;

    protected MulticastService multicastService;

    protected TaskExecuteService taskExecuteService;

    private InternalDeviceListener() {
    }

    public InternalDeviceListener(DeviceService deviceService,
                                  MulticastService multicastService, TaskExecuteService taskExecuteService) {
        this.deviceService = deviceService;
        this.multicastService = multicastService;
        this.taskExecuteService = taskExecuteService;
    }

    @Override
    public void event(DeviceEvent event) {
        Device device = event.subject();
        DeviceId deviceId = device.id();

        switch (event.type()) {
            case DEVICE_TABLE_READY: {
                if (!ClusterHelper.checkPofAndMaster(deviceId)) {
                    log.info("{} {}, is not master, not process", deviceId, event.type());
                    return;
                }
                boolean deviceIsAvailable = deviceService.isAvailable(deviceId);
                log.info("process device event, deviceId={}, isAvailable={}", deviceId, deviceIsAvailable);
                if (!deviceIsAvailable) {
                    break;
                } else {
                    if (device.isTableReady()) {
                        log.info("device :{} DEVICE_TABLE_READY", deviceId);
                        taskExecuteService.schedule(() -> processTableReadyEvent(event));
                    } else {
                        log.info("device :{} is available but table not ready.", deviceId);
                    }
                }
            }
            break;
            case DEVICE_AVAILABILITY_CHANGED: {
                taskExecuteService.schedule(() -> processDeviceOfflineEvent(event));
            }
            break;

            default:
                break;
        }
    }

    private void processTableReadyEvent(DeviceEvent event) {
        multicastService.processTableReady(event.subject());
    }

    private void processDeviceOfflineEvent(DeviceEvent event) {
        DeviceId deviceId = event.subject().id();
        boolean available = deviceService.isAvailable(deviceId);
        // 节点在集群模式下线时，由master_change事件处理
        if (!available && !ClusterHelper.isSingleNode()) {
            log.info("{} offline in cluster, process by masterChange event", deviceId);
            return;
        }
        multicastService.updateDevice(deviceId, available);
    }
}
