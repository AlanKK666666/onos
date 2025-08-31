package org.onosproject.task.impl;

import java.util.UUID;

/**
 * <pre>
 *  任务工具类，用于生存quartz任务的name和group
 *
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/17
 * @since SeaCentralCtl 1.4.0
 **/
public final class TaskUtil {

    /**
     * 任务统计开关
     */
    public static boolean enableTaskCount = false;

    /**
     * 仅执行一次，立即执行
     */
    public static final String GROUP_ONCE = "group-once";
    /**
     * 周期性执行的任务
     */
    public static final String GROUP_PERIOD = "group-period";
    /**
     * 仅执行一次，延迟
     */
    public static final String GROUP_ONCE_DELAY = "group-once-delay";

    /**
     * 任务参数名称
     */
    public static final String JOB_PARAM_NAME = "cmd";

    /**
     * 生成任务名称
     *
     * @param task  任务
     * @return  任务名称
     */
    public static String genericTaskName(Runnable task) {
        return "task-" + UUID.randomUUID();
    }

}
