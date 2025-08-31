package nnnmc.seanet.overlay.flowrulesender;

import nnnmc.seanet.overlay.OverlayUtil;
import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import nnnmc.seanet.overlay.service.OverlayMongoService;

import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import nnnmc.seanet.common.util.DeviceUtil;

/**
 * IP变化时更新路由表项
 *
 * 不改变数据库配置
 *
 * @author xiewei
 * @date 2023/12/27
 * @since SeaCentralCtl 1.4.0
 **/
public class RouteUpdateTask extends FlowRuleTask{
    private Ip6Address oldIntfIp;
    private Ip6Address newIntfIp;
    private OverlayIp overlayIp;
    private boolean littleNode;
    private OverlayUtil overlayUtil;
    private static final Logger log = LoggerFactory.getLogger(DeviceRoutesTask.class);

    /**
     * 构造路由更新任务
     * @param deviceId
     * @param overlayIp
     * @param oldIntfIp
     * @param newIntfIp
     * @param littleNode 是否为小节点
     */
    public RouteUpdateTask(DeviceId deviceId, OverlayIp overlayIp, Ip6Address oldIntfIp, Ip6Address newIntfIp, boolean littleNode) {
        super(TaskType.ROUTE_UPDATE_TASK, deviceId);
        this.overlayIp = overlayIp;
        this.oldIntfIp = oldIntfIp;
        this.newIntfIp = newIntfIp;
        this.littleNode = littleNode;
        this.overlayUtil =OverlayUtil.getInstance();
    }
    @Override
    protected List<FlowRuleList> generatRules() {
        List<FlowRuleList> allRule = new ArrayList<>();
        if(littleNode){
            allRule.add(generatIntfIpRules(oldIntfIp, false));
            allRule.add(generatIntfIpRules(newIntfIp, true));
        }else{
            allRule.add(generatIntfIpRules4BigNode(true));
        }
        return allRule;
    }

    @Override
    protected int changeConfig() {
        return 0;
    }

    protected FlowRuleList generatIntfIpRules(Ip6Address intfIp, boolean add) {
        FlowRuleList ruleList = new FlowRuleList(add);
        if(intfIp == null){
            return ruleList;
        }
        OverlayMongoService overlayMongoService = overlayUtil.getOverlayMongoService();
        Set<Integer> topos = overlayMongoService.getTopoIdsByDeviceId(deviceId);
        for(int topoId : topos){
            List<OverlayRoute> routes = overlayMongoService.getOverlayRoute(topoId, overlayIp);
            for(OverlayRoute route : routes){
                if(overlayUtil.isDeviceReady(route.getDeviceId())){
                    ruleList.addAll(overlayUtil.getRulesFromRoute(route.getDeviceId(),route,add,overlayIp,intfIp));
                }
            }
        }
        return ruleList;
    }

    /**
     * 大节点ip更新时，查找以该ip作为源ip的路由下发
     * @param add
     * @return
     */
    protected FlowRuleList generatIntfIpRules4BigNode(boolean add) {
        FlowRuleList ruleList = new FlowRuleList(add);
        OverlayMongoService overlayMongoService = overlayUtil.getOverlayMongoService();
        Set<Integer> topos = overlayMongoService.getTopoIdsByDeviceId(deviceId);
        for(int topoId : topos){
            Set<OverlayIp> nextHops = overlayMongoService.getNextHops(topoId, deviceId, overlayIp);
            for(OverlayIp nextHop : nextHops){
                List<OverlayRoute> routes = overlayMongoService.getRoutes2NextHop(topoId,deviceId,nextHop);
                for(OverlayRoute route : routes){
                    if(overlayUtil.isDeviceReady(route.getDeviceId())){
                        ruleList.addAll(overlayUtil.getRulesFromRoute(route.getDeviceId(),route,add));
                    }
                }
            }
        }
        return ruleList;
    }
}
