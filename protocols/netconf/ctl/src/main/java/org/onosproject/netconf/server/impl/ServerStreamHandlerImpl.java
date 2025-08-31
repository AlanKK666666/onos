package org.onosproject.netconf.server.impl;

import nnnmc.seanet.utils.xml.XmlUtil;
import org.onosproject.net.netconf.rpc.Capability;
import org.onosproject.net.netconf.rpc.Namespace;
import org.onosproject.net.netconf.rpc.Operation;
import org.onosproject.netconf.DocumentException;
import org.onosproject.netconf.message.HelloMessage;
import org.onosproject.netconf.message.NetconfConst;
import org.onosproject.netconf.message.NetconfMessage;
import org.onosproject.netconf.message.NetconfMessageState;
import org.onosproject.netconf.message.RpcMessage;
import org.onosproject.netconf.message.RpcReplyMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.InterruptedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <pre>
 *  the implementation of {@link NetconfServerStreamHandler}
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public class ServerStreamHandlerImpl implements NetconfServerStreamHandler{
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(ServerStreamHandlerImpl.class);
    /**
     * message-id正则匹配
     */
    private static final Pattern MSGID_PATTERN = Pattern.compile("message-id=" + "\"(\\d+)\"");
    /**
     * netconf 消息队列最大支持读取后存储的数量大小
     */
    private static final int MSG_READ_BUFFER = 5000;
    /**
     * 服务端会话信息
     */
    private final NetconfServerSession session;
    /**
     * 上下文信息
     */
    private final NetconfSubsystemContext context;
    /**
     * 消息消费线程，用于从queue中取出消息，并进行处理
     */
    private final ExecutorService dispatcher;
    /**
     * delegate NetconfMessage to server controller
     */
    private final NetconfServerSessionDelegate delegate;
    /**
     * server wait application reply to client, initialize from subsystem context
     */
    private final Map<String, CompletableFuture<NetconfMessage>> replies;
    /**
     * 判断消费消息的线程dispatcher是否已经执行完了
     */
    private Future<?> dispatcherFuture = CompletableFuture.completedFuture(null);
    /**
     * 消息状态
     */
    private NetconfMessageState state = NetconfMessageState.NO_MATCHING_PATTERN;
    /**
     * 存储netconf消息的队列
     */
    private final BlockingQueue<NetconfMessage> queue = new LinkedBlockingQueue<>(MSG_READ_BUFFER);
    /**
     * 存储消息的备份队列，当queue满了之后消息会放入该队列
     */
    private final Deque<NetconfMessage> backupQueue = new ArrayDeque<>();

    /**
     * constructor
     * @param session   netconf server session
     * @param context   netconf subsystem context
     */
    public ServerStreamHandlerImpl(final NetconfServerSession session, final NetconfSubsystemContext context) {
        this.context = context;
        this.session = session;
        this.dispatcher = Executors.newSingleThreadExecutor();
        this.delegate = context.getDelegate();
        this.replies = context.getReplies();
    }


    @Override
    public void sendMessage(NetconfMessage message){
        if (Objects.isNull(message)) {
            throw new IllegalArgumentException("netconf message is null");
        }
        String xml = formatMessage(message);
        LOGGER.info("server send message to client, message=\n{}\n", xml);
        try {
            session.getOutputStream().write(xml.getBytes(StandardCharsets.UTF_8));
            session.getOutputStream().flush();
        } catch (IOException e) {
            LOGGER.error("netconf server send message exception.", e);
        }
    }

    /**
     * 格式化消息，添加xml的起始标记和结束标记
     * @param message   netconf消息
     * @return  格式化之后的字符串
     */
    private String formatMessage(NetconfMessage message) {
        StringBuilder sb = new StringBuilder();
        sb.append(NetconfConst.XML_HEADER).append(NetconfConst.NEW_LINE)
                .append(message.toXML())
                .append(NetconfConst.NEW_LINE)
                .append(NetconfConst.XML_END)
                .append(System.lineSeparator());
        return sb.toString();
    }

    @Override
    public void handleMessage() {
        LOGGER.info("netconf server stream handler start to handle message");
        session.setSessionStatus(NetconfSessionStatus.INIT);
        BufferedReader br = null;
        try {
            StringBuilder message = new StringBuilder();
            br = new BufferedReader(new InputStreamReader(session.getInputStream()));
            while (session.getSessionStatus() != NetconfSessionStatus.SESSION_CLOSED) {
                int cInt = br.read();
                if (cInt == -1) {
                    LOGGER.error("netconf server read error char(-1) from sesssion, close session.");
                    session.setSessionStatus(NetconfSessionStatus.SESSION_CLOSED);
                }
                char c = (char) cInt;
                state = state.evaluateChar(c);
                message.append(c);
                if (state == NetconfMessageState.END_PATTERN) {
                    message.replace(message.length() - NetconfConst.XML_END.length(),
                            message.length(), NetconfConst.EMPTY);
                    process(message.toString().trim());
                    message.setLength(0);
                } else if (state == NetconfMessageState.END_CHUNKED_PATTERN) {
                    String msg = message.toString();
                    msg = msg.replaceAll(NetconfConst.MSGLEN_REGEX_PATTERN, NetconfConst.EMPTY);
                    msg = msg.replaceAll(NetconfConst.XML_CHUNK_END, NetconfConst.EMPTY);
                    process(msg.trim());
                    message.setLength(0);
                }
            }
            LOGGER.warn("netconf session closed, handleMessage end.");
        } catch (IOException e) {
            if (e instanceof InterruptedIOException) {
                Thread.currentThread().interrupt();
                LOGGER.warn("netconf stream handler interrupted={}",Thread.currentThread().isInterrupted());
            } else {
                LOGGER.error(e.getMessage(), e);
            }
        } finally {
            if (Objects.nonNull(br)) {
                try {
                    br.close();
                } catch (IOException e) {
                   LOGGER.error(e.getMessage(), e);
                }
            }
            LOGGER.info("netconf server stream handler exit callback");
            session.getCallback().onExit(0);
        }
    }

    /**
     * 服务端处理从session中读取到的netconf消息xml
     *
     * @param xmlMessage    netconf xml message
     */
    private void process(String xmlMessage) {
        LOGGER.info("netconf server receive client message:\n{}\n", xmlMessage);
        String messageId = getMessageId(xmlMessage);
        try {
            Document doc = XmlUtil.readToDocument(xmlMessage);
            NetconfMessage message = NetconfMessage.of(doc);
            if (message instanceof HelloMessage) {
                HelloMessage replyHello = HelloMessage.createHello(Capability.getSupportedCapabilities(),
                        session.getSessionId());
                sendMessage(replyHello);
            } else if (message instanceof RpcMessage) {
                RpcMessage request = (RpcMessage) message;
                if (request.getOperation() == Operation.CLOSE_SESSION ||
                        request.getOperation() == Operation.KILL_SESSION) {
                    LOGGER.info("client close or kill session, clear current unhandled message.");
                    cleanMessageQueue();
                    sendMessage(createCloseSessionOk(request.getMessageId()));
                    closeCurrentSession();
                    return;
                }
                dispatchMessage(message);
            } else {
                dispatchMessage(message);
            }
        } catch (IOException | SAXException e) {
            LOGGER.error("netconf stream handler parse xml message exception", e);
        } catch (DocumentException e) {
            LOGGER.warn("convert document to NetconfMessage failed, send rpc-error reply to client");
            NetconfMessage errorReply = e.toRpcErrorReply(messageId);
            sendMessage(errorReply);
        }
    }

    /**
     * 处理收到的netconf消息，将消息放入队列中，然后异步循环从队列中阻塞读取消息，将读取到的消息
     * 通知到{@link NetconfServerControllerImpl}中进行处理，并等待上层返回结果。
     *
     * @param message   netconf消息
     */
    private void dispatchMessage(NetconfMessage message) {
        // 消息放入队列中，如果队列满，则放入备份队列尾部
        if (backupQueue.isEmpty()) {
            if (!queue.offer(message)) {
                LOGGER.warn("netconf message queue full, add message to backup queue");
                backupQueue.addFirst(message);
            }
        } else {
            backupQueue.addLast(message);
        }
        // 将备份队列的消息放入消息队列中，直到消息队列放满
        while (!backupQueue.isEmpty()) {
            NetconfMessage msg = backupQueue.pop();
            if (!queue.offer(msg)) {
                LOGGER.warn("message put to queue, but queue fulled");
                backupQueue.addFirst(message);
                break;
            }
        }
        //首次执行该方法一定返回true
        if (dispatcherFuture.isDone()) {
            // 消费线程由于某些原因执行完成了，收到消息后重新启动。异步处理从队列取出消息并处理
            dispatcherFuture = dispatcher.submit(() -> {
                String msgId="";
                try {
                    while (session.getSessionStatus() != NetconfSessionStatus.SESSION_CLOSED) {
                        //阻塞等待消息
                        NetconfMessage msg = queue.take();
                        msgId = msg.getMessageId();
                        CompletableFuture<NetconfMessage> replyFuture = new CompletableFuture<>();
                        replies.put(msg.getMessageId(), replyFuture);
                        delegate.notify(msg);
                        LOGGER.debug("waiting server reply for messageId={}", msg.getMessageId());
                        try {
                            NetconfMessage rpcReply = replyFuture.get(context.getWaitReplyTimeout(), TimeUnit.SECONDS);
                            sendMessage(rpcReply);
                        } catch (ExecutionException e) {
                            LOGGER.error(String.format("server complete message (message-id=%s) exception", msgId), e);
                        } catch (TimeoutException e) {
                            LOGGER.error("server waiting message (message-id={}) reply timeout ({} s).",
                                    msgId, context.getWaitReplyTimeout());
                            replies.remove(msgId);
                            sendMessage(RpcReplyMessage.createTimeoutReply(msgId));
                        }
                    }
                } catch (InterruptedException e) {
                    LOGGER.warn("netconf message dispatcher interruped, gracefully shutting down");
                    Thread.currentThread().interrupt();
                }
            });
        }
    }

    /**
     * 从xml中获取message-id的值，如果没有则返回空字符串
     * @param xmlMessage    xml消息
     * @return  message-id的值
     */
    private  String getMessageId(String xmlMessage) {
        Matcher matcher = MSGID_PATTERN.matcher(xmlMessage);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }

    /**
     * 清除资源，清除待处理的消息和等待响应的队列
     */
    private void cleanMessageQueue() {
        queue.clear();
        backupQueue.clear();
        replies.clear();
    }

    public NetconfMessage createCloseSessionOk(String messageId) throws DocumentException {
        Document doc = XmlUtil.newDocument();
        Element replyElement = doc.createElementNS(Namespace.BASE, RpcReplyMessage.ELEMENT_NAME);
        Element okElement = doc.createElement(NetconfConst.ELEMENT_OK);
        replyElement.appendChild(okElement);
        doc.appendChild(replyElement);
        return NetconfMessage.of(doc);
    }

    /**
     * 收到客户端的关闭session请求后，主动关闭session
     */
    private void closeCurrentSession() {
        if (Objects.nonNull(session) && Objects.nonNull(session.getServerSession())) {
            try {
                session.getServerSession().close();
            } catch (IOException e) {
                LOGGER.error("netconf server close session error", e);
            }
        }
    }

    @Override
    public void close() {
        session.setSessionStatus(NetconfSessionStatus.SESSION_CLOSED);
        dispatcher.shutdownNow();
    }
}
