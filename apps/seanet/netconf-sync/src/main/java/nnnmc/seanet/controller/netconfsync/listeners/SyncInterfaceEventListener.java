package nnnmc.seanet.controller.netconfsync.listeners;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.controller.netconfsync.client.SubscribeName;
import nnnmc.seanet.utils.json.JsonUtil;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.rpc.RpcNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * <pre>
 *  监听Interface事件，感知集束IP变化事件
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class SyncInterfaceEventListener implements InterfaceListener {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(SyncInterfaceEventListener.class);

    private final DeviceService deviceService;

    private final NetconfMessageService messageService;

    public SyncInterfaceEventListener(DeviceService deviceService, NetconfMessageService messageService) {
        this.deviceService = deviceService;
        this.messageService = messageService;
    }

    @Override
    public boolean isRelevant(InterfaceEvent event) {
        return event.type() == InterfaceEvent.Type.INTERFACE_ADDED ||
                event.type() == InterfaceEvent.Type.INTERFACE_UPDATED;
    }

    @Override
    public void event(InterfaceEvent event) {
        Interface intf = event.subject();
        DeviceId deviceId = intf.connectPoint().deviceId();
        Device device = deviceService.getDevice(deviceId);
        if (Objects.isNull(device)) {
            LOGGER.warn("device is null, {} not in current node, ignore", deviceId);
            return;
        }
        if (device.nodeType() == Device.NodeType.LITTLE_NODE) {
            RpcNotification notification = new RpcNotification();
            notification.setSubscribeName(SubscribeName.CLUSTER_IP.getSubscribeName());
            notification.setNamespace(SubscribeName.CLUSTER_IP.getNamespace());
            notification.setContent(createClusterIpContent(intf));
            LOGGER.info("netconf server little node IP add or update, send netconf notification:{}", notification);
            messageService.sendNotification(notification);
        }
    }

    /**
     * 创建集束IP的
     *
     * @param intf  小节点更新的IP信息
     * @return  json结构
     */
    private String createClusterIpContent(Interface intf) {
        ObjectNode node = JsonUtil.createNode();
        node.put("deviceId", intf.connectPoint().deviceId().toString());
        node.put("ispType", intf.ispType());
        node.put("clusterIp", intf.ipAddressesList().get(0).ipAddress().toString());
        return node.toPrettyString();
    }
}
