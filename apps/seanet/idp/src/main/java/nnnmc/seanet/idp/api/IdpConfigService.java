package nnnmc.seanet.idp.api;

import org.onosproject.net.DeviceId;
import org.osgi.service.component.ComponentContext;

import java.util.Set;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @data 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public interface IdpConfigService {
    /**
     * 获取解析地址
     * @return 服务地址
     */
    String getSeaepNA();

    /**
     * 获取解析端口
     * @return 端口
     */
    Integer getSeaepPort();

    /**
     * 软超时时间
     * @return 时间
     */
    Integer getFlowSoftTimeOut();
    /**
     * 缓存时时间
     * @return 时间
     */
    Integer getCacheTimeOut();
    /**
     * 更新间隔时间
     * @return 时间
     */
    Integer getCacheUpdateIntv();

    /**
     * 尝试次数
     * @return 次数
     */
    Integer getSeaepTryMax();

    /**
     * 命中次数
     * @return 命中最大次数
     */
    Integer getCacheHitCountAlert();

    /**
     * 重试间隔
     * @return 间隔
     */
    Integer getSeaepTryIntv();

    /**
     * 更新配置
     * @param context 配置
     */
    void readComponentConfiguration(ComponentContext context);

    /**
     * 获取所有设备
     * @return pof设备Id
     */
    Set<DeviceId> getPofDevices();

    /**
     * 获取解析等级
     * @return 解析等级
     */
    Integer getSeaepLevel();
}
