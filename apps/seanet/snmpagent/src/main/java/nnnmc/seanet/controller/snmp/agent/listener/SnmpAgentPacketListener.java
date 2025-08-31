package nnnmc.seanet.controller.snmp.agent.listener;

import nnnmc.seanet.controller.snmp.agent.service.DataCollectCacheService;
import org.onosproject.net.packet.PacketEvent;
import org.onosproject.net.packet.PacketListener;

/**
 *
 * 包监听器
 *
 * @date 2023年3月20日
 * @author luliangwei
 */
public class SnmpAgentPacketListener implements PacketListener {

    private final DataCollectCacheService cacheService;

    /**
     * 构造方法
     *
     * @param cacheService  .
     */
    public SnmpAgentPacketListener(DataCollectCacheService cacheService) {
        this.cacheService = cacheService;
    }

    @Override
    public void event(PacketEvent event) {
        if(PacketEvent.Type.EMIT.equals(event.type())) {
            cacheService.addPacketOutCount(System.currentTimeMillis());
        }
    }
}
