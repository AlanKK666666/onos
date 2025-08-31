package nnnmc.seanet.multicast.dao;

import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastState;
import org.onosproject.net.DeviceId;

import java.util.Collection;
import java.util.Map;

/**
 * 组播数据持久化层，提供数据的增删查改功能
 */
public interface MulticastDao {
    default void initDatabase() {
    }

    /**
     * 从数据库中查询所有的组播数据，并加载到内存缓存
     */
    default void loadAllSeaIdInfoFromDb() {
    }

    /**
     * 从数据库中查询指定设备的组播数据，并加载到内存缓存
     *
     * @param deviceId 指定设备
     */
    default void loadAllSeaIdInfoFromDb(DeviceId deviceId) {
    }

    default void clearSeaIdInfoCache() {
    }

    default void asyncRunBulkWrite() {
    }

    Collection<MulticastSeaIdInfo> queryAllSeaIdInfo();

    Collection<MulticastSeaIdInfo> queryAllSeaIdInfo(DeviceId deviceId);

    MulticastSeaIdInfo querySeaIdInfo(DeviceId deviceId, SeaId seaId);

    boolean updateMulticastState(DeviceId deviceId, SeaId seaId, MulticastState newState, MulticastState originState);

    boolean updateTreeLevel(DeviceId deviceId, SeaId seaId, int treeLevel);

    boolean addSeaIdInfo(MulticastSeaIdInfo seaIdInfo);

    boolean updateSeaIdInfo(MulticastSeaIdInfo newSeaIdInfo);

    boolean removeSeaIdInfo(DeviceId deviceId, SeaId seaId);

    void removeSeaIdInfoCache(DeviceId deviceId);

    boolean updateUpStream(DeviceId deviceId, SeaId seaId, MulticastNode upStream);

    boolean addDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream);

    boolean removeDownStream(DeviceId deviceId, SeaId seaId, MulticastNode downStreamNode);

    boolean updateDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream);

    boolean updateDownStreamTimeout(DeviceId deviceId, SeaId seaId, MulticastNode downStreamNode);

    boolean updateHeartbeatSendTime(DeviceId deviceId, SeaId seaId);

    void saveConfig(String key, String value);

    void loadConfig();
}
