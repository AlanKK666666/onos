package org.onosproject.netconf.message;

import nnnmc.seanet.utils.xml.XmlUtil;
import org.onosproject.net.netconf.rpc.Capability;
import org.onosproject.net.netconf.rpc.Namespace;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.List;

/**
 * <pre>
 *  netconf hello消息
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class HelloMessage extends NetconfMessage{

    public static final String ELEMENT_NAME = "hello";
    public HelloMessage(Document xmlDocument) {
        super(xmlDocument);
    }

    /**
     * 创建一个hello消息，用于服务端返回给客户端
     * @param capabilities  服务端支持的能力集
     * @param sessionId     客户端与服务端建立ssh连接的会话信息
     * @return  hello消息
     */
    public static HelloMessage createHello(List<Capability> capabilities, long sessionId) {
        Document doc = XmlUtil.newDocument();
        Element root = doc.createElementNS(Namespace.BASE, ELEMENT_NAME);
        Element capabilitiesElement = doc.createElement("capabilities");
        for (Capability capability : capabilities) {
            Element capabilityElement = doc.createElement("capability");
            capabilityElement.setTextContent(capability.toString());
            capabilitiesElement.appendChild(capabilityElement);
        }
        if (sessionId >= 0) {
            Element sessionIdElement = doc.createElement("session-id");
            sessionIdElement.setTextContent(String.valueOf(sessionId));
            root.appendChild(sessionIdElement);
        }
        root.appendChild(capabilitiesElement);
        doc.appendChild(root);
        return new HelloMessage(doc);
    }
}
