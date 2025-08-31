package nnnmc.seanet.overlay;

import nnnmc.seanet.overlay.flowrulesender.OverlayRuleSender;
import org.onosproject.store.service.mongo.DocumentEvent;
import org.onosproject.store.service.mongo.DocumentEventListener;
import nnnmc.seanet.overlay.entity.OverlayLink;
import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import nnnmc.seanet.overlay.service.OverlayMongoService;
import nnnmc.seanet.overlay.service.OverlayMongoTable;
import org.onosproject.core.ApplicationId;
import nnnmc.seanet.overlay.entity.OverlayRule;

import org.onosproject.net.DeviceId;
import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.mastership.MastershipService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.HashMap;
import java.util.Map;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/5/25
 * @since SeaCentralCtl 1.4.0
 **/
public class OverlayDBListener implements DocumentEventListener{
    private static final Logger log = LoggerFactory.getLogger(OverlayDBListener.class);
    private OverlayRuleSender ruleSender;
    private ApplicationId appId;
    private TaskExecuteService taskExecuteService;
    private OverlayMongoService overlayMongoService;
    private MastershipService mastershipService;

    public OverlayDBListener(OverlayRuleSender flowRuleSender, ApplicationId appId, TaskExecuteService taskExecuteService, OverlayMongoService overlayMongoService, MastershipService mastershipService){
        super();
        this.ruleSender = flowRuleSender;
        this.appId = appId;
        this.taskExecuteService = taskExecuteService;
        this.overlayMongoService = overlayMongoService;
        this.mastershipService = mastershipService;
        this.ruleSender = flowRuleSender;
    }

    @Override
    public void event(DocumentEvent event) {
        OverlayRoute overlayRoute = getOverlayRoute(event);
        DeviceId deviceId = overlayRoute.getDeviceId();
        if (Objects.isNull(overlayRoute)) {
            log.info(" process overlay route event:{} null", event.type());
            return;
        }
        if (!mastershipService.isLocalMaster(deviceId)) {
            log.info("process overlay route event: not master");
            return;
        }
        log.info("process overlay route event:{}", event.type());
        switch (event.type()) {
            case INSERT:
                // 添加路由表项
                ruleSender.onDBRouteChange(deviceId,overlayRoute,true);
                break;
            case REMOVE:
                // 删除路由表项
                ruleSender.onDBRouteChange(deviceId,overlayRoute,false);
                break;
            default:
                break;
        }
    }

    private OverlayRoute getOverlayRoute(DocumentEvent event) {
        Map<String, Object> routeMap = new HashMap<>();
        switch (event.type()) {
            case INSERT:
                // 添加路由
                routeMap = event.newValue();
                break;
            case REMOVE:
                // 删除路由
                routeMap = event.oldValue();
                break;
            default:
                break;
        }
        if (routeMap.isEmpty()) {
            return null;
        }
        int topoId = (int) routeMap.get(OverlayMongoTable.OverlayRouteField.TOPO_ID);
        String deviceId = (String) routeMap.get(OverlayMongoTable.OverlayRouteField.DEVICE_ID);
        String dstNa = (String) routeMap.get(OverlayMongoTable.OverlayRouteField.DST_NA);
        String nexHopNa = (String) routeMap.get(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA);
        OverlayRoute route = new OverlayRoute(topoId, DeviceId.deviceId(deviceId),
                new OverlayIp(dstNa), new OverlayIp(nexHopNa));
        return route;
    }

}
