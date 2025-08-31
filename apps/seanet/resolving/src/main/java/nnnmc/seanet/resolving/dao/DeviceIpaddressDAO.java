package nnnmc.seanet.resolving.dao;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

/**
 * @author puhaiyang
 * @since 2022/12/6 10:43
 * 设备相关地址存储dao
 */
public class DeviceIpaddressDAO {
    private static final Logger log = LoggerFactory.getLogger(DeviceIpaddressDAO.class);
    /**
     * 使用缓存map来进行数据存储，以避免无效数据过多，造成OOM
     */
    private static final Cache<DeviceId, List<IpAddress>> DEVICE_NEXTHOP_LIST_MAP = CacheBuilder.newBuilder()
            .maximumSize(1_0000)
            .expireAfterAccess(30, TimeUnit.MINUTES)
            .build();

    /**
     * 保存临时数据,处理more情况的。
     */
    private static final Cache<String, List<IpAddress>> DEVICEREQID_NEXTHOP_LIST_MAP = CacheBuilder.newBuilder()
            .maximumSize(1_0000)
            .expireAfterAccess(5, TimeUnit.MINUTES)
            .build();

    public static void deleteByDeviceId(DeviceId deviceId) {
        DEVICE_NEXTHOP_LIST_MAP.invalidate(deviceId);
    }

    /**
     * 获取地址列表
     *
     * @param deviceId deviceId
     * @return List<IpAddress>
     */
    public static List<IpAddress> getIpAddressList(DeviceId deviceId) {
        List<IpAddress> addressList = DEVICE_NEXTHOP_LIST_MAP.getIfPresent(deviceId);
        if (CollectionUtils.isEmpty(addressList)) {
            log.info("debug result is null.deviceId:{}", deviceId);
            //无数据，返回空list
            return new ArrayList<>();
        }
        //获取出deviceId对应的接口
        deviceIpaddrMove2Head(deviceId, addressList);
        return addressList;
    }

    private static void deviceIpaddrMove2Head(DeviceId deviceId, List<IpAddress> addressList) {
        IpAddress deviceIpaddr = DeviceInterfDAO.getDeviceIpaddr(deviceId);
        addressList.stream().findFirst().ifPresent(firstInterf -> {
            if (!firstInterf.equals(deviceIpaddr)) {
                //非首位，需要找到设备对应的地址并提到最前面去
                int searchIndex = addressList.indexOf(deviceIpaddr);
                if (searchIndex == -1) {
                    //不存在的位置，无法操作
                    log.error("[search fail] deviceIpaddr:{}", deviceIpaddr);
                } else {
                    //与首位的数据进行置换
                    IpAddress currentHeadNode = addressList.get(0);
                    addressList.set(0, deviceIpaddr);
                    addressList.set(searchIndex, currentHeadNode);
                }
            }
        });
    }

    public static void putNexthopList(DeviceId deviceId, List<IpAddress> queryResultIpList) {
        DEVICE_NEXTHOP_LIST_MAP.put(deviceId, queryResultIpList);
    }

    /**
     * 临时保存下设备的地址列表
     *
     * @param deviceId          deviceId
     * @param requestId         requestId
     * @param queryResultIpList queryResultIpList
     * @return 设备+reqId保存后的当前地址列表
     */
    public static List<IpAddress> addTempDeviceAddressList(DeviceId deviceId, int requestId, List<IpAddress> queryResultIpList) {
        String key = genTempDeviceAddressKey(deviceId, requestId);
        List<IpAddress> ipAddressList = DEVICEREQID_NEXTHOP_LIST_MAP.getIfPresent(key);
        if (CollectionUtils.isEmpty(ipAddressList)) {
            ipAddressList = new CopyOnWriteArrayList<>();
        }
        ipAddressList.addAll(queryResultIpList);
        return ipAddressList;
    }

    /**
     * 生成临时存放设备+reqId的key
     *
     * @param deviceId  deviceId
     * @param requestId requestId
     * @return 设备id+reqId的key
     */
    private static String genTempDeviceAddressKey(DeviceId deviceId, int requestId) {
        return deviceId.toString() + requestId;
    }

    /**
     * 删除临时保存的缓存数据,不存在more时调用,主动释放
     *
     * @param deviceId deviceId
     * @param reqId    reqId
     */
    public static void clearTempDeviceAddressList(DeviceId deviceId, int reqId) {
        String key = genTempDeviceAddressKey(deviceId, reqId);
        DEVICEREQID_NEXTHOP_LIST_MAP.invalidate(key);
    }
}
