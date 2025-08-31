package nnnmc.seanet.controller.iproute.listener;

import com.google.common.collect.Sets;
import nnnmc.seanet.common.util.DeviceUtil;
import nnnmc.seanet.controller.iproute.bean.AppAlarmType;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.cluster.ClusterService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.HostAdminService;
import org.onosproject.net.host.HostEvent;
import org.onosproject.net.host.HostListener;
import org.onosproject.net.host.HostService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2023/11/9 17:35
 * DefaultHostListener
 */
@Component(immediate = true)
public class DefaultHostListener implements HostListener {
    private final Logger log = LoggerFactory.getLogger(getClass());
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostService hostService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostAdminService hostAdminService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Activate
    public void activate(ComponentContext context) {
        hostService.addListener(this);
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        hostService.removeListener(this);
    }

    @Override
    public void event(HostEvent event) {
        systemService.schedule(() -> {
            Host eventHost = event.subject();
            // host新增和更新时，进行告警检测
            if (event.type() == HostEvent.Type.HOST_ADDED || event.type() == HostEvent.Type.HOST_UPDATED) {
                // 同一个集群中仅在一个节点检测
                if (clusterService.isLocalLeader()) {
                    //移除由于mac变更导致的残留host
                    removeSameMacOldHost(eventHost);
                    //主机mac冲突告警检测
                    alarmHostMacConflictIfNeed(eventHost);
                    //主机ip冲突告警检测
                    alarmHostIpConflictIfNeed(eventHost);
                    //同一设备不同host的ip冲突时，移除旧host;bugid-3858
                    removeSameDeviceHostIfIpConflict(eventHost);
                }
            }
            // 单独处理hostMoved
            if (event.type() == HostEvent.Type.HOST_MOVED) {
                log.info("handle host moved event,event={}", event);
                handlerHostMoved(event.prevSubject(), event.subject());
                return;
            }
            // 遍历host的设备列表，使用deviceId+host依次下发
            event.subject().locations().forEach(locs -> {
                DeviceId deviceId = locs.deviceId();
                if (!DeviceUtil.isPof(deviceId)) {
                    log.info("skip not pof device,deviceId={}", deviceId);
                    return;
                }
                if (!mastershipService.isLocalMaster(deviceId)) {
                    log.info("skip not master device,deviceId={}", deviceId);
                    return;
                }
                if (!DeviceUtil.isTableReady(deviceService.getDevice(deviceId))) {
                    log.info("HostEvent:{},device is not table ready.", event.type().toString());
                    return;
                }
                log.info("host event,deviceId={} event={}", deviceId, event);
                //根据需要下发基础转发指令块
                if (event.type() == HostEvent.Type.HOST_ADDED) {
                    handlerHostAdded(deviceId, event.subject());
                } else if (event.type() == HostEvent.Type.HOST_REMOVED) {
                    handlerHostRemoved(deviceId, event.subject());
                } else if (event.type() == HostEvent.Type.HOST_UPDATED) {
                    // 新学到了ip也会触发HOST_UPDATED事件
                    handlerHostUpdated(deviceId, event.prevSubject(), event.subject());
                } else {
                    log.info("do nothing for {}", event);
                }
            });
        });
    }

    /**
     * 同一设备不同host的ip冲突时，移除旧host<br>
     * 避免多个相同ip的host导致53与57表项不一致
     *
     * @param newHost newHost
     */
    private void removeSameDeviceHostIfIpConflict(Host newHost) {
        Set<DeviceId> deviceIds = getHostDeviceIds(newHost);
        Set<IpAddress> ipAddresses = newHost.ipAddresses();
        Set<Host> needRemoveHosts = Sets.newHashSet();

        for (IpAddress ipAddress : ipAddresses) {
            // 过滤掉相同的host，处理host多ip的场景
            Set<Host> hosts = hostAdminService.getHostsByIp(ipAddress)
                    .stream()
                    .filter(h -> ObjectUtils.notEqual(h.id(), newHost.id()))
                    .collect(Collectors.toSet());
            for (Host otherHost : hosts) {
                Set<DeviceId> otherDeviceIds = getHostDeviceIds(otherHost);
                if (!Collections.disjoint(deviceIds, otherDeviceIds)) {
                    // 若两个Host有相同设备且IP冲突，记录需移除的旧Host
                    log.warn("Same device host IP conflict: newHost={}, otherHost={}", newHost, otherHost);
                    needRemoveHosts.add(otherHost);
                }
            }
        }

        // 遍历进行host移除
        for (Host host : needRemoveHosts) {
            hostAdminService.removeHost(host.id());
            log.info("old host removed : host={}", host);
        }
    }

    private Set<DeviceId> getHostDeviceIds(Host newHost) {
        return newHost.locations()
                .stream()
                .map(ConnectPoint::deviceId)
                .collect(Collectors.toSet());
    }


    /**
     * 处理hostAdded事件
     *
     * @param deviceId  deviceId
     * @param eventHost host
     */
    private void handlerHostAdded(DeviceId deviceId, Host eventHost) {
        if (mastershipService.isLocalMaster(deviceId)) {
            //Modify the host's macAddress: type is HOST_ADDED.
            routeService.installRouteTable(eventHost, deviceId);
        }
    }

    /**
     * 移除由于mac变更导致的残留host
     *
     * @param eventHost eventHost
     */
    private void removeSameMacOldHost(Host eventHost) {
        //检查该ip是否已有host，且location是否相同，mac是否不同，是则为host mac修改
        Set<IpAddress> ipAddresses = eventHost.ipAddresses();
        Set<Host> needRemoveHosts = Sets.newHashSet();
        for (IpAddress ip : ipAddresses) {
            Set<Host> hosts = hostAdminService.getHostsByIp(ip);
            for (Host host : hosts) {
                if (host.ipAddresses().contains(ip) && !host.mac().equals(eventHost.mac())
                        && host.locations().equals(eventHost.locations()) && host.vlan().equals(eventHost.vlan())) {
                    //该host与新增host的Ip相同、位置相同、vlan相同、但mac不同,认为该ip的mac变动，删除该host
                    needRemoveHosts.add(host);
                    log.info("remove host: host={}.", host);
                }
            }
        }
        for (Host host : needRemoveHosts) {
            hostAdminService.removeHost(host.id());
            log.info("host removed : host={}.", host);
        }
    }

    /**
     * 检测主机ip是否冲突，如冲突执行告警
     *
     * @param newHost newHost
     */
    private void alarmHostIpConflictIfNeed(Host newHost) {
        Set<IpAddress> ipAddresses = newHost.ipAddresses();
        for (IpAddress ipAddress : ipAddresses) {
            // 过滤掉相同的host，处理host多ip的场景
            Set<Host> hosts = hostAdminService.getHostsByIp(ipAddress)
                    .stream()
                    .filter(h -> ObjectUtils.notEqual(h.id(), newHost.id()))
                    .collect(Collectors.toSet());
            if (hosts.size() > 1) {
                //同一ip存在多个host
                StringBuilder contentSb = new StringBuilder("host ip conflict,ip=" + ipAddress.toString());
                hosts.forEach(host -> {
                    contentSb.append("deviceId=[").append(host.locations().toString()).append("],");
                    host.ipAddresses().forEach(ipAddr -> contentSb.append("ip=[").append(ipAddr.toString()).append("]"));
                });
                systemService.sendAlarm(AppAlarmType.IP_CONFLICT, contentSb.toString());
            }
        }
    }

    /**
     * 检测主机MAC是否冲突，如冲突执行告警
     *
     * @param newHost newHost
     */
    protected void alarmHostMacConflictIfNeed(Host newHost) {
        if (Objects.isNull(newHost.mac()) || newHost.mac().equals(MacAddress.NONE)) {
            log.info("host mac is null,ignore check");
            return;
        }
        Set<Host> hosts = hostAdminService.getHostsByMac(newHost.mac());
        if (hosts.size() > 1) {
            //同一mac存在多个host
            StringBuilder contentSb = new StringBuilder("mac conflict,mac=" + newHost.mac().toString());
            hosts.forEach(host -> {
                contentSb.append("deviceId=[").append(host.locations().toString()).append("],");
                host.ipAddresses().forEach(ipAddr -> contentSb.append("ip=[").append(ipAddr.toString()).append("]"));
            });
            systemService.sendAlarm(AppAlarmType.HOST_MAC_CONFLICT, contentSb.toString());
        }
        //与接口的MAC冲突
        List<Interface> sameMacIntfs = interfaceService.getInterfaces()
                .stream()
                .filter(intf -> newHost.mac().equals(intf.mac()))
                .collect(Collectors.toList());
        if (CollectionUtils.isNotEmpty(sameMacIntfs)) {
            //host的ip是否某个接口的ip，且vlan一样
            boolean belongsToIntf = sameMacIntfs.stream().anyMatch(intf -> {
                Set<IpAddress> intfIpSet = intf.ipAddressesList().stream().map(InterfaceIpAddress::ipAddress).collect(Collectors.toSet());
                return CollectionUtils.containsAny(intfIpSet, newHost.ipAddresses()) && Objects.equals(intf.vlan(), newHost.vlan());
            });
            if (belongsToIntf) {
                log.debug("host belongs to a intf,host:{} ", newHost);
            } else {
                //mac冲突发送告警
                String contentSb = "mac conflict,mac=" + newHost.mac() +
                        ",conflict intf=" +
                        sameMacIntfs.get(0).connectPoint();
                systemService.sendAlarm(AppAlarmType.HOST_MAC_CONFLICT, contentSb);
            }
        }
    }


    /**
     * 处理hostRemoved事件
     *
     * @param deviceId  deviceId
     * @param eventHost eventHost,the removed host
     */
    private void handlerHostRemoved(DeviceId deviceId, Host eventHost) {
        if (mastershipService.isLocalMaster(deviceId)) {
            routeService.uninstallRouteTable(eventHost, deviceId);
        }
    }

    /**
     * 处理HostUpdate事件
     *
     * @param deviceId deviceId
     * @param prevHost prevHost
     * @param newHost  host
     */
    private void handlerHostUpdated(DeviceId deviceId, Host prevHost, Host newHost) {
        //host_update事件只支持ip的修改，mac修改认为是新增了主机
        if (mastershipService.isLocalMaster(deviceId)) {
            // 处理IP地址删除
            Set<IpAddress> removedIps = getRemovedIps(prevHost.ipAddresses(), newHost.ipAddresses());
            for (IpAddress removedIp : removedIps) {
                log.info("remove host`s ip,hostId={},ip={}", prevHost.id(), removedIp);
                routeService.uninstallRouteTable(prevHost.id(), deviceId, removedIp);
            }
            // 处理IP地址新增
            handlerHostAdded(deviceId, newHost);
        }
    }

    private Set<IpAddress> getRemovedIps(Set<IpAddress> preIps, Set<IpAddress> newIps) {
        preIps.removeAll(newIps);
        return preIps;
    }

    /**
     * 处理host移动事件
     *
     * @param prevHost prevHost
     * @param newHost  newHost
     */
    private void handlerHostMoved(Host prevHost, Host newHost) {
        List<DeviceId> preDeviceIds = prevHost.locations()
                .stream()
                .map(ConnectPoint::deviceId)
                .collect(Collectors.toList());

        List<DeviceId> curDeviceIds = newHost.locations()
                .stream()
                .map(ConnectPoint::deviceId)
                .collect(Collectors.toList());
        // preDeviceIds重新赋值,得到被移除的设备ID
        preDeviceIds.removeAll(curDeviceIds);

        for (DeviceId preDeviceId : preDeviceIds) {
            log.info("uninstall moved deviceId={},preHost={},newHost={}", preDeviceId, prevHost, newHost);
            if (mastershipService.isLocalMaster(preDeviceId)) {
                if (!DeviceUtil.isTableReady(deviceService.getDevice(preDeviceId))) {
                    log.info("deviceId:{},device is not table ready.", preDeviceId);
                    continue;
                }
                routeService.uninstallRouteTable(prevHost, preDeviceId);
            }
        }

        // 对当前的设备进行表项下发，原设备可能会有重复表项下发但不影响
        for (DeviceId curDid : curDeviceIds) {
            log.info("install moved deviceId={},preHost={},newHost={}", curDid, prevHost, newHost);
            if (mastershipService.isLocalMaster(curDid)) {
                if (!DeviceUtil.isTableReady(deviceService.getDevice(curDid))) {
                    log.info("deviceId:{},device is not table ready.", curDid);
                    continue;
                }
                routeService.installRouteTable(curDid);
            }
        }

        if (!prevHost.locations().equals(newHost.locations())) {
            //location发生变化，向网管发送告警
            String alarmContent = String.format("preHost=%s,newHost=%s", prevHost, newHost);
            systemService.sendAlarm(AppAlarmType.HOST_LOCATION_MOVED, alarmContent);
        }
    }
}
