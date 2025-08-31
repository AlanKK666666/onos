package nnnmc.seanet.hello;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.onosproject.cfg.ConfigListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/2/4
 * @since SeaCentralCtl 1.4.0
 **/
public class TestConfigListener  implements ConfigListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(TestConfigListener.class);
    @Override
    public void onConfigChange(ObjectNode changeConfig) {
        LOGGER.info("config info : {}", changeConfig);
    }
}
