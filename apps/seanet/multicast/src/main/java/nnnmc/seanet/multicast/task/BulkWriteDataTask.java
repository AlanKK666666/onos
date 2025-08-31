package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.service.MulticastService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 同步缓存的seaIdInfo数据到数据库的定时任务
 */
public class BulkWriteDataTask implements Runnable {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private MulticastService multicastService;
    private final AtomicBoolean taskValid = new AtomicBoolean(true);

    private BulkWriteDataTask() {
    }

    public static BulkWriteDataTask valueOf(MulticastService multicastService) {
        BulkWriteDataTask bulkWriteDataTask = new BulkWriteDataTask();
        bulkWriteDataTask.multicastService = multicastService;
        return bulkWriteDataTask;
    }

    public void invalidTask() {
        taskValid.set(false);
    }

    public boolean taskValid() {
        return taskValid.get();
    }

    @Override
    public void run() {
        multicastService.bulkWriteSeaIdInfo();
    }
}
