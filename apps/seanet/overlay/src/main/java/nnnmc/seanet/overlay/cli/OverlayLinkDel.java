package nnnmc.seanet.overlay.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import org.onosproject.cli.AbstractRegionShellCommand;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;


import static nnnmc.seanet.overlay.Constants.DEFAULT_LINK_COST;
import static nnnmc.seanet.overlay.Constants.MAX_TOPOLOGY_NUM;
import static nnnmc.seanet.overlay.Constants.CLI_FAILED_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_SUCCESS_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_TIMEOUT;

import nnnmc.seanet.common.util.DeviceUtil;

import java.util.Map;

@Service
@Command(scope = "onos", name = "overlay-link-del",
description = "delete overlay link. example overlay-link-del id1 na1 id2 na2")
public class OverlayLinkDel extends AbstractRegionShellCommand{
	private static final String FMT = " link deleted: <%s, %s> and <%s, %s> ";

	@Argument(index = 0,name = "topologyId", description = "topologyId",
            required = true)
    int topoId = 0;

    @Argument(index = 1, name = "arg1", description = "argument1, deviceiId1",
            required = false, multiValued = false)
    private String arg1 = null;

    @Argument(index = 2, name = "arg2", description = "argument2, can be deviceId2 or Ip1",
            required = false)
    private String arg2 = null;

    @Argument(index = 3, name = "arg3", description = "argument3, can be deviceId2 or ip2",
            required = false)
    private String arg3 = null;

    @Argument(index = 4, name = "arg4", description = "argument4, ip2",
            required = false)
    private String arg4 = null;
    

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
        if(arg1==null && arg2==null && arg3==null && arg4==null){
            if(regionSuccessCheck()){
                print(overlayService.overlayLinkDel(topoId));
                return;
            }
        }
        if(arg1==null||arg2==null){
            print(CLI_FAILED_PREFIX+"argument missing. example:\n 1、overlay-link-del topoid id1 na1 id2 na2 \n 2、overlay-link-del topoid id1 id2 \n 3、overlay-link-del topoid id1 id2 na2 \n 4、overlay-link-del topoid id1 na1 id2 ");
            return;
        }
        if(! DeviceUtil.isDeviceIdValid(arg1)){
            print(CLI_FAILED_PREFIX+"invalid deviceId1");
            return;
        }
        if(DeviceUtil.isDeviceIdValid(arg2)){//overlay-link-del topoid id1 id2 or overlay-link-del topoid id1 id2 ip2
            if(arg1.equals(arg2)){
                print(CLI_FAILED_PREFIX+"argument missing or wrong format. id1 cant equal id2.\n example:\n" + //
                        " 1、overlay-link-del topoid id1 na1 id2 na2 \n 2、overlay-link-del topoid id1 id2 \n 3、overlay-link-del topoid id1 id2 na2 \n 4、overlay-link-del topoid id1 na1 id2 ");
                return;
            }
            if(regionSuccessCheck()){
                print(overlayService.overlayLinkDel(arg1, arg1, arg2, arg3 == null? arg2:arg3, topoId));
            }
        }else{
            if(arg3 == null){
                print(CLI_FAILED_PREFIX+"argument missing or wrong format. example:\n" + //
                        " 1、overlay-link-add topoid id1 na1 id2 na2 \n 2、overlay-link-add topoid id1 id2 \n 3、overlay-link-add topoid id1 id2 na2 \n 4、overlay-link-add topoid id1 na1 id2 ");
                return;
            }
            if(! DeviceUtil.isDeviceIdValid(arg3)){
                print(CLI_FAILED_PREFIX+"argument missing or wrong format. example:\n" + //
                        " 1、overlay-link-add topoid id1 na1 id2 na2 \n 2、overlay-link-add topoid id1 id2 \n 3、overlay-link-add topoid id1 id2 na2 \n 4、overlay-link-add topoid id1 na1 id2 ");
                return;
            }
            //overlay-link-add topoid id1 ip1 id2 or overlay-link-add topoid id1 ip1 id2 ip2
            if(regionSuccessCheck()){
                print(overlayService.overlayLinkDel(arg1, arg2, arg3, arg4 == null? arg3:arg4, topoId));
            }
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
