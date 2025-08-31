package nnnmc.seanet.kvmConf;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import nnnmc.seanet.controller.api.DynamicRoutingService;
import org.onlab.rest.BaseResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rest API for dynamic routing.
 */
@Path("fib")
public class DynamicRoutingResource extends BaseResource {

	private static AtomicInteger routeTableUpdateCount = new AtomicInteger(0);
	private static final Logger log = LoggerFactory.getLogger(DynamicRoutingResource.class);
	
    /**
     * Update the routing table.
     *
     * @param input JSON describing the routing table that will be updated
     * @return response 
     * @throws IOException if the JSON processing fails
     */
    @POST
    @Path("routetable")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response routeTableUpdate(@Context HttpServletRequest request, InputStream input) throws IOException {  
    	String remoteIp = request.getRemoteAddr();
    	ObjectMapper mapper = new ObjectMapper();
        JsonNode cfg = mapper.readTree(input);
        DynamicRoutingService dynamicRoutingApi = get(DynamicRoutingService.class);
        
        int count = routeTableUpdateCount.addAndGet(1);
        if((count%1000) == 1) {
        	log.info("routeTableUpdate, Date={}, count={}", new Date(), count);
        }	
        
        if(cfg == null) {
        	return Response.status(-1).build();
        }
        return Response.ok(dynamicRoutingApi.ribUpdate(Optional.ofNullable(cfg), remoteIp).toString()).build();
    }
    
}
