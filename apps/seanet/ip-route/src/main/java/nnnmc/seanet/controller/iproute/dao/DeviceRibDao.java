package nnnmc.seanet.controller.iproute.dao;

import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.bean.StoreType;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.store.service.mongo.DocumentEventListener;

import java.util.List;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2023/11/14 17:34
 * DeviceRibDAO
 */
public interface DeviceRibDao {
    /**
     * 获取网关总数(distinct)
     *
     * @param deviceId deviceId
     * @return total
     */
    long getGatewayTotal(DeviceId deviceId);

    /**
     * getGatewayList
     *
     * @param deviceId id
     * @return gateway ip list
     */
    Set<IpAddress> getGatewayList(DeviceId deviceId);

    /**
     * getGatewayListByPage
     *
     * @param deviceId deviceId
     * @param start    start
     * @param end      end
     * @return List<IpAddress>
     */
    Set<IpAddress> getGatewayListByPage(DeviceId deviceId, int start, int end);

    /**
     * getRibList
     *
     * @param deviceId deviceId
     * @return List<RibEntry>
     */
    List<RibEntry> getRibList(DeviceId deviceId);

    /**
     * 获取ribList
     *
     * @param deviceId deviceId
     * @param nextHop  nextHopIp
     * @return List<RibEntry>
     */
    List<RibEntry> getRibListByDeviceAndNextHop(DeviceId deviceId, IpAddress nextHop);

    /**
     * 新增一条ribEntry
     *
     * @param entry entry
     * @return 0:equals,1:insert,2:update
     */
    StoreType add(RibEntry entry);

    /**
     * insert
     *
     * @param entry entry
     */
    void insert(RibEntry entry);

    /**
     * 删除一条ribEntry
     *
     * @param entry entry
     */
    void delete(RibEntry entry);

    /**
     * find
     *
     * @param ribEntry ribEntry
     * @return RibEntry
     */
    RibEntry find(RibEntry ribEntry);

    /**
     * addListener
     *
     * @param listener listener
     */
    void addListener(DocumentEventListener listener);

    /**
     * removeListener
     *
     * @param listener listener
     */
    void removeListener(DocumentEventListener listener);
}
