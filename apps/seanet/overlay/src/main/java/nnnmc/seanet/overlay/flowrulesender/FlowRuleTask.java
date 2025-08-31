package nnnmc.seanet.overlay.flowrulesender;

import nnnmc.seanet.overlay.OverlayUtil;
import nnnmc.seanet.overlay.service.OverlayMongoService;

import java.util.List;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;

/**
 * FlowRule下发任务类
 *
 * @author xiewei
 * @date 2023/11/23
 * @since SeaCentralCtl 1.4.0
 **/
public abstract class FlowRuleTask {
    public enum TaskType {
        INSBLOCK_TASK,//指令块下发任务
        DEVICE_ROUTES_TASK,//下发设备所有流表
        TOPO_ROUTES_TASK,//删除设备所有流表
        SINGLE_ROUTES_TASK,//下发或删除某条路由
        LOCAL_IP_ENTRY_TASK,
        ROUTE_UPDATE_TASK,
        CFG_UPDATE_TASK
    }

    protected static final int OFIB1_TABLE_ID = 45;
    protected static final int OFIB2_TABLE_ID = 46;
    protected static final int OFIB3_TABLE_ID = 47;
    protected static final int SRCV6_TABLE_ID = 48;
    protected static final int IPV6_HOST_TABLE_ID = 53;

    protected DeviceId deviceId;//任务目标设备
    protected TaskType taskType;//任务类型

    /**
     * 构造函数
     * @param type 任务类型
     * @param deviceId 目标设备
     */
    public FlowRuleTask(TaskType type, DeviceId deviceId){
        this.taskType = type;
        this.deviceId = deviceId;
    }

    /**
     * 生成待下发表项列表
     * @return FlowRuleList 待下发表项列表
     */
    protected abstract List<FlowRuleList> generatRules();

    /**
     * 修改数据库配置
     * @return int 0表示修改成功，-1表示数据库写失败，其余各种情况由各任务自行约定
     */
    protected abstract int changeConfig();
}
