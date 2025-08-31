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
package nnnmc.seanet.deviceInfo.webService;

import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.List;

import org.onosproject.rest.AbstractWebResource;
import org.onosproject.net.device.DeviceService;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import nnnmc.seanet.deviceInfo.DeviceInfoService;

import javax.servlet.http.HttpServletRequest;
import org.onosproject.net.Port;

import static org.onosproject.net.DeviceId.deviceId;
import org.onosproject.net.DeviceId;
import static com.google.common.base.Preconditions.checkNotNull;

import org.onosproject.net.Device;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("deviceStatus")
public class DeviceWebResource extends AbstractWebResource {
	private static final String INVALID_JSON = "Invalid JSON data";
	
	private static final Logger log = LoggerFactory.getLogger(DeviceWebResource.class);

	private static final String DEVICE_NOT_FOUND = "Device is not found";
	
	@POST
//	@Path("devices")
	
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
	public Response deviceStatus(@Context HttpServletRequest request, InputStream stream) throws IOException {
		log.info("device_status");
		JsonNode root = mapper().readTree(stream);
		
		DeviceService service = get(DeviceService.class);
		DeviceInfoService deviceInfoService = get(DeviceInfoService.class);
		Iterator<String> keys = root.fieldNames();

		while(keys.hasNext()) {      	
			DeviceId deviceId = deviceId(keys.next());
			Device device=service.getDevice(deviceId);
			if(device == null) {
				throw new IllegalArgumentException(DEVICE_NOT_FOUND);				
			}
			
		}  
		deviceInfoService.setDevice((ObjectNode)root);
		return Response.ok().build();		    
	}
	
    @GET
//    @Path("devices")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getDeviceStatus() {
    	log.info("get device_status");
    	DeviceService service = get(DeviceService.class);
    	Iterator<Device> devicesInIterator = service.getDevices().iterator();
    	
    	DeviceInfoService deviceInfoService = get(DeviceInfoService.class);
    	ObjectNode deviceObject = deviceInfoService.getDevice();
    	
    	ObjectNode deviceStatus = mapper().createObjectNode();
    	ArrayNode devices = mapper().createArrayNode();
    	
    	while(devicesInIterator.hasNext()) {
    		Device device = devicesInIterator.next();
    		String id = device.id().toString();
    		ObjectNode result = codec(Device.class).encode(device, this);
    		List<Port> ports = checkNotNull(service.getPorts(deviceId(id)), "Ports could not be retrieved");
			result.set("ports", codec(Port.class).encode(ports, this));
			
    		if(deviceObject.has(id)) {	
    			if(deviceObject.get(id).has("tables")) {
    				JsonNode tables = deviceObject.get(id).get("tables");
    				result.set("tables", tables);
    			}
    		}
    		devices.add(result);
    	}
    	
    	deviceStatus.put("devices", devices);
        return ok(deviceStatus.toString()).build();
    }
}

