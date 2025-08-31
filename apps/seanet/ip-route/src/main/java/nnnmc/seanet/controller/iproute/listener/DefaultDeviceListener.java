package nnnmc.seanet.controller.iproute.listener;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.iproute.bean.AppAlarmType;
import nnnmc.seanet.controller.iproute.bean.PofPortState;
import nnnmc.seanet.controller.iproute.service.IpRouteAppService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.apache.commons.lang3.StringUtils;
import org.onosproject.cluster.ClusterService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Annotations;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostAdminService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2023/11/9 17:34
 * DefaultDeviceListener
 */
@Component(immediate = true)
public class DefaultDeviceListener implements DeviceListener {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IpRouteAppService ipRouteAppService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostAdminService hostAdminService;

    @Activate
    public void activate(ComponentContext context) {
        deviceService.addListener(this);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        deviceService.removeListener(this);
    }

    @Override
    public void event(DeviceEvent event) {
        log.info("DeviceEvent = {}", event);
        systemService.schedule(() -> {
            Device device = event.subject();
            DeviceId deviceId = device.id();
            if (!DeviceUtil.isPof(deviceId)) {
                log.debug("skip not pof device,deviceId={}", deviceId);
                return;
            }
            if (!mastershipService.isLocalMaster(deviceId)) {
                log.debug("skip not master device,deviceId={}", deviceId);
                return;
            }
            //端口不可用时触发告警
            portStateChangeAlarmIfNeed(event, device);
            //设备离线清除邻接表信息
            deviceOfflineClearRouteInfo(event, device);
            //设备可用状态变更，触发告警
            deviceStateChangeAlarmIfNeed(event, device);

            //设备初始化
            if (event.type() == DeviceEvent.Type.DEVICE_TABLE_READY) {
                ipRouteAppService.initDevice(device);
            }

            if (event.type() == DeviceEvent.Type.PORT_UPDATED && !event.port().isEnabled()) {
                //调用网管接口触发告警
                systemService.sendAlarm(AppAlarmType.DEVICE_PORT_UNAVAILABLE, "deviceId=" + device.id().toString());
            }
        });
    }

    private void deviceStateChangeAlarmIfNeed(DeviceEvent event, Device device) {
        if (event.type() == DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED) {
            boolean available = deviceService.isAvailable(device.id());
            String alarmContent = "deviceId=" + device.id() + ((available) ? " online" : " offline");
            systemService.sendAlarm(AppAlarmType.DEVICE_AVAILABLE_CHANGED, alarmContent);
        }
    }

    private void deviceOfflineClearRouteInfo(DeviceEvent event, Device device) {
        if (event.type() == DeviceEvent.Type.DEVICE_AVAILABILITY_CHANGED
                || event.type() == DeviceEvent.Type.DEVICE_REMOVED
                || event.type() == DeviceEvent.Type.PORT_REMOVED
                || event.type() == DeviceEvent.Type.DEVICE_ADDED) {
            log.info("clearRouteInfo,deviceId={},eventType={}", device.id(), event.type());
            routeService.clearRouteInfo(device.id());
        } else if (event.type() == DeviceEvent.Type.DEVICE_TABLE_READY && clusterService.isSingleNode()) {
            // bugid,3575.收到tableReady时，如果发现此控制器以单点运行，则删除数据库中此设备的邻接表记录
            // 处理的情况为：
            // 1.重启设备前，此设备下发index=0的57表项，且存在数据库中，如为0
            // 2.重启设备后，此设备收到其他主机的NS包触发HOST学习，获取出index为0
            //   由此触发了表项覆盖
            log.info("clearRouteInfo,deviceId={},eventType={}", device.id(), event.type());
            routeService.clearRouteInfo(device.id());
        } else {
            log.debug("do nothing,deviceId={},eventType={}", device.id(), event.type());
        }
    }

    private void portStateChangeAlarmIfNeed(DeviceEvent event, Device device) {
        if (event.type() == DeviceEvent.Type.PORT_UPDATED) {
            Annotations annotations = event.port().annotations();
            String portState = annotations.value("portState");
            if (StringUtils.equalsAny(portState, PofPortState.LINK_DOWN.stateStr(), PofPortState.BLOCKED.stateStr())) {
                String content = "deviceId=" + device.id() + ",portState=" + portState;
                systemService.sendAlarm(AppAlarmType.PORT_STATE_CHANGE, content);
            }
        }
    }

}
