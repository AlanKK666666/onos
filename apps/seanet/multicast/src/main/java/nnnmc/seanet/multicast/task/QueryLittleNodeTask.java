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

import java.util.List;
import java.util.Optional;
import java.util.Set;

public class QueryLittleNodeTask implements Runnable {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private MulticastService multicastService;
    private SeaepService seaepService;

    private QueryLittleNodeTask() {
    }

    public QueryLittleNodeTask(MulticastService multicastService, SeaepService seaepService) {
        this.seaepService = seaepService;
        this.multicastService = multicastService;
    }

    @Override
    public void run() {
        Set<DeviceId> availableDevices = multicastService.getAvailableDevices(true,false);
        log.debug("current devices:{}", availableDevices);
        availableDevices.forEach(deviceId -> {
            if (!ClusterHelper.checkPofAndMaster(deviceId)) {
                log.trace("current {} is not master", deviceId);
                return;
            }
            seaepService.querySeaId(deviceId, AppConfig.getLittleProviderSeaId(), () -> {
                List<Ip6Address> littleNodes = seaepService.getIpsFromCache(deviceId, AppConfig.getLittleProviderSeaId());
                if (CollectionUtils.isEmpty(littleNodes)) {
                    log.warn("{} cannot find littleNode from resolve", deviceId);
                    return;
                }
                littleNodes.forEach(ip -> {
                    Optional<DeviceId> littleDeviceId = multicastService.getDeviceId(ip);
                    if (littleDeviceId.isEmpty()) {
                        log.warn("cannot find deviceId for {}", ip);
                    }
                });
            });
        });
    }
}
