package org.onosproject.task;

import java.util.concurrent.TimeUnit;

/**
 * 异步任务执行服务接口
 * 功能说明：
 *      1、支持执行异步任务
 *      2、支持执行定时任务
 *
 *  备注：
 *      1、目前线程池大小，任务队列长度属于预估值
 *      2、Runnable 任务目前采用原生接口，后续可考虑封装接口，以监控更多任务内容
 *
 * @author luliangwei
 * @date   2023年11月10日
 * @since  SeaCentralCtl_1.4.0
 */
public interface TaskExecuteService {


    /**
     * <pre>
     * 异步执行的任务，根据优先级分配任务到不同的线程池，主要支持三种类型的优先级：
     *
     * LEVEL_9:  供平台使用，平台用于执行异步发送告警，单先线程的线程池异步任务
     * LEVEL_4:  应用使用，用于执行异步执行的任务，这些任务不能是带有死循环的任务
     * </pre>
     * @param task          需要执行的异步任务
     * @param priority      任务优先级，优先级不同，走的线程池不同，谨慎使用
     * @throws IllegalArgumentException 优先级填错了会报此异常
     * @throws NullPointerException 入参为空会抛出该异常
     */
    void execute(Runnable task, TaskPriority priority);

    /**
     * <pre>
     * 异步执行任务，使用quartz调度，支持取消任务，该接口是为了兼容原有实现，不推荐使用
     * 任务默认优先级是：LEVEL_5
     * </pre>
     * @param task	需要执行的任务
     * @throws NullPointerException 当任务为null时抛出空指针异常
     * @throws RuntimeException 运行任务失败时，抛出此异常
     */
    ScheduleTask schedule(Runnable task);

    /**
     * <pre>
     * 延迟执行任务，仅执行一次，使用quartz调度，支持取消任务，但任务中不能包含有死循环的逻辑
     * 任务默认优先级: LEVEL_6
     * </pre>
     * @param task		待执行的任务
     * @param delay		延迟时间
     * @param timeUnit	时间单位
     * @throws NullPointerException 当任务为null时抛出空指针异常
     * @throws RuntimeException 运行任务失败时，抛出此异常
     */
    ScheduleTask schedule(Runnable task, int delay, TimeUnit timeUnit);

    /**
     * <pre>
     * 固定频率周期性执行任务，使用quartz调度，支持取消任务，但任务中不能包含有死循环的逻辑
     * 任务默认优先级: LEVEL_6
     * </pre>
     * @param task				待执行的任务
     * @param initialDelay		初次需要延迟执行的时间
     * @param period			任务执行间隔周期
     * @param unit				时间单位
     * @throws NullPointerException 当任务为null时抛出空指针异常
     * @throws RuntimeException 运行任务失败时，抛出此异常
     */
    ScheduleTask scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit);
}
