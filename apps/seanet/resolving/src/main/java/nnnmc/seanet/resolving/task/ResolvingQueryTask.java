package nnnmc.seanet.resolving.task;

import nnnmc.seanet.controller.util.CheckDevice;
import nnnmc.seanet.resolving.dao.DeviceInterfDAO;
import nnnmc.seanet.resolving.service.DeviceResolvingActions;
import nnnmc.seanet.resolving.service.impl.P4DeviceResolvingActions;
import nnnmc.seanet.resolving.util.AppContextUtil;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.packet.PacketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2022/12/5 14:41
 * 查询解析结果<br>
 * 定时发送packet out，请求查询
 */
public class ResolvingQueryTask implements Runnable {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final DeviceService deviceService;
    private final MastershipService mastershipService;
    private final DeviceResolvingActions deviceresolvingActions;

    public ResolvingQueryTask(DeviceService deviceService, MastershipService mastershipService, PacketService packetService, FlowRuleService flowRuleService) {
        this.deviceService = deviceService;
        this.mastershipService = mastershipService;
        //actions
        deviceresolvingActions = new P4DeviceResolvingActions(packetService, flowRuleService);
    }

    @Override
    public void run() {
        try {
            for (Device device : deviceService.getAvailableDevices()) {
                DeviceId deviceId = device.id();
                NodeId master = mastershipService.getMasterFor(deviceId);
                //p4设备,定时下发packet out，进行解析查询
                if (canProcess(deviceId, master)) {
                    //获取出绑定的接口
                    Interface interf = DeviceInterfDAO.getDeviceInterf(deviceId);
                    if (interf == null) {
                        //设备还未绑定接口，不处理
                        continue;
                    }
                    //获取出绑定的接口
                    deviceresolvingActions.queryPacketOut(deviceId, interf);
                }
            }
        } catch (Exception e) {
            log.error("[task run] err:{} e:", e.getMessage(), e);
        }
    }

    private static boolean canProcess(DeviceId deviceId, NodeId master) {
        return AppContextUtil.isSameNode(master) && CheckDevice.checkP4(deviceId);
    }
}
