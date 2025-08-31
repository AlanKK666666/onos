package nnnmc.seanet.controller.rib.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.DeviceId;

import java.util.List;
import com.google.common.collect.Lists;

import org.onosproject.net.ConnectPoint;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;

import org.onlab.packet.Ethernet;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;

import nnnmc.seanet.controller.api.GateWayIpAdminService;

@Service
@Command(scope = "onos", name = "gateway-ip-del",
         description = "xxxxxxxxxxxxxxxxxxx")
public class GatewayIpDelCommand extends AbstractShellCommand {

	@Argument(index = 0, name = "device",
	        description = "device of the interface",
	        required = true, multiValued = false)
	private String device = null;
	@Argument(index = 1, name = "name",
	        description = "Interface name",
	        required = true, multiValued = false)
	private String name = null;
	    
	@Option(name = "-t", aliases = "--type",
	        description = "CDN address of the interface",
	        required = false, multiValued = false)
	private String type = "pe";
	
    @Override
    protected void doExecute() {
    	String connectPoint = type.equals("pe") ? device+"/65532" : device+"/65534";
    	GateWayIpAdminService gatewayService = get(GateWayIpAdminService.class);
        String result = gatewayService.delGateWay(
                ConnectPoint.deviceConnectPoint(connectPoint), name, type);
        print(result);
    }

}
