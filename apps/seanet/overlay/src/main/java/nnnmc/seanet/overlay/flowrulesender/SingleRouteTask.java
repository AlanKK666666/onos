package nnnmc.seanet.overlay.flowrulesender;

import nnnmc.seanet.overlay.OverlayUtil;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


/**
 * 表项下发任务，实现单台设备所有表项的下发，收到flowRule事件时判断是否结束
 *  
 * @author xiewei
 * @date 2023/11/23
 * @since SeaCentralCtl 1.4.0
 **/
public class SingleRouteTask extends FlowRuleTask{
    private OverlayRoute route = null;//下发/删除的route
    private static final Logger log = LoggerFactory.getLogger(DeviceRoutesTask.class);
    private boolean add ;//是否为添加任务

    /**
     * 构造函数，构造设备的全量表项下发/删除任务
     *
     * @param deviceId 设备id
     * @param add 任务执行的动作，删除或添加
     */
    public SingleRouteTask(DeviceId deviceId, OverlayRoute route, boolean add) {
        super(TaskType.SINGLE_ROUTES_TASK, deviceId);
        this.route = route;
        this.add = add;
    }
    @Override
    protected List<FlowRuleList> generatRules() {
        List<FlowRuleList> allRule = new ArrayList<>();
//        if(!OverlayUtil.getInstance().isDeviceReady(deviceId)){
//            return allRule;
//        }
//        FlowRuleList ruleList = new FlowRuleList(add,OverlayUtil.getInstance().getRulesFromRoute(deviceId, route,add));
//        allRule.add(ruleList);
        return allRule;
    }

    @Override
    protected int changeConfig() {
        int checkRes = 0;
        if(add){
            checkRes = OverlayUtil.getInstance().getOverlayMongoService().cantAddRoute(route.getTopoId(), deviceId, route.getDstOverlayNa(), route.getNextHopNa());
        }else{
            checkRes = OverlayUtil.getInstance().getOverlayMongoService().cantDelRoute(route.getTopoId(), deviceId, route.getDstOverlayNa(), route.getNextHopNa());
        }
        if(checkRes != 0){
            return checkRes;
        }
        if(add){
            return  OverlayUtil.getInstance().getOverlayMongoService().addOverlayRib(route.getTopoId(), deviceId, route.getDstOverlayNa(), route.getNextHopNa())? 0 : -1;
        }else{
            return  OverlayUtil.getInstance().getOverlayMongoService().delOverlayRib(route.getTopoId(), deviceId, route.getDstOverlayNa(), route.getNextHopNa())? 0 : -1;
        }
    }
}
