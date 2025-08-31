package org.onosproject.netconf;

import nnnmc.seanet.utils.xml.XmlUtil;
import org.apache.commons.lang3.StringUtils;
import org.onosproject.net.netconf.rpc.Namespace;
import org.onosproject.netconf.message.NetconfMessage;
import org.onosproject.netconf.message.RpcReplyMessage;
import org.onosproject.netconf.rpc.ErrorSeverity;
import org.onosproject.netconf.rpc.ErrorTag;
import org.onosproject.netconf.rpc.ErrorType;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.Map;
import java.util.Objects;

/**
 * <pre>
 *  netconf document 异常定义，错误相关枚举类型参考rfc-6421定义
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class DocumentException extends Exception{

    public static final String RPC_ERROR = "rpc-error";
    public static final String ERROR_TYPE = "error-type";
    public static final String ERROR_TAG = "error-tag";
    public static final String ERROR_SEVERITY = "error-severity";
    public static final String ERROR_APP_TAG = "error-app-tag";
    public static final String ERROR_PATH = "error-path";
    public static final String ERROR_MESSAGE = "error-message";
    public static final String ERROR_INFO = "error-info";

    private final Map<String, String> errorInfo;

    private final ErrorType errorType;

    private final ErrorSeverity errorSeverity;

    private final ErrorTag errorTag;

    /**
     * constructor
     *
     * @param message           异常信息描述
     * @param errorType         rpc错误类型{@link ErrorTag}
     * @param errorSeverity     rpc错误等级{@link ErrorSeverity}
     * @param errorTag          rpc错误标记{@link ErrorTag}
     * @param errorInfo         rpc错误信息
     */
    public DocumentException(final String message, final ErrorType errorType, final ErrorSeverity errorSeverity,
                             final ErrorTag errorTag, final Map<String, String> errorInfo) {
        super(message);
        this.errorInfo = errorInfo;
        this.errorSeverity = errorSeverity;
        this.errorTag = errorTag;
        this.errorType = errorType;
    }

    /**
     * 将异常信息转会成rpc-reply消息
     *
     * @param messageId     rpc请求的消息ID
     * @return  rpc错误相应消息
     */
    public NetconfMessage toRpcErrorReply(String messageId) {
        Document doc  = XmlUtil.newDocument();
        Element rpcReplyElement = doc.createElementNS(Namespace.BASE, "rpc-reply");
        if (StringUtils.isNotEmpty(messageId)) {
            rpcReplyElement.setAttribute("message-id", messageId);
        }
        Element rpcErrorElement = doc.createElement("rpc-error");
        rpcReplyElement.appendChild(rpcErrorElement);

        if (Objects.nonNull(errorSeverity)) {
            Element serverty = doc.createElement(ERROR_SEVERITY);
            serverty.setTextContent(errorSeverity.value());
            rpcErrorElement.appendChild(serverty);
        }
        if (Objects.nonNull(errorType)) {
            Element type = doc.createElement(ERROR_TYPE);
            type.setTextContent(errorType.value());
            rpcErrorElement.appendChild(type);
        }
        if (Objects.nonNull(errorTag)) {
            Element tag = doc.createElement(ERROR_TAG);
            tag.setTextContent(errorTag.value());
            rpcErrorElement.appendChild(tag);
        }
        if (Objects.nonNull(errorInfo)) {
            errorInfo.forEach((k, v) -> {
                Element elementTag = doc.createElement(k);
                elementTag.setTextContent(v);
                rpcErrorElement.appendChild(elementTag);
            });
        }
        doc.appendChild(rpcReplyElement);
        return new RpcReplyMessage(doc);
    }
}
