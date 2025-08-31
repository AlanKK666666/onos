package nnnmc.seanet.controller.netconfsync.server;

import nnnmc.seanet.controller.netconfsync.client.SubscribeName;
import nnnmc.seanet.controller.netconfsync.listeners.SyncInterfaceEventListener;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.InterfaceListener;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.rpc.NetconfRpcMessageFactory;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * <pre>
 *  服务端订阅信息，接受客户端订阅请求，并根据订阅内容，将事件结果返回到客户端。
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.0.0.0
 **/
public class ServerSubscribeService {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(ServerSubscribeService.class);
    /**
     * netconf消息北向接口
     */
    private final NetconfMessageService netconfMessageService;
    /**
     * 设备北向接口
     */
    private final DeviceService deviceService;
    /**
     * interface 北向接口
     */
    private final InterfaceService interfaceService;
    /**
     * 设备事件监听器
     */
    private final DeviceListener deviceListener;
    private InterfaceListener interfaceListener;

    public ServerSubscribeService(NetconfMessageService netconfMessageService, DeviceService deviceService,
                                  InterfaceService interfaceService, DeviceListener deviceListener) {
        this.netconfMessageService = netconfMessageService;
        this.deviceService = deviceService;
        this.interfaceService = interfaceService;
        this.deviceListener = deviceListener;
        this.interfaceListener = new SyncInterfaceEventListener(deviceService, netconfMessageService);
    }


    /**
     * netconf服务端收到订阅请求。如果订阅名称对应的时间间隔为0，则表示采用事件触发进行通知；
     * 如果订阅名称对应的时间间隔不为0，则表示采用定时查询获取结果进行通知；
     *
     * @param request   订阅请求
     */
    public void receiveSubscribe(RpcRequest request) {
        // 收到请求后先回OK
        netconfMessageService.sendRpcReply(NetconfRpcMessageFactory.newRpcReplyOk(request.getMessageId()));
        Map<String, String> subscribeContent = request.getContent();
        for (String key : subscribeContent.keySet()) {
            SubscribeName subscribe = SubscribeName.getSubscribe(key);
            // TODO 是否有必要支持根据时间间隔进行订阅
            //int interval = Integer.parseInt(subscribeContent.get(key));
            switch (subscribe) {
                case CLUSTER_IP:
                    dealSubscribeClusterIp(0);
                    break;
                case POF_DEVICE:
                    dealSubscribePofDevice();
                    break;
                case LN_BANDWIDTH:
                    dealSubscribeLnBandwidth(0);
                    break;
                default:
                    LOGGER.error("unsupport subscribe Type: {}", subscribe.name());
                    break;
            }
        }
    }

    /**
     * 处理集束IP变化的订阅请求，创建定时任务或监听器
     * @param interval
     */
    private void dealSubscribeClusterIp(int interval) {
        if (interval == 0) {
            interfaceService.addListener(interfaceListener);
        } else {
            // TODO 创建定时任务，调用接口查询集束IP信息并进行通知
        }
    }

    /**
     * 收到订阅pof设备信息，添加listener监听pof设备事件，
     * 事件发生后发送netconf通知
     */
    private void dealSubscribePofDevice() {
        deviceService.addListener(deviceListener);
    }

    /**
     * TODO ：不用上报带宽信息，暂时不用
     *
     * @param interval
     */
    private void dealSubscribeLnBandwidth(int interval) {
        // 暂时不需要上报带宽信息
        LOGGER.warn("unimplement this notification, todo");
    }

    /**
     * 卸载应用时移除listerners
     */
    public void removeListeners() {
        deviceService.removeListener(deviceListener);
        interfaceService.removeListener(interfaceListener);
    }


}
