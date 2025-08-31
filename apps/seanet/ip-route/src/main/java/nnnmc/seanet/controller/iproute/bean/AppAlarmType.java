package nnnmc.seanet.controller.iproute.bean;

import nnnmc.seanet.controller.iproute.util.AppContextUtil;
import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.IAlarmType;

/**
 * @author puhaiyang
 * @since 2023/11/23 11:33
 * AppAlarmType
 */
public enum AppAlarmType implements IAlarmType {
    /**
     * DEVICE_PORT_UNAVAILABLE
     * 设备端口不可用
     */
    DEVICE_PORT_UNAVAILABLE(3200,"seanet.ctrl.alarm[PortDown]", AlarmInfo.AlarmLevel.CRITICAL, "device_port_unavailable"),
    /**
     * PORT_STATE_CHANGE
     * 端口不可用
     */
    PORT_STATE_CHANGE(3200,"seanet.ctrl.alarm[PortDown]", AlarmInfo.AlarmLevel.CRITICAL, "portStateChange"),
    /**
     * GATEWAY_UNREACHABLE
     * 网关不可达
     */
    GATEWAY_UNREACHABLE(3201, "seanet.ctrl.alarm[GatewayUnreachable]",AlarmInfo.AlarmLevel.MAJOR, "gatewayUnreachable"),
    /**
     * HOST_MAC_CONFLICT
     * 主机mac地址冲突
     */
    HOST_MAC_CONFLICT(3202, "seanet.ctrl.alarm[MACConflict]",AlarmInfo.AlarmLevel.CRITICAL, "hostMacConflict"),
    /**
     * HOST_MAC_CONFLICT
     * ip地址冲突
     */
    IP_CONFLICT(3203,"seanet.ctrl.alarm[IPConflict]", AlarmInfo.AlarmLevel.CRITICAL, "ipConflict"),
    /**
     * LITTLE_NODE_ADDR_CHANGE
     * 小节点集束地址变更
     */
    LITTLE_NODE_ADDR_CHANGE(3204, "seanet.ctrl.alarm[LittleNodeAddrChange]",AlarmInfo.AlarmLevel.WARNING, "LittleNodeAddrChange"),

    /**
     * HOST_LOCATION_MOVED
     * 主机移动
     */
    HOST_LOCATION_MOVED(3205,"seanet.ctrl.alarm[HostLocationChange]", AlarmInfo.AlarmLevel.CRITICAL, "hostLocationMoved"),
    /**
     * DEVICE_AVAILABLE_CHANGED
     * 设备可用状态变更
     */
    DEVICE_AVAILABLE_CHANGED(3206,"seanet.ctrl.alarm[DeviceAvailableChange]", AlarmInfo.AlarmLevel.CRITICAL, "deviceAvailableChanged"),
    /**
     * HOST_UNREACHABLE
     * 目标主机不可达
     */
    HOST_UNREACHABLE(3206,"seanet.ctrl.alarm[HostUnreachable]", AlarmInfo.AlarmLevel.CRITICAL, "HostUnreachable");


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
        return AppContextUtil.appName();
    }

    @Override
    public String getAlarmTitle() {
        return alarmTitle;
    }

    public AlarmInfo.AlarmLevel getAlarmLevel() {
        return alarmLevel;
    }
}
