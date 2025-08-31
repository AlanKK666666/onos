package org.onosproject.net.region.impl;

import org.apache.sshd.client.SshClient;
import org.apache.sshd.client.channel.ClientChannel;
import org.apache.sshd.client.channel.ClientChannelEvent;
import org.apache.sshd.client.future.ConnectFuture;
import org.apache.sshd.client.session.ClientSession;
import org.apache.sshd.common.FactoryManager;
import org.apache.sshd.common.session.Session;
import org.apache.sshd.common.session.SessionListener;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * <pre>
 *  抽象的CLI代理实现接口
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.1.0.0
 **/
public abstract class AbstractCommandAgent {

    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractCommandAgent.class);
    /**
     * 存放session会话信息
     */
    private static Map<DeviceId, ClientSession> deviceSessionMap = new ConcurrentHashMap<>();

    /**
     * 默认连接端口
     */
    private static final int SSH_PORT_DEFAULT = 8101;

    private static final String SSH_USER_DEFAULT = "onos";

    private static final String SSH_PWD_DEFAULT = "RockAndRoll666!";
    /**
     * netconf设备分割符号
     */
    private static final String NETCONF_DEV_DELEMITER = ":";

    /**
     * execute remote cli to region connection timeout in seconds, default 10s;
     */
    protected int cliConnectionTimeout = 10;

    /**
     * cli connection idel timeout in seconds, default 10s;
     */
    protected int cliConnectionIdelTimeout = 10;

    /**
     * 远程执行netconf设备上的CLI命令
     *
     * @param deviceId      netconf设备ID
     * @param cmd           命令
     * @return              执行结果
     * @throws IOException  .
     */
    public final String executeCmd(DeviceId deviceId, String cmd) throws IOException{
        return executeCmd(getSession(deviceId), cmd);
    }

    /**
     * 远程执行cli命令
     *
     * @param session   ssh sessiion信息
     * @param cmd       需要执行的命令
     * @return  命令执行的结果
     * @throws IOException  .
     */
    private String executeCmd(ClientSession session, String cmd) throws IOException {
        ClientChannel channel = null;
        try {
            ByteArrayOutputStream response = new ByteArrayOutputStream();
            channel = session.createExecChannel(cmd);
            channel.setOut(response);
            channel.setErr(response);
            channel.open().verify(cliConnectionTimeout, TimeUnit.SECONDS);
            channel.waitFor(EnumSet.of(ClientChannelEvent.CLOSED), TimeUnit.SECONDS.toMillis(10));
            return response.toString();
        } catch (IOException e) {
            LOGGER.error(e.getMessage(), e);
            throw e;
        } finally {
            if (Objects.nonNull(channel)) {
                try {
                    channel.close();
                } catch (IOException e) {
                    LOGGER.error(e.getMessage(), e);
                }
            }
        }
    }

    /**
     * 根据设备ID从缓存中获取session信息，如果不存在，则创建session
     *
     * @param deviceId  netconf设备ID
     * @return  session信息
     * @throws IOException  .
     */
    private ClientSession getSession(DeviceId deviceId) throws IOException{
        ClientSession session = deviceSessionMap.computeIfAbsent(deviceId, devId ->{
            try {
                return createSession(devId);
            } catch (IOException e) {
                LOGGER.error(e.getMessage(), e);
                return null;
            }
        });
        if (Objects.isNull(session)) {
            throw new IOException("failed to create session for " + deviceId);
        }
        if (!session.isOpen()) {
            deviceSessionMap.remove(deviceId);
            LOGGER.warn("device {} session already closed, creat a new one, old session={}.",
                    deviceId, session.getIoSession().getId());
            session = getSession(deviceId);
        }
        session.resetIdleTimeout();
        return session;
    }

    /**
     * 根据netconf设备ID，创建session，目前用户名密码都是默认硬编码到代码中
     *
     * @param deviceId     netconf设备ID
     * @return  sshsession
     * @throws IOException  .
     */
    private ClientSession createSession(DeviceId deviceId) throws IOException{
        String[] vars = deviceId.toString().split(NETCONF_DEV_DELEMITER);
        SshClient client = SshClient.setUpDefaultClient();
        client.getProperties()
                .putIfAbsent(FactoryManager.IDLE_TIMEOUT, TimeUnit.SECONDS.toMillis(cliConnectionIdelTimeout));
        client.addSessionListener(new SessionClosedListener(client, deviceId));
        client.start();
        ClientSession session = null;
        ConnectFuture connectFuture = client.connect(SSH_USER_DEFAULT, vars[1], SSH_PORT_DEFAULT)
                .verify(cliConnectionTimeout, TimeUnit.SECONDS);
        if (connectFuture.isConnected()) {
            session = connectFuture.getSession();
            session.addPasswordIdentity(SSH_PWD_DEFAULT);
            session.auth().verify(cliConnectionTimeout, TimeUnit.SECONDS);
        }
        return session;
    }

    /**
     * 监听session关闭的事件
     */
    private static class SessionClosedListener implements SessionListener {

        private final SshClient client;
        private final DeviceId deviceId;

        private SessionClosedListener(SshClient client, DeviceId deviceId) {
            this.client = client;
            this.deviceId = deviceId;
        }

        @Override
        public void sessionClosed(Session session) {
            ClientSession mapSession = deviceSessionMap.get(deviceId);
            if (session.getIoSession().getId() == mapSession.getIoSession().getId()) {
                deviceSessionMap.remove(deviceId);
                LOGGER.info("remove session from map, session={}", session.getIoSession().getId());
            }
            if (client != null) {
                LOGGER.info("session id={} close, stop client", session.getIoSession().getId());
                client.stop();
            }
        }

    }

}
