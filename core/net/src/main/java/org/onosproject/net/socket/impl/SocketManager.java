package org.onosproject.net.socket.impl;

import com.google.common.collect.Lists;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.DatagramChannel;
import io.netty.channel.socket.DatagramPacket;
import io.netty.channel.socket.nio.NioDatagramChannel;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.net.socket.SocketListener;
import org.onosproject.net.socket.SocketService;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.slf4j.Logger;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * @author puhaiyang
 * @since 2023/11/17 15:39
 * SocketManager
 */
@Component(immediate = true, service = {SocketService.class})
public class SocketManager implements SocketService {
    private final Logger log = getLogger(getClass());

    private final static Map<Integer, List<SocketListener>> listenerMap = new ConcurrentHashMap<>();
    private final Map<Integer, Channel> udpClientMap = new ConcurrentHashMap<>();
    private final EventLoopGroup group = new NioEventLoopGroup();

    @Activate
    public void activate() {
        log.info("Started");
    }

    @Deactivate
    public void deactivate() {
        log.info("Stopped");
        group.shutdownGracefully();
    }


    @Override
    public void registerListener(int bindPort, SocketListener listener) {
        listenerMap.compute(bindPort, (k, v) -> {
            if (v == null) {
                //init empty list with a listener
                v = Lists.newCopyOnWriteArrayList();
            }
            //append a new entity
            v.add(listener);
            return v;
        });
    }

    @Override
    public void unRegisterListener(int bindPort, SocketListener listener) {
        listenerMap.compute(bindPort, (k, v) -> {
            if (CollectionUtils.isNotEmpty(v) && v.remove(listener)) {
                log.info("remove listener success,info={}", listener.getClass().getName());
                if (CollectionUtils.isNotEmpty(v)) {
                    //no listener watch the bind port,release the channel
                    bindPortRelease(bindPort);
                }
            } else {
                log.info("remove listener fail,info={}", listener.getClass().getName());
            }
            return v;
        });
    }

    /**
     * release bind port
     *
     * @param bindPort bindPort
     * @return release success/fail
     */
    private boolean bindPortRelease(int bindPort) {
        Channel channel = udpClientMap.get(bindPort);
        if (channel == null) {
            log.info("bindPort not exist");
            return true;
        }
        channel.close().addListener((ChannelFutureListener) future -> {
            if (future.isSuccess()) {
                log.info("release port success,port:{}", bindPort);
            } else {
                log.error("Channel closure failed.err=", future.cause());
            }
        });
        udpClientMap.remove(bindPort);
        return true;
    }

    @Override
    public boolean send(int bindPort, InetAddress address, int port, ByteBuffer buffer) {
        Channel clientChannel = udpClientMap.compute(bindPort, (k, v) -> (v == null) ? newUdpClient(bindPort) : v);
        if (clientChannel == null) {
            return false;
        }
        log.debug("prepare send udp.bindPort:{},serverIp:{},serverPort:{}", bindPort, address, port);
        try {
            //ByteBuffer convert to ByteBuf
            DatagramPacket packet = new DatagramPacket(Unpooled.copiedBuffer(buffer), new InetSocketAddress(address, port));
            ChannelFuture feature = clientChannel.writeAndFlush(packet);
            feature.addListener((ChannelFutureListener) val -> {
                if (val.isSuccess()) {
                    log.debug("socket send udp success.bindPort:{},serverIp:{},serverPort:{}", bindPort, address, port);
                } else {
                    log.info("socket send udp failed.bindPort:{},serverIp:{},serverPort:{},err=", bindPort, address, port, val.cause());
                    releaseChannelIfNeed(bindPort, address, port, clientChannel);
                }
            });
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private void releaseChannelIfNeed(int bindPort, InetAddress address, int port, Channel clientChannel) {
        if (!clientChannel.isWritable()) {
            bindPortRelease(bindPort);
            log.warn("socket channel is unWritable,bindPort:{},serverIp:{},serverPort:{},remove the channel", bindPort, address, port);
        }
    }

    /**
     * create a new udpClient
     *
     * @param bindPort bindPort of the udpClient
     */
    private Channel newUdpClient(int bindPort) {
        try {
            //TODO bugid-3659,BindException时再手动释放?避免重新创建无法成功
            Bootstrap b = new Bootstrap();
            b.group(group)
                    .channel(NioDatagramChannel.class)
                    .handler(new ChannelInitializer<DatagramChannel>() {
                        @Override
                        protected void initChannel(DatagramChannel ch) throws Exception {
                            ch.pipeline().addLast(new UdpContentHandler());
                        }
                    });
            log.info("newUdpClient,bindPort={}", bindPort);
            ChannelFuture sync = b.bind(bindPort).sync();
            log.info("newUdpClient,bindPort={} success", bindPort);
            return sync.channel();
        } catch (Exception e) {
            log.error("bind port:{} fail,msg:{},err=", bindPort, e.getMessage(), e);
            return null;
        }
    }

    /**
     * UdpContentHandler
     */
    public static class UdpContentHandler extends SimpleChannelInboundHandler<DatagramPacket> {
        private final Logger log = getLogger(getClass());

        @Override
        protected void channelRead0(ChannelHandlerContext channelHandlerContext, DatagramPacket packet) throws Exception {
            final InetAddress srcAddr = packet.sender().getAddress();
            int srcPort = packet.sender().getPort();
            int dstPort = packet.recipient().getPort();
            int byteLength = packet.content().readableBytes();
            log.debug("received a packet,srcAddr:{} srcPort:{} dstPort:{} byteLength:{}", srcAddr.toString(), srcPort, dstPort, byteLength);
            List<SocketListener> socketListeners = listenerMap.get(dstPort);
            if (CollectionUtils.isNotEmpty(socketListeners)) {
                //do call back
                socketListeners.forEach(listener -> {
                            try {
                                log.trace("callback listener={},srcAddr:{} srcPort:{} dstPort:{} byteLength:{}",
                                        listener.getClass().getName(), srcAddr.toString(), srcPort, dstPort, byteLength);
                                listener.process(dstPort, srcAddr, srcPort, packet.content().nioBuffer());
                            } catch (Exception e) {
                                log.error("callback execute err.msg={}", e.getMessage(), e);
                            }
                        }
                );
            } else {
                log.debug("received a packet,but listener is empty, srcAddr:{} srcPort:{} dstPort:{}", srcAddr.toString(), srcPort, dstPort);
            }
        }
    }
}
