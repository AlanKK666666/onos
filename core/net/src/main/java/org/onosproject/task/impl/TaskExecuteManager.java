package org.onosproject.task.impl;

import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.TaskPriority;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.SchedulerFactory;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.impl.StdSchedulerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.Date;
import java.util.Dictionary;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.onlab.util.Tools.groupedThreads;
import static org.onosproject.task.impl.TaskExecuteManager.APP_THREAD_POOL_SIZE;

/**
 *  异步任务服务接口实现类
 *
 * @author luliangwei
 * @Date   2023/11/10
 */
@Component(
        immediate = true,
        service = TaskExecuteService.class,
        property = {
                "enableTaskCount" + ":String=" + "true",
                "appThreadPoolSize" + ":Integer=" + APP_THREAD_POOL_SIZE,
        }
)
public class TaskExecuteManager implements TaskExecuteService {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(TaskExecuteManager.class);

    /**
     * 配置文件
     */
    private static final String CONFIG_FILE = "/opt/SeaCentralCtlConfig/quartz.properties";

    /**
     * 应用线程池大小默认值
     */
    protected static final int APP_THREAD_POOL_SIZE = 10;

    /**
     * 旧的值
     */
    private static boolean enableTaskCountOld = TaskUtil.enableTaskCount;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    /**
     * 调度器工厂
     */
    private SchedulerFactory factory;
    /**
     * 调度器
     */
    private Scheduler scheduler;
    /**
     * 平台内部统计任务
     */
    private ScheduleTask statisticsInnerTask;

    /**
     * enable/disable statistics core task info
     */
    protected String enableTaskCount = "enableTaskCount";

    /**
     * app thread pool size, default:10
     */
    protected String appThreadPoolSize = "appThreadPoolSize";

    private ExecutorService alarmSendExecutor;

    private ExecutorService appTaskExecutor;

    private int appExecutorSize = APP_THREAD_POOL_SIZE;

    @Activate
    protected void active(ComponentContext context) {
        componentConfigService.registerProperties(getClass());
        alarmSendExecutor = Executors.newSingleThreadExecutor(
                groupedThreads("onos/taskmanager", "alarm-send-%d", LOGGER));
        appTaskExecutor = ThreadPoolUtil.createThreadPool(appExecutorSize,
                groupedThreads("onos/taskmanager", "app-task-%d", LOGGER));
        try {
            File file = new File(CONFIG_FILE);
            if (file.exists()) {
                factory = new StdSchedulerFactory(CONFIG_FILE);
            } else {
                LOGGER.warn("quartz config file :{} don't exists, use default config.", CONFIG_FILE);
                factory = new StdSchedulerFactory();
            }
            scheduler = factory.getScheduler();
            scheduler.start();
        } catch (SchedulerException e) {
            LOGGER.error("task manager initial scheduler failed.");
            throw new RuntimeException(e);
        }
        LOGGER.info("seanet task manager Started");
    }

    @Modified
    public void modified(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        int poolSize = Integer.parseInt(Tools.get(properties, appThreadPoolSize));
        if (poolSize != appExecutorSize) {
            LOGGER.info("appExecutorSize change to:{}, renew thread pool", poolSize);
            if (appTaskExecutor != null) {
                appTaskExecutor.shutdownNow();
                appTaskExecutor = null;
            }
            appTaskExecutor = ThreadPoolUtil.createThreadPool(appExecutorSize,
                    groupedThreads("onos/taskmanager", "app-task-%d", LOGGER));
        }
        TaskUtil.enableTaskCount = Boolean.parseBoolean(Tools.get(properties, enableTaskCount));
        LOGGER.info("task manager enableTaskCount change to : {}", TaskUtil.enableTaskCount);
        if (enableTaskCountOld == TaskUtil.enableTaskCount) {
            LOGGER.warn("task manager enableTaskCount not change, don't deal. old={}, new={}", enableTaskCountOld, TaskUtil.enableTaskCount);
            return;
        }
        enableTaskCountOld = TaskUtil.enableTaskCount;
        if (TaskUtil.enableTaskCount) {
            if (Objects.isNull(statisticsInnerTask)) {
                LOGGER.info("start statistics task when modify enableTaskCount=true");
                JobStatisticsTask statisticsTask = new JobStatisticsTask(scheduler);
                statisticsInnerTask = scheduleAtFixedRate(statisticsTask, 10, 60, TimeUnit.SECONDS);
            } else {
                LOGGER.info("enableTaskCount=true, and task != null");
            }
        } else {
            if (Objects.nonNull(statisticsInnerTask)) {
                statisticsInnerTask.cancel();
                statisticsInnerTask = null;
            }
        }
    }

    @Deactivate
    protected void deactivate() {
        LOGGER.info("deactive seanet task manager, shutting down thread pool");
        try {
            if (!Objects.isNull(statisticsInnerTask)) {
                statisticsInnerTask.cancel();
                statisticsInnerTask = null;
                LOGGER.info("cancel task manager statistics task.");
            }
            scheduler.shutdown();
            appTaskExecutor.shutdownNow();
            appTaskExecutor = null;
            alarmSendExecutor.shutdownNow();
            alarmSendExecutor = null;
            componentConfigService.unregisterProperties(getClass(), false);
        } catch (SchedulerException e) {
            LOGGER.error("task manager shutdown scheduler failed.");
            throw new RuntimeException(e);
        }
    }


    @Override
    public void execute(Runnable task, TaskPriority priority) {
        if (Objects.isNull(task) || Objects.isNull(priority)) {
            throw new NullPointerException("task or priority can't be null.");
        }
        switch (priority){
            case LEVEL_9:
                alarmSendExecutor.execute(task);
                break;
            case LEVEL_4:
                appTaskExecutor.execute(task);
                break;
            default:
                throw new IllegalArgumentException(String.format("Unsupported priority : %d", priority.getPriority()));
        }
    }

    @Override
    public ScheduleTask schedule(Runnable task) {
        if (Objects.isNull(task)) {
            throw new NullPointerException("task can't be null.");
        }
        JobDetail jobDetail = JobBuilder.newJob(CustomJob.class)
                .withIdentity(TaskUtil.genericTaskName(task), TaskUtil.GROUP_ONCE)
                .build();
        jobDetail.getJobDataMap().put(TaskUtil.JOB_PARAM_NAME, task);
        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(jobDetail.getKey().getName(), jobDetail.getKey().getGroup())
                .withPriority(TaskPriority.LEVEL_5.getPriority())
                .startNow()
                .build();
        try {
            scheduler.scheduleJob(jobDetail, trigger);
        } catch (Exception e) {
            LOGGER.error("execute task failed, taskName={}, group={}", jobDetail.getKey().getName(),
                    jobDetail.getKey().getGroup());
            throw new RuntimeException(e);
        }
        return new ScheduleTask(scheduler, jobDetail.getKey());
    }

    @Override
    public ScheduleTask schedule(Runnable task, int delay, TimeUnit timeUnit) {
        if (Objects.isNull(task)) {
            throw new NullPointerException("task can't be null.");
        }
        JobDetail jobDetail = JobBuilder.newJob(CustomJob.class)
                .withIdentity(TaskUtil.genericTaskName(task), TaskUtil.GROUP_ONCE_DELAY)
                .build();
        jobDetail.getJobDataMap().put(TaskUtil.JOB_PARAM_NAME, task);
        long time = System.currentTimeMillis() + TimeUnit.MILLISECONDS.convert(delay, timeUnit);
        Trigger trigger = TriggerBuilder.newTrigger()
                .withPriority(TaskPriority.LEVEL_6.getPriority())
                .withIdentity(jobDetail.getKey().getName(), jobDetail.getKey().getGroup())
                .startAt(new Date(time))
                .build();
        try {
            scheduler.scheduleJob(jobDetail, trigger);
        } catch (Exception e) {
            LOGGER.error("execute task failed, taskName={}, group={}", jobDetail.getKey().getName(),
                    jobDetail.getKey().getGroup());
            throw new RuntimeException(e);
        }
        return new ScheduleTask(scheduler, jobDetail.getKey());
    }

    @Override
    public ScheduleTask scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit) {
        if (Objects.isNull(task)) {
            throw new NullPointerException("task can't be null.");
        }
        JobDetail jobDetail = JobBuilder.newJob(CustomJob.class)
                .withIdentity(TaskUtil.genericTaskName(task), TaskUtil.GROUP_PERIOD)
                .build();
        jobDetail.getJobDataMap().put(TaskUtil.JOB_PARAM_NAME, task);
        long time = System.currentTimeMillis() + TimeUnit.MILLISECONDS.convert(initialDelay, unit);
        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(jobDetail.getKey().getName(), jobDetail.getKey().getGroup())
                .withPriority(TaskPriority.LEVEL_6.getPriority())
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInMilliseconds(TimeUnit.MILLISECONDS.convert(period, unit))
                        .repeatForever())
                .startAt(new Date(time))
                .build();
        try {
            scheduler.scheduleJob(jobDetail, trigger);
        } catch (Exception e) {
            LOGGER.error("execute task failed, taskName={}, group={}", jobDetail.getKey().getName(),
                    jobDetail.getKey().getGroup());
            throw new RuntimeException(e);
        }
        return new ScheduleTask(scheduler, jobDetail.getKey());
    }
}
