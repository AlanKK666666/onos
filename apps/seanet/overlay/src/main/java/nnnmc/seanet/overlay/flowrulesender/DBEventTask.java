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
 * 收到数据库路由配置变化，下发变化表项，不操作数据库
 *
 * @author xiewei
 * @date 2024/5/25
 * @since SeaCentralCtl 1.4.0
 **/
public class DBEventTask extends FlowRuleTask{
    private OverlayRoute route = null;//下发/删除的route
    private static final Logger log = LoggerFactory.getLogger(DBEventTask.class);
    private boolean add ;//是否为添加任务

    /**
     * 构造函数，构造设备的表项下发/删除任务
     *
     * @param deviceId 设备id
     * @param add 任务执行的动作，删除或添加
     */
    public DBEventTask(DeviceId deviceId, OverlayRoute route, boolean add) {
        super(TaskType.SINGLE_ROUTES_TASK, deviceId);
        this.route = route;
        this.add = add;
    }
    @Override
    protected List<FlowRuleList> generatRules() {
        List<FlowRuleList> allRule = new ArrayList<>();
        if(!OverlayUtil.getInstance().isDeviceReady(deviceId)){
            return allRule;
        }
        FlowRuleList ruleList = new FlowRuleList(add,OverlayUtil.getInstance().getRulesFromRoute(deviceId, route,add));
        allRule.add(ruleList);
        return allRule;
    }

    @Override
    protected int changeConfig() {
        return 0;
    }
}