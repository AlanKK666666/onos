package org.onosproject.net.socket;

import java.net.InetAddress;
import java.nio.ByteBuffer;

/**
 * <pre>
 *  UDP回调监听处理，业务处理UDP回复的数据包
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/16
 * @since SeaCentralCtl 1.4.0
 **/
public interface SocketListener {

    /**
     * 处理udp服务端返回的数据
     *
     * @param bindPort  本地端口
     * @param address   对端地址
     * @param port      对端端口
     * @param buffer    数据包
     */
    void process(int bindPort, InetAddress address, int port, ByteBuffer buffer);
}
