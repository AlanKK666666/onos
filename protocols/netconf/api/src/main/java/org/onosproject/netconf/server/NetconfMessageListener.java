package org.onosproject.netconf.server;

import org.onosproject.netconf.message.NetconfMessage;

/**
 * <pre>
 *  notify providers the message from netconf client.
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfMessageListener {

    /**
     * handle message from netconf client. when completed, call rpcReply
     * to send reply to client.
     *
     * @param message   message from client.
     */
    void handleMessage(NetconfMessage message);
}
