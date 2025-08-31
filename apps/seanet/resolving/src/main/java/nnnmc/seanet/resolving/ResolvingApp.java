package nnnmc.seanet.resolving;

import nnnmc.seanet.controller.api.ResolvingService;
import nnnmc.seanet.controller.api.RibService;
import nnnmc.seanet.resolving.dao.DeviceIpaddressDAO;
import nnnmc.seanet.resolving.listener.InternalDeviceFlowTableListener;
import nnnmc.seanet.resolving.listener.InternalDeviceListener;
import nnnmc.seanet.resolving.listener.InternalInterfaceListener;
import nnnmc.seanet.resolving.processor.ResolvingProcessor;
import nnnmc.seanet.resolving.service.AvailableDeviceService;
import nnnmc.seanet.resolving.service.PacketSendService;
import nnnmc.seanet.resolving.task.ResolvingQueryTask;
import nnnmc.seanet.resolving.util.AppConfig;
import nnnmc.seanet.resolving.util.AppContextUtil;
import org.onlab.packet.IpAddress;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketProcessor;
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
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static nnnmc.seanet.resolving.OsgiPropertyConstants.CID_NAME_DEFAULT_VALUE;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.EID_NAME_DEFAULT_VALUE;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.RESOLVING_CLIENT_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.RESOLVING_QUERY_INTERVAL_DEFAULT;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.RESOLVING_SERVER_IP_DEFAULT_VALUE;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.RESOLVING_SERVER_PORT_DEFAULT_VALUE;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.cidName;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.eidName;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.resolvingClientPort;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.resolvingQueryInterval;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.resolvingServerIp;
import static nnnmc.seanet.resolving.OsgiPropertyConstants.resolvingServerPort;
import static org.onlab.util.Tools.groupedThreads;

/**
 * @author puhaiyang
 * @since 2022/12/1 16:34
 * 解析注册与查询app
 */
@Component(immediate = true,
        service = ResolvingService.class,
        property = {resolvingServerIp + ":String=" + RESOLVING_SERVER_IP_DEFAULT_VALUE,
                resolvingServerPort + ":Integer=" + RESOLVING_SERVER_PORT_DEFAULT_VALUE,
                resolvingClientPort + ":Integer=" + RESOLVING_CLIENT_PORT_DEFAULT_VALUE,
                eidName + ":String=" + EID_NAME_DEFAULT_VALUE,
                cidName + ":Integer=" + CID_NAME_DEFAULT_VALUE,
                resolvingQueryInterval + ":Integer=" + RESOLVING_QUERY_INTERVAL_DEFAULT,
        })
public class ResolvingApp implements ResolvingService {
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

    private ExecutorService executor;
    private ScheduledExecutorService timerExecutor;

    //编译时需要 begin
    protected String eidName = "eidName";
    protected String cidName = "cidName";
    protected String resolvingServerPort = "resolvingServerPort";
    protected String resolvingClientPort = "resolvingClientPort";
    protected String resolvingServerIp = "resolvingServerIp";
    protected String resolvingQueryInterval = "resolvingQueryInterval";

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
     * 包处理器
     */
    private ResolvingProcessor resolvingProcessor;

    /**
     * 数据包发送服务
     */
    private PacketSendService packetSendService;

    /**
     * 可用设备服务
     */
    private AvailableDeviceService availableDeviceService;


    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }


    @Activate
    public void activate(ComponentContext context) {
        // Register app and event listeners.
        log.debug("activate");
        //初始化
        initApp(context);
        //注册监听器
        addRemoveListener(true);
        //主动注册
        doDeviceResolvingRegister();
    }

    /**
     * 遍历设备，进行主动注册
     */
    private void doDeviceResolvingRegister() {
        for (Device device : deviceService.getAvailableDevices()) {
            internalDeviceFlowTableListener.deviceActivedProcess(device.id());
        }
    }


    @Deactivate
    public void deactivate(ComponentContext context) {
        log.info("deactivate begin");
        executor.shutdown();
        timerExecutor.shutdown();

        addRemoveListener(false);
        componentConfigService.unregisterProperties(getClass(), false);

        log.info("deactivate finished");
    }

    private void readComponentConfiguration(ComponentContext context) {
        //获取出所有配置项
        Dictionary<?, ?> properties = context.getProperties();
        //配置项进行赋值
        AppConfig.resolvingServerIp = Tools.get(properties, resolvingServerIp);
        AppConfig.resolvingServerPort = Tools.getIntegerProperty(properties, resolvingServerPort, RESOLVING_SERVER_PORT_DEFAULT_VALUE);
        AppConfig.resolvingClientPort = Tools.getIntegerProperty(properties, resolvingClientPort, RESOLVING_CLIENT_PORT_DEFAULT_VALUE);
        AppConfig.eidName = Tools.get(properties, eidName);
        AppConfig.cidName = Tools.getIntegerProperty(properties, cidName, CID_NAME_DEFAULT_VALUE);
        AppConfig.resolvingQueryInterval = Tools.getIntegerProperty(properties, resolvingQueryInterval, RESOLVING_QUERY_INTERVAL_DEFAULT);

        log.info("appConfig resolvingServerIp:{} resolvingServerPort:{} resolvingClientPort:{} eidName:{} cidName:{} resolvingQueryInterval:{}",
                AppConfig.resolvingServerIp, AppConfig.resolvingServerPort, AppConfig.resolvingClientPort, AppConfig.eidName, AppConfig.cidName, AppConfig.resolvingQueryInterval);
    }


    private void initApp(ComponentContext context) {
        AppContextUtil.setAppId(coreService.registerApplication("org.onosproject.resolving"), clusterService.getLocalNode().id());

        componentConfigService.registerProperties(getClass());

        //配置文件初始化
        modified(context);

        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/seanet/resolving", "build-%d", log));

        timerExecutor = Executors.newScheduledThreadPool(1, groupedThreads("onos/resolving", "config-reloader-%d", log));

        timerExecutor.scheduleAtFixedRate(new ResolvingQueryTask(deviceService, mastershipService, packetService, flowRuleService), 10, AppConfig.resolvingQueryInterval, TimeUnit.SECONDS);

        packetSendService = new PacketSendService(packetService);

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
            internalDeviceFlowTableListener = new InternalDeviceFlowTableListener(executor, mastershipService, interfaceService, packetService, flowRuleService);
            //监听设备上下线状态
            internalDeviceListener = new InternalDeviceListener(executor, deviceService, interfaceService, packetSendService, availableDeviceService);
            //监听设备接口变化
            internalInterfaceListener = new InternalInterfaceListener(executor, mastershipService, packetService, flowRuleService, interfaceService);
            //包处理器
            resolvingProcessor = new ResolvingProcessor();

            deviceFlowTableService.addListener(internalDeviceFlowTableListener);
            deviceService.addListener(internalDeviceListener);
            interfaceService.addListener(internalInterfaceListener);
            //包处理器
            packetService.addProcessor(resolvingProcessor, PacketProcessor.director(100));
        } else {
            deviceFlowTableService.removeListener(internalDeviceFlowTableListener);
            deviceService.removeListener(internalDeviceListener);
            interfaceService.removeListener(internalInterfaceListener);
            //包处理器
            packetService.removeProcessor(resolvingProcessor);
        }
    }

    @Override
    public List<IpAddress> query(DeviceId deviceId) {
        return DeviceIpaddressDAO.getIpAddressList(deviceId);
    }
}
