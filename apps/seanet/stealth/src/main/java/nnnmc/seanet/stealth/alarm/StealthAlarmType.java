package nnnmc.seanet.stealth.alarm;

import org.onosproject.alarm.IAlarmType;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public enum StealthAlarmType implements IAlarmType {

    CvtrsGNRSQueryNoResp(3500, "seanet.ctrl.alarm[StealthNRSQueryNoResp]","隐匿应用", "解析查询无响应"),
    CvtrsGNRSRegNoResp(3501, "seanet.ctrl.alarm[StealthNRSRegNoResp]","隐匿应用", "解析注册无响应"),
    CvtrsGNRSUnRegNoResp(3502, "seanet.ctrl.alarm[StealthNRSUnRegNoResp]","隐匿应用", "解析注销无响应"),
    CvtrsFlowRuleFailed(3503, "seanet.ctrl.alarm[StealthFlowRuleFailed]","隐匿应用", "隐匿表项下发失败告警"),
    ;

    /**
     * 告警ID，编号从2xx开始，代表控制器告警
     */
    private final int alarmId;

    private final String alarmKey;
    /**
     * 告警类别
     */
    private final String alarmCategory;

    /**
     * 告警标题
     */
    private final String alarmTitle;

    /**
     * 构造方法
     * @param alarmId       告警ID
     * @param alarmCategory 告警类别
     * @param alarmTitle    告警标题
     */
    StealthAlarmType(int alarmId, String alarmKey, String alarmCategory, String alarmTitle) {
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
    public String getAlarmCategory() {
        return this.alarmCategory;
    }

    @Override
    public String getAlarmTitle() {
        return this.alarmTitle;
    }

    @Override
    public String getAlarmKey(){
        return this.alarmKey;
    }
}
