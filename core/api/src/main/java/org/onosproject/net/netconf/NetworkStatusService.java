package org.onosproject.net.netconf;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.onosproject.net.DeviceId;

import java.util.Map;

/**
 * <pre>
 *  网络状态管理服务接口，用于管理网络状态，这里说的网络状态通常是指netconf同步的pof设备信息，
 *  小节点带宽信息和集束IP信息等。
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public interface NetworkStatusService {

    /**
     * 添加或更新pof设备json信息到网络状态管理
     *
     * @param pofDeviceInfoJsonStr  pof设备的json信息
     */
     void addOrUpdatePofDeviceInfo(String pofDeviceInfoJsonStr);


    /**
     * 获取pof设备json信息
     *
     * @param deviceId  设备ID
     * @return  pof设备的json信息
     */
     ObjectNode getPofDeviceInfo(DeviceId deviceId);

    /**
     * 获取pof设备json信息
     *
     * @return  返回所有pof设备的json信息
     */
    Map<DeviceId, ObjectNode> getPofDeviceInfo();

}
