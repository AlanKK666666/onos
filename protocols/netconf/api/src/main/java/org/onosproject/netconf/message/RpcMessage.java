package org.onosproject.netconf.message;

import org.onosproject.net.netconf.rpc.Operation;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <pre>
 *  netconf rpc 消息
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class RpcMessage extends NetconfMessage {

    public static final String ELEMENT_NAME = "rpc";

    /**
     * item 元素名称
     */
    private static final String ELEMENT_ITEM = "item";
    /**
     * item元素的name属性名称
     */
    private static final String ATTR_NAME = "name";

    public RpcMessage(Document xmlDocument) {
        super(xmlDocument);
    }

    /**
     * 获取rpc请求操作类型
     *
     * @return  rpc操作类型
     */
    public Operation getOperation() {
        Element root = getDocument().getDocumentElement();
        Node first = root.getFirstChild();
        if (first.getNodeType() == Node.TEXT_NODE) {
            return Operation.getOperation(first.getNextSibling().getNodeName());
        }
        return Operation.getOperation(first.getNodeName());
    }

    /**
     * 获取rpc请求作用的datastore源
     *
     * @return  datastoreId
     */
    public String getSource() {
        Element root = getDocument().getDocumentElement();
        Node source = root.getElementsByTagName("source").item(0);
        if (Objects.nonNull(source)) {
            return source.getTextContent();
        }
        return NetconfConst.EMPTY;
    }

    /**
     * 获取rpc请求作用的目的datastore
     * @return  datastore名称
     */
    public String getTarget() {
        Element root = getDocument().getDocumentElement();
        Node target = root.getElementsByTagName("target").item(0);
        if (Objects.nonNull(target)) {
            return target.getTextContent();
        }
        return NetconfConst.EMPTY;
    }

    /**
     * 获取过滤条件，目前仅支持根据APP名称过滤
     *
     * @return  过滤条件
     */
    public List<String> getFilter() {
        List<String> filter = new ArrayList<>();
        Element root = getDocument().getDocumentElement();
        NodeList items = root.getElementsByTagName(ELEMENT_ITEM);
        for (int i=0; i < items.getLength(); i++) {
            Element item = (Element) items.item(i);
            filter.add(item.getAttribute(ATTR_NAME));
        }
        return filter;
    }

    /**
     * 获取rpc请求的内容，具体内容参数的含义见{@link org.onosproject.net.netconf.rpc.RpcRequest}类中的注释
     *
     * @return  内容详情
     */
    public Map<String, String> getContent() {
        Element root = getDocument().getDocumentElement();
        Operation op = getOperation();
        switch (op) {
            case EDIT_CONFIG:
            case SYNC_STATUS:
                return parseItemConfig(root);
            case CREATE_SUBSCRIPTION:
                return parseSubscribe(root);
            default:
                throw new IllegalArgumentException("unsupport Operation when parse RpcMessage :" + op.name());
        }
    }

    /**
     * 根据操作类型解析items中的内容
     *
     * @param root  xml根元素
     * @return  items中的内容
     */
    private Map<String, String> parseItemConfig(Element root) {
        Map<String, String> content = new HashMap<>();
        NodeList items = root.getElementsByTagName(ELEMENT_ITEM);
        for (int i=0; i<items.getLength(); i++) {
            Element item = (Element) items.item(i);
            content.put(item.getAttribute(ATTR_NAME), item.getTextContent());
        }
        return content;
    }

    /**
     * 解析订阅的名称和命名空间，订阅信息： K-订阅名称；V-订阅的命名空间
     *
     * @param root  元素节点
     * @return  订阅信息
     */
    private Map<String, String> parseSubscribe(Element root) {
        Map<String, String> content = new HashMap<>();
        NodeList items = root.getElementsByTagName(ELEMENT_ITEM);
        for (int i=0; i<items.getLength(); i++) {
            Element item = (Element) items.item(i);
            content.put(item.getAttribute(NetconfConst.ATTR_NAME), item.getBaseURI());
        }
        return content;
    }
}
