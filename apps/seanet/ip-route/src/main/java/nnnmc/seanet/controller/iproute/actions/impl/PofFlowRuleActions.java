package nnnmc.seanet.controller.iproute.actions.impl;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import nnnmc.seanet.common.bean.FlowRuleIdentity;
import nnnmc.seanet.controller.iproute.actions.FlowRuleActions;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

/**
 * @author puhaiyang
 * @since 2023/12/05 13:46
 * PofFlowRuleActions
 */
@Component(immediate = true, service = FlowRuleActions.class)
public class PofFlowRuleActions implements FlowRuleActions {
    private final Logger log = LoggerFactory.getLogger(PofFlowRuleActions.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowRuleService flowRuleService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    /**
     * 存储已发送的FlowRule缓存
     */
    private Cache<FlowRuleIdentity, Boolean> flowRuleSentCache;

    @Activate
    public void activate(ComponentContext context) {
        flowRuleSentCache = Caffeine.newBuilder()
                .maximumSize(10_0000)
                .expireAfterWrite(Duration.ofSeconds(30))
                .evictionListener((key, value, cause) -> {
                    if (cause == RemovalCause.EXPIRED) {
                        FlowRuleIdentity ruleIdentity = (FlowRuleIdentity) key;
                        //由于超时导致的FlowRule被移除，输出日志
                        log.error("send flowRule fail.info={}", ruleIdentity);
                    }
                })
                .build();
    }

    @Override
    public void sendSuccess(FlowRuleIdentity flowRuleIdentity) {
        if (flowRuleSentCache != null) {
            flowRuleSentCache.invalidate(flowRuleIdentity);
        }
    }

    @Override
    public void sendFail(FlowRuleIdentity flowRuleIdentity) {
        if (flowRuleSentCache != null) {
            flowRuleSentCache.invalidate(flowRuleIdentity);
        }
        log.error("send flowRule fail.info={}", flowRuleIdentity);
    }

    @Override
    public void applyFlowRuleWithoutDBCheck(FlowRule... flowRules) {
        addAlarms(flowRules);
        flowRuleService.applyFLowRuleWithoutDBCheck(flowRules);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        flowRuleSentCache.cleanUp();
    }


    @Override
    public void applyFlowRules(FlowRule... flowRules) {
        addAlarms(flowRules);
        flowRuleService.applyFlowRules(flowRules);
    }

    private void addAlarms(FlowRule... flowRules) {
        for (FlowRule flowRule : flowRules) {
            //add to cache
            flowRuleSentCache.put(FlowRuleIdentity.valueOf(flowRule), true);
        }
    }

    @Override
    public void removeFlowRules(FlowRule... flowRules) {
        flowRuleService.removeFlowRules(flowRules);
    }

    @Override
    public void removeFlowRulesIfExist(FlowRule... flowRules) {
        for (FlowRule flowRule : flowRules) {
            FlowEntry existFlowEntry = flowRuleService.getFlowEntry(flowRule);
            if (existFlowEntry != null) {
                removeFlowRules(flowRule);
            } else {
                log.info("already removed,do nothing,flowRule={}", flowRule);
            }
        }
    }


    @Override
    public void applyFlowRuleIfNecessary(List<FlowRule> flowRuleList) {
        flowRuleList.forEach(flowRule -> {
            FlowEntry existFlowEntry = flowRuleService.getFlowEntry(flowRule);
            if (existFlowEntry == null || existFlowEntry.state() != FlowEntry.FlowEntryState.ADDED) {
                applyFlowRules(flowRule);
            } else {
                log.info("already exist,do nothing,flowRule={}", flowRule);
            }
        });
    }
}
