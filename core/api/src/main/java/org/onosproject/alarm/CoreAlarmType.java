package org.onosproject.alarm;

/**
 * <pre>
 *  控制器告警类型定义，属于平台告警的类型，均定义在此处
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/1
 * @since SeaCentralCtl 1.4.0
 **/
public enum CoreAlarmType implements IAlarmType{

    CTL_START(2000, "seanet.ctrl.alarm[CtlUp]","控制器", "控制器启动"),
    CTL_SHUTDOWN(2001, "seanet.ctrl.alarm[CtlDown]", "控制器", "控制器关闭"),
    CTL_APP_ACTIVE(2002, "seanet.ctrl.alarm[AppActivate]", "控制器", "加载应用"),
    CTL_APP_DEACTIVATE(2003, "seanet.ctrl.alarm[AppDeactivate]", "控制器", "卸载应用"),
    CTL_DEVICE_UP(2004, "seanet.ctrl.alarm[SWUp]", "控制器", "交换机上线"),
    CTL_DEVICE_DOWN(2005, "seanet.ctrl.alarm[SWDwon]", "控制器", "交换机离线"),
    CTL_DPID_CONFLICT(2006, "seanet.ctrl.alarm[DPIDConflict]", "控制器", "DPID冲突"),
    CTL_FILE_VALIDATE_FAILED(2007, "seanet.ctrl.alarm[SoftScriptVerifyFailed]", "控制器", "软件或脚本校验失败"),
    CTL_CONFIG_INCONSISTENT(2008, "seanet.ctrl.alarm[ConfigInconsistent]", "控制器", "配置文件不一致"),
    CTL_MAC_CONFLICT(2009, "seanet.ctrl.alarm[CoreMacConflict]","控制器", "平台mac地址冲突"),
    CTL_IP_CONFLICT(2010, "seanet.ctrl.alarm[CoreIpConflict]","控制器", "平台ip地址冲突"),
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
    private CoreAlarmType(int alarmId, String alarmKey, String alarmCategory, String alarmTitle) {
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
