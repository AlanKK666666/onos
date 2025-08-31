package nnnmc.seanet.multicast.listener;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.seaep.SeaepServiceImply;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.task.QueryLittleNodeTask;
import org.onosproject.cfg.ConfigListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;


/**
 * common config监听器
 */
public class CommonConfigListener implements ConfigListener {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public void onConfigChange(ObjectNode changeConfig) {
        log.info("common config change, start to process");
        AppConfig.parseCommonConfig(changeConfig);
        try {
            QueryLittleNodeTask task = new QueryLittleNodeTask(MulticastServiceImpl.getInstance(), SeaepServiceImply.getInstance());
            task.run();
        } catch (Exception e) {
            StackTraceElement[] stackTrace = e.getStackTrace();
            log.error("run error, e:{}, error at:{}",
                    e, (stackTrace == null || stackTrace.length == 0) ? null : stackTrace[0]);
        }
        log.info("common config change, process end");
    }
}
