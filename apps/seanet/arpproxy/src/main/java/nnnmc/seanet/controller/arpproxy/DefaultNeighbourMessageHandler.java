/*
 * Copyright 2016-present Open Networking Laboratory
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nnnmc.seanet.controller.arpproxy;

import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.neighbour.NeighbourMessageContext;
import org.onosproject.net.neighbour.NeighbourMessageHandler;
import org.onosproject.net.Host;
import org.onosproject.net.host.HostService;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * Default neighbour message handler which implements basic proxying on an 
 * L2 network (i.e. ProxyArp behaviour).
 */
public class DefaultNeighbourMessageHandler implements NeighbourMessageHandler {
	
	private final Logger log = LoggerFactory.getLogger(getClass());  
    private final InterfaceService interfaceService;  
    public DefaultNeighbourMessageHandler(InterfaceService interfaceService){
		this.interfaceService=interfaceService;
	}
    
    
    @Override
    public void handleMessage(NeighbourMessageContext context, HostService hostService) {  
    	log.info("start handle message");
    	// if sourceIP equals desIP, not handle
    	if (context.sender().equals(context.target())){ 
    		return; 
    	}
    	
    	log.info("context.inPort()={}, sourceIP={},  desIP={}.",context.inPort(),context.sender(),context.target());
    	
    	//get the type of message
        switch (context.type()) { 
        case REQUEST:      		
        		// See if we have the target host in the host store
                Optional<Host> host = hostService.getHostsByIp(context.target()).stream().findFirst();
                
                log.info("find host ###  host is not present= {}",host.isEmpty());
                
                if(host.isPresent()) {
                	DeviceId deviceId=host.get().location().deviceId();
                	ConnectPoint connectPoint=new ConnectPoint(deviceId,host.get().location().port());
                	if(context.inPort().deviceId().equals(deviceId)) {
                		Interface ifc=interfaceService.getMatchingInterface(context.target());
                		if(ifc!=null && ifc.connectPoint().equals(connectPoint)) {
                			context.reply(ifc.mac()); 
                			
     	        			log.info("return interface mac ={}",ifc.mac());
     	                   	return;
                		}
                	}	
                }
                break;
		default:
			break;
        }
    }   
}

 