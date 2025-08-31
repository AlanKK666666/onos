package nnnmc.seanet.controller.multipath.task;

import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.SeaIdNa;
import nnnmc.seanet.controller.multipath.seaep.SeaepMsgCtx;
import nnnmc.seanet.controller.multipath.seaep.SeaepService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Iterator;
import java.util.Map;

public class SeaepFailedMsgTask implements Runnable  {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private SeaepService seaepService;

    private SeaepFailedMsgTask() {
    }

    public SeaepFailedMsgTask(SeaepService seaepService) {
        this.seaepService = seaepService;
    }

    // 遍历failedMsgMap重新发送msg
    @Override
    public void run() {
        Map<SeaIdNa, SeaepMsgCtx> failedMsgList = seaepService.getFailedMsgs();
        if(failedMsgList.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<SeaIdNa, SeaepMsgCtx>> iterator = failedMsgList.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<SeaIdNa, SeaepMsgCtx> entry = iterator.next();
            SeaepMsgCtx failedMsg = entry.getValue();

            iterator.remove();
            log.info("retry {},{},{}",failedMsg.getMsg().getType(),failedMsg.getMsg().getSeaId().getSeaIdStr(), failedMsg.getMsg().getNa().toString());
            failedMsg.setRemainSendTimes(AppConfig.getSeaepRetryTimes());
            seaepService.sendSeaepMsg(failedMsg);
        }
    }

}
