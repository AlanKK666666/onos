package org.onosproject.netconf.server.impl;

import org.apache.sshd.server.auth.password.PasswordAuthenticator;
import org.apache.sshd.server.auth.password.PasswordChangeRequiredException;
import org.apache.sshd.server.session.ServerSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * <pre>
 *  netconf服务端ssh密码认证
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.1.0.0
 **/
public class NetconfPasswordAuthenticator implements PasswordAuthenticator {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfPasswordAuthenticator.class);
    /**
     * 登陆服务端netconf的用户名
     */
    private static final String USER = "netconf";
    /**
     * 登陆服务端netconf的密码
     */
    private static final String PASSWORD = "RockAndSeanet666!";


    @Override
    public boolean authenticate(String username, String password, ServerSession serverSession)
            throws PasswordChangeRequiredException {
        boolean auth = Objects.equals(username, USER) && Objects.equals(password, PASSWORD);
        if (auth) {
            LOGGER.info("netconf client connection from {} user:{} authentication success",
                    serverSession.getClientAddress(), username);
            return true;
        } else {
            LOGGER.error("netconf client connection from {} authentication failed with user {}",
                    serverSession.getClientAddress(), username);
            return false;
        }
    }
}
