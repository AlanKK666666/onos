package org.onosproject.net.netconf.rpc;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * <pre>
 *  netconf消息工厂,用于创建常用netconf消息
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.0.0.0
 **/
public class NetconfRpcMessageFactory {


    /**
     * 创建应用层返回的rpc响应的错误消息，包含错误详情
     *
     * @param messageId 请求的消息ID
     * @param message   错误信息
     * @param tag       错误标记
     * @return  错误响应信息
     */
    public static RpcReply newRpcReplyWithMessage(String messageId, String message, ErrorTag tag) {
        RpcReply reply = new RpcReply();
        Set<RpcError> errors = new HashSet<>();
        reply.setMessageId(messageId);
        RpcError err = new RpcError();
        err.setErrorMessage(message);
        err.setErrorSeverity(ErrorSeverity.ERROR);
        err.setErrorType(ErrorType.APPLICATION);
        err.setErrorTag(tag);
        errors.add(err);
        reply.setErrors(errors);
        return reply;
    }

    /**
     * 创建app下发配置的edit-config请求
     *
     * @param appName   应用名称
     * @param json      json数据
     * @return  rpc请求
     */
    public static RpcRequest newEditConfigRequest(String appName, String json) {
        RpcRequest request = new RpcRequest();
        request.setOperation(Operation.EDIT_CONFIG);
        request.setTarget("running");
        Map<String, String> content = new HashMap<>();
        content.put(appName, json);
        request.setContent(content);
        return request;
    }

    /**
     * 返回客户端rpc响应成功的消息
     *
     * @param messageId 请求的消息ID
     * @return  rpc响应
     */
    public static RpcReply newRpcReplyOk(String messageId) {
        RpcReply reply = new RpcReply();
        reply.setOk(true);
        reply.setMessageId(messageId);
        return reply;
    }
}
