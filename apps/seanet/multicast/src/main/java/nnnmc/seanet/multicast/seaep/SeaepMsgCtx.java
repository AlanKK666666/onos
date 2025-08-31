package nnnmc.seanet.multicast.seaep;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.TimerTask;
import java.util.concurrent.atomic.AtomicInteger;

import nnnmc.seanet.multicast.bean.AppConfig;
import org.onosproject.net.DeviceId;

public class SeaepMsgCtx {
    private DeviceId deviceId;
    private SeaepMsg msg;
    private SeaepLevel level;
    private Set<SeaepInfo> seaepInfos = new HashSet<>();
    private Runnable callback;
    private long lastSentTime;
    private final AtomicInteger remainSendTimes = new AtomicInteger(0);

    private SeaepMsgCtx() {
    }

    public static SeaepMsgCtx createContext(DeviceId deviceId, SeaepMsg msg, SeaepLevel level) {
        SeaepMsgCtx seaepMsgCtx = new SeaepMsgCtx();
        seaepMsgCtx.deviceId = deviceId;
        seaepMsgCtx.msg = msg;
        seaepMsgCtx.level = level;
        return seaepMsgCtx;
    }

    public static SeaepMsgCtx createContext(DeviceId deviceId, SeaepMsg msg, SeaepLevel level, Set<SeaepInfo> seaepInfos) {
        SeaepMsgCtx seaepMsgCtx = new SeaepMsgCtx();
        seaepMsgCtx.deviceId = deviceId;
        seaepMsgCtx.msg = msg;
        seaepMsgCtx.level = level;
        seaepMsgCtx.seaepInfos = seaepInfos;
        return seaepMsgCtx;
    }

    public DeviceId getDeviceId() {
        return this.deviceId;
    }

    public SeaepMsg getMsg() {
        return this.msg;
    }

    public SeaepLevel getLevel() {
        return this.level;
    }

    public Set<SeaepInfo> getSeaepInfos() { return this.seaepInfos; }

    public Optional<Runnable> getCallback() {
        return Optional.ofNullable(callback);
    }

    public long getLastSentTime() {
        return this.lastSentTime;
    }

    public int getRemainSendTimes() {
        return this.remainSendTimes.get();
    }

    public void setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
    }

    public void setMsg(SeaepMsg msg) {
        this.msg = msg;
    }

    public void setLevel(SeaepLevel level) {
        this.level = level;
    }

    public void setSeaepInfos(Set<SeaepInfo> seaepInfos) {
        this.seaepInfos = seaepInfos;
    }

    public void setCallback(Runnable callback) {
        this.callback = callback;
    }

    public void updateSentTime() {
        this.lastSentTime = System.currentTimeMillis();
    }

    public void setRemainSendTimes(int remainSendTimes) {
        this.remainSendTimes.set(remainSendTimes);
    }

    public void remainSendTimesMinus1() {
        this.remainSendTimes.decrementAndGet();
    }

    public boolean needResend() {
        return getRemainSendTimes() > 0;
    }

    public boolean canResend() {
        return this.getLastSentTime() + AppConfig.getSeaepTimeout() <= System.currentTimeMillis();
    }

}
