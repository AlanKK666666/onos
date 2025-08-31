package nnnmc.seanet.multicast.seaep;

import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.bean.SeaIdNa;
import nnnmc.seanet.multicast.constant.MulticastAlarmType;

import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.net.DeviceId;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.benmanes.caffeine.cache.Cache;

public interface SeaepService {
    void stop();

    boolean sendSeaepMsg(SeaepMsgCtx msgCtx);

    void registerSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback);

    void unregisterSeaId(DeviceId dpid, SeaId seaId, Ip6Address na, Runnable callback);

    void querySeaId(DeviceId dpid, SeaId seaId, Runnable callback);

    int getSrcPort();

    boolean checkSeaepIp(IpAddress ip);

    Map<Integer, SeaepMsgCtx> getSeaepMsgCache();

    SeaepMsgCtx getSeaepMsgCtx(int requestId);

    Optional<SeaepMsgCtx> getSeaepMsgCtx(DeviceId deviceId, SeaId seaId);

    SeaepMsgCtx removeSeaepMsgCtx(int requestId);

    Optional<Cache<SeaId, List<Ip6Address>>> getIpsFromCache(DeviceId dpid);

    List<Ip6Address> getIpsFromCache(DeviceId dpid, SeaId seaId);

    void addIpsToCache(DeviceId dpid, SeaId seaId, List<Ip6Address> ips);

    void updateIpsToCache(DeviceId dpid, SeaId seaId, List<Ip6Address> ips);

    void removeIpsFromCache(DeviceId dpid);

    void removeIpsFromCache(DeviceId dpid, SeaId seaId);

    void sendAlarm(MulticastAlarmType appAlarmType, AlarmInfo.AlarmLevel alarmLevel, String alarmContent);

    boolean processCallback(SeaepMsgCtx msgCtx);

    Map<SeaIdNa, SeaepMsgCtx> getFailedMsgs();

    void addFailedMsgToCache(SeaepMsgCtx msgCtx);

    SeaepMsgCtx removeFailedMsgFromCache(SeaId seaId, Ip6Address na);
}
