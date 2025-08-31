package org.onosproject.netconf.message;

import nnnmc.seanet.utils.xml.XmlUtil;
import org.onosproject.net.netconf.rpc.Namespace;
import org.onosproject.netconf.DocumentException;
import org.onosproject.netconf.rpc.ErrorSeverity;
import org.onosproject.netconf.rpc.ErrorTag;
import org.onosproject.netconf.rpc.ErrorType;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.Map;
import java.util.Objects;

/**
 * <pre>
 *  协议层netconf消息，消息内容由Document进行xml解析
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class NetconfMessage {
    private final Document document;

    public NetconfMessage(final Document xmlDocument) {
        this.document = xmlDocument;
    }

    /**
     * 将Docuemnt消息转换成netconf消息
     *
     * @param document  xml消息
     * @return  netconf消息
     * @throws DocumentException .
     */
    public static NetconfMessage of(final Document document) throws DocumentException {
        final var root = document.getDocumentElement();
        final var rootName = root.getTagName();
        final var rootNs = root.getNamespaceURI();
        if (Objects.nonNull(rootNs)) {
            switch (rootNs) {
                case Namespace.BASE:
                    switch (rootName) {
                        case HelloMessage.ELEMENT_NAME:
                            return new HelloMessage(document);
                        case RpcMessage.ELEMENT_NAME:
                            return new RpcMessage(document);
                        case RpcReplyMessage.ELEMENT_NAME:
                            return new RpcReplyMessage(document);
                        default:
                            break;
                    }
                case Namespace.NOTIFICATION:
                    switch (rootName) {
                        case NotificationMessage.ELEMENT_NAME:
                            return new NotificationMessage(document);
                        default:
                            break;
                    }
                default:
                    throw new DocumentException("Unhandled namespace " + rootNs, ErrorType.PROTOCOL,
                            ErrorSeverity.ERROR, ErrorTag.UNKNOWN_NAMESPACE,  Map.of());
            }
        }
        throw new DocumentException("Unhandled namespace: null", ErrorType.PROTOCOL,
                ErrorSeverity.ERROR, ErrorTag.BAD_ELEMENT,  Map.of());
    }

    /**
     * 获取当前Netconf消息的Document对象
     * @return  netconf消息Docuemtn对象
     */
    public final Document getDocument() {
        return this.document;
    }

    /**
     * 获取消息中的message-id属性的值
     *
     * @return  返回消息ID，如果不存在返回空字符串
     */
    public final String getMessageId() {
        if (Objects.isNull(document)) {
            return "";
        }
        Element rootElement = this.document.getDocumentElement();
        String rootNs = rootElement.getNamespaceURI();
        if (Namespace.BASE.equalsIgnoreCase(rootNs)) {
            return rootElement.getAttribute("message-id");
        }
        return "";
    }

    /**
     * 将netconf消息转换成格式化之后的xml字符串
     *
     * @return  xml格式化后的字符串
     */
    public final String toXML() {
        return XmlUtil.readDocumentToXml(this.document);
    }
}
