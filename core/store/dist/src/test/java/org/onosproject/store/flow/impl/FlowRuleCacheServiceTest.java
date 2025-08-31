package org.onosproject.store.flow.impl;

import org.junit.Before;
import org.junit.Test;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.flow.TableId;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author puhaiyang
 * for FlowRuleCacheServiceImpl Test
 */
public class FlowRuleCacheServiceTest {
    private Logger logger;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(FlowRuleCacheServiceTest.class);
    }

    private FlowRuleCacheKey newCacheKey(DeviceId deviceId, TableId tableId, FlowId flowId) {
        return new FlowRuleCacheKey(deviceId, tableId, flowId);
    }

    private FlowRule flowRule(DeviceId deviceId) {
        FlowRule flowRule = new PofFlowRuleBuilder()
                .withCookie(1)
                .forDevice(deviceId)
                .forTable(1)
                .makePermanent()
                .build();
        return flowRule;
    }

    @Test
    public void helloTest() throws Exception {
        DeviceId deviceId = DeviceId.NONE;
        Map<DeviceId, Map<FlowRuleCacheKey, FlowEntry>> flowCache = new ConcurrentHashMap<>();

        ConcurrentHashMap<FlowRuleCacheKey, FlowEntry> tempMap = new ConcurrentHashMap<>();
        tempMap.put(newCacheKey(deviceId, IndexTableId.of(1), FlowId.valueOf(2)), new DefaultFlowEntry(flowRule(deviceId)));
        flowCache.put(deviceId, tempMap);
        Map<FlowRuleCacheKey, FlowEntry> deviceFlowCache = flowCache.get(deviceId);

        if (Objects.nonNull(deviceFlowCache)) {
            FlowEntry cacheEntry = deviceFlowCache.get(newCacheKey(deviceId, IndexTableId.of(1), FlowId.valueOf(2)));
            if (Objects.nonNull(cacheEntry)) {
                DefaultFlowEntry entry = (DefaultFlowEntry) cacheEntry;
                entry.setState(FlowEntry.FlowEntryState.PENDING_REMOVE);
            }
        }

        Map<FlowRuleCacheKey, FlowEntry> deviceFlowCache2 = flowCache.get(deviceId);
        FlowEntry cacheEntry = deviceFlowCache2.get(newCacheKey(deviceId, IndexTableId.of(1), FlowId.valueOf(2)));
        DefaultFlowEntry entry = (DefaultFlowEntry) cacheEntry;
        logger.info("state={}", entry.state());
    }
}
