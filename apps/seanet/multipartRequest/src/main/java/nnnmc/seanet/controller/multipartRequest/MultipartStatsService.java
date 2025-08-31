package nnnmc.seanet.controller.multipartRequest;

import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.net.DeviceId;

import java.util.List;

/**
 * service for MultipartRequest
 */
public interface MultipartStatsService {
    /**
     * query queue stats for specified device and port
     *
     * @param deviceId describing the device to be queried.
     * @param portNo   describing the port to be queried.
     * @param queueId  describing the queue to be queried.
     * @return response
     */
    List<OFStatistics> queryQueueStats(DeviceId deviceId, int portNo, int queueId);
}
