package nnnmc.seanet.controller.iproute.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import nnnmc.seanet.common.bean.CommonResponse;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.service.RibService;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;
import org.onosproject.rest.AbstractWebResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2023/12/06 10:23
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
        RibService ribService = get(RibService.class);

        String finalDeviceId = deviceId;
        List<RibEntry> ribEntries = ribService.list(null)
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
     * @onos.rsModel RibPut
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
        RibService ribService = get(RibService.class);
        ribService.add(new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, nextHop));
        log.info(sb.toString());
        return Response.ok(CommonResponse.success(sb.toString()).toJson()).build();
    }

    /**
     * Delete rib.
     *
     * @param deviceIdStr deviceId
     * @param prefixStr   prefix
     * @return 204 OK
     */
    @DELETE
    @Path("{deviceId}/{prefix}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response ribDel(@PathParam("deviceId") String deviceIdStr,
                           @PathParam("prefix") String prefixStr) {
        StringBuilder sb = new StringBuilder("delete a route.")
                .append("device:").append(deviceIdStr)
                .append(", ip prefix:").append(prefixStr);

        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpPrefix prefix = IpPrefix.valueOf(prefixStr);
        RibService ribService = get(RibService.class);
        ribService.del(new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, null));

        return Response.ok(CommonResponse.success(sb.toString()).toJson()).build();
    }
}
