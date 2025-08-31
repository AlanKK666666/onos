package org.onosproject.netconf.server.impl;

import org.onosproject.netconf.message.NetconfMessage;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * <pre>
 *  netconf子系统上下文，用于传递一些变量和接口，用于与controller交互
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class NetconfSubsystemContext {

    private NetconfServerSessionDelegate delegate;

    private Map<String, CompletableFuture<NetconfMessage>> replies;

    /**
     * 服务端向上层发送消息后，等待回复的超时时间。单位：秒  默认：5s
     */
    private int waitReplyTimeout = 5;

    public NetconfServerSessionDelegate getDelegate() {
        return delegate;
    }

    public void setDelegate(NetconfServerSessionDelegate delegate) {
        this.delegate = delegate;
    }

    public Map<String, CompletableFuture<NetconfMessage>> getReplies() {
        return replies;
    }

    public void setReplies(Map<String, CompletableFuture<NetconfMessage>> replies) {
        this.replies = replies;
    }

    public int getWaitReplyTimeout() {
        return waitReplyTimeout;
    }

    public void setWaitReplyTimeout(int waitReplyTimeout) {
        this.waitReplyTimeout = waitReplyTimeout;
    }
}
