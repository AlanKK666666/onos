package nnnmc.seanet.controller.snmp.agent.listener;

import nnnmc.seanet.controller.snmp.agent.service.SnmpService;
import nnnmc.seanet.controller.snmp.agent.util.SeanetOid;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snmp4j.agent.mo.snmp.NotificationOriginatorImpl;

import java.util.Objects;

/**
 * 监听设备上下线事件
 *
 * @date   2023年3月20日
 * @author luliangwei
 */
public class SnmpAgentDeviceListener implements DeviceListener {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(SnmpAgentDeviceListener.class);

    private final SnmpService snmpService;

    private final MastershipService mastershipService;

    private final DeviceService deviceService;

    private final NodeId local;

    /**
     * 构造
     *
     * @param notificationOriginator .
     * @param snmpService            .
     * @param mastershipService      .
     * @param deviceService          .
     * @param local                  .
     */
    public SnmpAgentDeviceListener(SnmpService snmpService,
                                   MastershipService mastershipService,
                                   DeviceService deviceService,
                                   NodeId local) {
        this.snmpService = snmpService;
        this.mastershipService = mastershipService;
        this.deviceService = deviceService;
        this.local = local;
    }

    @Override
    public void event(DeviceEvent event) {
        DeviceId deviceId = event.subject().id();
        NodeId master = mastershipService.getMasterFor(deviceId);

        switch (event.type()) {
            case DEVICE_AVAILABILITY_CHANGED:
            {
                if(!deviceService.isAvailable(deviceId)) {
                    snmpService.trap(SeanetOid.DEVICE_CHANGE_UNAVALIABLE, deviceId.toString());
                }
            }
            break;

            case PORT_ADDED:
            {
                if(Objects.equals(local, master)) {
                    snmpService.trap(SeanetOid.PORT_ADDED, event.port().toString());
                }
            }
            break;

            case PORT_REMOVED:
            {
                if(Objects.equals(local, master)) {
                    snmpService.trap(SeanetOid.PORT_REMOVED, event.port().toString());
                }
            }
            break;

            default:
                break;
        }
    }
}
