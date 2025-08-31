package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import org.apache.commons.collections.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;

public class MulticastCtlTask implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(MulticastCtlTask.class);
    private MulticastService multicastService;

    private MulticastCtlTask() {
    }

    public static MulticastCtlTask valueOf(MulticastService multicastService) {
        Objects.requireNonNull(multicastService);
        MulticastCtlTask task = new MulticastCtlTask();
        task.multicastService = multicastService;
        return task;
    }

    public MulticastService getMulticastService() {
        return multicastService;
    }

    @Override
    public void run() {
        Map<TaskKey, MulticastCtlTaskEle> taskMap = multicastService.getAllCtlMsgTask();
        if (MapUtils.isEmpty(taskMap)) {
            return;
        }
        for (Map.Entry<TaskKey, MulticastCtlTaskEle> entry : taskMap.entrySet()) {
            TaskKey taskKey = entry.getKey();
            if (!ClusterHelper.isRoleMaster(taskKey.getDeviceId())) {
                taskMap.remove(taskKey);
                continue;
            }
            MulticastCtlTaskEle taskEle = entry.getValue();
            if (taskEle.canConsumer()) {
                log.trace("start to process:{}", taskKey);
                try {
                    taskEle.consume(multicastService);
                } catch (Exception e) {
                    StackTraceElement[] stackTrace = e.getStackTrace();
                    log.error("{} run error, e:{}, error at:{}",
                            taskKey, e, (stackTrace == null || stackTrace.length == 0) ? null : stackTrace[0]);
                }
                log.trace("process end:{}", taskKey);
            }
            if (taskEle.taskValid()) {
                continue;
            }
            MulticastCtlTaskEle currentTask = taskMap.get(taskKey);
            if (currentTask == taskEle) {
                // 判断还是不是之前的对象，避免同一个key被误删
                log.debug("task invalid:{}, remove.", taskKey);
                taskMap.remove(taskKey);
            }
        }
    }
}
