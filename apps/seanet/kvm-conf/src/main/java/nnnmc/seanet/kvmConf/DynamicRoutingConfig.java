package nnnmc.seanet.kvmConf;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.ImmutableSet;

import java.util.Iterator;
import java.util.Set;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.config.Config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.controller.api.DynamicRoutingEntry;

public class DynamicRoutingConfig extends Config<ApplicationId> {
	private static Logger log = LoggerFactory.getLogger(DynamicRoutingConfig.class);
	
	private static final String PORT = "port";
    private static final String OPTION1 = "option1";
    private static final String OPTION2 = "option2";
    private static final String OPTION3 = "option3";
    
	public void add(DynamicRoutingEntry dynamicRoutingEntry) {
		if((dynamicRoutingEntry.getPort() == null)
				|| (dynamicRoutingEntry.getOption1() == null)
				|| (dynamicRoutingEntry.getOption2() == null)
				|| (dynamicRoutingEntry.getOption3() == null)) {
			return;
		}
		
		del(dynamicRoutingEntry);
		
		ObjectNode node = array.addObject();
		node.put(PORT, dynamicRoutingEntry.getPort());
		node.put(OPTION1, dynamicRoutingEntry.getOption1());
		node.put(OPTION2, dynamicRoutingEntry.getOption2());
		node.put(OPTION3, dynamicRoutingEntry.getOption3());
	}
	
	public Set<DynamicRoutingEntry> getAll() {
		ImmutableSet.Builder<DynamicRoutingEntry> entries = ImmutableSet.builder();
		array.forEach(dynamicRoutingEntry -> {
			String port = dynamicRoutingEntry.path(PORT).asText();
			String option1 = dynamicRoutingEntry.path(OPTION1).asText();
			String option2 = dynamicRoutingEntry.path(OPTION2).asText();
			String option3 = dynamicRoutingEntry.path(OPTION3).asText();
			entries.add(new DynamicRoutingEntry(port, option1, option2, option3));
		});
		return entries.build();
	}
	
	public void del(DynamicRoutingEntry dynamicRoutingEntry) {
		Iterator<JsonNode> it = array.iterator();
		while(it.hasNext()) {
			JsonNode node = it.next();
			if(node.path(PORT).asText().equals(dynamicRoutingEntry.getPort()) && 
					node.path(OPTION1).asText().equals(dynamicRoutingEntry.getOption1()) && 
					node.path(OPTION2).asText().equals(dynamicRoutingEntry.getOption2()) &&
					node.path(OPTION3).asText().equals(dynamicRoutingEntry.getOption3())) {
				it.remove();
				break;
			}
		}
	}
}
