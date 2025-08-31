package nnnmc.seanet.controller.iproute.service;

import com.fasterxml.jackson.databind.JsonNode;
import nnnmc.seanet.controller.iproute.bean.PingState;
import nnnmc.seanet.controller.iproute.bean.PingTask;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

/**
 * @author puhaiyang
 * @since 2023/11/15 19:39
 * PingService
 */
public interface PingService {
    /**
     * ping
     *
     * @param deviceId      deviceId
     * @param host          host
     * @param directForward directForward
     * @return result JsonNode
     */
    JsonNode ping(DeviceId deviceId, IpAddress host, boolean directForward);

    /**
     * ping,directForward=true
     *
     * @param deviceId deviceId
     * @param host     host
     * @return result JsonNode
     */
    JsonNode ping(DeviceId deviceId, IpAddress host);

    /**
     * pingAllRequest
     *
     * @param directForward directForward
     */
    void pingAllRequest(boolean directForward);

    /**
     * pingAllResponse
     *
     * @param filterPingTask filterPingTask
     * @return return specified filterPingTask`s pingResponse
     */
    JsonNode pingAllResponse(PingTask filterPingTask);

    /**
     * pingAllResponse
     *
     * @return pingAllResponse
     */
    JsonNode pingAllResponse();

    /**
     * 修改task的结果
     *
     * @param pingTask pingTask
     * @param state    state
     */
    void updateTaskState(PingTask pingTask, PingState state);

    /**
     * pingWithReachableProbe
     * @param deviceId deviceIdr
     * @param dstIpAddr dstIpAddr
     */
    boolean pingWithReachableProbe(DeviceId deviceId, IpAddress dstIpAddr);
}
