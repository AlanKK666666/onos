package nnnmc.seanet.controller.multipath.seaep;

import com.github.benmanes.caffeine.cache.Cache;
import nnnmc.seanet.controller.multipath.beans.MultipathAlarmType;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.beans.SeaIdNa;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.net.DeviceId;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface SeaepService {
    void stop();

    boolean sendSeaepMsg(SeaepMsgCtx msgCtx);

    void registerSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback);

    void unregisterSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback);

    void unregisterSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback, Map<SeaepLevel, Set<SeaepInfo>> seaepLevel);

    void querySeaId(DeviceId dpid, SeaId seaId, Runnable callback);

    int getSrcPort();

    boolean checkSeaepIp(IpAddress ip);

    SeaepMsgCtx getSeaepMsgCtx(int requestId);

    Optional<SeaepMsgCtx> getSeaepMsgCtx(DeviceId deviceId, SeaId seaId);

    boolean removeSeaepMsgCtx(int requestId);

    Optional<Cache<SeaId, List<Ip6Address>>> getIpsFromCache(DeviceId dpid);

    List<Ip6Address> getIpsFromCache(DeviceId dpid, SeaId seaId);

    void addIpsToCache(DeviceId dpid, SeaId seaId, List<Ip6Address> ips);

    void updateIpsToCache(DeviceId dpid, SeaId seaId, List<Ip6Address> ips);

    void removeIpsFromCache(DeviceId dpid);

    void removeIpsFromCache(DeviceId dpid, SeaId seaId);

    void setResendTask(SeaepMsgCtx msgCtx);

    void sendAlarm(MultipathAlarmType appAlarmType, AlarmInfo.AlarmLevel alarmLevel, String alarmContent);

    boolean processCallback(SeaepMsgCtx msgCtx);

    Map<SeaIdNa, SeaepMsgCtx> getFailedMsgs();

    Map<Integer, SeaepMsgCtx> getSeaepMsgCache();

    void addFailedMsgToCache(SeaepMsgCtx msgCtx);

    SeaepMsgCtx removeFailedMsgFromCache(SeaId seaId, Ip6Address na);
}
