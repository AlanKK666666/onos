package org.onosproject.net.netconf;

import org.onosproject.net.DeviceId;
import org.onosproject.net.netconf.rpc.RpcNotification;
import org.onosproject.net.netconf.rpc.RpcReply;
import org.onosproject.net.netconf.rpc.RpcRequest;

import java.util.concurrent.CompletableFuture;

/**
 * <pre>
 *  netconf 消息处理北向接口
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfMessageService {

    /**
     * 添加netconf消息事件监听器
     *
     * @param listener  监听器
     */
    void addNetconfMessageEventListener(NetconfMessageEventListener listener);

    /**
     * 移除netconf消息事件监听器
     *
     * @param listener  监听器
     */
    void removeNetconfMessageEventListener(NetconfMessageEventListener listener);

    /**
     * 客户端调用，发送RPC请求到服务端；如果应用不关心返回结果，建议调用该接口
     *
     * @param deviceId  netconf设备ID
     * @param request   rpc请求内容
     * @return  异步响应结果
     */
    CompletableFuture<RpcReply> sendRpcRequest(DeviceId deviceId, RpcRequest request);

    /**
     * 客户端调用，发送RPC请求到服务端；如果应用关心该接口，建议调用该接口
     *
     * @param deviceId  netconf设备ID
     * @param request   rpc请求内容
     * @return  同步响应结果
     */
    RpcReply sendRpcRequestSync(DeviceId deviceId, RpcRequest request);

    /**
     * 服务端调用，发送notificaiton消息给客户端
     *
     * @param notification  通知内容
     */
    void sendNotification(RpcNotification notification);

    /**
     * 服务端调用，应用层响应rpc请求的结果，回调服务端协议层
     *
     * @param reply 对应rpc请求的响应结果
     */
    void sendRpcReply(RpcReply reply);
}
