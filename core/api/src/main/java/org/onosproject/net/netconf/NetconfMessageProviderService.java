package org.onosproject.net.netconf;

import org.onosproject.net.netconf.rpc.RpcNotification;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.onosproject.net.provider.ProviderService;

/**
 * <pre>
 *  netconf message provider servide，用于provider层传递消息到core层
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfMessageProviderService extends ProviderService<NetconfMessageProvider> {

    /**
     * 处理服务端收到的rpc请求
     *
     * @param rpcRequest    服务端收到的rpc请求
     */
    void handleRpcRequest(RpcRequest rpcRequest);

    /**
     * 处理客户端收到的notification信息
     *
     * @param notification  服务端发送过来的通知事件内容
     */
    void handleNotification(RpcNotification notification);
}
