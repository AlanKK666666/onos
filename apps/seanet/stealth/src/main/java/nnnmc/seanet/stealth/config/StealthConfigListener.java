package nnnmc.seanet.stealth.config;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.stealth.consts.StealthPropertyConst;
import org.onosproject.cfg.ConfigListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.stealth.api.StealthConfigService;

/**
 * <pre>
 *
 * <pre/>
 * 配置文件监听
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthConfigListener implements ConfigListener {
    public final Logger log = LoggerFactory.getLogger(getClass());

    private final StealthConfigService stealthConfigService;

    private static StealthConfigListener instance;

    private StealthConfigListener(StealthConfigService stealthConfigService){
        this.stealthConfigService= stealthConfigService;
    }
    public synchronized static  StealthConfigListener createStealthConfigListener(StealthConfigService stealthConfigService){
        if (instance==null){
            instance = new StealthConfigListener(stealthConfigService);
        }
        return instance;
    }

    @Override
    public  void onConfigChange(ObjectNode changeConfig){
        log.info("stealth config change:{}",changeConfig.toString());
        stealthConfigService.handleStealConf(changeConfig);
    };

}

