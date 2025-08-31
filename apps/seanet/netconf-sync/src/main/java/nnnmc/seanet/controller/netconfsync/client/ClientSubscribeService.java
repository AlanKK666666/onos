package nnnmc.seanet.controller.netconfsync.client;

import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.NetworkStatusService;
import org.onosproject.net.netconf.rpc.Operation;
import org.onosproject.net.netconf.rpc.RpcNotification;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <pre>
 *  netconf客户端订阅服务实现，用于发起订阅请求到服务端
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.0.0.0
 **/
public class ClientSubscribeService {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientSubscribeService.class);

    private final NetconfMessageService netconfMessageService;

    private final DeviceService deviceService;

    private final NetworkStatusService networkStatusService;

    public ClientSubscribeService(NetconfMessageService netconfMessageService, DeviceService deviceService,
                                  NetworkStatusService networkStatusService) {
        this.netconfMessageService = netconfMessageService;
        this.deviceService = deviceService;
        this.networkStatusService = networkStatusService;
    }


    /**
     * 创建订阅请求
     */
    public void createSubscribe() {
        List<SubscribeName> defaultSubscribeList = SubscribeName.getDefaultSubscribeNames();
        for (Device device : deviceService.getAvailableDevices()) {
            if (DeviceUtil.isNetconf(device.id())) {
                for (SubscribeName name : defaultSubscribeList) {
                    subscribe(device.id(), name.getSubscribeName(), name.getNamespace());
                }
            }
        }
    }

    /**
     * 发起netconf订阅请求到区域控制器
     *
     * @param deviceId      区域控制器设备ID
     * @param name          订阅名称
     * @param namespace     订阅名称所在的命名空间
     */
    public void subscribe(DeviceId deviceId, String name, String namespace) {
        LOGGER.info("create netconf subscribtion for name={}, namespace={}", name, namespace);
        RpcRequest request = new RpcRequest();
        request.setOperation(Operation.CREATE_SUBSCRIPTION);
        Map<String, String> subscribe = new HashMap<>();
        subscribe.put(name, namespace);
        request.setContent(subscribe);
        netconfMessageService.sendRpcRequest(deviceId, request);
    }

    /**
     * 收到服务端发的netconf通知信息，将这些信息同步到其他区域控制器
     *
     * @param notification  通知内容
     */
    public void receiveNotification(RpcNotification notification) {
        SubscribeName subscribe = SubscribeName.getSubscribe(notification.getSubscribeName());
        switch (subscribe) {
            case POF_DEVICE:
                // TODO 存储同步的netconf信息，北向接口存储到core的网络状态管理模块或者持久化到redis
                networkStatusService.addOrUpdatePofDeviceInfo(notification.getContent());
                break;
            case CLUSTER_IP:
                // TODO 集束IP同步到其他区域控制器，发送sync-status请求
                LOGGER.info("unimplement this, only print cluster ip:{}", notification);
                break;
            case LN_BANDWIDTH:
                // TODO 同步到其他区域控制器，发送sync-status请求
                LOGGER.info("unimplement this, only print ln-banwidth:{}", notification);
                break;
            default:
                LOGGER.error("unhandled for notification of subscribe:{}", subscribe.name());
                break;
        }
    }

}
