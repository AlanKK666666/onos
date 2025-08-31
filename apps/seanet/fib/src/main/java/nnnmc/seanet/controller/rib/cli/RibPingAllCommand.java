package nnnmc.seanet.controller.rib.cli;

import com.fasterxml.jackson.databind.JsonNode;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;

import nnnmc.seanet.controller.rib.PingService;

@Service
@Command(scope = "onos", name = "pingall", description = "Test the reachability between gateways. For example: pingall")
public class RibPingAllCommand extends AbstractShellCommand {
    private static final String FMT = "%-20s %-39s %-39s %-11s";

    @Argument(index = 0, name = "cmd", description = "req/resp", required = false, multiValued = false)
    private String cmd = null;

    @Override
    protected void doExecute() {
        PingService pingService = get(PingService.class);
        if("resp".equals(cmd)){
            print(FMT, "DEVICEID", "SRC","DST","STATE");

            JsonNode result=pingService.pingAllResponse();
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
            
        }else{
            pingService.pingAllRequest();
        }     
    }

}
