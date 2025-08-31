package nnnmc.seanet.multicast.seaep;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * SeaepMsg定时任务，用于定时遍历seaMsgCache，使过期的key定时删除
 *
 * @author : heyishuai
 * @since : 2024/7/30 15:38
 */
public class SeaepMsgTask implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(SeaepMsgTask.class);
    private SeaepService seaepService;

    private SeaepMsgTask() {
    }

    public static SeaepMsgTask valueOf(SeaepService seaepService) {
        Objects.requireNonNull(seaepService);
        SeaepMsgTask task = new SeaepMsgTask();
        task.seaepService = seaepService;
        return task;
    }


    @Override
    public void run() {
        seaepService.getSeaepMsgCache().forEach((requestId, seaepMsgCtx) -> {
        });
    }
}
