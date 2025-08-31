package nnnmc.seanet.controller.netconfsync;

import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.netconfsync.client.ClientSubscribeService;
import nnnmc.seanet.controller.netconfsync.listeners.AppConfigChangeListener;
import nnnmc.seanet.controller.netconfsync.listeners.NetconfSyncListener;
import nnnmc.seanet.controller.netconfsync.listeners.SyncDeviceEventListener;
import nnnmc.seanet.controller.netconfsync.server.ServerSubscribeService;
import nnnmc.seanet.controller.netconfsync.service.ConfigSendService;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.ControllerRole;
import org.onosproject.db.IDatabase;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceListener;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.netconf.NetconfMessageEventListener;
import org.onosproject.net.netconf.NetconfMessageService;
import org.onosproject.net.netconf.NetworkStatusService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 *
 */
@Component(immediate = true)
public class NetconfSyncApp {
    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(NetconfSyncApp.class);

    public static final String CONFIG_LISTENER_NETCONF = "netconfSync";
    private static final String CONFIG_LISTENER_COMMON = "common";

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetconfMessageService netconfMessageService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ConfigService configService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected NetworkStatusService networkStatusService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase databaseApi;

    private NetconfMessageEventListener messageEventListener;

    private ConfigListener configListener;

    private DeviceListener deviceListener;

    private ClientSubscribeService clientSubscribeService;

    private ServerSubscribeService serverSubscribeService;

    private ConfigSendService configSendService;

    private ControllerRole role;



    @Activate
    public void activate(ComponentContext context) {
        role = configService.getControllerRole();
        clientSubscribeService = new ClientSubscribeService(netconfMessageService, deviceService, networkStatusService);
        configSendService = new ConfigSendService(netconfMessageService, configService);
        deviceListener = new SyncDeviceEventListener(netconfMessageService, clientSubscribeService, role, deviceService,
                configService, configSendService);
        deviceService.addListener(deviceListener);
        serverSubscribeService = new ServerSubscribeService(netconfMessageService, deviceService,
                interfaceService, deviceListener);
        messageEventListener = new NetconfSyncListener(clientSubscribeService, serverSubscribeService);
        netconfMessageService.addNetconfMessageEventListener(messageEventListener);


        if (role == ControllerRole.CENTER_CONTROLLER) {
            // 中心控制器上，该app需要监听配置变化，由客户端下发配置
            configListener = new AppConfigChangeListener(netconfMessageService, deviceService);
            configService.addConfigListener(CONFIG_LISTENER_NETCONF, configListener);
            // 启动app创建订阅信息
            clientSubscribeService.createSubscribe();
        }

        for (Device device : deviceService.getAvailableDevices()) {
            if (DeviceUtil.isNetconf(device.id())) {
                configSendService.sendBusinessConfig2Region(device.id());
            }
        }
        LOGGER.info("netconf sync app started.");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        netconfMessageService.removeNetconfMessageEventListener(messageEventListener);
        deviceService.removeListener(deviceListener);
        configService.removeConfigListener(CONFIG_LISTENER_NETCONF, configListener);
        serverSubscribeService.removeListeners();

        clientSubscribeService = null;
        serverSubscribeService = null;
        LOGGER.info("netconf sync app stopped.");
    }


}
