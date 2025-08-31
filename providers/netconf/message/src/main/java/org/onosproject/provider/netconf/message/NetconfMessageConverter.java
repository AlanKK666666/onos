package org.onosproject.provider.netconf.message;

import nnnmc.seanet.utils.xml.XmlUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.onosproject.net.netconf.rpc.Namespace;
import org.onosproject.net.netconf.rpc.Operation;
import org.onosproject.net.netconf.rpc.RpcError;
import org.onosproject.net.netconf.rpc.RpcNotification;
import org.onosproject.net.netconf.rpc.RpcReply;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.onosproject.netconf.DocumentException;
import org.onosproject.netconf.message.NetconfConst;
import org.onosproject.netconf.message.NetconfMessage;
import org.onosproject.netconf.message.NotificationMessage;
import org.onosproject.netconf.message.RpcMessage;
import org.onosproject.netconf.message.RpcReplyMessage;
import org.w3c.dom.CDATASection;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;

/**
 * <pre>
 *  netconf协议层和core层消息转化器
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public final class NetconfMessageConverter {

    /**
     * 事件日期格式化
     */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    /**
     * 协议层的rpc请求消息转化成应用层使用的消息对象
     *
     * @param rpc   协议层消息
     * @return  应用层消息
     */
    public static RpcRequest convert2RpcRequest(RpcMessage rpc) {
        if (Objects.isNull(rpc)) {
            throw new IllegalArgumentException("can't convert null RpcMessage");
        }
        RpcRequest request = new RpcRequest();
        request.setMessageId(rpc.getMessageId());
        request.setOperation(rpc.getOperation());
        // 目前source和target支持这几种操作，后续还有copy-config等操作同时包含source和taget的，待支持
        if (request.getOperation() == Operation.GET || request.getOperation() == Operation.GET_CONFIG) {
            request.setSource(rpc.getSource());
        }
        if (request.getOperation() == Operation.EDIT_CONFIG || request.getOperation() == Operation.SYNC_STATUS) {
            request.setTarget(rpc.getTarget());
        }
        request.setFilters(rpc.getFilter());
        request.setContent(rpc.getContent());
        return request;
    }

    /**
     * 将应用层的rpc请求操作转化成协议层的rpc消息
     *
     * @param request      rpc请求
     * @return  协议层rpc消息
     */
    public static NetconfMessage convert2RpcMessage(RpcRequest request) throws DocumentException {
        Document document = XmlUtil.newDocument();
        Element root = document.createElementNS(Namespace.BASE, RpcMessage.ELEMENT_NAME);
        if (StringUtils.isNotEmpty(request.getMessageId())) {
            root.setAttribute(NetconfConst.ATTR_MESSAGE_ID, request.getMessageId());
        }
        // operation
        Element op = document.createElement(request.getOperation().getName());
        // source
        if (StringUtils.isNotEmpty(request.getSource())) {
            Element source = document.createElement(NetconfConst.ELEMENT_SOURCE);
            Element sourceName = document.createElement(request.getSource());
            source.appendChild(sourceName);
            op.appendChild(source);
        }
        // target
        if (StringUtils.isNotEmpty(request.getTarget())) {
            Element target = document.createElement(NetconfConst.ELEMENT_TARGET);
            Element targetName = document.createElement(request.getTarget());
            target.appendChild(targetName);
            op.appendChild(target);
        }
        // content
        if (Objects.nonNull(request.getContent()) && request.getContent().size() > 0) {
            Element content = createContentElement(request.getOperation(), request.getContent(), document);
            op.appendChild(content);
        }
        root.appendChild(op);
        document.appendChild(root);
        return NetconfMessage.of(document);
    }

    /**
     * 根据操作类型，创建content的所在的xml节点
     *
     * @param op        操作类型
     * @param content   内容信息
     * @param doc       doc文档元素
     * @return  转化后的内容节点元素
     */
    public static Element createContentElement(Operation op, Map<String, String> content, Document doc) {
        Element items = doc.createElement(NetconfConst.ELEMENT_ITEMS);
        for (Map.Entry<String, String> entry : content.entrySet()) {
            Element item = doc.createElement(NetconfConst.ELEMENT_ITEM);
            item.setAttribute(NetconfConst.ATTR_NAME, entry.getKey());
            CDATASection cdata = doc.createCDATASection(entry.getValue());
            item.appendChild(cdata);
            items.appendChild(item);
        }
        if (op == Operation.EDIT_CONFIG) {
            Element config = doc.createElement(NetconfConst.ELEMENT_CONFIG);
            config.appendChild(items);
            return config;
        } else if (op == Operation.SYNC_STATUS) {
            Element status = doc.createElement(NetconfConst.ELEMENT_STATUS);
            status.appendChild(items);
            return status;
        }

        // todo 是否这里直接返回null
        return items;
    }

    /**
     * 将应用层回复给客户端的响应消息，转换成协议层使用的消息对象
     *
     * @param reply 应用层响应的消息对象
     * @return  协议层响应的消息对象
     * @throws IllegalArgumentException 响应内容中不包含message-id属性时抛出该异常
     */
    public static NetconfMessage convert2RpcReplyMessage(RpcReply reply) throws DocumentException {
        Document document = XmlUtil.newDocument();
        Element root = document.createElementNS(Namespace.BASE, RpcReplyMessage.ELEMENT_NAME);
        if (StringUtils.isEmpty(reply.getMessageId())) {
            throw new IllegalArgumentException("rpc reply must contains attribute: message-id");
        }
        root.setAttribute(NetconfConst.ATTR_MESSAGE_ID, reply.getMessageId());
        //如果是设置了ok为true，则默认不返回任何内容
        if (reply.isOk()) {
            Element okElement = document.createElement(NetconfConst.ELEMENT_OK);
            root.appendChild(okElement);
            document.appendChild(root);
            return NetconfMessage.of(document);
        }
        if (CollectionUtils.isNotEmpty(reply.getErrors())) {
            for (RpcError rpcError : reply.getErrors()) {
                // rpc-error
                Element elementError = document.createElement(NetconfConst.ELEMENT_RPC_ERROR);
                // error-type
                if (Objects.nonNull(rpcError.getErrorType())) {
                    Element errorType = document.createElement(NetconfConst.ELEMENT_ERROR_TYPE);
                    errorType.setTextContent(rpcError.getErrorType().getType());
                    elementError.appendChild(errorType);
                }
                // error-tag
                if (Objects.nonNull(rpcError.getErrorTag())) {
                    Element errorTag = document.createElement(NetconfConst.ELEMENT_ERROR_TAG);
                    errorTag.setTextContent(rpcError.getErrorTag().getTag());
                    elementError.appendChild(errorTag);
                }
                // error-serverity
                if (Objects.nonNull(rpcError.getErrorSeverity())) {
                    Element serverity = document.createElement(NetconfConst.ELEMENT_ERROR_SERVERITY);
                    serverity.setTextContent(rpcError.getErrorSeverity().getValue());
                    elementError.appendChild(serverity);
                }
                // error-message
                if (Objects.nonNull(rpcError.getErrorMessage())) {
                    Element msg = document.createElement(NetconfConst.ELEMENT_ERROR_MESSAGE);
                    msg.setTextContent(rpcError.getErrorMessage());
                    elementError.appendChild(msg);
                }
                // error-info
                if (Objects.nonNull(rpcError.getErrorInfo())) {
                    Element errorInfo = document.createElement(NetconfConst.ELEMENT_ERROR_INFO);
                    errorInfo.setTextContent(rpcError.getErrorInfo());
                    elementError.appendChild(errorInfo);
                }
                // TODO error-path   暂时不要这个属性
                root.appendChild(elementError);
            }
        }
        if (Objects.nonNull(reply.getContent()) && reply.getContent().size() > 0) {
            Element data = document.createElement(NetconfConst.ELEMENT_DATA);
            Element items = document.createElement(NetconfConst.ELEMENT_ITEMS);
            for (Map.Entry<String, String> entry : reply.getContent().entrySet()) {
                Element item = document.createElement(NetconfConst.ELEMENT_ITEM);
                item.setAttribute(NetconfConst.ATTR_NAME, entry.getKey());
                item.setTextContent(entry.getValue());
                items.appendChild(item);
            }
            data.appendChild(items);
        }
        document.appendChild(root);
        return NetconfMessage.of(document);
    }

    /**
     * 将协议层netconf消息转化成应用层的rpc响应消息
     *
     * @param replyMessage  协议层rpc消息
     * @return  转换后的消息
     */
    public static RpcReply convert2RpcReply(RpcReplyMessage replyMessage) {
        RpcReply reply = new RpcReply();
        reply.setMessageId(replyMessage.getMessageId());
        reply.setOk(replyMessage.getOk());
        reply.setContent(replyMessage.getData());
        reply.setErrors(reply.getErrors());
        return reply;
    }

    /**
     * 转换应用层消息为协议层的notificaiton消息
     *
     * @param notification  应用层通知消息
     * @return  协议层通知
     */
    public static NetconfMessage convert2Notification(RpcNotification notification) throws DocumentException {
        Document doc = XmlUtil.newDocument();
        Element root = doc.createElementNS(Namespace.NOTIFICATION, NotificationMessage.ELEMENT_NAME);
        Element eventTime = doc.createElement(NetconfConst.ELEMENT_EVENT_TIME);
        eventTime.setTextContent(LocalDateTime.now().format(TIME_FORMATTER));
        root.appendChild(eventTime);
        Element subscribe  = doc.createElementNS(notification.getNamespace(), notification.getSubscribeName());
        CDATASection cdata = doc.createCDATASection(notification.getContent());
        subscribe.appendChild(cdata);
        root.appendChild(subscribe);
        doc.appendChild(root);
        return NetconfMessage.of(doc);
    }

    /**
     * 将协议层的notificaiton消息转化称应用层消息
     *
     * @param notification  协议层的通知消息
     * @return  应用层rpc通知消息
     */
    public static RpcNotification convert2RpcNotification(NotificationMessage notification) {
        RpcNotification rpcNotification =  new RpcNotification();
        rpcNotification.setContent(notification.getContent());
        rpcNotification.setNamespace(notification.getNamespace());
        rpcNotification.setSubscribeName(notification.getSubscribeName());
        return rpcNotification;
    }
}
