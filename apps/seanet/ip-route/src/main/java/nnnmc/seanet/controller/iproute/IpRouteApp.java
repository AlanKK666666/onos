package nnnmc.seanet.controller.iproute;

import com.google.common.collect.ImmutableSet;
import nnnmc.seanet.controller.iproute.service.BasicTableService;
import nnnmc.seanet.controller.iproute.service.IpRouteAppService;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.util.AppContextUtil;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigProperty;
import org.onosproject.cluster.ClusterService;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.intf.InterfaceService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Hashtable;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.DEFAULT_TEMPORARY;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.GATEWAY_BATCH_LIMIT_DEFAULT;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.GW_PROBE_RATE;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.GW_PROBE_RATE_DEFAULT;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.HOST_PROBE_RATIO;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.HOST_PROBE_RATIO_DEFAULT;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.IPV4_TABLE_ID_DEFAULT;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.enableDebug;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.gatewayBatchLimit;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.ipv4TableId;
import static nnnmc.seanet.controller.iproute.OsgiPropertyConstants.neighbourTemporarySeconds;

/**
 * @author puhaiyang
 * @since 2023/11/9 15:42
 * IpRouteApp
 */
@Component(immediate = true, property = {
        ipv4TableId + ":Integer=" + IPV4_TABLE_ID_DEFAULT,
        enableDebug + ":String=" + "false",
        neighbourTemporarySeconds + ":Integer=" + DEFAULT_TEMPORARY,
        gatewayBatchLimit + ":Integer=" + GATEWAY_BATCH_LIMIT_DEFAULT,
        GW_PROBE_RATE + ":Integer=" + GW_PROBE_RATE_DEFAULT,
        HOST_PROBE_RATIO + ":Integer=" + HOST_PROBE_RATIO_DEFAULT,
})
public class IpRouteApp {
    private final Logger log = LoggerFactory.getLogger(IpRouteApp.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected BasicTableService basicTableService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IpRouteAppService ipRouteAppService;
    //for compile start
    protected String ipv4TableId = "ipv4TableId";
    protected String enableDebug = "enableDebug";
    protected String neighbourTemporarySeconds = "neighbourTemporarySeconds";
    protected String gatewayBatchLimit = "gatewayBatchLimit";
    protected String gwProbeRate = "gwProbeRate";
    protected String hostProbeRatio = "hostProbeRatio";
    //for compile end

    @Activate
    public void activate(ComponentContext context) {
        log.info("ipRoute activate start");
        //初始化
        initApp(context);
        //在线设备下发指令块和表项
        deviceService.getAvailableDevices().forEach(device -> {
            //设备初始化
            ipRouteAppService.initDevice(device);
        });
        log.info("ipRoute activate end");
    }

    private void initApp(ComponentContext context) {
        //init appContext
        AppContextUtil.setAppId(coreService.registerApplication("org.onosproject.iproute"), clusterService.getLocalNode().id());
        //register componentConfigService
        componentConfigService.registerProperties(getClass());
        //init listener
        ribService.initListener();
    }

    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }


    private void readComponentConfiguration(ComponentContext context) {
        //获取出所有配置项
        Set<ConfigProperty> properties = Optional.ofNullable(componentConfigService.getProperties(getClass().getName())).orElse(ImmutableSet.of());
        Map<String, Object> hashmap = properties.stream().collect(Collectors.toMap(ConfigProperty::name, ConfigProperty::value));
        //配置项进行赋值
        ConfigUtil.update(new Hashtable<>(hashmap));
        log.info("cfgUpt,neighbourTemporarySeconds={},gatewayBatchLimit={}", ConfigUtil.neighbourTemporarySeconds, ConfigUtil.gatewayBatchLimit);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        //unregister componentConfig
        componentConfigService.unregisterProperties(getClass(), false);
    }
}
