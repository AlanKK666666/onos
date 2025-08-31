package org.onosproject.provider.netconf.device.impl;

import org.onosproject.net.DeviceId;
import org.onosproject.net.region.RegionId;

/**
 * <pre>
 *  netconf设备区域信息服务接口
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface INetconfDeviceRegionService {

    /**
     * 判断设备所在的区域控制器是否在线，只要区域控制器节点有一个在线，则认为该区域在线
     *
     * @param deviceId  设备ID
     * @return  true-在线；false-离线
     */
    boolean isDeviceRegionAlive(DeviceId deviceId);

    /**
     * 判断区域中是否有控制器存活，通常区域中有多个控制器，只要其中一个控制器在线，则认为区域中有控制器存活
     *
     * @param regionId  区域ID
     * @return  true/false
     */
    boolean isRegionAlive(RegionId regionId);

    /**
     * 获取区域内角色为FIRST的netconf设备ID
     *
     * @param regionId  区域
     * @return  角色为FIRST的设备ID，如果该区域不存在对应角色的netconf设备，则返回null
     */
    DeviceId getRegionFirstDevice(RegionId regionId);

    /**
     * 判断设备是否在区域中
     *
     * @param deviceId  设备ID
     * @return  true-设备还在区域中，false-设备不在区域中
     */
    boolean isDeviceInRegion(DeviceId deviceId);

}
