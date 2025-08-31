package org.onosproject.net.netconf;

/**
 * <pre>
 *  netconf 消息事件监听器，此事件的通知方式并非使用平台的事件发送框架，
 *  而是采用注册listern的方式进行事件回调通知，目的是为了避免netconf
 *  消息处理对平台onos原生的事件处理有影响。
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetconfMessageEventListener {

    /**
     * 发送事件给注册了lisnter的接收者
     * @param event netconf消息事件
     */
    void post(NetconfMessageEvent event);
}
