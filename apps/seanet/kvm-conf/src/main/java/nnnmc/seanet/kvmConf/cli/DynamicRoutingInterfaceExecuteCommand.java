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
@Command(scope = "onos", name = "dr-execute",
		description = "execute")
public class DynamicRoutingInterfaceExecuteCommand extends AbstractShellCommand {
	private static final String FMT = "%s port add %s %s";
	
    @Argument(index = 0, name = "deviceId",
            description = "Device Id",
            required = true, multiValued = false)
    private String deviceId = null;
    
    @Override
    protected void doExecute() {
    	DynamicRoutingService dynamicRoutingService = get(DynamicRoutingService.class);
    	dynamicRoutingService.executeDynamicRoutingConfig(deviceId);
    }
}
