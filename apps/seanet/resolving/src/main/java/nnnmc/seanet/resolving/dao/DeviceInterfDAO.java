package nnnmc.seanet.resolving.dao;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import nnnmc.seanet.resolving.util.DeviceUtil;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

/**
 * @author puhaiyang
 * @since 2022/12/6 10:59
 * 设备接口dao
 */
public class DeviceInterfDAO {
    private static final Logger log = LoggerFactory.getLogger(DeviceInterfDAO.class);
    /**
     * 使用缓存map来进行数据存储，以避免无效数据过多，造成OOM
     */
    private static final Cache<DeviceId, Interface> DEVICE_FIRST_INTERF_MAP = CacheBuilder.newBuilder()
            .maximumSize(1_0000)
            .expireAfterAccess(30, TimeUnit.MINUTES)
            .build();

    /**
     * 绑定设备接口
     *
     * @param deviceId deviceId
     * @param interf   interf
     */
    public static void bindDeviceInterf(DeviceId deviceId, Interface interf) {
        DEVICE_FIRST_INTERF_MAP.put(deviceId, interf);
    }

    /**
     * 解绑设备接口
     *
     * @param deviceId deviceId
     */
    public static void unbindDeviceInterf(DeviceId deviceId) {
        DEVICE_FIRST_INTERF_MAP.invalidate(deviceId);
    }

    public static IpAddress getDeviceIpaddr(DeviceId deviceId) {
        Interface deviceInterf = getDeviceInterf(deviceId);
        if (deviceInterf != null) {
            return DeviceUtil.getIpv6Addr(deviceInterf);
        }
        return null;
    }

    public static Interface getDeviceInterf(DeviceId deviceId) {
        return DEVICE_FIRST_INTERF_MAP.getIfPresent(deviceId);
    }
}
