package nnnmc.seanet.idp.resolve;

import nnnmc.seanet.idp.utils.ResolveMsgHelper;
import org.onlab.packet.IpAddress;
import org.onosproject.task.ScheduleTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpResolveContext implements Consumer<Set<IpAddress>> {
    public final Logger log = LoggerFactory.getLogger(IdpResolveContext.class);

    private final String seaId;
    private final int reqId = ResolveMsgHelper.newReqId();
    private final long startTime = System.currentTimeMillis();
    private final BiConsumer<String,Set<IpAddress>> consumer;
    private ScheduleTask scheduleTask;



    public IdpResolveContext(String seaId, BiConsumer<String,Set<IpAddress>> consumer){
        this.seaId = seaId;
        this.consumer = consumer;
    }

    public int getReqId() {
        return reqId;
    }

    public String getSeaId() {
        return seaId;
    }
    public int getTimeOut(){
        return (int)(System.currentTimeMillis() - startTime);
    }

    public void setScheduleTask(ScheduleTask scheduleTask) {
        this.scheduleTask = scheduleTask;
    }

    @Override
    public void accept(Set<IpAddress> ipAddressSet){
        if (this.scheduleTask != null){
            this.scheduleTask.cancel();
        }
        this.consumer.accept(seaId,ipAddressSet);
    }

    @Override
    public String toString() {
        return "IdpResolveContext{" +
                "seaId='" + seaId + '\'' +
                ", reqId=" + reqId +
                ", startTime=" + startTime +
                ", consumer=" + consumer +
                '}';
    }
}
