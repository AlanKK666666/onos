package nnnmc.seanet.overlay.service;

import nnnmc.seanet.overlay.entity.*;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.db.IDatabase;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.IndexTableId;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.store.serializers.Ip6AddressSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.nio.ByteBuffer;
import java.util.*;


import org.roaringbitmap.RoaringBitmap;
import org.roaringbitmap.buffer.ImmutableRoaringBitmap;

/**
 * Overlay业务数据存储相关接口，共业务层对数据的增删查改操作
 *
 *
 * @date 2023年3月23日
 * @author luliangwei
 *
 */
public class OverlayMongoService {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(OverlayMongoService.class);

    /**
     * 数据库操作层api
     */
    private IDatabase databaseApi;
    /**
     * index分配的起始值
     */
    private static final int BEGIN_INDEX = 0;
    private InterfaceService interfaceService;
    /**
     * 私有构造方法
     */
    private OverlayMongoService () {
    }

    /**
     * 静态内部类
     */
    private static class OverlayMongoServiceHolder {
        private static final OverlayMongoService INSTANCE = new OverlayMongoService();
    }

    /**
     * 获取该服务的实例，使用方法：
     * OverlayMongoService.instance(iDatanase)
     *
     * @param iDatabase   数据层接口
     * @return  单例
     */
    public static OverlayMongoService instance(IDatabase iDatabase, InterfaceService interfaceService ) {
        OverlayMongoServiceHolder.INSTANCE.databaseApi = iDatabase;
        OverlayMongoServiceHolder.INSTANCE.interfaceService = interfaceService;
        return OverlayMongoServiceHolder.INSTANCE;
    }


    /**
     * 将OverlayNode节点信息添加到拓扑中，添加前需要判断节点是否在拓扑中
     *
     * @param deviceId     overlay节点ID
     * @param topoId        拓扑号
     * @return              添加结果：true-成功；false-失败
     */
    public boolean addOverlayNode2Topo(DeviceId deviceId, int topoId) {
        Map<String, Object> document = new HashMap<>();
        document.put(OverlayMongoTable.OverlayNodeField.TOPO_ID, topoId);
        document.put(OverlayMongoTable.OverlayNodeField.DEVICE_ID, deviceId.toString());
        boolean ret = databaseApi.insert(OverlayMongoTable.OVERLAY_NODE, document);
        if (!ret) {
            LOGGER.error("add OverlayTopo to DB failed. deviceId={}, topoId={}", deviceId, topoId);
        }
        return ret;
    }

    /**
     * 将Overlay节点从拓扑中移除
     *
     * @param deviceId     overlay节点ID
     * @param topoId        拓扑ID
     * @return              删除结果：true-删除成功，false-删除失败
     */
    public boolean delOverlayNodeFromTopo(DeviceId deviceId, int topoId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayNodeField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayNodeField.TOPO_ID, topoId);
        long ret = databaseApi.delete(OverlayMongoTable.OVERLAY_NODE, filter);
        if (ret > 1) {
            LOGGER.warn("there are duplicate OverlayTopo in the DB. device={}, topoId={}",deviceId, topoId);
        }
        return ret == 1;
    }

    /**
     * 清空拓扑中的节点
     *
     * @param topoId        拓扑ID
     * @return              删除结果：true-删除成功，false-删除失败
     */
    public boolean delOverlayNodeFromTopo(int topoId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayNodeField.TOPO_ID, topoId);
        long ret = databaseApi.delete(OverlayMongoTable.OVERLAY_NODE, filter);
        return ret >= 0;
    }

    /**
     * 根据deviceId获取拓扑ID，即获取overlayNode所在的拓扑
     *
     * @param deviceId      设备id
     * @return              节点所在的拓扑列表
     */
    public Set<Integer> getTopoIdsByDeviceId(DeviceId deviceId) {
        Map<String, Object> filter1 = new HashMap<>();
        filter1.put(OverlayMongoTable.OverlayNodeField.DEVICE_ID, deviceId.toString());
        List<Map<String, Object>> ret1 = databaseApi.query(OverlayMongoTable.OVERLAY_NODE, filter1,
                OverlayMongoTable.OverlayNodeField.TOPO_ID);
        Set<Integer> result = new HashSet<>();
        if (Objects.nonNull(ret1) && ret1.size() > 0) {
            for (Map<String, Object> retMap : ret1) {
                int topoId = (int) retMap.get(OverlayMongoTable.OverlayNodeField.TOPO_ID);
                result.add(topoId);
            }
        }
        return result;
    }

    /**
     * 获取拓扑上的所有DeviceId列表，即获取拓扑上的所有节点
     *
     * @param topoId    拓扑ID
     * @return          属于该拓扑的所有节点
     */
    public List<DeviceId> getDeviceIdByTopoId(int topoId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayNodeField.TOPO_ID, topoId);
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_NODE, filter,
                OverlayMongoTable.OverlayNodeField.DEVICE_ID);
        List<DeviceId> result = new ArrayList<>();
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                String deviceIdStr = (String) retMap.get(OverlayMongoTable.OverlayNodeField.DEVICE_ID);
                result.add(DeviceId.deviceId(deviceIdStr));
            }
        }
        return result;
    }

    /**
     * 获取拓扑上的所有DeviceId列表，即获取拓扑上的所有节点
     *
     * @param topoId    拓扑ID
     * @return          属于该拓扑的所有节点
     */
    public Set<DeviceId> getDeviceIdSetByTopoId(int topoId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayNodeField.TOPO_ID, topoId);
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_NODE, filter,
                OverlayMongoTable.OverlayNodeField.DEVICE_ID);
        Set<DeviceId> result = new HashSet<>();
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                String deviceIdStr = (String) retMap.get(OverlayMongoTable.OverlayNodeField.DEVICE_ID);
                result.add(DeviceId.deviceId(deviceIdStr));
            }
        }
        return result;
    }
    /**
     * deviceId 在拓扑中
     * @param deviceId
     * @param topoId
     * @return true/false
     */
    public boolean deviceIdInTopo(DeviceId deviceId, int topoId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayNodeField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayNodeField.DEVICE_ID, deviceId.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_NODE, filter,
                OverlayMongoTable.OverlayNodeField.TOPO_ID);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            return true;
        }
        return false;

    }
    /**
     * 添加overlay链路
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @param na1       链路一端的节点对应的IP地址标识1
     * @param id2       链路另一端的overlay节点ID2
     * @param na2       链路另一端的节点对应的IP地址标识2
     * @return          添加结果:true-添加成功；false-添加失败
     */
    public boolean addOverlayLink(int topoId, DeviceId id1, OverlayIp na1, DeviceId id2, OverlayIp na2) {
        return addOverlayLink(topoId, id1, na1, id2, na2, OverlayLink.DEFAULT_COST);
    }

    /**
     * 添加overlay链路
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @param na1       链路一端的节点对应的IP地址标识1
     * @param id2       链路另一端的overlay节点ID2
     * @param na2       链路另一端的节点对应的IP地址标识2
     * @param cost      链路成本
     * @return          添加结果:true-添加成功；false-添加失败
     */
    public boolean addOverlayLink(int topoId, DeviceId id1, OverlayIp na1, DeviceId id2, OverlayIp na2, double cost) {
        Map<String, Object> document = new HashMap<>();
        document.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        document.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        document.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na1.toString());
        document.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id2.toString());
        document.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na2.toString());
        document.put(OverlayMongoTable.OverlayLinkField.COST, cost);
        document.put(OverlayMongoTable.OverlayLinkField.TIME_STAMP, System.currentTimeMillis());

        boolean ret = databaseApi.insert(OverlayMongoTable.OVERLAY_LINK, document);
        return ret;
    }

    /**
     * 删除overlay链路
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @param na1       链路一端的节点对应的IP地址标识1
     * @param id2       链路另一端的overlay节点ID2
     * @param na2       链路另一端的节点对应的IP地址标识2
     * @return          删除结果:true-删除成功；false-删除失败
     */
    public boolean delOverlayLink(int topoId, DeviceId id1, OverlayIp na1, DeviceId id2, OverlayIp na2) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id2.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na2.toString());
        //删除受影响的行数
        long ret = databaseApi.delete(OverlayMongoTable.OVERLAY_LINK, filter);
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id2.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na2.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na1.toString());
        ret += databaseApi.delete(OverlayMongoTable.OVERLAY_LINK, filter);
        if (ret > 1) {
            LOGGER.error("there are duplicate OverlayLink in the DB. ");
        }
        return ret == 1;
    }

    /**
     * 修改overlaylink时间戳,在device1收到回复时更新所有拓扑中device1指定ip对的时间戳（发送探测时由device1向device2发送）
     * @param id1
     * @param na1
     * @param na2
     * @param timestamp
     * @return 修改成功为true 否则false
     */
    public boolean updateOverlayLinkTimeStamp(DeviceId id1, OverlayIp na1, OverlayIp na2, long timestamp) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na2.toString());
        Map<String, Object> update = new HashMap<>();
        update.put(OverlayMongoTable.OverlayLinkField.TIME_STAMP, timestamp);
        LOGGER.debug("device1={}, ip1={}, ip2={} , timeStamp !!!!! {}. ",id1, na1, na2,timestamp);
        long ret = databaseApi.update(OverlayMongoTable.OVERLAY_LINK, filter, update);
        if (ret < 1) {
            LOGGER.error("there are no OverlayLink in the DB. device1={}, ip1={}, ip2={}",
                    id1, na1, na2);
        }
        return ret == 1;
    }

    /**
     * 根据拓扑Id获取Overlay链路列表，如果不存在则返回空列表
     *
     * @param topoId    拓扑ID
     * @return          链路列表
     */
    public List<OverlayLink> getOverlayLinkByTopoId(int topoId) {
        List<OverlayLink> links = new ArrayList<>();
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                links.add(convertMap2Link(retMap));
            }
        }
        return links;
    }

    /**
     * 拓扑是否包含overlayLink
     *
     * @param topoId    拓扑ID
     * @return          true/false
     */
    public boolean topoHasOverlayLink(int topoId) {
        List<OverlayLink> links = new ArrayList<>();
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter, OverlayMongoTable.OverlayLinkField.TOPO_ID);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            return true;
        }
        return false;
    }

    /**
     * 获取设备到下一跳ip的链路
     * @param topoId
     * @param deviceId
     * @param ip
     * @return true/false
     */
    public OverlayLink Link2NextHop(int topoId,DeviceId deviceId,OverlayIp ip) {
        Map<String, Object> filter1 = new HashMap<>();
        Map<String, Object> filter2 = new HashMap<>();
        filter1.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter1.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, deviceId.toString());
        filter1.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, ip.toString());
        List<Map<String, Object>> ret1 = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter1);
        filter2.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, deviceId.toString());
        filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, ip.toString());
        List<Map<String, Object>> ret2 = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter2);
        if (Objects.nonNull(ret1) && ret1.size() == 1){
            return convertMap2Link(ret1.get(0));
        }
        if ( Objects.nonNull(ret2) && ret2.size() == 1){
            return convertMap2Link(ret2.get(0));
        }
        return null;
    }

    /**
     * 将数据库返回的行记录转换成OverlayLink对象
     *
     * @param dbMap     数据库返回的行记录
     * @return          OverlayLink对象
     */
    private OverlayLink convertMap2Link(Map<String, Object> dbMap) {
        if (Objects.isNull(dbMap)) {
            return null;
        }
        int topoId = (int) dbMap.get(OverlayMongoTable.OverlayLinkField.TOPO_ID);
        String overlayId1 = (String) dbMap.get(OverlayMongoTable.OverlayLinkField.DEVICE_ID1);
        String na1 = (String) dbMap.get(OverlayMongoTable.OverlayLinkField.DEVICE_NA1);
        String overlayId2 = (String) dbMap.get(OverlayMongoTable.OverlayLinkField.DEVICE_ID2);
        String na2 = (String) dbMap.get(OverlayMongoTable.OverlayLinkField.DEVICE_NA2);
        Object costValue = dbMap.get(OverlayMongoTable.OverlayLinkField.COST);
        long timeStamp = (long) dbMap.get(OverlayMongoTable.OverlayLinkField.TIME_STAMP);
        OverlayLink link = new OverlayLink();
        link.setTopoId(topoId);
        link.setDeviceId1(DeviceId.deviceId(overlayId1));
        link.setDeviceNa1(new OverlayIp(na1));
        link.setDeviceId2(DeviceId.deviceId(overlayId2));
        link.setDeviceNA2(new OverlayIp(na2));
        link.setTimeStamp(timeStamp);
        if (Objects.nonNull(costValue)) {
            link.setCost(Double.parseDouble(costValue.toString()));
        }
        return link;
    }

    /**
     * 添加overlay rib路由
     *
     * @param topoId           拓扑号
     * @param deviceId         路由所在节点的ID
     * @param dstNa            路由目的地址对应的na标识
     * @param nextHopNa        下一跳地址对应的na标识
     * @return                 添加结果
     */
    public boolean addOverlayRib(int topoId, DeviceId deviceId, OverlayIp dstNa, OverlayIp nextHopNa){
        Map<String, Object> document = new HashMap<>();
        document.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        document.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        document.put(OverlayMongoTable.OverlayRouteField.DST_NA, dstNa.toString());
        document.put(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA, nextHopNa.toString());
        boolean ret = databaseApi.insert(OverlayMongoTable.OVERLAY_ROUTE, document);
        if (!ret) {
            LOGGER.error("add overlay route to DB failed. topoId={},overlayId={},dstOverlayNa={},nextHopNa={}",
                    topoId, deviceId, dstNa, nextHopNa);
        }
        return ret;
    }

    /**
     * 删除Overlay路由
     *
     * @param topoId           拓扑号
     * @param deviceId         路由所在节点的ID
     * @param dstNa            路由目的地址对应的na标识
     * @param nextHopNa        下一跳地址对应的na标识
     * @return                  删除结果：true-删除成功；false-删除失败
     */
    public boolean delOverlayRib(int topoId, DeviceId deviceId, OverlayIp dstNa, OverlayIp nextHopNa) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.DST_NA,dstNa.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA, nextHopNa.toString());
        long rows = databaseApi.delete(OverlayMongoTable.OVERLAY_ROUTE, filter);
        if (rows > 1) {
            LOGGER.error("threr are duplicate OverlayRoute in the DB.topoId={},deviceId={},dstNa={},nextHopNa={}",
                    topoId, deviceId, dstNa, nextHopNa);
        }
        return rows == 1;
    }

        /**
     * 删除Overlay路由
     *
     * @param topoId           拓扑号
     * @param deviceId         路由所在节点的ID
     * @return                  删除结果：true-删除成功；false-删除失败
     */
    public boolean delOverlayRib(int topoId, DeviceId deviceId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        long rows = databaseApi.delete(OverlayMongoTable.OVERLAY_ROUTE, filter);
        if (rows < 0) {
            LOGGER.error("OverlayRoute del failed.topoId={},deviceId={}",
                    topoId, deviceId);
        }
        return rows == 1;
    }

    /**
     * 删除一个拓扑的Overlay路由
     *
     * @param topoId           拓扑号
     * @return                  删除结果：true-删除成功；false-删除失败
     */
    public boolean delOverlayRib(int topoId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        long rows = databaseApi.delete(OverlayMongoTable.OVERLAY_ROUTE, filter);
        if (rows < 0) {
            LOGGER.error("DB del failed.topoId={}",topoId);
        }
        return rows >= 0;
    }

    /**
     * 删除所有Overlay路由
     *
     * @return                  删除结果：true-删除成功；false-删除失败
     */
    public boolean delOverlayRib() {
        Map<String, Object> filter = new HashMap<>();
        long rows = databaseApi.delete(OverlayMongoTable.OVERLAY_ROUTE, filter);
        if (rows < 0) {
            LOGGER.error("DB del failed.");
        }
        return rows >= 0;
    }

    /**
     * 根据和deviceId获取路由信息
     *
     * @param deviceId      节点ID
     * @return              路由列表
     */
    public List<OverlayRoute> getOverlayRoute(DeviceId deviceId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        List<OverlayRoute> result = new ArrayList<>();
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                result.add(convertMap2Route(retMap));
            }
        }
        return result;
    }
    public Set<OverlayRoute> getOverlayRouteSet() {
        Map<String, Object> filter = new HashMap<>();
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        Set<OverlayRoute> result = new HashSet<>();
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                result.add(convertMap2Route(retMap));
            }
        }
        return result;
    }
    /**
     * 根据拓扑ID和deviceId获取路由信息
     *
     * @param topoId        拓扑号
     * @param deviceId     overlay节点ID
     * @return              路由列表
     */
    public boolean deviceHasOverlayRoutes(int topoId, DeviceId deviceId) {
        Map<String, Object> filter = new HashMap<>();
        LOGGER.info("topoId={}, deviceiId {}",topoId,deviceId.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter,OverlayMongoTable.OverlayRouteField.TOPO_ID);

        if (Objects.nonNull(ret) && ret.size() > 0) {
            return true;
        }
        return false;
    }

        /**
     * 根据拓扑ID和deviceId获取路由信息
     *
     * @param topoId        拓扑号
     * @param deviceId     overlay节点ID
     * @return              路由列表
     */
    public List<OverlayRoute> getOverlayRoute(int topoId, DeviceId deviceId) {
        Map<String, Object> filter = new HashMap<>();
        LOGGER.info("topoId={}, deviceiId {}",topoId,deviceId.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        List<OverlayRoute> result = new ArrayList<>();
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                result.add(convertMap2Route(retMap));
                LOGGER.info("route get.topoId={}",topoId);
            }
        }
        return result;
    }

    /**
     * 获取带有overlayIp的路由
     * @param topoId
     * @param overlayIp
     * @return
     */
    public List<OverlayRoute> getOverlayRoute(int topoId, OverlayIp overlayIp) {
        Map<String, Object> filter = new HashMap<>();
        LOGGER.info("topoId={}, overlayIp {}",topoId,overlayIp.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA, overlayIp.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        List<OverlayRoute> result = new ArrayList<>();
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                result.add(convertMap2Route(retMap));
                LOGGER.info("route get.topoId={}",topoId);
            }
        }

        filter.remove(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA);
        filter.put(OverlayMongoTable.OverlayRouteField.DST_NA, overlayIp.toString());
        ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                String dstOverlayNa = (String) retMap.get(OverlayMongoTable.OverlayRouteField.DST_NA);
                String nexHopNa = (String) retMap.get(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA);
                if(dstOverlayNa.equals(nexHopNa)){
                    continue;
                }
                result.add(convertMap2Route(retMap));
                LOGGER.info("route get.topoId={}",topoId);
            }
        }
        return result;
    }

    /**
     * get overlay route info
     *
     * @param topoId            topoId
     * @param deviceId         overlay node ID
     * @param dstNa             destination overlay Node IP flag
     * @param nextHopNa          next hop overlay Node IP flag
     * @return                  overlay route info or null if not exists.
     */
    public OverlayRoute getOverlayRoute(int topoId,  DeviceId deviceId, OverlayIp dstNa, OverlayIp nextHopNa) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.DST_NA, dstNa.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA, nextHopNa.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        if (Objects.isNull(ret) || ret.size() == 0) {
            return null;
        }
        if (ret.size() > 1) {
            LOGGER.error("OverlayRoute in the BD maybe exists duplicate row. topoId={}, overlayId={}, dstOverlayNa={}, nextHopNa={}",
                    topoId, deviceId, dstNa, nextHopNa);
        }
        return convertMap2Route(ret.get(0));
    }

    /**
     * get overlay route with same dstNa
     *
     * @param topoId            topoId
     * @param deviceId         overlay node ID
     * @param dstNa             destination overlay Node IP flag
     * @return                  overlay route info or null if not exists.
     */
    public OverlayRoute getOverlayRoute(int topoId,  DeviceId deviceId, OverlayIp dstNa) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.DST_NA, dstNa.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        if (Objects.isNull(ret) || ret.size() == 0) {
            return null;
        }
        if (ret.size() > 1) {
            LOGGER.error("OverlayRoute in the BD maybe exists duplicate row. topoId={}, overlayId={}, dstOverlayNa={}",
                    topoId, deviceId, dstNa);
        }
        return convertMap2Route(ret.get(0));
    }

    /**
     * get overlay route with same nextHop
     *
     * @param topoId            topoId
     * @param deviceId         overlay node ID
     * @param nextHop             destination overlay Node IP flag
     * @return                  overlay route info or null if not exists.
     */
    public List<OverlayRoute> getRoutes2NextHop(int topoId,  DeviceId deviceId, OverlayIp nextHop) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA, nextHop.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        List<OverlayRoute> result = new ArrayList<>();
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                result.add(convertMap2Route(retMap));
            }
        }
        return result;
    }

    /**
     * 将数据库行记录转换成路由对象
     *
     * @param routeMap      数据库行记录
     * @return              OverlayRoute对象
     */
    private OverlayRoute convertMap2Route(Map<String, Object> routeMap) {
        int topoId = (int) routeMap.get(OverlayMongoTable.OverlayRouteField.TOPO_ID);
        String deviceId = (String) routeMap.get(OverlayMongoTable.OverlayRouteField.DEVICE_ID);
        String dstOverlayNa = (String) routeMap.get(OverlayMongoTable.OverlayRouteField.DST_NA);
        String nexHopNa = (String) routeMap.get(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA);
        OverlayRoute route = new OverlayRoute(topoId,
                DeviceId.deviceId(deviceId),
                new OverlayIp(dstOverlayNa),
                new OverlayIp(nexHopNa));
        return route;
    }


    /**
     * 根据deviceId和拓扑ID删除链路，deviceId匹配链路的两端
     *
     * @param deviceId     链路任意一端deviceId
     * @param topoId        拓扑ID
     * @return              删除结果：true-删除成功；false-删除失败
     */
    public boolean delOverlayLink(DeviceId deviceId, int topoId) {
        Map<String, Object> filter1 = new HashMap<>();
        filter1.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, deviceId.toString());
        filter1.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        long delId1Rows = databaseApi.delete(OverlayMongoTable.OVERLAY_LINK, filter1);
        Map<String, Object> filter2 = new HashMap<>();
        filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, deviceId.toString());
        filter2.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        long delId2Rows = databaseApi.delete(OverlayMongoTable.OVERLAY_LINK, filter2);
        LOGGER.info("del overlay link.deviceId={}, topoId={},delId1Rows={},delId2Rows={}", deviceId,topoId,
                delId1Rows, delId2Rows);
        return  (delId1Rows >= 0) && (delId2Rows >= 0);
    }

    /**
     * 根据拓扑ID删除链路
     *
     * @param topoId        拓扑ID
     * @return              删除结果：true-删除成功；false-删除失败
     */
    public boolean delOverlayLink(int topoId) {
        Map<String, Object> filter1 = new HashMap<>();
        filter1.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        long delId1Rows = databaseApi.delete(OverlayMongoTable.OVERLAY_LINK, filter1);
        LOGGER.info("del overlay link.topoId={},delId1Rows={}",topoId,
                delId1Rows);
        return  (delId1Rows >= 0) ;
    }

    /**
     * 删除所有链路
     *
     * @return              删除结果：true-删除成功；false-删除失败
     */
    public boolean delOverlayLink() {
        Map<String, Object> filter1 = new HashMap<>();
        long delId1Rows = databaseApi.delete(OverlayMongoTable.OVERLAY_LINK, filter1);
        LOGGER.info("del overlay link.delId1Rows={}",
                delId1Rows);
        return  (delId1Rows >= 0) ;
    }

    /**
     * 根据deviceId删除链路，deviceId匹配链路的任意一端
     *
     * @param deviceId     链路任意一端的deviceId
     * @return              true-delete success;false-delete failed
     */
    public boolean delOverlayLinkByDeviceId(DeviceId deviceId) {
        Map<String, List<Object>> condition = new HashMap<>();
        List<Object> values = new ArrayList<>();
        values.add(deviceId.toString());
        condition.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, values);
        condition.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, values);
        long rows = databaseApi.batchDeleteByOrCondition(OverlayMongoTable.OVERLAY_LINK, condition);
        return rows >= 0;
    }

    /**
     * 根据deviceNa删除链路，deviceNa匹配链路的任意一端
     *
     * @param deviceNa     链路任意一端的deviceNa
     * @return              删除结果：true-删除成功；false-删除失败
     */
    public boolean delOverlayLinkByOverlayNa(OverlayIp deviceNa) {
        Map<String, List<Object>> condition = new HashMap<>();
        List<Object> values = new ArrayList<>();
        values.add(deviceNa.toString());
        condition.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, values);
        condition.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, values);
        long delRows = databaseApi.batchDeleteByOrCondition(OverlayMongoTable.OVERLAY_LINK, condition);
        return delRows >= 0;
    }

    /**
     * 根据拓扑号获取路由列表
     *
     * @param topoId    拓扑号
     * @return          路由列表
     */
    public List<OverlayRoute> getOverlayRouteByTopoId(int topoId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        List<OverlayRoute> routes = new ArrayList<>();
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                routes.add(convertMap2Route(retMap));
            }
        }
        return routes;
    }
    /**
     * 该拓扑号是否有路由
     *
     * @param topoId    拓扑号
     * @return          true/false
     */
    public boolean topoHasOverlayRoute(int topoId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        List<OverlayRoute> routes = new ArrayList<>();
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter, OverlayMongoTable.OverlayRouteField.TOPO_ID);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            return true;
        }
        return false;
    }

    /**
     * 是否有路由使用该link
     *
     * @param topoId    拓扑号
     * @return          true/false
     */
    public boolean linkHasOverlayRoute(int topoId, String id1, String ip1, String id2, String ip2) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayRouteField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, id1);
        filter.put(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA, ip2);
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter,OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            return true;
        }
        filter.put(OverlayMongoTable.OverlayRouteField.DEVICE_ID, id2);
        filter.put(OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA, ip1);
        ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, filter,OverlayMongoTable.OverlayRouteField.NEXT_HOP_NA);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            return true;
        }
        return false;
    }

    /**
     * 获取拓扑链路
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @param na1       链路一端的节点对应的IP地址标识1
     * @param id2       链路另一端的overlay节点ID2
     * @param na2       链路另一端的节点对应的IP地址标识2
     * @return
     */
    public OverlayLink getOverlayLink (int topoId, DeviceId id1, OverlayIp na1, DeviceId id2, OverlayIp na2) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id2.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na2.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);

        if (Objects.isNull(ret) || ret.size() == 0) {
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id2.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na2.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id1.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na1.toString());

            ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);
        }

        if (Objects.nonNull(ret) && ret.size() == 1) {
            return convertMap2Link(ret.get(0));
        } else if (Objects.nonNull(ret) && ret.size() > 1) {
            LOGGER.error("there are duplicate OverlayLink in the DB. topoId={}, id1={}, na1={}, id2={},na2={}",
                    topoId, id1, na1, id2, na2);
        }
        return null;
    }
    /**
     * 检查link是否与已配置link冲突（device1的IP1不能同时与device2的两个ip建link）
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @param na1       链路一端的节点对应的IP地址标识1
     * @param id2       链路另一端的overlay节点ID2
     * @param na2       链路另一端的节点对应的IP地址标识2
     * @return link存在或冲突返回true否则false
     */
    public boolean linkClashCheck (int topoId, DeviceId id1, OverlayIp na1, DeviceId id2, OverlayIp na2) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id2.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);

        if (Objects.isNull(ret) || ret.size() == 0) {
            filter.clear();
            filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id2.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na2.toString());

            ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);
        }else{
            return true;
        }

        if (Objects.isNull(ret) || ret.size() == 0) {
            filter.clear();
            filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id2.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na2.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id1.toString());

            ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);
        }else{
            return true;
        }

        if (Objects.isNull(ret) || ret.size() == 0) {
            filter.clear();
            filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id2.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id1.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na1.toString());

            ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);
        }else{
            return true;
        }

        if(Objects.isNull(ret) || ret.size() == 0) {
            return false;
        } else{
            return true;
        }
    }
    /**
     * 获取拓扑链路
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @param na1       链路一端的节点对应的IP地址标识1
     * @param na2       链路另一端的节点对应的IP地址标识2
     * @return link或null
     */
    public OverlayLink getOverlayLink (int topoId, DeviceId id1, OverlayIp na1, OverlayIp na2) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na2.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);

        if (Objects.isNull(ret) || ret.size() == 0) {
            Map<String, Object> filter2 = new HashMap<>();
            filter2.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
            filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id1.toString());
            filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na1.toString());
            filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na2.toString());

            ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter2);
        }

        if (Objects.nonNull(ret) && ret.size() == 1) {
            return convertMap2Link(ret.get(0));
        } else if (Objects.nonNull(ret) && ret.size() > 1) {
            LOGGER.error("there are duplicate OverlayLink in the DB. topoId={}, id1={}, na1={},na2={}",
                    topoId, id1, na1, na2);
        }
        return null;
    }

    /**
     * 获取拓扑链路
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @param na1       链路一端的节点对应的IP地址标识1
     * @return link或null
     */
    public Set<OverlayIp>  getNextHops (int topoId, DeviceId id1, OverlayIp na1) {
        Map<String, Object> filter = new HashMap<>();
        Set<OverlayIp> result = new HashSet<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, na1.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);

        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                result.add(new OverlayIp((String) retMap.get(OverlayMongoTable.OverlayLinkField.DEVICE_NA2)));
            }
        }

        Map<String, Object> filter2 = new HashMap<>();
        filter2.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id1.toString());
        filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, na1.toString());
        ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter2);

        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                result.add(new OverlayIp((String) retMap.get(OverlayMongoTable.OverlayLinkField.DEVICE_NA1)));
            }
        }

        return result;
    }
    /**
     * 获取拓扑链路
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @param nextHop   下一跳overlayIp
     * @return link或null
     */
    public OverlayLink getOverlayLink2NextHop (int topoId, DeviceId id1, OverlayIp nextHop) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA2, nextHop.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter);

        if (Objects.isNull(ret) || ret.size() == 0) {
            Map<String, Object> filter2 = new HashMap<>();
            filter2.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
            filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id1.toString());
            filter2.put(OverlayMongoTable.OverlayLinkField.DEVICE_NA1, nextHop.toString());

            ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter2);
        }

        if (Objects.nonNull(ret) && ret.size() == 1) {
            return convertMap2Link(ret.get(0));
        } else if (Objects.nonNull(ret) && ret.size() > 1) {
            LOGGER.error("there are duplicate OverlayLink in the DB. topoId={}, id={}, nextHop={}",
                    topoId, id1, nextHop);
        }
        return null;
    }

    /**
     * 获取拓扑链路
     *
     * @param topoId    拓扑号
     * @param id1       链路一端的overlay节点ID1
     * @return link或null
     */
    public boolean deviceHasOverlayLinkInTopo (int topoId, DeviceId id1) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayLinkField.TOPO_ID, topoId);
        filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter, OverlayMongoTable.OverlayLinkField.TOPO_ID);

        if (Objects.isNull(ret) || ret.size() == 0) {
            filter.remove(OverlayMongoTable.OverlayLinkField.DEVICE_ID1, id1.toString());
            filter.put(OverlayMongoTable.OverlayLinkField.DEVICE_ID2, id1.toString());

            ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, filter, OverlayMongoTable.OverlayLinkField.TOPO_ID);
        }

        if (Objects.nonNull(ret) && ret.size() > 0) {
            return true;
        }
        return false;
    }
    /**
     * 获取所有overlayLink
     *
     * @return  返回所有Link，如果不存在返回空列表
     */
    public Set<OverlayLink> getOverlayLink() {
        Set<OverlayLink> result = new HashSet<>();
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, new HashMap<>());
        if (Objects.nonNull(ret) && ret.size() > 0) {
            for (Map<String, Object> retMap : ret) {
                result.add(convertMap2Link(retMap));
            }
        }
        return result;
    }

    /**
     * 获取所有拓扑集合
     *
     * @return  topo集合
     */
    public Set<Integer> getTopoSet() {
        List<Map<String, Object>> ret1 = databaseApi.query(OverlayMongoTable.OVERLAY_NODE, new HashMap<>(),
                OverlayMongoTable.OverlayNodeField.TOPO_ID);
        List<Map<String, Object>> ret2 = databaseApi.query(OverlayMongoTable.OVERLAY_LINK, new HashMap<>(),
                OverlayMongoTable.OverlayLinkField.TOPO_ID);
        Set<Integer> topoSet = new HashSet<>();
        if (Objects.nonNull(ret1) && ret1.size() > 0) {
            for (Map<String, Object> retMap : ret1) {
                int topoId = (int) retMap.get(OverlayMongoTable.OverlayNodeField.TOPO_ID);
                topoSet.add(topoId);
            }
        }
        if (Objects.nonNull(ret2) && ret2.size() > 0) {
            for (Map<String, Object> retMap : ret2) {
                int topoId = (int) retMap.get(OverlayMongoTable.OverlayNodeField.TOPO_ID);
                topoSet.add(topoId);
            }
        }
        return topoSet;
    }

//    /**
//     * 获取overlayRoute表中的所有拓扑Id，不去重
//     *
//     * @return  overlay route表中的所有拓扑Id
//     */
//    public List<Integer> getOverlayRouteTopoIds() {
//        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_ROUTE, new HashMap<>(),
//                OverlayMongoTable.OverlayRouteField.TOPO_ID);
//        List<Integer> topoIds = new ArrayList<>();
//        if (Objects.nonNull(ret) && ret.size() > 0) {
//            for (Map<String, Object> retMap : ret) {
//                int topoId = (int) retMap.get(OverlayMongoTable.OverlayRouteField.TOPO_ID);
//                topoIds.add(topoId);
//            }
//        }
//        return topoIds;
//    }

    /**
     * 添加overlay flow index(更新used times时不调用该方法)
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @param underlayIp    IP地址
     * @param index         索引
     * @return              添加结果
     */
    public boolean addOverlayFlowIndex(DeviceId deviceId, int tableId, OverlayIp underlayIp, int index) {
        Map<String, Object> document = new HashMap<>();
        document.put(OverlayMongoTable.OverlayFlowIndexField.DEVICE_ID, deviceId.toString());
        document.put(OverlayMongoTable.OverlayFlowIndexField.TABLE_ID, tableId);
        document.put(OverlayMongoTable.OverlayFlowIndexField.UNDERLAY_IP, underlayIp.toString());
        document.put(OverlayMongoTable.OverlayFlowIndexField.INDEX, index);
        document.put(OverlayMongoTable.OverlayFlowIndexField.USE_TIMES, 0);
        boolean ret = databaseApi.insert(OverlayMongoTable.OVERLAY_FLOW_INDEX, document);
        if (!ret) {
            LOGGER.error("add OverlayFlowIndex to DB failed. deviceId={}, tableId={}, underlayIp={}, index={}",
                    deviceId.toString(), tableId, underlayIp.toString(), index);
        }
        return ret;
    }

    /**
     * 获取overlay flow的index
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @param underlayIp    ip地址
     * @return              返回OverlayFlowIndex,获取失败时返回负数
     */
    public int[] getOverlayFlowIndex(DeviceId deviceId, int tableId, OverlayIp underlayIp) {
        int[] res= {-1,-1};
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayFlowIndexField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayFlowIndexField.TABLE_ID, tableId);
        filter.put(OverlayMongoTable.OverlayFlowIndexField.UNDERLAY_IP, underlayIp.toString());
        List<Map<String, Object>> ret = databaseApi.query(OverlayMongoTable.OVERLAY_FLOW_INDEX, filter);
        if (Objects.nonNull(ret) && ret.size() > 0) {
            res[0] = ((Number)ret.get(0).get(OverlayMongoTable.OverlayFlowIndexField.INDEX)).intValue();
            res[1] = ((Number)ret.get(0).get(OverlayMongoTable.OverlayFlowIndexField.USE_TIMES)).intValue();
        }
        return res;
    }

    /**
     * 删除该设备所有index
     * @param deviceId
     * @return
     */
    public boolean delOverlayFlowIndex(DeviceId deviceId) {
        Map<String, Object> filter1 = new HashMap<>();
        filter1.put(OverlayMongoTable.OverlayFlowIndexField.DEVICE_ID, deviceId.toString());
        long delId1Rows = databaseApi.delete(OverlayMongoTable.OVERLAY_FLOW_INDEX, filter1);
        LOGGER.info("del overlay index.device={},delId1Rows={}",deviceId,
                delId1Rows);
        return  (delId1Rows >= 0) ;
    }

        /**
     * 删除该设备对应table和ip的index
     * @param deviceId
     * @return
     */
    public boolean delOverlayFlowIndex(DeviceId deviceId, int tableId, OverlayIp underlayIp, int index) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayFlowIndexField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayFlowIndexField.TABLE_ID, tableId);
        filter.put(OverlayMongoTable.OverlayFlowIndexField.UNDERLAY_IP, underlayIp.toString());
        long delId1Rows = databaseApi.delete(OverlayMongoTable.OVERLAY_FLOW_INDEX, filter);
        removeIndex(deviceId,tableId,index);
        LOGGER.info("del overlay index.device={},delId1Rows={}",deviceId,
                delId1Rows);
        return  (delId1Rows >= 0) ;
    }


    /**
     * 修改index used times
     * @param deviceId
     * @param tableId
     * @param underlayIp
     * @param index
     * @param used_times
     * @return 修改成功或失败
     */
    public boolean updateIndexUsedTimes(DeviceId deviceId, int tableId, OverlayIp underlayIp, int index, long used_times) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayFlowIndexField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayFlowIndexField.TABLE_ID, tableId);
        filter.put(OverlayMongoTable.OverlayFlowIndexField.UNDERLAY_IP, underlayIp.toString());
        filter.put(OverlayMongoTable.OverlayFlowIndexField.INDEX, index);
        Map<String, Object> update = new HashMap<>();
        update.put(OverlayMongoTable.OverlayFlowIndexField.USE_TIMES, used_times);
        long ret = databaseApi.update(OverlayMongoTable.OVERLAY_FLOW_INDEX, filter, update);
        if (ret < 1) {
            LOGGER.error("there are no OverlayIndex in the DB. device1={},tableId={}, ip={}, index={}",
                    deviceId, tableId, underlayIp, index);
        }
        return ret == 1;
    }


    /**
     * =============================index相关接口=======================================
     */

    /**
     * 获取下一个可用的Index
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @return  可用的Index值
     */
    public long getNextAvaliableIndex(DeviceId deviceId, int tableId) {
        byte[] data = queryIndexBitmap(deviceId, tableId);
        RoaringBitmap bitmap;
        if (Objects.nonNull(data)) {
            bitmap = new RoaringBitmap(new ImmutableRoaringBitmap(ByteBuffer.wrap(data)));
        } else {
            bitmap = new RoaringBitmap();
        }
        // 分配
        long avaliableNextIndex = bitmap.nextAbsentValue(BEGIN_INDEX);
        bitmap.add((int) avaliableNextIndex);
        // bitmap序列化之后存储到数据库
        int size = bitmap.serializedSizeInBytes();
        ByteBuffer buffer = ByteBuffer.allocate(size);
        bitmap.serialize(buffer);
        if (Objects.nonNull(data)) {
            updateIndexBitmap(deviceId, tableId, buffer.array());
        } else {
            addIndexBitmap(deviceId, tableId, buffer.array());
        }
        return avaliableNextIndex;
    }

    /**
     * 处理表项被删除，回收Index
     *
     * @param entry 被删除的表项
     */
    public void removeIndex(DeviceId deviceId, int tableId, int index) {
        LOGGER.info("recycling index, deviceId={}, tableId={}, flowId={}",
                deviceId.toString(), tableId, index);
        byte[] data = queryIndexBitmap(deviceId, tableId);
        if (Objects.nonNull(data)) {
            RoaringBitmap bitmap = new RoaringBitmap(new ImmutableRoaringBitmap(ByteBuffer.wrap(data)));
            bitmap.remove(index);
            int size = bitmap.serializedSizeInBytes();
            ByteBuffer buffer = ByteBuffer.allocate(size);
            bitmap.serialize(buffer);
            updateIndexBitmap(deviceId, tableId, buffer.array());
        }
    }

    /**
     * 设备离线后清除之前分配的所有Index
     *
     * @param deviceId  离线的设备ID
     */
    public void purgeDeviceTableIndex(DeviceId deviceId) {
        deleteIndexBitmap(deviceId);
    }

    /**
     * 根据设备ID删除分配Index的bitmap
     *
     * @param deviceId  设备ID
     */
    private void deleteIndexBitmap(DeviceId deviceId) {
        Map<String,Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayTableIndexField.DEVICE_ID, deviceId.toString());
        long ret = databaseApi.delete(OverlayMongoTable.OVERLAY_TABLE_INDEX, filter);
        if (ret > 1) {
            LOGGER.error("delete flow table index with bitmap failed, deviceId={}", deviceId);
        }
    }


    /**
     * 查询数据库中对应的bitmap
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @return  bitmap数据
     */
    private byte[] queryIndexBitmap (DeviceId deviceId, int tableId) {
        Map<String,Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayTableIndexField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayTableIndexField.TABLE_ID, tableId);
        List<Map<String, Object>> data = databaseApi.query(OverlayMongoTable.OVERLAY_TABLE_INDEX, filter);
        if (CollectionUtils.isNotEmpty(data)) {
            String base64 = (String) data.get(0).get(OverlayMongoTable.OverlayTableIndexField.TABLE_FIELD_BITMAP);
            return Base64.getDecoder().decode(base64);
        }
        return null;
    }

    /**
     * 更新bitmap内容
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @param bitMapData    bitmap数据
     */
    private void updateIndexBitmap(DeviceId deviceId, int tableId, byte[] bitMapData) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayTableIndexField.DEVICE_ID, deviceId.toString());
        filter.put(OverlayMongoTable.OverlayTableIndexField.TABLE_ID, tableId);
        Map<String, Object> update = new HashMap<>();
        update.put(OverlayMongoTable.OverlayTableIndexField.TABLE_FIELD_BITMAP, Base64.getEncoder().encodeToString(bitMapData));
        long rows = databaseApi.update(OverlayMongoTable.OVERLAY_TABLE_INDEX, filter, update);
        if (rows <= 0) {
            LOGGER.error("update new allcate liner table index failed.");
        }
    }

    /**
     * 新增bitmap信息
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @param bitMapData    bitmap数据
     */
    private void addIndexBitmap(DeviceId deviceId, int tableId, byte[] bitMapData) {
        Map<String, Object> document = new HashMap<>();
        document.put(OverlayMongoTable.OverlayTableIndexField.DEVICE_ID, deviceId.toString());
        document.put(OverlayMongoTable.OverlayTableIndexField.TABLE_ID, tableId);
        document.put(OverlayMongoTable.OverlayTableIndexField.TABLE_FIELD_BITMAP, Base64.getEncoder().encodeToString(bitMapData));
        boolean ret = databaseApi.insert(OverlayMongoTable.OVERLAY_TABLE_INDEX, document);
        if (!ret) {
            LOGGER.error("add index bitmap failed, deviceId={}, tableId={}", deviceId, tableId);
        }
    }

        /**
     * 初始化index used times
     */
    public void initIndexUsedTimes() {
        Map<String, Object> filter = new HashMap<>();
        Map<String, Object> update = new HashMap<>();
        update.put(OverlayMongoTable.OverlayFlowIndexField.USE_TIMES, 0);
        long ret = databaseApi.update(OverlayMongoTable.OVERLAY_FLOW_INDEX, filter, update);
    }
    /**
     * 初始化设备的index used times
     */
    public void initIndexUsedTimes(DeviceId deviceId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(OverlayMongoTable.OverlayFlowIndexField.DEVICE_ID, deviceId.toString());
        Map<String, Object> update = new HashMap<>();
        update.put(OverlayMongoTable.OverlayFlowIndexField.USE_TIMES, 0);
        long ret = databaseApi.update(OverlayMongoTable.OVERLAY_FLOW_INDEX, filter, update);
    }

    /**config checking*/

    /**
     * 
     * @param deviceId
     * @param topoId
     * @return 1节点不存在，2存在路由配置，3存在link配置，0可以删除
     */
    public int cantDelNode(DeviceId deviceId, int topoId){
        if(!deviceIdInTopo(deviceId, topoId)){
            return 1;
        }
        if(deviceHasOverlayRoutes(topoId, deviceId)){
			return 2;
		}
		if(deviceHasOverlayLinkInTopo(topoId, deviceId)){
			return 3;
		}
        return 0;
    }
        /**
     * 
     * @param topoId
     * @return 1存在路由配置，2存在link配置，0可以删除
     */
    public int cantDelNode(int topoId){
        if(topoHasOverlayRoute(topoId)){
            return 1;
        }
		if(topoHasOverlayLink(topoId)){
			return 2;
		}
        return 0;
    }
    /**
     * 
     * @param deviceId1
     * @param ip1
     * @param deviceId2
     * @param ip2
     * @param topologyId
     * @return 0可以删除，1存在路由配置
     */
    public int cantDelLink(String deviceId1, String ip1, String deviceId2, String ip2, int topologyId){
        if(linkHasOverlayRoute(topologyId,deviceId1,ip1,deviceId2,ip2)){
			return 1;
		}

		return 0;
    }
    /**
     * 
     * @param topologyId
     * @return 0可以删除，1存在路由配置
     */
    public int cantDelLink(int topologyId){
        if(topoHasOverlayRoute(topologyId)){
			return 1;
		}

		return 0;
    }
    /**
     * 
     * @param topologyId
     * @param id
     * @param dstIp
     * @param nextIp
     * @return 0可以删除，1路由不存在
     */
    public int cantDelRoute(int topologyId, DeviceId id, OverlayIp dstIp, OverlayIp nextIp){
        OverlayRoute oRoute = getOverlayRoute(topologyId, id, dstIp, nextIp);
		if(oRoute == null) {
			return 1;
		}
        return 0;
    }
    /**
     * 
     * @return 0可以添加，1link存在或冲突，2id1不在拓扑，3id2不在拓扑，4na1不在id1上，5na2不在id2上
     */
    public int cantAddLink(DeviceId id1, OverlayIp na1, DeviceId id2, OverlayIp na2, int topologyId, double cost){
        if(linkClashCheck(topologyId, id1, na1, id2, na2)) {
			return 1;
		}

		if(!deviceIdInTopo(id1, topologyId)){
			return 2;
		}
		if(!deviceIdInTopo(id2, topologyId)){
			return 3;
		}
		if(!ipInDevice(na1,id1)){
			return 4;
		}
		if(!ipInDevice(na2,id2)){
			return 5;
		}
        return 0;
    }
    /**
     * 
     * @param topologyId
     * @param id
     * @param dstIp
     * @return 0可以添加，1存在相同dstIp路由，2节点不在该拓扑中，3没有到达下一跳的link
     */
    public int cantAddRoute(int topologyId, DeviceId id, OverlayIp dstIp, OverlayIp nextIp){
        OverlayRoute storeRoute = getOverlayRoute(topologyId, id, dstIp);
		if (storeRoute != null) {
			return 1;
		}
		/**
		 * 需要拓扑中存在节点和link
		 */
		if(!deviceIdInTopo(id,topologyId)){
			return 2;
		}
		if(null == Link2NextHop(topologyId,id,nextIp)){
			return 3;
		}
        return 0;
    }
    /**
     * 
     * @param deviceId
     * @param topoId
     * @return 1节点存在，0可以添加
     */
    public int cantAddNode(DeviceId deviceId, int topoId){
        if(deviceIdInTopo(deviceId, topoId)){
            return 1;
        }
        return 0;
    }

    	/**
	 * 检查ip是否在device的interface上
	 * @param ip IP地址
	 * @param deviceId 设备id
	 * @return ip在device的interface上返回true 否则返回false
	 */
	public boolean ipInDevice(OverlayIp ip, DeviceId deviceId){
		if(ip.isIpv6Id()){
			return true;
		}
		return !(interfaceService.getInterfacesByIp(ip.toIpv6()).
					stream().
					filter(intf -> intf.connectPoint().deviceId().equals(deviceId)).
					findFirst().isEmpty());
	}
}

