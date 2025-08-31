package org.onosproject.alarm;

/**
 * <pre>
 *  告警类型定义，此处仅定义告警类型的格式，具体的告警类型由应用或平台自己定义。
 *  如Init应用定义告警类型，示例：
 *  public enum InitAlarmType implements IAlarmType{
 *      UNKNOW(-1, "", "", "");
 *
 *      private final int alarmId;
 *      private final String alarmKey;
 *      private final String alarmCategory;
 *      private final String alarmTitle;
 *
 *      private InitAlarmType(int alarmId, String alarmKey, Strng alarmCategory, Strng alarmTitle){
 *          this.alarmId =alarmId;
 *          this.alarmCategory =alarmCategory;
 *          this.alarmTitle =alarmTitle;
 *      }
 *  }
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/1
 * @since SeaCentralCtl 1.4.0
 **/
public interface IAlarmType {
    /**
     * 获取告警ID
     * @return	告警ID
     */
    int getAlarmId();

    /**
     * 获取告警key，即zabbix服务端配置的告警item key
     *
     * @return
     */
    String getAlarmKey();

    /**
     * 获取告警类别
     * @return	告警类别
     */
    String getAlarmCategory();

    /**
     * 获取告警标题
     * @return	告警标题
     */
    String getAlarmTitle();
}
