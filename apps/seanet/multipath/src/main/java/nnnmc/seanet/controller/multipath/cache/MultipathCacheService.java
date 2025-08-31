package nnnmc.seanet.controller.multipath.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import com.github.benmanes.caffeine.cache.RemovalListener;
import com.github.benmanes.caffeine.cache.Scheduler;
import nnnmc.seanet.common.bean.FlowRuleIdentity;
import nnnmc.seanet.controller.multipath.beans.MultipathAlarmType;
import nnnmc.seanet.controller.multipath.util.AppContextUtil;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <pre>
 *  多路径缓存信息
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/6
 * @since SeaCentralCtl 1.4.0
 **/
public class MultipathCacheService {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultipathCacheService.class);

    private static final Map<DeviceId, List<FlowRule>> flowEntryCache = new ConcurrentHashMap<>();

    private final ApplicationAlarmService alarmService;
    private final FlowRuleService flowRuleService;
    private final DeviceService deviceService;

    private Cache<FlowRuleIdentity, FlowRule> timeoutCache;

    public MultipathCacheService(ApplicationAlarmService alarmService,
                                 FlowRuleService flowRuleService,
                                 DeviceService deviceService) {
        this.alarmService = alarmService;
        this.flowRuleService = flowRuleService;
        this.deviceService = deviceService;
        newTimeoutCache();
        loadMultipathEntry2Cache();
    }

    /**
     * 加载数据库中的多路径表项到内存中，fixbug：http://211.89.230.148:8183/bug-view-2801.html
     */
    private void loadMultipathEntry2Cache() {
        try {
            for (Device device : deviceService.getAvailableDevices()) {
                Iterable<FlowEntry> entrys = flowRuleService.getFlowEntries(device.id());
                List<FlowRule> entryList = new ArrayList<>();
                for (FlowEntry entry : entrys) {
                    if (entry.appId() == AppContextUtil.getAppId().id()) {
                        entryList.add(entry);
                    }
                    addFlowEntry2Cache(device.id(), entryList);
                }
            }
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 卸载应用时清除超时缓存
     */
    public void cleanTimeoutCache() {
        if (timeoutCache != null) {
            timeoutCache.invalidateAll();
            timeoutCache.cleanUp();
            timeoutCache = null;
        }
    }

    /**
     * 清除指定设备的缓存
     *
     * @param deviceId  设备ID
     */
    public void cleanTimeoutCacheByDevice(DeviceId deviceId) {
        if (Objects.nonNull(timeoutCache)) {
            for (Map.Entry<FlowRuleIdentity, FlowRule> entry : timeoutCache.asMap().entrySet()) {
                if (entry.getKey().getDeviceId().equals(deviceId)) {
                    timeoutCache.invalidate(entry.getKey());
                }
            }
        }
    }

    /**
     * 创建超时缓存
     */
    private void newTimeoutCache() {
        timeoutCache = Caffeine.newBuilder()
                .maximumSize(256)
                .scheduler(Scheduler.systemScheduler())
                .expireAfterWrite(Duration.ofSeconds(10))
                .removalListener((key, value, cause) -> {
                    if (cause == RemovalCause.EXPIRED) {
                        FlowRuleIdentity k = (FlowRuleIdentity) key;
                        LOGGER.warn("multipath add flowEntry timeout, deviceId={}, flowId={}", k.getDeviceId(), k.getFlowId());
                        sendFlowRuleTimeoutAlarm(k.getDeviceId(), k.getFlowId());
                    }
                })
                .build();
    }

    /**
     * 表项超时告警
     *
     * @param deviceId  设备ID
     */
    private void sendFlowRuleTimeoutAlarm(DeviceId deviceId, FlowId flowId) {
        AlarmInfo alarmInfo = new AlarmInfo(MultipathAlarmType.ADD_FLOW_ENTRY_FAILED, AlarmInfo.AlarmLevel.CRITICAL,
                String.format("multipath add entry timeout, deviceId=%s, flowId=%s", deviceId, flowId));
        alarmService.sendAlarm(alarmInfo);
    }


    /**
     * 表项添加到缓存
     *
     * @param deviceId      设备ID
     * @param flowrules     设备下发的表项
     */
    public void addFlowEntry2Cache(DeviceId deviceId, List<FlowRule> flowrules) {
        flowEntryCache.computeIfAbsent(deviceId, k -> new ArrayList<>()).addAll(flowrules);

        for (FlowRule rule : flowrules) {
            timeoutCache.put(FlowRuleIdentity.valueOf(rule), rule);
        }
    }

    /**
     * 手动删除超时缓存
     *
     * @param flowRule  删除的缓存
     */
    public void invalidTimeoutCache(FlowRule flowRule) {
        timeoutCache.invalidate(FlowRuleIdentity.valueOf(flowRule));
    }

    /**
     * 获取缓存的表项
     * @param deviceId  设备ID
     * @return  缓存表项列表
     */
    public List<FlowRule> getFlowEntryCache(DeviceId deviceId) {
        List<FlowRule> ret = flowEntryCache.get(deviceId);
        if (Objects.isNull(ret)) {
            return new ArrayList<>();
        }
        return ret;
    }

    /**
     * 清除设备表项缓存
     * @param deviceId  设备ID
     */
    public void clearFlowEntryCache(DeviceId deviceId) {
        flowEntryCache.put(deviceId, new ArrayList<>());
    }

    /**
     * 判断缓存中是否包含该fowrule
     *
     * @param flowRule  下发失败的表项
     * @return  true-包含；false-不包含
     */
    public boolean contains(FlowRule flowRule) {
        List<FlowRule> flows = flowEntryCache.get(flowRule.deviceId());
        if (CollectionUtils.isNotEmpty(flows)) {
            for (FlowRule rule : flows) {
                if (rule.equals(flowRule)) {
                    return true;
                }
            }
        }
        return false;
    }

    private class InternalCacheTimeoutListener implements RemovalListener<FlowRuleIdentity, FlowRule> {
        @Override
        public void onRemoval(FlowRuleIdentity flowRuleIdentity, FlowRule flowRule, RemovalCause removalCause) {

        }
    }
}
