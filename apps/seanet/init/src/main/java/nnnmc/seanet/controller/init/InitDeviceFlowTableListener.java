package nnnmc.seanet.controller.init;

import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.cluster.ClusterService;
import org.onosproject.core.ApplicationId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.stream.StreamSupport;

/**
 * 监听设备上线事件，为上线设备初始化流表
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
public class InitDeviceFlowTableListener implements DeviceFlowTableListener {
    private static final Logger log = LoggerFactory.getLogger(InitDeviceFlowTableListener.class);
    private static FlowRuleSender flowRuleSender;
    private MastershipService mastershipService;
    private ApplicationId appId;
    private ClusterService clusterService;

    private FlowRuleService flowRuleService;

    InitDeviceFlowTableListener(MastershipService mastershipService,
                                FlowRuleSender flowRuleSender,
                                ApplicationId appId,
                                ClusterService clusterService,
                                FlowRuleService flowRuleService) {
        this.mastershipService = mastershipService;
        InitDeviceFlowTableListener.flowRuleSender = flowRuleSender;
        this.appId = appId;
        this.clusterService = clusterService;
        this.flowRuleService = flowRuleService;
    }

    @Override
    public void event(DeviceFlowTableEvent event) {
        flowRuleSender.taskExecuteService.schedule(()->processDeviceEvent(event));
    }
    
    private void processDeviceEvent(DeviceFlowTableEvent event) {
        DeviceId deviceId = event.subject();

        log.info("DeviceFlowTableEvent : event={},  event.type()={}.",event.subject(),event.type());

        if(event.type() == DeviceFlowTableEvent.Type.ACTIVED){
            if(!DeviceUtil.isPof(deviceId)){
                log.debug("skip not pof device,deviceId={}", deviceId);
                return;
            }
            if (!mastershipService.isLocalMaster(deviceId)) {
                log.info("skip not master device,deviceId={}", deviceId);
                return;
            }
            if (clusterService.isSingleNode()) {
                initWithSingleNode(deviceId);
            } else {
                initWithMultiNode(deviceId);
            }
        }
    }

    /**
     * 开始执行Init流表初始化动作，下发初始表和表项逻辑
     *
     * @param deviceId  设备ID
     */
    private void startInitDeviceFlowRules(DeviceId deviceId) {
        flowRuleSender.initTableBuildProcess(deviceId);
        flowRuleSender.sendFlowRules(deviceId,appId);
        log.info("init start deviceId={}",deviceId);
    }

    /**
     * 单节点控制器执行初始化动作
     * 1、查询该设备在DB中的flowrule
     * 2、不管设备上是否清空了流表，执行删除逻辑，删除这些flowrule(删除DB和交换机上的表项)
     *
     * @param deviceId  上线的设备或者发生master切换的设备ID
     */
    private void initWithSingleNode(DeviceId deviceId) {
        log.info("init with single node for deviceId={}", deviceId);
        Iterable<FlowEntry> flowEntries = flowRuleService.getFlowEntries(deviceId);
        FlowRule[] flows = StreamSupport.stream(flowEntries.spliterator(), false).toArray(FlowRule[]::new);
        log.info("remove flowrule when device online or change to master, size={}", flows.length);
        flowRuleService.removeFlowRules(flows);
        startInitDeviceFlowRules(deviceId);
    }


    /**
     * 多节点控制器执行初始化动作
     * 1、下发一个非固化表到交换机(96表，倒数第二个表)
     * 2、判断下发的状态：
     *    code=1：表示该表已存在，证明交换机没重启，非初始状态
     *    code=2；表示默认指令块不存在，证明交换机重启了，初始状态
     * 3、如果上述判断出交换机是初始状态，表示交换机重启过，此时交换机上无任何表项信息，清除DB，下发新的flowrule即可
     * 4、如果尚书判断出交换机是非初始状态，不用删除DB中的内容，重新执行一次初始化动作的逻辑
     *
     * @param deviceId  上线的设备或者发生master切换的设备ID
     */
    private void initWithMultiNode(DeviceId deviceId) {
        log.info("init with multi node for deviceId={}", deviceId);
        flowRuleSender.initTableBuildProcess(deviceId);
        flowRuleSender.sendFlowRules(deviceId,appId, true);
        log.info("init start deviceId={} with precheck",deviceId);
    }

}
