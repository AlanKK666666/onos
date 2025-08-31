package nnnmc.seanet.controller.multipath.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.controller.multipath.beans.MiddleNodeResolve;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.service.MultipathConfigService;
import nnnmc.seanet.controller.multipath.service.MultipathFlowRuleService;
import org.onosproject.cfg.ConfigListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Set;

/**
 * 监听配置变化
 *
 * @author fany
 * @since 2024/02/05
 **/
public class MultipathConfigListener implements ConfigListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathConfigListener.class);

    private final MultipathConfigService multipathConfigService;
    private final MultipathFlowRuleService multipathFlowRuleService;

    public MultipathConfigListener(MultipathConfigService multipathConfigService,
                                   MultipathFlowRuleService multipathFlowRuleService) {
        this.multipathConfigService = multipathConfigService;
        this.multipathFlowRuleService = multipathFlowRuleService;
    }

    @Override
    public void onConfigChange(ObjectNode changeConfig) {
        JsonNode multipathJsonNode = changeConfig.get(MultipathConsts.MULTIPATH_CONFIG);
        Map<String, String> newRelayDevice = multipathConfigService.getRelayNodeConfigInfo(multipathJsonNode);

        Set<MiddleNodeResolve> newMiddleNodeResolve = multipathConfigService.getMiddleNodeResolveConfigInfo(multipathJsonNode);
        multipathConfigService.updateMultipathResolveConfig(newMiddleNodeResolve);

        multipathFlowRuleService.updateRelayNodeInfo(newRelayDevice);

        multipathFlowRuleService.updateEntryAfterResolve();
    }

}
