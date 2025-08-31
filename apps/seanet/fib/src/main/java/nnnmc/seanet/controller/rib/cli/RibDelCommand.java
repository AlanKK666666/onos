package nnnmc.seanet.controller.rib.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.DeviceId;

import nnnmc.seanet.controller.api.RibAdminService;
import nnnmc.seanet.controller.api.RibEntry;

import nnnmc.seanet.controller.util.CheckDevice;



@Service
@Command(scope = "onos", name = "rib-del",
         description = "Delete a route to device. For example: rib-del pof:0000000000000001 10.100.0.0/24 10.100.0.1")
public class RibDelCommand extends AbstractShellCommand {
	private static final String FMT = "%s route del -net %s gw %s";

    @Argument(index = 0, name = "uri", description = "Device ID",
            required = true, multiValued = false)
    private String uri = null;
    
    @Argument(index = 1, name = "prefix", description = "IP prefix of the route",
            required = true)
    String prefixString = null;

    @Argument(index = 2, name = "nextHop", description = "IP address of the next hop",
            required = false)
    String nextHopString = null;

    @Override
    protected void doExecute() {    	
    	RibAdminService ribAdminService = get(RibAdminService.class);
    	DeviceId deviceId=DeviceId.deviceId(uri);
        IpPrefix prefix = IpPrefix.valueOf(prefixString);
        
        IpAddress nextHop = null;
        if(!(nextHopString == null)) {
        	nextHop = IpAddress.valueOf(nextHopString);
        }
                ribAdminService.adminDel(new RibEntry(deviceId,RibEntry.Source.STATIC, prefix, nextHop));
                
                print(FMT, uri, prefixString, nextHopString);
    }


}
