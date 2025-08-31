package org.onosproject.netconf.message;

/**
 * <pre>
 *  netocnf相关常量定义
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public final class NetconfConst {
    /**
     * 消息头
     */
    public static final String XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";
    /**
     * 换行
     */
    public static final String NEW_LINE = "\n";
    /**
     * 消息结束符号,base 1.0
     */
    public static final String XML_END = "]]>]]>";
    /**
     * 匹配chunk模式下的xml消息的开头部分的正则表达式，base1.1
     */
    public static final String MSGLEN_REGEX_PATTERN = "\n#\\d+\n";
    /**
     * netconf base 1.1 xml message end flag
     */
    public static final String XML_CHUNK_END = "\n##\n";
    /**
     * 空字符串
     */
    public static final String EMPTY = "";

    /**
     * xml中的items元素名称
     */
    public static final String ELEMENT_ITEMS = "items";
    /**
     * xml中的item元素名称
     */
    public static final String ELEMENT_ITEM = "item";
    /**
     * xml中的source元素名称
     */
    public static final String ELEMENT_SOURCE = "source";
    /**
     * xml中的target元素名称
     */
    public static final String ELEMENT_TARGET = "target";
    /**
     * xml中的config元素名称
     */
    public static final String ELEMENT_CONFIG = "config";
    /**
     * xml中的data元素名称
     */
    public static final String ELEMENT_DATA = "data";
    /**
     * xml中的status元素名称
     */
    public static final String ELEMENT_STATUS = "status";
    /**
     * xml元素中的name属性
     */
    public static final String ATTR_NAME = "name";

    /**
     * xml元素中的message-id属性
     */
    public static final String ATTR_MESSAGE_ID = "message-id";
    /**
     * xml中的rpc-error元素名称
     */
    public static final String ELEMENT_RPC_ERROR = "rpc-error";
    /**
     * xml中的error-type元素名称
     */
    public static final String ELEMENT_ERROR_TYPE = "error-type";
    /**
     * xml中的error-tag元素名称
     */
    public static final String ELEMENT_ERROR_TAG = "error-tag";
    /**
     * xml中的error-serverity元素名称
     */
    public static final String ELEMENT_ERROR_SERVERITY = "error-serverity";
    /**
     * xml中的error-message元素名称
     */
    public static final String ELEMENT_ERROR_MESSAGE = "error-message";
    /**
     * xml中的error-info元素名称
     */
    public static final String ELEMENT_ERROR_INFO = "error-info";
    /**
     * ok元素
     */
    public static final String ELEMENT_OK = "ok";
    /**
     * xml中的eventTime元素
     */
    public static final String ELEMENT_EVENT_TIME = "eventTime";
}
