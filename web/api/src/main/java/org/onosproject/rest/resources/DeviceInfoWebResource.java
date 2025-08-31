package org.onosproject.rest.resources;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Province;
import org.onosproject.net.device.DeviceInfoService;
import org.onosproject.rest.AbstractWebResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;

import static org.onlab.util.Tools.readTreeFromStream;
import static org.onlab.util.Tools.toHex;

/**
 * <pre>
 * deviceInfo web management
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.2.0.0
 **/
@Path("device-info")
public class DeviceInfoWebResource extends AbstractWebResource {

    /**
     * logger
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(DeviceInfoWebResource.class);

    private static final String DPID = "dpid";
    private static final String NODE_TYPE = "nodeType";
    private static final String UP_BANDWIDTH = "upBandwidth";
    private static final String DOWN_BANDWIDTH = "downBandwidth";

    private static final String PROVINCE = "province";

    /**
     * add deviceInfo,same as cli command: device-info-add
     *
     * @param stream    input json stream
     * @return  response
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response addDeviceInfo(InputStream stream) {
        DeviceInfoService deviceInfoService = get(DeviceInfoService.class);
        try {
            ObjectNode root = readTreeFromStream(mapper(), stream);
            long dpid = root.get(DPID).asLong();
            int nodeType = root.get(NODE_TYPE).asInt();
            int upBandwidth = root.get(UP_BANDWIDTH).asInt();
            int downBandwidth = root.get(DOWN_BANDWIDTH).asInt();
            int province = root.get(PROVINCE).asInt();
            Province provinceType = Province.getProvinceByCode(province);
            DeviceId deviceId = deviceId(dpid);
            if (Objects.isNull(deviceId)) {
                return Response.status(Response.Status.BAD_REQUEST).build();
            }
            deviceInfoService.add(deviceId, nodeType, upBandwidth, downBandwidth, provinceType.name());
            return Response.ok().build();
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
            return Response.status(Response.Status.BAD_REQUEST).allow(e.getMessage()).build();
        }
    }

    /**
     * delete deviceIndo ,same as cli command: device-info-remove
     *
     * @param id  pof device dpid
     * @return  response
     */
    @DELETE
    @Path("{dpid}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response removeDeviceInfo(@PathParam("dpid") long id) {
        try {
            DeviceId deviceId = deviceId(id);
            DeviceInfoService deviceInfoService = get(DeviceInfoService.class);
            deviceInfoService.remove(deviceId);
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
        return Response.ok().build();
    }

    /**
     * convert dpid to DeviceId
     *
     * @param dpid  dpid
     * @return  pof devce id
     */
    private DeviceId deviceId(long dpid) {
        try {
            URI uri = new URI("pof", toHex(dpid), null);
            return DeviceId.deviceId(uri);
        } catch (URISyntaxException e) {
            return null;
        }
    }
}
