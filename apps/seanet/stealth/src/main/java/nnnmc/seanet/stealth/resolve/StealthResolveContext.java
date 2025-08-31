package nnnmc.seanet.stealth.resolve;

import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.task.ScheduleTask;

import java.util.HashSet;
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
public class StealthResolveContext {

    private final byte queryType ;

    private final IpAddress na;

    private final String seaId;

    private final DeviceId deviceId;

    private Set<IpAddress> ips;

    private final int reqId = StealthResolveMsgHelper.newReqId();

    private long startTime = System.currentTimeMillis();

    private ScheduleTask scheduleTask;


    public StealthResolveContext(byte queryType, String seaId){
        this(queryType, seaId,null,  null);
    }

    public StealthResolveContext(byte queryType, String seaId, DeviceId deviceId){
        this(queryType, seaId, null,  deviceId);
    }
    public StealthResolveContext(byte queryType, String seaId, IpAddress na){
        this(queryType, seaId, na,  null);
    }
    public StealthResolveContext(byte queryType, String seaId, IpAddress na, DeviceId deviceId){
        this.queryType = queryType;
        this.na = na;
        this.seaId = seaId;
        this.deviceId =deviceId;
    }

    public int getReqId(){
        return this.reqId;
    }

    public byte getQueryType() {
        return queryType;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public IpAddress getNa() {
        return na;
    }


    public String getSeaId() {
        return seaId;
    }

    public void setIps(Set<IpAddress> ips){
        this.ips = new HashSet<>(ips);
    }

    public Set<IpAddress> getIps() {
        return ips;
    }

    public int timeOut(){
        return (int)((System.currentTimeMillis() - startTime));
    }
    public long getStartTime(){
        return this.startTime;
    }

    public void setScheduleTask(ScheduleTask scheduleTask){
        this.scheduleTask = scheduleTask;
    }
    public ScheduleTask getScheduleTask(){
        return this.scheduleTask ;
    }

    public void updateTime() {
        this.startTime = System.currentTimeMillis();
    }

    @Override
    public String toString() {
        return "StealthResolveContext{" +
                "reqId=" + reqId +
                ", queryType=" + queryType +
                ", na=" + na +
                ", seaId='" + seaId + '\'' +
                ", deviceId=" + deviceId +
                '}';
    }
}
