package nnnmc.seanet.overlay.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;

import static nnnmc.seanet.overlay.Constants.MAX_TOPOLOGY_NUM;
import static nnnmc.seanet.overlay.Constants.CLI_FAILED_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_SUCCESS_PREFIX;

@Service
@Command(scope = "onos", name = "overlay-node-list",
		description = "List configured overlay nodes. For example:overlay-node-list")
public class OverlayNodeList extends AbstractShellCommand {
    @Argument(index = 0,name = "topologyId", description = "topologyId",
            required = false)
    private String topoId = null;
    @Override
    protected void doExecute() {
        nnnmc.seanet.overlay.cli.OverlayService overlayService = get(OverlayService.class);
        if(overlayService.isLoadingCfg()){
            print("Load configuration.Please wait.");
            return;
        }
        if(topoId == null){
            print(overlayService.overlayNodeList());
            return;
        }
        int topologyId = Integer.parseInt(topoId);
        if(topologyId > MAX_TOPOLOGY_NUM-1 || topologyId < 0 ) {
            print("topoId exceeds limit");
            return;
        }
        print(overlayService.overlayNodeList(topologyId));
    }
}
