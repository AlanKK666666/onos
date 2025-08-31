package nnnmc.seanet.controller.multipath.beans;

import org.onosproject.alarm.IAlarmType;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/12
 * @since SeaCentralCtl 1.4.0
 **/
public enum MultipathAlarmType implements IAlarmType {

    ADD_FLOW_ENTRY_FAILED(3601, "seanet.ctrl.alarm[MpathAddEntryFailed]", "org.onosproject.seanet.multipath", "AddEntryFailed"),
    SEAEP_QUERY_NO_RESP(3603, "seanet.ctrl.alarm[MpathNRSQueryNoResp]","org.onosproject.seanet.multipath", "SeaepQueryNoResp"),
    SEAEP_REGISTER_NO_RESP(3604, "seanet.ctrl.alarm[MpathNRSRegNoResp]","org.onosproject.seanet.multipath", "SeaepRegNoResp"),
    ;

    private int alarmId;

    private String alarmKey;

    private String alarmCategory;

    private String alarmTitle;

    private MultipathAlarmType(int alarmId, String alarmKey, String category, String title) {
        this.alarmId = alarmId;
        this.alarmCategory = category;
        this.alarmKey = alarmKey;
        this.alarmTitle = title;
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
