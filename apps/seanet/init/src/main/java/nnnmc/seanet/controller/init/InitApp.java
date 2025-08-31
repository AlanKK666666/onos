package nnnmc.seanet.controller.init;

import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.task.TaskExecuteService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * 初始化设备流表，并设定设备tableReady状态
 *
 * @author xiewei
 * @date   2023/11/22
 * @since  SeaCentralCtl 1.4.0
 **/
@Component(immediate = true, 
enabled = true)
public class InitApp{
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService alarmService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected TaskExecuteService taskExecuteService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    private static ApplicationId appId;
    private InitFlowRuleListner flowRuleListener ;
    private InitDeviceFlowTableListener deviceFlowTableListener ;

    private FlowRuleSender flowRuleSender ;


    @Activate
    public void activate(ComponentContext context) {
        log.info("init start!!!!!!=============.");
        appId = coreService.registerApplication("org.onosproject.init");
        flowRuleSender = new FlowRuleSender(flowRuleService, deviceService, alarmService, taskExecuteService);
        flowRuleListener = new InitFlowRuleListner(flowRuleSender,appId);
        deviceFlowTableListener = new InitDeviceFlowTableListener(mastershipService, flowRuleSender, appId,
                clusterService, flowRuleService);
        log.info("init addFlowTableListener!!!!!!=============.");
        deviceFlowTableService.addListener(deviceFlowTableListener);
        log.info("init addFlowRuleListener!!!!!=============.");
        flowRuleService.addListener(flowRuleListener);

        for (Device device : deviceService.getAvailableDevices()) {
                DeviceId deviceId = device.id();
                if(!DeviceUtil.isPof(deviceId)){
                    log.debug("skip not pof device,deviceId={}", deviceId);
                    continue;
                }
                if (!mastershipService.isLocalMaster(deviceId)) {
                    log.debug("skip not master device,deviceId={}", deviceId);
                    continue;
                }
                log.info("init for deviceId={} start.",deviceId);
                //TODO 查询设备就绪状态，已就绪跳过
                if(!device.isTableReady()) {
                    flowRuleSender.sendFlowRules(deviceId, appId);
                    log.info("init deviceId={}.", deviceId);
                }
        }

        log.debug("activate");
    }


    @Deactivate
    public void deactivate(ComponentContext context) {

        flowRuleService.removeListener(flowRuleListener);
        deviceFlowTableService.removeListener(deviceFlowTableListener);
        //TODO 删除超时检测定时器
        flowRuleSender.destory();
        flowRuleSender=null;
        log.debug("deactivate");
    }

    public static ApplicationId getAppId(){
        return appId;
    }
}