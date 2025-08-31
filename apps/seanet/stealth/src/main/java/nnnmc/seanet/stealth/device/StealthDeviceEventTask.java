package nnnmc.seanet.stealth.device;

import nnnmc.seanet.stealth.api.StealthDeviceService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthDeviceEventTask implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(StealthDeviceEventTask.class);

    private final DeviceService deviceService;
    private final StealthDeviceService stealthDeviceService;
    private final DeviceEvent event;


    StealthDeviceEventTask(
            DeviceService deviceService,
            StealthDeviceService stealthDeviceService,
            DeviceEvent event
    ){
        this.deviceService = deviceService;
        this.stealthDeviceService = stealthDeviceService;
        this.event = event;
    }

    @Override
    public void run() {
        if (event.type() == DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED) {
            //处理设备可用状态变化
            Device device = (Device)event.subject();
            processDeviceStatusChange(device);
        }

        if (event.type() ==  DeviceEvent.Type.DEVICE_TABLE_READY) {
            Device device = (Device)event.subject();
            DeviceId deviceId = device.id();
            boolean deviceIsAvailable = deviceService.isAvailable(deviceId);
            log.info("process device event,deviceId={},isAvailable={}", deviceId, deviceIsAvailable);
            if (deviceIsAvailable) {
                if (device.isTableReady()){
                    stealthDeviceService.deviceOnline(deviceId);
                    log.info("device :{} online", deviceId);
                }else {
                    log.info("device :{} is available but table not ready.", deviceId);
                }
            }
        }
    }
    private synchronized void  processDeviceStatusChange(Device device) {
        DeviceId deviceId = device.id();
        boolean deviceIsAvailable = deviceService.isAvailable(deviceId);
        log.info("process device event,deviceId={},isAvailable={} isTableReady: {}", deviceId, deviceIsAvailable, device.isTableReady());
        if (!deviceIsAvailable) {
            stealthDeviceService.deviceOffline(deviceId);
            log.info("device :{} status change to offline", deviceId);
        }
    }

}