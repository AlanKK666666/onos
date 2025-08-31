package org.onosproject.netconf.server.impl;

import org.apache.sshd.server.Environment;
import org.apache.sshd.server.ExitCallback;
import org.apache.sshd.server.session.ServerSession;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Objects;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class NetconfServerSession {
    private InputStream inputStream;

    private OutputStream outputStream;

    private ExitCallback callback;

    private ServerSession serverSession;

    private Environment env;

    private volatile NetconfSessionStatus sessionStatus;

    public InputStream getInputStream() {
        return inputStream;
    }

    protected void setInputStream(InputStream inputStream) {
        this.inputStream = inputStream;
    }

    public OutputStream getOutputStream() {
        return outputStream;
    }

    protected void setOutputStream(OutputStream outputStream) {
        this.outputStream = outputStream;
    }

    public ExitCallback getCallback() {
        return callback;
    }

    protected void setCallback(ExitCallback callback) {
        this.callback = callback;
    }

    public ServerSession getServerSession() {
        return serverSession;
    }

    protected void setServerSession(ServerSession serverSession) {
        this.serverSession = serverSession;
    }

    public long getSessionId() {
        return serverSession.getIoSession().getId();
    }

    public Environment getEnv() {
        return env;
    }

    protected void setEnv(Environment env) {
        this.env = env;
    }

    public NetconfSessionStatus getSessionStatus() {
        return sessionStatus;
    }

    public synchronized void setSessionStatus(NetconfSessionStatus sessionStatus) {
        this.sessionStatus = sessionStatus;
    }

    public void close() throws IOException {
        if (Objects.nonNull(inputStream)) {
            inputStream.close();
        }
        if (Objects.nonNull(outputStream)) {
            outputStream.close();
        }
        if (Objects.nonNull(serverSession)) {
            serverSession.close();
        }
    }
}
