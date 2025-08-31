package nnnmc.seanet.controller.rib.cli;

import java.util.Comparator;
import java.util.Set;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Sets;

import nnnmc.seanet.controller.api.RibAdminService;
import nnnmc.seanet.controller.api.RibEntry;

@Service
@Command(scope = "onos", name = "rib-list",
         description = "List routes of a device. For example: rib-list pof:0000000000000001")
public class RibListCommand extends AbstractShellCommand {
	private final Logger log = LoggerFactory.getLogger(getClass());
	
	private static final String DEVICE_ID = "DeviceId";
    private static final String NETWORK = "Network";
    private static final String NEXTHOP = "Next Hop";
    private static final String SOURCE = "Source";
    private static final String NODE = "Node";

    private static final String FORMAT_ROUTE = "%-24s %-18s %-15s  %s";
    private static final String FORMAT_ROUTE6 = "%-24s %-43s %-39s  %s";

    private static final String FORMAT_TABLE = "Table : %s";
    private Set<RibEntry> ipv4RibEntryset = Sets.newConcurrentHashSet();
    private Set<RibEntry> ipv6RibEntryset = Sets.newConcurrentHashSet();
    
	
    @Argument(index = 0, name = "uri", description = "Device ID",
            required = false, multiValued = false)
    private String uri = null;
    
    
    
    @Override
    protected void doExecute() {
    	RibAdminService ribAdminService = get(RibAdminService.class);

        // Print header
        print(FORMAT_TABLE, "IPv4");
        print(FORMAT_ROUTE, DEVICE_ID, NETWORK, NEXTHOP, SOURCE);
        
        // Print routing entries        
    	ribAdminService.adminList()
    	.stream()
    	.filter(entry -> ((uri==null) || ((uri!=null)&&(entry.deviceId().toString().equals(uri))))&& entry.prefix().isIp4())
    	.sorted(Comparator.comparing(r -> r.prefix().address()))
    	.forEach(route -> print(FORMAT_ROUTE, route.deviceId(),route.prefix(),route.nextHop()!=null?route.nextHop():"", route.source()));
    	print("");
    	
        // Print header
        print(FORMAT_TABLE, "IPv6");
        print(FORMAT_ROUTE6, DEVICE_ID, NETWORK, NEXTHOP, SOURCE);

        // Print routing entries        
    	ribAdminService.adminList()
    	.stream()
    	.filter(entry -> ((uri==null) || ((uri!=null)&&(entry.deviceId().toString().equals(uri)))) && entry.prefix().isIp6())
    	.sorted(Comparator.comparing(r -> r.prefix().address()))
    	.forEach(route -> print(FORMAT_ROUTE6, route.deviceId(),route.prefix(),route.nextHop()!=null?route.nextHop():"", route.source()));
    	print("");    
    	
    	printCount(ribAdminService.adminList());
    		
    }
    
    
    private void printCount(Set<RibEntry> entrySet){
    	
    	if(entrySet.isEmpty() || entrySet.size()==0) {
    		print("ribEntryCount=%d",entrySet.size());
    		return;
    	}
    	
    	for(RibEntry entry : entrySet) {
    		if(((uri==null) || ((uri!=null)&&(entry.deviceId().toString().equals(uri))))&& entry.prefix().isIp4()) {
    			ipv4RibEntryset.add(entry);
    		}
    		
    		if(((uri==null) || ((uri!=null)&&(entry.deviceId().toString().equals(uri)))) && entry.prefix().isIp6()){
    			ipv6RibEntryset.add(entry);
    		}
    	}
    	
    	 print("table=%s, ribEntryCount=%d", "IPv4", ipv4RibEntryset.size());
    	 print("");   
    	 print("table=%s, ribEntryCount=%d", "IPv6", ipv6RibEntryset.size());
    	 print("");   
    	 log.info("RibListCommand tableSize={}.",(ipv4RibEntryset.size()+ipv6RibEntryset.size()));
    }
    
}
