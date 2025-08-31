package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author heyishuai
 * @since 2024/03/14 11:00
 *
 * 计算小节点带宽的定时任务
 */
public class CalculateLittleNodeBandwidthTask implements Runnable {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private MulticastService multicastService;
    private SeaepService seaepService;

    private CalculateLittleNodeBandwidthTask() {
    }

    public CalculateLittleNodeBandwidthTask(MulticastService multicastService, SeaepService seaepService) {
        this.seaepService = seaepService;
        this.multicastService = multicastService;
    }

    @Override
    public void run() {
        Set<DeviceId> availableDevices = multicastService.getAvailableDevices(true, false);
        log.trace("begin to calculate littlenode bandwidth,device:{}", availableDevices);
        HashSet<Ip6Address> calculatedIps = new HashSet<>();
        for (DeviceId deviceId : availableDevices) {
            if (!ClusterHelper.checkPofAndMaster(deviceId)) {
                log.debug("current {} is not master", deviceId);
                return;
            }
            List<Ip6Address> littleNodes = seaepService.getIpsFromCache(deviceId, AppConfig.getLittleProviderSeaId());
            if (CollectionUtils.isEmpty(littleNodes)) {
                log.debug("littleNode ip is empty for :{}", deviceId);
                continue;
            }
            for (Ip6Address littleNodeNa : littleNodes) {
                if (calculatedIps.contains(littleNodeNa)) {
                    log.trace("{} for {} calculated bandwidth, ignore", littleNodeNa, deviceId);
                    continue;
                }
                multicastService.calculateNodeLoad(deviceId, littleNodeNa);
                calculatedIps.add(littleNodeNa);
            }
        }
        multicastService.resetLittleNodeWeight();
        log.trace("calculate littlenode bandwidth end");
    }
}
