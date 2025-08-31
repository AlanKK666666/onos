package nnnmc.seanet.multicast.dao;

import org.apache.commons.lang3.tuple.Pair;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;

import java.util.Optional;

public interface MulticastFlowDao {
    Optional<Pair<Long, Integer>> getTable2Index(DeviceId deviceId, Ip6Address ip);

    long addTable2Index(long index, DeviceId deviceId, Ip6Address ip, Device.ISPType ispType);

    long addTable2Index(long index, DeviceId deviceId, Ip6Address ip, int ispType);

    void removeTable2Ip(DeviceId deviceId);

    Optional<Pair<Long, Integer>> removeTable2Ip(DeviceId deviceId, Ip6Address ip);
}
