package nnnmc.seanet.controller.multipath.listener;

import com.google.common.collect.Sets;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.service.MultipathConfigService;
import nnnmc.seanet.controller.multipath.service.MultipathFlowRuleService;
import nnnmc.seanet.controller.multipath.service.MultipathRelayNodeService;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.onosproject.net.intf.InterfaceListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * 处理interface事件
 * 
 * @author fany
 * @since 2024/03/07
 **/
public class MultipathInterfaceListener  implements InterfaceListener {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());

    private final MultipathRelayNodeService multipathRelayNodeService;
    private final MultipathConfigService multipathConfigService;
    private final MultipathFlowRuleService multipathFlowRuleService;

    private final Lock interfaceModifyLock = new ReentrantLock();

    public MultipathInterfaceListener(MultipathRelayNodeService multipathRelayNodeService,
                                      MultipathConfigService multipathConfigService,
                                      MultipathFlowRuleService multipathFlowRuleService) {
        this.multipathRelayNodeService = multipathRelayNodeService;
        this.multipathConfigService = multipathConfigService;
        this.multipathFlowRuleService = multipathFlowRuleService;
    }

    @Override
    public void event(InterfaceEvent event) {
        processInterfaceEvent(event);
    }

    private void processInterfaceEvent(InterfaceEvent event) {
        switch (event.type()) {
            case INTERFACE_ADDED:
                processInterfaceAdd(event.subject());
                break;
            case INTERFACE_REMOVED:
                processInterfaceRemove(event.subject());
                break;
            case INTERFACE_UPDATED:
                processInterfaceUpdate(event.prevSubject(), event.subject());
                break;
            default:
                LOGGER.warn("unsupported interface eventType: {}", event.type());
                break;
        }
    }

    private void processInterfaceAdd(Interface addInterface) {
        LOGGER.info("interface add, start to process");
        if (Objects.isNull(addInterface)) {
            LOGGER.warn("interface invalid");
            return;
        }
        LOGGER.debug("interface add: {}", addInterface);

        Set<Ip6Address> addIps = getIps(addInterface);

        if (CollectionUtils.isEmpty(addIps)) {
            LOGGER.warn("{} add interface ip is not exist", addInterface.connectPoint().deviceId());
            return;
        }
        DeviceId deviceId = addInterface.connectPoint().deviceId();
        LOGGER.info("deviceId: {}", deviceId);

        if (!multipathConfigService.configContainDevice(deviceId.toString())) {
            LOGGER.info("device is not a relay node, dont add ip to resolve");
            return;
        }

        LOGGER.info("{} ip add in the interface, register new ip: {}", deviceId, addIps);

        interfaceModifyLock.lock();
        try {
            registerRelayNodeIp(deviceId, addIps);
            multipathFlowRuleService.updateEntryAfterResolve();
        } finally {
            interfaceModifyLock.unlock();
        }
    }

    private void processInterfaceRemove(Interface removeInterface) {
        LOGGER.info("interface remove, start to process");
        if (Objects.isNull(removeInterface)) {
            LOGGER.warn("interface invalid");
            return;
        }
        LOGGER.debug("interface remove: {}", removeInterface);

        Set<Ip6Address> removeIps = getIps(removeInterface);

        if (CollectionUtils.isEmpty(removeIps)) {
            LOGGER.warn("{} remove interface ip is not exist", removeInterface.connectPoint().deviceId());
            return;
        }
        DeviceId deviceId = removeInterface.connectPoint().deviceId();
        LOGGER.info("deviceId: {}", deviceId);

        if (!multipathConfigService.configContainDevice(deviceId.toString())) {
            LOGGER.info("device is not a relay node, dont remove ip to resolve");
            return;
        }

        LOGGER.info("{} ip remove in the interface, unregister old ip: {}", deviceId, removeIps);

        interfaceModifyLock.lock();
        try {
            unRegisterRelayNodeIp(deviceId, removeIps);
            multipathFlowRuleService.updateEntryAfterResolve();
        } finally {
            interfaceModifyLock.unlock();
        }
    }

    private void processInterfaceUpdate(Interface oldInterface, Interface newInterface) {
        LOGGER.info("interface update, start to process");
        if (Objects.isNull(oldInterface) || Objects.isNull(newInterface)) {
            LOGGER.warn("interface invalid");
            return;
        }
        LOGGER.debug("old:{}, new:{}", oldInterface, newInterface);

        Set<Ip6Address> oldIps = getIps(oldInterface);
        Set<Ip6Address> newIps = getIps(newInterface);

        if (CollectionUtils.isEmpty(oldIps)) {
            LOGGER.warn("{} old interface ip is not exist", oldInterface.connectPoint().deviceId());
        }
        if (CollectionUtils.isEmpty(newIps)) {
            LOGGER.warn("{} new interface ip is not exist", newInterface.connectPoint().deviceId());
        }
        DeviceId deviceId = newInterface.connectPoint().deviceId();
        LOGGER.info("deviceId: {}", deviceId);

        if (!multipathConfigService.configContainDevice(deviceId.toString())) {
            LOGGER.info("device is not a relay node, dont update ip to resolve");
            return;
        }

        interfaceModifyLock.lock();
        try {
            // ip in old but not in new
            Sets.SetView<Ip6Address> removed = Sets.difference(oldIps, newIps);
            if (CollectionUtils.isNotEmpty(removed)) {
                LOGGER.info("{} ip in old but not in the new interface, unregister old ip: {}", deviceId, removed);
                // unregister old
                unRegisterRelayNodeIp(deviceId, removed);
            }
            // ip in new but not in old
            Sets.SetView<Ip6Address> added = Sets.difference(newIps, oldIps);
            if (CollectionUtils.isNotEmpty(added)) {
                LOGGER.info("{} ip in new but not in the old interface, register new ip: {}", deviceId, added);
                // register new
                registerRelayNodeIp(deviceId, added);
            }
            multipathFlowRuleService.updateEntryAfterResolve();
        } finally {
            interfaceModifyLock.unlock();
        }
    }

    private void registerRelayNodeIp(DeviceId deviceId, Set<Ip6Address> addIps) {
        String auxSeaIdStr = multipathConfigService.getConfigDeviceIdSeaId().get(deviceId.toString());
        for (String auxSeaId : auxSeaIdStr.split(MultipathConsts.COMMA)) {
            for (Ip6Address ip6Address : addIps) {
                multipathRelayNodeService.registerMultipathSeaId(deviceId, ip6Address, SeaId.valueOf(auxSeaId));
            }
        }
    }

    private void unRegisterRelayNodeIp(DeviceId deviceId, Set<Ip6Address> removed) {
        String auxSeaIdStr = multipathConfigService.getConfigDeviceIdSeaId().get(deviceId.toString());
        for (String auxSeaId : auxSeaIdStr.split(MultipathConsts.COMMA)) {
            for (Ip6Address ip6Address : removed) {
                multipathRelayNodeService.unRegisterMultipathSeaId(deviceId, ip6Address, SeaId.valueOf(auxSeaId));
            }
        }
    }

    private static Set<Ip6Address> getIps(Interface interf) {
        return interf.ipAddressesList().stream()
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
