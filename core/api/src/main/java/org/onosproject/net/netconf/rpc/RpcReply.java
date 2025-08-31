package org.onosproject.net.netconf.rpc;

import nnnmc.seanet.utils.json.JsonUtil;

import java.util.Map;
import java.util.Set;

/**
 * <pre>
 *  netconf 响应客户端请求的数据结构
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class RpcReply {
    /**
     * rpc请求发生的错误，异常情况下，如果服务端需要返回给客户端对应的错误详细信息
     * 需要在该属性中定义
     */
    private Set<RpcError> errors;
    /**
     * rpc请求是否成功，默认false
     */
    private boolean ok = false;
    /**
     * 服务端需要返回给客户端的内容详细信息
     */
    private Map<String, String> content;
    /**
     * 客户端的请求ID，请求与响应中的消息ID需要一一对应
     */
    private String messageId;

    public Set<RpcError> getErrors() {
        return errors;
    }

    public void setErrors(Set<RpcError> errors) {
        this.errors = errors;
    }

    public boolean isOk() {
        return ok;
    }

    public void setOk(boolean ok) {
        this.ok = ok;
    }

    public Map<String, String> getContent() {
        return content;
    }

    public void setContent(Map<String, String> content) {
        this.content = content;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    @Override
    public String toString() {
        return JsonUtil.writeValueAsString(this);
    }
}
