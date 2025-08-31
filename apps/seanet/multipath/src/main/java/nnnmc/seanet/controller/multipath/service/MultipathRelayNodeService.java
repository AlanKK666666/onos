package nnnmc.seanet.controller.multipath.service;

import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.beans.SeaIdNa;
import nnnmc.seanet.controller.multipath.seaep.SeaepInfo;
import nnnmc.seanet.controller.multipath.seaep.SeaepLevel;
import nnnmc.seanet.controller.multipath.seaep.SeaepMsgCtx;
import nnnmc.seanet.controller.multipath.seaep.SeaepService;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 中继节点相关的操作
 *
 * @author fany
 * @since 2024/03/07
 **/
public class MultipathRelayNodeService {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());

    private final Map<IpAddress, Map<SeaId, Set<Ip6Address>>> resolveIpSeaIdMap = new ConcurrentHashMap<>();

    private final InterfaceService interfaceService;
    private final SeaepService seaepService;
    private final MultipathMetadataService multipathMetadataService;

    public MultipathRelayNodeService(InterfaceService interfaceService,
                                     SeaepService seaepService,
                                     MultipathMetadataService multipathMetadataService) {
        this.interfaceService = interfaceService;
        this.seaepService = seaepService;
        this.multipathMetadataService = multipathMetadataService;
    }

    public void registerRelayIp(String deviceId, SeaId auxSeaId) {
        Set<Ip6Address> localIps = getLocalIps(DeviceId.deviceId(deviceId));

        if (CollectionUtils.isEmpty(localIps)) {
            LOGGER.info("{} this device dont have interface ip", deviceId);
            return;
        }

        for (Ip6Address ip6Address : localIps) {
            LOGGER.debug("device({}) register the relay ip {}", deviceId, ip6Address.toString());
            registerMultipathSeaId(DeviceId.deviceId(deviceId), ip6Address, auxSeaId);
        }
    }

    public void registerMultipathSeaId(DeviceId deviceId, Ip6Address ip6Address, SeaId auxSeaId) {
        seaepService.registerSeaId(deviceId, auxSeaId, ip6Address, null);
        multipathMetadataService.applyAllDeviceGlobalMetaData(ip6Address);
    }

    public void unRegisterRelayIp(String deviceId, SeaId auxSeaId) {
        Set<Ip6Address> localIps = getLocalIps(DeviceId.deviceId(deviceId));

        if (CollectionUtils.isEmpty(localIps)) {
            LOGGER.info("{} this device dont have interface ip", deviceId);
            return;
        }

        for (Ip6Address ip6Address : localIps) {
            LOGGER.debug("device({}) unregister the relay ip {}", deviceId, ip6Address.toString());
            unRegisterMultipathSeaId(DeviceId.deviceId(deviceId), ip6Address, auxSeaId);
        }
    }

    public void unRegisterMultipathSeaId(DeviceId deviceId, Ip6Address ip6Address, SeaId auxSeaId) {
        multipathMetadataService.removeGlobalIndex(ip6Address);
        seaepService.unregisterSeaId(deviceId, auxSeaId, ip6Address, null);
    }

    public void unRegisterRelayIp(String deviceId, SeaId auxSeaId, Map<SeaepLevel, Set<SeaepInfo>> seaepLevel) {
        Set<Ip6Address> localIps = getLocalIps(DeviceId.deviceId(deviceId));

        if (CollectionUtils.isEmpty(localIps)) {
            LOGGER.info("{} this device dont have interface ip", deviceId);
            return;
        }

        for (Ip6Address ip6Address : localIps) {
            LOGGER.debug("device({}) unregister the relay ip {}", deviceId, ip6Address.toString());
            if (isNeedUnRegister(auxSeaId, ip6Address)) {
                unRegisterMultipathSeaId(DeviceId.deviceId(deviceId), seaepLevel, ip6Address, auxSeaId);
            }
        }
    }

    private boolean isNeedUnRegister(SeaId seaId, Ip6Address ip6Address) {
        SeaIdNa seaIdNa = SeaIdNa.valueOf(seaId, ip6Address);
        Map<SeaIdNa, SeaepMsgCtx> failedMsgs = seaepService.getFailedMsgs();
        SeaepMsgCtx seaepMsgCtx = failedMsgs.get(seaIdNa);
        if (Objects.isNull(seaepMsgCtx)) {
            return true;
        } else if (seaepMsgCtx.getMsg().isRegisterMsg()) {
            return false;
        }
        return false;
    }

    public void unRegisterMultipathSeaId(DeviceId deviceId, Map<SeaepLevel, Set<SeaepInfo>> seaepLevel, Ip6Address ip6Address, SeaId auxSeaId) {
        multipathMetadataService.removeGlobalIndex(ip6Address);
        seaepService.unregisterSeaId(deviceId, auxSeaId, ip6Address, null, seaepLevel);
    }

    public void setResolveIpSeaIdList(SeaId seaId, Set<Ip6Address> relayNode, Set<SeaepInfo> seaepInfos) {
        seaepInfos.forEach(seaepInfo -> {
            IpAddress seaepIp = seaepInfo.getIp();
            Map<SeaId, Set<Ip6Address>> seaIdSetMap = resolveIpSeaIdMap.get(seaepIp);
            if (Objects.isNull(seaIdSetMap)) {
                seaIdSetMap = new ConcurrentHashMap<>();
            }
            seaIdSetMap.put(seaId, relayNode);
            resolveIpSeaIdMap.put(seaepIp, seaIdSetMap);
        });
    }

    public Set<Ip6Address> getNodeListLastN(List<Ip6Address> relayNode) {
        if (CollectionUtils.isEmpty(relayNode)) {
            return new HashSet<>();
        }

        List<Ip6Address> distinctRelayNode = relayNode.stream().distinct().collect(Collectors.toList());
        int size = distinctRelayNode.size();
        int startIndex = Math.max(size - MultipathConsts.MAX_RELAY_NUM, 0);

        return new HashSet<>(distinctRelayNode.subList(startIndex, size));
    }

    public Map<IpAddress, Map<SeaId, Set<Ip6Address>>> getResolveIpSeaidMap() {
        return resolveIpSeaIdMap;
    }

    public Set<Ip6Address> getRelayNodeIpList(IpAddress ipAddress, SeaId seaId) {
        return resolveIpSeaIdMap.get(ipAddress).get(seaId);
    }

    public Set<Ip6Address> getRelayNodeIpList(SeaId seaId) {
        return resolveIpSeaIdMap.values().stream()
                .map(seaIdSetMap -> seaIdSetMap.get(seaId))
                .filter(Objects::nonNull)
                .flatMap(Set::stream)
                .collect(Collectors.toSet());
    }

    public void removeResolveRelayNode(Set<SeaepInfo> seaepInfos) {
        seaepInfos.forEach(seaepInfo -> {
            IpAddress seaepIp = seaepInfo.getIp();
            resolveIpSeaIdMap.remove(seaepIp);
        });
    }

    private Set<Ip6Address> getLocalIps(DeviceId deviceId) {
        return interfaceService.getInterfacesByDeviceId(deviceId).stream()
                .map(Interface::ipAddressesList)
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(Collection::stream)
                .filter(intfIp -> Objects.nonNull(intfIp.ipAddress()) && intfIp.ipAddress().isIp6())
                .map(intfIp -> intfIp.ipAddress().getIp6Address())
                .collect(Collectors.toSet());
    }

    public DeviceId getDeviceIdByIp(Ip6Address ip6Address) {
        Interface matchingInterface = interfaceService.getMatchingInterface(ip6Address);
        return Objects.isNull(matchingInterface) ? null : matchingInterface.connectPoint().deviceId();
    }

}
