package org.onosproject.net.netconf.impl;

import org.onosproject.net.DeviceId;
import org.onosproject.net.netconf.NetconfMessageEvent;
import org.onosproject.net.netconf.NetconfMessageEventListener;
import org.onosproject.net.netconf.NetconfMessageProvider;
import org.onosproject.net.netconf.NetconfMessageProviderRegistry;
import org.onosproject.net.netconf.NetconfMessageProviderService;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.rpc.NetconfRpcMessageFactory;
import org.onosproject.net.netconf.rpc.RpcNotification;
import org.onosproject.net.netconf.rpc.RpcReply;
import org.onosproject.net.netconf.rpc.RpcRequest;
import org.onosproject.net.provider.AbstractProviderRegistry;
import org.onosproject.net.provider.AbstractProviderService;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * <pre>
 *  netconf消息管理器，北向接口实现
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
@Component(immediate = true, service ={NetconfMessageService.class, NetconfMessageProviderRegistry.class})
public class NetconfMessageManager
        extends AbstractProviderRegistry<NetconfMessageProvider, NetconfMessageProviderService>
        implements NetconfMessageProviderRegistry, NetconfMessageService {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfMessageManager.class);

    private Set<NetconfMessageEventListener> eventListers = new HashSet<>();

    private static final String PROVIDER_SCHEMA = "netconf";

    @Activate
    public void activate() {
    }

    @Deactivate
    public void deactivate() {
    }

    @Override
    protected NetconfMessageProviderService createProviderService(NetconfMessageProvider provider) {
        return new InternalNetconfMessageProviderService(provider);
    }

    @Override
    public void addNetconfMessageEventListener(NetconfMessageEventListener listener) {
        if (!eventListers.contains(listener)) {
            eventListers.add(listener);
        }
    }

    @Override
    public void removeNetconfMessageEventListener(NetconfMessageEventListener listener) {
        eventListers.remove(listener);
    }

    @Override
    public CompletableFuture<RpcReply> sendRpcRequest(DeviceId deviceId, RpcRequest request) {
        NetconfMessageProvider provider = getProvider(PROVIDER_SCHEMA);
        return provider.rpcRequest(deviceId, request);
    }

    @Override
    public RpcReply sendRpcRequestSync(DeviceId deviceId, RpcRequest request) {
        NetconfMessageProvider provider = getProvider(PROVIDER_SCHEMA);
        return provider.rpcRequestSync(deviceId, request);
    }

    @Override
    public void sendNotification(RpcNotification notification) {
        NetconfMessageProvider provider = getProvider(PROVIDER_SCHEMA);
        provider.sendNotification(notification);
    }

    @Override
    public void sendRpcReply(RpcReply reply) {
        NetconfMessageProvider provider = getProvider(PROVIDER_SCHEMA);
        provider.sendRpcReply(reply);
    }

    /**
     * NetconfMessageProviderService实现
     */
    private class InternalNetconfMessageProviderService
            extends AbstractProviderService<NetconfMessageProvider>
            implements NetconfMessageProviderService {

        protected InternalNetconfMessageProviderService (NetconfMessageProvider provider) {
            super(provider);
        }

        @Override
        public void handleRpcRequest(RpcRequest rpcRequest) {
            LOGGER.debug("receive netconf rpc request form client, rpc request={}", rpcRequest);
            NetconfMessageEvent event = null;
            switch (rpcRequest.getOperation()) {
                case GET:
                case GET_CONFIG:
                    event = new NetconfMessageEvent(NetconfMessageEvent.Type.GET_CONFIG, rpcRequest);
                    break;
                case EDIT_CONFIG:
                    event = new NetconfMessageEvent(NetconfMessageEvent.Type.EDIT_CONFIG, rpcRequest);
                    sendRpcReply(NetconfRpcMessageFactory.newRpcReplyOk(rpcRequest.getMessageId()));
                    break;
                case SYNC_STATUS:
                    event = new NetconfMessageEvent(NetconfMessageEvent.Type.SYNC_STATUS, rpcRequest);
                    break;
                case CREATE_SUBSCRIPTION:
                    event = new NetconfMessageEvent(NetconfMessageEvent.Type.CREATE_SUBSCRIBTION, rpcRequest);
                    break;
                default:
                    LOGGER.error("unsupport rpc Operation :{}", rpcRequest.getOperation().name());
                    break;
            }
            if (Objects.nonNull(event)) {
                for (NetconfMessageEventListener listener : eventListers) {
                    listener.post(event);
                }
            }
        }

        @Override
        public void handleNotification(RpcNotification notification) {
            if (Objects.isNull(notification)) {
                throw new IllegalArgumentException("reveive netconf notification is null");
            }
            LOGGER.debug("receive netconf notification: {}", notification);
            NetconfMessageEvent event = new NetconfMessageEvent(NetconfMessageEvent.Type.NOTIFICATION, notification);
            for (NetconfMessageEventListener listener : eventListers) {
                listener.post(event);
            }
        }
    }
}
