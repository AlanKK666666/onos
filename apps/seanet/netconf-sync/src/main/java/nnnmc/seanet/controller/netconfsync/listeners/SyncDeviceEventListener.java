package nnnmc.seanet.controller.netconfsync.listeners;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.netconfsync.client.ClientSubscribeService;
import nnnmc.seanet.controller.netconfsync.client.SubscribeName;
import nnnmc.seanet.controller.netconfsync.service.ConfigSendService;
import nnnmc.seanet.utils.json.JsonUtil;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.ControllerRole;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceEvent;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.rpc.RpcNotification;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.core.JsonProcessingException;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *  中心控制器使用，监听pof设备上线或更新，下发中心控制器配置config.json到区域控制器
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class SyncDeviceEventListener implements DeviceListener {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(SyncDeviceEventListener.class);
    /**
     * config.json中的common
     */
    private static final String CONFIG_KEY_COMMON = "common";
    private final NetconfMessageService netconfMessageService;

    private final ClientSubscribeService clientSubscribeService;

    private final ControllerRole role;

    private final DeviceService deviceService;

    private final ConfigService configService;

    private final ConfigSendService configSendService;

    public SyncDeviceEventListener(NetconfMessageService netconfMessageService,
                                   ClientSubscribeService clientSubscribeService,
                                   ControllerRole role, DeviceService deviceService,
                                   ConfigService configService, ConfigSendService configSendService) {
        this.netconfMessageService = netconfMessageService;
        this.clientSubscribeService = clientSubscribeService;
        this.role = role;
        this.deviceService = deviceService;
        this.configService = configService;
        this.configSendService = configSendService;
    }

    @Override
    public void event(DeviceEvent event) {
        LOGGER.info("DeviceEvent device {} ,event type={}", event.subject().id(), event.type());
        switch (event.type()) {
            case DEVICE_AVAILABILITY_CHANGED:
            case DEVICE_ADDED:
                if (deviceService.isAvailable(event.subject().id())) {
                    dealDeviceOnline(event);
                }
                break;
            default:
                break;
        }
    }

    /**
     * 处理设备上线事件，如果是区域控制器，则发送pof设备上线的notification到客户端
     * 如果是中心控制器，则发送netconf注册请求，同时发送config.json配置到区域控制器
     *
     * @param event 设备上线事件
     */
    private void dealDeviceOnline(DeviceEvent event) {
        if (role == ControllerRole.REGION_CONTROLLER) {
            Device device = event.subject();
            RpcNotification notification = new RpcNotification();
            notification.setSubscribeName(SubscribeName.POF_DEVICE.getSubscribeName());
            notification.setNamespace(SubscribeName.POF_DEVICE.getNamespace());
            try{
                ObjectNode contentNode = JsonUtil.createNode(JsonUtil.writeValueAsString(device));
                contentNode.put("id",device.id().toString());
                notification.setContent(JsonUtil.writeValueAsString(contentNode));
            } catch (JsonProcessingException e) {
                LOGGER.error("parse pof device info json error", e);
            }
            LOGGER.debug("netconf server receive pof device add or update, send notification: {}", notification);
            netconfMessageService.sendNotification(notification);
        } else if (role == ControllerRole.CENTER_CONTROLLER && DeviceUtil.isNetconf(event.subject().id())) {
            LOGGER.info("region controller change to availiable,create subscribe and send config. deviceId={}",
                    event.subject().id());
            for (SubscribeName subscribe : SubscribeName.getDefaultSubscribeNames()) {
                clientSubscribeService.subscribe(event.subject().id(),
                        subscribe.getSubscribeName(), subscribe.getNamespace());
            }
            configSendService.sendBusinessConfig2Region(event.subject().id());
        }
    }

}
