package org.onosproject.net.netconf;

import org.onosproject.net.provider.ProviderRegistry;

/**
 * <pre>
 *  netconf message provider registry, 该接口由NetconfMessageManager实现，用于连接北向接口
 *  便于provider层调用provider service接口传递消息到core里面
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfMessageProviderRegistry
        extends ProviderRegistry<NetconfMessageProvider, NetconfMessageProviderService> {

}
