package org.onosproject.netconf.server.impl;

import org.apache.sshd.common.NamedFactory;
import org.apache.sshd.server.Command;
import org.apache.sshd.server.SshServer;
import org.apache.sshd.server.keyprovider.SimpleGeneratorHostKeyProvider;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.netconf.message.NetconfMessage;
import org.onosproject.netconf.server.NetconfMessageListener;
import org.onosproject.netconf.server.NetconfServerController;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static org.onlab.util.Tools.getIntegerProperty;
import static org.onosproject.netconf.ctl.impl.OsgiPropertyConstants.SERVER_REPLY_TIMEOUT;
import static org.onosproject.netconf.ctl.impl.OsgiPropertyConstants.SERVER_REPLY_TIMEOUT_DEFAULT;


/**
 * <pre>
 *  netconf服务端实现
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
@Component(immediate = true, service = NetconfServerController.class,
        property = {
                SERVER_REPLY_TIMEOUT + ":Integer=" + SERVER_REPLY_TIMEOUT_DEFAULT,
        })
public class NetconfServerControllerImpl implements NetconfServerController{
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfServerControllerImpl.class);
    /**
     * netconf server wait application reply timeout (in seconds)
     */
    protected static int  serverReplyTimeout = SERVER_REPLY_TIMEOUT_DEFAULT;
    /**
     * netconf server listening port default.
     */
    private static final int NETCONF_SERVER_PORT_DEFAULT = 10830;
    /**
     * netconf子系统上下文，用于传递上下文数据
     */
    private final NetconfSubsystemContext subsystemContext = new NetconfSubsystemContext();
    /**
     * netconf server session通知，用于流处理器将消息通知到controller
     */
    private final NetconfServerSessionDelegate delegate = new NetconfServerSessionDelegateImpl();
    /**
     * 等待的响应，用于服务端协议层将netconf请求发送到上层之后，等待上层给的返回结果消息
     */
    private final Map<String, CompletableFuture<NetconfMessage>> replies = new ConcurrentHashMap<>();
    /**
     * provider层监听协议层上报的netconf消息的监听器
     */
    private final Set<NetconfMessageListener> messageListeners = new HashSet<>();
    /**
     * ssh server
     */
    private SshServer sshd;
    /**
     * {@link NetconfSubsystem} 对象创建工厂，提供上下文信息等。
     */
    private NetconfSubsystemFactory factory;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService cfgService;


    @Activate
    public void activate(ComponentContext context){
        cfgService.registerProperties(getClass());
        modified(context);
        subsystemContext.setDelegate(delegate);
        subsystemContext.setReplies(replies);
        factory = NetconfSubsystemFactory.createFactory(subsystemContext);
        startServer(NETCONF_SERVER_PORT_DEFAULT);
        LOGGER.info("netconf server started.");
    }

    @Deactivate
    public void deactivate() {
        stopServer();
        cfgService.unregisterProperties(getClass(), false);
        LOGGER.info("netconf server stopped");
    }

    @Modified
    public void modified(ComponentContext context) {
        if (Objects.isNull(context)) {
            subsystemContext.setWaitReplyTimeout(SERVER_REPLY_TIMEOUT_DEFAULT);
            return;
        }
        Dictionary<?, ?> properties = context.getProperties();
        int newServerReplyTimeout = getIntegerProperty(
                properties, SERVER_REPLY_TIMEOUT, SERVER_REPLY_TIMEOUT_DEFAULT);
        if (newServerReplyTimeout < 0) {
            LOGGER.warn("netconf server reply timeout less than 0, ignore it.");
            return;
        }
        serverReplyTimeout = newServerReplyTimeout;
        subsystemContext.setWaitReplyTimeout(newServerReplyTimeout);
    }

    @Override
    public void addNetconfMessageListener(NetconfMessageListener listener) {
        if (!messageListeners.contains(listener)) {
            messageListeners.add(listener);
        }
    }

    @Override
    public void removeNetconfMessageListener(NetconfMessageListener listener) {
        messageListeners.remove(listener);
    }

    @Override
    public void sendNotification(NetconfMessage notification) throws IOException{
        NetconfSubsystem subsystem = factory.getSubsystem();
        if (Objects.isNull(subsystem)) {
            throw new IOException("netconf server subsystem is null.(no ssh connection exist)");
        }
        NetconfServerStreamHandler streamHandler = subsystem.getStreamHandler();
        if (Objects.isNull(streamHandler)) {
            throw new IOException("netconf server stream handler is null.(no session exists)");
        }
        streamHandler.sendMessage(notification);
    }

    @Override
    public void rpcReply(NetconfMessage rpcReply) {
        LOGGER.debug("providers give rpc reply for message (message=id={})", rpcReply.getMessageId());
        CompletableFuture<NetconfMessage> resp = replies.remove(rpcReply.getMessageId());
        if (Objects.nonNull(resp)) {
            resp.complete(rpcReply);
        } else {
            LOGGER.warn("no rpc message ({}) waiting for rpc-reply", rpcReply.getMessageId());
        }
    }

    /**
     * 启动netconf服务端，监听主机为本机地址
     *
     * @param listenPort    监听的端口
     */
    private void startServer(int listenPort) {
        LOGGER.info("Starting server");
        InetSocketAddress address = new InetSocketAddress(listenPort);
        initializeServer(address.getHostString(), address.getPort());
        try {
            sshd.start();
        } catch (IOException e) {
            LOGGER.error("Error starting server:{}", e.getMessage());
            throw new RuntimeException("Error starting server");
        }
        LOGGER.info("ssh server started");
    }

    /**
     * 停止netconf服务端
     */
    private void stopServer() {
        try {
            sshd.stop();
        } catch (IOException e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 初始化netconf服务端，指定用户名密码，密钥信息等
     * @param host          监听的主机名称
     * @param listenPort    监听的端口
     */
    private void initializeServer(String host, int listenPort) {
        sshd = SshServer.setUpDefaultServer();
        sshd.setHost(host);
        sshd.setPort(listenPort);
        LOGGER.info("initialize ssh server with host:{}, port:{}", host, listenPort);

        // 密码认证
        sshd.setPasswordAuthenticator(new NetconfPasswordAuthenticator());
        // 公钥认证
        //sshd.setPublickeyAuthenticator(new NetconfPublicKeyAuthenticator());
        SimpleGeneratorHostKeyProvider provider = new SimpleGeneratorHostKeyProvider(Paths.get("/root/.ssh/hostkey.ser"));
        provider.setKeySize(4096);
        sshd.setKeyPairProvider(provider);
        List<NamedFactory<Command>> subsystemFactories = new ArrayList<>();
        subsystemFactories.add(factory);
        sshd.setSubsystemFactories(subsystemFactories);
        // 不允许连接空闲超时和读取超时，持续保持连接
        sshd.getProperties().put(SshServer.IDLE_TIMEOUT, 0);
        sshd.getProperties().put(SshServer.NIO2_READ_TIMEOUT, 0);
        sshd.getProperties().put(SshServer.TCP_NODELAY, true);
        LOGGER.info("ssh server is configured");
    }

    /**
     * 接受服务端读取到的netconf消息，并将其回调到上层
     */
    private class NetconfServerSessionDelegateImpl implements NetconfServerSessionDelegate {

        @Override
        public void notify(NetconfMessage message) {
            if (Objects.isNull(message)) {
                throw new IllegalArgumentException("netconf server session delegate notify a null message");
            }
            messageListeners.forEach(l -> l.handleMessage(message));
        }
    }
}
