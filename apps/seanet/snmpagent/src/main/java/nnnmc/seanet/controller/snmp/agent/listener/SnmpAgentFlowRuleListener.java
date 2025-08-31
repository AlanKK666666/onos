package nnnmc.seanet.controller.snmp.agent.listener;

import nnnmc.seanet.controller.snmp.agent.service.DataCollectCacheService;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.pof.FlowRuleType;

import java.util.Objects;

/**
 * flowrule 监听器
 *
 * @date 2023年3月20日
 * @author luliangwei
 *
 */
public class SnmpAgentFlowRuleListener implements FlowRuleListener {

    private final MastershipService mastershipService;

    private final FlowRuleService flowRuleService;

    private final DataCollectCacheService cacheService;

    private final NodeId local;


    /**
     * 构造方法
     *
     * @param mastershipService .
     * @param flowRuleService   .
     * @param cacheService      .
     * @param local             .
     */
    public SnmpAgentFlowRuleListener(MastershipService mastershipService,
                                     FlowRuleService flowRuleService,
                                     DataCollectCacheService cacheService,
                                     NodeId local) {
        this.mastershipService = mastershipService;
        this.flowRuleService = flowRuleService;
        this.cacheService = cacheService;
        this.local = local;
    }


    @Override
    public void event(FlowRuleEvent event) {
        FlowRule rule = event.subject();
        DeviceId deviceId = rule.deviceId();
        switch (event.type()) {
            case RULE_ADD_REQUESTED:
                dealRuleAddRequestedEvent(deviceId, rule);
                break;
            case RULE_REMOVE_REQUESTED:
                dealRuleRemovedRequestedEvent(deviceId, rule);
                break;
            default:
                break;
        }
    }

    /**
     * 处理RULE_ADD_REQUESTED事件
     *
     * @param deviceId
     * @param rule
     */
    private void dealRuleAddRequestedEvent(DeviceId deviceId, FlowRule rule) {
        if (deviceId.toString().startsWith("pof")) {
            NodeId master = mastershipService.getMasterFor(deviceId);
            if(Objects.equals(local, master)) {
                switch (rule.type()) {
                    case FlowRuleType.FLOW_MOD:
                    {
                        cacheService.addFlowModCount(System.currentTimeMillis());
                        // cacheService.changeFlowRuleCount(deviceId);
                    }
                    break;
                    case FlowRuleType.TABLE_MOD:
                    {
                        // cacheService.changeFlowTableCount(deviceId);
                    }
                default:
                    break;
                }
            }
        }
    }

    /**
     * 处理RULE_REMOVE_REQUESTED事件
     *
     * @param deviceId
     * @param rule
     */
    private void dealRuleRemovedRequestedEvent(DeviceId deviceId, FlowRule rule) {
        if (deviceId.toString().startsWith("pof")) {
            NodeId master = mastershipService.getMasterFor(deviceId);
            if (Objects.equals(local, master)) {
                switch (rule.type()) {
                    case FlowRuleType.FLOW_REMOVED:
                    {
                        // cacheService.changeFlowRuleCount(deviceId);
                    }
                    break;
                }
            }
        }
    }
}
