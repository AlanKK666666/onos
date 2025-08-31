package nnnmc.seanet.overlay;

import nnnmc.seanet.overlay.flowrulesender.OverlayRuleSender;
import nnnmc.seanet.overlay.service.OverlayMongoService;
import org.onosproject.net.DeviceId;
import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.mastership.MastershipService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 监听设备流表ready事件，并下发指令块和表项
 *
 * @author xiewei
 * @date 2023/11/25
 * @since SeaCentralCtl 1.4.0
 **/
public class OverlayDeviceListener implements DeviceListener{
    private static final Logger log = LoggerFactory.getLogger(OverlayDeviceListener.class);
    private OverlayRuleSender ruleSender;
    private DeviceService deviceService;
    private OverlayMongoService overlayMongoService;
    private TaskExecuteService taskExecuteService;
    private MastershipService mastershipService;
    public OverlayDeviceListener(OverlayRuleSender ruleSender, DeviceService deviceService, OverlayMongoService overlayMongoService, TaskExecuteService taskExecuteService, MastershipService mastershipService){
        this.ruleSender = ruleSender;
        this.deviceService = deviceService;
        this.overlayMongoService = overlayMongoService;
        this.taskExecuteService = taskExecuteService;
        this.mastershipService = mastershipService;
    }

    @Override
    public void event(DeviceEvent event) {
        switch (event.type()) {
            case DEVICE_TABLE_READY:
            {
                log.info("event.type()={}.",event.type());
                taskExecuteService.schedule(()->processTableReadyEvent(event));
            }
            break;
            case DEVICE_AVAILABILITY_CHANGED:
            {
                log.info("event.type()={}.",event.type());
                taskExecuteService.schedule(()->processDeviceOfflineEvent(event));
            }
            break;
            default:
                break;
        }
    }

    /**
     * 创建并添加指令块任务和表项任务
     *
     * @param event
     */
    private void processTableReadyEvent(DeviceEvent event) {
        DeviceId deviceId = event.subject().id();
        if(!DeviceUtil.isPof(deviceId)){
            log.info("device event but not pof. deviceId={}, event.type()={}.",deviceId,event.type());
            return;
        }
        if(!mastershipService.isLocalMaster(deviceId)){
            log.info("device event but not master. deviceId={}, event.type()={}.",deviceId,event.type());
            return;
        }
        ruleSender.initDevice(deviceId);
    }
    /**
     * 发送设备下线警告
     *
     * @param event
     */
    private void processDeviceOfflineEvent(DeviceEvent event) {
        DeviceId deviceId = event.subject().id();
        if(!DeviceUtil.isPof(deviceId)){
            log.info("device event but not pof. deviceId={}, event.type()={}.",deviceId,event.type());
            return;
        }
        if(!mastershipService.isLocalMaster(deviceId)){
            log.info("device event but not master. deviceId={}, event.type()={}.",deviceId,event.type());
            return;
        }
        if (!deviceService.isAvailable(deviceId)) {
            OverlayUtil.getInstance().sendNodeOfflineAlarm(deviceId);
        }
    }
}
