package org.onosproject.task.impl;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 该类弃用
 * 线程池工具类
 * 功能：
 *      1、创建创建线程池，配置线程池大小，队列长度等
 *      2、创建定时任务线程池
 *      3、自定义线程创建工厂
 *
 * @author luliangwei
 * @date 2023/11/10
 * @since SeaCentralCtl 1.4.0
 **/
public final class ThreadPoolUtil {

    /**
     * 核心线程数，这些线程即使在空闲时候也不会被回收
     */
    private static final int CORE_POOL_SIZE = 20;
    /**
     * 线程池中的最大线程数，当任务数量已放满队列，会分配新的线程，
     */
    private static final int MAX_POOL_SIZE = 40;
    /**
     * 空闲线程的存活时间
     */
    private static final int KEEP_ALIVE_TIME = 60;
    /**
     * 队列大小，如果任务数超过了线程最大值，则会将任务放入队列中
     */
    private static final int QUEUE_SIZE = Integer.MAX_VALUE;

    /**
     * 线程工作队列，默认是Integer.MAX_VALUE
     */
    private static BlockingQueue<Runnable> workQueue = new LinkedBlockingQueue<>(QUEUE_SIZE);

    /**
     * 丢弃策略：超过队列大小后，丢弃任务，
     */
    private static RejectedExecutionHandler rejectHandler = new ThreadPoolExecutor.AbortPolicy();

    /**
     * 创建线程池
     *
     * @param poolName 线程池名称
     * @return  线程池实例
     */
    public static ExecutorService creatPool(String poolName) {
        return new ThreadPoolExecutor(CORE_POOL_SIZE, MAX_POOL_SIZE, KEEP_ALIVE_TIME, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(), new DefaultThreadFactory(poolName), rejectHandler);
    }

    /**
     * 创建自定义线程池，核心线程默认20，如果传入的线程池大小 < 20，则核心线程数为传入的大小
     *
     * @param nThread   线程数量
     * @param factory   工厂
     * @return  自定义线程池
     */
    public static ExecutorService createThreadPool(int nThread, ThreadFactory factory) {
        if (nThread < CORE_POOL_SIZE) {
            return new ThreadPoolExecutor(nThread, nThread, KEEP_ALIVE_TIME, TimeUnit.SECONDS, workQueue,
                    factory, rejectHandler);
        }
        return new ThreadPoolExecutor(CORE_POOL_SIZE, nThread, KEEP_ALIVE_TIME, TimeUnit.SECONDS, workQueue,
                factory, rejectHandler);
    }

    /**
     * 获取线程池中当前等待的任务数
     *
     * @return  获取任务线程池中，当前等待的任务数量
     */
    public static int getWaittingTasks() {
        return QUEUE_SIZE - workQueue.remainingCapacity();
    }

    /**
     * 自定义工厂实现
     */
    private static class DefaultThreadFactory implements ThreadFactory {

        /**
         * 线程池自增ID
         */
        private static final AtomicInteger POOL_NUMBER = new AtomicInteger(1);
        /**
         * 线程分组
         */
        private final ThreadGroup group;
        /**
         * 每个线程的自增ID
         */
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        /**
         * 线程池名称前缀
         */
        private final String namePrefix;

        /**
         * 构造
         */
        DefaultThreadFactory(String name) {
            SecurityManager s = System.getSecurityManager();
            group = (s != null) ? s.getThreadGroup() : Thread.currentThread().getThreadGroup();
            namePrefix = name + "-" + POOL_NUMBER.getAndIncrement() + "-SeaThread-";
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(group, r, namePrefix + threadNumber.getAndIncrement(), 0);
            if (t.isDaemon()) {
                t.setDaemon(false);
            }
            if (t.getPriority() != Thread.NORM_PRIORITY) {
                t.setPriority(Thread.NORM_PRIORITY);
            }
            return t;
        }
    }
}
