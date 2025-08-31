package nnnmc.seanet.controller.iproute.dao.impl;

import nnnmc.seanet.controller.iproute.bean.IpRoute;
import nnnmc.seanet.controller.iproute.dao.DeviceRouteTableDao;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.onosproject.net.HostId;
import org.onosproject.net.flow.FlowTableIndexService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/11/13 17:00
 * DeviceRouteTableDAO<br>
 * 与host、lpm、neighbour相关的数据库查询DAO
 */
@Component(immediate = true)
public class DeviceRouteTableDaoImpl implements DeviceRouteTableDao {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase iDatabase;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected FlowTableIndexService flowTableIndexService;
    /**
     * collectionName,tableName
     */
    private final String collectionName = "route_forward_table";

    /**
     * 根据记录信息获取出索引值<br>
     * 根据下一跳的mac地址和设备ID获取
     *
     * @param ipRoute ipRoute
     * @return 索引值
     */
    @Override
    public Integer getNeighbourIndex(IpRoute ipRoute) {
        if (ipRoute == null || ipRoute.getNextHopHostId() == null) {
            log.warn("ipRoute or nextHopHostId is null,ipRoute={}", ipRoute);
            return null;
        }
        //根据设备ID、nextHopMac、vlan获取出index
        List<Map<String, Object>> list = iDatabase.query(collectionName, ipRoute.deviceNextHopHostIdMap());
        Map<String, Object> map = list.stream().findFirst().orElse(null);
        IpRoute ipRouteResult = IpRoute.valueOf(map);
        if (ipRouteResult == null) {
            return null;
        }
        return ipRouteResult.getNeighborIndex();
    }

    /**
     * newNeighbourIndex
     *
     * @param deviceId deviceId
     * @param tableId  tableId
     * @return 获取一个新的索引值
     */
    @Override
    public Integer newNeighbourIndex(DeviceId deviceId, int tableId) {
        return Math.toIntExact(flowTableIndexService.getNextAvaliableIndex(deviceId, tableId));
    }

//    /**
//     * 根据IP前缀获取出已下发的host列表
//     *
//     * @param deviceId deviceId
//     * @param prefix   prefix
//     * @return List<IpAddress>
//     */
//    @Override
//    public List<IpAddress> getHostList(DeviceId deviceId, IpPrefix prefix) {
//        //从北向接口查询，用flowMetaData查询出匹配域的信息
//        return new ArrayList<>();
//    }

//    @Override
//    public List<IpAddress> getHostList(DeviceId deviceId, IpAddress nextHopIp) {
//        return new ArrayList<>();
//    }

    @Override
    public void addNeighbourIndex(IpRoute ipRoute) {
        iDatabase.insert(collectionName, ipRoute.toMap());
    }

    @Override
    public IpRoute getByHost(DeviceId deviceId, IpAddress hostIp) {
        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(deviceId);
        ipRoute.setHostIpAddr(hostIp);
        List<Map<String, Object>> mapList = iDatabase.query(collectionName, ipRoute.deviceNextHopAddrMap());
        if (CollectionUtils.isNotEmpty(mapList)) {
            if (mapList.size() > 1) {
                log.warn("more than 1 record,hostIp={} deviceId={} size={}", hostIp, deviceId, mapList.size());
            }
            Map<String, Object> map = mapList.get(0);
            return IpRoute.valueOf(map);
        }
        return null;
    }

    @Override
    public IpRoute getByHostId(DeviceId deviceId, HostId hostId) {
        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(deviceId);
        ipRoute.setNextHopHostId(hostId);
        List<Map<String, Object>> mapList = iDatabase.query(collectionName, ipRoute.deviceNextHopHostIdMap());
        if (CollectionUtils.isNotEmpty(mapList)) {
            if (mapList.size() > 1) {
                log.warn("more than 1 record,hostId={} deviceId={} size={}", hostId, deviceId, mapList.size());
            }
            Map<String, Object> map = mapList.get(0);
            return IpRoute.valueOf(map);
        }
        return null;
    }

    @Override
    public long deleteByDeviceId(DeviceId deviceId) {
        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(deviceId);
        long count = iDatabase.delete(collectionName, ipRoute.deviceMap());
        log.info("deleteByDeviceId={},count={}", deviceId, count);
        return count;
    }

    @Override
    public List<IpRoute> getByIndex(DeviceId deviceId, Long index) {
        List<IpRoute> ipRoutes = new ArrayList<>();
        IpRoute ipRoute = new IpRoute();
        ipRoute.setDeviceId(deviceId);
        ipRoute.setNeighborIndex(Math.toIntExact(index));
        List<Map<String, Object>> mapList = iDatabase.query(collectionName, ipRoute.deviceNeighborIndexMap());
        if (CollectionUtils.isNotEmpty(mapList)) {
            mapList.forEach(item -> ipRoutes.add(IpRoute.valueOf(item)));
        }
        return ipRoutes;
    }

    @Override
    public long delete(IpRoute ipRoute) {
        if (ipRoute == null) {
            return 0;
        }
        log.info("delete ipRoute={}", ipRoute);
        return iDatabase.delete(collectionName, ipRoute.deviceNextHopHostIdMap());
    }
}
