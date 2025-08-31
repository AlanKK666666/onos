package nnnmc.seanet.controller.initA;

import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.IAlarmType;

public enum AppAlarmType implements IAlarmType {
    INIT_FLOWRULE_TIMEOUT(4100,"seanet.ctrl.alarm[InitAFlowRuleTimeout]", AlarmInfo.AlarmLevel.CRITICAL, "initAFlowRuleTimeout"),
    INIT_FLOWRULE_FAILED(4101,"seanet.ctrl.alarm[InitAFlowRuleFailed]", AlarmInfo.AlarmLevel.CRITICAL, "initAFlowRuleFailed");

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
    public int getAlarmId() { return alarmId; }

    @Override
    public String getAlarmKey() { return alarmKey; }

    @Override
    public String getAlarmCategory() { return InitAApp.getAppId().name(); }

    @Override
    public String getAlarmTitle() { return alarmTitle; }

    public AlarmInfo.AlarmLevel getAlarmLevel() { return alarmLevel; }
}
