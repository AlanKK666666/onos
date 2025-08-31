package org.onosproject.netconf.message;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * <pre>
 *  netconf notification 消息
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class NotificationMessage extends NetconfMessage {

    public static final String ELEMENT_NAME = "notification";

    public NotificationMessage(Document xmlDocument) {
        super(xmlDocument);
    }


    /**
     * 获取通知内容
     * @return  通知内容json字符串
     */
    public String getContent() {
        Element element = getSubscribeElement();
        return element.getTextContent();
    }

    /**
     * 获取订阅名称
     * @return  订阅名称
     */
    public String getSubscribeName() {
        Element element = getSubscribeElement();
        return element.getNodeName();
    }

    /**
     * 获取订阅的namespace
     * @return  订阅的namespace
     */
    public String getNamespace() {
        Element element = getSubscribeElement();
        return element.getBaseURI();
    }

    /**
     * 获取订阅的元素
     *
     * @return  订阅元素
     */
    private Element getSubscribeElement() {
        Element root = getDocument().getDocumentElement();
        return (Element) root.getLastChild().getPreviousSibling();
    }
}
