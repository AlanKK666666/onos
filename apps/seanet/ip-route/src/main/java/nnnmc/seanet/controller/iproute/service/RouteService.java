package nnnmc.seanet.controller.iproute.service;

import nnnmc.seanet.controller.iproute.bean.RibEntry;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Host;
import org.onosproject.net.HostId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.intf.Interface;

/**
 * @author puhaiyang
 * @since 2023/11/11 16:30
 * RouteService
 */
public interface RouteService {

    /**
     * Install the given route table.
     *
     * @param entry rib entry
     */
    void installRouteTable(RibEntry entry);

    /**
     * Install the route table of the given device.
     *
     * @param deviceId deviceId
     */
    void installRouteTable(DeviceId deviceId);

    /**
     * Install the route table of the given host.
     * <br>
     * using installRouteTable(Host, DeviceId) instead.
     *
     * @param host host
     */
    @Deprecated
    void installRouteTable(Host host);

    /**
     * Install the route table of the given host.
     *
     * @param host     host
     * @param deviceId deviceId
     */
    void installRouteTable(Host host, DeviceId deviceId);

    /**
     * 卸载路由表项
     *
     * @param entry entry
     */
    void uninstallRouteTable(RibEntry entry);

    /**
     * uninstallRouteTable
     *
     * @param host     host
     * @param deviceId deviceId
     */
    void uninstallRouteTable(Host host, DeviceId deviceId);

    /**
     * uninstallRouteTable,仅移除host的某个ip
     *
     * @param hostId   hostId
     * @param deviceId deviceId
     * @param ip       ip
     */
    void uninstallRouteTable(HostId hostId, DeviceId deviceId, IpAddress ip);

    /**
     * removeHostbyIntf
     *
     * @param intf intf
     */
    void removeHostByIntf(Interface intf);

    /**
     * 清除设备信息
     *
     * @param deviceId deviceId
     */
    void clearRouteInfo(DeviceId deviceId);

    /**
     * 添加删除直连路由表项
     *
     * @param deviceId deviceId
     * @param ipPrefix ipPrefix
     * @param install  install
     */
    void installUninstallDirectRouteTable(DeviceId deviceId, IpPrefix ipPrefix, boolean install);

    /**
     * 根据网关重新下发邻接表项<br>
     * 软超时续期
     *
     * @param deviceId  deviceId
     * @param ipAddress 网关ipAddress
     */
    void reInstallNeighborTableIfExist(DeviceId deviceId, IpAddress ipAddress);

    /**
     * 根据flowRule获取对应的hostId
     *
     * @param flowRule flowRule
     * @return HostId
     */
    HostId getHostId(FlowRule flowRule);
}
