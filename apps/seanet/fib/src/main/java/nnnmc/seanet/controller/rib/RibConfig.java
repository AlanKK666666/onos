package nnnmc.seanet.controller.rib;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.ImmutableSet;

import nnnmc.seanet.controller.api.RibEntry;

import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.config.Config;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Iterator;
import java.util.Set;


public class RibConfig extends Config<ApplicationId> {
	private static Logger log = LoggerFactory.getLogger(RibConfig.class);
	
	private static final String URI = "uri";
    private static final String PREFIX = "prefix";
    private static final String NEXTHOP = "nextHop";
    private static final String SOURCE = "source";

    public synchronized Set<RibEntry> getAll() {
        ImmutableSet.Builder<RibEntry> routes = ImmutableSet.builder();
        array.forEach(ribEntry -> {
            try {
            	DeviceId deviceId= DeviceId.deviceId(ribEntry.path(URI).asText());
                IpPrefix prefix = IpPrefix.valueOf(ribEntry.path(PREFIX).asText());
                
                IpAddress nextHop = null;
                if(!(ribEntry.path(NEXTHOP).asText() == null || ribEntry.path(NEXTHOP).asText().length() == 0)) {
                	nextHop = IpAddress.valueOf(ribEntry.path(NEXTHOP).asText());
                }
                RibEntry.Source source = RibEntry.Source.valueOf(ribEntry.path(SOURCE).asText());
                routes.add(new RibEntry(deviceId,source, prefix, nextHop));
            } catch (IllegalArgumentException e) {
            	log.error(e.getMessage(), e);
            }
        });
        return routes.build();
    }

    @Override
    public synchronized boolean isValid() {
        array.forEach(routeNode -> {
            if (!routeNode.isObject()) {
                throw new IllegalArgumentException("Not object node");
            }
            ObjectNode ribEntry = (ObjectNode) routeNode;
            isString(ribEntry, URI, FieldPresence.MANDATORY);
            isIpPrefix(ribEntry, PREFIX, FieldPresence.MANDATORY);
//            isIpAddress(ribEntry, NEXTHOP, FieldPresence.MANDATORY);
        });
        return true;
    }
    
    public synchronized void add(RibEntry ribEntry) {
    	if((ribEntry==null)||ribEntry.deviceId()==null||ribEntry.prefix()==null){
    		return;
    	}
        
    	del(ribEntry);
    	
        ObjectNode node = array.addObject();

        node.put(URI, ribEntry.deviceId().toString());
        node.put(PREFIX, ribEntry.prefix().toString());
        if(ribEntry.nextHop() == null) {
        	node.put(NEXTHOP, "");
        } else {
        	node.put(NEXTHOP, ribEntry.nextHop().toString());	
        }
        node.put(SOURCE, ribEntry.source().toString());
    }


    public synchronized void del(RibEntry ribEntry) {
        Iterator<JsonNode> it = array.iterator();
        while (it.hasNext()) {
            JsonNode node = it.next();
            if (node.path(URI).asText().equals(ribEntry.deviceId().toString()) && node.path(PREFIX).asText().equals(ribEntry.prefix().toString())) {
                it.remove();
                break;
            }
        }
    }
    
}
