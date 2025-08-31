package nnnmc.seanet.highrel.bean;

import org.onosproject.alarm.IAlarmType;

public enum HighRelAlarmType implements IAlarmType {
    HIGH_REL_TABLE_FULL(3700, "seanet.ctrl.alarm[HighRelEntryExceed]", "HighRel", "HighRelTableFull"),
    HIGH_REL_ENTRY_FAILED(3701, "seanet.ctrl.alarm[HighRelEntryFailed]", "HighRel", "HighRelEntryFailed");

    private final int alarmId;
    private final String alarmKey;
    private final String alarmCategory;
    private final String alarmTitle;

    HighRelAlarmType(int alarmId, String alarmKey, String alarmCategory, String alarmTitle) {
        this.alarmId = alarmId;
        this.alarmKey = alarmKey;
        this.alarmCategory = alarmCategory;
        this.alarmTitle = alarmTitle;
    }

    @Override
    public int getAlarmId() {
        return this.alarmId;
    }

    @Override
    public String getAlarmKey() {
        return this.alarmKey;
    }

    @Override
    public String getAlarmCategory() {
        return this.alarmCategory;
    }

    @Override
    public String getAlarmTitle() {
        return this.alarmTitle;
    }

}
