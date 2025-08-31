package nnnmc.seanet.controller.rib.cli;

import com.fasterxml.jackson.databind.JsonNode;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.DeviceId;

import nnnmc.seanet.controller.rib.PingService;

@Service
@Command(scope = "onos", name = "ping", description = "Test the reachability of a host. For example: ping pof:0000000000000001 10.100.0.1")
public class RibPingCommand extends AbstractShellCommand {
    private static final String FMT = "%-20s %-39s %-39s %-11s";

    @Argument(index = 0, name = "uri", description = "Device ID", required = true, multiValued = false)
    private String uri = null;

    @Argument(index = 1, name = "host", description = "IP address of the host", required = true)
    String ipString = null;

    @Override
    protected void doExecute() {

        PingService pingService = get(PingService.class);
        DeviceId dId = DeviceId.deviceId(uri);
        IpAddress host = IpAddress.valueOf(ipString);
        JsonNode result=pingService.ping(dId, host);
        print(FMT, "DEVICEID", "SRC","DST","STATE");
        if(result!=null){
            for(int i=0;i<result.size();i++) {
                JsonNode node = result.get(i);
                String deviceId = node.get("deviceId").asText();
                String src = node.get("src").asText();
                String dst = node.get("dst").asText();
                boolean state = node.get("state").asBoolean();
                print(FMT, deviceId, src, dst, state ? "reachable" : "unreachable");
            }    
        }
        
    }

}
