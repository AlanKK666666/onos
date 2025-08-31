package nnnmc.seanet.controller.iproute.service.impl.probe;

import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostProviderService;

import java.util.Optional;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2024/3/26 15:54
 * HostProbeProcessor
 */
public class HostProbeProcessor extends ProbeProcessor {

    public HostProbeProcessor(HostAdminService hostAdminService, HostProviderService hostProviderService,
                              SystemService systemService, RouteService routeService) {
        super(hostAdminService, hostProviderService, systemService, routeService);
    }

    @Override
    public void processUnReachable(DeviceId deviceId, IpAddress ipAddress) {
        log.info("deviceId={} unReachable,ip={}", deviceId, ipAddress);
        Set<Host> connHosts = hostAdminService.getConnectedHosts(deviceId);
        Optional<Host> deviceHostOpl = connHosts.stream()
                .filter(host -> host.ipAddresses().contains(ipAddress))
                .findFirst();
        if (deviceHostOpl.isPresent()) {
            Host deviceHost = deviceHostOpl.get();
            if (deviceHost.locations().size() > 1) {
                log.info("host have more than 1 devices,do nothing.host={}", deviceHost);
                return;
            }
            if (CollectionUtils.size(deviceHost.ipAddresses()) <= 1) {
                log.info("deviceId={} unReachable,remove host,ip={}", deviceId, ipAddress);
                hostAdminService.removeHost(deviceHost.id());
            } else {
                log.info("deviceId={} unReachable,remove ip of host,ip={}", deviceId, ipAddress);
                hostProviderService.removeIpFromHost(deviceHost.id(), ipAddress);
            }
        }
    }

    @Override
    public void processReachable(DeviceId deviceId, IpAddress ipAddress) {

    }
}
