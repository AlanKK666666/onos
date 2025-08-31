package nnnmc.seanet.controller.api;

import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

import java.util.List;

/**
 * @author puhaiyang
 * @since 2022/12/1 16:43
 * 解析服务-service
 */
public interface ResolvingService {
    /**
     * 获取所有ip地址列表<br>
     * 设备所绑定的地址位于首部，index为0
     *
     * @param deviceId 设备id
     * @return List<IpAddress> 如果无数据，会返回空list
     */
    List<IpAddress> query(DeviceId deviceId);
}
