package nnnmc.seanet.kvmConf.cli;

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
@Command(scope = "onos", name = "dr-add",
		description = "Adds a new configured interface for dynamic routing. For example: dr-add pof:00000000000003e8/4 ospfv2 area 2" )
public class DynamicRoutingInterfaceAddCommand extends AbstractShellCommand {
	private static final String FMT = "port %s add %s %s %s";
	
    @Argument(index = 0, name = "port",
            description = "Device port that the interface is associated with",
            required = true, multiValued = false)
    private String port = null;
    
    @Argument(index = 1, name = "option1", description = "For protocol now, ospfv2、ospfv3、isis",
            required = true)
    String option1 = null;
	
    @Argument(index = 2, name = "option2", description = "For type, eg: area",
            required = true)
    String option2 = null;
    
    @Argument(index = 3, name = "option3", description = "For type option, eg: area id for area type",
            required = true)
    String option3 = null;
    
    @Override
    protected void doExecute() {
    	DynamicRoutingService dynamicRoutingService = get(DynamicRoutingService.class);
    	dynamicRoutingService.adminAdd(new DynamicRoutingEntry(port, option1, option2, option3));
    	print(FMT, port, option1, option2, option3);
    }
}
