package org.onosproject.cfg;

import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * <pre>
 *  配置监听器，需要监听配置文件变化的使用方实现，注册到平台后，平台在监控到内容变化时，会回调该方法
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/31
 * @since SeaCentralCtl 1.4.0
 **/
public interface ConfigListener {

    /**
     * 配置变化通知
     *
     * @param changeConfig  变化后的配置文件
     */
    void onConfigChange(ObjectNode changeConfig);
}
