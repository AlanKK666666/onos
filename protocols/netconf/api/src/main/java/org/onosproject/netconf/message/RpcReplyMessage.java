package org.onosproject.netconf.message;

import nnnmc.seanet.utils.xml.XmlUtil;
import org.onosproject.net.netconf.rpc.ErrorSeverity;
import org.onosproject.net.netconf.rpc.ErrorTag;
import org.onosproject.net.netconf.rpc.ErrorType;
import org.onosproject.net.netconf.rpc.Namespace;
import org.onosproject.net.netconf.rpc.RpcError;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * <pre>
 *  netconf rpc-reply消息
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class RpcReplyMessage extends NetconfMessage {

    public static final String ELEMENT_NAME = "rpc-reply";

    public RpcReplyMessage(Document xmlDocument) {
        super(xmlDocument);
    }

    /**
     * 获取rpc-reply元素中的data信息
     *
     * @return  返回data元素中包含的数据
     */
    public Map<String, String> getData() {
        Map<String, String> content = new HashMap<>();
        Document doc = getDocument();
        Element root = doc.getDocumentElement();
        NodeList items = root.getElementsByTagName(NetconfConst.ELEMENT_ITEM);
        for (int i=0; i<items.getLength(); i++) {
            Element item = (Element) items.item(i);
            String name = item.getAttribute(NetconfConst.ATTR_NAME);
            String cdata = item.getTextContent();
            content.put(name, cdata);
        }
        return content;
    }

    /**
     * 获取rpc-reply中的错误信息
     *
     * @return 错误信息
     */
    public Set<RpcError> getErrors() {
        Set<RpcError> errors = new HashSet<>();
        Document doc = getDocument();
        Element root = doc.getDocumentElement();
        NodeList rpcErrors = root.getChildNodes();
        for (int i=0; i<rpcErrors.getLength(); i++) {
            RpcError error = new RpcError();
            Element errorElement = (Element) rpcErrors.item(i);
            NodeList childNodes = errorElement.getChildNodes();
            for (int j=0; j< childNodes.getLength(); j++) {
                Element child = (Element) childNodes.item(i);
                String nodeName = child.getNodeName();
                if (NetconfConst.ELEMENT_ERROR_TYPE.equalsIgnoreCase(nodeName)) {
                    error.setErrorType(ErrorType.getErrorType(child.getTextContent()));
                }
                if (NetconfConst.ELEMENT_ERROR_TAG.equalsIgnoreCase(nodeName)) {
                    error.setErrorTag(ErrorTag.getErrorTagByValue(child.getTextContent()));
                }
                if (NetconfConst.ELEMENT_ERROR_SERVERITY.equalsIgnoreCase(nodeName)) {
                    error.setErrorSeverity(ErrorSeverity.getErrorSeverityByValue(child.getTextContent()));
                }
                if (NetconfConst.ELEMENT_ERROR_MESSAGE.equalsIgnoreCase(nodeName)) {
                    error.setErrorMessage(child.getTextContent());
                }
                if (NetconfConst.ELEMENT_ERROR_INFO.equalsIgnoreCase(nodeName)) {
                    error.setErrorInfo(child.getTextContent());
                }
            }
            errors.add(error);
        }
        return errors;
    }

    /**
     * 获取rpc-reply元素中的ok元素
     *
     * @return  true-存在ok元素；false-不存在ok元素
     */
    public boolean getOk() {
        Document doc = getDocument();
        Node okElement = doc.getElementsByTagName(NetconfConst.ELEMENT_OK).item(0);
        return okElement != null;
    }

    /**
     * 创建一个服务端处理message-id对应的消息超时的响应
     *
     * @param messageId     处理超时的消息id
     * @return  超时响应
     */
    public static RpcReplyMessage createTimeoutReply(String messageId) {
        Document doc = XmlUtil.newDocument();
        Element rpcReplyElement = doc.createElementNS(Namespace.BASE, ELEMENT_NAME);
        rpcReplyElement.setAttribute("message-id", messageId);
        Element rpcErrorElement = doc.createElement("rpc-error");

        Element severity = doc.createElement("error-severity");
        severity.setTextContent(ErrorSeverity.ERROR.getValue());
        rpcErrorElement.appendChild(severity);

        Element errorTag = doc.createElement("error-tag");
        errorTag.setTextContent("timeout");
        rpcErrorElement.appendChild(errorTag);

        Element errorType = doc.createElement("error-type");
        errorType.setTextContent(ErrorType.APPLICATION.getType());
        rpcErrorElement.appendChild(errorType);

        Element errorMessage = doc.createElement("error-message");
        errorMessage.setTextContent("wait application reply timeout");
        rpcErrorElement.appendChild(errorMessage);

        Element errorInfo = doc.createElement("error-info");
        errorInfo.setTextContent("none");
        rpcErrorElement.appendChild(errorInfo);

        rpcReplyElement.appendChild(rpcErrorElement);
        doc.appendChild(rpcReplyElement);
        return new RpcReplyMessage(doc);
    }
}
