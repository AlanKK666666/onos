package nnnmc.seanet.overlay.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import org.onosproject.cli.AbstractRegionShellCommand;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import nnnmc.seanet.common.util.DeviceUtil;

import java.util.Map;

import static nnnmc.seanet.overlay.Constants.CLI_FAILED_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_SUCCESS_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_TIMEOUT;


@Service
@Command(scope = "onos", name = "overlay-rib-del",
description = "delete overlay rib. example: overlay-rib-del topoId DstOverlayNA NextHopNA")
public class OverlayRibDel extends AbstractRegionShellCommand{
	@Argument(index = 0,name = "topologyId", description = "topologyId",
            required = true)
    int topoId ;
	
	@Argument(index = 1, name = "OverlayId", description = "OverlayId",
            required = false, multiValued = false)
    private String deviceId = null;
	
    @Argument(index = 2, name = "DstOverlayNa", description = "DstoverlayNa",
            required = false, multiValued = false)
    private String DstOverlayNA = null;
    
    @Argument(index = 3, name = "NextHopNA", description = "NextHopNA",
            required = false)
    String NextHopNA = null;
    


    @Override
    protected void doExecute() {
    	OverlayService overlayService = get(OverlayService.class);
        if(overlayService.isLoadingCfg()){
            print(CLI_FAILED_PREFIX+"Load configuration.Please wait.");
            return;
        }
        if(topoId > 63 || topoId < 0 ) {
            print(CLI_FAILED_PREFIX+"topoId exceeds limit");
            return;
        }
        if(deviceId == null && DstOverlayNA == null && NextHopNA == null){
            if(regionSuccessCheck()){
                print(overlayService.overlayRibDel(topoId));
            }
            return;
        }
        if(deviceId == null || DstOverlayNA == null || NextHopNA == null){
            print(CLI_FAILED_PREFIX+"argument missing. overlay-rib-del topoId deviceId DstOverlayNA NextHopNA");
            return;
        }
        if(! DeviceUtil.isDeviceIdValid(deviceId)){
            print(CLI_FAILED_PREFIX+"invalid deviceId");
            return;
        }
        if(regionSuccessCheck()){
            print(overlayService.overlayRibDel(deviceId,DstOverlayNA,NextHopNA,topoId));
        }
    }
    private Boolean regionSuccessCheck(){
        Map<String,String> regionResult = getCliReplies();
        Boolean regionSuccess = true;
        for(Map.Entry<String,String> item : regionResult.entrySet()){
            if(item.getValue().startsWith(CLI_FAILED_PREFIX)){
                regionSuccess = false;
                print(item.getKey()+": "+item.getValue());
            }else if(item.getValue().equals(CLI_TIMEOUT)){
                regionSuccess = false;
                print(item.getKey()+": cli remote operation time out!");
            }
        }
        return regionSuccess;
    }
}
