package nnnmc.seanet.multicast.dao;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;

import java.util.Collection;
import java.util.Optional;

/**
 * @author : heyishuai
 * @since : 2024/7/15 14:10
 */
public interface MulticastLittleNodeDao {

    void addNodeInfo(DeviceId deviceId, DeviceNodeInfo deviceNodeInfo);

    void removeNodeInfo(DeviceId deviceId);

    void removeNodeInfo();

    void resetLittleNodeWeight();

    Optional<DeviceNodeInfo> chooseNode(Collection<DeviceId> deviceIds, AppConfig.LoadLevel needLoadLevel);

    Optional<DeviceNodeInfo> getLittleNodeInfo(Ip6Address ip6Address);

    Optional<DeviceNodeInfo> getLittleNodeInfo(DeviceId deviceId);
}
