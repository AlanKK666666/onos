package org.onosproject.cfg.impl;

import org.apache.commons.io.monitor.FileAlterationListener;
import org.apache.commons.io.monitor.FileAlterationMonitor;
import org.apache.commons.io.monitor.FileAlterationObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

/**
 * <pre>
 *  文件变化监控器，监听文件变化并同志FileListener进行相应处理
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/2/1
 * @since SeaCentralCtl 1.4.0
 **/
public class FileMonitor {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(FileMonitor.class);
    /**
     * 监控文件变化
     */
    private FileAlterationMonitor monitor;

    /**
     * 构造方法
     *
     * @param interval  监控文件的时间频率，单位：ms
     */
    public FileMonitor(long interval) {
        monitor = new FileAlterationMonitor(interval);
    }

    /**
     * 监控文件目录，支持监听文件/文件夹的变化
     *
     * @param path      需要监听的目录
     * @param listener  监听到变化后的处理
     */
    public void monitor(String path, FileAlterationListener listener) {
        FileAlterationObserver observer = new FileAlterationObserver(new File(path));
        observer.addListener(listener);
        monitor.addObserver(observer);
    }

    /**
     * 启动监听
     */
    public void start() {
        try {
            monitor.start();
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 停止监听
     */
    public void stop() {
        try {
            monitor.stop();
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }
}
