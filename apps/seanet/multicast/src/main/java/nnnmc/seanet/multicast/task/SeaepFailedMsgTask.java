package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.SeaIdNa;
import nnnmc.seanet.multicast.seaep.SeaepInfo;
import nnnmc.seanet.multicast.seaep.SeaepLevel;
import nnnmc.seanet.multicast.seaep.SeaepMsgCtx;
import nnnmc.seanet.multicast.seaep.SeaepService;

import org.apache.commons.collections.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;


public class SeaepFailedMsgTask implements Runnable  {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private SeaepService seaepService;

    private SeaepFailedMsgTask() {
    }

    public SeaepFailedMsgTask(SeaepService seaepService) {
        this.seaepService = seaepService;
    }

    //遍历failedMsgMap重新发送msg
    @Override
    public void run() {
        Map<SeaIdNa, SeaepMsgCtx> failedMsgList = seaepService.getFailedMsgs();
        if (failedMsgList.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<SeaIdNa, SeaepMsgCtx>> iterator = failedMsgList.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<SeaIdNa, SeaepMsgCtx> entry = iterator.next();
            SeaepMsgCtx failedMsg = entry.getValue();

            iterator.remove();
            log.info("retry {},{},{}", failedMsg.getMsg().getType(), failedMsg.getMsg().getSeaId(), failedMsg.getMsg().getNa());

            failedMsg.setSeaepInfos(getSeaepInfo(failedMsg));
            failedMsg.setRemainSendTimes(AppConfig.getSeaepRetryTimes());
            seaepService.sendSeaepMsg(failedMsg);
        }

    }

    private static Set<SeaepInfo> getSeaepInfo(SeaepMsgCtx failedMsg) {
        Set<SeaepInfo> result = new HashSet<>();
        Map<SeaepLevel, Set<SeaepInfo>> seaepInfos = AppConfig.getSeaepLevel(failedMsg.getDeviceId());
        if (MapUtils.isEmpty(seaepInfos)) {
            return result;
        }
        return seaepInfos.getOrDefault(failedMsg.getLevel(), result);
    }
}
