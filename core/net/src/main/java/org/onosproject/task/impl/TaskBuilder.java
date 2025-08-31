package org.onosproject.task.impl;

import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;

import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * <pre>
 *  Job任务构造器
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/17
 * @since SeaCentralCtl 1.4.0
 **/
public class TaskBuilder {

    private Runnable cmd;

    private int delay;

    private int period;
    private TimeUnit unit;

    /**
     * 任务实例
     *
     * @param task  任务
     * @return  builder
     */
    public TaskBuilder withTask(Runnable task) {
        this.cmd = task;
        return this;
    }

    /**
     * 任务延迟执行的时间
     *
     * @param delay   延迟时间
     * @return  builder
     */
    public TaskBuilder withDelay(int delay) {
        this.delay = delay;
        return this;
    }

    /**
     * 任务重复的间隔
     *
     * @param period    间隔
     * @return  builder
     */
    public TaskBuilder withPeriod(int period) {
        this.period = period;
        return  this;
    }

    /**
     * 任务时间单位
     *
     * @param unit  时间单位ie
     * @return  builder
     */
    public TaskBuilder withTimeUnit(TimeUnit unit) {
        this.unit = unit;
        return this;
    }

    public JobDetail buildJobDetail() {
        JobDetail jobDetail = JobBuilder.newJob(null)
                .withIdentity("", "")
                .build();
        jobDetail.getJobDataMap().put("cmd", cmd);
        return jobDetail;
    }

    public Trigger buildTrigger() {
        long time = System.currentTimeMillis() + TimeUnit.MILLISECONDS.convert(delay, unit);
        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity("", "")
                .startAt(new Date(time))
                .withSchedule(SimpleScheduleBuilder.simpleSchedule())
                .build();
        return trigger;
    }

}
