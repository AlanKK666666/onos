package nnnmc.seanet.controller.fib.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.DeviceId;

import nnnmc.seanet.controller.fib.FibAdminService;

@Service
@Command(scope = "onos", name = "entry-del",
         description = "Delete flow entry by Cookie. Example: entry-del pof:0000000000000001 356252449")

public class FlowEntryDelCommand extends AbstractShellCommand {
	
	private static final String FMT = "%s del flow entry -cookie %s : %s";
	
	@Argument(index = 0, name = "uri", description = "Device ID",
            required = true, multiValued = false)
    private String uri = null;
    
    @Argument(index = 1, name = "cookie", description = "Flow Entry Cookie",
            required = true)
    long cookie = 0;

    @Override
    protected void doExecute() {    	
    	FibAdminService fibAdminService = get(FibAdminService.class);
    	DeviceId deviceId=DeviceId.deviceId(uri);
    	boolean success = fibAdminService.adminDeleteByCookie(deviceId, cookie);
    	
    	if(success) {
    		print(FMT, uri,cookie,"success!");
    	}else {
    		print(FMT, uri,cookie,"fail!");
    	}
    }
}
