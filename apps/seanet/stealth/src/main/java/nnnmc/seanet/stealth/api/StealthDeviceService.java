package nnnmc.seanet.stealth.api;

import org.onosproject.net.DeviceId;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public interface StealthDeviceService {
    /**
     *  设备上线
     * @param deviceId 设备id
     */
    void deviceOnline(DeviceId deviceId);

    /**
     * 设备下线
     * @param deviceId 设备id
     */
    void deviceOffline(DeviceId deviceId);


}
