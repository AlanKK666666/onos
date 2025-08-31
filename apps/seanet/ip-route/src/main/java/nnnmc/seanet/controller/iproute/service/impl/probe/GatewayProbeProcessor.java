package nnnmc.seanet.controller.iproute.service.impl.probe;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import nnnmc.seanet.controller.iproute.bean.AppAlarmType;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostProviderService;

import java.time.Duration;
import java.util.Date;

/**
 * @author puhaiyang
 * @since 2024/3/26 15:54
 * GatewayProbeProcessor
 */
public class GatewayProbeProcessor extends ProbeProcessor {
    private final Cache<Pair<DeviceId, IpAddress>, Date> deviceGatewayCache;

    public GatewayProbeProcessor(HostAdminService hostAdminService, HostProviderService hostProviderService,
                                 SystemService systemService, RouteService routeService) {
        super(hostAdminService, hostProviderService, systemService, routeService);

        deviceGatewayCache = Caffeine.newBuilder()
                .maximumSize(1_0000)
                .expireAfterWrite(Duration.ofSeconds(ConfigUtil.neighbourTemporarySeconds))
                .build();
    }


    @Override
    public void processUnReachable(DeviceId deviceId, IpAddress ipAddress) {
        String content = "deviceId=" + deviceId.toString() + " unreachable,ip=" + ipAddress.toString();
        systemService.sendAlarm(AppAlarmType.GATEWAY_UNREACHABLE, content);
    }

    @Override
    public void processReachable(DeviceId deviceId, IpAddress ipAddress) {
        renewNeighborTableIfNeed(deviceId, ipAddress);
    }

    /**
     * 根据需要对邻接表续期
     *
     * @param deviceId  deviceId
     * @param ipAddress ipAddress
     */
    private void renewNeighborTableIfNeed(DeviceId deviceId, IpAddress ipAddress) {
        //alive
        Pair<DeviceId, IpAddress> deviceIpAddr = Pair.of(deviceId, ipAddress);
        Date lastProbeDate = deviceGatewayCache.getIfPresent(deviceIpAddr);
        Date nowDate = new Date();
        if (lastProbeDate == null) {
            //记录更新时间
            deviceGatewayCache.put(deviceIpAddr, nowDate);
        } else {
            Date hourAgo = DateUtils.addSeconds(nowDate, -1 * ConfigUtil.neighbourRenewalSeconds);
            if (lastProbeDate.before(hourAgo)) {
                log.info("renewal neighbor table,deviceIpAddr={}.lastProbeDate={},hourAgo={}", deviceIpAddr, lastProbeDate, hourAgo);
                //再次下发邻接表以给软超时进行续期
                routeService.reInstallNeighborTableIfExist(deviceId, ipAddress);
                //刷新时间
                deviceGatewayCache.put(deviceIpAddr, nowDate);
            }
        }
    }
}
