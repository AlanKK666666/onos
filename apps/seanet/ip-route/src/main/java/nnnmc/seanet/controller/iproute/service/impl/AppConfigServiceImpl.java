package nnnmc.seanet.controller.iproute.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.controller.iproute.service.AppConfigService;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.service.impl.cfg.BaseConfigProcessor;
import nnnmc.seanet.controller.iproute.service.impl.cfg.DeviceInfoConfigProcessor;
import nnnmc.seanet.controller.iproute.service.impl.cfg.IntfConfigProcessor;
import nnnmc.seanet.controller.iproute.service.impl.cfg.RibConfigProcessor;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.cfg.ConfigService;
import org.onosproject.net.device.DeviceInfoService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceOperationService;
import org.onosproject.net.intf.InterfaceService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * @author puhaiyang
 * @since 2024/2/1 14:54
 * AppConfigService impl<br>
 * Deprecated
 */
@Deprecated
@Service
@Component(immediate = true, service = AppConfigService.class, enabled = false)
public class AppConfigServiceImpl implements AppConfigService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ConfigService configService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RibService ribService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceAdminService intfAdminService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService intfService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceOperationService intfOperService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceInfoService deviceInfoService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;


    private final ConfigListener cfgListener = new AppConfigListener();

    /**
     * 此map无并发访问场景，但需要确保key有序，使用synchronizedMap进行包装
     */
    private final Map<String, BaseConfigProcessor<?, ?>> cfgProcessor = Collections.synchronizedMap(new LinkedHashMap<>());


    /**
     * configKeyName
     */
    private final String IP_ROUTE_CONFIG_KEY = "ipRoute";

    @Activate
    public void activate(ComponentContext context) {
        log.info("app config activate");

        cfgProcessor.put("deviceInfos", new DeviceInfoConfigProcessor(deviceInfoService));
        cfgProcessor.put("interfaces", new IntfConfigProcessor(intfService, intfAdminService, intfOperService, deviceService));
        //ribRoutes放在最后，以确保interfaces已创建完成
        cfgProcessor.put("ribRoutes", new RibConfigProcessor(ribService));
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        log.info("app config deactivate");
        configService.removeConfigListener(IP_ROUTE_CONFIG_KEY, cfgListener);
        cfgProcessor.clear();
    }

    @Override
    public void init() {
        // cfg init
        ObjectNode ipRouteCfgNode = configService.getConfig(IP_ROUTE_CONFIG_KEY);
        if (Objects.nonNull(ipRouteCfgNode)) {
            process(ipRouteCfgNode, true);
        } else {
            log.warn("ipRouteCfgNode is null");
        }
        // add listener
        configService.addConfigListener(IP_ROUTE_CONFIG_KEY, cfgListener);
    }

    /**
     * process
     *
     * @param cfgNode   cfgNode
     * @param needFlush true:app started can flush exist config;false:config file updated;
     */
    private void process(ObjectNode cfgNode, boolean needFlush) {
        if (cfgNode == null) {
            log.warn("cfgNode is null");
            return;
        }
        JsonNode jsonNode = cfgNode.get(IP_ROUTE_CONFIG_KEY);
        cfgProcessor.forEach((k, v) -> {
            try {
                log.info("process cfg begin,key={}", k);
                v.handleConfigNode(jsonNode.get(k), needFlush);
                log.info("process cfg end,key={}", k);
            } catch (Exception e) {
                log.error("process err,k={},err=", k, e);
            }
        });
    }

    /**
     * AppConfigListener
     */
    private class AppConfigListener implements ConfigListener {

        @Override
        public void onConfigChange(ObjectNode changeConfig) {
            log.info("config changed");
            process(changeConfig, false);
        }
    }
}
