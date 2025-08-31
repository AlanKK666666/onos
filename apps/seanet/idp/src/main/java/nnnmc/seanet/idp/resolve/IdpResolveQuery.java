package nnnmc.seanet.idp.resolve;

import nnnmc.seanet.idp.utils.ResolveMsgHelper;
import nnnmc.seanet.idp.alarm.IdpAlarmType;
import nnnmc.seanet.idp.consts.PropertyConst;
import nnnmc.seanet.idp.api.IdpConfigService;

import org.onlab.packet.IpAddress;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.concurrent.TimeUnit;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpResolveQuery implements Runnable {

    public final Logger log = LoggerFactory.getLogger(IdpResolveQuery.class);


    private final SocketService socketService;
    private final IdpConfigService idpConfigServer;
    private int tryCount = 0;
    private final TaskExecuteService taskExecuteService;
    private final ApplicationAlarmService applicationAlarmService;

    private final IdpResolveContext idpResolveContext;

    public IdpResolveQuery(
            ApplicationAlarmService applicationAlarmService,
            TaskExecuteService taskExecuteService,
            SocketService socketService,
            IdpConfigService idpConfigServer,
            IdpResolveContext idpResolveContext
    ){
        this.applicationAlarmService =applicationAlarmService;
        this.socketService =socketService;
        this.idpConfigServer =idpConfigServer;
        this.taskExecuteService =taskExecuteService;
        this.idpResolveContext = idpResolveContext;
    }

    @Override
    public void run() {
        log.info("run task :{} ", this.idpResolveContext.getReqId());
        this.tryCount ++;
        if (this.tryCount>idpConfigServer.getSeaepTryMax()){
            applicationAlarmService.sendAlarm(new AlarmInfo(
                    IdpAlarmType.IdpGNRSQueryNoResp,
                    AlarmInfo.AlarmLevel.CRITICAL,
                    "seaId: "+this.idpResolveContext.getSeaId()+ " " +
                            "IP: "+ idpConfigServer.getSeaepNA() + " "+
                            "localPort: " + PropertyConst.IDP_SOCKET_PORT + " "

            ));
            IdpResolveListener.QUERY_TASK.remove(this.idpResolveContext.getReqId());
            return;
        }
        IdpResolveListener.QUERY_TASK.putIfAbsent(this.idpResolveContext.getReqId(), this.idpResolveContext);
        this.idpResolveContext.setScheduleTask(
                taskExecuteService.schedule(
                        this,
                        idpConfigServer.getSeaepTryIntv(),
                        TimeUnit.MILLISECONDS)
        );

        byte[] data = ResolveMsgHelper.getQueryData(
                this.idpResolveContext.getReqId(),
                this.idpResolveContext.getSeaId(),
                this.idpConfigServer.getSeaepLevel()
                );
        boolean result = socketService.send(
                PropertyConst.IDP_SOCKET_PORT,
                IpAddress.valueOf(idpConfigServer.getSeaepNA()).toInetAddress(),
                idpConfigServer.getSeaepPort(),
                ByteBuffer.wrap(data));
        log.info("send resolve query id :{} eid:{} data:{} result :{}",this.idpResolveContext.getReqId(), this.idpResolveContext.getSeaId(), data, result);
    }
}
