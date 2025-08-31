/**
 * Copyright (c) 2012, 2013, Huawei Technologies Co., Ltd.
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package nnnmc.seanet.controller.hca.rest;

import java.util.List;
import java.util.Set;

import org.onosproject.rest.AbstractWebResource;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
@Path("tables")
public final class TableWebResource extends AbstractWebResource{
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getTables() {
//    	 DeviceService service = get(DeviceService.class);
//    	 Iterable<Device> devices = service.getDevices();
//         if(devices.iterator().hasNext()) {
//        	 Device device = devices.iterator().next();
//	       	 Device de = nullIsNotFound(service.getDevice(device.id()), DEVICE_NOT_FOUND);
//	   	     List<Port> ports = checkNotNull(service.getPorts(de.id()), "Ports could not be retrieved");
//	   	     ObjectNode result = codec(Device.class).encode(de, this);
//	   	     result.set("ports", codec(Port.class).encode(ports, this));
//	   	     return ok(result).build();
//         }
    	ObjectNode node = getDeviceTables();
        return Response.status(200).entity(node).build();
		 
    }
    
    private ObjectNode getDeviceTables() {
        ObjectNode node = mapper().createObjectNode();
//        ObjectNode tables = mapper().createObjectNode();
//        ArrayNode matchList = mapper().createArrayNode();
//        
//        for(OFTableMod mod : Global.TABLESET) {
//        	ObjectNode table = mapper().createObjectNode();
//        	table.put("type", mod.getTableType().getValue());
//        	table.put("flowMetadataLen", mod.getFlowMetadataLen());
//        	for(OFMatch20 match : mod.getMatchFieldList()) {
//        		
//        	}
//        	
//        	String name = "table"+mod.getTableId().toString();
//        }
//        counterArray.add(counters);
//        node.put("v6-DHCP-Relay-Counter", counterArray);
        return node;
    }
}
