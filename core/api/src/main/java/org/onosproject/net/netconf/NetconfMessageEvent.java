package org.onosproject.net.netconf;

import org.onosproject.event.AbstractEvent;

/**
 * <pre>
 *  netconf消息事件，
 *  如果是服务端，则是将收到客户端发送过来的消息转化成对应的事件，通知到上层。
 *  如果是客户端，则是将服务端响应的消息转化成事件通知到上层。
 *
 *  每种类型对应的事件内容不一样，需要根据事件类型进行强转，具体事件类型对应的subject对象如下：
 *  GET_CONFIG:{@link org.onosproject.net.netconf.rpc.RpcRequest}
 *  EDIT_CONFIG:{@link org.onosproject.net.netconf.rpc.RpcRequest}
 *  SYNC_STATUS:{@link org.onosproject.net.netconf.rpc.RpcRequest}
 *  CREATE_SUBSCRIBTION:{@link org.onosproject.net.netconf.rpc.RpcRequest}
 *  NOTIFICATION:{@link org.onosproject.net.netconf.rpc.RpcNotification}
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class NetconfMessageEvent extends AbstractEvent<NetconfMessageEvent.Type, Object> {

    public NetconfMessageEvent(Type type, Object subject) {
        super(type, subject);
    }

    public enum Type {
        /**
         * <get-config>获取配置对应的rpc请求事件
         */
        GET_CONFIG,
        /**
         * <edit-config>下发配置对应的rpc事件
         */
        EDIT_CONFIG,
        /**
         * <sync-status>状态同步请求对应的rpc事件
         */
        SYNC_STATUS,
        /**
         * <create-subscribtion>订阅请求对应的prc事件
         */
        CREATE_SUBSCRIBTION,
        /**
         * <notificaiton>通知对应的事件
         */
        NOTIFICATION;
    }
}
