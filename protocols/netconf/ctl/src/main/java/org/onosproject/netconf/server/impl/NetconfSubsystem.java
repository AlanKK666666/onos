package org.onosproject.netconf.server.impl;

import org.apache.sshd.server.Command;
import org.apache.sshd.server.Environment;
import org.apache.sshd.server.ExitCallback;
import org.apache.sshd.server.SessionAware;
import org.apache.sshd.server.session.ServerSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * <pre>
 *  ssh连接子系统，客户端连接服务端成功后，就会执行一次start方法，且仅执行一次。
 *  客户端断开ssh连接时，会调用destroy方法断开session连接。
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class NetconfSubsystem implements Command, SessionAware {

    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfSubsystem.class);

    private final ExecutorService streamHandlerExecutor;
    /**
     * 服务端连接会话信息
     */
    private NetconfServerSession session;
    /**
     * netconf 子系统上下文信息
     */
    private final NetconfSubsystemContext context;
    /**
     * server stream handler
     */
    private NetconfServerStreamHandler streamHandler;

    public NetconfSubsystem(NetconfSubsystemContext context) {
        this.context = context;
        this.streamHandlerExecutor = Executors.newSingleThreadExecutor();
    }

    @Override
    public void setInputStream(InputStream inputStream) {
        if (Objects.isNull(session)) {
            session = new NetconfServerSession();
        }
        session.setInputStream(inputStream);
    }

    @Override
    public void setOutputStream(OutputStream outputStream) {
        if (Objects.isNull(session)) {
            session = new NetconfServerSession();
        }
        session.setOutputStream(outputStream);
    }

    @Override
    public void setErrorStream(OutputStream outputStream) {
        if (Objects.isNull(session)) {
            session = new NetconfServerSession();
        }
        LOGGER.warn("do not set errorStream for ssh");
    }

    @Override
    public void setExitCallback(ExitCallback exitCallback) {
        if (Objects.isNull(session)) {
            session = new NetconfServerSession();
        }
        session.setCallback(exitCallback);
    }

    @Override
    public void start(Environment environment) throws IOException {
        if (Objects.isNull(session)) {
            throw new IOException("netconf server session is not setup.");
        }
        LOGGER.info("starting new thread for client :{}, sessionId={}",
                session.getServerSession().getClientAddress(),
                session.getServerSession().getIoSession().getId());
        streamHandler = new ServerStreamHandlerImpl(session, context);
        // 此处必须使用异步处理，见start接口注释
        streamHandlerExecutor.execute(() -> streamHandler.handleMessage());
    }

    @Override
    public void destroy() throws Exception {
        LOGGER.info("netconf client disconnect to this server. stop stream handler");
        streamHandler.close();
        streamHandlerExecutor.shutdownNow();
        session.close();
    }

    @Override
    public void setSession(ServerSession serverSession) {
        if (Objects.isNull(session)) {
            session = new NetconfServerSession();
        }
        session.setServerSession(serverSession);
    }

    /**
     * 获取子系统中的流处理器
     *
     * @return  服务端当前session的流处理器
     */
    public NetconfServerStreamHandler getStreamHandler() {
        return this.streamHandler;
    }
}
