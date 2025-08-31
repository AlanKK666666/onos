package nnnmc.seanet.overlay.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import org.onosproject.cli.AbstractShellCommand;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import static nnnmc.seanet.overlay.Constants.MAX_TOPOLOGY_NUM;


@Service
@Command(scope = "onos", name = "overlay-link-list",
description = "overlay link list. exampl overlay-link-list")
public class OverlayLinkList extends AbstractShellCommand{
	private static final String FMT = "link list";
    @Argument(index = 0,name = "topologyId", description = "topologyId",
            required = false)
    private String topoId = null;
    @Override
    protected void doExecute() {
    	OverlayService overlayService = get(OverlayService.class);
        if(overlayService.isLoadingCfg()){
            print("Load configuration.Please wait.");
            return;
        }
    	if(topoId == null){
            print(overlayService.overlayLinkList());
            return;
        }
        int topologyId = Integer.parseInt(topoId);
        if(topologyId > MAX_TOPOLOGY_NUM-1 || topologyId < 0 ) {
            print("topoId exceeds limit");
            return;
        }
    	print(overlayService.overlayLinkList(topologyId));
    }
}
