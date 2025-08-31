package nnnmc.seanet.controller.netconfsync.listeners;

import nnnmc.seanet.controller.netconfsync.client.ClientSubscribeService;
import nnnmc.seanet.controller.netconfsync.server.ServerSubscribeService;
import org.onosproject.net.netconf.NetconfMessageEvent;
import org.onosproject.net.netconf.NetconfMessageEventListener;
import org.onosproject.net.netconf.rpc.RpcNotification;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *  netconf事件监听，接受平台回调的消息
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.0.0.0
 **/
public class NetconfSyncListener implements NetconfMessageEventListener {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfSyncListener.class);

    private final ClientSubscribeService clientSubscribeService;

    private final ServerSubscribeService serverSubscribeService;

    public NetconfSyncListener(ClientSubscribeService clientSubscribeService, ServerSubscribeService serverSubscribeService) {
        this.clientSubscribeService = clientSubscribeService;
        this.serverSubscribeService = serverSubscribeService;
    }


    @Override
    public void post(NetconfMessageEvent event) {
        switch (event.type()) {
            case SYNC_STATUS:
                // netconf客户端同步过来的其他区域的配置信息，需要存储到平台的网络状态管理模块
                RpcRequest syncStatusRequest = (RpcRequest) event.subject();
                // TODO 暂时不同步
                break;
            case NOTIFICATION:
                // 客户端收到服务端法来的notification，需将该信息同步到其他区域控制器
                RpcNotification notification = (RpcNotification) event.subject();
                clientSubscribeService.receiveNotification(notification);
                break;
            case CREATE_SUBSCRIBTION:
                // 服务端收到客户端发起的订阅请求，创建对应的监听器或者定时任务。
                RpcRequest request = (RpcRequest) event.subject();
                serverSubscribeService.receiveSubscribe(request);
                break;
            case EDIT_CONFIG:
                //edit-config 目前是在ConfigManager里面监听该事件并进行处理，因为配置下发才会用edit-config
                LOGGER.debug("edit-config should't handle here, ignore it");
                break;
            default:
                LOGGER.error("unhandled netconf message event, type={}", event.type());
                break;
        }
    }

}
