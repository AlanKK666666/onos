package nnnmc.seanet.overlay.flowrulesender;

import nnnmc.seanet.overlay.OverlayCfgParser;
import nnnmc.seanet.overlay.OverlayUtil;
import nnnmc.seanet.overlay.entity.OverlayLink;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import nnnmc.seanet.overlay.service.OverlayMongoService;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/1/31
 * @since SeaCentralCtl 1.4.0
 **/
public class CfgUpdateTask extends FlowRuleTask{
    private static final Logger log = LoggerFactory.getLogger(CfgUpdateTask.class);
    private Map<Integer, Set<DeviceId>> node2Del = new HashMap<>();
    private Map<Integer, Set<DeviceId>> node2Add = new HashMap<>();
    private Set<OverlayLink> link2Add = new HashSet<>();
    private Set<OverlayLink> link2Del = new HashSet<>();
    private Set<OverlayRoute> route2Add = new HashSet<>();
    private Set<OverlayRoute> route2Del = new HashSet<>();
    private OverlayCfgParser parser;

    private Map<Integer, Set<DeviceId>> nodeDeled = new HashMap<>();
    private Map<Integer, Set<DeviceId>> nodeAdded = new HashMap<>();
    private Set<OverlayLink> linkAdded = new HashSet<>();
    private Set<OverlayLink> linkDeled = new HashSet<>();
    private Set<OverlayRoute> routeAdded = new HashSet<>();
    private Set<OverlayRoute> routeDeled = new HashSet<>();

    /**
     * 构造函数
     *
     */
    public CfgUpdateTask(OverlayCfgParser parser) {
        super(TaskType.CFG_UPDATE_TASK, null);
        this.parser = parser;
    }

    /**
     * 先写config再生成表项
     */
    @Override
    protected List<FlowRuleList> generatRules() {
        log.info("start generating rules");
        List<FlowRuleList> allRule = new ArrayList<>();
        try {
            /**
             * 生成表项
             */
            allRule.add(generatUpdateRules(route2Del, false));
            allRule.add(generatUpdateRules(route2Add, true));
        } catch (Exception e) {
            e.printStackTrace();
            return allRule;
        }
        log.info("rule generate end");
        /* 更新表项打印 */
        for(FlowRuleList ruleList : allRule){
            List<FlowRule> list = ruleList.getRules();
            for(FlowRule rule : list){
                log.info("rule table {} index {} device {} add {}", rule.tableId(),rule.id(),rule.deviceId(), ruleList.isAdd());
            }
        }
        /* 更新表项打印 */
        return allRule;

    }
    /**
     *@return 0 无冲突，-1数据库写错误，1 link删除冲突， 2节点删除冲突，3link添加冲突， 4路由添加冲突
     */
    @Override
    protected int changeConfig() {
        try {
            log.info("get parsed config");
            getNodeUpdateWithCfg(parser.getTopoNodes());
            getLinkUpdateWithCfg(parser.getOverlayLinks());
            getRouteUpdateWithCfg(parser.getOverlayRoutes());
            /**
             * 写config
             */
            log.info("start changing config");
            OverlayMongoService overlayMongoService = OverlayUtil.getInstance().getOverlayMongoService();
            int checkres = 0;
            for(OverlayRoute route : route2Del){
                if(!overlayMongoService.delOverlayRib(route.getTopoId(), route.getDeviceId(), route.getDstOverlayNa(), route.getNextHopNa())){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB delOverlrayRib failed. Need to reload cfg. Route: "+route.toString());
                    return -1;
                }
                routeDeled.add(route);
            }
            for(OverlayLink link : link2Del){
                checkres = overlayMongoService.cantDelLink(link.getDeviceId1().toString(),link.getDeviceNa1().toString(),link.getDeviceId2().toString(),link.getDeviceNA2().toString(),link.getTopoId());
                if(0 != checkres){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("Cfg err.There exist overlay routes based on this link. Need to modify cfg and reload. Link: "+link.toString());
                    restoreConfig();
                    return 1;
                }
                if(!overlayMongoService.delOverlayLink(link.getTopoId(), link.getDeviceId1(), link.getDeviceNa1(), link.getDeviceId2(), link.getDeviceNA2())){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB delOverlrayLink failed. Need to reload cfg. Link: "+link.toString());
                    return -1;
                };
                linkDeled.add(link);
            }
            for (int topoId : node2Del.keySet()){
                Set<DeviceId> devices = node2Del.get(topoId);
                for(DeviceId deviceId : devices){
                    checkres = overlayMongoService.cantDelNode(deviceId, topoId);
                    if(0!=checkres){
                        OverlayUtil.getInstance().sendDBUpdateFailedAlarm("Cfg err.There exist overlay routes/link based on this node. Need to modify cfg and reload. Node: "+deviceId.toString()+" topo: "+topoId);
                        restoreConfig();
                        return 2;
                    }
                    if(!overlayMongoService.delOverlayNodeFromTopo(deviceId, topoId)){
                        OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB delOverlrayNode failed. Need to reload cfg. Node: "+deviceId.toString() + " topo: "+ String.valueOf(topoId));
                        return -1;
                    }
                    Set<DeviceId> deledDevices = nodeDeled.getOrDefault(topoId, new HashSet<>());
                    deledDevices.add(deviceId);
                    nodeDeled.putIfAbsent(topoId, deledDevices);
                }
            }
            for (int topoId : node2Add.keySet()){
                Set<DeviceId> devices = node2Add.get(topoId);
                for(DeviceId deviceId : devices){
                    if(!overlayMongoService.addOverlayNode2Topo(deviceId, topoId)){
                        OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB addOverlrayNode failed. Need to reload cfg.Node: "+deviceId.toString() + " topo: "+ String.valueOf(topoId));
                        return -1;
                    }
                    Set<DeviceId> addedDevices = nodeAdded.getOrDefault(topoId, new HashSet<>());
                    addedDevices.add(deviceId);
                    nodeAdded.putIfAbsent(topoId, addedDevices);
                }
            }
            for(OverlayLink link : link2Add){
                checkres = overlayMongoService.cantAddLink(link.getDeviceId1(), link.getDeviceNa1(), link.getDeviceId2(), link.getDeviceNA2(), link.getTopoId(), link.getCost());
                if(0 != checkres){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("Cfg err. Possible causes:1、link clashed. 2、node on the link dont have those ips. 3、node not in this topo. Link: "+link.toString());
                    restoreConfig();
                    return 3;
                }
                if(!overlayMongoService.addOverlayLink(link.getTopoId(), link.getDeviceId1(), link.getDeviceNa1(), link.getDeviceId2(), link.getDeviceNA2(), link.getCost())){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB addOverlrayLink failed. Need to reload cfg.Link: "+ link);
                    return -1;
                }
                linkAdded.add(link);
            }
            for(OverlayRoute route : route2Add){
                checkres = overlayMongoService.cantAddRoute(route.getTopoId(), route.getDeviceId(), route.getDstOverlayNa(), route.getNextHopNa());
                if(0!=checkres){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("Cfg err. Possible causes:1、has the same dstIp with another route. 2、no link to nexthop. 3、node not in this topo. Route: "+route.toString());
                    restoreConfig();
                    return 4;
                }
                if(!overlayMongoService.addOverlayRib(route.getTopoId(), route.getDeviceId(), route.getDstOverlayNa(), route.getNextHopNa())){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB addOverlrayRoute failed. Need to reload cfg.Route: "+ route);
                    return -1;
                }
                routeAdded.add(route);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
        log.info("config change end");
        return 0;
    }

    protected void restoreConfig(){
        OverlayMongoService overlayMongoService = OverlayUtil.getInstance().getOverlayMongoService();
        for(OverlayRoute route : routeAdded){
            if(!overlayMongoService.delOverlayRib(route.getTopoId(), route.getDeviceId(), route.getDstOverlayNa(), route.getNextHopNa())){
                OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB restore delOverlrayRib failed. Need to reload cfg. Route: "+route.toString());
            }
        }
        for(OverlayLink link : linkAdded){
            if(!overlayMongoService.delOverlayLink(link.getTopoId(), link.getDeviceId1(), link.getDeviceNa1(), link.getDeviceId2(), link.getDeviceNA2())){
                OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB restore delOverlrayLink failed. Need to reload cfg. Link: "+link.toString());
            };
        }
        for(int topoId : nodeAdded.keySet()){
            Set<DeviceId> devices = nodeAdded.get(topoId);
            for(DeviceId deviceId : devices){
                if(!overlayMongoService.delOverlayNodeFromTopo(deviceId, topoId)){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB restore delOverlrayNode failed. Need to reload cfg. Node: "+deviceId.toString() + " topo: "+ String.valueOf(topoId));
                }
            }
        }
        for(int topoId : nodeDeled.keySet()){
            Set<DeviceId> devices = nodeDeled.get(topoId);
            for(DeviceId deviceId : devices){
                if(!overlayMongoService.addOverlayNode2Topo(deviceId, topoId)){
                    OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB restore addOverlrayNode failed. Need to reload cfg.Node: "+deviceId.toString() + " topo: "+ String.valueOf(topoId));
                }
            }
        }
        for(OverlayLink link : linkDeled){
            if(!overlayMongoService.addOverlayLink(link.getTopoId(), link.getDeviceId1(), link.getDeviceNa1(), link.getDeviceId2(), link.getDeviceNA2(), link.getCost())){
                OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB restore addOverlrayLink failed. Need to reload cfg.Link: "+ link);
            }
        }
        for(OverlayRoute route : routeDeled){
            if(!overlayMongoService.addOverlayRib(route.getTopoId(), route.getDeviceId(), route.getDstOverlayNa(), route.getNextHopNa())){
                OverlayUtil.getInstance().sendDBUpdateFailedAlarm("DB restore addOverlrayRoute failed. Need to reload cfg.Route: "+ route);
            }
        }
    }

    protected FlowRuleList generatUpdateRules(Set<OverlayRoute> routes, boolean add) {
        FlowRuleList ruleList = new FlowRuleList(add);
//        if(routes == null){
//            return ruleList;
//        }
//        for(OverlayRoute route : routes){
//            log.info("add: {}    {}",add,route.toString());
//            if(OverlayUtil.getInstance().isDeviceReady(route.getDeviceId())){
//                ruleList.addAll(OverlayUtil.getInstance().getRulesFromRoute(route.getDeviceId(),route,add));
//            }
//        }
        return ruleList;
    }

    protected void getNodeUpdateWithCfg(Map<Integer,Set<DeviceId>> overlayNodes){
        if(overlayNodes == null){
            return;
        }
        Set<Integer> newTopoSet = OverlayUtil.getInstance().getOverlayMongoService().getTopoSet();
        newTopoSet.addAll(overlayNodes.keySet());
        for(int topoId:newTopoSet){
            Set<DeviceId> cfgDevices = overlayNodes.getOrDefault(topoId, new HashSet<>());
            Set<DeviceId> nodeSet2Add = new HashSet<>(cfgDevices); 
            Set<DeviceId> nodeSet2Del =  OverlayUtil.getInstance().getOverlayMongoService().getDeviceIdSetByTopoId(topoId);
            nodeSet2Add.removeAll(nodeSet2Del);
            nodeSet2Del.removeAll(cfgDevices);
            node2Del.put(topoId,nodeSet2Del);
            node2Add.put(topoId, nodeSet2Add);
        }
        log.info("node2Del {}", node2Del.toString());
        log.info("node2Add {}", node2Add.toString());

    }

    protected void getLinkUpdateWithCfg(Set<OverlayLink> overlayLinks){
        if(overlayLinks == null){
            return;
        }
        Set<OverlayLink> linkSet2Del = OverlayUtil.getInstance().getOverlayMongoService().getOverlayLink();
        Set<OverlayLink> linkSet2Add = new HashSet<>(overlayLinks);
        linkSet2Add.removeAll(linkSet2Del);
        linkSet2Del.removeAll(overlayLinks);
        link2Del = linkSet2Del;
        link2Add = linkSet2Add;
        log.info("link2Del {}", link2Del.size());
        log.info("link2Add {}", link2Add.size());
        return;
    }

    protected void getRouteUpdateWithCfg(Set<OverlayRoute> overlayRoutes){
        if(overlayRoutes == null){
            return;
        }
        Set<OverlayRoute> routeSet2Del = OverlayUtil.getInstance().getOverlayMongoService().getOverlayRouteSet();
        Set<OverlayRoute> routeSet2Add = new HashSet<>(overlayRoutes);
        routeSet2Add.removeAll(routeSet2Del);
        routeSet2Del.removeAll(overlayRoutes);
        route2Del = routeSet2Del;
        route2Add = routeSet2Add;
        log.info("route2Del {}", route2Del.size());
        log.info("route2Add {}", route2Add.size());
        return;
    }
}
