package org.onosproject.provider.netconf.message;

import org.onosproject.net.DeviceId;
import org.onosproject.net.netconf.NetconfMessageProvider;
import org.onosproject.net.netconf.NetconfMessageProviderRegistry;
import org.onosproject.net.netconf.NetconfMessageProviderService;
import org.onosproject.net.netconf.rpc.RpcNotification;
import org.onosproject.net.netconf.rpc.RpcReply;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.onosproject.net.provider.AbstractProvider;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.netconf.DocumentException;
import org.onosproject.netconf.NetconfController;
import org.onosproject.netconf.NetconfDevice;
import org.onosproject.netconf.NetconfSession;
import org.onosproject.netconf.message.NetconfMessage;
import org.onosproject.netconf.message.NotificationMessage;
import org.onosproject.netconf.message.RpcMessage;
import org.onosproject.netconf.message.RpcReplyMessage;
import org.onosproject.netconf.server.NetconfMessageListener;
import org.onosproject.netconf.server.NetconfServerController;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * <pre>
 *  netconf 消息提供层，用于连接北向接口和协议，同时在此处进行core层的netconf消息和协议层的netconf消息转换。
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
@Component(immediate = true)
public class NetconfMsgProvider extends AbstractProvider implements NetconfMessageProvider {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfMsgProvider.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetconfMessageProviderRegistry providerRegistry;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetconfServerController serverController;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetconfController clientController;
    /**
     * 消息监听器，接受协议层回调的消息，该listener会注册到serverController和clientController
     */
    private final NetconfMessageListener messageListener = new InternalNetconfMessageListener();
    /**
     * 回调消息到core层的接口
     */
    private NetconfMessageProviderService providerService;

    /**
     * constructor for messageProvider
     */
    public NetconfMsgProvider() {
        super(new ProviderId("netconf", "org.onosproject.provider.netconf.message"));
    }

    @Activate
    public void activate(ComponentContext context) {

        serverController.addNetconfMessageListener(messageListener);
        clientController.addNetconfMessageListener(messageListener);
        providerService = providerRegistry.register(this);
        LOGGER.info("netconf message provider started");
    }

    @Modified
    public void modified(ComponentContext context) {

    }

    @Deactivate
    public void deactivate() {
        serverController.removeNetconfMessageListener(messageListener);
        clientController.removeNetconfMessageListener(messageListener);
        providerRegistry.unregister(this);
        providerService = null;

        LOGGER.info("netconf message provider deactived");
    }

    @Override
    public CompletableFuture<RpcReply> rpcRequest(DeviceId deviceId, RpcRequest request) {
        try {
            NetconfDevice netconfDevice = clientController.getNetconfDevice(deviceId);
            if (Objects.isNull(netconfDevice)) {
                throw new RuntimeException(String.format("netconf device: %s not exist.", deviceId));
            }
            if (!netconfDevice.isActive()) {
                throw new RuntimeException(String.format("netconf device: %s is not active", deviceId));
            }
            NetconfSession session = netconfDevice.getSession();
            NetconfMessage rpcMessage = NetconfMessageConverter.convert2RpcMessage(request);
            return session.sendNetconfMessage(rpcMessage).handle((result, e) -> {
               if (e != null) {
                    throw new RuntimeException(e);
               } else {
                   return NetconfMessageConverter.convert2RpcReply((RpcReplyMessage) result);
               }
            });

        } catch (Exception e) {
            LOGGER.error("send rpc request exception, deviceId={}", deviceId);
            throw new RuntimeException(e);
        }
    }

    @Override
    public RpcReply rpcRequestSync(DeviceId deviceId, RpcRequest request) {
        try {
            NetconfDevice netconfDevice = clientController.getNetconfDevice(deviceId);
            if (Objects.isNull(netconfDevice)) {
                throw new RuntimeException(String.format("netconf device: %s not exist.", deviceId));
            }
            if (!netconfDevice.isActive()) {
                throw new RuntimeException(String.format("netconf device: %s is not active", deviceId));
            }
            NetconfSession session = netconfDevice.getSession();
            NetconfMessage rpcMessage = NetconfMessageConverter.convert2RpcMessage(request);
            NetconfMessage replyMessage = session.sendNetconfMessageSync(rpcMessage);
            return NetconfMessageConverter.convert2RpcReply((RpcReplyMessage) replyMessage);
        } catch (Exception e) {
            LOGGER.error("send rpc request sync exception, deviceId={}", deviceId);
            throw new RuntimeException(e);
        }
    }

    @Override
    public void sendRpcReply(RpcReply rpcReply) {
        try {
            NetconfMessage replyMessage = NetconfMessageConverter.convert2RpcReplyMessage(rpcReply);
            serverController.rpcReply(replyMessage);
        } catch (DocumentException e) {
            LOGGER.error("convert RpcReply to RpcReplyMessage failed, messageId={}", rpcReply.getMessageId());
            throw new RuntimeException(e);
        }
    }

    @Override
    public void sendNotification(RpcNotification notification) {
        try {
            NetconfMessage notify = NetconfMessageConverter.convert2Notification(notification);
            serverController.sendNotification(notify);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 接受协议层上报的netconf消息，根据消息类型进行分类处理
     * 此处相当于服务端或客户端协议层收到的消息，向上传递，
     * 客户端或者服务端所在的协议册该，调用该listener实例进行回调时，需要加锁进行发送
     */
    private class InternalNetconfMessageListener implements NetconfMessageListener {

        @Override
        public void handleMessage(NetconfMessage message) {
            if (message instanceof RpcMessage) {
                RpcRequest rpcRequest = NetconfMessageConverter.convert2RpcRequest((RpcMessage) message);
                providerService.handleRpcRequest(rpcRequest);
            } else if (message instanceof NotificationMessage) {
                RpcNotification rpcNotificaiton = NetconfMessageConverter
                        .convert2RpcNotification((NotificationMessage) message);
                providerService.handleNotification(rpcNotificaiton);
            } else if (message instanceof RpcReplyMessage) {
                // rpc-reply消息是通过客户端调用，直接返回到方法的返回值里面（同步或异步返回）
                // 正常情况下，这里不应该有reply的消息到达这里
                LOGGER.warn("rpc reply message should't handle here !!!");
            }
        }
    }
}
