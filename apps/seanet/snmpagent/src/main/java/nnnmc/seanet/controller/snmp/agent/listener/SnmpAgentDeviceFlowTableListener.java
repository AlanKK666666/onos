package nnnmc.seanet.controller.snmp.agent.listener;

import nnnmc.seanet.controller.snmp.agent.service.DataCollectCacheService;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;

/**
 * 设备上线监听，设备上线后重置缓存计数器
 *
 * @date 2023年3月20日
 * @author luliangwei
 *
 */
public class SnmpAgentDeviceFlowTableListener implements DeviceFlowTableListener {

    private final DataCollectCacheService cacheService;

    /**
     * 构造方法
     *
     * @param cacheService  缓存服务
     */
    public SnmpAgentDeviceFlowTableListener(DataCollectCacheService cacheService) {
        this.cacheService = cacheService;
    }

    @Override
    public void event(DeviceFlowTableEvent event) {
        switch (event.type()) {
            case ACTIVED:
            {
                cacheService.resetTableCount(event.subject());
                cacheService.restFlowRuleCount(event.subject());
            }
        }
    }
}
