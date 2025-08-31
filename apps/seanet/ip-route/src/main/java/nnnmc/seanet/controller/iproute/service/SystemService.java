package nnnmc.seanet.controller.iproute.service;

import nnnmc.seanet.controller.iproute.bean.AppAlarmType;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.HostProviderService;
import org.onosproject.task.TaskExecuteService;

/**
 * @author puhaiyang
 * @since 2023/11/23 10:35
 * <br>
 * SystemService
 * <pre>
 * include Northbound Service,SouthBound Service and other platform service
 * </pre>
 */
public interface SystemService extends TaskExecuteService {
    /**
     * getHostProviderService
     *
     * @return HostProviderService
     */
    HostProviderService getHostProviderService();

    /**
     * sendAlarm
     *
     * @param appAlarmType AppAlarmType
     * @param alarmContent alarmContent
     */
    void sendAlarm(AppAlarmType appAlarmType, String alarmContent);

    /**
     * 更新网关可达状态
     *
     * @param deviceId  deviceId
     * @param ipAddress gateway-ip
     * @param state     state,0:reachable
     */
    void updateGatewayState(DeviceId deviceId, IpAddress ipAddress, Integer state);
}
