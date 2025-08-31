package nnnmc.seanet.overlay;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.overlay.cli.OverlayService;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/2/1
 * @since SeaCentralCtl 1.4.0
 **/
public class OverlayCfgListener implements ConfigListener {
    private static final Logger log = LoggerFactory.getLogger(OverlayCfgListener.class);
    private OverlayService overlayService;
    private TaskExecuteService taskExecuteService;
    public OverlayCfgListener(OverlayService overlayService, TaskExecuteService taskExecuteService) {
        this.overlayService = overlayService;
        this.taskExecuteService = taskExecuteService;
    }

    /**
     * 配置变化通知
     *
     * @param config  变化后的配置文件
     */
    public void onConfigChange(ObjectNode config){
        log.info("config change event");
        taskExecuteService.schedule(()->processConfigChange(config));
    }
    private void processConfigChange(ObjectNode config){
        overlayService.updateWithCfg(config);
    }
}
