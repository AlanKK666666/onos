package nnnmc.seanet.multicast.constant;

import org.onosproject.alarm.IAlarmType;

public enum MulticastAlarmType implements IAlarmType {
    SEAEPQUERY_NORESP(3400, "seanet.ctrl.alarm[McastNRSQueryNoResp]", "组播应用", "解析查询无响应"),
    SEAEPREGISTER_ERROR(3401, "seanet.ctrl.alarm[McastNRSRegNoResp]", "组播应用", "解析注册无响应"),
    JOIN_ERROR(3402, "seanet.ctrl.alarm[McastJoinFailed]", "组播应用", "组播加入失败"),
    HB_ABNORMAL(3403, "seanet.ctrl.alarm[McastHBAbnormal]", "组播应用", "组播心跳异常"),
    PRUNE_ABNORMAL(3404, "seanet.ctrl.alarm[McastPruneAbnormal]", "组播应用", "组播剪枝异常"),
    FLOW_RESIDUAL_IP_ABNORMAL(3405, "seanet.ctrl.alarm[McastFlowResidualIPAbnormal]", "组播应用", "组播残留IP异常"),
    FLOWRULE_ERROR(3406, "seanet.ctrl.alarm[McastFlowEntryFailed]", "组播应用", "组播表项或指令下发失败"),
    ;

    /**
     * 告警ID，编号从2xx开始，代表控制器告警
     */
    private final int alarmId;

    /**
     * 告警key，zabbix服务端配置的trapper采集key
     */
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
     * @param alarmKey      告警key
     * @param alarmCategory 告警类别
     * @param alarmTitle    告警标题
     */
    MulticastAlarmType(int alarmId, String alarmKey, String alarmCategory, String alarmTitle) {
        this.alarmId = alarmId;
        this.alarmCategory = alarmCategory;
        this.alarmTitle = alarmTitle;
        this.alarmKey = alarmKey;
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