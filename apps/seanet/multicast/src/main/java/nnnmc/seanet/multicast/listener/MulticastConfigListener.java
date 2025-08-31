package nnnmc.seanet.multicast.listener;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import org.onosproject.cfg.ConfigListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *    组播配置文件监听器
 * <pre/>
 *
 * @author heyishuai
 * @date 2024/2/01
 * @since SeaCentralCtl 2.4.0
 **/
public class MulticastConfigListener implements ConfigListener {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public void onConfigChange(ObjectNode changeConfig) {
        log.info("multicast config change, start to process");
        AppConfig.parseMulticastConfig(changeConfig);
        
        String sourcePeConfig = AppConfig.getSourcePeConfig().orElse("");
        MulticastCacheDaoImpl.getInstance().saveConfig(OsgiPropertyConstants.sourcePE, sourcePeConfig);
        log.info("multicast config change, process end");
    }
}
