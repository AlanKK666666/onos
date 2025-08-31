package nnnmc.seanet.controller.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.ImmutableSet;

import java.util.Iterator;
import java.util.Set;

import org.onlab.packet.VlanId;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.config.Config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GateWayConfig extends Config<ApplicationId> {
	private static Logger log = LoggerFactory.getLogger(GateWayConfig.class);
	
    private static final String NAME = "name";
    private static final String MAC = "mac";
    private static final String IPS = "ips";
    private static final String TYPE = "type";
    private static final String CONNECTIONPOINT = "connectionPoint";
    private static final String VLAN = "vlan";
    
	public void add(GateWayEntry gateWayEntry) {
		if((gateWayEntry.getName() == null)
				|| (gateWayEntry.getConnectionPoint() == null)) {
			return;
		}

		del(gateWayEntry);
		
		ObjectNode node = array.addObject();
		node.put(NAME, gateWayEntry.getName());
		node.put(MAC, gateWayEntry.getMac());
		node.put(IPS, gateWayEntry.getIps());
		node.put(TYPE, gateWayEntry.getType());
		node.put(CONNECTIONPOINT, gateWayEntry.getConnectionPoint());
		node.put(VLAN, gateWayEntry.getVlan().toString());
		
	}
	
	public Set<GateWayEntry> getAll() {
		ImmutableSet.Builder<GateWayEntry> entries = ImmutableSet.builder();
		array.forEach(gateWayEntry -> {
			String name = gateWayEntry.path(NAME).asText();
			String mac = gateWayEntry.path(MAC).asText();
			String ips = gateWayEntry.path(IPS).asText();
			String type = gateWayEntry.path(TYPE).asText();
			String connectionPoint = gateWayEntry.path(CONNECTIONPOINT).asText();
			VlanId vlan = "".equals(gateWayEntry.path(VLAN).asText()) ? VlanId.NONE : VlanId.vlanId(gateWayEntry.path(VLAN).asText());
			entries.add(new GateWayEntry(vlan, name, mac, connectionPoint, type, ips));
		});
		return entries.build();
	}
	
	public void del(GateWayEntry gateWayEntry) {
		Iterator<JsonNode> it = array.iterator();
		while(it.hasNext()) {
			JsonNode node = it.next();
			if(node.path(NAME).asText().equals(gateWayEntry.getName()) && 
					node.path(TYPE).asText().equals(gateWayEntry.getType()) &&
					node.path(CONNECTIONPOINT).asText().equals(gateWayEntry.getConnectionPoint())) {
				it.remove();
				break;
			}
		}
	}
}
