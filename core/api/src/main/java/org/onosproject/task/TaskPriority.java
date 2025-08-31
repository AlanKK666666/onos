package org.onosproject.task;

/**
 * <pre>
 *  平台执行任务优先级定义，以下是优先级说明，请在调用时确认正确使用优先级
 *  LEVEL_9： 平台使用，单线程执行的异步任务，线程池大小：1
 *  LEVEL_6： 预留。应用使用/平台使用，定时任务和延迟任务，使用quartz线程池，大小支持配置，默认：10
 *  LEVEL_5： 预留。应用使用，可取消的立即执行的任务，使用quartz线程池（不推荐使用，此处仅为兼容原有接口）
 *  LEVEL_4： 应用使用，异步执行任务的线程池，线程池大小支持配置，默认：40（核心线程10个）
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/23
 * @since SeaCentralCtl 1.4.0
 **/
public enum TaskPriority {
    LEVEL_9(9),

    LEVEL_6(6),

    LEVEL_5(5),

    LEVEL_4(4);

    private int priority;

    TaskPriority(int priority) {
        this.priority = priority;
    }

    public int getPriority() {
        return priority;
    }
}
