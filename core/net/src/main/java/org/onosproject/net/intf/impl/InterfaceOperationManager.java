package org.onosproject.net.intf.impl;

import com.google.common.collect.Lists;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.alarm.CoreAlarmType;
import org.onosproject.net.AnnotationKeys;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.Device;
import org.onosproject.net.Host;
import org.onosproject.net.Port;
import org.onosproject.net.device.DeviceInfoService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceOperationService;
import org.onosproject.net.intf.InterfaceService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2024/2/4 17:13
 * InterfaceOperationManager
 */
@Component(immediate = true, service = {InterfaceOperationService.class})
public class InterfaceOperationManager implements InterfaceOperationService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ApplicationAlarmService appAlarmService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostAdminService hostAdminService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceAdminService interfaceAdminService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceInfoService deviceInfoService;

    @Override
    public void addWithCheck(String connectPoint, String name, String mac, String[] ips, String vlan, Integer upBandwidth, Integer downBandwidth, Integer ispType) throws IllegalArgumentException {
        Boolean isConfig = false;

        ConnectPoint con = ConnectPoint.deviceConnectPoint(connectPoint);
        VlanId vlanId = vlan == null ? VlanId.NONE : VlanId.vlanId(Short.parseShort(vlan));
        Device device = deviceService.getDevice(con.deviceId());

        List<InterfaceIpAddress> ipAddresses = Lists.newArrayList();
        boolean isIpv6 = false;
        if (ips != null) {
            for (String strIp : ips) {
                try {
                    InterfaceIpAddress ipAddr = InterfaceIpAddress.valueOf(strIp);
                    if (ipAddr.ipAddress().isMulticast()) {
                        throw new IllegalArgumentException(String.format("ip address : %s can't be multicast ip address", strIp));
                    }
                    if (ipAddr.subnetAddress().isIp6() && (isIpv6 == false)) {
                        isIpv6 = true;
                    } else if (ipAddr.subnetAddress().isIp6() && (isIpv6 == true)) {
                        throw new IllegalArgumentException("The same intf can only have one Ipv6 address");
                    }
                    ipAddresses.add(ipAddr);
                } catch (Exception e) {
                    throw new IllegalArgumentException(String.format("invalid ip address: %s", strIp));
                }
            }
        }

        MacAddress macAddr = mac == null ? null : MacAddress.valueOf(mac);
        if (macAddr != null) {
            if (macAddr.isMulticast() || macAddr.isBroadcast()) {
                throw new IllegalArgumentException(String.format("mac address: %s can't be broadcast or multicast address", mac));
            }
            isConfig = true;
        } else {
            isConfig = false;
            if (device != null) {
                if (deviceService.isAvailable(device.id())) {
                    Port port = deviceService.getPort(con);
                    if (port != null) {
                        macAddr = MacAddress.valueOf(port.annotations().value(AnnotationKeys.PORT_MAC));
                    }
                }
            }
        }

        if (ispType != null && ((ispType != 0 && !Device.ISPType.contains(ispType)) || (ispType == 0))) {
            throw new IllegalArgumentException(String.format("ispType: %s unsupported", ispType));
        }
        ispType = getDefaultIspTypeIfNull(ispType, con, device);

        //同一设备的不同运营商不能重复
        Set<Interface> intfs = interfaceService.getInterfacesByDeviceId(con.deviceId());

        for (Interface intf : intfs) {
            //same ispType
            if (Objects.equals(intf.ispType(), ispType)) {
                //使用name和port标识接口的唯一性;bugid-3494,支持仅修改vlan
                if (!(Objects.equals(con, intf.connectPoint())
                        && Objects.equals(intf.name(), name))) {
                    throw new IllegalArgumentException("ISPType can't repeat");
                }
            }
        }

        hostIpConflictCheck(hostAdminService, appAlarmService, ipAddresses, con);

        try {
            //ip冲突检查，同设备ip唯一
            throwErrIfIpConflict(interfaceService, ipAddresses, con, name);
            //mac冲突检查，全局mac唯一
            if (macAddr != null) {
                throwErrIfMacConflict(interfaceService, hostAdminService, macAddr, con);
            }

            // bandwidth must be natural number
            if (Objects.nonNull(upBandwidth) && upBandwidth < 0) {
                throw new IllegalArgumentException("upBandwidth must can`t be less than 0,now upBandwidth=" + upBandwidth);
            }
            if (Objects.nonNull(downBandwidth) && downBandwidth < 0) {
                throw new IllegalArgumentException("downBandwidth must can`t be less than 0,now downBandwidth=" + downBandwidth);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException(e.getMessage());
        }

        Interface intf = new Interface(name,
                ConnectPoint.deviceConnectPoint(connectPoint),
                ipAddresses, macAddr, vlanId, upBandwidth, downBandwidth, ispType, isConfig);

        interfaceAdminService.add(intf);
    }

    @Override
    public Integer getDefaultIspTypeIfNull(Integer ispType, ConnectPoint con, Device device) {
        if (ispType != null) {
            return ispType;
        }
        // 从3.2版本开始，设备上不配置运营商，所有节点运营商信息从interface上配置，
        // 如果interface上没有配置，默认返回电信
        return Device.ISPType.CHINA_TELECOM.typeCode();
    }

    /**
     * mac冲突检查--全局mac唯一
     */
    private void throwErrIfMacConflict(InterfaceService interfaceService, HostService hostService, MacAddress newMac, ConnectPoint con) {
        for (Interface intfItem : interfaceService.getInterfaces()) {
            if (newMac.equals(intfItem.mac())) {
                //mac地址相等
                if (intfItem.connectPoint().equals(con)) {
                    //same point,更新原intf中非mac信息
                    log.info("update intf info,mac unchanged,mac={},conn={}", newMac, con);
                    return;
                } else {
                    //diff point
                    String content = String.format("reject,mac conflict with %s of %s", intfItem.connectPoint().deviceId(), intfItem.name());
                    throw new IllegalArgumentException(String.valueOf(content));
                }
            }
        }
        // conflict with host`s mac
        Set<Host> sameMacHosts = hostService.getHostsByMac(newMac);
        if (CollectionUtils.isNotEmpty(sameMacHosts)) {
            // mac冲突
            String content = String.format("mac conflict with host,mac=%s,hosts=%s", newMac, sameMacHosts);
            throw new IllegalArgumentException(String.valueOf(content));
        }
    }

    /**
     * host-ip冲突检测
     */
    private void hostIpConflictCheck(HostService hostService, ApplicationAlarmService appAlarmService, List<InterfaceIpAddress> ipAddresses, ConnectPoint cp) {
        boolean ipConfigured = CollectionUtils.isNotEmpty(ipAddresses);
        // 接口与所连host的Ip冲突时，触发告警
        if (ipConfigured) {
            Set<Host> hosts = hostService.getConnectedHosts(cp.deviceId());
            hosts.forEach(host -> {
                host.ipAddresses().forEach(hostIp -> {
                    ipAddresses.forEach(intfIp -> {
                        if (hostIp.equals(intfIp.ipAddress())) {
                            // Ip冲突，触发告警
                            String content = String.format("ip conflict with host,host mac=%s,ip=%s", host.mac(), hostIp);
                            AlarmInfo alarmInfo = new AlarmInfo(CoreAlarmType.CTL_IP_CONFLICT, AlarmInfo.AlarmLevel.CRITICAL, content);
                            appAlarmService.sendAlarm(alarmInfo);
                        }
                    });
                });
            });
        }
    }


    /**
     * ip冲突检查--同设备ip子网唯一
     */
    private void throwErrIfIpConflict(InterfaceService interfaceService, List<InterfaceIpAddress> newIpAddrList, ConnectPoint con, String name) {
        interfaceService.getInterfaces().forEach(item -> {
            List<InterfaceIpAddress> otherIpAddrList = item.ipAddressesList();
            otherIpAddrList.forEach(otherIp -> {
                for (InterfaceIpAddress newIpAddr : newIpAddrList) {
                    if (subnetEquals(otherIp, newIpAddr)) {
                        //same subnet
                        if (item.connectPoint().deviceId().equals(con.deviceId())) {
                            //same device
                            if (!item.connectPoint().equals(con)) {
                                //diff connectPoint
                                String content = String.format("reject,ip subnet conflict with %s of %s", item.connectPoint().toString(), item.name());
                                throw new IllegalArgumentException(String.valueOf(content));
                            }
                            if (item.connectPoint().equals(con) && !StringUtils.equals(item.name(), name)) {
                                //same connectPoint,diff sub interface
                                String content = String.format("reject,sub intf ip subnet conflict with %s of %s", item.connectPoint().toString(), item.name());
                                throw new IllegalArgumentException(String.valueOf(content));
                            }
                        }
                    }
                }
            });
        });
    }

    /**
     * 子网相同
     *
     * @param intfIp1 intfIp1
     * @param intfIp2 intfIp2
     * @return true/false
     */
    private static boolean subnetEquals(InterfaceIpAddress intfIp1, InterfaceIpAddress intfIp2) {
        if (intfIp1 == null || intfIp2 == null) {
            return false;
        }
        return intfIp1.subnetAddress().contains(intfIp2.ipAddress()) ||
                intfIp2.subnetAddress().contains(intfIp1.ipAddress());
    }
}
