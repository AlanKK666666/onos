package nnnmc.seanet.highrel;

import nnnmc.seanet.highrel.bean.AppConfig;
import nnnmc.seanet.highrel.listener.HighRelFlowRuleListener;
import nnnmc.seanet.highrel.processor.HighRelProcessor;
import nnnmc.seanet.highrel.util.AppContextUtil;
import org.onlab.util.Tools;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cfg.ConfigProperty;
import org.onosproject.cluster.ClusterService;
import org.onosproject.core.CoreService;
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
import java.util.Hashtable;
import java.util.Set;
import java.util.HashMap;

import static nnnmc.seanet.highrel.OsgiPropertyConstants.*;

/**
 * @author fany
 * @since 2023/11/21
 */
@Component(immediate = true,
        property = {
                HIGH_REL_IDLE_TIME + ":Integer=" + HIGH_REL_IDLE_TIME_DEFAULT,
    })
public class HighRelApp {
    public static final String APP_NAME = "org.onosproject.highRel";

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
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
    protected ApplicationAlarmService appAlarmService;

    private HighRelFlowRuleListener highRelFlowRuleListener;

    /**
     * 包处理器
     */
    private HighRelProcessor highRelProcessor;

    protected String highRelIdleTime = HIGH_REL_IDLE_TIME;

    @Activate
    public void activate(ComponentContext context) {
        log.info("highRel activate start");

        initApp(context); //初始化

        for (Device device : deviceService.getAvailableDevices()) {
            DeviceId deviceId = device.id();
            log.info("highRel for device_id = {}", deviceId);
        }
        addRemoveListener(true); //注册监听器

        log.info("highRel activate end");
    }

    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        log.info("highRel deactivate start");

        addRemoveListener(false);
        componentConfigService.unregisterProperties(getClass(), false);

        log.info("highRel deactivate end");
    }

    private void initApp(ComponentContext context) {
        AppContextUtil.setAppId(coreService.registerApplication(APP_NAME), clusterService.getLocalNode().id());

        componentConfigService.registerProperties(getClass());
        // 配置文件初始化
        modified(context);
    }

    /**
     * 注册监听器
     *
     * @param add true:添加; false:删除
     */
    private void addRemoveListener(boolean add) {
        if (add) {

            // 监听FlowRule(表项下发失败、table_full等)事件
            highRelFlowRuleListener = new HighRelFlowRuleListener(appAlarmService);
            // 包处理器
            highRelProcessor = new HighRelProcessor(flowRuleService);

            flowRuleService.addListener(highRelFlowRuleListener);
            packetService.addProcessor(highRelProcessor, PacketProcessor.director(120));
        } else {
            packetService.removeProcessor(highRelProcessor);
            flowRuleService.removeListener(highRelFlowRuleListener);
        }
    }

    /**
     * 获取所有配置项
     *
     * @param context
     */
    private void readComponentConfiguration(ComponentContext context) {
        // 获取出所有配置项
//        Dictionary<?, ?> properties = context.getProperties();
//        AppConfig.setHighRelIdleTime(Tools.getIntegerProperty(properties, highRelIdleTime, HIGH_REL_IDLE_TIME_DEFAULT));
        Set<ConfigProperty> properties =  componentConfigService.getProperties("nnnmc.seanet.highrel.HighRelApp");
        HashMap<String, String> hashmap = new HashMap<>();
        properties.forEach(p->{
            hashmap.put(p.name(),p.value());
        });
        Dictionary<String, String> dictionary = new Hashtable<>(hashmap);

        AppConfig.setHighRelIdleTime(Tools.getIntegerProperty(dictionary, highRelIdleTime, HIGH_REL_IDLE_TIME_DEFAULT));
        log.info("------------- highRelIdleTime:{} -----------",AppConfig.getHighRelIdleTime());
    }

}
