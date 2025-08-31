package org.onosproject.netconf.server;

import org.onosproject.netconf.message.NetconfMessage;

import java.io.IOException;

/**
 * <pre>
 *  协议层netconf服务端接口
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfServerController {

    /**
     * 添加listener接受客户端发送过来的消息
     *
     * @param listener  消息监听器
     */
    void addNetconfMessageListener(NetconfMessageListener listener);

    /**
     * 移除服务端提供的消息监听器
     *
     * @param listener  消息监听器
     */
    void removeNetconfMessageListener(NetconfMessageListener listener);

    /**
     * 服务端发送notification消息到客户端
     * @param notification  notificaiton消息
     * @throws IOException IO异常时抛出该异常信息
     */
    void sendNotification(NetconfMessage notification) throws IOException;

    /**
     * 服务端处理了客户端的rpc请求后，将响应结果反馈给客户端，上层应用调用该接口
     * 返回响应内容，由协议层将该响应内容返回给客户端。
     *
     * @param rpcReply  针对某一次的rpc请求的响应结果
     */
    void rpcReply(NetconfMessage rpcReply);
}
