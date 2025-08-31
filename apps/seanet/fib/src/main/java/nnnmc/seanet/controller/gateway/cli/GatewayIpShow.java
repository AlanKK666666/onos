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
@Command(scope = "onos", name = "gateway-ip-show",
         description = "xxxxxxxxxxxxxxxxxxx")
public class GatewayIpShow extends AbstractShellCommand {

	@Argument(index = 0, name = "device",
	        description = "device",
	        required = false, multiValued = false)
	private String device = null;

	    
    @Override
    protected void doExecute() {
    	GateWayIpAdminService gatewayService = get(GateWayIpAdminService.class);
    	String result =null;
    	if(null!=device) {
    		    result = gatewayService.showGateWay(
                DeviceId.deviceId(device));
    	}else {
    		 result = gatewayService.showGateWay(
    	                null);
    	}

        print(result);
    }

}
