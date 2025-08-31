package nnnmc.seanet.controller.iproute.cli.ping;


import com.fasterxml.jackson.databind.JsonNode;
import nnnmc.seanet.controller.iproute.bean.PingState;
import nnnmc.seanet.controller.iproute.service.PingService;
import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;

/**
 * @author puhaiyang
 * @since 2023/11/20 17:23
 * PingAllCommand
 */
@Service
@Command(scope = "onos", name = "pingall", description = "Test the reachability between gateways. For example: pingall")
public class PingAllCommand extends AbstractShellCommand {
    private static final String FMT = "%-20s %-39s %-39s %-15s %-6s";

    protected PingService pingService;

    @Argument(index = 0, name = "cmd", description = "req/resp", required = false, multiValued = false)
    String cmd = null;

    @Option(name = "-d", aliases = "--direct",
            description = "direct forward,skip pipeline",
            required = false, multiValued = false)
    boolean directForward = false;

    private void initServiceIfNull() {
        if (pingService == null) {
            pingService = get(PingService.class);
        }
    }

    @Override
    protected void doExecute() {
        initServiceIfNull();
        if ("resp".equals(cmd)) {
            print(FMT, "DEVICEID", "SRC", "DST", "STATE", "SEQ");
            JsonNode result = pingService.pingAllResponse();
            if (result != null) {
                for (int i = 0; i < result.size(); i++) {
                    JsonNode node = result.get(i);
                    String deviceId = node.get("deviceId").asText();
                    String src = node.get("src").asText();
                    String dst = node.get("dst").asText();
                    int state = node.get("state").asInt();
                    String seq = node.get("seq").asText();
                    print(FMT, deviceId, src, dst, PingState.REPLY_PKT_IN.getState() == state ? "reachable" : "unreachable(" + state + ")", seq);
                }
            }
        } else {
            pingService.pingAllRequest(directForward);
        }
    }

}
