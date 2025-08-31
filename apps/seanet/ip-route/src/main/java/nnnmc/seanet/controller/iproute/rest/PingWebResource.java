package nnnmc.seanet.controller.iproute.rest;

import com.fasterxml.jackson.databind.JsonNode;
import nnnmc.seanet.common.bean.CommonResponse;
import nnnmc.seanet.controller.iproute.service.PingService;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.rest.AbstractWebResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

/**
 * @author puhaiyang
 * @since 2023/12/06 10:23
 * Rest API for ping.
 */
@Path("")
public class PingWebResource extends AbstractWebResource {
    private static final Logger log = LoggerFactory.getLogger(PingWebResource.class);

    /**
     * pingall
     *
     * @param cmd resp: get pingAll response
     * @return response
     */
    @GET
    @Path("pingall")
    @Produces(MediaType.APPLICATION_JSON)
    public Response pingAll(@QueryParam("cmd") @DefaultValue("req") String cmd) {
        PingService pingService = get(PingService.class);
        if ("resp".equals(cmd)) {
            JsonNode result = pingService.pingAllResponse();
            return Response.ok(CommonResponse.success(result).toJson()).build();
        } else {
            pingService.pingAllRequest(false);
            return Response.ok(CommonResponse.success("ping success.").toJson()).build();
        }
    }

    /**
     * ping
     *
     * @param deviceId the target device
     * @param ip       the target ip
     * @return response
     */
    @GET
    @Path("ping")
    @Produces(MediaType.APPLICATION_JSON)
    public Response ping(@QueryParam("deviceId") String deviceId,
                         @QueryParam("ip") String ip) {
        if (deviceId == null || deviceId.isEmpty() || ip == null || ip.isEmpty()) {
            return Response.ok(CommonResponse.failed("ping deviceId and ip can not be null.").toJson()).build();
        }
        PingService pingService = get(PingService.class);
        DeviceId dId = DeviceId.deviceId(deviceId);
        IpAddress host = IpAddress.valueOf(ip);

        JsonNode result = pingService.ping(dId, host);
        return Response.ok(CommonResponse.success(result).toJson()).build();
    }
}
