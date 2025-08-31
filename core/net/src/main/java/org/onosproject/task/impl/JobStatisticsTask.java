package org.onosproject.task.impl;

import org.apache.commons.collections.CollectionUtils;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.Trigger;
import org.quartz.TriggerKey;
import org.quartz.impl.matchers.GroupMatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Set;

/**
 * <pre>
 *  统计平台任务数量和任务详细信息，60s统计一次，以INFO级别日志打印出来
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/20
 * @since SeaCentralCtl 1.4.0
 **/
public class JobStatisticsTask implements Runnable{

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(JobStatisticsTask.class);

    /**
     * 分割线
     */
    private static final String LINE = "----------------------------------------------------------\n";

    /**
     * 换行
     */
    private static final String ENTER = "\n";

    private static final String ENTER_TABLE = "\n\t";

    /**
     * 调度器实例
     */
    private Scheduler scheduler;

    /**
     * 构造
     *
     * @param scheduler 调度器
     */
    public JobStatisticsTask(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    public void run() {
        try {
            StringBuilder sb = new StringBuilder(LINE);
            sb.append("appWaittingTaskCount: ").append(ThreadPoolUtil.getWaittingTasks()).append(ENTER);
            GroupMatcher<JobKey> groupMatcher = GroupMatcher.anyGroup();
            Set<JobKey> jobKeys = scheduler.getJobKeys(groupMatcher);
            if (CollectionUtils.isEmpty(jobKeys)) {
                sb.append("Job count: 0").append(ENTER);
            }else{
                sb.append(String.format("Job count: %d\n", jobKeys.size()));
                for (JobKey jobKey : jobKeys) {
                    JobDetail jobDetail = scheduler.getJobDetail(jobKey);
                    if (Objects.isNull(jobDetail)) {
                        LOGGER.warn("job is canceled or deleted, jobkey={}", jobKey.toString());
                        continue;
                    }
                    if (Objects.isNull(jobDetail.getJobDataMap()) ||
                            Objects.isNull(jobDetail.getJobDataMap().get(TaskUtil.JOB_PARAM_NAME))) {
                        LOGGER.warn("no jobdetail in job data map, jobkey={}", jobKey.toString());
                        continue;
                    }
                    sb.append("Job Class: ")
                            .append(jobDetail.getJobDataMap().get(TaskUtil.JOB_PARAM_NAME).getClass().getName())
                            .append(ENTER).append("\t");
                    TriggerKey triggerKey = TriggerKey.triggerKey(jobKey.getName(),jobKey.getGroup());
                    sb.append("state: ").append(scheduler.getTriggerState(triggerKey)).append(ENTER_TABLE);
                    Trigger trigger = scheduler.getTrigger(triggerKey);
                    if (trigger != null ){
                        sb.append("previousFireTime: ").append(trigger.getPreviousFireTime()).append(ENTER_TABLE);
                        sb.append("nextFireTime: ").append(trigger.getNextFireTime()).append(ENTER_TABLE);
                        sb.append("startTime: ").append(trigger.getStartTime()).append(ENTER_TABLE);
                        sb.append("endTime: ").append(trigger.getEndTime()).append(ENTER_TABLE);
                        sb.append("misfireInstruction: ").append(trigger.getMisfireInstruction()).append(ENTER_TABLE);
                    }
                    sb.append(ENTER);
                }
                sb.append(LINE);
            }
            LOGGER.info("print job info:\n{}", sb.toString());
        } catch (Exception e) {
            LOGGER.error("Job statistics error", e);
        }
    }
}
