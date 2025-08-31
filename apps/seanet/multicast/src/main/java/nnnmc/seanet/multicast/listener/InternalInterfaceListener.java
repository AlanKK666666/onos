package nnnmc.seanet.multicast.listener;

import com.google.common.collect.Sets;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class InternalInterfaceListener  implements InterfaceListener {
    private final Logger log = LoggerFactory.getLogger(getClass());

    protected MulticastService multicastService;

    private InternalInterfaceListener() {
    }

    public InternalInterfaceListener(MulticastService multicastService) {
        this.multicastService = multicastService;
    }

    @Override
    public void event(InterfaceEvent event) {
        processInterfaceEvent(event);
    }

    private void processInterfaceEvent(InterfaceEvent event) {
        switch (event.type()) {
            case INTERFACE_ADDED:
            case INTERFACE_REMOVED:
                break;
            case INTERFACE_UPDATED:
                processInterfaceUpdate(event.prevSubject(), event.subject());
                break;
            default:
                log.warn("unsupported interface eventType:{}", event.type());
                break;
        }
    }

    private void processInterfaceUpdate(Interface oldInterface, Interface newInterface) {
        if (Objects.isNull(oldInterface) || Objects.isNull(newInterface)) {
            log.warn("interface invalid");
            return;
        }
        log.debug("old:{}, new:{}", oldInterface, newInterface);

        Set<Ip6Address> oldIps = getIps(oldInterface);
        Set<Ip6Address> newIps = getIps(newInterface);

        if (CollectionUtils.isEmpty(oldIps)) {
            log.warn("{} old interface ip is not exist", newInterface.connectPoint().deviceId());
            return;
        }
        if (CollectionUtils.isEmpty(newIps)) {
            log.warn("{} new interface ip is not exist", oldInterface.connectPoint().deviceId());
            newIps.add(Ip6Address.ZERO);
        }
        DeviceId deviceId = newInterface.connectPoint().deviceId();

        if (!ClusterHelper.checkPofAndMaster(deviceId)) {
            log.info("{} interface update, but is not master", deviceId);
            return;
        }
        log.info("{} interface update, start to process", deviceId);

        // ip in old but not in new
        Sets.SetView<Ip6Address> removed = Sets.difference(oldIps, newIps);
        if (CollectionUtils.isEmpty(removed)) {
            log.warn("{} ip in old but not in the new interface, {}", deviceId, removed);
            return;
        }
        if (removed.size() > 1) {
            log.warn("{} ip in old but not in the new interface, {}", deviceId, removed);
        }
        // ip in new but not in old
        Sets.SetView<Ip6Address> added = Sets.difference(newIps, oldIps);
        if (CollectionUtils.isEmpty(added)) {
            log.warn("{} ip in new but not in the old interface, {}", deviceId, added);
            return;
        }
        if (added.size() > 1) {
            log.warn("{} ip in new but not in the old interface, {}", deviceId, added);
        }
        Ip6Address oldIp = removed.toArray(new Ip6Address[]{})[0];
        Ip6Address newIp = added.toArray(new Ip6Address[]{})[0];

        log.info("{} update Ip, oldIp:{}, newIp:{}", deviceId, oldIp, newIp);

        multicastService.processLocalIpUpdated(deviceId, newIp, oldIp);
    }

    private static Set<Ip6Address> getIps(Interface intf) {
        return intf.ipAddressesList().stream()
                .map(ipAddr -> {
                    if (Objects.isNull(ipAddr) || Objects.isNull(ipAddr.ipAddress()) || ipAddr.ipAddress().isIp4()) {
                        return null;
                    }
                    return ipAddr.ipAddress().getIp6Address();
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
}
