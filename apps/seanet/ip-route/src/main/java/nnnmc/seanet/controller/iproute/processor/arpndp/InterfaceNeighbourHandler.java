package nnnmc.seanet.controller.iproute.processor.arpndp;

import nnnmc.seanet.controller.iproute.constants.FlowRuleConstants;
import nnnmc.seanet.controller.iproute.service.RouteService;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageContext;
import org.onosproject.net.neighbour.NeighbourMessageHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @author puhaiyang
 * @since 2023/11/18 16:45
 * InterfaceNeighbourHandler
 */
public class InterfaceNeighbourHandler implements NeighbourMessageHandler {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final InterfaceService interfaceService;
    private final RouteService routeService;

    public InterfaceNeighbourHandler(InterfaceService interfaceService, RouteService routeService) {
        this.interfaceService = interfaceService;
        this.routeService = routeService;
    }

    private boolean getHostFromHostService(HostService hostService, MacAddress mac) {
        boolean getHost = false;
        Set<Host> hosts = hostService.getHostsByMac(mac);

        if ((hosts != null) && (!hosts.isEmpty())) {
            getHost = true;
        }

        return getHost;
    }

    @Override
    public void handleMessage(NeighbourMessageContext context, HostService hostService) {
        IpAddress srcIpAddress = context.sender();
        IpAddress dstIpAddress = context.target();
        MacAddress srcMac = context.srcMac();

        ConnectPoint ingressPort = context.inPort();
        DeviceId ingressDevice = ingressPort.deviceId();

        int priority = FlowRuleConstants.FIBTABLE_BASEENTRY_PRIORITY + srcIpAddress.toIpPrefix().prefixLength() * FlowRuleConstants.PRIORITY_MULTIPLIER;

        log.debug("----- ARP/NDP pktIn ----- " + " srcIpAddress = " + srcIpAddress.toString() + " dstIpAddress" + dstIpAddress.toString() + " srcMac = " + srcMac.toStringNoColon() + " ingressPort = " + ingressPort + " priority = " + priority);
        log.debug("-----[debug] type:{}", context.type());
        switch (context.type()) {
            case REQUEST:
                // Reply to requests that target our configured interface IP address on this port. Drop all other requests.
                //BEGIN
                Set<Interface> interfacesByPort = interfaceService.getInterfacesByPort(ingressPort);
                for (Interface anInterface : interfacesByPort) {
                    log.debug("----[debug] anInterface:{}", anInterface.toString());
                    List<InterfaceIpAddress> interfaceIpAddresses = anInterface.ipAddressesList();
                    for (InterfaceIpAddress ia : interfaceIpAddresses) {
                        if (ia.ipAddress().equals(dstIpAddress)) {
                            log.debug("----[debug] 1 iaAddr:{}", ia.ipAddress());
                        }
                        if (!ia.ipAddress().equals(srcIpAddress)) {
                            log.debug("----[debug] 2 iaAddr:{} ", ia.ipAddress());
                        }
                        if ((ia.subnetAddress().contains(srcIpAddress) || srcIpAddress.isLinkLocal())) {
                            log.debug("----[debug] 3 iaAddr:{} subAddr:{}", ia.ipAddress(), ia.subnetAddress());
                        }
                    }
                }
                //END

                AtomicBoolean sendFlag = new AtomicBoolean(false);
                interfaceService.getInterfacesByPort(ingressPort)
                        .stream()
                        .filter(intf -> intf.ipAddressesList()
                                .stream()
                                .anyMatch(ia -> ia.ipAddress().equals(dstIpAddress) && (!ia.ipAddress().equals(srcIpAddress))))
                        .forEach(intf -> {
                            sendFlag.set(true);
                            log.debug("[debug] reply mac:{}", intf.mac().toString());
                            context.reply(intf.mac());
                        });
                if (!sendFlag.get()) {
                    log.error("icmpV6 fail,srcIp={},dstIp={} ingressPort={}", srcIpAddress, dstIpAddress, ingressPort);
                }
                break;

            case REPLY:
                //已由host中的包处理器触发，此处不做处理
                context.drop();
                break;

            default:
                break;
        }

    }
}
