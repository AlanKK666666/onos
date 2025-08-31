package org.onosproject.alarm;

import java.time.LocalDateTime;

/**
 * 告警信息
 *
 * @author luliangwei
 * @date 2023/11/13
 * @since SeaCentralCtl 1.4.0
 **/
public class AlarmInfo {

    /**
     * 告警类型
     */
    private IAlarmType type;
    /**
     * 告警级别
     */
    private AlarmLevel level;
    /**
     * 告警内容
     */
    private String content;
    /**
     * 告警时间
     */
    private LocalDateTime datetime;

    /**
     * 构造方法
     *
     * @param type          告警类型
     * @param level         告警级别
     * @param content       告警内容，告警详细内容
     */
    public AlarmInfo(IAlarmType type, AlarmLevel level, String content) {
        this.type = type;
        this.level = level;
        this.content = content;
        this.datetime = LocalDateTime.now();
    }

    /**
     * 告警级别定义
     */
    public enum AlarmLevel {
        /**
         * 未知级别
         */
        UNKNOWN,
        /**
         * 灾难
         */
        DISASTER,
        /**
         * 重要
         */
        CRITICAL,
        /**
         * 紧急
         */
        MAJOR,
        /**
         * 次要
         */
        WARNING,
        /**
         * 提醒
         */
        NOTICE;
    }

    public IAlarmType getType() {
        return type;
    }

    public void setType(IAlarmType type) {
        this.type = type;
    }

    public AlarmLevel getLevel() {
        return level;
    }

    public void setLevel(AlarmLevel level) {
        this.level = level;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getDatetime() {
        return datetime;
    }

    public void setDatetime(LocalDateTime datetime) {
        this.datetime = datetime;
    }
}
