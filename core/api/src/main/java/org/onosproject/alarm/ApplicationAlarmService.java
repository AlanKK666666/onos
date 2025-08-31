package org.onosproject.alarm;

/**
 * <pre>
 * 应用告警服务接口
 *
 * 功能：
 *      1、应用发起告警
 *      2、平台将告警信息通过zabbix-sender发送到zabbix-server端
 *  注意：
 *      1、zabbix-server端必须要配trapper类型的接收器，接受对应key的告警
 *  </pre>
 * @author luliangwei
 * @date 2023/11/13
 * @since SeaCentralCtl 1.4.0
 **/
public interface ApplicationAlarmService {

    /**
     * 发送告警
     *
     * @param alarmInfo 告警信息
     * @return  true-发送成功；false-发送失败
     */
    boolean sendAlarm(AlarmInfo alarmInfo);
}
