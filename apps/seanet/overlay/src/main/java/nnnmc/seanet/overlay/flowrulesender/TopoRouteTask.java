package nnnmc.seanet.overlay.flowrulesender;
import nnnmc.seanet.overlay.OverlayUtil;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import nnnmc.seanet.overlay.service.OverlayMongoService;

import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * 删除某一拓扑所有路由
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2023/11/30
 * @since SeaCentralCtl 1.4.0
 **/
public class TopoRouteTask extends FlowRuleTask {
    private int topoId;
    private static final Logger log = LoggerFactory.getLogger(DeviceRoutesTask.class);
    private Map<DeviceId,List<OverlayRoute>> routeMap = new HashMap<>();

    /**
     * 构造函数，构造设备的全量表项下发/删除任务
     *
     * @param topoId
     */
    public TopoRouteTask(int topoId) {
        super(TaskType.TOPO_ROUTES_TASK, null);
        this.topoId = topoId;
    }
    @Override
    protected List<FlowRuleList> generatRules() {
        List<FlowRuleList> allRule = new ArrayList<>();
//        FlowRuleList ruleList = new FlowRuleList(false);
//        OverlayUtil overlayUtil = OverlayUtil.getInstance();
//        for(DeviceId deviceId : routeMap.keySet()){
//            if(OverlayUtil.getInstance().isDeviceReady(deviceId)){
//                for(OverlayRoute route : routeMap.get(deviceId)){
//                    ruleList.addAll(overlayUtil.getRulesFromRoute(deviceId,route,false));
//                }
//            }
//        }
//        allRule.add(ruleList);
        return allRule;
    }

    @Override
    protected int changeConfig() {
        OverlayUtil overlayUtil = OverlayUtil.getInstance();
        List<DeviceId> devices = overlayUtil.getOverlayMongoService().getDeviceIdByTopoId(topoId);
        for(DeviceId deviceId : devices){
            List<OverlayRoute> routes = overlayUtil.getOverlayMongoService().getOverlayRoute(topoId, deviceId);//获取该device路由
            routeMap.put(deviceId,routes);
        }
        return OverlayUtil.getInstance().getOverlayMongoService().delOverlayRib(topoId)? 0 : -1;  
    }
}
