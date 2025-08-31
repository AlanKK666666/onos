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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * 表项下发任务，实现单台设备所有表项的下发，收到flowRule事件时判断是否结束
 * 目前该任务无增删配置需求
 * @author xiewei
 * @date 2023/11/23
 * @since SeaCentralCtl 1.4.0
 **/
public class DeviceRoutesTask extends FlowRuleTask{
    private static final Logger log = LoggerFactory.getLogger(DeviceRoutesTask.class);
    private boolean add;//任务执行的动作

    /**
     * 构造函数，构造设备的全量表项下发/删除任务
     *
     * @param deviceId 设备id
     * @param add 任务执行的动作，删除或添加
     */
    public DeviceRoutesTask(DeviceId deviceId, boolean add) {
        super(TaskType.DEVICE_ROUTES_TASK, deviceId);
        this.add = add;
    }

    @Override
    protected List<FlowRuleList> generatRules() {
        List<FlowRuleList> allRule = new ArrayList<>();
        if(!OverlayUtil.getInstance().isDeviceReady(deviceId)){
            return allRule;
        }
        FlowRuleList ruleList = new FlowRuleList(add);
        OverlayMongoService overlayMongoService = OverlayUtil.getInstance().getOverlayMongoService();
        Set<Integer> topos = overlayMongoService.getTopoIdsByDeviceId(deviceId);
        for(int topoId : topos){
            List<OverlayRoute> routes = overlayMongoService.getOverlayRoute(topoId, deviceId);
            for(OverlayRoute route : routes){
                ruleList.addAll(OverlayUtil.getInstance().getRulesFromRoute(deviceId, route, add));
            }
        }
        allRule.add(ruleList);
        return allRule;
    }

    /**
     * 无需修改，返回0
     * @return 成功
     */
    @Override
    protected int changeConfig() {
        OverlayUtil.getInstance().getOverlayMongoService().initIndexUsedTimes(deviceId);
        return 0;
    }

}
