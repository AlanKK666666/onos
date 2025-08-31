package org.onosproject.task.impl;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *  自定义Job实现类
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/17
 * @since SeaCentralCtl 1.4.0
 **/
@DisallowConcurrentExecution
public class CustomJob implements Job {
    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(CustomJob.class);

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        try {
            JobDetail jobDetail = jobExecutionContext.getJobDetail();
            JobDataMap dataMap = jobDetail.getJobDataMap();
            Runnable cmd = (Runnable) dataMap.get(TaskUtil.JOB_PARAM_NAME);
            if (cmd != null) {
                LOGGER.debug("job is running. name={}, group={}", jobDetail.getKey().getName(), jobDetail.getKey().getGroup());
                cmd.run();
            } else {
                LOGGER.error("task is null, job execute nothing, name={}, group={}", jobDetail.getKey().getName(),
                        jobDetail.getKey().getGroup());
            }
        } catch (Exception e) {
            LOGGER.error("task manager execute task error", e);
        }
    }
}
