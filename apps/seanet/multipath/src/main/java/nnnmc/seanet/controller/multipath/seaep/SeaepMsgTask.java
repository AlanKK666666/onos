package nnnmc.seanet.controller.multipath.seaep;

import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.MultipathAlarmType;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.AlarmInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Set;

public class SeaepMsgTask implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(SeaepMsgTask.class);

    private SeaepService seaepService;
    private int requestId;

    private SeaepMsgTask() {
    }

    public static SeaepMsgTask valueOf(SeaepService seaepService,
                                       int requestId) {
        Objects.requireNonNull(seaepService);
        SeaepMsgTask task = new SeaepMsgTask();
        task.seaepService = seaepService;
        task.requestId = requestId;
        return task;
    }

    @Override
    public void run() {
        SeaepMsgCtx ctx = seaepService.getSeaepMsgCtx(requestId);
        if (Objects.isNull(ctx) || Objects.isNull(ctx.getMsg())) {
            log.info("{} already processed.", requestId);
            return;
        }
        SeaepMsg ctxMsg = ctx.getMsg();
        if (needResend(ctx)) {
            if (needAddTaskResend(ctx)) {
                seaepService.setResendTask(ctx);
                log.warn("{} {} Not exceeding the timeout period. RemainSendTimes: {}.", ctxMsg.getType(), requestId, ctx.getRemainSendTimes());
            } else {
                ctx.remainSendTimesMinus1();
                seaepService.sendSeaepMsg(ctx);
                Ip6Address na = ctxMsg.getNa();
                SeaId seaId = ctxMsg.getSeaId();
                log.warn("{} {} {} {} {} Timeout. RemainSendTimes: {}.", ctx.getDeviceId(), seaId, ctxMsg.getType(), na,
                        requestId, ctx.getRemainSendTimes());
            }
        } else {
            seaepService.processCallback(ctx);

            // 加入失败队列
            // 注册或注销收到结果后不调用回调，只有超时失败时加入队列
            if (ctxMsg.isRegisterMsg() ||
                    ctxMsg.isUnRegisterMsg()) {
                log.info("addFailedMsgToCache {},{},{}", ctxMsg.getType(), ctxMsg.getSeaId(), ctxMsg.getNa());
                seaepService.addFailedMsgToCache(ctx);
            }

            // send alarm
            Set<SeaepInfo> seaepInfoList = AppConfig.getSeaepInfo(ctx.getDeviceId(), ctx.getLevel());
            if (Objects.nonNull(seaepInfoList)) {
                seaepInfoList.forEach(seaepInfo -> {
                    if (ctxMsg.isRegisterMsg()) {
                        seaepService.sendAlarm(MultipathAlarmType.SEAEP_REGISTER_NO_RESP, AlarmInfo.AlarmLevel.CRITICAL,
                                "SEAID=" + ctxMsg.getSeaId().getSeaIdStr() + ", " +
                                        "na=" + ctxMsg.getNa().toString() + ", " +
                                        "IP=" + seaepInfo.getIp().toString() + ", " +
                                        "localport=" + seaepService.getSrcPort() + ", " +
                                        "dstport=" + seaepInfo.getPort());
                    } else if (ctxMsg.isQueryMsg()) {
                        seaepService.sendAlarm(MultipathAlarmType.SEAEP_QUERY_NO_RESP, AlarmInfo.AlarmLevel.CRITICAL,
                                "SEAID=" + ctxMsg.getSeaId().getSeaIdStr() + ", " +
                                        "IP=" + seaepInfo.getIp().toString() + ", " +
                                        "localport=" + seaepService.getSrcPort() + ", " +
                                        "dstport=" + seaepInfo.getPort());
                    }

                });
            }

            seaepService.removeSeaepMsgCtx(requestId);
        }
    }

    private boolean needResend(SeaepMsgCtx ctx) {
        return ctx.getRemainSendTimes() > 0;
    }

    private boolean needAddTaskResend(SeaepMsgCtx ctx) {
        return ctx.getLastSentTime() + AppConfig.getSeaepTimeout() > System.currentTimeMillis();
    }
}
