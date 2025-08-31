package nnnmc.seanet.tempflowrule;

import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.controller.api.RibService;
import nnnmc.seanet.tempflowrule.bean.Pop2PeConfig;
import nnnmc.seanet.tempflowrule.initial.PopTableInitial;
import nnnmc.seanet.tempflowrule.listener.InternalDeviceFlowTableListener;
import nnnmc.seanet.tempflowrule.listener.InternalDeviceListener;
import nnnmc.seanet.tempflowrule.listener.InternalFlowRuleListener;
import nnnmc.seanet.tempflowrule.listener.InternalInterfaceListener;
import nnnmc.seanet.tempflowrule.service.AvailableDeviceService;
import nnnmc.seanet.tempflowrule.util.AppConfig;
import nnnmc.seanet.tempflowrule.util.AppContextUtil;
import org.apache.commons.lang3.StringUtils;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Dictionary;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static nnnmc.seanet.tempflowrule.OsgiPropertyConstants.*;
import static com.google.common.base.Strings.isNullOrEmpty;
import static org.onlab.util.Tools.get;
import static org.onlab.util.Tools.groupedThreads;

/**
 * @author puhaiyang
 * @since 2022/12/1 16:34
 * 解析注册与查询app
 */
@Component(immediate = true,
        property = {POP_2_PE + ":String=" + POP_2_PE_DEFAULT,
                FLAG + ":Boolean=" + FLAG_DAFAULT,
        })
public class TempFlowruleApp {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceFlowTableService deviceFlowTableService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;

    private ExecutorService executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/tempflowrule", "build-%d", log));
    //编译时需要 begin
    protected String pop2Pe = "pop2Pe";
    //是否开启固定表项的下发
    private boolean flag = FLAG_DAFAULT;

    /**
     * 监听设备就绪完毕
     */
    private InternalDeviceFlowTableListener internalDeviceFlowTableListener;
    /**
     * 监听设备上下线状态
     */
    private InternalDeviceListener internalDeviceListener;
    /**
     * 监听设备接口变化
     */
    private InternalInterfaceListener internalInterfaceListener;
    /**
     * internalFlowRuleListener
     */
    private InternalFlowRuleListener internalFlowRuleListener;

    /**
     * 可用设备服务
     */
    private AvailableDeviceService availableDeviceService;
    private FlowRuleCache tableSentCache = new FlowRuleCache();
    private FlowRuleCache tableInstalledCache = new FlowRuleCache();
    private FlowRuleCache instructionBlockSentCache = new FlowRuleCache();
    private FlowRuleCache instructionBlockInstalledCache = new FlowRuleCache();

    private FlowRuleCache flowEntrySentCache = new FlowRuleCache();

    private PopTableInitial popTableInitial;


    @Modified
    public void modified(ComponentContext context) {
        log.info("modified");
        clearCache();
        readComponentConfiguration(context);
        executor.execute(() -> {
            Tools.delay(5_000);
            doPopTableInit();
        });
    }


    @Activate
    public void activate(ComponentContext context) {
        // Register app and event listeners.
        log.debug("activate");

        clearCache();
        //初始化
        initApp(context);

        //popTableInitial
        popTableInitial = new PopTableInitial(flowRuleService, instructionBlockSentCache, tableSentCache);

        //注册监听器
        addRemoveListener(true);

        modified(context);

        //gateway rib entry
        if(flag){
            doTempRib();
        }
    }

    private void clearCache() {
        log.info("clearCache");
        tableSentCache.clear();
        tableInstalledCache.clear();
        instructionBlockSentCache.clear();
        instructionBlockInstalledCache.clear();
        flowEntrySentCache.clear();

    }

    private void doTempRib() {
        for (Device device : deviceService.getAvailableDevices()) {
                internalFlowRuleListener.addTempRib(device.id());
        }
    }

    private void doPopTableInit() {
        for (Device device : deviceService.getAvailableDevices()) {
            internalDeviceFlowTableListener.deviceActivedProcess(device.id(), popTableInitial);
        }
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        log.info("deactivate begin");
        //Before stopping the application, we first need to delete the entry delivered by the application on the switch
        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            NodeId master = mastershipService.getMasterFor(deviceId);
            if (AppContextUtil.isSameNode(master)) {
                removeOldFlowRules(deviceId);
            }
        }

        executor.shutdown();
        addRemoveListener(false);
        componentConfigService.unregisterProperties(getClass(), false);

        log.info("deactivate finished");
    }

    private void removeOldFlowRules(DeviceId deviceId) {
        try {
            Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);
            if ((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
                for (FlowRule flowRule : entryRemoveSet) {
                    flowRuleService.removeFlowRules(flowRule);
                    log.info("removeOldFlowRules {} removeFlowRules {}!", deviceId, flowRule);
                }
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    private void readComponentConfiguration(ComponentContext context) {
        //获取出所有配置项
        Dictionary<?, ?> properties = context.getProperties();
        //配置项进行赋值
        AppConfig.popTableId = Tools.getIntegerProperty(properties, "popTableId", POP_TABLE_ID_DEFAULT);
        AppConfig.tableSize = Tools.getIntegerProperty(properties, "tableSize", TABLE_SIZE_DEFAULT);
        AppConfig.tableSize = Tools.getIntegerProperty(properties, "tableSize", TABLE_SIZE_DEFAULT);
        AppConfig.pop2Pe = Tools.get(properties, pop2Pe);
        if (StringUtils.isBlank(AppConfig.pop2Pe)) {
            AppConfig.pop2Pe = POP_2_PE_DEFAULT;
        }
        log.info("appConfig pop2Pe:{}", AppConfig.pop2Pe);
        AppConfig.pop2PeConfigs = Pop2PeConfig.intoList(AppConfig.pop2Pe);

        boolean newFlag;
        String s = get(properties, "flag");
        newFlag = isNullOrEmpty(s) ? flag : Boolean.parseBoolean(s.trim());

        if (newFlag != flag) {
            flag = newFlag;
            //下发固定表项
            if(internalFlowRuleListener != null){
                internalFlowRuleListener.setFlag(flag);
                if(flag){
                    doTempRib();
                }
            }
        }
        log.info("Settings: flag={}", flag);
    }


    private void initApp(ComponentContext context) {
        AppContextUtil.setAppId(coreService.registerApplication("org.onosproject.tempflowrule"), clusterService.getLocalNode().id());

        componentConfigService.registerProperties(getClass());

        //配置文件初始化
        modified(context);

        availableDeviceService = new AvailableDeviceService(deviceService, interfaceService, ribService);
    }

    /**
     * 注册监听器
     *
     * @param add true:添加 false:删除
     */
    private void addRemoveListener(boolean add) {
        if (add) {
            //监听设备就绪完毕
            internalDeviceFlowTableListener = new InternalDeviceFlowTableListener(executor, mastershipService, interfaceService, packetService, flowRuleService, popTableInitial);
            //监听设备上下线状态
            internalDeviceListener = new InternalDeviceListener(executor, deviceService, interfaceService, availableDeviceService, tableSentCache, tableInstalledCache, instructionBlockSentCache, instructionBlockInstalledCache, flowEntrySentCache);
            //监听设备接口变化
            internalInterfaceListener = new InternalInterfaceListener(executor, mastershipService, packetService, flowRuleService, interfaceService);
            internalFlowRuleListener = new InternalFlowRuleListener(executor, deviceService, mastershipService, interfaceService,
                    tableSentCache, tableInstalledCache, instructionBlockSentCache, instructionBlockInstalledCache, flowEntrySentCache, popTableInitial,
                    flowRuleService,flag);
            deviceFlowTableService.addListener(internalDeviceFlowTableListener);
            deviceService.addListener(internalDeviceListener);
            interfaceService.addListener(internalInterfaceListener);
            flowRuleService.addListener(internalFlowRuleListener);
        } else {
            deviceFlowTableService.removeListener(internalDeviceFlowTableListener);
            deviceService.removeListener(internalDeviceListener);
            interfaceService.removeListener(internalInterfaceListener);
            interfaceService.removeListener(internalInterfaceListener);
            flowRuleService.removeListener(internalFlowRuleListener);
        }
    }

}
