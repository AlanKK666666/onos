package nnnmc.seanet.controller.fib.cli;

import java.util.Comparator;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;

import nnnmc.seanet.controller.fib.FibAdminService;


@Service
@Command(scope = "onos", name = "fib-list",
         description = "List fib. Example: fib-list pof:0000000000000001")
public class FibListCommand extends AbstractShellCommand {
	private static final String TABLE = "Table";
	private static final String ENTRY = "Entry";
	private static final String DEVICE_ID = "DeviceId";
	private static final String SELECTOR = "Selector";
	private static final String TREATMENT = "Treatment";

    private static final String FORMAT = "%-9s %-9s %-24s %-45s %-45s";
	
    @Argument(index = 0, name = "uri", description = "Device ID",
            required = false, multiValued = false)
    private String uri = null;
    
    @Argument(index = 1, name = "priority", description = "Priority",
            required = false, multiValued = false)
    private String priorityString = null;
    
    @Override
    protected void doExecute() {
    	FibAdminService fibAdminService = get(FibAdminService.class);
    	
    	int priority=0;
    	if(priorityString!=null && priorityString.length()>0){
    		priority=Integer.parseInt(priorityString);
    	}
    	
    	print(FORMAT,TABLE,ENTRY,DEVICE_ID,SELECTOR, TREATMENT);
    	fibAdminService.adminList(priority)
    	.stream()
    	.filter(entry -> uri==null || (uri!=null && entry.getDeviceId().toString().equals(uri)))
    	.sorted(Comparator.comparing(entry -> entry))
    	.forEach(entry -> {
    		print(FORMAT, entry.getTableId(),entry.getEntryId(),entry.getDeviceId(),entry.getSelector(), entry.getTreatment());            
        }); 
    	print("");
    }

}
