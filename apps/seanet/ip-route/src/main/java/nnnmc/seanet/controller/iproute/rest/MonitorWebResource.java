package nnnmc.seanet.controller.iproute.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import nnnmc.seanet.common.bean.CommonResponse;
import nnnmc.seanet.controller.iproute.bean.SystemEnv;
import nnnmc.seanet.controller.iproute.service.MonitorService;
import org.onlab.packet.IpAddress;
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
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2023/12/06 10:23
 * Rest API for monitor.
 */
@Path("monitor")
public class MonitorWebResource extends AbstractWebResource {
    private static final Logger log = LoggerFactory.getLogger(MonitorWebResource.class);


    /**
     * Get the systemEnv list.
     */
    @GET
    @Path("systemEnv/list")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getRibs(@QueryParam("deviceId") @DefaultValue("") String deviceId) {
        MonitorService monitorService = get(MonitorService.class);

        List<SystemEnv> ribEntries = monitorService.listSystemEnv(null)
                .stream()
                .filter(entry -> deviceId == null || "".equals(deviceId) || entry.getDeviceId().toString().equals(deviceId))
                .collect(Collectors.toList());

        return Response.ok(CommonResponse.success(ribEntries).toJson()).build();
    }

    /**
     * Add system env.
     */
    @POST
    @Path("systemEnv/add")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response systemEnvAdd(InputStream input) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode cfg;
        String deviceIdStr;
        String hostIpAddrStr;
        try {
            cfg = mapper.readTree(input);
            deviceIdStr = cfg.get("deviceId").asText();
        } catch (NullPointerException | IOException e) {
            return Response.ok(CommonResponse.failed("deviceId and prefix can not be null.").toJson()).build();
        }
        try {
            hostIpAddrStr = cfg.get("hostIpAddr").asText();
        } catch (NullPointerException e) {
            hostIpAddrStr = null;
        }
        StringBuilder sb = new StringBuilder("add a system env.")
                .append("device:").append(deviceIdStr)
                .append(", hostIpAddr:").append(hostIpAddrStr);

        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpAddress hostAddr = null;
        if (hostIpAddrStr != null) {
            hostAddr = IpAddress.valueOf(hostIpAddrStr);
        }
        MonitorService monitorService = get(MonitorService.class);
        monitorService.addSystemEnv(deviceId, hostAddr);
        log.info(sb.toString());
        return Response.ok(CommonResponse.success(sb.toString()).toJson()).build();
    }

    /**
     * Delete systemEnv.
     */
    @DELETE
    @Path("systemEnv/delete")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response systemEnvDel(InputStream input) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode cfg;
        String deviceIdStr;
        String hostIpAddrStr;
        try {
            cfg = mapper.readTree(input);
            deviceIdStr = cfg.get("deviceId").asText();
        } catch (NullPointerException | IOException e) {
            return Response.ok(CommonResponse.failed("deviceId and prefix can not be null.").toJson()).build();
        }
        try {
            hostIpAddrStr = cfg.get("hostIpAddr").asText();
        } catch (NullPointerException e) {
            hostIpAddrStr = null;
        }
        StringBuilder sb = new StringBuilder("delete a systemEnv.")
                .append("device:").append(deviceIdStr)
                .append(", hostIp:").append(hostIpAddrStr);

        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpAddress hostIp = null;
        if (hostIpAddrStr != null) {
            hostIp = IpAddress.valueOf(hostIpAddrStr);
        }
        MonitorService monitorService = get(MonitorService.class);
        monitorService.delSystemEnv(deviceId,hostIp);

        return Response.ok(CommonResponse.success(sb.toString()).toJson()).build();
    }
}
