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
@Command(scope = "onos", name = "gateway-ip-add",
         description = "xxxxxxxxxxxxxxxxxxx")
public class GatewayIpAddCommand extends AbstractShellCommand {

	@Argument(index = 0, name = "device",
	        description = "Device that the interface is associated with",
	        required = true, multiValued = false)
	private String device = null;
	@Argument(index = 1, name = "name", description = "Interface name",
	        required = true, multiValued = false)
	private String name = null;
	@Option(name = "-m", aliases = "--mac",
	        description = "MAC address of the interface",
	        required = false, multiValued = false)
	private String mac = null;
	@Option(name = "-i", aliases = "--ip",
	        description = "IP address configured on the interface\n" +
	        "(e.g. 10.0.1.1/24). Can be specified multiple times.",
	        required = false, multiValued = true)
	private String[] ips = null;
	
	@Option(name = "-t", aliases = "--type",
	        description = "CDN address of the interface",
	        required = false, multiValued = false)
	private String type = "pe";

	@Option(name = "-v", aliases = "--vlan",
	        description = "vlan id of the interface",
	        required = false, multiValued = false)
	private String vlan = null;
	
    @Override
    protected void doExecute() {
        GateWayIpAdminService gatewayService = get(GateWayIpAdminService.class);
        List<InterfaceIpAddress> ipAddresses = Lists.newArrayList();
        if (ips != null) {
            for (String strIp : ips) {
                ipAddresses.add(InterfaceIpAddress.valueOf(strIp));
            }
        }
        VlanId vlanId = vlan == null ? VlanId.NONE : VlanId.vlanId(Short.parseShort(vlan));
        String connectPoint = type.equals("pe") ? device+"/65532" : device+"/65534";
        MacAddress macAddr = mac == null ? null : MacAddress.valueOf(mac);
        Interface intf = new Interface(name,
                ConnectPoint.deviceConnectPoint(connectPoint),
                ipAddresses, macAddr, vlanId);
        
        
        
        print(gatewayService.addGateWay(intf,type));
    }

}
