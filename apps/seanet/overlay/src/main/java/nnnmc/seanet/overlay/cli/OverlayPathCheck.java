package nnnmc.seanet.overlay.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import org.onosproject.cli.AbstractShellCommand;

import static nnnmc.seanet.overlay.Constants.MAX_TOPOLOGY_NUM;
import nnnmc.seanet.common.util.DeviceUtil;

@Service
@Command(scope = "onos", name = "overlay-path-check",
        description = "check overlay path. example: overlay-path-check topoid id1 na1 id2 na2")
public class OverlayPathCheck extends AbstractShellCommand{
    private static final String FMT = "link added between <%s, %s> and <%s, %s>";

    @Argument(index = 0,name = "topologyId", description = "topologyId",
            required = true)
    int topoId = 0;

    @Argument(index = 1, name = "id1", description = "overlayid1",
            required = false, multiValued = false)
    private String id1 = null;

    @Argument(index = 2, name = "na1", description = "overlayna1",
            required = false)
    String na1 = null;

    @Argument(index = 3, name = "id2", description = "overlayid2",
            required = false)
    String id2 = null;

    @Argument(index = 4, name = "na2", description = "overlayna2",
            required = false)
    String na2 = null;

    @Override
    protected void doExecute() {
        OverlayService overlayService = get(OverlayService.class);
        if(overlayService.isLoadingCfg()){
            print("Load configuration.Please wait.");
            return;
        }
        if(id1==null||id2==null||na1==null||na2==null){
            print("argument missing. overlay-path-check topoid id1 na1 id2 na2\n or overlay-path-check topoid id1 na1 id2 id2 if id2 is a littleNode");
            return;
        }
        if(topoId > MAX_TOPOLOGY_NUM-1 || topoId < 0 ) {
            print("topoId exceeds limit");
            return;
        }
        if(! DeviceUtil.isDeviceIdValid(id1)){
            print("invalid deviceId1");
            return;
        }
        if(! DeviceUtil.isDeviceIdValid(id2)){
            print("invalid deviceId2");
            return;
        }
        print(overlayService.overlayPathCheck(topoId, id1, na1, id2, na2));

    }

}
