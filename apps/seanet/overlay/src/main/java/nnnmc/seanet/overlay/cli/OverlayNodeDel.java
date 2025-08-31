package nnnmc.seanet.overlay.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import org.onosproject.cli.AbstractRegionShellCommand;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;

import static nnnmc.seanet.overlay.Constants.MAX_TOPOLOGY_NUM;
import static nnnmc.seanet.overlay.Constants.CLI_FAILED_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_SUCCESS_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_TIMEOUT;

import nnnmc.seanet.common.util.DeviceUtil;

import java.util.Map;

@Service
@Command(scope = "onos", name = "overlay-node-del",
description = "delete overlay node. example: overlay-node-del topoId deviceId")
public class OverlayNodeDel extends AbstractRegionShellCommand{
    @Argument(index = 0, name = "topoId", description = "topology id",
            required = true)
    private int topoId ;
    @Argument(index = 1, name = "deviceId",
            description = "Device id",
            required = false, multiValued = false)
    private String deviceId = null;

    @Override
    protected void doExecute() {
    	OverlayService overlayService = get(OverlayService.class);
        if(overlayService.isLoadingCfg()){
            print(CLI_FAILED_PREFIX+"Load configuration.Please wait.");
            return;
        }
        if(topoId > MAX_TOPOLOGY_NUM-1 || topoId < 0 ) {
            print(CLI_FAILED_PREFIX+"topoId exceeds limit");
            return;
        }
        if(deviceId == null){
            if(regionSuccessCheck()){
                print(overlayService.overlayNodeDel(topoId));
            }
            return;
        }
        if(! DeviceUtil.isDeviceIdValid(deviceId)){
            print(CLI_FAILED_PREFIX+"invalid deviceId");
            return;
        }
        if(regionSuccessCheck()){
            print(overlayService.overlayNodeDel(topoId, deviceId));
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
