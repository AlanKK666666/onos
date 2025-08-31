package org.onosproject.net.netconf.rpc;

import nnnmc.seanet.utils.json.JsonUtil;

/**
 * <pre>
 *  netconf针对客户端订阅的内容，对应订阅主题的事件发生变化后，由服务端主动发送变化的信息通知客户端
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class RpcNotification {
    /**
     * 订阅名称
     */
    private String subscribeName;
    /**
     * 订阅命名空间
     */
    private String namespace;
    /**
     * 变化的内容信息
     */
    private String content;


    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSubscribeName() {
        return subscribeName;
    }

    public void setSubscribeName(String subscribeName) {
        this.subscribeName = subscribeName;
    }

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    @Override
    public String toString() {
        return JsonUtil.writeValueAsString(this);
    }
}
