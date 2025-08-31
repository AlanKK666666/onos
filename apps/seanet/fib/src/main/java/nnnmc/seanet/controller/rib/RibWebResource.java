package nnnmc.seanet.controller.rib;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import nnnmc.seanet.controller.api.CommonResponse;
import nnnmc.seanet.controller.api.RibAdminService;
import nnnmc.seanet.controller.api.RibEntry;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;
import org.onosproject.rest.AbstractWebResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.GET;
import javax.ws.rs.DELETE;
import javax.ws.rs.Path;
import javax.ws.rs.QueryParam;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Rest API for rib.
 */
@Path("rib")
public class RibWebResource extends AbstractWebResource {
    private static final Logger log = LoggerFactory.getLogger(RibWebResource.class);

    /**
     * Get the rib list.
     *
     * @param deviceId describing the deviceId that the rib list will be queried
     * @return response
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getRibs(@QueryParam("deviceId") @DefaultValue("") String deviceId) {
        RibAdminService ribAdminService = get(RibAdminService.class);

        String finalDeviceId = deviceId;
        List<RibEntry> ribEntries = ribAdminService.adminList()
                .stream()
                .filter(entry -> finalDeviceId == null || "".equals(finalDeviceId) || entry.deviceId().toString().equals(finalDeviceId))
                .sorted(Comparator.comparing(entry -> entry.prefix().address()))
                .collect(Collectors.toList());

        return Response.ok(CommonResponse.success(ribEntries).toJson()).build();
    }

    /**
     * Add rib.
     *
     * @param input JSON describing the deviceId、prefix、nextHop that the rib will be added
     * @return response
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response ribAdd(InputStream input) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode cfg;
        String deviceIdStr;
        String prefixStr;
        String nextHopStr;
        try {
            cfg = mapper.readTree(input);
            deviceIdStr = cfg.get("deviceId").asText();
            prefixStr = cfg.get("prefix").asText();
        } catch (NullPointerException | IOException e) {
            return Response.ok(CommonResponse.failed("deviceId and prefix can not be null.").toJson()).build();
        }
        try {
            nextHopStr = cfg.get("nextHop").asText();
        } catch (NullPointerException e) {
            nextHopStr = null;
        }
        StringBuilder sb = new StringBuilder("add a route.")
                .append("device:").append(deviceIdStr)
                .append(", ip prefix:").append(prefixStr)
                .append(", nextHop:").append(nextHopStr);

        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpPrefix prefix = IpPrefix.valueOf(prefixStr);
        IpAddress nextHop = null;
        if (nextHopStr != null) {
            nextHop = IpAddress.valueOf(nextHopStr);
        }
        RibAdminService ribAdminService = get(RibAdminService.class);
        ribAdminService.adminAdd(new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, nextHop));
        log.info(sb.toString());
        return Response.ok(CommonResponse.success(sb.toString()).toJson()).build();
    }

    /**
     * Delete rib.
     *
     * @param input JSON describing the deviceId、prefix、nextHop that the fib list will be queried
     * @return response
     */
    @DELETE
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response ribDel(InputStream input) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode cfg;
        String deviceIdStr;
        String prefixStr;
        String nextHopStr;
        try {
            cfg = mapper.readTree(input);
            deviceIdStr = cfg.get("deviceId").asText();
            prefixStr = cfg.get("prefix").asText();
        } catch (NullPointerException | IOException e) {
            return Response.ok(CommonResponse.failed("deviceId and prefix can not be null.").toJson()).build();
        }
        try {
            nextHopStr = cfg.get("nextHop").asText();
        } catch (NullPointerException e) {
            nextHopStr = null;
        }
        StringBuilder sb = new StringBuilder("delete a route.")
                .append("device:").append(deviceIdStr)
                .append(", ip prefix:").append(prefixStr)
                .append(", nextHop:").append(nextHopStr);

        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpPrefix prefix = IpPrefix.valueOf(prefixStr);
        IpAddress nextHop = null;
        if (nextHopStr != null) {
            nextHop = IpAddress.valueOf(nextHopStr);
        }
        RibAdminService ribAdminService = get(RibAdminService.class);
        ribAdminService.adminDel(new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, nextHop));

        return Response.ok(CommonResponse.success(sb.toString()).toJson()).build();
    }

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
            pingService.pingAllRequest();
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
