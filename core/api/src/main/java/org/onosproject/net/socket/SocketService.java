package org.onosproject.net.socket;

import java.net.InetAddress;
import java.nio.ByteBuffer;

/**
 * <pre>
 *  UDP socket服务接口，仅支持UDP首发包
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/16
 * @since SeaCentralCtl 1.4.0
 **/
public interface SocketService {

    /**
     * 注册UDP事件监听器
     *
     * @param bindPort 本地监听端口
     * @param listener 监听器
     */
    void registerListener(int bindPort, SocketListener listener);

    /**
     * 注销Socket回调
     *
     * @param bindPort bindPort
     * @param listener listener
     */
    void unRegisterListener(int bindPort, SocketListener listener);

    /**
     * 发送UDP数据
     *
     * @param bindPort 本地监听端口
     * @param address  对方主机地址
     * @param port     对方端口
     * @param buffer   数据包
     * @return true-发送成功；false-发送失败
     */
    boolean send(int bindPort, InetAddress address, int port, ByteBuffer buffer);
}
