package nnnmc.seanet.overlay;

import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.IAlarmType;

/**
 * @author xiewei
 * @since 2023/12/15 11:33
 * AppAlarmType
 */
public enum AppAlarmType implements IAlarmType {
    /**
     * OVERLAY_NEXTHOP_UNREACHABLE
     * flowrule下发超时
     */
    OVERLAY_NEXTHOP_UNREACHABLE(3300,"seanet.ctrl.alarm[OvlayNexthopUnreachable]", AlarmInfo.AlarmLevel.CRITICAL, "OvlayNexthopUnreachable"),
    /**
     * OVERLAY_FLOWTABLE_TIMOUT
     * flowrule下发失败
     */
    OVERLAY_FLOWTABLE_TIMOUT(3301,"seanet.ctrl.alarm[OvlayFlowTableTimeout]", AlarmInfo.AlarmLevel.CRITICAL, "OvlayFlowTableTimeout"),
    /**
     * OVERLAY_FLOWTABLE_FAILED
     * flowrule下发失败
     */
    OVERLAY_FLOWTABLE_FAILED(3302,"seanet.ctrl.alarm[OvlayFlowTableFailed]", AlarmInfo.AlarmLevel.CRITICAL, "OvlayFlowTableFailed"),
    /**
     * OVERLAY_NODE_DOWN
     * flowrule下发失败
     */
    OVERLAY_NODE_DOWN(3303,"seanet.ctrl.alarm[OvlayNodeDown]", AlarmInfo.AlarmLevel.CRITICAL, "OvlayNodeDown"),
    /**
     * OVERLAY_NODE_DOWN
     * flowrule下发失败
     */
    CONFIG_INCONSISTENT(2008,"seanet.ctrl.alarm[ConfigInconsistent]", AlarmInfo.AlarmLevel.CRITICAL, "CfgError");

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
        return Overlay.getAppId().name();
    }

    @Override
    public String getAlarmTitle() {
        return alarmTitle;
    }

    public AlarmInfo.AlarmLevel getAlarmLevel() {
        return alarmLevel;
    }
}


