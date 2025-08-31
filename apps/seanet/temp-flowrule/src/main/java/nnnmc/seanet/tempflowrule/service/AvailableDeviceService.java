package nnnmc.seanet.tempflowrule.service;

import nnnmc.seanet.controller.api.RibEntry;
import nnnmc.seanet.controller.api.RibService;
import org.onlab.packet.IpAddress;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 可用设备服务类
 * 用于中心控制器选取down设备相邻的设备，目前是直接从可用设备列表中选取第一个
 *
 * 后续如果有其他选择设备的策略，可以在这里实现
 *
 */
public class AvailableDeviceService {

    private final Logger log = LoggerFactory.getLogger(getClass());

    /**
     * 设备接口服务
     */
    private final DeviceService deviceService;

    /**
     * 接口服务
     */
    private final InterfaceService interfaceService;

    private final RibService ribService;

    public AvailableDeviceService(DeviceService deviceService, InterfaceService interfaceService, RibService ribService) {
        this.deviceService = deviceService;
        this.interfaceService = interfaceService;
        this.ribService = ribService;
    }

    /**
     * 从可用设备中获取一台接口不为空的设备
     *
     * @return  设备ID
     */
    public DeviceId getAvailableDeviceHasInfs() {
        Iterable<Device> availableDevs = deviceService.getAvailableDevices();
        while (Objects.nonNull(availableDevs) && availableDevs.iterator().hasNext()) {
            DeviceId deviceId = availableDevs.iterator().next().id();
            Set<Interface> infs = interfaceService.getInterfacesByDeviceId(deviceId);
            if (!infs.isEmpty()) {
                return deviceId;
            }
            else {
                log.info("available device's interface is empty set, continue next available device");
            }
        }
        return null;
    }

    /**
     * 获取设备连接到解析服务器的出接口
     *
     * @param deviceId          可用设备ID
     * @param dstIpAddress      解析服务器IP地址
     * @return    设备连接到解析服务器的出接口
     */
    public Interface getAvailableDeviceEgressInf(DeviceId deviceId, String dstIpAddress) {
        IpAddress dstIp = IpAddress.valueOf(dstIpAddress);
        Optional<RibEntry> routeEntry = ribService.longestPrefixMatch(deviceId, dstIp);
        Interface egressInf = null;
        if (Objects.nonNull(routeEntry) && routeEntry.isPresent()) {
            RibEntry route = routeEntry.get();
            Set<Interface> allInfs = Optional.ofNullable(interfaceService.getInterfaces()).orElse(new HashSet<>());
            if (Objects.isNull(route.nextHop())) {
                egressInf = allInfs.stream().filter(inf -> inf.connectPoint().deviceId().equals(deviceId)
                                && (inf.ipAddressesList().stream()
                                .anyMatch(infIpAddr -> infIpAddr.subnetAddress().contains(dstIp))))
                        .findFirst()
                        .orElse(null);
            } else {
                egressInf = allInfs.stream().filter(inf -> inf.connectPoint().deviceId().equals(deviceId)
                                && (inf.ipAddressesList().stream()
                                .anyMatch(infIpAddr -> infIpAddr.subnetAddress().contains(route.nextHop()))))
                        .findFirst()
                        .orElse(null);
            }
        }
        log.info("resolving get available device's egress interface. deviceId={}, dstIpAddress={}, interface={}", deviceId, dstIpAddress, egressInf.toString());
        return egressInf;
    }
}
