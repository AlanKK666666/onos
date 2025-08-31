package nnnmc.seanet.resolving.service;

import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;

/**
 * @author puhaiyang
 * @since 2022/12/6 13:12
 * 设备解析service
 */
public interface DeviceResolvingActions {
    /**
     * 新增表项,以packetIn到控制器
     *
     * @param deviceId deviceId
     */
    void resPacketIn(DeviceId deviceId);

    /**
     * 注册<br>
     * 发送packetOut到设备
     */
    void registerPacketOut(DeviceId deviceId, Interface interf);

    /**
     * 查询<br>
     * 发送packetOut到设备
     */
    void queryPacketOut(DeviceId deviceId, Interface interf);

    /**
     * 注销<br>
     * 发送packetOut到设备，以进行注销
     */
    void logoffPacketOut(DeviceId deviceId, Interface interf);
}
