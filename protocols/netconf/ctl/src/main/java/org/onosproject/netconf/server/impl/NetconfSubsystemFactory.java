package org.onosproject.netconf.server.impl;

import org.apache.sshd.common.NamedFactory;
import org.apache.sshd.server.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *  netconf子系统创建工厂，用于ssh连接建立时创建{@link  NetconfSubsystem} 对象
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class NetconfSubsystemFactory implements NamedFactory<Command> {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfSubsystemFactory.class);

    /**
     * 子系统上下文
     */
    private NetconfSubsystemContext context;
    /**
     * netconf子系统，当前连接的会话管理
     */
    public NetconfSubsystem subsystem;

    public NetconfSubsystemFactory(NetconfSubsystemContext context) {
        this.context = context;
    }

    public static NetconfSubsystemFactory createFactory(NetconfSubsystemContext context) {
        LOGGER.info("create netconf subsystem factory");
        return new NetconfSubsystemFactory(context);
    }

    @Override
    public Command create() {
        subsystem = new NetconfSubsystem(context);
        LOGGER.info("create netconf subsystem when clinet connect to this server");
        return subsystem;
    }

    @Override
    public String getName() {
        return "netconf";
    }

    public NetconfSubsystem getSubsystem() {
        return this.subsystem;
    }
}
