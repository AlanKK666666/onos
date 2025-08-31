package org.onosproject.netconf.server.impl;

import org.onosproject.netconf.message.NetconfMessage;

/**
 * <pre>
 *  消息通知，用于协议层从处理消费者发送过来的消息，这些消息都是由客户端发送到服务端的。
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfServerSessionDelegate {

    /**
     * netconf服务端的消息消费者，将收到的客户端发送的消息，通知到{@link NetconfServerControllerImpl}
     *
     * @param message   客户端发送过来的消息
     */
    void notify(NetconfMessage message);
}
