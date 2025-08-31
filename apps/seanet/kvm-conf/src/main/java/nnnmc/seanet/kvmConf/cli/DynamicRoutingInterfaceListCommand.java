package nnnmc.seanet.kvmConf.cli;

import java.util.Set;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import nnnmc.seanet.controller.api.DynamicRoutingEntry;
import nnnmc.seanet.controller.api.DynamicRoutingService;
import nnnmc.seanet.kvmConf.DynamicRoutingAdminService;

@Service
@Command(scope = "onos", name = "dr-list",
		description = "List configured interfaces for dynamic routing. For example:")
public class DynamicRoutingInterfaceListCommand extends AbstractShellCommand {
	
    @Override
    protected void doExecute() {
    	DynamicRoutingService dynamicRoutingService = get(DynamicRoutingService.class);
    	Set<DynamicRoutingEntry> sets = dynamicRoutingService.adminList();
    	for(DynamicRoutingEntry dynamicRoutingEntry : sets) {
    		print("port:" + dynamicRoutingEntry.getPort() + 
    				",option1:" + dynamicRoutingEntry.getOption1() 
    				+ ",option2:" + dynamicRoutingEntry.getOption2()
    				+ ",option3:" + dynamicRoutingEntry.getOption3());
    	}
    }
}
