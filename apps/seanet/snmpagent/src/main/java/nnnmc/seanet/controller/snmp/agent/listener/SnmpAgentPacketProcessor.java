package nnnmc.seanet.controller.snmp.agent.listener;

import nnnmc.seanet.controller.snmp.agent.service.DataCollectCacheService;
import org.onlab.packet.Ethernet;
import org.onosproject.net.packet.PacketContext;
import org.onosproject.net.packet.PacketProcessor;

/**
 * 包处理器
 *
 * @date 2023年3月20日
 * @author luliangwei
 */
public class SnmpAgentPacketProcessor implements PacketProcessor {

    private final DataCollectCacheService cacheService;

    /**
     * 构造方法
     *
     * @param cacheService  .
     */
    public SnmpAgentPacketProcessor(DataCollectCacheService cacheService) {
        this.cacheService = cacheService;
    }


    @Override
    public void process(PacketContext context) {
        if (context == null) {
            return;
        }
        Ethernet eth = context.inPacket().parsed();
        if (eth == null) {
            return;
        }
        cacheService.addPacketInCount(System.currentTimeMillis());
    }
}
