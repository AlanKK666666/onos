package nnnmc.seanet.overlay;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Maps;
import nnnmc.seanet.overlay.entity.OverlayIp;
import nnnmc.seanet.overlay.entity.OverlayLink;
import nnnmc.seanet.overlay.entity.OverlayRoute;
import nnnmc.seanet.overlay.flowrulesender.OverlayRuleSender;

import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;
import java.util.*;

import static nnnmc.seanet.overlay.Constants.*;

/**
 * 网关配置文件中的overlay配置解析器
 * 需要在OverlayUtil初始化之后调用
 *
 * @author xiewei
 * @date 2024/1/29
 * @since SeaCentralCtl 2.3+
 **/
public class OverlayCfgParser {
    private static final Logger log = LoggerFactory.getLogger(OverlayCfgParser.class);

    private Set<OverlayRoute> overlayRouteSet = new HashSet<>();
    private Set<OverlayLink> overlayLinkSet = new HashSet<>();
    private Map<Integer, Set<DeviceId>> topoNodeSets = Maps.newConcurrentMap();

    private OverlayUtil util ;

    public OverlayCfgParser(){};
    public void parseCfg(ObjectNode config){
        util = OverlayUtil.getInstance();
        log.info(config.toPrettyString());
        JsonNode overlayCfg = config.get(OVERLAY_KEY);
        JsonNode overlayNodeCfg = overlayCfg.get(NODE_CFG_KEY);
        JsonNode overlayLinkCfg = overlayCfg.get(LINK_CFG_KEY);
        JsonNode overlayRouteCfg = overlayCfg.get(ROUTE_CFG_KEY);

        parseNodeCfg(overlayNodeCfg);
        parseLinkCfg(overlayLinkCfg);
        parseRouteCfg(overlayRouteCfg);
    }

    public boolean parseCfg(){
        util = OverlayUtil.getInstance();
        File file = new File(CFG_FILE);
        ObjectNode root;
        try {
            root = (ObjectNode) new ObjectMapper().readTree(file);
        } catch (JsonProcessingException e) {
            // TODO Auto-generated catch block
            System.err.println(e.getMessage());
            return false;
        } catch (IOException e) {
            // TODO Auto-generated catch block
            System.err.println(e.getMessage());
            return false;
        }
        JsonNode bussiness = root.get(BUSINESS_KEY);
        JsonNode overlayCfg = bussiness.get(OVERLAY_KEY);
        JsonNode overlayNodeCfg = overlayCfg.get(NODE_CFG_KEY);
        JsonNode overlayLinkCfg = overlayCfg.get(LINK_CFG_KEY);
        JsonNode overlayRouteCfg = overlayCfg.get(ROUTE_CFG_KEY);

        parseNodeCfg(overlayNodeCfg);
        parseLinkCfg(overlayLinkCfg);
        parseRouteCfg(overlayRouteCfg);
        return true;
    }

    public void cleanParser(){
        overlayRouteSet = null;
        overlayLinkSet = null;
        topoNodeSets = null;
    }


    public Map<Integer, Set<DeviceId>> getTopoNodes(){
        return topoNodeSets;
    }
    public Set<OverlayLink> getOverlayLinks(){
        return overlayLinkSet;
    }

    public Set<OverlayRoute> getOverlayRoutes() {
        return overlayRouteSet;
    }

    private boolean parseNodeCfg(JsonNode overlayNodeCfg){
        if(overlayNodeCfg == null || overlayNodeCfg.isNull()){
            topoNodeSets = null;
            log.info("no node config");
            return true;
        }
        if(overlayNodeCfg.isArray()){
            for(JsonNode nodeCfg : overlayNodeCfg){
                if(!checkDeviceIdCfg(nodeCfg.get("deviceId"))){
                    continue;
                }
                if(!checkTopoIdCfg(nodeCfg.get("topoId"))){
                    continue;
                }
                DeviceId deviceId =  DeviceId.deviceId(nodeCfg.get("deviceId").textValue());
                int topoId = nodeCfg.get("topoId").asInt();
                addTopoNodeSets(deviceId, topoId);
            }
        }else{
            OverlayUtil.getInstance().sendConfigErrAlarm(NODE_CFG_KEY);
            return false;
        }
        return true;
    }
    private void parseLinkCfg(JsonNode overlayLinkCfg){
        if(overlayLinkCfg == null || overlayLinkCfg.isNull()){
            overlayLinkSet = null;
            log.info("no link config");
            return;
        }
        if(overlayLinkCfg.isArray()){
            for(JsonNode linkCfg : overlayLinkCfg){
                if(!checkTopoIdCfg(linkCfg.get("topoId"))){
                    continue;
                }
                if(!checkDeviceIdCfg(linkCfg.get("deviceId1")) || !checkDeviceIdCfg(linkCfg.get("deviceId2"))){
                    continue;
                }
                if(!checkOverlayIpCfg(linkCfg.get("ip1")) || !checkOverlayIpCfg(linkCfg.get("ip2"))){
                    continue;
                }
                int cost = DEFAULT_LINK_COST;
                if(linkCfg.get("cost") != null){
                    if(linkCfg.get("cost").isInt()){
                        cost = linkCfg.get("cost").asInt();
                    }else{
                        util.sendConfigErrAlarm(LINK_CFG_KEY+ "-->cost: "+ linkCfg.get("cost"));
                        continue;
                    }
                }
                DeviceId deviceId1 = DeviceId.deviceId(linkCfg.get("deviceId1").textValue());
                DeviceId deviceId2 = DeviceId.deviceId(linkCfg.get("deviceId2").textValue());
                OverlayIp ip1 = new OverlayIp(linkCfg.get("ip1").textValue());
                OverlayIp ip2 = new OverlayIp(linkCfg.get("ip2").textValue());
                int topoId = linkCfg.get("topoId").asInt();

                overlayLinkSet.add(new OverlayLink(deviceId1,deviceId2,ip1,ip2,topoId,cost));
            }
        }else{
            OverlayUtil.getInstance().sendConfigErrAlarm(LINK_CFG_KEY);
        }
    }

    private void parseRouteCfg(JsonNode overlayRouteCfg){
        if(overlayRouteCfg == null || overlayRouteCfg.isNull()){
            overlayRouteSet = null;
            log.info("no route config");

            return;
        }
        if(overlayRouteCfg.isArray()){
            for(JsonNode routeCfg : overlayRouteCfg){
                if(!checkTopoIdCfg(routeCfg.get("topoId"))){
                    continue;
                }
                if(!checkDeviceIdCfg(routeCfg.get("deviceId"))){
                    continue;
                }
                if(!checkOverlayIpCfg(routeCfg.get("dst")) || !checkOverlayIpCfg(routeCfg.get("nextHop"))){
                    continue;
                }
                DeviceId deviceId = DeviceId.deviceId(routeCfg.get("deviceId").textValue());
                OverlayIp dst = new OverlayIp(routeCfg.get("dst").textValue());
                OverlayIp nextHop = new OverlayIp(routeCfg.get("nextHop").textValue());
                int topoId = routeCfg.get("topoId").asInt();
                overlayRouteSet.add(new OverlayRoute(topoId,deviceId,dst,nextHop));
            }
        }else{
            OverlayUtil.getInstance().sendConfigErrAlarm(ROUTE_CFG_KEY);
        }
    }
    private void addTopoNodeSets(DeviceId deviceId, int topoId){
        if(topoNodeSets.containsKey(topoId)){
            Set<DeviceId> deviceIdList = topoNodeSets.get(topoId);
            deviceIdList.add(deviceId);
        }else{
            Set<DeviceId> deviceIdList = new HashSet<>();
            deviceIdList.add(deviceId);
            topoNodeSets.put(topoId,deviceIdList);
        }
    }

    private boolean checkDeviceIdCfg(JsonNode deviceId){
        if(deviceId == null || !util.isDeviceId(deviceId.textValue())){
            util.sendConfigErrAlarm("deviceId: "+ deviceId);
            return false;
        }
        return true;
    }

    private boolean checkTopoIdCfg(JsonNode topoId){
        if(topoId == null || !topoId.isInt() || !util.isTopoIdValid(topoId.asInt())){
            util.sendConfigErrAlarm("topoId: "+ topoId);
            return false;
        }
        return true;
    }
    private boolean checkOverlayIpCfg(JsonNode overlayIp){
        if(overlayIp == null || !OverlayIp.isOverlayIp(overlayIp.textValue())){
            util.sendConfigErrAlarm("overlayIp: "+ overlayIp);
            return false;
        }
        return true;
    }
}
