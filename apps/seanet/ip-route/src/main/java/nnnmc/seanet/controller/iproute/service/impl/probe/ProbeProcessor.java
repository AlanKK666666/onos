package nnnmc.seanet.controller.iproute.service.impl.probe;

import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostProviderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2024/3/26 15:54
 * ProbeProcessor
 */
public abstract class ProbeProcessor {
    protected final Logger log = LoggerFactory.getLogger(getClass());

    protected HostAdminService hostAdminService;
    protected HostProviderService hostProviderService;
    protected SystemService systemService;
    protected RouteService routeService;

    public ProbeProcessor(HostAdminService hostAdminService, HostProviderService hostProviderService,
                          SystemService systemService, RouteService routeService) {
        this.hostAdminService = hostAdminService;
        this.hostProviderService = hostProviderService;
        this.systemService = systemService;
        this.routeService = routeService;
    }

    /**
     * processUnReachable
     *
     * @param deviceId  deviceId
     * @param ipAddress ipAddress
     */
    public abstract void processUnReachable(DeviceId deviceId, IpAddress ipAddress);

    /**
     * processReachable
     *
     * @param deviceId  deviceId
     * @param ipAddress ipAddress
     */
    public abstract void processReachable(DeviceId deviceId, IpAddress ipAddress);
}
