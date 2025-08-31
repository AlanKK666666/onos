package nnnmc.seanet.controller.multipartRequest.cli;

import nnnmc.seanet.controller.multipartRequest.MultipartStatsService;
import nnnmc.seanet.controller.multipartRequest.bean.BeanConverter;
import nnnmc.seanet.controller.multipartRequest.bean.QueueStats;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.net.DeviceId;

import java.util.List;

import static nnnmc.seanet.controller.multipartRequest.OsgiPropertyConstants.PORT_NO_DEFAULT;
import static nnnmc.seanet.controller.multipartRequest.OsgiPropertyConstants.QUEUE_ID_DEFAULT;

@Service
@Command(scope = "onos", name = "queue-stats",
        description = "list the queue stats to the port of a device. For example: queue-stats pof:0000000000000001 0 0")
public class QueryQueueStatsCommand extends AbstractShellCommand {

    private static final String PORT_NO = "PortNo";
    private static final String QUEUE_ID = "QueueId";
    private static final String TX_BYTES = "TransmitBytes";
    private static final String TX_PACKETS = "TransmitPackets";
    private static final String TX_ERRORS = "TransmitErrors";
    private static final String DURATION_SEC = "DurationSec";
    private static final String DURATION_NANO_SEC = "DurationNanoSec";
    private static final String REMAINING_LEN = "OccupiedDepth";
    private static final String USED_LEN = "MaxDepth";
    private static final String FMT = "%5s %5s %20s %20s %20s %20s %20s %5s %5s";

    @Argument(index = 0, name = "deviceId", description = "Device ID",
            required = true, multiValued = false)
    private String deviceId = null;

    @Argument(index = 1, name = "portNo", description = "Port No",
            required = false, multiValued = false)
    private String portNo = null;

    @Argument(index = 2, name = "queueId", description = "Queue ID",
            required = false, multiValued = false)
    private String queueId = null;

    @Override
    protected void doExecute() {
        MultipartStatsService multipartStatsService = get(MultipartStatsService.class);
        DeviceId deviceId = DeviceId.deviceId(this.deviceId);
        List<OFStatistics> reply = multipartStatsService.queryQueueStats(deviceId, PORT_NO_DEFAULT, QUEUE_ID_DEFAULT);

        print(FMT, PORT_NO, QUEUE_ID, TX_BYTES, TX_PACKETS, TX_ERRORS, DURATION_SEC, DURATION_NANO_SEC, REMAINING_LEN, USED_LEN);
        if (reply == null || reply.isEmpty()) {
            return;
        }
        for (OFStatistics stats : reply) {
            OFQueueStatisticsReply queueStats = (OFQueueStatisticsReply) stats;
            QueueStats result = BeanConverter.convertFrom(queueStats);
            print(FMT, result.getPortNumber(), result.getQueueId(), result.getTransmitBytes(),
                    result.getTransmitPackets(), result.getTransmitErrors(), result.getDurationSec(),
                    result.getDurationNanoSec(), result.getQueueProp().getOccupiedDepth(), result.getQueueProp().getMaxDepth());
        }
    }

}
