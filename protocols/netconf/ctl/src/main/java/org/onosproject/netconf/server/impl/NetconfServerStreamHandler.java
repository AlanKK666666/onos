package org.onosproject.netconf.server.impl;

import org.onosproject.netconf.message.NetconfMessage;

/**
 * <pre>
 *  netconf input/output stream处理器， 处理netconf服务端接收和发送消息
 *  服务端发送消息到客户端，就是用该接口进行发送
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfServerStreamHandler {

    /**
     * 服务端发送消息到客户端
     * @param message   消息
     */
    void sendMessage(NetconfMessage message);

    /**
     * <p>
     * 服务端处理inputStream中的消息，主要有以下几个步骤：<br>
     * 1、阻塞循环读取InputStream流中的数据；<br>
     * 2、当读取到每个netconf消息的结束位置时，将字符串格式的消息转化成Document<br>
     * 3、如果转换时发生{@link org.onosproject.netconf.DocumentException},则将异常信息转化成error-reply并返回客户端
     * 如果没有发生该异常，则将转化之后的NetconfMessage放入队列。
     * </p>
     */
    void handleMessage();

    /**
     * 关闭流处理器
     */
    void close();
}
