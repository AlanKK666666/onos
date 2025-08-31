package nnnmc.seanet.stealth.api;

import nnnmc.seanet.stealth.config.StealthConfigObject;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.Set;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public interface StealthFlowRuleService {
    /**
     *  下发23表项
     * @param deviceId 设备id
     * @param stealthConfigObject 配置信息
     */
    void applyEntryTable20(DeviceId deviceId, StealthConfigObject stealthConfigObject);

    /**
     *  下发24表项
     * @param deviceId 设备id
     * @param stealthConfigObject 配置信息
     */
    void applyEntryTable25(DeviceId deviceId, StealthConfigObject stealthConfigObject);

    /**
     *  下发30表项
     * @param deviceId 设备id
     * @param stealthConfigObject 配置信息
     */
    void applyEntryTable30(DeviceId deviceId, StealthConfigObject stealthConfigObject);
    /**
     * 解析响应更新了下一跳集合
     * @param stealthConfigObject 对应的seaId
     */
    void nextNodeSetUpdate(StealthConfigObject stealthConfigObject);
    /**
     * 解析响应更新了下一跳集合
     * @param stealthConfigObject 配置对象
     * @param nextNodeNumUpdate  下一跳是否更新
     */
    void configUpdate(StealthConfigObject stealthConfigObject, boolean nextNodeNumUpdate);
    /**
     *  清理23和24
     * @param deviceId 设备id
     */
    void offlineDevice(DeviceId deviceId);
}
