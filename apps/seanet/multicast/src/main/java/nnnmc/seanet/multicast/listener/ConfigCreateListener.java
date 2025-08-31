package nnnmc.seanet.multicast.listener;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.multicast.bean.AppConfig;
import org.redisson.api.map.event.EntryCreatedListener;
import org.redisson.api.map.event.EntryEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * 组播配置创建的监听器
 */
public class ConfigCreateListener implements EntryCreatedListener<String, String> {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public void onCreated(EntryEvent<String, String> event) {
        String key = event.getKey();
        String value = event.getValue();
        log.info("multicast config create, {}:{}", key, value);

        ObjectNode multicastNode = AppConfig.getMulticastNode(value);

        AppConfig.parseMulticastConfig(multicastNode);
    }
}
