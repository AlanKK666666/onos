package nnnmc.seanet.multicast.listener;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.multicast.bean.AppConfig;
import org.redisson.api.map.event.EntryEvent;
import org.redisson.api.map.event.EntryUpdatedListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * 组播配置更新的监听器
 */
public class ConfigUpdateListener implements EntryUpdatedListener<String, String> {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public void onUpdated(EntryEvent<String, String> event) {
        String key = event.getKey();
        String value = event.getValue();
        log.info("multicast config update, {}:{}", key, value);

        ObjectNode multicastNode = AppConfig.getMulticastNode(value);

        AppConfig.parseMulticastConfig(multicastNode);
    }
}
