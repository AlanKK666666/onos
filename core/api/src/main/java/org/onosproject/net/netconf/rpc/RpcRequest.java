package org.onosproject.net.netconf.rpc;

import nnnmc.seanet.utils.json.JsonUtil;

import java.util.List;
import java.util.Map;

/**
 * <pre>
 *  netconf RPC  请求消息，根据操作类型{@link Operation}分类，不同的操作请求
 *  该对象包含的内容有差异，具体差异描述如下：
 *  GET/GET_CONFIG: filters中是需要获取的配置过滤，如果要获取应用配置，则filters中是应用名称
 *  EDIT_CONFIG: content中的key是app名称，value是需要下发的配置json数据
 *  CREATE_SUBSCTIBTION: content中的key是订阅名称，value是订阅该条目对应的namespace
 *  SYNC_STATUS: content中的key是同步的内容名称，value是对应需要同步的json内容
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class RpcRequest {
    /**
     * rpc请求对应的message-id，该值由客户端发送数据自动填充到xml中
     */
    private String messageId;
    /**
     * rpc 请求作用的源数据库名名称
     */
    private String source;
    /**
     * rpc 请求作用的目的数据库名称
     */
    private String target;
    /**
     * rpc请求的操作类型
     */
    private Operation operation;
    /**
     * 需要获取配置的过滤条件，目前支持根据app名称过滤获取app配置
     */
    private List<String> filters;
    /**
     * rpc请求内容，根据操作类型不同，对应k-v含义不一样，详情见本类注释中的说明
     */
    private Map<String, String> content;

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public List<String> getFilters() {
        return filters;
    }

    public void setFilters(List<String> filters) {
        this.filters = filters;
    }

    public Map<String, String> getContent() {
        return content;
    }

    public void setContent(Map<String, String> content) {
        this.content = content;
    }

    public Operation getOperation() {
        return operation;
    }

    public void setOperation(Operation operation) {
        this.operation = operation;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    @Override
    public String toString() {
        return JsonUtil.writeValueAsString(this);
    }
}
