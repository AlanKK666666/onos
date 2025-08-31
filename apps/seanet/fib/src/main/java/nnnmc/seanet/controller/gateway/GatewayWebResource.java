package nnnmc.seanet.controller.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import nnnmc.seanet.controller.api.CommonResponse;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.rest.AbstractWebResource;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import nnnmc.seanet.controller.api.GateWayIpAdminService;


/**
 * Rest API for gateway ip.
 */
@Path("gateway")
public class GatewayWebResource extends AbstractWebResource {
    /**
     * show gateway ip.
     *
     * @param deviceId describing the device that the rib list will be queried
     * @return response
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getGatewayIp(@QueryParam("deviceId") String deviceId) {
        GateWayIpAdminService gatewayService = get(GateWayIpAdminService.class);
        String result = gatewayService.showGateWay((deviceId == null || deviceId.isEmpty()) ? null : DeviceId.deviceId(deviceId));
        return Response.ok(CommonResponse.success(result).toJson()).build();
    }

    /**
     * Add gateway ip.
     *
     * @param input JSON describing the deviceId、interfaceName、type、mac、ips
     * @return response
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response gatewayIpAdd(InputStream input) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode cfg;
        String deviceIdStr;
        String interfaceName;
        String type = "pe";
        String mac = null;
        String vlan = null;
        VlanId vlanId = VlanId.NONE;
        List<String> ips = new ArrayList<>(2);
        try {
            cfg = mapper.readTree(input);
            deviceIdStr = cfg.get("deviceId").asText();
            interfaceName = cfg.get("interfaceName").asText();
        } catch (NullPointerException | IOException e) {
            return Response.ok(CommonResponse.failed("deviceId and interfaceName can not be null.").toJson()).build();
        }
        try {
            type = cfg.get("type") != null? cfg.get("type").asText():type;
            mac = cfg.get("mac") != null?  cfg.get("mac").asText(): null;
            JsonNode ipNode = cfg.get("ips");
            if(ipNode != null) {
	            if (ipNode.isArray()) {
	                ipNode.forEach(ip -> ips.add(ip.asText()));
	            } else if(ipNode.isTextual()) {
	                ips.add(ipNode.asText());
	            }
            }
            vlan = cfg.get("vlan") != null? cfg.get("vlan").asText() : null;
            vlanId = vlan == null ? VlanId.NONE : VlanId.vlanId(Short.parseShort(vlan));
        } catch (NullPointerException ignored) {}

        String connectPoint = "pe".equals(type) ? deviceIdStr + "/65532" : deviceIdStr + "/65534";
        MacAddress macAddr = mac == null ? null : MacAddress.valueOf(mac);
        List<InterfaceIpAddress> ipAddresses = ips.stream().map(InterfaceIpAddress::valueOf).collect(Collectors.toList());

        Interface intf = new Interface(interfaceName,
                ConnectPoint.deviceConnectPoint(connectPoint),
                ipAddresses, macAddr, vlanId);
        GateWayIpAdminService gatewayService = get(GateWayIpAdminService.class);
        String result = gatewayService.addGateWay(intf, type);

        return Response.ok(CommonResponse.success(result).toJson()).build();
    }

    /**
     * Delete gateway ip.
     *
     * @param input JSON describing the deviceId、interfaceName、type that the gatewayIp will be deleted
     * @return response
     */
    @DELETE
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response gatewayIpDel(InputStream input) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode cfg;
        String deviceIdStr;
        String interfaceName;
        String type;
        try {
            cfg = mapper.readTree(input);
            deviceIdStr = cfg.get("deviceId").asText();
            interfaceName = cfg.get("interfaceName").asText();
        } catch (NullPointerException | IOException e) {
            return Response.ok(CommonResponse.failed("deviceId and interfaceName can not be null.").toJson()).build();
        }
        try {
            type = cfg.get("type").asText();
        } catch (NullPointerException e) {
            type = "pe";
        }
        String connectPoint = "pe".equals(type) ? deviceIdStr + "/65532" : deviceIdStr + "/65534";

        GateWayIpAdminService gatewayService = get(GateWayIpAdminService.class);
        String result = gatewayService.delGateWay(ConnectPoint.deviceConnectPoint(connectPoint), interfaceName, type);
        return Response.ok(CommonResponse.success(result).toJson()).build();
    }
}
