package nnnmc.seanet.controller.init;


import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.IAlarmType;

/**
 * @author xiewei
 * @since 2023/12/15 11:33
 * AppAlarmType
 */
public enum AppAlarmType implements IAlarmType {
    /**
     * INIT_FLOWRULE_TIMEOUT
     * flowrule下发超时
     */
    INIT_FLOWRULE_TIMEOUT(3100,"seanet.ctrl.alarm[InitFlowRuleTimeout]", AlarmInfo.AlarmLevel.CRITICAL, "initFlowRUleTimeOut"),
    /**
     * INIT_FLOWRULE_FAILED
     * flowrule下发失败
     */
    INIT_FLOWRULE_FAILED(3101,"seanet.ctrl.alarm[InitFlowRuleFailed]", AlarmInfo.AlarmLevel.CRITICAL, "initFlowRUleFailed");

    AppAlarmType(Integer alarmId, String alarmKey, AlarmInfo.AlarmLevel alarmLevel, String alarmTitle) {
        this.alarmId = alarmId;
        this.alarmKey = alarmKey;
        this.alarmLevel = alarmLevel;
        this.alarmTitle = alarmTitle;
    }

    private Integer alarmId;

    private String alarmKey;
    private AlarmInfo.AlarmLevel alarmLevel;
    private String alarmTitle;

    @Override
    public int getAlarmId() {
        return alarmId;
    }

    @Override
    public String getAlarmKey() {
        return alarmKey;
    }

    @Override
    public String getAlarmCategory() {
        return InitApp.getAppId().name();
    }

    @Override
    public String getAlarmTitle() {
        return alarmTitle;
    }

    public AlarmInfo.AlarmLevel getAlarmLevel() {
        return alarmLevel;
    }
}

