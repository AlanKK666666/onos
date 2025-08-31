package nnnmc.seanet.stealth.api;

import com.fasterxml.jackson.databind.JsonNode;
import nnnmc.seanet.stealth.config.StealthConfigObject;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.Dictionary;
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
public interface StealthConfigService {
    /**
     *  处理隐匿配置
     * @param stealthConfig 隐匿
     */
    void handleStealConf(JsonNode stealthConfig);

    /**
     * 公共配置
     * @param commonConfig 主要是获取解析地址
     */
    //    void handleCommon(JsonNode commonConfig);

    /**
     *  获取seaId
     * @param deviceId 设备id
     * @return seaId
     */
    String getSeaIdByDeviceId(DeviceId deviceId);

    /**
     * 获取所有的可用设备
     * @return 设备集合
     */
    Set<DeviceId> getAvailablePofDevices();

    /**
     *  获取seaId对应的设备
     * @param seaId seaId
     * @return 设备集合
     */
    Set<DeviceId> getStealthConfDevices(String seaId);

    /**
     * 获取配置信息主要是概率
     * @param seaId seaId
     * @return StealthConfigObject 返回对应的配置的对象
     */
    StealthConfigObject getStealthConfigBySeaId(String seaId);

    /**
     * 获取所有的seaId
     * @return 返回seaId集合
     */
    Set<String> getSeaIds();

    /**
     * 获取设备对应的ip
     * @param deviceId 设备id
     * @return 返回ip集合
     */
    Set<IpAddress> getDeviceIps(DeviceId deviceId);

    /**
     * onos 的配置组件更新
     *
     * @param properties  通过cli执行更新
     * @param callback  配置更新回调
     */
    void readComponentConfiguration(Dictionary<String, String> properties, ConfigUpdateFunction callback);

    /**
     * 随机返回一个ip
     * @param deviceId 设备id
     * @return ip
     */
    IpAddress getDeviceIp(DeviceId deviceId);

    /**
     *  更新seaId对应的注册的ip
     * @param seaId seaId
     * @param ipAddresses seaId对应的ip集合
     */
    void flushSeaIdToIp(String seaId, Set<IpAddress> ipAddresses);
    /**
     *  当前的解析等级
     *  @return int 当前的解析等级
     */
    Integer getSeaepLevel();
    /**
     *  获取下一跳节点更新的间隔
     *  @return int 获取下一跳节点更新的间隔
     */
    Integer getNodeUpdateIntv();
    /**
     *  获取下一跳节点更新的间隔
     *  @return int 获取下一跳节点更新的间隔
     */
    Integer getSeaepTryIntv();
    /**
     *  获取重试最大次数
     *  @return int 获取重试最大次数
     */
    Integer getSeaepTryMax();
    /**
     *  获取解析服务端口
     *  @return int 获取解析服务端口
     */
    Integer getSeaepPort();
    /**
     *  获取解析注册超时时间
     *  @return int 获取解析注册超时时间
     */
    Integer getSeaepTTL();

     /**
     *  获取解析服务地址
     *  @return String 获取解析服务地址
     */
     String getSeaepNa();

    /**
     * 移除redis的配置监听
     */
//    void stop();

}
