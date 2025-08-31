package nnnmc.seanet.idp.cache;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


import nnnmc.seanet.idp.api.IdpFlowService;
import nnnmc.seanet.idp.flow.IdpFlowCacheCheck;
import nnnmc.seanet.idp.resolve.IdpResolveContext;
import nnnmc.seanet.idp.resolve.IdpResolveQuery;
import nnnmc.seanet.idp.api.IdpConfigService;
import org.onlab.packet.IpAddress;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.socket.SocketService;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 *
 *  定时刷新任务
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpResolveCacheRefreshTask implements Runnable{
    public final Logger log = LoggerFactory.getLogger(IdpResolveCacheRefreshTask.class);

    public static final Map<String,IdpResolveResultObject> RESOLVE_RESULT_SET = new ConcurrentHashMap<>();
    private final IdpConfigService idpConfigServer;
    private final SocketService socketService;
    private final ApplicationAlarmService applicationAlarmService;
    private final TaskExecuteService taskExecuteService;
    private final IdpFlowService idpFlowService;
    private final FlowRuleService flowRuleService;
    private final ApplicationId applicationId;


    public IdpResolveCacheRefreshTask(
            IdpConfigService idpConfigServer,
            SocketService socketService,
            ApplicationAlarmService applicationAlarmService,
            TaskExecuteService taskExecuteService,
            IdpFlowService idpFlowService,
            FlowRuleService flowRuleService,
            ApplicationId applicationId
    ){
        this.idpConfigServer = idpConfigServer;
        this.socketService = socketService;
        this.applicationAlarmService = applicationAlarmService;
        this.taskExecuteService = taskExecuteService;
        this.idpFlowService = idpFlowService;
        this.flowRuleService = flowRuleService;
        this.applicationId = applicationId;
    }

    public static IdpResolveResultObject getOrSet(String seaId, IpAddress ipAddress){
        IdpResolveResultObject obj = RESOLVE_RESULT_SET.get(seaId);
        // 获取
        if (ipAddress == null){
            if (obj != null){
                obj.hit();
            }
        }else {
            // 设置
            if (obj != null){
                obj.flush(ipAddress);
            }else {
                obj = new IdpResolveResultObject(seaId, ipAddress);
                RESOLVE_RESULT_SET.put(seaId, obj);
            }
        }
        return obj;
    }


    @Override
    public void run() {
        // flowcheck
        IdpFlowCacheCheck.checkFlowTimeOut(flowRuleService,applicationAlarmService,applicationId);
        log.debug("run cache refresh");
        List<String> seaIds = new ArrayList<>();
        RESOLVE_RESULT_SET.forEach((seaId, idpResolveResultObject) -> {
            // 过期了
            if (idpResolveResultObject.getHitTime()
                    .plusSeconds((idpConfigServer.getCacheTimeOut())/1000)
                    .isBefore(LocalDateTime.now())){
                seaIds.add(seaId);
                log.info("cache seaId:{} ip:{} time out", seaId, idpResolveResultObject.getIpAddress());
                return;
            }
            // 判断是否需要更新
            if (idpResolveResultObject.
                    getCacheTime().
                    plusSeconds((idpConfigServer.getCacheUpdateIntv())/1000).
                    isBefore(LocalDateTime.now())){
                // 请求更新来刷新
                taskExecuteService.schedule(
                        new IdpResolveQuery(
                                applicationAlarmService,
                                taskExecuteService,
                                socketService,
                                idpConfigServer,
                                new IdpResolveContext(
                                        seaId,
                                        new IdpResolveCacheCallBack(
                                                idpFlowService
                                        )
                                )
                        ));
            }
            if (idpResolveResultObject.getCounter() > idpConfigServer.getCacheHitCountAlert()){
                idpResolveResultObject.reSetCounter();
                log.warn("seaId: "+idpResolveResultObject.getSeaId()+" cache hit exceed maximum: "+
                        idpConfigServer.getCacheHitCountAlert());
            }
        });
        seaIds.forEach(RESOLVE_RESULT_SET::remove);
    }
}
