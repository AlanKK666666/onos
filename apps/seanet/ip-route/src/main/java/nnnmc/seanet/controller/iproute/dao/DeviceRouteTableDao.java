package nnnmc.seanet.controller.iproute.dao;

import nnnmc.seanet.controller.iproute.bean.IpRoute;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.HostId;

import java.util.List;

/**
 * @author puhaiyang
 * @since 2023/11/13 17:00
 * DeviceRouteTableDAO<br>
 * 与host、lpm、neighbour相关的数据库查询DAO
 */
public interface DeviceRouteTableDao {
    /**
     * 根据记录信息获取出索引值<br>
     * 根据下一跳的mac地址和设备ID获取
     *
     * @param ipRoute ipRoute
     * @return 索引值
     */
    Integer getNeighbourIndex(IpRoute ipRoute);

    /**
     * newNeighbourIndex
     *
     * @param deviceId deviceId
     * @param tableId  tableId
     * @return 获取一个新的索引值
     */
    Integer newNeighbourIndex(DeviceId deviceId, int tableId);

//    /**
//     * 根据IP前缀获取出已下发的host列表
//     *
//     * @param deviceId deviceId
//     * @param prefix   prefix
//     * @return List<IpAddress>
//     */
//    List<IpAddress> getHostList(DeviceId deviceId, IpPrefix prefix);

//    /**
//     * getHostList
//     *
//     * @param deviceId  deviceId
//     * @param nextHopIp nextHopIp
//     */
//    @Deprecated
//    List<IpAddress> getHostList(DeviceId deviceId, IpAddress nextHopIp);

    void addNeighbourIndex(IpRoute ipRoute);

    /**
     * getByHost
     *
     * @param deviceId deviceId
     * @param hostIp   hostIp
     * @return IpRoute
     */
    IpRoute getByHost(DeviceId deviceId, IpAddress hostIp);

    /**
     * getByHost by hostId
     *
     * @param deviceId deviceId
     * @param hostId   hostId
     * @return IpRoute
     */
    IpRoute getByHostId(DeviceId deviceId, HostId hostId);

    /**
     * 清除设备路由记录信息
     *
     * @param deviceId deviceId
     * @return count
     */
    long deleteByDeviceId(DeviceId deviceId);

    /**
     * 根据index获取出IpRoute
     *
     * @param deviceId deviceId
     * @param index    index
     * @return IpRoute
     */
    List<IpRoute> getByIndex(DeviceId deviceId, Long index);

    /**
     * 根据ipRoute删除
     *
     * @param ipRoute ipRoute
     * @return count
     */
    long delete(IpRoute ipRoute);
}
