package nnnmc.p4.controller.fib.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpPrefix;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.DeviceId;

import nnnmc.p4.controller.fib.FibAdminService;

@Service
@Command(scope = "onos", name = "p4-fib-del",
         description = "Delete fib. Example: p4-fib-del pof:0000000000000001 10.100.0.0/24")
public class FibDelCommand extends AbstractShellCommand {
	private static final String FMT = "p4-fib-del %s %s";

    @Argument(index = 0, name = "deviceId", description = "DeviceId",
            required = true, multiValued = false)
    private String deviceIdString = null;
    
    @Argument(index = 1, name = "ipPrefix", description = "IpPrefix",
            required = false, multiValued = false)
    private String ipPrefixString = null;
    
    
    @Override
    protected void doExecute() {
    	FibAdminService fibAdminService = get(FibAdminService.class);
    	    
    	if(deviceIdString!=null){
    		DeviceId deviceId=DeviceId.deviceId(deviceIdString);
    		if(ipPrefixString!=null){
    			IpPrefix ipPrefix = IpPrefix.valueOf(ipPrefixString);    			
    			print(FMT, deviceIdString,ipPrefixString);
    			fibAdminService.adminDeleteByIpPrefix(deviceId, ipPrefix);
    		}else{
    			print(FMT, deviceIdString,"");    			
    			fibAdminService.adminDeleteByDeviceId(deviceId);    			
    		}			
		}    	
    }


}
