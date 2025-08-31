package org.onosproject.alarm.impl;

import org.onosproject.alarm.AlarmInfo;

import java.util.Objects;

/**
 * <pre>
 *  告警信息包装类，将告警信息包装成固定格式
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/2
 * @since SeaCentralCtl 1.4.0
 **/
public class AlarmInfoWrapper {

    private static final String ALARM_FMT = "告警ID： %d\n告警类别: %s\n告警标题： %s\n" +
                                            "告警等级： %s\n告警内容： %s\n告警时间： %s";

    /**
     * 将告警信息包装成固定格式的字符串
     *
     * @param alarmInfo 告警信息
     * @return 包装后的字符串，如果参数为空，默认返回“empty”
     */
    public static String wrap(AlarmInfo alarmInfo) {
        if (Objects.nonNull(alarmInfo)) {
            return String.format(ALARM_FMT, alarmInfo.getType().getAlarmId(), alarmInfo.getType().getAlarmCategory(),
                    alarmInfo.getType().getAlarmTitle(), alarmInfo.getLevel().name(), alarmInfo.getContent(),
                    alarmInfo.getDatetime());
        }
        return "empty";
    }
}
