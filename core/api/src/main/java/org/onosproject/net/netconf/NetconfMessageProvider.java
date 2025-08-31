package org.onosproject.net.netconf;

import org.onosproject.net.DeviceId;
import org.onosproject.net.netconf.rpc.RpcNotification;
import org.onosproject.net.netconf.rpc.RpcReply;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.onosproject.net.provider.Provider;

import java.util.concurrent.CompletableFuture;

/**
 * <pre>
 * netconf message provider接口，提供接口给core层调用，用于传递netconf消息到协议层
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfMessageProvider extends Provider {

    /**
     * 客户端调用，用于客户端发起rpc请求到服务端，异步返回响应结果，如果服务端超过配置的超时时间后仍然
     * 没有返回数据，则会超时
     *
     * @param deviceId  netconf设备ID
     * @param request   请求内容
     * @return  异步返回服务端的响应结果
     */
    CompletableFuture<RpcReply> rpcRequest(DeviceId deviceId, RpcRequest request);

    /**
     * 客户端调用，用于客户端发起rpc请求到服务端，同步返回结果，如果服务端超过超时配置的时间后仍然
     * 没有返回数据，则会超时
     *
     * @param deviceId  netconf设备ID
     * @param request   请求内容
     * @return  同步返回服务端的响应结果
     */
    RpcReply rpcRequestSync(DeviceId deviceId, RpcRequest request);

    /**
     * 服务端调用，用于上层应用处理{@link RpcRequest}后，返回给客户端的响应信息
     *
     * @param rpcReply  服务端响应信息
     */
    void sendRpcReply(RpcReply rpcReply);

    /**
     * 根据客户端发送的订阅信息，服务端发送给客户端notificaiton事件通知
     *
     * @param notification  通知内容
     */
    void sendNotification(RpcNotification notification);
}
