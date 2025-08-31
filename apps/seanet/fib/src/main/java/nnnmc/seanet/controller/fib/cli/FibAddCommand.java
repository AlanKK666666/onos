package nnnmc.seanet.controller.fib.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.ConnectPoint;


import nnnmc.seanet.controller.fib.FibAdminService;
import nnnmc.seanet.controller.util.CheckDevice;

@Service
@Command(scope = "onos", name = "fib-add",
         description = "Add fib. Example: fib-add pof:0000000000000001/1 10.100.0.0/24 pof:0000000000000001/2 00:11:22:33:44:55")
public class FibAddCommand extends AbstractShellCommand {
	private static final String FMT = "fib-add %s %s %s %s";
	private static final String FMT_E = "fib-add -e %s %s %s %s %s";
	
    @Argument(index = 0, name = "inport", description = "Inport",
            required = true, multiValued = false)
    private String inportString = null;
    
    @Argument(index = 1, name = "prefix", description = "IpPrefix",
            required = true)
    private String prefixString = null;
    
    @Argument(index = 2, name = "outport", description = "Outport",
            required = true, multiValued = false)
    private String outportString = null;
    
    @Argument(index = 3, name = "nexthop", description = "Nexthop MacAddress",
            required = true)
    private String nextHopString = null;
    
    @Option(name = "-e", aliases = "--ethertype",
            description = "Ethernet Type. [none,vlan,qinq]",
            required = false, multiValued = false)
    private String ethertype = null;
    

    @Override
    protected void doExecute() {
    	FibAdminService fibAdminService = get(FibAdminService.class);
    	ConnectPoint inport=ConnectPoint.deviceConnectPoint(inportString);
    	IpPrefix prefix = IpPrefix.valueOf(prefixString);
    	ConnectPoint outport=ConnectPoint.deviceConnectPoint(outportString);
    	MacAddress nexthop=MacAddress.valueOf(nextHopString);
    	
//    	fibAdminService.adminAdd(inport,prefix, outport, nexthop);
    	
    	print(FMT_E,inportString,prefixString, outportString,nextHopString);
    	
    }


}
