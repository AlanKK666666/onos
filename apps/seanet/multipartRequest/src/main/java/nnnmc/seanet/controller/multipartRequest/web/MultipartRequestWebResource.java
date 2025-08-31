package nnnmc.seanet.controller.multipartRequest.web;

import nnnmc.seanet.controller.api.CommonResponse;
import nnnmc.seanet.controller.multipartRequest.MultipartStatsService;
import nnnmc.seanet.controller.multipartRequest.bean.BeanConverter;
import nnnmc.seanet.controller.multipartRequest.bean.QueueStats;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.net.DeviceId;
import org.onosproject.rest.AbstractWebResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;
import java.util.stream.Collectors;

import static nnnmc.seanet.controller.multipartRequest.OsgiPropertyConstants.PORT_NO_DEFAULT;
import static nnnmc.seanet.controller.multipartRequest.OsgiPropertyConstants.QUEUE_ID_DEFAULT;

@Path("")
public class MultipartRequestWebResource extends AbstractWebResource {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Path("queue/stats")
    public Response getQueueStats(@QueryParam("deviceId") String deviceId) {
        MultipartStatsService multipartStatsService = get(MultipartStatsService.class);
        DeviceId device = DeviceId.deviceId(deviceId);
        List<OFStatistics> queueStats = multipartStatsService.queryQueueStats(device, PORT_NO_DEFAULT, QUEUE_ID_DEFAULT);

        if (queueStats == null || queueStats.isEmpty()) {
            return Response.ok(CommonResponse.success().toJson()).build();
        }
        List<QueueStats> statsList = queueStats.stream().map(stats -> BeanConverter.convertFrom((OFQueueStatisticsReply) stats))
                .collect(Collectors.toList());
        return Response.ok(CommonResponse.success(statsList).toJson()).build();
    }
}
