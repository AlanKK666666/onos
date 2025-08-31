package nnnmc.seanet.stealth.device;


import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthDeviceService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 *
 * 设备的上下线监听
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/

public class StealthDeviceListener implements DeviceListener {

  /**
   * 日志
   */
  private static final Logger log = LoggerFactory.getLogger(StealthDeviceListener.class);


  /**
   * 设备服务接口
   */
  private final DeviceService deviceService;
  private final StealthDeviceService stealthDeviceService;
  private final TaskExecuteService taskExecuteService;
  private final StealthConfigService stealthConfigService;
  private final MastershipService mastershipService;

  /**
   * 构造方法
   *
   */
  public StealthDeviceListener(
          DeviceService deviceService,
          StealthDeviceService stealthDeviceService,
          TaskExecuteService taskExecuteService,
          StealthConfigService stealthConfigService,
          MastershipService mastershipService

  ){
    this.deviceService = deviceService;
    this.stealthDeviceService = stealthDeviceService;
    this.taskExecuteService = taskExecuteService;
    this.stealthConfigService = stealthConfigService;
    this.mastershipService = mastershipService;
  }

  @Override
  public void event(DeviceEvent event) {
    Device device = (Device)event.subject();
    if (mastershipService.isLocalMaster(device.id())){
      taskExecuteService.schedule(
        new StealthDeviceEventTask(
                deviceService,
                stealthDeviceService,
                event
        ));
    }else {
      log.debug("receive device:{} event:{} but not master.", device, event);
    }
  }
}
