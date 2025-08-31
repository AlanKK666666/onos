package nnnmc.seanet.controller.iproute.service;

import nnnmc.seanet.controller.iproute.bean.SystemEnv;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.List;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2023/12/01 10:54
 * MonitorService
 */
public interface MonitorService {

    /**
     * 网关可达性监测
     *
     * @param deviceId   deviceId
     * @param gatewayIps 网关ip列表
     * @param hostIps    host-ip列表
     */
    void gatewayReachableProbe(DeviceId deviceId, Set<IpAddress> gatewayIps, Set<IpAddress> hostIps);

    /**
     * system可达性监测
     *
     * @param deviceId  deviceId
     * @param ipAddress ipAddress
     */
    void systemEnvReachableProbe(DeviceId deviceId, IpAddress ipAddress);

    /**
     * addSystemEnv
     *
     * @param deviceId  deviceId
     * @param ipAddress ipAddress
     */
    void addSystemEnv(DeviceId deviceId, IpAddress ipAddress);

    /**
     * delSystemEnv
     *
     * @param deviceId deviceId
     * @param hostIp   hostIp
     */
    void delSystemEnv(DeviceId deviceId, IpAddress hostIp);

    /**
     * listSystemEnv
     *
     * @param deviceId deviceId
     * @return List<SystemEnv>
     */
    List<SystemEnv> listSystemEnv(DeviceId deviceId);

//    /**
//     * 更新网关可达状态<br>
//     * 无法注入到包处理器中，将此方法已移动到SystemService中
//     *
//     * @param deviceId  deviceId
//     * @param ipAddress gateway-ip
//     * @param state     state,0:reachable
//     */
//    @Deprecated
//    void updateGatewayState(DeviceId deviceId, IpAddress ipAddress, Integer state);
}
