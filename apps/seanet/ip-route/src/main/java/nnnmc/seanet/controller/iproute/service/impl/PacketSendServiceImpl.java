package nnnmc.seanet.controller.iproute.service.impl;

import nnnmc.seanet.controller.iproute.service.PacketSendService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import nnnmc.seanet.controller.iproute.task.StartMonitoringIpTimerTask;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * @author puhaiyang
 * @since 2023/11/15 19:40
 * PacketSendService impl
 */
@Component(immediate = true, service = PacketSendService.class)
public class PacketSendServiceImpl implements PacketSendService {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketService packetService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;

    @Override
    public void sendArpNdp(DeviceId deviceId, Set<IpAddress> ipAddressList) {
        systemService.schedule(() -> ipAddressList.forEach(ipAddress ->
                new StartMonitoringIpTimerTask(interfaceService, packetService).new Task(deviceId, ipAddress).run()
        ));
    }
}
