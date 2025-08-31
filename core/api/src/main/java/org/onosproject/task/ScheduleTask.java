package org.onosproject.task;

import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.TimerTask;

/**
 * 返回给应用的任务，应用使用该对象调用cancel()方法停止任务并删除任务
 *
 * @author luliangwei
 * @date 2023/11/11
 * @since SeaCentralCtl 1.4.0
 **/
public class ScheduleTask extends TimerTask {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(ScheduleTask.class);
    /**
     * 任务调度器
     */
    private Scheduler scheduler;
    /**
     * 任务的KEY
     */
    private JobKey jobKey;

    /**
     * 构造方法
     * @param scheduler 调度器
     * @param jobKey    任务标识
     */
    public ScheduleTask(Scheduler scheduler, JobKey jobKey) {
        this.scheduler = scheduler;
        this.jobKey = jobKey;
    }

    @Override
    public boolean cancel() {
        LOGGER.info("user cancel task, name={}, group={}", jobKey.getName(), jobKey.getGroup());
        try {
            scheduler.pauseJob(jobKey);
            scheduler.deleteJob(jobKey);
        } catch (Exception e) {
            LOGGER.error("user cancel task failed, name={}, group={}", jobKey.getName(), jobKey.getGroup());
        }
        return true;
    }

    @Override
    public void run() {

    }

}
